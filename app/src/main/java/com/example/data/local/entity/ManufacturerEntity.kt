package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "manufacturers",
    indices = [Index(value = ["stableId"], unique = true)]
)
data class ManufacturerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stableId: String = "",
    val name: String,
    val country: String = "India",
    val hasPetrol: Boolean = true,
    val hasElectric: Boolean = false,
    val officialWebsite: String = "",
    val sourceUrl: String = "",
    val logoUrl: String = "",
    val localLogoPath: String = "",
    val logoLicenseInfo: String = "Monogram / Dealer Supplied",
    val lastVerifiedDate: String = "2026-11-30",
    val catalogueVersion: Int = 1,
    val availabilityStatus: String = AvailabilityStatus.AVAILABLE.name,
    val futureMetadataJson: String = "",
    val isCustom: Boolean = false,
    val sortOrder: Int = 100
)
