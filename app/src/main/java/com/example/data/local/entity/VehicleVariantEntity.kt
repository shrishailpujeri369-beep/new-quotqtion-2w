package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vehicle_variants",
    foreignKeys = [
        ForeignKey(
            entity = VehicleModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["modelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["modelId"]),
        Index(value = ["stableId"], unique = true)
    ]
)
data class VehicleVariantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stableId: String = "",
    val modelId: Long,
    val name: String,
    val referenceExShowroomInr: Double = 0.0,
    val specSummary: String = "",
    val sourceUrl: String = "",
    val lastVerifiedDate: String = "2026-11-30",
    val catalogueVersion: Int = 1,
    val availabilityStatus: String = AvailabilityStatus.AVAILABLE.name,
    val futureMetadataJson: String = "",
    val isCustom: Boolean = false
)
