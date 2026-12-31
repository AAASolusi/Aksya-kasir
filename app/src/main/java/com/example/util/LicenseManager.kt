package com.example.util

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

enum class LicenseStatusType {
    ACTIVE,
    NEAR_EXPIRY,
    EXPIRED
}

data class LicenseInfo(
    val status: LicenseStatusType,
    val expiryDate: String?,
    val remainingDays: Long?,
    val licenseKey: String = ""
)

object LicenseManager {
    /**
     * Toggle client-side login interface visibility.
     * Set to false to bypass the login screen temporarily without disabling Firebase Database
     * or clearing saved licenses on user devices. Set back to true to re-enable login.
     */
    const val ENABLE_LOGIN_INTERFACE = false

    private const val PREF_NAME = "aksya_license_prefs"
    private const val KEY_LICENSE_KEY = "license_key"
    private const val KEY_SYNC_KEY = "license_sync_key"
    private const val KEY_LICENSE_EXPIRY = "license_expiry"
    private const val KEY_IS_LICENSED = "is_licensed"
    private const val KEY_SAVED_HWID = "saved_hwid"
    private const val KEY_WAS_EXPIRED = "was_expired"
    private const val KEY_EXPIRED_DATE = "expired_date"

    /**
     * Generates a unique, consistent HWID based on Build.BOARD, Build.MODEL, and Settings.Secure.ANDROID_ID.
     */
    fun getDeviceHWID(context: Context): String {
        val board = Build.BOARD ?: "UnknownBoard"
        val model = Build.MODEL ?: "UnknownModel"
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "UnknownID"

        val rawHwid = "BOARD:$board|MODEL:$model|ID:$androidId"
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(rawHwid.toByteArray(Charsets.UTF_8))
            val hexString = hashBytes.joinToString("") { "%02X".format(it) }
            val prefix = "AKS"
            val segment1 = hexString.substring(0, 4)
            val segment2 = hexString.substring(4, 8)
            val segment3 = hexString.substring(8, 12)
            val segment4 = hexString.substring(12, 16)
            "$prefix-$segment1-$segment2-$segment3-$segment4".uppercase(Locale.ROOT)
        } catch (e: Exception) {
            val filteredRaw = rawHwid.replace(Regex("[^A-Za-z0-9]"), "").uppercase(Locale.ROOT)
            val chunk = if (filteredRaw.length > 16) filteredRaw.take(16) else filteredRaw.padEnd(16, 'X')
            "AKS-${chunk.substring(0, 4)}-${chunk.substring(4, 8)}-${chunk.substring(8, 12)}-${chunk.substring(12, 16)}"
        }
    }

    /**
     * Helper to verify if an expiry date string has passed.
     */
    fun isDateExpired(expiryStr: String?): Boolean {
        if (expiryStr.isNullOrBlank()) return false
        val remaining = getRemainingDays(expiryStr)
        return remaining != null && remaining <= 0L
    }

    /**
     * Calculates the number of full/partial days remaining until expiration.
     * Returns null if date format cannot be parsed, <= 0 if expired, or > 0 for remaining days.
     */
    fun getRemainingDays(expiryStr: String?): Long? {
        if (expiryStr.isNullOrBlank()) return null
        val clean = expiryStr.trim()

        val formats = listOf(
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
            SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yy", Locale.getDefault()),
            SimpleDateFormat("d/M/yyyy", Locale.getDefault()),
            SimpleDateFormat("d-M-yyyy", Locale.getDefault())
        )

        val now = System.currentTimeMillis()

        for (sdf in formats) {
            try {
                sdf.isLenient = false
                val date = sdf.parse(clean)
                if (date != null) {
                    val cal = Calendar.getInstance()
                    cal.time = date
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    val diffMs = cal.timeInMillis - now
                    return if (diffMs <= 0) 0L else ceil(diffMs.toDouble() / (1000.0 * 60 * 60 * 24)).toLong()
                }
            } catch (_: Exception) {
                // Next format
            }
        }

        // Timestamp format
        clean.toLongOrNull()?.let { ts ->
            val ms = if (ts < 100000000000L) ts * 1000 else ts
            val diffMs = ms - now
            return if (diffMs <= 0) 0L else ceil(diffMs.toDouble() / (1000.0 * 60 * 60 * 24)).toLong()
        }

        return null
    }

    /**
     * Calculates status type based on remaining days:
     * - EXPIRED: If device is unlicensed, revoked, or remaining days <= 0
     * - NEAR_EXPIRY: If remaining days is between 1 and 7 days
     * - ACTIVE: If licensed and remaining days > 7 (or perpetual/unlimited)
     */
    fun getLicenseStatus(context: Context): LicenseStatusType {
        if (!isLicensed(context)) return LicenseStatusType.EXPIRED
        val expiry = getSavedLicenseExpiry(context) ?: return LicenseStatusType.ACTIVE
        val days = getRemainingDays(expiry) ?: return LicenseStatusType.ACTIVE
        return when {
            days <= 0L -> LicenseStatusType.EXPIRED
            days <= 7L -> LicenseStatusType.NEAR_EXPIRY
            else -> LicenseStatusType.ACTIVE
        }
    }

    /**
     * Returns a summary LicenseInfo including status, formatted expiry string, and remaining days.
     */
    fun getLicenseStatusInfo(context: Context): LicenseInfo {
        val expiry = getSavedLicenseExpiry(context)
        val status = getLicenseStatus(context)
        val days = if (status != LicenseStatusType.EXPIRED) getRemainingDays(expiry) else 0L
        val key = getSavedLicenseKey(context) ?: ""
        return LicenseInfo(
            status = status,
            expiryDate = expiry,
            remainingDays = days,
            licenseKey = key
        )
    }

    /**
     * Check if the device is currently licensed and not expired.
     * If expired, automatically revokes active status and flags expiration.
     */
    fun isLicensed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val licensed = prefs.getBoolean(KEY_IS_LICENSED, false)
        if (!licensed) return false

        val expiry = getSavedLicenseExpiry(context)
        if (!expiry.isNullOrBlank() && isDateExpired(expiry)) {
            // Auto expire!
            prefs.edit()
                .putBoolean(KEY_IS_LICENSED, false)
                .putBoolean(KEY_WAS_EXPIRED, true)
                .putString(KEY_EXPIRED_DATE, expiry)
                .apply()
            return false
        }
        return true
    }

    /**
     * Checks if the last license invalidation was caused by expiration.
     */
    fun wasLicenseExpired(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_WAS_EXPIRED, false)
    }

    /**
     * Gets the expired date recorded.
     */
    fun getExpiredDate(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_EXPIRED_DATE, "") ?: ""
    }

    /**
     * Clears the expired notification flag after being acknowledged or replaced.
     */
    fun clearExpiredFlag(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_WAS_EXPIRED, false)
            .remove(KEY_EXPIRED_DATE)
            .apply()
    }

    /**
     * Retrieves the saved license key (always uppercase for UI display).
     */
    fun getSavedLicenseKey(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LICENSE_KEY, null)
    }

    /**
     * Retrieves the exact Firebase node key casing resolved from Realtime Database during login.
     * Falls back to [getSavedLicenseKey] if not separately stored.
     */
    fun getSyncLicenseKey(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SYNC_KEY, null)?.takeIf { it.isNotBlank() } ?: getSavedLicenseKey(context)
    }

    /**
     * Retrieves the saved license expiry date (e.g. "16/08/2026").
     */
    fun getSavedLicenseExpiry(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val expiry = prefs.getString(KEY_LICENSE_EXPIRY, null)
        return expiry?.takeIf { it.isNotBlank() }
    }

    /**
     * Saves the verified license locally with optional expiry date and resolved Firebase node key.
     */
    fun saveLicense(
        context: Context,
        key: String,
        hwid: String,
        expiry: String = "",
        resolvedCloudKey: String = ""
    ) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val normalizedKey = key.trim().uppercase(Locale.ROOT)
        val syncNodeKey = resolvedCloudKey.trim().ifBlank { normalizedKey }
        prefs.edit()
            .putString(KEY_LICENSE_KEY, normalizedKey)
            .putString(KEY_SYNC_KEY, syncNodeKey)
            .putString(KEY_SAVED_HWID, hwid)
            .putString(KEY_LICENSE_EXPIRY, expiry.trim())
            .putBoolean(KEY_IS_LICENSED, true)
            .putBoolean(KEY_WAS_EXPIRED, false)
            .remove(KEY_EXPIRED_DATE)
            .apply()
    }

    /**
     * Explicitly marks local license as expired and revokes active license state.
     */
    fun markAsExpired(context: Context, expiryDate: String = "") {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_LICENSED, false)
            .putBoolean(KEY_WAS_EXPIRED, true)
            .putString(KEY_EXPIRED_DATE, expiryDate)
            .apply()
    }

    /**
     * Explicitly marks license as revoked/invalidated with a specific error message.
     */
    fun markAsRevoked(context: Context, reason: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_LICENSED, false)
            .putString("revocation_reason", reason)
            .apply()
    }

    /**
     * Clears local license (revocation or logout).
     */
    fun clearLicense(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
