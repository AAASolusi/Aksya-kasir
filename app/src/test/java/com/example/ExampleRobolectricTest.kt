package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Aksya Kasir", appName)
  }

  @Test
  fun `viewModel and mainActivity initialize without crash`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = CashierViewModel(app)
    Thread.sleep(300)
    shadowOf(Looper.getMainLooper()).idle()
    assertNotNull(viewModel.lastSalesResetTimestamp.value)
    assertNotNull(viewModel.productSalesStats.value)
    assertNotNull(viewModel.storeConfig.value)

    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      shadowOf(Looper.getMainLooper()).idle()
      scenario.onActivity { activity ->
        assertNotNull(activity)
      }
    }
  }

  @Test
  fun `monthly bounds and 1 to 90 day range and multi page pdf generation`() {
    // 1. Test October 2026 (31 days) & November 2026 (30 days)
    val octCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.OCTOBER, 27, 13, 51, 0)
    }
    val (octStart, octEnd) = com.example.ui.ReportDateRangeHelper.getFullMonthBounds(octCal.timeInMillis)
    assertEquals(31, com.example.ui.ReportDateRangeHelper.calculateInclusiveDays(octStart, octEnd))

    val novCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 15, 10, 0, 0)
    }
    val (novStart, novEnd) = com.example.ui.ReportDateRangeHelper.getFullMonthBounds(novCal.timeInMillis)
    assertEquals(30, com.example.ui.ReportDateRangeHelper.calculateInclusiveDays(novStart, novEnd))

    // 2. Test clamping date range to max 90 days
    val startMillis = com.example.ui.ReportDateRangeHelper.normalizeStartOfDay(octStart)
    val overLimitEnd = java.util.Calendar.getInstance().apply {
      timeInMillis = startMillis
      add(java.util.Calendar.DAY_OF_MONTH, 120)
    }.timeInMillis
    val (clampedStart, clampedEnd) = com.example.ui.ReportDateRangeHelper.clampRangeToMaxDays(startMillis, overLimitEnd)
    assertEquals(90, com.example.ui.ReportDateRangeHelper.calculateInclusiveDays(clampedStart, clampedEnd))

    // 3. Test full monthly daily recap rows (31 days) & multi-page PDF generation with 60 transactions
    val sampleTxs = (1..60).map { i ->
      val dayOffset = (i - 1) % 31
      val ts = java.util.Calendar.getInstance().apply {
        timeInMillis = octStart
        add(java.util.Calendar.DAY_OF_MONTH, dayOffset)
        add(java.util.Calendar.HOUR_OF_DAY, 10)
      }.timeInMillis
      com.example.data.Transaction(
        id = "TR-202610-$i",
        customerId = null,
        customerName = "Pelanggan $i",
        totalAmount = 25000.0,
        paymentMethod = "CASH",
        paymentStatus = "LUNAS",
        paidAmount = 25000.0,
        timestamp = ts
      )
    }
    val recapRows = com.example.ui.ReportDateRangeHelper.buildDailyRecapRows(octStart, octEnd, sampleTxs, emptyList())
    assertEquals(31, recapRows.size)
    assertEquals(60, recapRows.sumOf { it.txCount })

    val estimatedPages = com.example.ui.ReportDateRangeHelper.estimatePdfPageCount(
      isMonthly = true,
      dailyRowCount = recapRows.size,
      activityCount = sampleTxs.size
    )
    org.junit.Assert.assertTrue("Monthly PDF with 31 daily rows + 60 txs must span multiple pages", estimatedPages >= 2)
  }
}

