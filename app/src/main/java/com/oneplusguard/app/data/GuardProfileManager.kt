package com.oneplusguard.app.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class GuardProfileManager(private val context: Context) {

    private val profileDir: File = File(context.filesDir, "guard_profile").apply { mkdirs() }
    private val metaFile: File = File(profileDir, "profile_meta.json")
    private val manualCacheFile: File = File(context.cacheDir, "manual_flash.img")

    fun getProfileImageFile(partition: GuardPartition): File =
        File(profileDir, "${partition.partitionName}.img")

    fun loadProfile(): Map<GuardPartition, PartitionFileMeta> {
        if (!metaFile.exists()) return emptyMap()
        return try {
            val root = JSONObject(metaFile.readText())
            val map = mutableMapOf<GuardPartition, PartitionFileMeta>()
            for (partition in GuardPartition.entries) {
                val obj = root.optJSONObject(partition.partitionName) ?: continue
                val path = obj.optString("filePath")
                val file = File(path)
                if (!file.exists() || file.length() <= 0L) continue
                map[partition] = PartitionFileMeta(
                    partitionName = partition.partitionName,
                    fileName = obj.optString("fileName", partition.defaultFileName),
                    filePath = path,
                    sizeBytes = obj.optLong("sizeBytes", file.length()),
                    sha256 = obj.optString("sha256", ""),
                    source = obj.optString("source", "Imported"),
                    device = obj.optString("device", Build.DEVICE ?: "unknown"),
                    timestampMillis = obj.optLong("timestampMillis", file.lastModified())
                )
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveMeta(partition: GuardPartition, meta: PartitionFileMeta) {
        val current = loadProfile().toMutableMap()
        current[partition] = meta
        writeAllMeta(current)
    }

    fun clearPartition(partition: GuardPartition) {
        getProfileImageFile(partition).delete()
        val current = loadProfile().toMutableMap()
        current.remove(partition)
        writeAllMeta(current)
    }

    fun importPartitionFromUri(partition: GuardPartition, uri: Uri): Result<PartitionFileMeta> {
        val displayName = resolveDisplayName(uri) ?: partition.defaultFileName
        val tempFile = File(profileDir, "${partition.partitionName}.tmp")
        val targetFile = getProfileImageFile(partition)

        return try {
            copyUriToFile(uri, tempFile)
            if (!tempFile.exists() || tempFile.length() <= 0L) {
                tempFile.delete()
                return Result.failure(IllegalArgumentException("File đã chọn rỗng hoặc không thể đọc."))
            }
            if (RootUtils.isAndroidSparseImage(tempFile)) {
                tempFile.delete()
                return Result.failure(
                    IllegalArgumentException(
                        "File '$displayName' là Android Sparse Image (0x3AFF26ED). " +
                            "Vui lòng chọn file raw .img hợp lệ cho lệnh dd."
                    )
                )
            }

            val sha256 = RootUtils.computeFileSha256(tempFile)
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            val meta = PartitionFileMeta(
                partitionName = partition.partitionName,
                fileName = displayName,
                filePath = targetFile.absolutePath,
                sizeBytes = targetFile.length(),
                sha256 = sha256,
                source = "Đã nhập thủ công",
                device = Build.DEVICE ?: "unknown",
                timestampMillis = System.currentTimeMillis()
            )
            saveMeta(partition, meta)
            Result.success(meta)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }

    fun stageManualFlashUri(uri: Uri): Result<StagedManualFile> {
        val displayName = resolveDisplayName(uri) ?: "selected.img"
        return try {
            copyUriToFile(uri, manualCacheFile)
            if (!manualCacheFile.exists() || manualCacheFile.length() <= 0L) {
                manualCacheFile.delete()
                return Result.failure(IllegalArgumentException("File đã chọn rỗng hoặc không thể đọc."))
            }
            if (RootUtils.isAndroidSparseImage(manualCacheFile)) {
                manualCacheFile.delete()
                return Result.failure(
                    IllegalArgumentException(
                        "File '$displayName' là Android Sparse Image (0x3AFF26ED). " +
                            "Không thể flash trực tiếp bằng dd!"
                    )
                )
            }
            val sha256 = RootUtils.computeFileSha256(manualCacheFile)
            Result.success(
                StagedManualFile(
                    filePath = manualCacheFile.absolutePath,
                    fileName = displayName,
                    sizeBytes = manualCacheFile.length(),
                    sha256 = sha256
                )
            )
        } catch (e: Exception) {
            manualCacheFile.delete()
            Result.failure(e)
        }
    }

    fun importFromLatestSdcardBackup(): Result<Pair<String, Map<GuardPartition, PartitionFileMeta>>> {
        val latestDir = RootUtils.findLatestBackupDirWithOtaImages()
            ?: return Result.failure(
                IllegalStateException("Không tìm thấy bản Backup nào trong /sdcard/OnePlus Guard/Backup/")
            )

        val folderName = latestDir.substringAfterLast('/')
        val imported = mutableMapOf<GuardPartition, PartitionFileMeta>()

        for (part in GuardPartition.entries) {
            val srcPath = "$latestDir/${part.defaultFileName}"
            val tempFile = File(profileDir, "${part.partitionName}.tmp")
            val targetFile = getProfileImageFile(part)

            if (!RootUtils.copyRootFileToAppPrivate(srcPath, tempFile)) {
                tempFile.delete()
                continue
            }
            if (RootUtils.isAndroidSparseImage(tempFile)) {
                tempFile.delete()
                continue
            }

            val sha256 = RootUtils.computeFileSha256(tempFile)
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            val meta = PartitionFileMeta(
                partitionName = part.partitionName,
                fileName = part.defaultFileName,
                filePath = targetFile.absolutePath,
                sizeBytes = targetFile.length(),
                sha256 = sha256,
                source = "Backup: $folderName",
                device = Build.DEVICE ?: "unknown",
                timestampMillis = System.currentTimeMillis()
            )
            saveMeta(part, meta)
            imported[part] = meta
        }

        return if (imported.isEmpty()) {
            Result.failure(
                IllegalStateException("Bản Backup '$folderName' không chứa init_boot.img, recovery.img hoặc abl.img hợp lệ.")
            )
        } else {
            Result.success(folderName to imported)
        }
    }

    fun cleanupManualCache() {
        if (manualCacheFile.exists()) {
            manualCacheFile.delete()
        }
    }

    private fun copyUriToFile(uri: Uri, dest: File) {
        dest.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
                output.flush()
            }
        } ?: throw IllegalStateException("Không thể mở luồng đọc từ tệp đã chọn.")
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun writeAllMeta(map: Map<GuardPartition, PartitionFileMeta>) {
        val root = JSONObject()
        map.forEach { (partition, meta) ->
            val obj = JSONObject().apply {
                put("partitionName", meta.partitionName)
                put("fileName", meta.fileName)
                put("filePath", meta.filePath)
                put("sizeBytes", meta.sizeBytes)
                put("sha256", meta.sha256)
                put("source", meta.source)
                put("device", meta.device)
                put("timestampMillis", meta.timestampMillis)
            }
            root.put(partition.partitionName, obj)
        }
        metaFile.writeText(root.toString(2))
    }
}

