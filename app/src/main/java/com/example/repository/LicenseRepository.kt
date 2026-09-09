package com.example.repository

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Data representation of a license stored in Firebase Realtime Database.
 */
data class LicenseRecord(
    val status: String = "AVAILABLE",
    val hwid: String = "",
    val expiry: String = "",
    val clientName: String = "",
    val updatedAt: Long = 0L
)

/**
 * Sealed result class representing the outcome of a license validation process.
 */
sealed class LicenseValidationResult {
    data class Success(
        val message: String = "Lisensi valid dan terverifikasi.",
        val expiry: String = ""
    ) : LicenseValidationResult()
    data class Revoked(val message: String = "Lisensi telah dicabut atau kedaluwarsa.") : LicenseValidationResult()
    data class UsedOnOtherDevice(
        val registeredHwid: String,
        val message: String = "Lisensi Key sudah di gunakan di perangkat lain!"
    ) : LicenseValidationResult()
    data class NotFound(val message: String = "Kunci lisensi invalid, segera hubungi admin") : LicenseValidationResult()
    data class Error(val message: String) : LicenseValidationResult()
}

/**
 * Repository interface for interacting with Firebase Realtime Database license endpoints.
 */
interface LicenseRepository {
    suspend fun checkLicenseStatus(licenseKey: String, currentHwid: String): LicenseValidationResult
    suspend fun verifyAndActivateLicense(licenseKey: String, currentHwid: String): LicenseValidationResult
    suspend fun fetchLicenseRecord(licenseKey: String): LicenseRecord?
}

/**
 * Implementation of LicenseRepository utilizing OkHttp to communicate with Firebase Realtime Database REST API.
 * Supports both '/keys/{key}' and '/licenses/{key}' structures, with 'expiry' and 'hwid' fields.
 */
