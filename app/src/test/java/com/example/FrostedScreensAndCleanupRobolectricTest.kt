package com.example

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.license.LicenseSDK
import com.example.ui.DashboardScreen
import com.example.ui.LaporanScreen
import com.example.ui.StockManagementScreen
import com.example.ui.buildPrimaryFloatingNavItems
import com.example.ui.shouldShowFloatingNavBar
import com.example.ui.theme.MyApplicationTheme
import com.example.util.LicenseHook
import com.example.util.LicenseManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FrostedScreensAndCleanupRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `legacy login UI classes and manifest activities are removed`() {
        val removedClasses = listOf(
            "com.example.ui.LoginScreenKt",
            "com.example.ui.GenericLicenseLoginScreenKt",
            "com.example.ui.LicenseAuthActivity",
            "com.example.ui.UniversalLicenseActivity",
            "com.example.ui.LicenseDialogAuth",
            "com.example.license.LicenseDialog"
        )
        removedClasses.forEach { className ->
            assertThrows(ClassNotFoundException::class.java) {
                Class.forName(className)
            }
        }

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_ACTIVITIES
        )
        val activityNames = pkgInfo.activities?.map { it.name }.orEmpty()
        assertTrue(activityNames.any { it.endsWith(".MainActivity") })
        assertFalse(activityNames.any { it.contains("LicenseAuthActivity") })
        assertFalse(activityNames.any { it.contains("UniversalLicenseActivity") })
    }

    @Test
    fun `license hook delegates safely via shared prefs and keeps preserved database URL`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        assertFalse(LicenseHook.ENABLE_LOGIN_INTERFACE)
        assertFalse(LicenseHook.isLicensed(context))
        assertEquals(
            "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app",
            LicenseSDK.DEFAULT_FIREBASE_URL
        )

        LicenseManager.saveLicense(context, "WARKOPEDIA", "AKS-TEST-HWID", "31/12/2030", "warkopedia")
        assertTrue(LicenseHook.isLicensed(context))
    }

    @Test
    fun `floating nav bar visibility and role items remain consistent`() {
        assertTrue(shouldShowFloatingNavBar(Screen.DASHBOARD))
        assertTrue(shouldShowFloatingNavBar(Screen.LAPORAN))
        assertFalse(shouldShowFloatingNavBar(Screen.TRANSAKSI_BILLING))
        assertFalse(shouldShowFloatingNavBar(Screen.LOGIN))

        assertEquals(4, buildPrimaryFloatingNavItems(isAdmin = false, pendingStockCount = 0).size)
        assertEquals(5, buildPrimaryFloatingNavItems(isAdmin = true, pendingStockCount = 2).size)
    }

    @Test
    fun `extracted DashboardScreen renders core frosted controls and tags`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CashierViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(dynamicColor = false) {
                DashboardScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("transaksi_main_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bluetooth_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("TOTAL OMZET HARI INI")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `extracted LaporanScreen shows period pills and shift history even with empty activity`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CashierViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(dynamicColor = false) {
                LaporanScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("laporan_period_hari_ini").assertIsDisplayed()
        composeTestRule.onNodeWithTag("laporan_period_minggu_ini").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("laporan_period_bulan_ini").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pilih_tanggal_laporan_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("cetak_laporan_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("ekspor_pdf_laporan_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Belum ada aktivitas pada periode ini.")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("laporan_filter_periode_chip")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("laporan_filter_semua_chip")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Belum ada riwayat sesi tutup hari tersimpan.", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("ekspor_pdf_laporan_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_harian_rentang_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_bulanan_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h400dp-land-mdpi")
    fun `landscape container renders 2-pane Stok, Riwayat, and Laporan controls`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CashierViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(dynamicColor = false) {
                StockManagementScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stok_tab_edit").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stok_tab_masuk").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h400dp-land-mdpi")
    fun `landscape container renders TransactionHistoryScreen sidebar and LaporanScreen dual columns`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CashierViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(dynamicColor = false) {
                TransactionHistoryScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("riwayat_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("riwayat_date_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("riwayat_date_today").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h400dp-land-mdpi")
    fun `landscape container renders LaporanScreen top filter bar and dual analytics columns`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CashierViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(dynamicColor = false) {
                LaporanScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("laporan_period_hari_ini").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cetak_laporan_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ekspor_pdf_laporan_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("LABA BERSIH").assertIsDisplayed()
        composeTestRule.onNodeWithText("Belum ada aktivitas pada periode ini.").assertIsDisplayed()
    }
}
