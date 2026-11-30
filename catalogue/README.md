# SVANAM Motors — Authoritative Online Two-Wheeler Catalogue Feed

This directory hosts the free, versioned, HTTPS-served JSON catalogue used by **SVANAM Motors** (`SVANAM SOFTS`) for first-time catalogue setup and automatic 15-day background updates via Android WorkManager.

## Feed Files

1. **`catalogue_manifest.json`**
   Lightweight version check file (~400 bytes) polled before downloading the full dataset:
   - `schemaVersion` (`Int`): Feed format version (`1`).
   - `catalogueVersion` (`Int`): Monotonically increasing catalogue release number (currently `2`).
   - `publishedDate` (`YYYY-MM-DD`): Release date of this catalogue version.
   - `lastVerifiedDate` (`YYYY-MM-DD`): Last date entries were manually verified against official OEM materials.
   - `catalogueUrl` (`HTTPS URL`): Direct HTTPS URL to `svanam_two_wheeler_catalogue.json`.
   - `manufacturerCount`, `modelCount`, `variantCount`, `colourCount`: Informative summary counts.

2. **`svanam_two_wheeler_catalogue.json`**
   Authoritative catalogue feed containing verified Indian petrol and electric two-wheeler brands:
   - Top-level metadata: `schemaVersion`, `catalogueVersion`, `publishedDate`, `lastVerifiedDate`, `sourcePolicy`, `manufacturers[]`.
   - Each manufacturer: `id` (stable ID, e.g. `mfg_honda`), `name`, `country`, `hasPetrol`, `hasElectric`, `officialWebsite` (HTTPS), `sourceUrl` (HTTPS), `logoUrl`, `logoLicenseInfo`, `lastVerifiedDate`, `availabilityStatus`, `sortOrder`, `models[]`.
   - Each model: `id` (stable ID, e.g. `mdl_honda_activa_6g`), `manufacturerId` (matching parent `manufacturer.id`), `name`, `vehicleCategory` (`scooter`, `motorcycle`, `moped`, `electric scooter`, `electric motorcycle`), `fuelType`, `launchYear` (nullable integer where verified), `officialSourceUrl` (HTTPS), `imageUrl`, `imageSource`, `imageLicenseInfo`, `lastVerifiedDate`, `availabilityStatus` (`available`, `discontinued`, `upcoming`, `unverified`), `variants[]`.
   - Each variant: `id` (stable ID), `name`, `referenceExShowroomInr`, `specSummary`, `officialSourceUrl` (HTTPS), `availabilityStatus`, `colours[]`.
   - Each colour: `id` (stable ID), `name`, `hexCode`, `imageUrl`, `imageSource`, `imageLicenseInfo`, `availabilityStatus`.

## Hosted HTTPS URLs

- Manifest URL:
  `https://raw.githubusercontent.com/shrishailpujeri369/svanam-motors/main/catalogue/catalogue_manifest.json`
- Full Catalogue URL:
  `https://raw.githubusercontent.com/shrishailpujeri369/svanam-motors/main/catalogue/svanam_two_wheeler_catalogue.json`

*(Configured in `app/src/main/java/com/example/data/remote/CatalogueFeedConfig.kt`.)*

## How Updates Are Verified and Published in GitHub

1. **No Automated Scraping**: Entries are curated and verified manually against official manufacturer product pages and specifications. No brand is claimed to expose an official public API unless verified.
2. **Edit & Validate**:
   - Update only verified manufacturers, models, variants, colours, `availabilityStatus`, `officialSourceUrl`, `lastVerifiedDate`, and optional `launchYear`.
   - Always keep existing stable `id` values (`mfg_*`, `mdl_*`, `var_*`, `clr_*`) unchanged so local app updates preserve dealer-attached local logos/photos and custom child entries.
   - Ensure every non-empty URL uses `https://`.
   - Update counts and increment `catalogueVersion` (integer, e.g., `2` -> `3`) plus `publishedDate` and `lastVerifiedDate` in both `catalogue_manifest.json` and `svanam_two_wheeler_catalogue.json`.
3. **Commit & Push to `main`**:
   - Once pushed to GitHub (`main` branch), the `raw.githubusercontent.com` HTTPS endpoint serves the updated manifest and catalogue immediately.
   - Installed SVANAM Motors apps automatically detect `remoteVersion > localVersion` on their 15-day WorkManager schedule (or via **Settings → Catalogue Updates → Check for Updates**), validate the JSON strictly before touching Room, and upsert online records inside a single database transaction without modifying dealer-created entries, dealer pricing, customer data, or saved quotations.
