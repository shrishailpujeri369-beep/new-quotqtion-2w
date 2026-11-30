package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit non-destructive Room migrations preserving all existing catalogue items,
 * customers, quotations, follow-ups, settings, and generated PDF references across updates.
 */
object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Manufacturers: stableId, sourceUrl, logos, versioning, future metadata
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN stableId TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN sourceUrl TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN logoUrl TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN localLogoPath TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN logoLicenseInfo TEXT NOT NULL DEFAULT 'Monogram / Dealer Supplied'")
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN catalogueVersion INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE manufacturers ADD COLUMN futureMetadataJson TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE manufacturers SET stableId = 'mfg_' || id, sourceUrl = officialWebsite WHERE stableId = ''")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_manufacturers_stableId ON manufacturers(stableId)")

            // Vehicle Models: stableId, sourceUrl, license info, versioning, future metadata
            db.execSQL("ALTER TABLE vehicle_models ADD COLUMN stableId TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE vehicle_models ADD COLUMN sourceUrl TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE vehicle_models ADD COLUMN imageLicenseInfo TEXT NOT NULL DEFAULT 'Official / Dealer Supplied'")
            db.execSQL("ALTER TABLE vehicle_models ADD COLUMN catalogueVersion INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE vehicle_models ADD COLUMN futureMetadataJson TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE vehicle_models SET stableId = 'mdl_' || id, sourceUrl = officialProductUrl WHERE stableId = ''")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_vehicle_models_stableId ON vehicle_models(stableId)")

            // Vehicle Variants: stableId, sourceUrl, versioning, future metadata
            db.execSQL("ALTER TABLE vehicle_variants ADD COLUMN stableId TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE vehicle_variants ADD COLUMN sourceUrl TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE vehicle_variants ADD COLUMN catalogueVersion INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE vehicle_variants ADD COLUMN futureMetadataJson TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE vehicle_variants SET stableId = 'var_' || id WHERE stableId = ''")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_vehicle_variants_stableId ON vehicle_variants(stableId)")

            // Vehicle Colours: stableId, imageSource, imageLicenseInfo, lastVerifiedDate, versioning, future metadata
            db.execSQL("ALTER TABLE vehicle_colours ADD COLUMN stableId TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE vehicle_colours ADD COLUMN imageSource TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE vehicle_colours ADD COLUMN imageLicenseInfo TEXT NOT NULL DEFAULT 'Official / Dealer Supplied'")
            db.execSQL("ALTER TABLE vehicle_colours ADD COLUMN lastVerifiedDate TEXT NOT NULL DEFAULT '2026-11-30'")
            db.execSQL("ALTER TABLE vehicle_colours ADD COLUMN catalogueVersion INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE vehicle_colours ADD COLUMN futureMetadataJson TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE vehicle_colours SET stableId = 'clr_' || id WHERE stableId = ''")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_vehicle_colours_stableId ON vehicle_colours(stableId)")

            // Dealer Settings: activeCatalogueVersion
            db.execSQL("ALTER TABLE dealer_settings ADD COLUMN activeCatalogueVersion INTEGER NOT NULL DEFAULT 1")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2
    )
}
