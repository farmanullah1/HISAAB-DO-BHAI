package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Hisaab Do Bhai", appName)
  }

  @Test
  fun `prayerViewModel can be instantiated by AndroidViewModelFactory`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    val prayerViewModel = factory.create(com.example.ui.prayer.PrayerViewModel::class.java)
    org.junit.Assert.assertNotNull(prayerViewModel)
  }

  @Test
  fun `hisaabViewModel can be instantiated by AndroidViewModelFactory`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    val hisaabViewModel = factory.create(com.example.ui.viewmodel.HisaabViewModel::class.java)
    org.junit.Assert.assertNotNull(hisaabViewModel)
  }
}
