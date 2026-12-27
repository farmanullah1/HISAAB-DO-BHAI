package com.example

import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.ui.charts.computeKarzBalanceTrajectory
import com.example.ui.components.ReceiptThumbnailCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V15GraphicsPerfTest {

    @Test
    fun karzTrajectory_tracksAdvanceRepaymentAndWriteOffWithoutNegativeFloor() {
        val events = listOf(
            DebtEventEntity(id = 1L, debtId = 9L, type = DebtEventType.ORIGINAL_ADVANCE, amountPaisa = 500_000L, dateEpochMs = 1_000L),
            DebtEventEntity(id = 2L, debtId = 9L, type = DebtEventType.ADDITIONAL_ADVANCE, amountPaisa = 200_000L, dateEpochMs = 2_000L),
            DebtEventEntity(id = 3L, debtId = 9L, type = DebtEventType.REPAYMENT, amountPaisa = 300_000L, dateEpochMs = 3_000L),
            DebtEventEntity(id = 4L, debtId = 9L, type = DebtEventType.WRITE_OFF, amountPaisa = 600_000L, dateEpochMs = 4_000L)
        )

        val points = computeKarzBalanceTrajectory(events, originalPrincipalPaisa = 500_000L)
        assertEquals(4, points.size)
        assertEquals(500_000L, points[0].remainingPaisa)
        assertEquals(700_000L, points[1].remainingPaisa)
        assertEquals(400_000L, points[2].remainingPaisa)
        assertEquals(0L, points[3].remainingPaisa)
    }

    @Test
    fun karzTrajectory_prependsOriginalPrincipalWhenOriginEventMissing() {
        val events = listOf(
            DebtEventEntity(id = 10L, debtId = 3L, type = DebtEventType.REPAYMENT, amountPaisa = 120_000L, dateEpochMs = 5_000L)
        )

        val points = computeKarzBalanceTrajectory(events, originalPrincipalPaisa = 300_000L)
        assertEquals(2, points.size)
        assertEquals(300_000L, points[0].remainingPaisa)
        assertEquals(180_000L, points[1].remainingPaisa)
    }

    @Test
    fun karzTrajectory_emptyEventsReturnsEmptyList() {
        assertTrue(computeKarzBalanceTrajectory(emptyList(), 100_000L).isEmpty())
    }

    @Test
    fun thumbnailCache_sampleSizePreservesSmallImagesAndDownsamplesLargeOnes() {
        assertEquals(1, ReceiptThumbnailCache.calculateInSampleSize(rawWidth = 120, rawHeight = 120, reqSize = 128))
        assertEquals(1, ReceiptThumbnailCache.calculateInSampleSize(rawWidth = 240, rawHeight = 240, reqSize = 128))
        assertEquals(4, ReceiptThumbnailCache.calculateInSampleSize(rawWidth = 600, rawHeight = 800, reqSize = 128))
        assertEquals(16, ReceiptThumbnailCache.calculateInSampleSize(rawWidth = 4096, rawHeight = 3072, reqSize = 128))
    }
}
