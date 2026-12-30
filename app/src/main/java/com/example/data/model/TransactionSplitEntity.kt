package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Multi-category allocation line attached to a single parent [TransactionEntity].
 * Parent transaction retains the true wallet debit/credit amount and bank fingerprint.
 * Introduced in Room schema v14.
 */
@Entity(
    tableName = "transaction_splits",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("transactionId"),
        Index("categoryId")
    ]
)
data class TransactionSplitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val transactionId: Long,
    val categoryId: Long,
    val amountPaisa: Long,
    val note: String = ""
)
