package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "receipt_attachments",
    indices = [Index("transactionId"), Index("warrantyExpiryEpochDay")]
)
data class ReceiptAttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val transactionId: Long,
    val localRelativePath: String,
    val mimeType: String = "image/jpeg",
    val fileSizeBytes: Long = 0L,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val warrantyItemName: String? = null,
    val vendorName: String? = null,
    val warrantyExpiryEpochDay: Long? = null,
    val warrantyReminderEnabled: Boolean = false,
    val linkedReminderId: Long? = null,
    val warrantyAlertLeadDays: Int = 14,
    val warrantyClaimStatus: String = "ACTIVE",
    val serviceLogNote: String = ""
)
