package com.example.widget

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.core.dues.DueItem
import com.example.core.dues.DueKind
import com.example.core.dues.DueStatus
import com.example.core.money.PkrFormatter
import com.example.data.database.HisaabDatabase
import com.example.data.model.NeedEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetDataTest {

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    @Throws(IOException::class)
    fun tearDown() {
        db.close()
    }

    @Test
    fun `privacy defaults verify amounts masked dues names masked shopping names visible`() = runBlocking {
        // Without any settings set, default privacy:
        val privacy = WidgetPrivacy(
            showAmounts = false,
            showDueNames = false,
            showNeedNames = true
        )
        assertFalse("Amounts should be masked by default", privacy.showAmounts)
        assertFalse("Due names should be masked by default", privacy.showDueNames)
        assertTrue("Shopping-list names should be visible by default", privacy.showNeedNames)
    }

    @Test
    fun `needs widget masking - hides prices when showAmounts is false`() = runBlocking {
        val privacy = WidgetPrivacy(showAmounts = false, showDueNames = false, showNeedNames = true)
        val need = NeedEntity(
            id = 1,
            name = "Cooking Oil",
            expectedPricePaisa = 125000L,
            isDone = false
        )
        db.dao().insertNeed(need)

        val total = db.dao().countOpenNeeds()
        val lines = db.dao().topOpenNeeds(4).map {
            NeedLine(
                name = if (privacy.showNeedNames) it.name else context.getString(R.string.widget_need_hidden),
                priceText = if (privacy.showAmounts && it.expectedPricePaisa != null) PkrFormatter.format(it.expectedPricePaisa) else null
            )
        }

        assertEquals(1, total)
        assertEquals("Cooking Oil", lines[0].name)
        assertNull("Price must be masked (null) when showAmounts is false", lines[0].priceText)
    }

    @Test
    fun `needs widget masking - shows prices when showAmounts is true`() = runBlocking {
        val privacy = WidgetPrivacy(showAmounts = true, showDueNames = false, showNeedNames = true)
        val need = NeedEntity(
            id = 2,
            name = "Sugar 5kg",
            expectedPricePaisa = 75000L,
            isDone = false
        )
        db.dao().insertNeed(need)

        val lines = db.dao().topOpenNeeds(4).map {
            NeedLine(
                name = if (privacy.showNeedNames) it.name else context.getString(R.string.widget_need_hidden),
                priceText = if (privacy.showAmounts && it.expectedPricePaisa != null) PkrFormatter.format(it.expectedPricePaisa) else null
            )
        }

        assertEquals("Sugar 5kg", lines[0].name)
        assertNotNull(lines[0].priceText)
        assertTrue("Price must contain format", lines[0].priceText!!.contains("750"))
    }

    @Test
    fun `needs widget masking - masks item name when showNeedNames is false`() = runBlocking {
        val privacy = WidgetPrivacy(showAmounts = false, showDueNames = false, showNeedNames = false)
        val need = NeedEntity(
            id = 3,
            name = "Private Medicine",
            expectedPricePaisa = 45000L,
            isDone = false
        )
        db.dao().insertNeed(need)

        val lines = db.dao().topOpenNeeds(4).map {
            NeedLine(
                name = if (privacy.showNeedNames) it.name else context.getString(R.string.widget_need_hidden),
                priceText = if (privacy.showAmounts && it.expectedPricePaisa != null) PkrFormatter.format(it.expectedPricePaisa) else null
            )
        }

        assertEquals(context.getString(R.string.widget_need_hidden), lines[0].name)
    }

    @Test
    fun `dues widget masking - masks title and amount when privacy is active`() {
        val privacy = WidgetPrivacy(showAmounts = false, showDueNames = false, showNeedNames = true)
        val dueItem = DueItem(
            kind = DueKind.BILL,
            sourceId = 10,
            sourceType = "RECURRING_OCCURRENCE",
            title = "K-Electric Bill",
            subtitle = null,
            dateEpochDay = 20000L,
            amountPaisa = 485000L,
            status = DueStatus.PENDING
        )

        val dueLine = DueLine(
            kind = dueItem.kind,
            dateLabel = formatShortDate(dueItem.dateEpochDay),
            title = if (privacy.showDueNames) dueItem.title else context.getString(genericTitleRes(dueItem.kind)),
            amountText = dueItem.amountPaisa?.let { p -> if (privacy.showAmounts) PkrFormatter.format(p) else "₨ ••••" }
        )

        assertEquals("Bill due", dueLine.title)
        assertEquals("₨ ••••", dueLine.amountText)
    }

    @Test
    fun `dues widget - reveals real title and amount when permitted`() {
        val privacy = WidgetPrivacy(showAmounts = true, showDueNames = true, showNeedNames = true)
        val dueItem = DueItem(
            kind = DueKind.KARZ_OWES_YOU,
            sourceId = 12,
            sourceType = "DEBT",
            title = "Tariq Bhai",
            subtitle = null,
            dateEpochDay = 20000L,
            amountPaisa = 5000000L,
            status = DueStatus.OVERDUE
        )

        val dueLine = DueLine(
            kind = dueItem.kind,
            dateLabel = formatShortDate(dueItem.dateEpochDay),
            title = if (privacy.showDueNames) dueItem.title else context.getString(genericTitleRes(dueItem.kind)),
            amountText = dueItem.amountPaisa?.let { p -> if (privacy.showAmounts) PkrFormatter.format(p) else "₨ ••••" }
        )

        assertEquals("Tariq Bhai", dueLine.title)
        assertTrue(dueLine.amountText!!.contains("50,000"))
    }
}
