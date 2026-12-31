package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Expense
import com.example.data.Transaction
import com.example.repository.LicenseRepositoryImpl
import com.example.repository.LicenseValidationResult
import com.example.ui.ReportDateRangeHelper
import com.example.util.LicenseManager
import com.example.util.SecurityUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LicenseSecurityAndReportRobolectricTest {

    @Test
    fun `strict uppercase license validation rejects lowercase and blank keys`() {
        assertTrue(LicenseRepositoryImpl.isStrictUppercaseKey("KEY-AB12-CD34"))
        assertTrue(LicenseRepositoryImpl.isStrictUppercaseKey("AKSYA2026"))
        assertFalse(LicenseRepositoryImpl.isStrictUppercaseKey(""))
        assertFalse(LicenseRepositoryImpl.isStrictUppercaseKey("   "))
        assertFalse(LicenseRepositoryImpl.isStrictUppercaseKey("key-ab12"))
        assertFalse(LicenseRepositoryImpl.isStrictUppercaseKey("Key-AB12"))
        assertEquals("KEY-AB12-CD34", LicenseRepositoryImpl.normalizeUppercaseKey("  key-ab12-cd34 "))
    }

    @Test
    fun `repository finds lowercase and mixed case firebase keys case insensitively`() = runBlocking {
        val fakeClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val url = chain.request().url.toString()
                val body = when {
                    url.endsWith("/licenses/warkopedia.json") && chain.request().method == "GET" ->
                        """{"status":"AVAILABLE","expiry":"31/12/2030"}"""
                    url.endsWith("/licenses/warkopedia.json") && chain.request().method == "PATCH" ->
                        """{"status":"USED"}"""
                    url.endsWith("/licenses.json") ->
                        """{"WarkoMix":{"status":"AVAILABLE","expiry":"31/12/2030"}}"""
                    else -> "null"
                }
                okhttp3.Response.Builder()
                    .request(chain.request())
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(okhttp3.ResponseBody.create(null, body))
                    .build()
            }
            .build()

        val repo = LicenseRepositoryImpl(client = fakeClient, baseUrl = "https://mock.firebaseio.com")

        // Uppercase UI input "WARKOPEDIA" must find lowercase node "warkopedia"
        val checkResult = repo.checkLicenseStatus("WARKOPEDIA", "AKS-1111-2222-3333-4444")
        assertTrue(checkResult is LicenseValidationResult.Success)
        assertEquals("warkopedia", (checkResult as LicenseValidationResult.Success).resolvedKey)

        val activateResult = repo.verifyAndActivateLicense("WARKOPEDIA", "AKS-1111-2222-3333-4444")
        assertTrue(activateResult is LicenseValidationResult.Success)
        assertEquals("warkopedia", (activateResult as LicenseValidationResult.Success).resolvedKey)

        // Uppercase UI input "WARKOMIX" must also find mixed-case node "WarkoMix"
        val mixedResult = repo.checkLicenseStatus("WARKOMIX", "AKS-1111-2222-3333-4444")
        assertTrue(mixedResult is LicenseValidationResult.Success)
        assertEquals("WarkoMix", (mixedResult as LicenseValidationResult.Success).resolvedKey)
    }

    @Test
    fun `license manager keeps uppercase display key and preserves resolved sync key`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        LicenseManager.saveLicense(context, "yudi", "AKS-TEST-HWID", "")
        assertEquals("YUDI", LicenseManager.getSavedLicenseKey(context))
        assertEquals("YUDI", LicenseManager.getSyncLicenseKey(context))
        assertNull(LicenseManager.getSavedLicenseExpiry(context))

        LicenseManager.saveLicense(
            context = context,
            key = "WARKOPEDIA",
            hwid = "AKS-TEST-HWID",
            expiry = "31/12/2030",
            resolvedCloudKey = "warkopedia"
        )
        assertEquals("WARKOPEDIA", LicenseManager.getSavedLicenseKey(context))
        assertEquals("warkopedia", LicenseManager.getSyncLicenseKey(context))
        assertEquals("31/12/2030", LicenseManager.getSavedLicenseExpiry(context))
    }

    @Test
    fun `verifyAdminPin validates hashed pin only and ignores legacy raw pin`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear()
            .putString("custom_admin_pin_raw", "999999")
            .putString("custom_admin_pin_hash", SecurityUtils.hashPin("654321"))
            .commit()

        val viewModel = CashierViewModel(app)
        assertTrue(viewModel.verifyAdminPin("654321"))
        assertFalse(viewModel.verifyAdminPin("999999"))
        assertFalse(viewModel.verifyAdminPin("888888"))
    }

    @Test
    fun `report helper computes accurate daily recap profit and safe truncation`() {
        val dayCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = ReportDateRangeHelper.normalizeStartOfDay(dayCal.timeInMillis)
        val dayEnd = ReportDateRangeHelper.normalizeEndOfDayInclusive(dayCal.timeInMillis)

        val txs = listOf(
            Transaction(
                id = "TR-1",
                customerId = null,
                customerName = "Budi",
                totalAmount = 50000.0,
                paymentMethod = "CASH",
                paymentStatus = "LUNAS",
                paidAmount = 50000.0,
                timestamp = dayCal.timeInMillis
            ),
            Transaction(
                id = "TR-2",
                customerId = null,
                customerName = "Siti",
                totalAmount = 20000.0,
                paymentMethod = "PIUTANG",
                paymentStatus = "BELUM_LUNAS",
                paidAmount = 0.0,
                timestamp = dayCal.timeInMillis
            )
        )
        val expenses = listOf(
            Expense(
                id = 1,
                description = "Beli Es Batu",
                amount = 15000.0,
                timestamp = dayCal.timeInMillis
            )
        )

        val rows = ReportDateRangeHelper.buildDailyRecapRows(dayStart, dayEnd, txs, expenses)
        assertEquals(1, rows.size)
        assertEquals(2, rows[0].txCount)
        assertEquals(50000.0, rows[0].lunasSales, 0.01)
        assertEquals(15000.0, rows[0].expenseTotal, 0.01)
        assertEquals(35000.0, rows[0].netProfit, 0.01)

        assertEquals("Short", ReportDateRangeHelper.ellipsizeByCharCount("Short", 10))
        assertEquals("Very Lo...", ReportDateRangeHelper.ellipsizeByCharCount("Very Long Product Name", 10))
    }

    @Test
    fun `disabled login interface bypasses login screen and preserves existing license`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        assertFalse(LicenseManager.ENABLE_LOGIN_INTERFACE)
        assertFalse(com.example.util.LicenseHook.ENABLE_LOGIN_INTERFACE)

        // Unlicensed device still lands on DASHBOARD while login UI is disabled
        val unlicensedVm = CashierViewModel(app)
        assertEquals(Screen.DASHBOARD, unlicensedVm.currentScreen.value)
        unlicensedVm.navigateTo(Screen.LOGIN)
        assertEquals(Screen.DASHBOARD, unlicensedVm.currentScreen.value)
        assertTrue(unlicensedVm.checkLicenseValidity())

        // Already-licensed device keeps saved license and sync key intact
        LicenseManager.saveLicense(
            context = app,
            key = "WARKOPEDIA",
            hwid = "AKS-TEST-HWID",
            expiry = "31/12/2030",
            resolvedCloudKey = "warkopedia"
        )
        val licensedVm = CashierViewModel(app)
        assertEquals(Screen.DASHBOARD, licensedVm.currentScreen.value)
        assertTrue(LicenseManager.isLicensed(app))
        assertEquals("WARKOPEDIA", LicenseManager.getSavedLicenseKey(app))
        assertEquals("warkopedia", LicenseManager.getSyncLicenseKey(app))
    }
}
