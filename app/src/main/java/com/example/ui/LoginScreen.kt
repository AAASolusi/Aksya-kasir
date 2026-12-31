package com.example.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import com.example.CashierViewModel
import com.example.R
import com.example.repository.LicenseRepositoryImpl
import com.example.repository.LicenseValidationResult
import com.example.util.LicenseManager

/**
 * LoginScreen di aplikasi ini sekarang menggunakan [GenericLicenseLoginScreen] yang terpisah secara modular.
 * Ini membuat visual / antarmuka login benar-benar terisolasi dari logika ViewModel aplikasi kasir ini,
 * sehingga siap disalin dan dipakai di proyek Android lain.
 */
@Composable
fun LoginScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current

    // Retrieve unique hardware ID
    val deviceHwid = remember { LicenseManager.getDeviceHWID(context) }

    // Check if redirected due to license expiration or remote revocation
    val initialExpiredMsg = remember {
        if (LicenseManager.wasLicenseExpired(context)) {
            val expDate = LicenseManager.getExpiredDate(context)
            if (expDate.isNotBlank()) {
                "Lisensi Expired! Masa aktif lisensi Anda telah habis pada $expDate. Silakan perpanjang lisensi Anda untuk melanjutkan penggunaan kasir."
            } else {
                "Lisensi Expired! Masa aktif lisensi Anda telah berakhir. Silakan perpanjang lisensi Anda untuk membuka akses kasir."
            }
        } else {
            val prefs = context.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE)
            val revReason = prefs.getString("revocation_reason", null)
            if (!revReason.isNullOrBlank()) {
                prefs.edit().remove("revocation_reason").apply()
                revReason
            } else null
        }
    }

    GenericLicenseLoginScreen(
        deviceHwid = deviceHwid,
        initialErrorMessage = initialExpiredMsg,
        appName = "Aksya Kasir Pro",
        appSubtitle = "Lisensi Aplikasi & Proteksi Perangkat",
        appFooter = "Aksya Kasir Engine v${BuildConfig.VERSION_NAME} • Powered by AAA Solusi",
        telegramAdminUrl = "https://t.me/sunriseindonesia1",
        logoDrawableResId = R.drawable.ic_cashier_logo,
        onVerifyAndActivate = { inputKey ->
            val repository = LicenseRepositoryImpl.getInstance()
            val result = repository.verifyAndActivateLicense(inputKey, deviceHwid)
            
            // Map LicenseValidationResult to GenericLicenseResult
            when (result) {
                is LicenseValidationResult.Success -> {
                    LicenseManager.saveLicense(
                        context,
                        inputKey.trim(),
                        deviceHwid,
                        result.expiry,
                        resolvedCloudKey = result.resolvedKey
                    )
                    // Instantly restore custom PIN hashes if returned by license server
                    if (!result.adminPinHash.isNullOrBlank() || !result.kasirPinHash.isNullOrBlank()) {
                        val sp = context.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                        val ed = sp.edit()
                        if (!result.adminPinHash.isNullOrBlank()) ed.putString("custom_admin_pin_hash", result.adminPinHash)
                        if (!result.kasirPinHash.isNullOrBlank()) ed.putString("custom_kasir_pin_hash", result.kasirPinHash)
                        ed.remove("custom_admin_pin_raw")
                        ed.remove("custom_kasir_pin_raw")
                        ed.apply()
                    }
                    GenericLicenseResult.Success(result.expiry)
                }
                is LicenseValidationResult.Revoked -> {
                    GenericLicenseResult.Failure(result.message)
                }
                is LicenseValidationResult.UsedOnOtherDevice -> {
                    GenericLicenseResult.Failure(result.message)
                }
                is LicenseValidationResult.NotFound -> {
                    GenericLicenseResult.Failure(result.message)
                }
                is LicenseValidationResult.Error -> {
                    GenericLicenseResult.Failure(result.message)
                }
            }
        },
        onActivationSuccess = { expiryDate ->
            val expiryInfo = if (expiryDate.isNotBlank()) " s/d $expiryDate" else ""
            Toast.makeText(
                context,
                "Lisensi Aktif$expiryInfo",
                Toast.LENGTH_LONG
            ).show()
            viewModel.syncLicenseToGoogleSheet()
            viewModel.syncLicenseWithFirebase()
            viewModel.syncLicenseToFirebase { success, _ ->
                if (success) {
                    viewModel.restoreAllDataFromFirebase()
                }
            }
            viewModel.resetNavigationToDashboard()
        },
        modifier = Modifier.fillMaxSize()
    )
}
