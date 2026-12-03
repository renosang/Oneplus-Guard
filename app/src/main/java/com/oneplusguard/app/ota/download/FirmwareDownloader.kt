package com.oneplusguard.app.ota.download

import android.content.Context
import com.oneplusguard.app.data.RootUtils
import com.oneplusguard.app.ota.query.OtaResolver
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class FirmwareDownloadProgress(
    val fileName: String,
    val destPath: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

object FirmwareDownloader {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun buildTargetFirmwarePath(firmwareName: String): Pair<String, String> {
        val raw = RootUtils.sanitizeFolderComponent(firmwareName)
        val fileName = if (raw.endsWith(".zip", ignoreCase = true)) raw else "$raw.zip"
        val dir = "/sdcard/OnePlus Guard/Firmware"
        return fileName to "$dir/$fileName"
    }

    suspend fun downloadFirmware(
        context: Context,
        rawUrl: String,
        firmwareName: String,
        onProgress: (FirmwareDownloadProgress) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val (fileName, sdcardPath) = buildTargetFirmwarePath(firmwareName)
        var rootProcess: Process? = null

        try {
            val resolvedUrl = runCatching { OtaResolver.resolveUrl(rawUrl).url }.getOrDefault(rawUrl)
            val reqBuilder = Request.Builder()
                .url(resolvedUrl)
                .header("Accept-Encoding", "identity")
            if (resolvedUrl.contains("downloadCheck", ignoreCase = true)) {
                reqBuilder.header("userId", "oplus-ota|16002018")
                reqBuilder.header("User-Agent", "okhttp/3.12.12")
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: ${response.message}"))
                }
                val body = response.body ?: return@withContext Result.failure(IllegalStateException("Empty download body"))
                val totalBytes = body.contentLength()

                val isRooted = Shell.getShell().isRoot
                val finalDestPath: String
                val outStream: OutputStream

                if (isRooted) {
                    finalDestPath = sdcardPath
                    val quotedDir = "'/sdcard/OnePlus Guard/Firmware'"
                    val quotedFile = "'${sdcardPath.replace("'", "'\\''")}'"
                    val proc = ProcessBuilder("su", "-mm", "-c", "mkdir -p $quotedDir && cat > $quotedFile")
                        .redirectErrorStream(true)
                        .start()
                    rootProcess = proc
                    outStream = proc.outputStream
                } else {
                    val fallbackDir = File(context.getExternalFilesDir(null), "Firmware").apply { mkdirs() }
                    val fallbackFile = File(fallbackDir, fileName)
                    finalDestPath = fallbackFile.absolutePath
                    outStream = FileOutputStream(fallbackFile)
                }

                body.byteStream().use { input ->
                    outStream.use { output ->
                        val buffer = ByteArray(128 * 1024)
                        var downloaded = 0L
                        var lastReportTime = System.currentTimeMillis()
                        var lastReportBytes = 0L

                        onProgress(
                            FirmwareDownloadProgress(
                                fileName = fileName,
                                destPath = finalDestPath,
                                downloadedBytes = 0L,
                                totalBytes = totalBytes,
                                speedBytesPerSec = 0L
                            )
                        )

                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            val elapsed = now - lastReportTime
                            if (elapsed >= 400L) {
                                val speed = ((downloaded - lastReportBytes) * 1000L) / elapsed.coerceAtLeast(1L)
                                onProgress(
                                    FirmwareDownloadProgress(
                                        fileName = fileName,
                                        destPath = finalDestPath,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        speedBytesPerSec = speed
                                    )
                                )
                                lastReportTime = now
                                lastReportBytes = downloaded
                            }
                        }
                        output.flush()
                        onProgress(
                            FirmwareDownloadProgress(
                                fileName = fileName,
                                destPath = finalDestPath,
                                downloadedBytes = downloaded,
                                totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
                                speedBytesPerSec = 0L
                            )
                        )
                    }
                }

                if (rootProcess != null) {
                    val exitCode = rootProcess.waitFor()
                    if (exitCode != 0) {
                        return@withContext Result.failure(IllegalStateException("Ghi tệp Firmware thất bại (exit=$exitCode)"))
                    }
                    Shell.cmd("sync").exec()
                }

                Result.success(finalDestPath)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            rootProcess?.destroyForcibly()
            throw e
        } catch (e: Exception) {
            rootProcess?.destroyForcibly()
            Result.failure(e)
        }
    }
}

