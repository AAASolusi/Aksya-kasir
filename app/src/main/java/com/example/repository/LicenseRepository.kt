package com.example.repository

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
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
        val expiry: String = "",
        val adminPinHash: String? = null,
        val kasirPinHash: String? = null,
        val resolvedKey: String = ""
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
     * Attempts to find the license key across both `/licenses` and `/keys` endpoints.
     */
    private fun findLicenseNode(sanitizedKey: String): FoundNode? {
        val candidatePaths = listOf("licenses", "keys")
        val candidateKeys = buildList {
            add(sanitizedKey)
            val lower = sanitizedKey.lowercase(Locale.ROOT)
            if (lower != sanitizedKey) add(lower)
            val upper = sanitizedKey.uppercase(Locale.ROOT)
            if (upper != sanitizedKey && upper != lower) add(upper)
        }

        // 1. Direct path lookup across exact, lowercase, and uppercase variants
        for (parent in candidatePaths) {
            for (candidateKey in candidateKeys) {
                val directUrl = "$baseUrl/$parent/$candidateKey.json"
                val request = Request.Builder().url(directUrl).get().build()
                try {
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val body = response.body?.string()?.trim()
                            if (!body.isNullOrBlank() && body != "null") {
                                val json = if (body.startsWith("{")) JSONObject(body) else null
                                return FoundNode(
                                    nodePath = "$parent/$candidateKey",
                                    resolvedKey = candidateKey,
                                    jsonObject = json,
                                    rawValue = body
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Direct lookup failed for $parent/$candidateKey", e)
                }
            }
        }

        // 2. Case-insensitive search across all items in /licenses.json and /keys.json (handles mixed case like "Warkopedia")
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

    /**
     * Extracts all already-registered device HWIDs from the license node.
     * Supports single string, delimited strings, numbered fields (hwid2, hwid_admin, etc.),
     * arrays (hwids), and objects (devices).
     */
    private fun extractRegisteredHwids(json: JSONObject?): MutableList<String> {
        val result = mutableListOf<String>()
        if (json == null) return result

        fun addHwid(raw: String) {
            val trimmed = raw.trim()
            if (trimmed.isNotBlank() && !result.any { it.equals(trimmed, ignoreCase = true) }) {
                result.add(trimmed)
            }
        }

        // 1. "hwid" field (can be single string or comma/semicolon delimited)
        val hwidVal = json.optString("hwid", "").trim()
        if (hwidVal.isNotBlank()) {
            hwidVal.split(",", ";", "|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { addHwid(it) }
        }

        // 2. Specific device / role fields
        listOf("hwid1", "hwid2", "hwid3", "hwid_admin", "hwid_kasir", "deviceId", "device1", "device2").forEach { field ->
            val v = json.optString(field, "").trim()
            if (v.isNotBlank()) {
                v.split(",", ";", "|").map { it.trim() }.filter { it.isNotBlank() }.forEach { addHwid(it) }
            }
        }

        // 3. Array of HWIDs
        listOf("hwids", "allowed_hwids", "devices_list").forEach { key ->
            val arr = json.optJSONArray(key)
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "").trim()
                    if (item.isNotBlank()) addHwid(item)
                }
            }
        }

        // 4. Object of devices
        val devicesObj = json.optJSONObject("devices")
        if (devicesObj != null) {
            val keys = devicesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim()
                if (k.isNotBlank()) {
                    addHwid(k)
                    val innerObj = devicesObj.optJSONObject(k)
                    val innerHwid = innerObj?.optString("hwid", "")?.trim()
                    if (!innerHwid.isNullOrBlank()) addHwid(innerHwid)
                }
            }
        }

        return result
    }

    /**
     * Determines maximum devices allowed for this license.
     * Defaults to 2 devices (Admin & Kasir) per store license!
     */
    private fun getMaxAllowedDevices(json: JSONObject?): Int {
        if (json == null) return 2
        val max = json.optInt("max_devices", json.optInt("maxDevices", json.optInt("device_limit", 2)))
        return if (max < 2) 2 else max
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
            var expiry = ""
            var adminPinHash: String? = null
            var kasirPinHash: String? = null

            if (found.jsonObject != null) {
                val json = found.jsonObject
                status = json.optString("status", "AVAILABLE").uppercase(Locale.ROOT)
                expiry = json.optString("expiry", "").trim()
                adminPinHash = json.optString("adminPinHash", "").ifBlank { null }
                kasirPinHash = json.optString("kasirPinHash", "").ifBlank { null }
            }

            // Check Expiry Date
            if (expiry.isNotBlank() && isExpired(expiry)) {
                return@withContext LicenseValidationResult.Revoked("Masa aktif lisensi telah kedaluwarsa pada $expiry.")
            }

            // Check REVOKED
            if (status == "REVOKED" || status == "DICABUT" || status == "NONAKTIF") {
                return@withContext LicenseValidationResult.Revoked("Lisensi Anda telah DICABUT (REVOKED) oleh Administrator.")
            }

            val registeredHwids = extractRegisteredHwids(found.jsonObject)
            val maxDevices = getMaxAllowedDevices(found.jsonObject)

            // Check if current device is registered
            if (registeredHwids.any { it.equals(currentHwid, ignoreCase = true) }) {
                val index = registeredHwids.indexOfFirst { it.equals(currentHwid, ignoreCase = true) } + 1
                return@withContext LicenseValidationResult.Success(
                    message = "Lisensi valid dan aktif pada perangkat ini (Perangkat $index dari $maxDevices).",
                    expiry = expiry,
                    adminPinHash = adminPinHash,
                    kasirPinHash = kasirPinHash,
                    resolvedKey = found.resolvedKey
                )
            }

            // If empty or has available slot (e.g. 2nd device for Kasir/Admin)
            if (registeredHwids.size < maxDevices) {
                return@withContext LicenseValidationResult.Success(
                    message = "Lisensi valid dan siap diaktifkan (Slot perangkat: ${registeredHwids.size}/$maxDevices).",
                    expiry = expiry,
                    adminPinHash = adminPinHash,
                    kasirPinHash = kasirPinHash,
                    resolvedKey = found.resolvedKey
                )
            }

            return@withContext LicenseValidationResult.UsedOnOtherDevice(
                registeredHwid = registeredHwids.joinToString(", "),
                message = "Lisensi Key sudah di gunakan di $maxDevices perangkat lain (Admin & Kasir)!"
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
            var expiry = ""
            var adminPinHash: String? = null
            var kasirPinHash: String? = null

            if (found.jsonObject != null) {
                val json = found.jsonObject
                status = json.optString("status", "AVAILABLE").uppercase(Locale.ROOT)
                expiry = json.optString("expiry", "").trim()
                adminPinHash = json.optString("adminPinHash", "").ifBlank { null }
                kasirPinHash = json.optString("kasirPinHash", "").ifBlank { null }
            }

            val registeredHwids = extractRegisteredHwids(found.jsonObject)
            val maxDevices = getMaxAllowedDevices(found.jsonObject)
            val isCurrentRegistered = registeredHwids.any { it.equals(currentHwid, ignoreCase = true) }

            Log.d(TAG, "Verifying license: ${found.nodePath} -> Status: $status, HWIDs: $registeredHwids, Current: $currentHwid, Max: $maxDevices, Expiry: '$expiry'")

            // 1. Check Expiration Date
            if (expiry.isNotBlank() && isExpired(expiry)) {
                return@withContext LicenseValidationResult.Revoked("Masa aktif lisensi telah kedaluwarsa pada $expiry!")
            }

            // 2. Check REVOKED Status
            if (status == "REVOKED" || status == "DICABUT" || status == "NONAKTIF") {
                return@withContext LicenseValidationResult.Revoked("Lisensi Anda telah DICABUT oleh Administrator!")
            }

            // 3. If current HWID is already registered:
            if (isCurrentRegistered) {
                val index = registeredHwids.indexOfFirst { it.equals(currentHwid, ignoreCase = true) } + 1
                return@withContext LicenseValidationResult.Success(
                    message = "Lisensi aktif untuk perangkat ini (Perangkat $index dari $maxDevices).",
                    expiry = expiry,
                    adminPinHash = adminPinHash,
                    kasirPinHash = kasirPinHash,
                    resolvedKey = found.resolvedKey
                )
            }

            // 4. If current HWID is not yet registered, check if slots are full
            if (registeredHwids.size >= maxDevices) {
                return@withContext LicenseValidationResult.UsedOnOtherDevice(
                    registeredHwid = registeredHwids.joinToString(", "),
                    message = "Kunci lisensi sudah digunakan pada batas maksimal ($maxDevices perangkat: Admin & Kasir)!"
                )
            }

            // 5. Activate License for this device (Device 1 or Device 2)
            val newDeviceNum = registeredHwids.size + 1
            val updatedHwidList = registeredHwids + currentHwid
            val hwidsString = updatedHwidList.joinToString(",")

            val patchJson = JSONObject().apply {
                put("hwid", hwidsString)
                put("hwid$newDeviceNum", currentHwid)
                val hwidsArray = JSONArray()
                updatedHwidList.forEach { hwidsArray.put(it) }
                put("hwids", hwidsArray)
                put("device_count", updatedHwidList.size)
                put("max_devices", maxDevices)
                put("status", "USED")
                put("last_activated_hwid", currentHwid)
                put("last_activated_at", System.currentTimeMillis())
                put("updated_at", System.currentTimeMillis())
            }

            val patchBody = patchJson.toString().toRequestBody(jsonMediaType)
            val patchRequest = Request.Builder()
                .url("$baseUrl/${found.nodePath}.json")
                .patch(patchBody)
                .build()

            client.newCall(patchRequest).execute().use { patchResponse ->
                if (patchResponse.isSuccessful) {
                    Log.i(TAG, "Successfully activated and bound HWID $currentHwid (Device $newDeviceNum of $maxDevices) to ${found.nodePath}")
                    return@withContext LicenseValidationResult.Success(
                        message = "Lisensi berhasil diaktifkan! Terdaftar sebagai Perangkat ke-$newDeviceNum dari $maxDevices (Admin/Kasir).",
                        expiry = expiry,
                        adminPinHash = adminPinHash,
                        kasirPinHash = kasirPinHash,
                        resolvedKey = found.resolvedKey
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

        fun isStrictUppercaseKey(key: String): Boolean {
            val trimmed = key.trim()
            return trimmed.isNotBlank() && trimmed == trimmed.uppercase(Locale.ROOT) && trimmed.none { it.isLowerCase() }
        }

        fun normalizeUppercaseKey(rawKey: String): String {
            return rawKey.trim().uppercase(Locale.ROOT)
        }

        fun getInstance(baseUrl: String = DEFAULT_FIREBASE_URL): LicenseRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LicenseRepositoryImpl(baseUrl = baseUrl).also { INSTANCE = it }
            }
        }
    }
}
