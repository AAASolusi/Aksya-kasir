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
}
