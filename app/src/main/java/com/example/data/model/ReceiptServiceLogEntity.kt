package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Dated repair/service/claim timeline entry attached to a [ReceiptAttachmentEntity].
 * Introduced in Room schema v13.
 */
@Entity(
    tableName = "receipt_service_logs",
    foreignKeys = [
        ForeignKey(
            entity = ReceiptAttachmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["receiptId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("receiptId"),
        Index("epochDay")
    ]
)
data class ReceiptServiceLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val receiptId: Long,
    val epochDay: Long,
    val status: String = "SERVICED",
    val note: String = "",
    val costPaisa: Long = 0L,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
