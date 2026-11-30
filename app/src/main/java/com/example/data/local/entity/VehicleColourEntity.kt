package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vehicle_colours",
    foreignKeys = [
        ForeignKey(
            entity = VehicleVariantEntity::class,
            parentColumns = ["id"],
            childColumns = ["variantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["variantId"]),
        Index(value = ["stableId"], unique = true)
    ]
)
data class VehicleColourEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stableId: String = "",
    val variantId: Long,
    val name: String,
    val hexCode: String = "#1F2937",
    val imageUrl: String = "",
    val localImagePath: String = "",
    val imageSource: String = "",
    val imageLicenseInfo: String = "Official / Dealer Supplied",
    val lastVerifiedDate: String = "2026-11-30",
    val catalogueVersion: Int = 1,
    val availabilityStatus: String = AvailabilityStatus.AVAILABLE.name,
    val futureMetadataJson: String = "",
    val isCustom: Boolean = false
)
