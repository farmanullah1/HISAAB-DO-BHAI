package com.example.core

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocaleHelperTest {

    @Test
    fun appLanguage_metadataAndLookupAreConsistent() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromNameOrDefault("en"))
        assertEquals(AppLanguage.URDU, AppLanguage.fromNameOrDefault("ur"))
        assertEquals(AppLanguage.ROMAN_URDU, AppLanguage.fromNameOrDefault("ur-Latn"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromNameOrDefault(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromNameOrDefault("unknown"))

        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertTrue(AppLanguage.URDU.isRtl)
        assertFalse(AppLanguage.ROMAN_URDU.isRtl)
    }

    @Test
    fun wrapContext_switchesStringsAndLayoutDirectionWithoutRecreation() {
        val base = ApplicationProvider.getApplicationContext<Context>()

        val enCtx = LocaleHelper.wrapContext(base, AppLanguage.ENGLISH)
        assertEquals(View.LAYOUT_DIRECTION_LTR, enCtx.resources.configuration.layoutDirection)
        assertEquals("Settings", enCtx.getString(R.string.settings_title))
        assertEquals("Expense", enCtx.getString(R.string.action_expense))

        val urCtx = LocaleHelper.wrapContext(base, AppLanguage.URDU)
        assertEquals(View.LAYOUT_DIRECTION_RTL, urCtx.resources.configuration.layoutDirection)
        assertEquals("ترتیبات", urCtx.getString(R.string.settings_title))
        assertEquals("خرچ", urCtx.getString(R.string.action_expense))

        val ruCtx = LocaleHelper.wrapContext(base, AppLanguage.ROMAN_URDU)
        assertEquals(View.LAYOUT_DIRECTION_LTR, ruCtx.resources.configuration.layoutDirection)
        assertEquals("Settings", ruCtx.getString(R.string.settings_title))
        assertEquals("Kharch", ruCtx.getString(R.string.action_expense))
    }
}
