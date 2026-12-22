package com.example.core.finance

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.repository.AppPreferencesStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeHeroMetricsCalculatorTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 3, 5) // Early in month: calendar month = Mar 1..5; 30d = Feb 4..Mar 5

    private fun epoch(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).toInstant(zone).toEpochMilli()

    private fun item(
        id: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long? = null,
        toAccountId: Long? = null,
        date: LocalDate = today,
        voidedAtEpochMs: Long? = null
    ) = TransactionItem(
        transaction = TransactionEntity(
            id = id,
            type = type,
            amountPaisa = amountPaisa,
            fromAccountId = fromAccountId,
            toAccountId = toAccountId,
            dateEpochMs = epoch(date),
            voidedAtEpochMs = voidedAtEpochMs
        ),
        categoryName = null,
        categoryIconKey = null,
        categoryColorHex = null,
        fromAccountName = null,
        toAccountName = null
    )

    @Test
    fun calendarMonth_vs_rolling30Days_includesDifferentWindows() {
        val txs = listOf(
            // Inside rolling 30d (Feb 15) but before calendar month start (Mar 1)
            item(1, TransactionType.INCOME, 50_000L, toAccountId = 1L, date = LocalDate.of(2026, 2, 15)),
            item(2, TransactionType.EXPENSE, 12_000L, fromAccountId = 1L, date = LocalDate.of(2026, 2, 20)),
            // Inside both windows (Mar 2)
            item(3, TransactionType.INCOME, 30_000L, toAccountId = 1L, date = LocalDate.of(2026, 3, 2)),
            item(4, TransactionType.EXPENSE, 8_000L, fromAccountId = 2L, date = LocalDate.of(2026, 3, 4)),
            // Too old even for 30 days (Jan 25)
            item(5, TransactionType.EXPENSE, 99_000L, fromAccountId = 1L, date = LocalDate.of(2026, 1, 25)),
            // Voided transaction inside calendar month (must be excluded)
            item(6, TransactionType.EXPENSE, 77_000L, fromAccountId = 1L, date = LocalDate.of(2026, 3, 3), voidedAtEpochMs = 1L),
            // Transfers must not count as income/expense
            item(7, TransactionType.TRANSFER, 25_000L, fromAccountId = 1L, toAccountId = 2L, date = LocalDate.of(2026, 3, 3))
        )

        val calAll = HomeHeroMetricsCalculator.computeFlowSummary(
            transactions = txs,
            window = HeroDateWindow.CALENDAR_MONTH,
            accountId = null,
            today = today,
            zoneId = zone
        )
        assertEquals(30_000L, calAll.incomePaisa)
        assertEquals(8_000L, calAll.expensePaisa)

        val rollingAll = HomeHeroMetricsCalculator.computeFlowSummary(
            transactions = txs,
            window = HeroDateWindow.ROLLING_30_DAYS,
            accountId = null,
            today = today,
            zoneId = zone
        )
        assertEquals(80_000L, rollingAll.incomePaisa)
        assertEquals(20_000L, rollingAll.expensePaisa)

        // Scoped to wallet 1 under rolling 30d: wallet 1 had +50k/+30k income, -12k expense (not -8k on wallet 2)
        val rollingWallet1 = HomeHeroMetricsCalculator.computeFlowSummary(
            transactions = txs,
            window = HeroDateWindow.ROLLING_30_DAYS,
            accountId = 1L,
            today = today,
            zoneId = zone
        )
        assertEquals(80_000L, rollingWallet1.incomePaisa)
        assertEquals(12_000L, rollingWallet1.expensePaisa)
    }

    @Test
    fun appPreferencesStore_defaultsToCalendarMonth_andPersistsRolling30Days() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val store = AppPreferencesStore(context)
        assertEquals(HeroDateWindow.CALENDAR_MONTH, store.heroDateWindow.first())

        store.setHeroDateWindow(HeroDateWindow.ROLLING_30_DAYS)
        assertEquals(HeroDateWindow.ROLLING_30_DAYS, store.heroDateWindow.first())

        // Simulate restore/reload from SharedPreferences
        val secondStore = AppPreferencesStore(context)
        assertEquals(HeroDateWindow.ROLLING_30_DAYS, secondStore.heroDateWindow.first())
    }
}