class LicenseRepositoryImpl(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val baseUrl: String = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"
) : LicenseRepository {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private data class FoundNode(
        val nodePath: String, // e.g. "keys/yudi" or "licenses/yudi"
        val resolvedKey: String,
        val jsonObject: JSONObject?,
        val rawValue: String?
    )

    /**
     * Attempts to find the license key across both `/keys` and `/licenses` endpoints.
     */
    private fun findLicenseNode(sanitizedKey: String): FoundNode? {
        val candidatePaths = listOf("keys", "licenses")

        // 1. Direct path lookup for both "keys" and "licenses"
        for (parent in candidatePaths) {
            val directUrl = "$baseUrl/$parent/$sanitizedKey.json"
            val request = Request.Builder().url(directUrl).get().build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()?.trim()
                        if (!body.isNullOrBlank() && body != "null") {
                            val json = if (body.startsWith("{")) JSONObject(body) else null
                            return FoundNode(
                                nodePath = "$parent/$sanitizedKey",
                                resolvedKey = sanitizedKey,
                                jsonObject = json,
                                rawValue = body
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Direct lookup failed for $parent/$sanitizedKey", e)
            }
        }

        // 2. Case-insensitive search across all items in /keys.json and /licenses.json
        for (parent in candidatePaths) {
            val listUrl = "$baseUrl/$parent.json"
            val request = Request.Builder().url(listUrl).get().build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()?.trim()
                        if (!body.isNullOrBlank() && body != "null" && body.startsWith("{")) {
                            val allJson = JSONObject(body)
                            val keys = allJson.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                if (k.equals(sanitizedKey, ignoreCase = true)) {
                                    val itemObj = allJson.optJSONObject(k)
                                    val itemRaw = allJson.opt(k)?.toString()
                                    return FoundNode(
                                        nodePath = "$parent/$k",
                                        resolvedKey = k,
                                        jsonObject = itemObj,
                                        rawValue = itemRaw
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "List lookup failed for $parent.json", e)
            }
        }

        return null
    }

    override suspend fun fetchLicenseRecord(licenseKey: String): LicenseRecord? = withContext(Dispatchers.IO) {
        val sanitizedKey = licenseKey.trim()
        if (sanitizedKey.isBlank()) return@withContext null

        try {
            val found = findLicenseNode(sanitizedKey) ?: return@withContext null
            if (found.jsonObject != null) {
                val json = found.jsonObject
                LicenseRecord(
                    status = json.optString("status", "AVAILABLE").uppercase(),
                    hwid = json.optString("hwid", ""),
                    expiry = json.optString("expiry", ""),
                    clientName = json.optString("client_name", json.optString("clientName", "")),
                    updatedAt = json.optLong("updated_at", 0L)
                )
            } else {
                LicenseRecord(
                    status = "AVAILABLE",
                    hwid = "",
                    expiry = ""
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching license record", e)
            null
        }
    }

    override suspend fun checkLicenseStatus(licenseKey: String, currentHwid: String): LicenseValidationResult = withContext(Dispatchers.IO) {
        val sanitizedKey = licenseKey.trim()
        if (sanitizedKey.isBlank()) {
            return@withContext LicenseValidationResult.Error("Kunci lisensi tidak boleh kosong!")
        }

        try {
            val found = findLicenseNode(sanitizedKey)
                ?: return@withContext LicenseValidationResult.NotFound("Kunci lisensi invalid, segera hubungi admin")

            var status = "AVAILABLE"
            var registeredHwid = ""
            var expiry = ""

            if (found.jsonObject != null) {
                val json = found.jsonObject
                status = json.optString("status", "AVAILABLE").uppercase()
                registeredHwid = json.optString("hwid", "").trim()
                expiry = json.optString("expiry", "").trim()
            }

            // Check Expiry Date
            if (expiry.isNotBlank() && isExpired(expiry)) {
                return@withContext LicenseValidationResult.Revoked("Masa aktif lisensi telah kedaluwarsa pada $expiry.")
            }

            // Check REVOKED
            if (status == "REVOKED" || status == "DICABUT" || status == "NONAKTIF") {
                return@withContext LicenseValidationResult.Revoked("Lisensi Anda telah DICABUT (REVOKED) oleh Administrator.")
            }

            // Check HWID binding
            if (registeredHwid.isNotBlank()) {
                if (registeredHwid.equals(currentHwid, ignoreCase = true)) {
                    return@withContext LicenseValidationResult.Success(
                        message = "Lisensi valid dan aktif pada perangkat ini.",
                        expiry = expiry
                    )
                } else {
                    return@withContext LicenseValidationResult.UsedOnOtherDevice(
                        registeredHwid = registeredHwid,
                        message = "Lisensi Key sudah di gunakan di perangkat lain!"
                    )
                }
            }

            return@withContext LicenseValidationResult.Success(
                message = "Lisensi valid dan siap diaktifkan.",
                expiry = expiry
            )
        } catch (e: Exception) {
            Log.e(TAG, "Network error during checkLicenseStatus", e)
            return@withContext LicenseValidationResult.Error("Gagal terhubung: ${e.localizedMessage ?: "Periksa koneksi internet Anda"}")
        }
    }

    override suspend fun verifyAndActivateLicense(licenseKey: String, currentHwid: String): LicenseValidationResult = withContext(Dispatchers.IO) {
        val sanitizedKey = licenseKey.trim()
        if (sanitizedKey.isBlank()) {
            return@withContext LicenseValidationResult.Error("Kunci lisensi tidak boleh kosong!")
        }

        try {
            // First check if database rules give 401/403
            val testUrl = "$baseUrl/keys/$sanitizedKey.json"
            val testReq = Request.Builder().url(testUrl).get().build()
            client.newCall(testReq).execute().use { testResp ->
                if (testResp.code == 401 || testResp.code == 403) {
                    return@withContext LicenseValidationResult.Error(
                        "Izin Firebase Ditolak (HTTP ${testResp.code}). Harap atur Firebase Database Rules ke: \".read\": true, \".write\": true"
                    )
                }
            }

            val found = findLicenseNode(sanitizedKey)
                ?: return@withContext LicenseValidationResult.NotFound("Kunci lisensi invalid, segera hubungi admin")

            var status = "AVAILABLE"
            var registeredHwid = ""
            var expiry = ""

            if (found.jsonObject != null) {
                val json = found.jsonObject
                status = json.optString("status", "AVAILABLE").uppercase()
                registeredHwid = json.optString("hwid", "").trim()
                expiry = json.optString("expiry", "").trim()
            }

            Log.d(TAG, "Verifying license: ${found.nodePath} -> Status: $status, HWID: '$registeredHwid', Expiry: '$expiry'")

            // 1. Check Expiration Date
            if (expiry.isNotBlank() && isExpired(expiry)) {
                return@withContext LicenseValidationResult.Revoked("Masa aktif lisensi telah kedaluwarsa pada $expiry!")
            }

            // 2. Check REVOKED Status
            if (status == "REVOKED" || status == "DICABUT" || status == "NONAKTIF") {
                return@withContext LicenseValidationResult.Revoked("Lisensi Anda telah DICABUT oleh Administrator!")
            }

            // 3. Check HWID Binding
            if (registeredHwid.isNotBlank()) {
                if (registeredHwid.equals(currentHwid, ignoreCase = true)) {
                    return@withContext LicenseValidationResult.Success(
                        message = "Lisensi valid untuk perangkat ini.",
                        expiry = expiry
                    )
                } else {
                    return@withContext LicenseValidationResult.UsedOnOtherDevice(
                        registeredHwid = registeredHwid,
                        message = "Lisensi Key sudah di gunakan di perangkat lain!"
                    )
                }
            }

            // 4. Activate License: Bind current HWID to this key
            val patchJson = JSONObject().apply {
                put("hwid", currentHwid)
                put("status", "USED")
                put("activated_at", System.currentTimeMillis())
            }

            val patchBody = patchJson.toString().toRequestBody(jsonMediaType)
            val patchRequest = Request.Builder()
                .url("$baseUrl/${found.nodePath}.json")
                .patch(patchBody)
                .build()

            client.newCall(patchRequest).execute().use { patchResponse ->
                if (patchResponse.isSuccessful) {
                    Log.i(TAG, "Successfully activated and bound HWID $currentHwid to ${found.nodePath}")
                    return@withContext LicenseValidationResult.Success(
                        message = "Lisensi berhasil diaktifkan untuk perangkat ini!",
                        expiry = expiry
                    )
                } else {
                    return@withContext LicenseValidationResult.Error("Gagal mengikat lisensi di server (HTTP ${patchResponse.code})")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception during verify and activate", e)
            return@withContext LicenseValidationResult.Error("Kesalahan jaringan: ${e.localizedMessage ?: "Tidak dapat terhubung ke server"}")
        }
    }

    /**
     * Checks whether an expiry date string is in the past.
     * Supports formats: "dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "dd/MM/yy"
     */
    private fun isExpired(expiryStr: String): Boolean {
        val clean = expiryStr.trim()
        if (clean.isBlank()) return false

        val formats = listOf(
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
            SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yy", Locale.getDefault()),
            SimpleDateFormat("d/M/yyyy", Locale.getDefault()),
            SimpleDateFormat("d-M-yyyy", Locale.getDefault())
        )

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
                    return System.currentTimeMillis() > cal.timeInMillis
                }
            } catch (_: Exception) {
                // Try next format
            }
        }

        // Check if numeric timestamp
        clean.toLongOrNull()?.let { ts ->
            val ms = if (ts < 100000000000L) ts * 1000 else ts
            return System.currentTimeMillis() > ms
        }

        return false
    }

    companion object {
        private const val TAG = "LicenseRepository"
        const val DEFAULT_FIREBASE_URL = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

        @Volatile
        private var INSTANCE: LicenseRepository? = null

        fun getInstance(baseUrl: String = DEFAULT_FIREBASE_URL): LicenseRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LicenseRepositoryImpl(baseUrl = baseUrl).also { INSTANCE = it }
            }
        }
    }
}
