package com.example.license

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.repository.LicenseRepository
import com.example.repository.LicenseRepositoryImpl
import com.example.repository.LicenseValidationResult
import com.example.ui.LicenseAuthActivity
import com.example.util.LicenseExpiryManager
import com.example.util.LicenseManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ====================================================================================
 * AKSYA LICENSE SDK - MODUL LISENSI & PROTEKSI PERANGKAT UNTUK APLIKASI BARU
 * ====================================================================================
 * 
 * Modul terpadu untuk inisialisasi, verifikasi Firebase, UI aktivasi, dan pemantau 24 jam.
 * 
 * ALUR SISTEM:
 * 1. Saat aplikasi pertama kali dibuka -> Sistem membaca HWID perangkat unik & mengecek lisensi lokal + Firebase.
 * 2. Jika lisensi belum diisi / tidak valid -> Menampilkan form aktivasi dengan pesan status informatif.
 * 3. Jika aktivasi berhasil / lisensi valid -> Dashboard utama dibuka & Timer 24 Jam aktif di background
 *    untuk memantau tanggal kedaluwarsa lisensi secara berkala.
 * 
 * CARA PAKAI DI APLIKASI BARU:
 * ------------------------------------------------------------------------------------
 * 1. Di Application.onCreate():
 *       LicenseSDK.init(this)
 * 
 * 2. Di MainActivity.onCreate():
 *       LicenseSDK.enforceLicense(this) {
 *           // Kode membuka Dashboard / Halaman Utama aplikasi Anda
 *       }
 * ====================================================================================
 */
object LicenseSDK {
    private const val TAG = "LicenseSDK"
    const val DEFAULT_FIREBASE_URL = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"
    private val sdkScope = CoroutineScope(Dispatchers.Main)
    private var isInitialized = false

    /**
     * Inisialisasi awal di kelas Application.
     * Mengaktifkan timer pemantau kedaluwarsa 24 jam di latar belakang.
     */
    @JvmStatic
    fun init(application: Application) {
        if (!isInitialized) {
            isInitialized = true
            // Mulai background periodic checker 24 jam
            LicenseExpiryManager.startPeriodicChecker(application)
            Log.d(TAG, "LicenseSDK initialized. 24-hour background expiration checker active.")
        }
    }

    /**
     * Mendapatkan Hardware ID (HWID) unik perangkat saat ini.
     */
    @JvmStatic
    fun getDeviceHWID(context: Context): String {
        return LicenseManager.getDeviceHWID(context)
    }

    /**
     * Memeriksa status lisensi lokal secara instan (True jika aktif dan belum kedaluwarsa).
     */
    @JvmStatic
    fun isLicensed(context: Context): Boolean {
        return LicenseManager.isLicensed(context)
    }

    /**
     * Menjalankan proses verifikasi lengkap:
     * - Membaca HWID perangkat
     * - Memvalidasi ke Firebase Realtime Database
     * - Jika tidak valid/belum aktif -> Buka layar aktivasi lisensi (LicenseAuthActivity)
     * - Jika valid -> Panggil lambda onLicensed() dan pastikan timer 24 jam aktif
     */
    @JvmStatic
    fun enforceLicense(
        activity: Activity,
        onLicensed: () -> Unit
    ) {
        val context = activity.applicationContext
        val hwid = LicenseManager.getDeviceHWID(context)
        val savedKey = LicenseManager.getSavedLicenseKey(context)

        // 1. Cek lisensi lokal terlebih dahulu
        if (!LicenseManager.isLicensed(context) || savedKey.isNullOrBlank()) {
            Log.w(TAG, "Local license not active or missing. Redirecting to Activation Screen.")
            redirectToActivation(activity)
            return
        }

        // 2. Lisensi lokal ada -> Jalankan verifikasi sinkronisasi ke Firebase secara asynchronous
        sdkScope.launch {
            val repository: LicenseRepository = LicenseRepositoryImpl.getInstance()
            val result = withContext(Dispatchers.IO) {
                repository.checkLicenseStatus(savedKey, hwid)
            }

            when (result) {
                is LicenseValidationResult.Success -> {
                    Log.d(TAG, "Firebase license verified successfully. Expiry: ${result.expiry}")
                    LicenseManager.saveLicense(context, savedKey, hwid, result.expiry)
                    
                    // Pastikan timer 24 jam berjalan
                    LicenseExpiryManager.startPeriodicChecker(context)
                    
                    // Lanjutkan ke Dashboard
                    onLicensed()
                }
                is LicenseValidationResult.Revoked -> {
                    Log.w(TAG, "License expired or revoked by Firebase: ${result.message}")
                    val expDate = result.message.substringAfter("kedaluwarsa pada ", "").trim().removeSuffix(".")
                    LicenseManager.markAsExpired(context, expDate)
                    redirectToActivation(activity)
                }
                is LicenseValidationResult.UsedOnOtherDevice -> {
                    Log.w(TAG, "License invalid on Firebase: ${result.message}")
                    LicenseManager.markAsRevoked(context, result.message)
                    redirectToActivation(activity)
                }
                is LicenseValidationResult.NotFound -> {
                    Log.w(TAG, "License invalid on Firebase: ${result.message}")
                    LicenseManager.markAsRevoked(context, result.message)
                    redirectToActivation(activity)
                }
                is LicenseValidationResult.Error -> {
                    Log.w(TAG, "Network error during Firebase verification (${result.message}), fallback to local validation.")
                    if (LicenseManager.isLicensed(context)) {
                        LicenseExpiryManager.startPeriodicChecker(context)
                        onLicensed()
                    } else {
                        redirectToActivation(activity)
                    }
                }
            }
        }
    }

    /**
     * Membuka form aktivasi lisensi.
     */
    @JvmStatic
    fun redirectToActivation(activity: Activity) {
        val intent = Intent(activity, LicenseAuthActivity::class.java)
        activity.startActivity(intent)
        activity.finish()
    }
}
