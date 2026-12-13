package com.oneplusguard.app.ota.query

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Reads cached system OTA entries (including Closed/Open Beta packages received by
 * the official ColorOS/OxygenOS System Updater) directly from
 * `/data/data/com.oplus.ota/databases/ota.db` using Root (`libsu`).
 *
 * The database is copied into `cacheDir` first and opened read-only in the app
 * process to avoid Android's ContentProvider/SQLite restriction inside root daemons.
 */
object SystemOtaDbReader {

    private val CANDIDATE_DB_PATHS = listOf(
        "/data/data/com.oplus.ota/databases/ota.db",
        "/data/user_de/0/com.oplus.ota/databases/ota.db",
        "/data/data/com.oneplus.opbackup/databases/ota.db"
    )

    suspend fun readUpdates(context: Context): Result<List<OtaUpdate>> = withContext(Dispatchers.IO) {
        if (!Shell.getShell().isRoot) {
            return@withContext Result.failure(
                IllegalStateException("Cần quyền Root để đọc cơ sở dữ liệu OTA hệ thống (ota.db).")
            )
        }

        val tmpDir = File(context.cacheDir, "ota_db_tmp")
        try {
            tmpDir.deleteRecursively()
            tmpDir.mkdirs()

            val copiedDbs = mutableListOf<File>()
            CANDIDATE_DB_PATHS.forEachIndexed { idx, srcPath ->
                val quotedSrc = shellQuote(srcPath)
                val exists = Shell.cmd("[ -f $quotedSrc ]").exec().isSuccess
                if (!exists) return@forEachIndexed

                val dstFile = File(tmpDir, "ota_$idx.db")
                val quotedDst = shellQuote(dstFile.absolutePath)
                val cpOk = Shell.cmd(
                    "cp -f $quotedSrc $quotedDst && chmod 644 $quotedDst && " +
                        "( [ -f ${shellQuote("$srcPath-wal")} ] && cp -f ${shellQuote("$srcPath-wal")} ${shellQuote("${dstFile.absolutePath}-wal")} && chmod 644 ${shellQuote("${dstFile.absolutePath}-wal")} || true ) && " +
                        "( [ -f ${shellQuote("$srcPath-shm")} ] && cp -f ${shellQuote("$srcPath-shm")} ${shellQuote("${dstFile.absolutePath}-shm")} && chmod 644 ${shellQuote("${dstFile.absolutePath}-shm")} || true )"
                ).exec().isSuccess

                if (cpOk && dstFile.exists() && dstFile.length() > 0L) {
                    copiedDbs.add(dstFile)
                }
            }

            if (copiedDbs.isEmpty()) {
                return@withContext Result.success(emptyList())
            }

            val parsed = mutableListOf<OtaUpdate>()
            val seenUrls = LinkedHashSet<String>()

            copiedDbs.forEach { dbFile ->
                var db: SQLiteDatabase? = null
                try {
                    db = SQLiteDatabase.openDatabase(
                        dbFile.absolutePath,
                        null,
                        SQLiteDatabase.OPEN_READONLY
                    )
                    val tables = findCandidateTables(db)
                    tables.forEach { table ->
                        db.rawQuery("SELECT * FROM `$table`", null).use { cursor ->
                            while (cursor.moveToNext()) {
                                val update = parseCursorRow(cursor) ?: continue
                                if (seenUrls.add(update.downloadUrl)) {
                                    parsed.add(update)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Ignore unreadable/corrupt individual DB copy
                } finally {
                    runCatching { db?.close() }
                }
            }

            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { tmpDir.deleteRecursively() }
        }
    }

    private fun findCandidateTables(db: SQLiteDatabase): List<String> {
        val tables = mutableListOf<String>()
        runCatching {
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'android_%' AND name NOT LIKE 'sqlite_%'",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0)?.trim().orEmpty()
                    if (name.equals("pkgList", ignoreCase = true) ||
                        name.contains("pkg", ignoreCase = true) ||
                        name.contains("ota", ignoreCase = true)
                    ) {
                        tables.add(name)
                    }
                }
            }
        }
        return tables.ifEmpty { listOf("pkgList") }
    }

    private fun parseCursorRow(cursor: Cursor): OtaUpdate? {
        val map = LinkedHashMap<String, String>()
        for (i in 0 until cursor.columnCount) {
            val colName = cursor.getColumnName(i)?.lowercase() ?: continue
            val value = when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i).toString()
                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i).toString()
                else -> null
            }?.trim()
            if (!value.isNullOrBlank()) {
                map[colName] = value
            }
        }

        val rawUrl = firstMatch(
            map,
            "url", "download_url", "downloadurl", "manual_url", "manualurl", "pkg_url", "package_url"
        )?.filter { !it.isWhitespace() }
            ?: map.values.firstOrNull { it.startsWith("http://", true) || it.startsWith("https://", true) }
                ?.filter { !it.isWhitespace() }
            ?: return null

        if (!rawUrl.startsWith("http://", true) && !rawUrl.startsWith("https://", true)) {
            return null
        }

        val versionName = firstMatch(
            map,
            "version_name", "versionname", "real_version_name", "realversionname",
            "display_version", "ota_version", "real_ota_version", "component_version"
        )
        val otaVersion = firstMatch(
            map,
            "ota_version", "otaversion", "real_ota_version", "realotaversion",
            "target_version", "component_version"
        ) ?: versionName ?: rawUrl.substringAfterLast('/').substringBefore('?').removeSuffix(".zip")

        val md5 = firstMatch(map, "md5", "file_md5", "package_md5", "checksum").orEmpty()
        val size = firstMatch(map, "size", "file_size", "filesize", "package_size").orEmpty()
        val androidVer = firstMatch(map, "android_version", "androidversion", "real_android_version")
        val osVer = firstMatch(map, "os_version", "osversion", "color_os_version", "real_os_version")
        val secPatch = firstMatch(map, "security_patch", "securitypatch", "sec_level")
        val panelUrl = firstMatch(map, "panel_url", "panelurl", "description_url", "changelog_url")
        val componentName = firstMatch(map, "component_name", "componentname", "pkg_name")
            ?: "my_manifest"
        val rawStatus = firstMatch(map, "status", "version_type", "version_type_h5") ?: "Beta"

        val fileName = "${otaVersion.ifBlank { "system_ota" }}.zip"
        return OtaUpdate(
            componentId = firstMatch(map, "component_id", "componentid", "id") ?: "ota_db",
            componentName = componentName,
            componentVersion = otaVersion,
            size = size,
            manualUrl = rawUrl,
            url = rawUrl,
            md5 = md5,
            versionName = versionName ?: otaVersion,
            realAndroidVersion = androidVer,
            realOsVersion = osVer,
            securityPatch = secPatch,
            panelUrl = panelUrl,
            fileName = fileName,
            downloadUrl = rawUrl,
            realOtaVersion = otaVersion,
            status = rawStatus,
            otaTargetVersion = otaVersion,
            sourceTag = "System ota.db"
        )
    }

    private fun firstMatch(map: Map<String, String>, vararg keys: String): String? {
        for (key in keys) {
            val exact = map[key]
            if (!exact.isNullOrBlank()) return exact
        }
        return null
    }

    private fun shellQuote(value: String): String =
        "'${value.replace("'", "'\\''")}'"
}
