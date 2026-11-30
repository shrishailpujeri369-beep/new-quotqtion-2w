package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "follow_ups",
    foreignKeys = [
        ForeignKey(
            entity = QuotationEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["quotationId"]), Index(value = ["scheduledDateMillis"])]
)
data class FollowUpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationId: Long,
    val customerName: String,
    val customerMobile: String,
    val vehicleSummary: String,
    val quotationAmount: Double = 0.0,
    val scheduledDateMillis: Long,
    val status: String = FollowUpStatus.PENDING.name,
    val notes: String = "",
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
