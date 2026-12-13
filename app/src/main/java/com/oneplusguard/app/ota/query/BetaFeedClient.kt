package com.oneplusguard.app.ota.query

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches community-curated Open Beta / Closed Beta / Release Candidate packages from
 * the open `beta-feed.json` hosted on the OnePlus Guard GitHub repository.
 *
 * This complements direct OPPO/OnePlus OTA queries (which restrict Closed/Open Beta
 * packages to IMEI-whitelisted devices).
 */
object BetaFeedClient {

    const val DEFAULT_FEED_URL =
        "https://raw.githubusercontent.com/renosang/Oneplus-Guard/main/beta-feed.json"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchBetaUpdates(
        model: String,
        region: String,
        feedUrl: String = DEFAULT_FEED_URL
    ): List<OtaUpdate> = withContext(Dispatchers.IO) {
        val baseModel = OtaUtils.getBaseOtaModel(model).uppercase()
        if (baseModel.isBlank()) return@withContext emptyList()
        val normRegion = region.trim().uppercase()

        runCatching {
            val req = Request.Builder()
                .url(feedUrl)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                resp.body?.string().orEmpty()
            }
            if (body.isBlank()) emptyList() else parseJson(body, baseModel, normRegion)
        }.getOrDefault(emptyList())
    }

    internal fun matchesModelAndRegion(
        entryModel: String,
        entryRegion: String,
        targetModel: String,
        targetRegion: String
    ): Boolean {
        val normEntryModel = OtaUtils.getBaseOtaModel(entryModel).uppercase()
        val normTargetModel = OtaUtils.getBaseOtaModel(targetModel).uppercase()
        if (normEntryModel.isBlank() || normEntryModel != normTargetModel) return false

        val normEntryRegion = entryRegion.trim().uppercase()
        val normTargetRegion = targetRegion.trim().uppercase()
        if (normEntryRegion.isNotBlank() &&
            normEntryRegion != "ALL" &&
            normTargetRegion.isNotBlank() &&
            normEntryRegion != normTargetRegion
        ) {
            return false
        }
        return true
    }

    internal fun parseJson(jsonText: String, targetBaseModel: String, targetRegion: String): List<OtaUpdate> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("builds") ?: return emptyList()
        val results = mutableListOf<OtaUpdate>()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawEntryModel = obj.optString("model")
            val rawEntryRegion = obj.optString("region")
            if (!matchesModelAndRegion(rawEntryModel, rawEntryRegion, targetBaseModel, targetRegion)) continue
            val entryModel = OtaUtils.getBaseOtaModel(rawEntryModel).uppercase()

            val downloadUrl = obj.optString("downloadUrl").trim()
            if (!downloadUrl.startsWith("http://", true) && !downloadUrl.startsWith("https://", true)) {
                continue
            }

            val versionName = obj.optString("versionName").trim()
            val otaVersion = obj.optString("otaVersion").trim().ifBlank { versionName }
            val channel = obj.optString("channel").trim().ifBlank { "Beta" }
            val fileName = obj.optString("fileName").trim().ifBlank {
                "${otaVersion.ifBlank { "${entryModel}_beta" }}.zip"
            }

            results.add(
                OtaUpdate(
                    componentId = obj.optString("projectId").ifBlank { "community_beta" },
                    componentName = obj.optString("componentName").ifBlank { "my_manifest" },
                    componentVersion = otaVersion,
                    size = obj.optString("size").trim(),
                    manualUrl = downloadUrl,
                    url = downloadUrl,
                    md5 = obj.optString("md5").trim(),
                    versionName = versionName.ifBlank { otaVersion },
                    realAndroidVersion = obj.optString("androidVersion").takeIf { it.isNotBlank() },
                    realOsVersion = obj.optString("osVersion").takeIf { it.isNotBlank() },
                    securityPatch = obj.optString("securityPatch").takeIf { it.isNotBlank() },
                    panelUrl = obj.optString("panelUrl").takeIf { it.isNotBlank() },
                    fileName = fileName,
                    downloadUrl = downloadUrl,
                    realOtaVersion = otaVersion.takeIf { it.isNotBlank() },
                    publishedTime = obj.optLong("publishedTime", 0L),
                    status = channel,
                    nvId16 = obj.optString("nvId").takeIf { it.isNotBlank() },
                    otaTargetVersion = otaVersion.takeIf { it.isNotBlank() },
                    oplusSeparateSoft = obj.optString("projectId").takeIf { it.isNotBlank() },
                    versionTypeH5 = channel,
                    changelogText = obj.optString("changelog").takeIf { it.isNotBlank() },
                    sourceTag = "Community Beta"
                )
            )
        }
        return results
    }
}
