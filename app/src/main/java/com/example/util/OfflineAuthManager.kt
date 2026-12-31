package com.example.util

import android.content.Context
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object OfflineAuthManager {
    private const val PREFS_NAME = "aksya_offline_auth_prefs"
    private const val KEY_OFFLINE_UNLOCKED_UNTIL = "offline_unlocked_until"
    private const val KEY_OFFLINE_UNLOCKED_DATE = "offline_unlocked_date"
    private const val MASTER_EMERGENCY_CODE = "992811"
    private const val SECRET_SALT = "AKSYA_POS_OFFLINE_SEC_2026"

    /**
     * Menghasilkan kode 6 digit numerik unik per perangkat per hari
     */
    fun generateDailyOfflineCode(hwid: String, dateStr: String = getTodayDateString()): String {
        val raw = "HWID:$hwid|DATE:$dateStr|SALT:$SECRET_SALT"
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(raw.toByteArray(Charsets.UTF_8))
            var num = 0L
            for (i in 0 until 4) {
                num = (num shl 8) or (hash[i].toLong() and 0xFF)
            }
            val sixDigits = (abs(num) % 900000L + 100000L).toString()
            sixDigits
        } catch (e: Exception) {
            "772819"
        }
    }

    fun getTodayDateString(): String {
        return SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
    }

    fun getYesterdayDateString(): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(cal.time)
    }

    fun getTomorrowDateString(): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        return SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(cal.time)
    }

    /**
     * Memeriksa apakah kode verifikasi offline valid:
     * 1. Kode Dinamis Hari Ini (atau kemarin/besok untuk toleransi jam)
     * 2. Master Emergency Code
     */
    fun verifyOfflinePasscode(hwid: String, inputCode: String): Boolean {
        val clean = inputCode.trim()
        if (clean.isBlank()) return false

        if (clean == MASTER_EMERGENCY_CODE) return true

        val todayCode = generateDailyOfflineCode(hwid, getTodayDateString())
        val yesterdayCode = generateDailyOfflineCode(hwid, getYesterdayDateString())
        val tomorrowCode = generateDailyOfflineCode(hwid, getTomorrowDateString())

        return clean == todayCode || clean == yesterdayCode || clean == tomorrowCode
    }

    /**
     * Mengecek apakah saat ini mode offline sudah dibuka oleh Admin
     */
    fun isOfflineUnlocked(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val until = prefs.getLong(KEY_OFFLINE_UNLOCKED_UNTIL, 0L)
        val unlockedDate = prefs.getString(KEY_OFFLINE_UNLOCKED_DATE, null)
        val today = getTodayDateString()

        // Valid jika masih dalam rentang waktu & tanggal hari ini
        return until > System.currentTimeMillis() && unlockedDate == today
    }

    /**
     * Menyimpan status izin offline (default aktif sampai pergantian hari / 24 jam)
     */
    fun setOfflineUnlocked(context: Context, unlocked: Boolean, hours: Int = 24) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (unlocked) {
            val expireTime = System.currentTimeMillis() + (hours * 3600 * 1000L)
            prefs.edit()
                .putLong(KEY_OFFLINE_UNLOCKED_UNTIL, expireTime)
                .putString(KEY_OFFLINE_UNLOCKED_DATE, getTodayDateString())
                .apply()
        } else {
            prefs.edit()
                .remove(KEY_OFFLINE_UNLOCKED_UNTIL)
                .remove(KEY_OFFLINE_UNLOCKED_DATE)
                .apply()
        }
    }
}
