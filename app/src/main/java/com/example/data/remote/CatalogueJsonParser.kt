package com.example.data.remote

import com.example.data.local.entity.AvailabilityStatus
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.Locale

/**
 * Strictly parses and validates online manifest and vehicle catalogue JSON feeds
 * before any database transaction begins, ensuring corrupt or tampered payloads
 * never overwrite the dealer's working local catalogue.
 */
object CatalogueJsonParser {

    private val allowedCategories = setOf(
        "scooter",
        "motorcycle",
        "moped",
        "electric scooter",
        "electric motorcycle"
    )

    fun validateHttpsUrl(url: String, fieldName: String, required: Boolean = false): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            if (required) {
                throw CatalogueSyncException(
                    SyncErrorType.INVALID_DATA,
                    "Catalogue feed error: '$fieldName' HTTPS URL is required."
                )
            }
            return ""
        }
        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            throw CatalogueSyncException(
                SyncErrorType.SECURITY_HTTPS_REQUIRED,
                "Security check failed: '$fieldName' must use HTTPS."
            )
        }
        return trimmed
    }

    fun parseAndValidateManifest(rawJson: String): RemoteCatalogueManifest {
        if (rawJson.isBlank()) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Empty manifest received from server.")
        }
        val root = try {
            JSONObject(rawJson)
        } catch (e: JSONException) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid catalogue manifest JSON format.", e)
        }

        val schemaVersion = root.optInt("schemaVersion", 0)
        val catalogueVersion = root.optInt("catalogueVersion", 0)
        val publishedDate = root.optString("publishedDate", "").trim()
        val lastVerifiedDate = root.optString("lastVerifiedDate", "").trim()
        val catalogueUrl = validateHttpsUrl(
            root.optString("catalogueUrl", ""),
            fieldName = "catalogueUrl",
            required = true
        )

        if (schemaVersion < 1) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid manifest schemaVersion: $schemaVersion")
        }
        if (catalogueVersion < 1) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid manifest catalogueVersion: $catalogueVersion")
        }
        if (publishedDate.isBlank() || lastVerifiedDate.isBlank()) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Manifest dates (publishedDate/lastVerifiedDate) cannot be blank.")
        }

        return RemoteCatalogueManifest(
            schemaVersion = schemaVersion,
            catalogueVersion = catalogueVersion,
            publishedDate = publishedDate,
            lastVerifiedDate = lastVerifiedDate,
            catalogueUrl = catalogueUrl,
            manufacturerCount = root.optInt("manufacturerCount", 0),
            modelCount = root.optInt("modelCount", 0),
            variantCount = root.optInt("variantCount", 0),
            colourCount = root.optInt("colourCount", 0),
            notes = root.optString("notes", "").trim()
        )
    }

    fun parseAndValidateCatalogue(rawJson: String): OnlineCataloguePayload {
        if (rawJson.isBlank()) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Downloaded catalogue file is empty.")
        }
        val root = try {
            JSONObject(rawJson)
        } catch (e: JSONException) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Downloaded catalogue JSON is corrupted or incomplete.", e)
        }

        val schemaVersion = root.optInt("schemaVersion", 0)
        val catalogueVersion = root.optInt("catalogueVersion", 0)
        val publishedDate = root.optString("publishedDate", "").trim()
        val lastVerifiedDate = root.optString("lastVerifiedDate", "").trim()

        if (schemaVersion < 1 || catalogueVersion < 1) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid catalogue version header.")
        }
        if (publishedDate.isBlank() || lastVerifiedDate.isBlank()) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Catalogue publication or verified date is missing.")
        }

        val mfgArray = root.optJSONArray("manufacturers")
            ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Catalogue feed is missing 'manufacturers' array.")
        if (mfgArray.length() == 0) {
            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Catalogue feed contains 0 manufacturers.")
        }

        val seenMfgIds = mutableSetOf<String>()
        val seenModelIds = mutableSetOf<String>()
        val seenVariantIds = mutableSetOf<String>()
        val seenColourIds = mutableSetOf<String>()
        val manufacturers = mutableListOf<OnlineManufacturerDto>()

        for (i in 0 until mfgArray.length()) {
            val mfgObj = mfgArray.optJSONObject(i)
                ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid manufacturer entry at index $i.")
            val mfgId = mfgObj.requireNonBlank("id", "manufacturer[$i]")
            if (!seenMfgIds.add(mfgId)) {
                throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Duplicate manufacturer id '$mfgId' in feed.")
            }
            val mfgName = mfgObj.requireNonBlank("name", "manufacturer[$mfgId]")
            val officialWebsite = validateHttpsUrl(mfgObj.optString("officialWebsite", ""), "officialWebsite")
            val sourceUrl = validateHttpsUrl(mfgObj.optString("sourceUrl", officialWebsite), "sourceUrl")
            val logoUrl = validateHttpsUrl(mfgObj.optString("logoUrl", ""), "logoUrl")
            val mfgStatus = parseAvailability(mfgObj.optString("availabilityStatus", "available"), "manufacturer[$mfgId]")
            val mfgVerified = mfgObj.optString("lastVerifiedDate", lastVerifiedDate).trim().ifBlank { lastVerifiedDate }

            val modelsArray = mfgObj.optJSONArray("models")
                ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Manufacturer '$mfgName' is missing 'models' array.")

            val models = mutableListOf<OnlineModelDto>()
            for (j in 0 until modelsArray.length()) {
                val mdlObj = modelsArray.optJSONObject(j)
                    ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid model entry under $mfgName.")
                val mdlId = mdlObj.requireNonBlank("id", "model under $mfgId")
                if (!seenModelIds.add(mdlId)) {
                    throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Duplicate model id '$mdlId' in feed.")
                }
                val declaredMfgId = mdlObj.optString("manufacturerId", mfgId).trim()
                if (declaredMfgId != mfgId) {
                    throw CatalogueSyncException(
                        SyncErrorType.INVALID_DATA,
                        "Model '$mdlId' manufacturerId '$declaredMfgId' does not match parent '$mfgId'."
                    )
                }
                val mdlName = mdlObj.requireNonBlank("name", "model[$mdlId]")
                val rawCategory = mdlObj.optString("vehicleCategory", "").trim().lowercase(Locale.US)
                if (rawCategory !in allowedCategories) {
                    throw CatalogueSyncException(
                        SyncErrorType.INVALID_DATA,
                        "Model '$mdlName' has unsupported vehicleCategory '$rawCategory'."
                    )
                }
                val fuelType = mdlObj.requireNonBlank("fuelType", "model[$mdlId]")
                val launchYear = if (mdlObj.has("launchYear") && !mdlObj.isNull("launchYear")) {
                    mdlObj.optInt("launchYear").takeIf { it in 1980..2035 }
                } else null
                val officialProductUrl = validateHttpsUrl(mdlObj.optString("officialSourceUrl", ""), "officialSourceUrl")
                val imageUrl = validateHttpsUrl(mdlObj.optString("imageUrl", ""), "imageUrl")
                val mdlStatus = parseAvailability(mdlObj.optString("availabilityStatus", "available"), "model[$mdlId]")
                val mdlVerified = mdlObj.optString("lastVerifiedDate", lastVerifiedDate).trim().ifBlank { lastVerifiedDate }

                val variantsArray = mdlObj.optJSONArray("variants")
                    ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Model '$mdlName' is missing 'variants' array.")
                if (variantsArray.length() == 0) {
                    throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Model '$mdlName' must define at least one variant.")
                }

                val variants = mutableListOf<OnlineVariantDto>()
                for (k in 0 until variantsArray.length()) {
                    val varObj = variantsArray.optJSONObject(k)
                        ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid variant entry under $mdlName.")
                    val varId = varObj.requireNonBlank("id", "variant under $mdlId")
                    if (!seenVariantIds.add(varId)) {
                        throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Duplicate variant id '$varId' in feed.")
                    }
                    val varName = varObj.requireNonBlank("name", "variant[$varId]")
                    val refPrice = varObj.optDouble("referenceExShowroomInr", 0.0)
                    if (refPrice.isNaN() || refPrice < 0.0) {
                        throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid referenceExShowroomInr on variant '$varName'.")
                    }
                    val varSourceUrl = validateHttpsUrl(varObj.optString("officialSourceUrl", officialProductUrl), "variant.officialSourceUrl")
                    val varStatus = parseAvailability(varObj.optString("availabilityStatus", mdlStatus.name.lowercase(Locale.US)), "variant[$varId]")

                    val coloursArray = varObj.optJSONArray("colours")
                        ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Variant '$varName' is missing 'colours' array.")
                    if (coloursArray.length() == 0) {
                        throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Variant '$varName' must define at least one colour.")
                    }

                    val colours = mutableListOf<OnlineColourDto>()
                    for (c in 0 until coloursArray.length()) {
                        val colObj = coloursArray.optJSONObject(c)
                            ?: throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Invalid colour entry under $varName.")
                        val colId = colObj.requireNonBlank("id", "colour under $varId")
                        if (!seenColourIds.add(colId)) {
                            throw CatalogueSyncException(SyncErrorType.INVALID_DATA, "Duplicate colour id '$colId' in feed.")
                        }
                        val colName = colObj.requireNonBlank("name", "colour[$colId]")
                        val hexCode = colObj.optString("hexCode", "#1F2937").trim().ifBlank { "#1F2937" }
                        val colImgUrl = validateHttpsUrl(colObj.optString("imageUrl", ""), "colour.imageUrl")
                        val colStatus = parseAvailability(colObj.optString("availabilityStatus", varStatus.name.lowercase(Locale.US)), "colour[$colId]")

                        colours.add(
                            OnlineColourDto(
                                stableId = colId,
                                name = colName,
                                hexCode = hexCode,
                                imageUrl = colImgUrl,
                                imageSource = colObj.optString("imageSource", "$mfgName Official Colour Palette").trim(),
                                imageLicenseInfo = colObj.optString("imageLicenseInfo", "Official / Dealer Supplied").trim(),
                                availabilityStatus = colStatus
                            )
                        )
                    }

                    variants.add(
                        OnlineVariantDto(
                            stableId = varId,
                            name = varName,
                            referenceExShowroomInr = refPrice,
                            specSummary = varObj.optString("specSummary", "").trim(),
                            officialSourceUrl = varSourceUrl,
                            availabilityStatus = varStatus,
                            colours = colours
                        )
                    )
                }

                models.add(
                    OnlineModelDto(
                        stableId = mdlId,
                        manufacturerStableId = declaredMfgId,
                        name = mdlName,
                        vehicleCategory = formatCategoryLabel(rawCategory),
                        fuelType = fuelType,
                        launchYear = launchYear,
                        officialSourceUrl = officialProductUrl,
                        imageUrl = imageUrl,
                        imageSource = mdlObj.optString("imageSource", "$mfgName Official Specification").trim(),
                        imageLicenseInfo = mdlObj.optString("imageLicenseInfo", "Official / Dealer Supplied").trim(),
                        lastVerifiedDate = mdlVerified,
                        availabilityStatus = mdlStatus,
                        variants = variants
                    )
                )
            }

            manufacturers.add(
                OnlineManufacturerDto(
                    stableId = mfgId,
                    name = mfgName,
                    country = mfgObj.optString("country", "India").trim().ifBlank { "India" },
                    hasPetrol = mfgObj.optBoolean("hasPetrol", true),
                    hasElectric = mfgObj.optBoolean("hasElectric", false),
                    officialWebsite = officialWebsite,
                    sourceUrl = sourceUrl,
                    logoUrl = logoUrl,
                    logoLicenseInfo = mfgObj.optString("logoLicenseInfo", "Monogram / Dealer Supplied").trim(),
                    lastVerifiedDate = mfgVerified,
                    availabilityStatus = mfgStatus,
                    sortOrder = mfgObj.optInt("sortOrder", 100),
                    models = models
                )
            )
        }

        return OnlineCataloguePayload(
            schemaVersion = schemaVersion,
            catalogueVersion = catalogueVersion,
            publishedDate = publishedDate,
            lastVerifiedDate = lastVerifiedDate,
            manufacturers = manufacturers
        )
    }

    private fun JSONObject.requireNonBlank(key: String, contextLabel: String): String {
        val value = optString(key, "").trim()
        if (value.isBlank()) {
            throw CatalogueSyncException(
                SyncErrorType.INVALID_DATA,
                "Missing required field '$key' in $contextLabel."
            )
        }
        return value
    }

    private fun parseAvailability(raw: String, contextLabel: String): AvailabilityStatus {
        return when (raw.trim().lowercase(Locale.US)) {
            "available" -> AvailabilityStatus.AVAILABLE
            "discontinued" -> AvailabilityStatus.DISCONTINUED
            "upcoming" -> AvailabilityStatus.UPCOMING
            "unverified" -> AvailabilityStatus.UNVERIFIED
            else -> throw CatalogueSyncException(
                SyncErrorType.INVALID_DATA,
                "Invalid availabilityStatus '$raw' in $contextLabel."
            )
        }
    }

    private fun formatCategoryLabel(rawCategory: String): String = when (rawCategory) {
        "scooter" -> "Scooter"
        "motorcycle" -> "Motorcycle"
        "moped" -> "Moped"
        "electric scooter" -> "Electric Scooter"
        "electric motorcycle" -> "Electric Motorcycle"
        else -> "Two-Wheeler"
    }
}
