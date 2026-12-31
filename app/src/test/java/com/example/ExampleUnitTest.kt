package com.example

import com.example.util.LicenseManager
import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testLicenseExpiryCalculation_pastDateIsExpired() {
        val pastDate = "01/01/2020"
        assertTrue(LicenseManager.isDateExpired(pastDate))
        val remaining = LicenseManager.getRemainingDays(pastDate)
        assertEquals(0L, remaining)
    }

    @Test
    fun testLicenseExpiryCalculation_futureDateNotExpired() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 30)
        val futureDateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)

        assertFalse(LicenseManager.isDateExpired(futureDateStr))
        val remaining = LicenseManager.getRemainingDays(futureDateStr)
        assertNotNull(remaining)
        assertTrue(remaining!! >= 29L)
    }

    @Test
    fun testLicenseExpiryCalculation_nearExpiry() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 3)
        val nearExpiryStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)

        assertFalse(LicenseManager.isDateExpired(nearExpiryStr))
        val remaining = LicenseManager.getRemainingDays(nearExpiryStr)
        assertNotNull(remaining)
        assertTrue(remaining in 1L..4L)
    }

    @Test
    fun testStockAdjustmentCalculations_reduction() {
        val currentStock = 20
        val targetStock = 17
        val diff = targetStock - currentStock
        assertEquals(-3, diff)

        val diffSign = if (diff > 0) "+$diff" else "$diff"
        assertEquals("-3", diffSign)

        val price = 15000.0
        val financialImpact = diff * price
        assertEquals(-45000.0, financialImpact, 0.001)

        val accumulatedStock = (currentStock + diff).coerceAtLeast(0)
        assertEquals(17, accumulatedStock)
    }

    @Test
    fun testStockAdjustmentCalculations_addition() {
        val currentStock = 10
        val targetStock = 15
        val diff = targetStock - currentStock
        assertEquals(5, diff)

        val diffSign = if (diff > 0) "+$diff" else "$diff"
        assertEquals("+5", diffSign)

        val accumulatedStock = (currentStock + diff).coerceAtLeast(0)
        assertEquals(15, accumulatedStock)
    }

    @Test
    fun testStockAdjustmentCalculations_clampedToZero() {
        val currentStock = 3
        val delta = -10 // larger reduction than available stock
        val clampedStock = (currentStock + delta).coerceAtLeast(0)
        assertEquals(0, clampedStock)
    }
}
