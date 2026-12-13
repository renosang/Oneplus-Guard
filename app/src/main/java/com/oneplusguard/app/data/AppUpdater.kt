package com.oneplusguard.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.oneplusguard.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val publishedAt: String
)

/**
 * Self-update client that checks GitHub Releases for newer OnePlus Guard versions,
 * downloads the signed release APK with live progress, and invokes Android's package installer.
 */
object AppUpdater {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/renosang/Oneplus-Guard/releases/latest"
    private const val RELEASES_LIST_API =
        "https://api.github.com/repos/renosang/Oneplus-Guard/releases?per_page=15"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Compares semantic version strings (e.g., "v1.2.0" vs "1.1.0").
     * Returns true iff [remoteTag] is strictly newer than [currentVersion].
     */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        return compareVersions(remoteTag, currentVersion) > 0
    }

    fun compareVersions(a: String, b: String): Int {
        val aParts = parseSemverParts(a)
        val bParts = parseSemverParts(b)
        if (aParts.isEmpty() && bParts.isEmpty()) return a.compareTo(b, ignoreCase = true)
        if (aParts.isEmpty()) return -1
        if (bParts.isEmpty()) return 1
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun normalizeTag(tag: String): String {
        val trimmed = tag.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) {
            "v${trimmed.substring(1)}"
        } else {
            "v$trimmed"
        }
    }

    private fun parseSemverParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "OnePlus-Guard/$currentVersion")
                .build()

            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("GitHub API HTTP ${resp.code}")
                }
                resp.body?.string().orEmpty()
            }
            if (body.isBlank()) return@runCatching null

            val root = JSONObject(body)
            val parsed = parseReleaseJson(root) ?: return@runCatching null
            if (!isNewerVersion(parsed.tagName, currentVersion)) {
                return@runCatching null
            }
            parsed
        }
    }

    /**
     * Loads offline changelog markdown files bundled in `assets/changelogs/v*.md`.
     */
    fun loadBundledChangelogs(context: Context): List<AppReleaseInfo> {
        val files = runCatching { context.assets.list("changelogs").orEmpty() }.getOrDefault(emptyArray())
        return files
            .filter { it.endsWith(".md", ignoreCase = true) }
            .mapNotNull { fileName ->
                val raw = runCatching {
                    context.assets.open("changelogs/$fileName").bufferedReader().use { it.readText() }
                }.getOrNull()?.trim().orEmpty()
                if (raw.isBlank()) return@mapNotNull null
                val tag = normalizeTag(fileName.removeSuffix(".md"))
                AppReleaseInfo(
                    tagName = tag,
                    title = "OnePlus Guard $tag",
                    changelog = raw,
                    htmlUrl = "https://github.com/renosang/Oneplus-Guard/releases/tag/$tag",
                    apkDownloadUrl = null,
                    apkFileName = "OnePlusGuard-$tag.apk",
                    apkSizeBytes = 0L,
                    publishedAt = ""
                )
            }
            .sortedWith { a, b -> compareVersions(b.tagName, a.tagName) }
    }

    /**
     * Fetches recent GitHub Releases so the user can review changelogs for the current
     * and previous versions anytime from inside the app.
     */
    suspend fun fetchReleaseHistory(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<List<AppReleaseInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(RELEASES_LIST_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "OnePlus-Guard/$currentVersion")
                .build()

            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("GitHub API HTTP ${resp.code}")
                }
                resp.body?.string().orEmpty()
            }
            if (body.isBlank()) return@runCatching emptyList()

            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false)) continue
                    parseReleaseJson(obj)?.let { add(it) }
                }
            }.sortedWith { a, b -> compareVersions(b.tagName, a.tagName) }
        }
    }

    fun mergeReleaseLists(
        remote: List<AppReleaseInfo>,
        bundled: List<AppReleaseInfo>
    ): List<AppReleaseInfo> {
        val byTag = LinkedHashMap<String, AppReleaseInfo>()
        for (item in bundled) {
            byTag[normalizeTag(item.tagName)] = item
        }
        for (item in remote) {
            val key = normalizeTag(item.tagName)
            val existing = byTag[key]
            byTag[key] = if (item.changelog.isNotBlank() || existing == null) {
                item
            } else {
                item.copy(changelog = existing.changelog)
            }
        }
        return byTag.values.sortedWith { a, b -> compareVersions(b.tagName, a.tagName) }
    }

    private fun parseReleaseJson(root: JSONObject): AppReleaseInfo? {
        val tagName = root.optString("tag_name").trim()
        if (tagName.isBlank()) return null

        val title = root.optString("name").trim().ifBlank { "OnePlus Guard $tagName" }
        val changelog = root.optString("body").trim()
        val htmlUrl = root.optString("html_url").trim()
            .ifBlank { "https://github.com/renosang/Oneplus-Guard/releases/tag/$tagName" }
        val publishedAt = root.optString("published_at").trim().substringBefore('T')

        var apkUrl: String? = null
        var apkName = "OnePlusGuard-$tagName.apk"
        var apkSize = 0L

        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url").trim().takeIf { it.isNotBlank() }
                    apkName = name
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        return AppReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = changelog,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize,
            publishedAt = publishedAt
        )
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("Release has no downloadable APK asset."))

        runCatching {
            val updatesDir = File(context.cacheDir, "app_updates").apply { mkdirs() }
            // Clean previous update APKs to keep cache lean
            updatesDir.listFiles()?.forEach { existing ->
                if (existing.name != release.apkFileName) existing.delete()
            }

            val safeName = release.apkFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val finalFile = File(updatesDir, safeName)
            val partFile = File(updatesDir, "$safeName.part")
            partFile.delete()

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "OnePlus-Guard/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Download failed (HTTP ${resp.code})")
                }
                val respBody = resp.body ?: throw IllegalStateException("Empty APK response body")
                val totalBytes = respBody.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

                respBody.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastEmit = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || downloaded == totalBytes) {
                                lastEmit = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            onProgress(finalFile.length(), finalFile.length())
            finalFile
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
