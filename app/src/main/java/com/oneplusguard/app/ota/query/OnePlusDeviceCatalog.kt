package com.oneplusguard.app.ota.query

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class DeviceRegionProfile(
    val deviceName: String,
    val regionCode: String,
    val productModel: String,
    val productName: String,
    val nvId: String?,
    val versionLetter: String?
)

object OnePlusDeviceCatalog {

    private var cachedDevices: List<CatalogDevice>? = null

    private data class CatalogDevice(
        val name: String,
        val variantsByRegion: Map<String, DeviceRegionProfile>,
        val defaultLetter: String?
    )

    fun load(context: Context): List<DeviceRegionProfile> {
        val all = ensureLoaded(context)
        return all.flatMap { it.variantsByRegion.values }
    }

    /**
     * Finds all regional variants (IN, EU, GLO, CN, NA...) for the current device
     * by matching [currentModel] or [marketName] against assets/oneplus.json.
     */
    fun findRegionalVariantsForDevice(
        context: Context,
        currentModel: String,
        marketName: String = ""
    ): Map<String, DeviceRegionProfile> {
        val devices = ensureLoaded(context)
        val modelUpper = currentModel.trim().uppercase()
        val marketLower = marketName.trim().lowercase()

        val matched = devices.firstOrNull { dev ->
            dev.variantsByRegion.values.any { v ->
                v.productModel.equals(modelUpper, ignoreCase = true) ||
                    v.productName.equals(modelUpper, ignoreCase = true)
            }
        } ?: devices.firstOrNull { dev ->
            marketLower.isNotBlank() && dev.name.lowercase() == marketLower
        } ?: return emptyMap()

        val result = matched.variantsByRegion.toMutableMap()
        // Ensure OnePlus 12 NA (CPH2583) is available if OnePlus 12 matched
        if (matched.name.equals("OnePlus 12", ignoreCase = true) && !result.containsKey("NA")) {
            result["NA"] = DeviceRegionProfile(
                deviceName = matched.name,
                regionCode = "NA",
                productModel = "CPH2583",
                productName = "CPH2583",
                nvId = "10100111",
                versionLetter = matched.defaultLetter ?: "F"
            )
        }
        return result
    }

    private fun ensureLoaded(context: Context): List<CatalogDevice> {
        cachedDevices?.let { return it }
        val parsed = runCatching {
            val raw = context.assets.open("oneplus.json").bufferedReader().use { it.readText() }
            parseJson(raw)
        }.getOrDefault(emptyList())
        cachedDevices = parsed
        return parsed
    }

    private fun parseJson(rawJson: String): List<CatalogDevice> {
        val arr = JSONArray(rawJson)
        val result = mutableListOf<CatalogDevice>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isBlank()) continue

            val variantsMap = linkedMapOf<String, DeviceRegionProfile>()
            var latestLetter: String? = null

            // Check firmwareGroups (can map Android version -> letter string OR array of variant objects)
            val fwGroups = obj.optJSONObject("firmwareGroups")
            if (fwGroups != null) {
                val keys = fwGroups.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val value = fwGroups.opt(k)
                    if (value is String && value.isNotBlank()) {
                        latestLetter = value.trim()
                    } else if (value is JSONArray) {
                        parseVariantsArray(name, value, variantsMap, latestLetter)
                    }
                }
            }

            // Check top-level variants array
            val variantsArr = obj.optJSONArray("variants")
            if (variantsArr != null) {
                parseVariantsArray(name, variantsArr, variantsMap, latestLetter)
            }

            if (variantsMap.isNotEmpty()) {
                result.add(CatalogDevice(name, variantsMap, latestLetter))
            }
        }
        return result
    }

    private fun parseVariantsArray(
        deviceName: String,
        arr: JSONArray,
        out: MutableMap<String, DeviceRegionProfile>,
        fallbackLetter: String?
    ) {
        for (j in 0 until arr.length()) {
            val v = arr.optJSONObject(j) ?: continue
            val rawRegion = v.optString("displayName").trim().uppercase()
            val regionCode = normalizeRegion(rawRegion) ?: continue
            val model = v.optString("productModel").trim()
            if (model.isBlank()) continue
            val prodName = v.optString("productName").trim().ifBlank { model }
            val nvId = v.optString("nvId").trim().ifBlank { defaultNvIdForRegion(regionCode) }
            val letter = v.optString("versionLetter").trim().ifBlank { fallbackLetter }

            // Keep first (newest Android group) entry if already present
            if (!out.containsKey(regionCode)) {
                out[regionCode] = DeviceRegionProfile(
                    deviceName = deviceName,
                    regionCode = regionCode,
                    productModel = model,
                    productName = prodName,
                    nvId = nvId,
                    versionLetter = letter
                )
            }
        }
    }

    private fun normalizeRegion(raw: String): String? = when {
        raw == "IN" || raw.startsWith("IN ") || raw == "INDIA" -> "IN"
        raw == "EU" || raw.startsWith("EU ") || raw == "EEA" -> "EU"
        raw == "GLO" || raw.startsWith("GLO ") || raw == "GLOBAL" -> "GLO"
        raw == "CN" || raw.startsWith("CN ") || raw == "CHINA" -> "CN"
        raw == "NA" || raw.startsWith("NA ") || raw == "US" -> "NA"
        else -> null
    }

    private fun defaultNvIdForRegion(region: String): String = when (region) {
        "IN" -> "00011011"
        "EU" -> "01000100"
        "CN" -> "10010111"
        else -> "10100111"
    }
}

