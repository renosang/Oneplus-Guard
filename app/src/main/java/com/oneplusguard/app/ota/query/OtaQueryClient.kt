package com.oneplusguard.app.ota.query

import com.oneplusguard.app.ota.query.OtaUtils.resolvedOtaVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class OtaQueryConfig(
    val model: String = "",
    val productName: String = "",
    val nvId: String = "",
    val region: String = "GLO",
    val versionLetter: String = "A",
    val reqMode: String = "taste",
    val isBeta: Boolean = false
)

object OtaQueryClient {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun detectDeviceDefaults(): OtaQueryConfig {
        val model = DeviceUtils.getSystemProperty("ro.product.model")
        val name = DeviceUtils.getSystemProperty("ro.product.name")
        val nvId = DeviceUtils.getSystemProperty("ro.build.oplus_nv_id")
        val letter = DeviceUtils.getOtaVersionLetter().ifBlank { "A" }
        val detectedRegion = DeviceUtils.getDeviceRegion().ifBlank {
            OtaUtils.inferRegionFromNvId(nvId)
        }
        val brand = android.os.Build.BRAND ?: ""
        val isOnePlus = brand.contains("OnePlus", ignoreCase = true) ||
            model.startsWith("CPH", ignoreCase = true) ||
            model.startsWith("PJ", ignoreCase = true) ||
            model.startsWith("PL", ignoreCase = true)

        return OtaQueryConfig(
            model = model.ifBlank { android.os.Build.MODEL ?: "" },
            productName = name.ifBlank { model },
            nvId = nvId,
            region = detectedRegion.ifBlank { "GLO" },
            versionLetter = letter,
            reqMode = if (isOnePlus) "taste" else "manual"
        )
    }

    suspend fun queryUpdates(config: OtaQueryConfig): Result<List<OtaUpdate>> = withContext(Dispatchers.IO) {
        val model = config.model.trim()
        if (model.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Model thiết bị không được để trống."))
        }
        val apiModel = config.productName.trim().ifBlank { model }
        val region = config.region.trim().uppercase().ifBlank { "GLO" }
        val nvId = config.nvId.trim()
        val reqMode = if (config.isBeta) "taste" else config.reqMode.trim().ifBlank { "taste" }
        val ruiVersion = DeviceUtils.getRuiVersion(fallback = 7)

        val searchServers = OtaUtils.getServerSearchOrder(region, nvId)
        val letters = OtaUtils.prioritizeLetters(config.versionLetter.trim().ifBlank { "A" })

        // When querying Beta for the current device, also query with its live ro.build.version.ota
        // so devices enrolled in an official Beta program can receive their next Beta build directly.
        val liveOtaVersion = if (config.isBeta) {
            val currentModel = DeviceUtils.getSystemProperty("ro.product.model")
            val sameDevice = currentModel.isNotBlank() &&
                OtaUtils.getBaseOtaModel(currentModel).equals(OtaUtils.getBaseOtaModel(model), ignoreCase = true)
            if (sameDevice) DeviceUtils.getSystemProperty("ro.build.version.ota").trim() else ""
        } else ""

        data class ServerResult(val letter: String, val ota: OtaUpdate)

        val (serverResults, communityBetaResults) = coroutineScope {
            val communityDeferred = if (config.isBeta) {
                async { BetaFeedClient.fetchBetaUpdates(model = model, region = region) }
            } else null

            val letterJobs = letters.flatMap { letter ->
                val otaString = OtaUtils.constructOtaString(model, nvId, letter)
                searchServers.map { serverCode ->
                    async {
                        runCatching {
                            val ota = fetchSingle(
                                productName = apiModel,
                                firmwareVersion = otaString,
                                serverCode = serverCode,
                                ruiVersion = ruiVersion,
                                nvId = nvId.takeIf { it.isNotBlank() },
                                reqMode = reqMode,
                                isBeta = config.isBeta
                            )
                            ServerResult(letter, ota)
                        }.getOrNull()
                    }
                }
            }

            val liveJobs = if (liveOtaVersion.isNotBlank()) {
                searchServers.map { serverCode ->
                    async {
                        runCatching {
                            val ota = fetchSingle(
                                productName = apiModel,
                                firmwareVersion = liveOtaVersion,
                                serverCode = serverCode,
                                ruiVersion = ruiVersion,
                                nvId = nvId.takeIf { it.isNotBlank() },
                                reqMode = "taste",
                                isBeta = true
                            )
                            ServerResult("LIVE", ota)
                        }.getOrNull()
                    }
                }
            } else emptyList()

            val collectedServer = (letterJobs + liveJobs).mapNotNull { it.await() }
            val collectedCommunity = communityDeferred?.await().orEmpty()
            collectedServer to collectedCommunity
        }

        val bestFromServer = serverResults
            .groupBy { it.letter }
            .map { (_, list) -> list.maxWith(compareBy { it.ota.resolvedOtaVersion() }) }
            .sortedByDescending { it.letter }
            .map { it.ota }

        val merged = mergeAndDeduplicate(communityBetaResults + bestFromServer)
        Result.success(merged)
    }

