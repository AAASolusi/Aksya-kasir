package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.BuildConfig
import com.example.R
import com.example.repository.LicenseRepositoryImpl
import com.example.repository.LicenseValidationResult
import com.example.util.LicenseManager

/**
 * LicenseAuthActivity
 * Standalone Activity untuk otentikasi dan aktivasi lisensi.
 * Dapat dipanggil langsung melalui Intent dari Activity lain, Java, Kotlin, maupun Smali.
 */
class LicenseAuthActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val context = this
        val deviceHwid = LicenseManager.getDeviceHWID(context)

        val initialExpiredMsg = if (LicenseManager.wasLicenseExpired(context)) {
            val expDate = LicenseManager.getExpiredDate(context)
            if (expDate.isNotBlank()) {
                "Lisensi Expired! Masa aktif lisensi telah habis pada $expDate. Silakan perpanjang lisensi Anda."
            } else {
                "Lisensi Expired! Masa aktif lisensi Anda telah berakhir. Silakan perpanjang lisensi Anda."
            }
        } else {
            val prefs = context.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE)
            val revReason = prefs.getString("revocation_reason", null)
            if (!revReason.isNullOrBlank()) {
                prefs.edit().remove("revocation_reason").apply()
                revReason
            } else null
        }

        setContent {
            GenericLicenseLoginScreen(
                deviceHwid = deviceHwid,
                initialErrorMessage = initialExpiredMsg,
                appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Aksya Kasir Pro",
                appSubtitle = intent.getStringExtra(EXTRA_APP_SUBTITLE) ?: "Lisensi Aplikasi & Proteksi Perangkat",
                appFooter = intent.getStringExtra(EXTRA_APP_FOOTER) ?: "Aksya Kasir Engine v${BuildConfig.VERSION_NAME} • Powered by AAA Solusi",
                telegramAdminUrl = intent.getStringExtra(EXTRA_TELEGRAM_URL) ?: "https://t.me/sunriseindonesia1",
                logoDrawableResId = R.drawable.ic_cashier_logo,
                onVerifyAndActivate = { inputKey ->
                    val repository = LicenseRepositoryImpl.getInstance()
                    val result = repository.verifyAndActivateLicense(inputKey, deviceHwid)

                    when (result) {
                        is LicenseValidationResult.Success -> {
                            LicenseManager.saveLicense(
                                context,
                                inputKey.trim(),
                                deviceHwid,
                                result.expiry,
                                resolvedCloudKey = result.resolvedKey
                            )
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
                        "Lisensi Berhasil Diaktifkan$expiryInfo",
                        Toast.LENGTH_LONG
                    ).show()

                    // Beri tahu activity pemanggil bahwa aktivasi berhasil
                    setResult(Activity.RESULT_OK)

                    // Jika ada target activity yang ingin langsung dibuka setelah aktivasi
                    val targetClass = intent.getStringExtra(EXTRA_TARGET_ACTIVITY)
                    if (!targetClass.isNullOrBlank()) {
                        try {
                            val clazz = Class.forName(targetClass)
                            val nextIntent = Intent(context, clazz)
                            startActivity(nextIntent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    finish()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    companion object {
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_APP_SUBTITLE = "extra_app_subtitle"
        const val EXTRA_APP_FOOTER = "extra_app_footer"
        const val EXTRA_TELEGRAM_URL = "extra_telegram_url"
        const val EXTRA_FIREBASE_URL = "extra_firebase_url"
        const val EXTRA_TARGET_ACTIVITY = "extra_target_activity"

        const val DEFAULT_FIREBASE_URL = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

        @JvmStatic
        fun start(context: Context, targetActivityClass: Class<*>? = null) {
            val intent = Intent(context, LicenseAuthActivity::class.java)
            if (targetActivityClass != null) {
                intent.putExtra(EXTRA_TARGET_ACTIVITY, targetActivityClass.name)
            }
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
