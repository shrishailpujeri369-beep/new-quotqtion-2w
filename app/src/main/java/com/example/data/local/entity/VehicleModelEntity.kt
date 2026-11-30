package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vehicle_models",
    foreignKeys = [
        ForeignKey(
            entity = ManufacturerEntity::class,
            parentColumns = ["id"],
            childColumns = ["manufacturerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["manufacturerId"]),
        Index(value = ["stableId"], unique = true)
    ]
)
data class VehicleModelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stableId: String = "",
    val manufacturerId: Long,
    val name: String,
    val vehicleType: String, // scooter, motorcycle, moped, electric scooter, electric motorcycle
    val fuelType: String, // Petrol, Electric, CNG / Petrol
    val launchYear: Int? = null,
    val officialProductUrl: String = "",
    val sourceUrl: String = "",
    val imageUrl: String = "",
    val localImagePath: String = "",
    val imageSource: String = "Official Manufacturer Specification",
    val imageLicenseInfo: String = "Official / Dealer Supplied",
    val lastVerifiedDate: String = "2026-11-30",
    val catalogueVersion: Int = 1,
    val availabilityStatus: String = AvailabilityStatus.AVAILABLE.name,
    val futureMetadataJson: String = "",
    val isCustom: Boolean = false
)