    private suspend fun fetchSingle(
        productName: String,
        firmwareVersion: String,
        serverCode: String,
        ruiVersion: Int,
        nvId: String?,
        reqMode: String,
        isBeta: Boolean
    ): OtaUpdate {
        val regionInt = when (serverCode.uppercase()) {
            "CN" -> 1
            "IN" -> 2
            "EU" -> 3
            else -> 0
        }

        val req = Request(
            reqVersion = 2,
            model = productName,
            firmwareVersion = firmwareVersion,
            region = regionInt,
            ruiVersion = ruiVersion,
            imei0 = "0",
            beta = isBeta,
            nvIdentifier = nvId,
            language = "en-EN",
            reqMode = reqMode,
            gray = if (isBeta) 1 else 0
        )
        req.prepare()
        val payload = req.getPayload()

        val httpReqBuilder = okhttp3.Request.Builder()
            .url(req.url)
            .post(payload.body.toRequestBody(jsonMediaType))
        payload.headers.forEach { (k, v) -> httpReqBuilder.addHeader(k, v) }

        val responseStr = client.newCall(httpReqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            resp.body?.string().orEmpty()
        }

        val rootJson = JSONObject(responseStr)
        val encryptedBody = rootJson.optString(req.responseContentKey)
        if (encryptedBody.isBlank()) {
            throw IllegalStateException("Empty OTA response")
        }

        val decrypted = req.decrypt(encryptedBody)
        val contentJson = JSONObject(decrypted)
        val components = req.parseComponents(contentJson)
        val comp = components.firstOrNull { it.url.isNotBlank() }
            ?: throw IllegalStateException("No downloadable component found")

        val resolvedUrl: String = runCatching { OtaResolver.resolveUrl(comp.url).url }.getOrDefault(comp.url)
        val fileName = comp.realOtaVersion?.takeIf { it.isNotBlank() }?.let { "$it.zip" }
            ?: comp.componentName.ifBlank { "${productName}_ota.zip" }

        return OtaUpdate(
            componentId = comp.componentId,
            componentName = comp.componentName,
            componentVersion = comp.componentVersion,
            size = comp.size,
            manualUrl = comp.manualUrl,
            url = comp.url,
            md5 = comp.md5,
            versionName = comp.versionName ?: comp.realVersionName ?: comp.realOtaVersion,
            realAndroidVersion = comp.realAndroidVersion ?: comp.androidVersion,
            realOsVersion = comp.realOsVersion ?: comp.colorOSVersion ?: comp.osVersion,
            securityPatch = comp.securityPatch,
            panelUrl = comp.panelUrl,
            fileName = fileName,
            downloadUrl = resolvedUrl,
            rawJson = comp.rawJson,
            realOtaVersion = comp.realOtaVersion,
            publishedTime = comp.publishedTime,
            status = comp.status,
            nvId16 = comp.nvId16,
            packetId = comp.packetId,
            packetType = comp.packetType,
            otaTargetVersion = comp.otaTargetVersion,
            oplusSeparateSoft = comp.oplusSeparateSoft,
            descriptionUrl = comp.descriptionUrl,
            versionTypeId = comp.versionTypeId,
            versionTypeH5 = comp.versionTypeH5,
            androidApiLevel = comp.androidApiLevel,
            changelogText = comp.changelogText,
            sourceTag = if (isBeta) "OPPO Beta / RC" else "OPPO Official"
        )
    }

    internal fun mergeAndDeduplicate(updates: List<OtaUpdate>): List<OtaUpdate> {
        val seenKeys = LinkedHashSet<String>()
        val result = mutableListOf<OtaUpdate>()
        for (ota in updates) {
            val verKey = ota.resolvedOtaVersion().trim().uppercase()
            val urlKey = ota.downloadUrl.trim()
            val key = verKey.ifBlank { urlKey }
            if (key.isNotBlank() && seenKeys.add(key)) {
                result.add(ota)
            }
        }
        return result
    }
}

