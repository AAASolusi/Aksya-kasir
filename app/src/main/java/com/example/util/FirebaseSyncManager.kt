package com.example.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.data.*
import com.example.repository.CashierRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * ====================================================================================
 * STRUKTUR DATABASE FIREBASE REALTIME TERPADU & RAPI (UNIFIED CLEAN DATABASE SCHEMA)
 * ====================================================================================
 *
 * ROOT
 * ├── licenses/                   <- Data Lisensi & Otorisasi Perangkat Terpusat
 * │   └── {licenseKey}/
 * │       ├── status: "ACTIVE" | "AVAILABLE" | "REVOKED"
 * │       ├── hwid: "d8a7c2e..."
 * │       ├── expiry: "2027-12-31"
 * │       ├── clientName: "Toko Liceria"
 * │       ├── storeName: "Liceria Mart"
 * │       ├── phone: "081234567890"
 * │       ├── appVersion: "1.0.0"
 * │       ├── lastActive: "2026-09-28 14:00:00"
 * │       └── updatedAt: 1727500000000
 * │
 * └── stores/                     <- Seluruh Data Operasional Toko per Lisensi
 *     └── {licenseKey}/
 *         ├── info: { licenseKey, storeName, deviceId, lastBackupTime, timestamp }
 *         ├── config: { storeName, storeAddress, ownerName, receiptFooter, isBarcodeEnabled }
 *         ├── users: [ { phone, username, pin, isAdmin, activeUntil, deviceId } ]
 *         ├── categories: [ { id, name } ]
 *         ├── products: [ { id, sku, name, price, stockQuantity, categoryId, category } ]
 *         ├── incoming_stock: [   <- Catatan Pengajuan Stok Baru Kasir & Verifikasi Admin
 *         │     {
 *         │       batchNumber, submittedByPhone, submittedByName, submittedAt, notes,
 *         │       totalQuantity, totalItemsCount, status, verifiedByName, verifiedAt,
 *         │       items: [ { productId, productName, productSku, currentStockBefore, incomingQuantity, finalStockAfter } ]
 *         │     }
 *         │   ]
 *         ├── transactions: [ { id, timestamp, customerName, totalAmount, paidAmount, paymentStatus, paymentMethod, items } ]
 *         ├── expenses: [ { id, description, amount, timestamp } ]
 *         ├── promos: [ { id, name, type, value, discountPercent, isActive } ]
 *         └── customers: [ { id, name, phone, address } ]
 * ====================================================================================
 */
object FirebaseSyncManager {
    private const val TAG = "FirebaseSync"
    const val DEFAULT_FIREBASE_URL = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

    private const val PREFS_NAME = "aksya_firebase_sync_prefs"
    private const val KEY_FIREBASE_URL = "firebase_db_url"
    private const val KEY_AUTO_SYNC = "firebase_auto_sync"
    private const val KEY_LAST_SYNC_STATUS = "firebase_last_sync_status"
    private const val KEY_LAST_SYNC_TIME = "firebase_last_sync_time"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaTypeOrNull()

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getFirebaseBaseUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_FIREBASE_URL, null)
        return if (!saved.isNullOrBlank()) saved.trim().removeSuffix("/") else DEFAULT_FIREBASE_URL
    }

    fun setFirebaseBaseUrl(context: Context, url: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clean = url.trim().removeSuffix("/")
        prefs.edit().putString(KEY_FIREBASE_URL, if (clean.isBlank()) DEFAULT_FIREBASE_URL else clean).apply()
    }

    fun doesItemNameMatchProduct(rawItemName: String, productName: String): Boolean {
        val itemClean = rawItemName.trim()
        val prodClean = productName.trim()
        if (itemClean.isBlank() || prodClean.isBlank()) return false
        if (itemClean.equals(prodClean, ignoreCase = true)) return true
        if (itemClean.startsWith("$prodClean (", ignoreCase = true)) return true
        if (itemClean.startsWith("$prodClean +", ignoreCase = true)) return true
        return false
    }

    fun matchProductByItemName(rawItemName: String, products: List<Product>): Product? {
        val cleanName = rawItemName.trim()
        if (cleanName.isBlank() || products.isEmpty()) return null
        val sortedByLen = products.sortedByDescending { it.name.trim().length }
        sortedByLen.firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }?.let { return it }
        sortedByLen.firstOrNull { doesItemNameMatchProduct(cleanName, it.name) }?.let { return it }
        // Fallback: strip " + ..." toppings then trailing " (...)" variant
        val baseWithoutToppings = cleanName.substringBefore(" + ").trim()
        sortedByLen.firstOrNull { it.name.trim().equals(baseWithoutToppings, ignoreCase = true) }?.let { return it }
        val baseWithoutVariant = baseWithoutToppings.replace(Regex("""\s*\([^)]*\)\s*$"""), "").trim()
        return sortedByLen.firstOrNull { it.name.trim().equals(baseWithoutVariant, ignoreCase = true) }
    }

    fun serializeTransactionItems(items: List<TransactionItem>): JSONArray {
        val itmArray = JSONArray()
        for (itm in items) {
            itmArray.put(JSONObject().apply {
                put("id", itm.id)
                put("transactionId", itm.transactionId)
                put("productId", itm.productId)
                put("productName", itm.productName)
                put("quantity", itm.quantity)
                put("price", itm.price)
                if (itm.variantId != null) put("variantId", itm.variantId)
                if (itm.variantName.isNotBlank()) put("variantName", itm.variantName)
                if (itm.toppingsSummary.isNotBlank()) put("toppingsSummary", itm.toppingsSummary)
                if (itm.toppingIds.isNotBlank()) put("toppingIds", itm.toppingIds)
                if (itm.notes.isNotBlank()) put("notes", itm.notes)
            })
        }
        return itmArray
    }

    private val itemSummaryRegex = Regex("""(.+?)\s*\(x(\d+)\)(?:,\s*|$)""")

    fun parseSummaryStringToItems(
        txId: String,
        summary: String,
        knownProducts: List<Product> = emptyList()
    ): List<TransactionItem> {
        val cleanSummary = summary.trim()
        if (cleanSummary.isBlank() || cleanSummary.equals("Pelunasan Hutang (LUNAS)", ignoreCase = true)) {
            return emptyList()
        }
        val result = mutableListOf<TransactionItem>()
        for (match in itemSummaryRegex.findAll(cleanSummary)) {
            val rawName = match.groupValues[1].trim()
            val qty = match.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
            if (rawName.isNotBlank()) {
                val matchedProd = matchProductByItemName(rawName, knownProducts)
                result.add(
                    TransactionItem(
                        id = 0,
                        transactionId = txId,
                        productId = matchedProd?.id ?: 0,
                        productName = rawName,
                        quantity = qty,
                        price = matchedProd?.price ?: 0.0
                    )
                )
            }
        }
        return result
    }

    fun parseTransactionItemsFromJsonOrSummary(
        txId: String,
        obj: JSONObject,
        knownProducts: List<Product> = emptyList()
    ): List<TransactionItem> {
        val itemsArr = obj.optJSONArray("items")
        val itmsList = mutableListOf<TransactionItem>()
        if (itemsArr != null && itemsArr.length() > 0) {
            val prodsById = knownProducts.associateBy { it.id }
            for (j in 0 until itemsArr.length()) {
                val itmObj = itemsArr.optJSONObject(j) ?: continue
                val rawName = itmObj.optString("productName", "").trim()
                val rawProdId = itmObj.optInt("productId", 0)
                val resolvedProdId = when {
                    rawProdId > 0 && prodsById.containsKey(rawProdId) &&
                        (rawName.isBlank() || doesItemNameMatchProduct(rawName, prodsById[rawProdId]?.name.orEmpty())) -> rawProdId
                    knownProducts.isNotEmpty() -> matchProductByItemName(rawName, knownProducts)?.id ?: rawProdId
                    else -> rawProdId
                }
                itmsList.add(
                    TransactionItem(
                        id = 0,
                        transactionId = txId,
                        productId = resolvedProdId,
                        productName = rawName.ifBlank { prodsById[resolvedProdId]?.name ?: "Item" },
                        quantity = itmObj.optInt("quantity", 1).coerceAtLeast(1),
                        price = itmObj.optDouble("price", 0.0),
                        variantId = if (itmObj.has("variantId") && !itmObj.isNull("variantId")) itmObj.optInt("variantId") else null,
                        variantName = itmObj.optString("variantName", ""),
                        toppingsSummary = itmObj.optString("toppingsSummary", ""),
                        toppingIds = itmObj.optString("toppingIds", ""),
                        notes = itmObj.optString("notes", "")
                    )
                )
            }
        }
        if (itmsList.isEmpty()) {
            val summary = obj.optString("itemsSummary", "").trim()
            if (summary.isNotBlank()) {
                itmsList.addAll(parseSummaryStringToItems(txId, summary, knownProducts))
            }
        }
        return itmsList
    }

    suspend fun syncSalesResetTimestamp(
        context: Context,
        licenseKey: String,
        resetTimestamp: Long
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)
        try {
            val url = "$baseUrl/stores/$cleanKey/info/salesStatsResetTimestamp.json"
            val req = Request.Builder()
                .url(url)
                .put(resetTimestamp.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Cloud HTTP ${resp.code}"))
                }
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadSalesResetTimestamp(
        context: Context,
        licenseKey: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)
        try {
            val url = "$baseUrl/stores/$cleanKey/info/salesStatsResetTimestamp.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null") {
                        val parsed = str.replace("\"", "").toLongOrNull() ?: 0L
                        return@withContext Result.success(parsed)
                    }
                }
            }
            Result.success(0L)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isAutoSyncEnabled(context: Context): Boolean = true

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
    }

    fun getLastSyncStatus(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_SYNC_STATUS, "Belum pernah sinkron") ?: "Belum pernah sinkron"
    }

    fun setLastSyncStatus(context: Context, status: String) {
        val time = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LAST_SYNC_STATUS, status)
            .putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis())
            .apply()
        Log.i(TAG, "[$time] $status")
    }

    fun sanitizeKey(key: String): String {
        return key.trim().replace(Regex("""[.#$\[\]/]"""), "_")
    }

    private fun resolveSyncKey(context: Context, key: String): String {
        val savedSync = LicenseManager.getSyncLicenseKey(context)
        return if (!savedSync.isNullOrBlank() && savedSync.equals(key.trim(), ignoreCase = true)) {
            sanitizeKey(savedSync)
        } else {
            sanitizeKey(key)
        }
    }

    /**
     * Daftarkan / Verifikasi Lisensi di Firebase Realtime Database
     * Menggunakan node standar: `/licenses/{cleanKey}`
     */
    suspend fun registerOrCheckLicense(
        context: Context,
        licenseKey: String,
        storeName: String = "",
        deviceId: String = ""
    ): Result<Pair<Boolean, String>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) {
            return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        }

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        try {
            val checkUrl = "$baseUrl/licenses/$cleanKey.json"
            val checkReq = Request.Builder().url(checkUrl).get().build()

            var isNew = true
            var existingCreatedAt: String? = null
            var existingStatus = "ACTIVE"
            var existingExpiry = ""
            var existingHwidStr = ""
            var remoteAdminPinHash = ""
            var remoteAdminPinRaw = ""

            // 1. Check /licenses/$cleanKey.json
            client.newCall(checkReq).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()?.trim() ?: ""
                    if (body != "null" && body.startsWith("{")) {
                        isNew = false
                        try {
                            val json = JSONObject(body)
                            existingCreatedAt = json.optString("firstActive", "").takeIf { it.isNotBlank() && it != "null" }
                            existingStatus = json.optString("status", "ACTIVE")
                            existingExpiry = json.optString("expiry", "")
                            existingHwidStr = json.optString("hwid", "")
                            remoteAdminPinHash = json.optString("adminPinHash", "")
                            remoteAdminPinRaw = json.optString("adminPinRaw", "")
                        } catch (_: Exception) {}
                    }
                }
            }

            // 2. Also check /keys/$cleanKey.json if not found
            if (remoteAdminPinHash.isBlank() && remoteAdminPinRaw.isBlank()) {
                try {
                    val keysUrl = "$baseUrl/keys/$cleanKey.json"
                    val keysReq = Request.Builder().url(keysUrl).get().build()
                    client.newCall(keysReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val b = resp.body?.string()?.trim() ?: ""
                            if (b.startsWith("{")) {
                                val j = JSONObject(b)
                                if (remoteAdminPinHash.isBlank()) remoteAdminPinHash = j.optString("adminPinHash", "")
                                if (remoteAdminPinRaw.isBlank()) remoteAdminPinRaw = j.optString("adminPinRaw", "")
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // 3. Also check /stores/$cleanKey/info.json
            if (remoteAdminPinHash.isBlank() && remoteAdminPinRaw.isBlank()) {
                try {
                    val infoUrl = "$baseUrl/stores/$cleanKey/info.json"
                    val infoReq = Request.Builder().url(infoUrl).get().build()
                    client.newCall(infoReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val b = resp.body?.string()?.trim() ?: ""
                            if (b.startsWith("{")) {
                                val j = JSONObject(b)
                                if (remoteAdminPinHash.isBlank()) remoteAdminPinHash = j.optString("adminPinHash", "")
                                if (remoteAdminPinRaw.isBlank()) remoteAdminPinRaw = j.optString("adminPinRaw", "")
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // Restore remote Admin PIN hash (migrating legacy raw PIN to hash without storing plaintext)
            val prefs = context.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            val resolvedRemoteAdminHash = remoteAdminPinHash.ifBlank {
                remoteAdminPinRaw.takeIf { it.isNotBlank() }?.let { SecurityUtils.hashPin(it) } ?: ""
            }
            if (resolvedRemoteAdminHash.isNotBlank()) {
                prefs.edit()
                    .putString("custom_admin_pin_hash", resolvedRemoteAdminHash)
                    .remove("custom_admin_pin_raw")
                    .apply()
            }

            val currentDeviceHwid = deviceId.ifBlank { LicenseManager.getDeviceHWID(context) }
            val existingHwids = existingHwidStr.split(",", ";", "|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableList()
            if (!existingHwids.any { it.equals(currentDeviceHwid, ignoreCase = true) }) {
                existingHwids.add(currentDeviceHwid)
            }
            val mergedHwids = existingHwids.joinToString(",")

            val localAdminPinHash = prefs.getString("custom_admin_pin_hash", null)

            val patchJson = JSONObject().apply {
                put("licenseKey", rawKey)
                put("status", existingStatus)
                val effectiveExpiry = existingExpiry.ifBlank { LicenseManager.getSavedLicenseExpiry(context) ?: "Selamanya / Unlimited" }
                put("expiry", effectiveExpiry)
                put("licenseExpiry", effectiveExpiry)
                put("storeName", storeName.ifBlank { "Aksya Store" })
                put("hwid", mergedHwids)
                put("deviceId", currentDeviceHwid)
                put("max_devices", 2)
                put("device_count", existingHwids.size)
                put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
                put("appVersion", BuildConfig.VERSION_NAME)
                put("lastActive", nowStr)
                put("firstActive", existingCreatedAt ?: nowStr)
                put("updatedAt", System.currentTimeMillis())

                if (!localAdminPinHash.isNullOrBlank()) {
                    put("adminPinHash", localAdminPinHash)
                } else if (resolvedRemoteAdminHash.isNotBlank()) {
                    put("adminPinHash", resolvedRemoteAdminHash)
                }
            }

            val patchUrl = "$baseUrl/licenses/$cleanKey.json"
            val patchReq = Request.Builder()
                .url(patchUrl)
                .patch(patchJson.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(patchReq).execute().use { patchResp ->
                if (!patchResp.isSuccessful) {
                    Log.w(TAG, "Gagal simpan lisensi: HTTP ${patchResp.code}")
                }
            }

            // Also update info node in /stores/$cleanKey/info.json
            try {
                val infoPatchJson = JSONObject().apply {
                    put("licenseKey", rawKey)
                    put("licenseExpiry", patchJson.optString("licenseExpiry", "Selamanya / Unlimited"))
                    put("expiry", patchJson.optString("expiry", "Selamanya / Unlimited"))
                    put("licenseStatus", existingStatus)
                    put("appVersion", BuildConfig.VERSION_NAME)
                    put("deviceId", deviceId.ifBlank { LicenseManager.getDeviceHWID(context) })
                    put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
                    put("lastActive", nowStr)
                }
                val infoUrl = "$baseUrl/stores/$cleanKey/info.json"
                val infoReq = Request.Builder()
                    .url(infoUrl)
                    .patch(infoPatchJson.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(infoReq).execute().close()
            } catch (_: Exception) {}

            val msg = if (isNew) {
                "Lisensi '$rawKey' berhasil didaftarkan di Cloud Server."
            } else {
                "Lisensi '$rawKey' diverifikasi di Cloud Server (Status: $existingStatus)."
            }
            setLastSyncStatus(context, msg)
            Result.success(Pair(isNew, msg))
        } catch (e: Exception) {
            Log.e(TAG, "Error registerOrCheckLicense", e)
            val err = "Gagal koneksi ke Cloud Server: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    /**
     * Update PIN Admin & Kasir secara langsung ke Cloud Database
     * Memastikan PIN tetap bertahan dan tidak pernah kembali ke default saat aplikasi di-uninstall.
     */
    suspend fun updateRemotePin(
        context: Context,
        licenseKey: String,
        adminPinHash: String? = null,
        kasirPinHash: String? = null,
        users: List<AppUser>? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi belum diisi!"))

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        try {
            val pinPatch = JSONObject().apply {
                put("updatedAt", System.currentTimeMillis())
                put("lastActive", nowStr)
                if (!adminPinHash.isNullOrBlank()) put("adminPinHash", adminPinHash)
                if (!kasirPinHash.isNullOrBlank()) put("kasirPinHash", kasirPinHash)
            }
            val body = pinPatch.toString().toRequestBody(jsonMediaType)

            // 1. Update /licenses/{cleanKey}.json
            try {
                val req1 = Request.Builder().url("$baseUrl/licenses/$cleanKey.json").patch(body).build()
                client.newCall(req1).execute().close()
            } catch (_: Exception) {}

            // 2. Update /keys/{cleanKey}.json
            try {
                val req2 = Request.Builder().url("$baseUrl/keys/$cleanKey.json").patch(body).build()
                client.newCall(req2).execute().close()
            } catch (_: Exception) {}

            // 3. Update /stores/{cleanKey}/info.json
            try {
                val req3 = Request.Builder().url("$baseUrl/stores/$cleanKey/info.json").patch(body).build()
                client.newCall(req3).execute().close()
            } catch (_: Exception) {}

            // 4. Update /stores/{cleanKey}/users.json if users provided
            if (users != null && users.isNotEmpty()) {
                try {
                    val usersArray = JSONArray()
                    for (u in users) {
                        usersArray.put(JSONObject().apply {
                            put("phone", u.phone)
                            put("username", u.username)
                            put("pin", u.pin)
                            put("isAdmin", u.isAdmin)
                            put("activeUntil", u.activeUntil)
                            put("deviceId", u.deviceId ?: "")
                            put("storeName", u.storeName)
                            put("storeAddress", u.storeAddress)
                        })
                    }
                    val usersBody = usersArray.toString().toRequestBody(jsonMediaType)
                    val req4 = Request.Builder().url("$baseUrl/stores/$cleanKey/users.json").put(usersBody).build()
                    client.newCall(req4).execute().close()
                } catch (_: Exception) {}
            }

            Log.i(TAG, "PIN Admin/Kasir berhasil diupdate ke Cloud untuk lisensi $cleanKey")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Gagal update PIN ke cloud", e)
            Result.failure(e)
        }
    }

    /**
     * Backup SELURUH Data Room Database ke Firebase Realtime Database
     * Menggunakan node standar: `/stores/{cleanKey}/`
     * Mencakup: info, config, users, categories, products, incoming_stock, transactions, expenses, promos, customers
     */
    suspend fun backupAllData(
        context: Context,
        licenseKey: String,
        repository: CashierRepository,
        storeName: String = "",
        deviceId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) {
            return@withContext Result.failure(Exception("Kunci lisensi belum diisi!"))
        }

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        try {
            val categories = repository.getAllCategoriesList()
            val products = repository.getAllProductsList()
            val customers = repository.getAllCustomersList()
            val expenses = repository.getAllExpensesList()
            val promos = repository.getAllPromosList()
            val transactions = repository.getAllTransactionsList()
            val transactionItems = repository.getAllTransactionItemsList()
            val storeConfig = repository.getStoreConfig()
            val users = repository.getUsersList()
            val incomingRequests = repository.getAllIncomingRequestsList()
            val auditLogs = repository.getAllAuditLogsList()
            val variants = repository.getAllVariantsList()
            val toppings = repository.getAllToppingsList()

            val rootJson = JSONObject()

            // 1. Info Metadata
            val savedExpiry = LicenseManager.getSavedLicenseExpiry(context) ?: ""
            val licenseStatusInfo = LicenseManager.getLicenseStatusInfo(context)

            val sharedPref = context.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            val adminPinHash = sharedPref.getString("custom_admin_pin_hash", null)
            val salesResetTimestamp = sharedPref.getLong("sales_stats_reset_timestamp", 0L)

            val infoJson = JSONObject().apply {
                put("licenseKey", rawKey)
                put("storeName", storeConfig?.storeName ?: storeName.ifBlank { "Aksya Store" })
                put("deviceId", deviceId.ifBlank { LicenseManager.getDeviceHWID(context) })
                put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
                put("appVersion", BuildConfig.VERSION_NAME)
                put("licenseExpiry", savedExpiry.ifBlank { "Selamanya / Unlimited" })
                put("expiry", savedExpiry.ifBlank { "Selamanya / Unlimited" })
                put("licenseStatus", licenseStatusInfo.status.name)
                put("remainingDays", licenseStatusInfo.remainingDays ?: -1)
                put("lastBackupTime", nowStr)
                put("timestamp", System.currentTimeMillis())
                put("salesStatsResetTimestamp", salesResetTimestamp)
                if (!adminPinHash.isNullOrBlank()) put("adminPinHash", adminPinHash)
            }
            rootJson.put("info", infoJson)

            // 2. Store Config
            if (storeConfig != null) {
                rootJson.put("config", JSONObject().apply {
                    put("id", storeConfig.id)
                    put("storeName", storeConfig.storeName)
                    put("storeAddress", storeConfig.storeAddress)
                    put("ownerName", storeConfig.ownerName)
                    put("isShiftOpen", storeConfig.isShiftOpen)
                    put("shiftStartTime", storeConfig.shiftStartTime)
                    put("shiftStartDate", storeConfig.shiftStartDate)
                    put("shiftStartingCash", storeConfig.shiftStartingCash)
                    put("shiftOpenedBy", storeConfig.shiftOpenedBy)
                    put("isBarcodeEnabled", storeConfig.isBarcodeEnabled)
                    put("receiptFooter", storeConfig.receiptFooter)
                })
            }

            // 3. Users (Kasir & Admin)
            val usersArray = JSONArray()
            for (u in users) {
                usersArray.put(JSONObject().apply {
                    put("phone", u.phone)
                    put("username", u.username)
                    put("pin", u.pin)
                    put("isAdmin", u.isAdmin)
                    put("activeUntil", u.activeUntil)
                    put("deviceId", u.deviceId ?: "")
                    put("storeName", u.storeName)
                    put("storeAddress", u.storeAddress)
                })
            }
            rootJson.put("users", usersArray)

            // 4. Categories
            val catArray = JSONArray()
            for (c in categories) {
                catArray.put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                })
            }
            rootJson.put("categories", catArray)

            // 5. Products
            val prodArray = JSONArray()
            val catMap = categories.associate { it.id to it.name }
            for (p in products) {
                prodArray.put(JSONObject().apply {
                    put("id", p.id)
                    put("sku", p.sku)
                    put("name", p.name)
                    put("price", p.price)
                    put("stockQuantity", p.stockQuantity)
                    put("categoryId", p.categoryId)
                    put("category", catMap[p.categoryId] ?: "Umum")
                    put("isSynced", true)
                })
            }
            rootJson.put("products", prodArray)

            // 6. Incoming Stock Requests (Kasir -> Admin Verification Flow)
            val incomingArray = JSONArray()
            for (req in incomingRequests) {
                val reqItems = repository.getIncomingItemsForRequest(req.id)
                val itemsArr = JSONArray()
                for (itm in reqItems) {
                    itemsArr.put(JSONObject().apply {
                        put("id", itm.id)
                        put("productId", itm.productId)
                        put("productName", itm.productName)
                        put("productSku", itm.productSku)
                        put("currentStockBefore", itm.currentStockBefore)
                        put("incomingQuantity", itm.incomingQuantity)
                        if (itm.finalStockAfter != null) put("finalStockAfter", itm.finalStockAfter)
                    })
                }

                incomingArray.put(JSONObject().apply {
                    put("id", req.id)
                    put("batchNumber", req.batchNumber)
                    put("submittedByPhone", req.submittedByPhone)
                    put("submittedByName", req.submittedByName)
                    put("submittedAt", req.submittedAt)
                    put("notes", req.notes)
                    put("totalItemsCount", req.totalItemsCount)
                    put("totalQuantity", req.totalQuantity)
                    put("status", req.status)
                    if (req.verifiedByName != null) put("verifiedByName", req.verifiedByName)
                    if (req.verifiedAt != null) put("verifiedAt", req.verifiedAt)
                    if (req.rejectionReason != null) put("rejectionReason", req.rejectionReason)
                    put("items", itemsArr)
                })
            }
            rootJson.put("incoming_stock", incomingArray)

            // 7. Customers
            val custArray = JSONArray()
            for (cust in customers) {
                custArray.put(JSONObject().apply {
                    put("id", cust.id)
                    put("name", cust.name)
                    put("phone", cust.phone)
                    put("address", cust.address)
                })
            }
            rootJson.put("customers", custArray)

            // 8. Expenses
            val expArray = JSONArray()
            for (e in expenses) {
                expArray.put(JSONObject().apply {
                    put("id", e.id)
                    put("description", e.description)
                    put("amount", e.amount)
                    put("timestamp", e.timestamp)
                })
            }
            rootJson.put("expenses", expArray)

            // 9. Promos
            val promoArray = JSONArray()
            for (pr in promos) {
                promoArray.put(JSONObject().apply {
                    put("id", pr.id)
                    put("name", pr.name)
                    put("type", pr.type)
                    put("value", pr.value)
                    put("minTransaction", pr.minTransaction)
                    put("discountPercent", pr.discountPercent)
                    put("applyScope", pr.applyScope)
                    put("applicableProductIds", pr.applicableProductIds)
                    put("isActive", pr.isActive)
                })
            }
            rootJson.put("promos", promoArray)

            // 10. Transactions & Items (disimpan per key tx.id agar konsisten dengan pushSingleTransaction)
            val txMapJson = JSONObject()
            val itemsGrouped = transactionItems.groupBy { it.transactionId }

            for (tx in transactions) {
                val itmList = itemsGrouped[tx.id] ?: emptyList()
                val itmsSummary = itmList.joinToString(", ") { "${it.productName} (x${it.quantity})" }
                val txObj = JSONObject().apply {
                    put("id", tx.id)
                    put("customerName", tx.customerName)
                    put("timestamp", tx.timestamp)
                    put("paymentStatus", tx.paymentStatus)
                    put("paymentMethod", tx.paymentMethod)
                    put("totalAmount", tx.totalAmount)
                    put("paidAmount", tx.paidAmount)
                    put("remainingDebt", tx.remainingDebt)
                    put("itemsSummary", itmsSummary)
                    put("items", serializeTransactionItems(itmList))
                }
                txMapJson.put(tx.id, txObj)
            }
            rootJson.put("transactions", txMapJson)

            // 11. Audit Logs
            val logArray = JSONArray()
            for (l in auditLogs) {
                logArray.put(JSONObject().apply {
                    put("id", l.id)
                    put("timestamp", l.timestamp)
                    put("actionType", l.actionType)
                    put("actorName", l.actorName)
                    put("actorPhone", l.actorPhone)
                    put("actorRole", l.actorRole)
                    put("targetItem", l.targetItem)
                    put("description", l.description)
                    put("previousValue", l.previousValue)
                    put("newValue", l.newValue)
                    put("extraNotes", l.extraNotes)
                })
            }
            rootJson.put("audit_logs", logArray)

            // 12. Product Variants (Pilihan Rasa & Stok Varian)
            val variantArray = JSONArray()
            for (v in variants) {
                variantArray.put(JSONObject().apply {
                    put("id", v.id)
                    put("productId", v.productId)
                    put("name", v.name)
                    put("priceAdjustment", v.priceAdjustment)
                    put("stockQuantity", v.stockQuantity)
                    put("sku", v.sku)
                })
            }
            rootJson.put("variants", variantArray)

            // 13. Product Toppings (Topping Tambahan & Stok)
            val toppingArray = JSONArray()
            for (t in toppings) {
                toppingArray.put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("price", t.price)
                    put("stockQuantity", t.stockQuantity)
                    put("applicableCategory", t.applicableCategory)
                })
            }
            rootJson.put("toppings", toppingArray)

            // Simpan ke node standar /stores/$cleanKey.json
            val uploadUrl = "$baseUrl/stores/$cleanKey.json"
            val request = Request.Builder()
                .url(uploadUrl)
                .put(rootJson.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Firebase HTTP ${response.code}: $body"))
                }
            }

            val summary = "Backup Berhasil: ${products.size} Produk, ${categories.size} Kategori, ${incomingRequests.size} Pengajuan Stok, & ${transactions.size} Transaksi tersimpan rapi di Cloud Backup!"
            setLastSyncStatus(context, summary)
            Result.success(summary)
        } catch (e: Exception) {
            Log.e(TAG, "Error backupAllData", e)
            val err = "Gagal backup ke Cloud: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    /**
     * Pulihkan SELURUH Data dari Firebase Realtime Database
     * Mendukung pembacaan dari struktur baru /stores/{cleanKey} serta fallback /kasir_backup/{cleanKey}
     */
    suspend fun restoreAllData(
        context: Context,
        licenseKey: String,
        repository: CashierRepository
    ): Result<String> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) {
            return@withContext Result.failure(Exception("Kunci lisensi belum diisi!"))
        }

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        val candidatePaths = listOf(
            "$baseUrl/stores/$cleanKey.json",
            "$baseUrl/stores/${cleanKey.lowercase(Locale.ROOT)}.json",
            "$baseUrl/kasir_backup/$cleanKey.json",
            "$baseUrl/kasir_backup/${cleanKey.lowercase(Locale.ROOT)}.json",
            "$baseUrl/licenses/$cleanKey.json"
        ).distinct()

        var fetchedJson: JSONObject? = null

        for (url in candidatePaths) {
            try {
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string()?.trim() ?: ""
                        if (body.isNotEmpty() && body != "null" && body.startsWith("{")) {
                            fetchedJson = JSONObject(body)
                            return@use
                        }
                    }
                }
                if (fetchedJson != null) break
            } catch (e: Exception) {
                Log.w(TAG, "Candidate URL fetch failed: $url -> ${e.message}")
            }
        }

        if (fetchedJson == null) {
            val notFoundMsg = "Data untuk lisensi '$rawKey' tidak ditemukan di Cloud Database."
            setLastSyncStatus(context, notFoundMsg)
            return@withContext Result.failure(Exception(notFoundMsg))
        }

        try {
            val root = fetchedJson ?: return@withContext Result.failure(Exception("Data Cloud kosong"))

            // 1. Restore Kategori
            val catArray = root.optJSONArray("categories") ?: JSONArray()
            val categoriesList = mutableListOf<Category>()
            for (i in 0 until catArray.length()) {
                val obj = catArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isNotBlank()) {
                    categoriesList.add(
                        Category(
                            id = obj.optInt("id", 0),
                            name = name
                        )
                    )
                }
            }

            // 2. Restore Produk
            val prodArray = root.optJSONArray("products") ?: JSONArray()
            val productsList = mutableListOf<Product>()
            for (i in 0 until prodArray.length()) {
                val obj = prodArray.optJSONObject(i) ?: continue
                val pName = obj.optString("name", "Produk ${i + 1}").trim()
                val pCategory = obj.optString("category", "").trim()
                val pCategoryId = obj.optInt("categoryId", 1)

                if (pCategory.isNotBlank() && pCategory != "-") {
                    val keyLower = pCategory.lowercase(Locale.ROOT)
                    if (!categoriesList.any { it.name.lowercase(Locale.ROOT) == keyLower }) {
                        categoriesList.add(Category(name = pCategory))
                    }
                }

                productsList.add(
                    Product(
                        id = obj.optInt("id", 0),
                        sku = obj.optString("sku", "SKU-${i + 1}"),
                        name = pName,
                        price = obj.optDouble("price", 0.0),
                        stockQuantity = obj.optInt("stockQuantity", 0),
                        categoryId = pCategoryId,
                        isSynced = true
                    )
                )
            }

            // 3. Restore Pelanggan
            val custArray = root.optJSONArray("customers") ?: JSONArray()
            val customersList = mutableListOf<Customer>()
            for (i in 0 until custArray.length()) {
                val obj = custArray.optJSONObject(i) ?: continue
                customersList.add(
                    Customer(
                        id = obj.optInt("id", 0),
                        name = obj.optString("name", "Pelanggan"),
                        phone = obj.optString("phone", "-"),
                        address = obj.optString("address", "-")
                    )
                )
            }

            // 4. Restore Pengeluaran
            val expArray = root.optJSONArray("expenses") ?: JSONArray()
            val expensesList = mutableListOf<Expense>()
            for (i in 0 until expArray.length()) {
                val obj = expArray.optJSONObject(i) ?: continue
                expensesList.add(
                    Expense(
                        id = obj.optInt("id", 0),
                        description = obj.optString("description", "Pengeluaran"),
                        amount = obj.optDouble("amount", 0.0),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }

            // 5. Restore Promo
            val promoArray = root.optJSONArray("promos") ?: JSONArray()
            val promosList = mutableListOf<Promo>()
            for (i in 0 until promoArray.length()) {
                val obj = promoArray.optJSONObject(i) ?: continue
                promosList.add(
                    Promo(
                        id = obj.optInt("id", 0),
                        name = obj.optString("name", "Promo"),
                        type = obj.optString("type", "diskon_persen"),
                        value = obj.optDouble("value", obj.optDouble("discountPercent", 0.0)),
                        minTransaction = obj.optDouble("minTransaction", 0.0),
                        isActive = obj.optBoolean("isActive", true),
                        discountPercent = obj.optDouble("discountPercent", 0.0),
                        applyScope = obj.optString("applyScope", "ALL"),
                        applicableProductIds = obj.optString("applicableProductIds", "")
                    )
                )
            }

            // 6. Restore Transaksi & Items (mendukung JSONArray maupun JSONObject + rekalkulasi dari itemsSummary)
            val rawTxPairs = mutableListOf<Pair<String, JSONObject>>()
            val txNode = root.opt("transactions")
            when (txNode) {
                is JSONArray -> {
                    for (i in 0 until txNode.length()) {
                        val obj = txNode.optJSONObject(i) ?: continue
                        rawTxPairs.add("TR-${System.currentTimeMillis()}-$i" to obj)
                    }
                }
                is JSONObject -> {
                    val keysIter = txNode.keys()
                    while (keysIter.hasNext()) {
                        val k = keysIter.next()
                        val obj = txNode.optJSONObject(k) ?: continue
                        rawTxPairs.add(k to obj)
                    }
                }
            }

            val dedupTxMap = LinkedHashMap<String, Pair<Transaction, List<TransactionItem>>>()
            for ((fallbackId, obj) in rawTxPairs) {
                val txId = obj.optString("id", fallbackId).trim().ifBlank { fallbackId }
                val totalAmount = obj.optDouble("totalAmount", 0.0)
                val payStatus = obj.optString("paymentStatus", "LUNAS")

                val tx = Transaction(
                    id = txId,
                    customerName = obj.optString("customerName", "Umum"),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    paymentStatus = payStatus,
                    paymentMethod = obj.optString("paymentMethod", "CASH"),
                    totalAmount = totalAmount,
                    paidAmount = obj.optDouble("paidAmount", if (payStatus.equals("PIUTANG", ignoreCase = true)) 0.0 else totalAmount),
                    remainingDebt = obj.optDouble("remainingDebt", if (payStatus.equals("PIUTANG", ignoreCase = true)) totalAmount else 0.0)
                )
                val parsedItems = parseTransactionItemsFromJsonOrSummary(txId, obj, productsList)

                val existing = dedupTxMap[txId]
                if (existing == null) {
                    dedupTxMap[txId] = tx to parsedItems
                } else {
                    val mergedTx = if (tx.paymentStatus.equals("LUNAS", ignoreCase = true)) tx else existing.first
                    val mergedItems = if (existing.second.isNotEmpty()) existing.second else parsedItems
                    dedupTxMap[txId] = mergedTx to mergedItems
                }
            }

            val transactionsList = mutableListOf<Transaction>()
            val itemsList = mutableListOf<TransactionItem>()
            for ((_, pair) in dedupTxMap) {
                transactionsList.add(pair.first)
                itemsList.addAll(pair.second)
            }

            // 7. Restore Store Config
            val storeObj = root.optJSONObject("config") ?: root.optJSONObject("storeConfig")
            val storeConfig = if (storeObj != null) {
                StoreConfig(
                    id = storeObj.optInt("id", 1),
                    storeName = storeObj.optString("storeName", "Aksya Store"),
                    storeAddress = storeObj.optString("storeAddress", "-"),
                    ownerName = storeObj.optString("ownerName", "Owner"),
                    isShiftOpen = storeObj.optBoolean("isShiftOpen", false),
                    shiftStartTime = storeObj.optLong("shiftStartTime", 0L),
                    shiftStartDate = storeObj.optString("shiftStartDate", ""),
                    shiftStartingCash = storeObj.optDouble("shiftStartingCash", 0.0),
                    shiftOpenedBy = storeObj.optString("shiftOpenedBy", ""),
                    isBarcodeEnabled = storeObj.optBoolean("isBarcodeEnabled", true),
                    receiptFooter = storeObj.optString("receiptFooter", "Terima kasih atas kunjungan Anda!")
                )
            } else null

            // 8. Restore Users
            val userArray = root.optJSONArray("users") ?: JSONArray()
            val usersList = mutableListOf<AppUser>()
            val sharedPref = context.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            val spEditor = sharedPref.edit()

            for (i in 0 until userArray.length()) {
                val uObj = userArray.optJSONObject(i) ?: continue
                val uPhone = uObj.optString("phone", "081234567890")
                val uPin = uObj.optString("pin", "123456")
                val uIsAdmin = uObj.optBoolean("isAdmin", false)

                // Restore custom Admin PIN into SharedPreferences so it survives reinstall immediately
                if (uIsAdmin || uPhone == "085888098639") {
                    if (uPin.isNotBlank()) {
                        spEditor.putString("custom_admin_pin_hash", uPin)
                    }
                }

                usersList.add(
                    AppUser(
                        phone = uPhone,
                        pin = uPin,
                        activeUntil = uObj.optLong("activeUntil", Long.MAX_VALUE),
                        deviceId = uObj.optString("deviceId", "").takeIf { it.isNotBlank() && it != "null" },
                        isAdmin = uIsAdmin,
                        username = uObj.optString("username", "User"),
                        storeName = uObj.optString("storeName", ""),
                        storeAddress = uObj.optString("storeAddress", "")
                    )
                )
            }

            // Also check info node for adminPinHash (migrating legacy raw PIN to hash without storing raw)
            val infoNode = root.optJSONObject("info")
            if (infoNode != null) {
                val rRaw = infoNode.optString("adminPinRaw", "")
                val rHash = infoNode.optString("adminPinHash", "").ifBlank {
                    rRaw.takeIf { it.isNotBlank() }?.let { SecurityUtils.hashPin(it) } ?: ""
                }
                if (rHash.isNotBlank()) spEditor.putString("custom_admin_pin_hash", rHash)
                spEditor.remove("custom_admin_pin_raw")
                spEditor.remove("custom_kasir_pin_raw")
                if (infoNode.has("salesStatsResetTimestamp") && !infoNode.isNull("salesStatsResetTimestamp")) {
                    val cloudResetTs = infoNode.optLong("salesStatsResetTimestamp", 0L)
                    val localResetTs = sharedPref.getLong("sales_stats_reset_timestamp", 0L)
                    if (cloudResetTs > localResetTs) {
                        spEditor.putLong("sales_stats_reset_timestamp", cloudResetTs)
                    }
                }
            }
            spEditor.apply()

            // Guarantee Admin user is in usersList with the restored custom PIN hash
            val finalAdminPinHash = sharedPref.getString("custom_admin_pin_hash", null)
                ?: SecurityUtils.hashPin("888888")
            val adminInList = usersList.find { it.isAdmin || it.phone == "085888098639" }
            if (adminInList == null) {
                usersList.add(
                    AppUser(
                        phone = "085888098639",
                        username = "Administrator",
                        pin = finalAdminPinHash,
                        activeUntil = Long.MAX_VALUE,
                        isAdmin = true
                    )
                )
            } else if (finalAdminPinHash.isNotBlank()) {
                val idx = usersList.indexOf(adminInList)
                usersList[idx] = adminInList.copy(pin = finalAdminPinHash)
            }

            // Guarantee Kasir user is in usersList
            val finalKasirPin = sharedPref.getString("custom_kasir_pin_hash", null) ?: "123456"
            val kasirInList = usersList.find { !it.isAdmin && (it.phone == "081234567890" || it.username.contains("Kasir", ignoreCase = true)) }
            if (kasirInList == null) {
                usersList.add(
                    AppUser(
                        phone = "081234567890",
                        username = "Kasir 1",
                        pin = finalKasirPin,
                        activeUntil = Long.MAX_VALUE,
                        isAdmin = false
                    )
                )
            } else if (finalKasirPin.isNotBlank()) {
                val idx = usersList.indexOf(kasirInList)
                usersList[idx] = kasirInList.copy(pin = finalKasirPin)
            }

            // 9. Restore Incoming Stock Requests
            val incArray = root.optJSONArray("incoming_stock") ?: JSONArray()
            val incomingReqList = mutableListOf<IncomingStockRequest>()
            val incomingItemsList = mutableListOf<IncomingStockItem>()

            for (i in 0 until incArray.length()) {
                val incObj = incArray.optJSONObject(i) ?: continue
                val reqId = incObj.optLong("id", (i + 1).toLong())
                val req = IncomingStockRequest(
                    id = reqId,
                    batchNumber = incObj.optString("batchNumber", "BM-${System.currentTimeMillis()}-$i"),
                    submittedByPhone = incObj.optString("submittedByPhone", "-"),
                    submittedByName = incObj.optString("submittedByName", "Kasir"),
                    submittedAt = incObj.optLong("submittedAt", System.currentTimeMillis()),
                    notes = incObj.optString("notes", ""),
                    totalItemsCount = incObj.optInt("totalItemsCount", 0),
                    totalQuantity = incObj.optInt("totalQuantity", 0),
                    status = incObj.optString("status", "PENDING"),
                    verifiedByName = incObj.optString("verifiedByName", "").takeIf { it.isNotBlank() && it != "null" },
                    verifiedAt = if (incObj.has("verifiedAt") && !incObj.isNull("verifiedAt")) incObj.optLong("verifiedAt") else null,
                    rejectionReason = incObj.optString("rejectionReason", "").takeIf { it.isNotBlank() && it != "null" }
                )
                incomingReqList.add(req)

                val itmsArr = incObj.optJSONArray("items") ?: JSONArray()
                for (j in 0 until itmsArr.length()) {
                    val itmObj = itmsArr.optJSONObject(j) ?: continue
                    incomingItemsList.add(
                        IncomingStockItem(
                            id = itmObj.optLong("id", 0L),
                            requestId = reqId,
                            productId = itmObj.optInt("productId", 0),
                            productName = itmObj.optString("productName", "Barang"),
                            productSku = itmObj.optString("productSku", ""),
                            currentStockBefore = itmObj.optInt("currentStockBefore", 0),
                            incomingQuantity = itmObj.optInt("incomingQuantity", 0),
                            finalStockAfter = if (itmObj.has("finalStockAfter") && !itmObj.isNull("finalStockAfter")) itmObj.optInt("finalStockAfter") else null
                        )
                    )
                }
            }

            // 11. Audit Logs
            val auditLogsList = mutableListOf<CashierAuditLog>()
            val logsArray = root.optJSONArray("audit_logs")
            if (logsArray != null) {
                for (i in 0 until logsArray.length()) {
                    val obj = logsArray.optJSONObject(i) ?: continue
                    auditLogsList.add(
                        CashierAuditLog(
                            id = obj.optLong("id", 0L),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            actionType = obj.optString("actionType", "ACTIVITY"),
                            actorName = obj.optString("actorName", "Kasir"),
                            actorPhone = obj.optString("actorPhone", ""),
                            actorRole = obj.optString("actorRole", "KASIR"),
                            targetItem = obj.optString("targetItem", "-"),
                            description = obj.optString("description", ""),
                            previousValue = obj.optString("previousValue", ""),
                            newValue = obj.optString("newValue", ""),
                            extraNotes = obj.optString("extraNotes", "")
                        )
                    )
                }
            }

            // Pulihkan histori item terjual dari Audit Logs jika ada transaksi lama yang belum memiliki rincian items
            val existingTxIds = transactionsList.map { it.id }.toMutableSet()
            val txIdsWithItems = itemsList.map { it.transactionId }.toMutableSet()
            for (log in auditLogsList) {
                if (log.actionType.equals("TRANSACTION", ignoreCase = true)) {
                    val txId = log.targetItem.removePrefix("Nota #").trim()
                    if (txId.isNotBlank() && !txIdsWithItems.contains(txId)) {
                        val summaryRaw = log.previousValue.removePrefix("Stok berkurang:").trim()
                        val recoveredItems = parseSummaryStringToItems(txId, summaryRaw, productsList)
                        if (recoveredItems.isNotEmpty()) {
                            itemsList.addAll(recoveredItems)
                            txIdsWithItems.add(txId)
                            if (!existingTxIds.contains(txId)) {
                                val estTotal = recoveredItems.sumOf { it.price * it.quantity }
                                transactionsList.add(
                                    Transaction(
                                        id = txId,
                                        customerName = "Pelanggan",
                                        timestamp = log.timestamp,
                                        paymentStatus = "LUNAS",
                                        paymentMethod = "CASH",
                                        totalAmount = estTotal,
                                        paidAmount = estTotal,
                                        remainingDebt = 0.0
                                    )
                                )
                                existingTxIds.add(txId)
                            }
                        }
                    }
                }
            }

            // 11. Restore Product Variants
            val varArray = root.optJSONArray("variants") ?: JSONArray()
            val variantsList = mutableListOf<ProductVariant>()
            for (i in 0 until varArray.length()) {
                val obj = varArray.optJSONObject(i) ?: continue
                variantsList.add(
                    ProductVariant(
                        id = obj.optInt("id", 0),
                        productId = obj.optInt("productId", 0),
                        name = obj.optString("name", "Varian"),
                        priceAdjustment = obj.optDouble("priceAdjustment", 0.0),
                        stockQuantity = obj.optInt("stockQuantity", 20),
                        sku = obj.optString("sku", "")
                    )
                )
            }

            // 12. Restore Product Toppings
            val topArray = root.optJSONArray("toppings") ?: JSONArray()
            val toppingsList = mutableListOf<ProductTopping>()
            for (i in 0 until topArray.length()) {
                val obj = topArray.optJSONObject(i) ?: continue
                toppingsList.add(
                    ProductTopping(
                        id = obj.optInt("id", 0),
                        name = obj.optString("name", "Topping"),
                        price = obj.optDouble("price", 3000.0),
                        stockQuantity = obj.optInt("stockQuantity", 50),
                        applicableCategory = obj.optString("applicableCategory", "ALL")
                    )
                )
            }

            // Eksekusi masukkan ke Room Database lokal
            repository.restoreFullDatabase(
                categories = categoriesList,
                products = productsList,
                customers = customersList,
                expenses = expensesList,
                promos = promosList,
                transactions = transactionsList,
                transactionItems = itemsList,
                storeConfig = storeConfig,
                users = usersList,
                incomingRequests = incomingReqList,
                incomingItems = incomingItemsList,
                auditLogs = auditLogsList,
                variants = variantsList,
                toppings = toppingsList
            )

            val summary = "Sinkronisasi Berhasil: ${productsList.size} Produk (${variantsList.size} Varian Rasa, ${toppingsList.size} Topping), ${categoriesList.size} Kategori, ${incomingReqList.size} Pengajuan Stok & ${transactionsList.size} Transaksi dipulihkan dari Cloud Server!"
            setLastSyncStatus(context, summary)
            Result.success(summary)
        } catch (e: Exception) {
            Log.e(TAG, "Error restoreAllData parsing", e)
            val err = "Gagal memproses data Cloud: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    /**
     * Sinkronisasi Produk & Kategori ke /stores/{cleanKey}/products.json & /categories.json
     * Juga menyinkronkan data varian rasa & topping ke /variants.json & /toppings.json
     */
    suspend fun uploadProducts(
        context: Context,
        licenseKey: String,
        products: List<Product>,
        categoryNamesMap: Map<Int, String> = emptyMap(),
        variants: List<ProductVariant> = emptyList(),
        toppings: List<ProductTopping> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val prodArray = JSONArray()
            for (p in products) {
                prodArray.put(JSONObject().apply {
                    put("id", p.id)
                    put("sku", p.sku)
                    put("name", p.name)
                    put("price", p.price)
                    put("stockQuantity", p.stockQuantity)
                    put("categoryId", p.categoryId)
                    put("category", categoryNamesMap[p.categoryId] ?: "Umum")
                    put("isSynced", true)
                })
            }

            val prodUrl = "$baseUrl/stores/$cleanKey/products.json"
            val req = Request.Builder()
                .url(prodUrl)
                .put(prodArray.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Cloud HTTP ${resp.code}"))
                }
            }

            val uniqueCats = categoryNamesMap.map { (id, name) ->
                JSONObject().apply {
                    put("id", id)
                    put("name", name)
                }
            }
            val catArray = JSONArray(uniqueCats)
            val catUrl = "$baseUrl/stores/$cleanKey/categories.json"
            val catReq = Request.Builder()
                .url(catUrl)
                .put(catArray.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(catReq).execute().close()

            val varArray = JSONArray()
            for (v in variants) {
                varArray.put(JSONObject().apply {
                    put("id", v.id)
                    put("productId", v.productId)
                    put("name", v.name)
                    put("priceAdjustment", v.priceAdjustment)
                    put("stockQuantity", v.stockQuantity)
                    put("sku", v.sku)
                })
            }
            val varUrl = "$baseUrl/stores/$cleanKey/variants.json"
            val varReq = Request.Builder()
                .url(varUrl)
                .put(varArray.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(varReq).execute().close()

            val topArray = JSONArray()
            for (t in toppings) {
                topArray.put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("price", t.price)
                    put("stockQuantity", t.stockQuantity)
                    put("applicableCategory", t.applicableCategory)
                })
            }
            val topUrl = "$baseUrl/stores/$cleanKey/toppings.json"
            val topReq = Request.Builder()
                .url(topUrl)
                .put(topArray.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(topReq).execute().close()

            val msg = "${products.size} Produk, ${variants.size} Varian & ${toppings.size} Topping berhasil disinkronkan ke Cloud Server!"
            setLastSyncStatus(context, msg)
            Result.success(msg)
        } catch (e: Exception) {
            Log.e(TAG, "Error uploadProducts", e)
            val err = "Gagal upload produk ke Cloud: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    /**
     * Wajib Simpan Langsung 1 Transaksi ke Firebase Cloud (/stores/{cleanKey}/transactions/{txId}.json)
     * Tanpa Harus Menunggu Cadangkan Manual.
     */
    suspend fun pushSingleTransaction(
        context: Context,
        licenseKey: String,
        transaction: Transaction,
        itemsSummary: String,
        items: List<TransactionItem> = emptyList()
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val txObj = JSONObject().apply {
                put("id", transaction.id)
                put("customerName", transaction.customerName)
                put("timestamp", transaction.timestamp)
                put("paymentStatus", transaction.paymentStatus)
                put("paymentMethod", transaction.paymentMethod)
                put("totalAmount", transaction.totalAmount)
                put("paidAmount", transaction.paidAmount)
                put("remainingDebt", transaction.remainingDebt)
                put("itemsSummary", itemsSummary)
                if (items.isNotEmpty()) {
                    put("items", serializeTransactionItems(items))
                }
            }

            // Simpan langsung di node khusus ID transaksi agar tidak menimpa data transaksi lain
            val txUrl = "$baseUrl/stores/$cleanKey/transactions/${transaction.id}.json"
            val req = Request.Builder()
                .url(txUrl)
                .put(txObj.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Cloud HTTP ${resp.code}"))
                }
            }

            val msg = "Transaksi #${transaction.id} wajib tersimpan otomatis di Firebase Realtime Database!"
            setLastSyncStatus(context, msg)
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Error pushSingleTransaction", e)
            val err = "Gagal kirim transaksi ke Firebase Cloud: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    /**
     * Sinkronisasi Transaksi Penjualan Kumulatif ke /stores/{cleanKey}/transactions.json
     * Menggunakan PATCH keyed by tx.id agar tidak pernah menimpa transaksi lain di Cloud.
     */
    suspend fun syncTransactions(
        context: Context,
        licenseKey: String,
        transactions: List<Transaction>,
        itemsMap: Map<String, String> = emptyMap(),
        transactionItemsMap: Map<String, List<TransactionItem>> = emptyMap()
    ): Result<Int> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            if (transactions.isEmpty()) {
                return@withContext Result.success(0)
            }
            val txPatchObj = JSONObject()
            for (tx in transactions) {
                val txItems = transactionItemsMap[tx.id] ?: emptyList()
                val itmsSummary = itemsMap[tx.id]
                    ?: txItems.joinToString(", ") { "${it.productName} (x${it.quantity})" }
                val txObj = JSONObject().apply {
                    put("id", tx.id)
                    put("customerName", tx.customerName)
                    put("timestamp", tx.timestamp)
                    put("paymentStatus", tx.paymentStatus)
                    put("paymentMethod", tx.paymentMethod)
                    put("totalAmount", tx.totalAmount)
                    put("paidAmount", tx.paidAmount)
                    put("remainingDebt", tx.remainingDebt)
                    put("itemsSummary", itmsSummary)
                    if (txItems.isNotEmpty()) {
                        put("items", serializeTransactionItems(txItems))
                    }
                }
                txPatchObj.put(tx.id, txObj)
            }

            val txUrl = "$baseUrl/stores/$cleanKey/transactions.json"
            val req = Request.Builder()
                .url(txUrl)
                .patch(txPatchObj.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Cloud HTTP ${resp.code}"))
                }
            }

            val msg = "${transactions.size} Transaksi berhasil disinkronkan ke Cloud Server!"
            setLastSyncStatus(context, msg)
            Result.success(transactions.size)
        } catch (e: Exception) {
            Log.e(TAG, "Error syncTransactions", e)
            val err = "Gagal sinkron transaksi ke Cloud: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    /**
     * Unduh Produk dari Cloud Server
     */
    suspend fun downloadProducts(
        context: Context,
        licenseKey: String,
        categoriesByName: Map<String, Int> = emptyMap()
    ): Result<Pair<List<Product>, List<String>>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))

        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            var body = ""
            val urlsToTry = listOf(
                "$baseUrl/stores/$cleanKey/products.json",
                "$baseUrl/kasir_backup/$cleanKey/products.json"
            )

            for (u in urlsToTry) {
                val req = Request.Builder().url(u).get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val str = resp.body?.string()?.trim() ?: ""
                        if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                            body = str
                            return@use
                        }
                    }
                }
                if (body.isNotBlank()) break
            }

            if (body.isEmpty() || body == "null") {
                return@withContext Result.success(Pair(emptyList(), emptyList()))
            }

            val list = mutableListOf<Product>()
            val newCategoryNames = mutableListOf<String>()
            val array = JSONArray(body)

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catName = obj.optString("category", "").trim()
                if (catName.isNotBlank() && catName != "-") {
                    newCategoryNames.add(catName)
                }
                val assignedCatId = if (catName.isNotBlank() && categoriesByName.containsKey(catName.lowercase(Locale.ROOT))) {
                    categoriesByName[catName.lowercase(Locale.ROOT)] ?: 1
                } else {
                    obj.optInt("categoryId", 1)
                }

                list.add(
                    Product(
                        id = obj.optInt("id", 0),
                        sku = obj.optString("sku", "SKU-${i + 1}"),
                        name = obj.optString("name", "Produk ${i + 1}"),
                        price = obj.optDouble("price", 0.0),
                        stockQuantity = obj.optInt("stockQuantity", 0),
                        categoryId = assignedCatId,
                        isSynced = true
                    )
                )
            }

            val msg = "${list.size} produk berhasil diunduh dari Cloud Server"
            setLastSyncStatus(context, msg)
            Result.success(Pair(list, newCategoryNames.distinct()))
        } catch (e: Exception) {
            Log.e(TAG, "Error downloadProducts", e)
            val err = "Gagal unduh produk dari Cloud: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }

    suspend fun downloadVariants(
        context: Context,
        licenseKey: String
    ): Result<List<ProductVariant>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/variants.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<ProductVariant>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            list.add(
                                ProductVariant(
                                    id = obj.optInt("id", 0),
                                    productId = obj.optInt("productId", 0),
                                    name = obj.optString("name", ""),
                                    priceAdjustment = obj.optDouble("priceAdjustment", 0.0),
                                    stockQuantity = obj.optInt("stockQuantity", 0),
                                    sku = obj.optString("sku", "")
                                )
                            )
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadToppings(
        context: Context,
        licenseKey: String
    ): Result<List<ProductTopping>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/toppings.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<ProductTopping>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            list.add(
                                ProductTopping(
                                    id = obj.optInt("id", 0),
                                    name = obj.optString("name", ""),
                                    price = obj.optDouble("price", 0.0),
                                    stockQuantity = obj.optInt("stockQuantity", 0),
                                    applicableCategory = obj.optString("applicableCategory", "ALL")
                                )
                            )
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadStoreConfig(
        context: Context,
        licenseKey: String,
        config: StoreConfig
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val json = JSONObject().apply {
                put("id", config.id)
                put("storeName", config.storeName)
                put("storeAddress", config.storeAddress)
                put("ownerName", config.ownerName)
                put("isShiftOpen", config.isShiftOpen)
                put("shiftStartTime", config.shiftStartTime)
                put("shiftStartDate", config.shiftStartDate)
                put("shiftStartingCash", config.shiftStartingCash)
                put("shiftOpenedBy", config.shiftOpenedBy)
                put("isBarcodeEnabled", config.isBarcodeEnabled)
                put("receiptFooter", config.receiptFooter)
            }

            val url = "$baseUrl/stores/$cleanKey/config.json"
            val req = Request.Builder()
                .url(url)
                .put(json.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Cloud HTTP ${resp.code}"))
                }
            }
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Error uploadStoreConfig", e)
            Result.failure(e)
        }
    }

    suspend fun downloadStoreConfig(
        context: Context,
        licenseKey: String
    ): Result<StoreConfig?> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/config.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("{")) {
                        val obj = JSONObject(str)
                        val config = StoreConfig(
                            id = obj.optInt("id", 1),
                            storeName = obj.optString("storeName", "LICERIA"),
                            storeAddress = obj.optString("storeAddress", "pemalang"),
                            ownerName = obj.optString("ownerName", "Owner"),
                            isShiftOpen = obj.optBoolean("isShiftOpen", false),
                            shiftStartTime = obj.optLong("shiftStartTime", 0L),
                            shiftStartDate = obj.optString("shiftStartDate", ""),
                            shiftStartingCash = obj.optDouble("shiftStartingCash", 0.0),
                            shiftOpenedBy = obj.optString("shiftOpenedBy", ""),
                            isBarcodeEnabled = obj.optBoolean("isBarcodeEnabled", true),
                            receiptFooter = obj.optString("receiptFooter", "Terima kasih atas kunjungan Anda :)")
                        )
                        return@withContext Result.success(config)
                    }
                }
            }
            Result.success(null)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Upload & Download Promo / Diskon (/stores/{cleanKey}/promos.json)
     */
    suspend fun uploadPromos(
        context: Context,
        licenseKey: String,
        promos: List<Promo>
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val arr = JSONArray()
            for (pr in promos) {
                arr.put(JSONObject().apply {
                    put("id", pr.id)
                    put("name", pr.name)
                    put("type", pr.type)
                    put("value", pr.value)
                    put("minTransaction", pr.minTransaction)
                    put("discountPercent", pr.discountPercent)
                    put("applyScope", pr.applyScope)
                    put("applicableProductIds", pr.applicableProductIds)
                    put("isActive", pr.isActive)
                })
            }
            val url = "$baseUrl/stores/$cleanKey/promos.json"
            val req = Request.Builder().url(url).put(arr.toString().toRequestBody(jsonMediaType)).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(true) else Result.failure(Exception("Cloud HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadPromos(
        context: Context,
        licenseKey: String
    ): Result<List<Promo>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/promos.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<Promo>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            list.add(
                                Promo(
                                    id = obj.optInt("id", 0),
                                    name = obj.optString("name", "Promo"),
                                    type = obj.optString("type", "NOMINAL"),
                                    value = obj.optDouble("value", 0.0),
                                    minTransaction = obj.optDouble("minTransaction", 0.0),
                                    discountPercent = obj.optDouble("discountPercent", 0.0),
                                    applyScope = obj.optString("applyScope", "ALL"),
                                    applicableProductIds = obj.optString("applicableProductIds", ""),
                                    isActive = obj.optBoolean("isActive", true)
                                )
                            )
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Upload & Download Pengajuan & Opname Stok Masuk (/stores/{cleanKey}/incoming_stock.json)
     */
    suspend fun uploadIncomingStockRequests(
        context: Context,
        licenseKey: String,
        requests: List<IncomingStockRequest>,
        itemsMap: Map<Long, List<IncomingStockItem>> = emptyMap()
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val arr = JSONArray()
            for (req in requests) {
                val itms = itemsMap[req.id] ?: emptyList()
                val itmsArr = JSONArray()
                for (itm in itms) {
                    itmsArr.put(JSONObject().apply {
                        put("id", itm.id)
                        put("productId", itm.productId)
                        put("productName", itm.productName)
                        put("productSku", itm.productSku)
                        put("currentStockBefore", itm.currentStockBefore)
                        put("incomingQuantity", itm.incomingQuantity)
                        if (itm.finalStockAfter != null) put("finalStockAfter", itm.finalStockAfter)
                    })
                }
                arr.put(JSONObject().apply {
                    put("id", req.id)
                    put("batchNumber", req.batchNumber)
                    put("submittedByPhone", req.submittedByPhone)
                    put("submittedByName", req.submittedByName)
                    put("submittedAt", req.submittedAt)
                    put("notes", req.notes)
                    put("totalItemsCount", req.totalItemsCount)
                    put("totalQuantity", req.totalQuantity)
                    put("status", req.status)
                    if (req.verifiedByName != null) put("verifiedByName", req.verifiedByName)
                    if (req.verifiedAt != null) put("verifiedAt", req.verifiedAt)
                    if (req.rejectionReason != null) put("rejectionReason", req.rejectionReason)
                    put("items", itmsArr)
                })
            }
            val url = "$baseUrl/stores/$cleanKey/incoming_stock.json"
            val req = Request.Builder().url(url).put(arr.toString().toRequestBody(jsonMediaType)).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(true) else Result.failure(Exception("Cloud HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadIncomingStockRequests(
        context: Context,
        licenseKey: String
    ): Result<List<Pair<IncomingStockRequest, List<IncomingStockItem>>>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/incoming_stock.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<Pair<IncomingStockRequest, List<IncomingStockItem>>>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val reqObj = IncomingStockRequest(
                                id = obj.optLong("id", 0L),
                                batchNumber = obj.optString("batchNumber", "B-$i"),
                                submittedByPhone = obj.optString("submittedByPhone", "08123456789"),
                                submittedByName = obj.optString("submittedByName", "Kasir 1"),
                                submittedAt = obj.optLong("submittedAt", System.currentTimeMillis()),
                                notes = obj.optString("notes", ""),
                                totalItemsCount = obj.optInt("totalItemsCount", 1),
                                totalQuantity = obj.optInt("totalQuantity", 1),
                                status = obj.optString("status", "PENDING"),
                                verifiedByName = if (obj.has("verifiedByName")) obj.optString("verifiedByName") else null,
                                verifiedAt = if (obj.has("verifiedAt")) obj.optLong("verifiedAt") else null,
                                rejectionReason = if (obj.has("rejectionReason")) obj.optString("rejectionReason") else null
                            )
                            val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                            val itemsList = mutableListOf<IncomingStockItem>()
                            for (j in 0 until itemsArr.length()) {
                                val itmObj = itemsArr.getJSONObject(j)
                                itemsList.add(
                                    IncomingStockItem(
                                        id = itmObj.optLong("id", 0L),
                                        requestId = reqObj.id,
                                        productId = itmObj.optInt("productId", 0),
                                        productName = itmObj.optString("productName", ""),
                                        productSku = itmObj.optString("productSku", ""),
                                        currentStockBefore = itmObj.optInt("currentStockBefore", 0),
                                        incomingQuantity = itmObj.optInt("incomingQuantity", 0),
                                        finalStockAfter = if (itmObj.has("finalStockAfter")) itmObj.optInt("finalStockAfter") else null
                                    )
                                )
                            }
                            list.add(Pair(reqObj, itemsList))
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Upload & Download Audit Logs / Log Aktivitas (/stores/{cleanKey}/audit_logs.json)
     */
    suspend fun uploadAuditLogs(
        context: Context,
        licenseKey: String,
        logs: List<CashierAuditLog>
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val arr = JSONArray()
            for (l in logs.take(100)) {
                arr.put(JSONObject().apply {
                    put("id", l.id)
                    put("timestamp", l.timestamp)
                    put("actionType", l.actionType)
                    put("actorName", l.actorName)
                    put("actorPhone", l.actorPhone)
                    put("actorRole", l.actorRole)
                    put("targetItem", l.targetItem)
                    put("description", l.description)
                    put("previousValue", l.previousValue)
                    put("newValue", l.newValue)
                    put("extraNotes", l.extraNotes)
                })
            }
            val url = "$baseUrl/stores/$cleanKey/audit_logs.json"
            val req = Request.Builder().url(url).put(arr.toString().toRequestBody(jsonMediaType)).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(true) else Result.failure(Exception("Cloud HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadAuditLogs(
        context: Context,
        licenseKey: String
    ): Result<List<CashierAuditLog>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/audit_logs.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<CashierAuditLog>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            list.add(
                                CashierAuditLog(
                                    id = obj.optLong("id", 0L),
                                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                                    actionType = obj.optString("actionType", ""),
                                    actorName = obj.optString("actorName", ""),
                                    actorPhone = obj.optString("actorPhone", ""),
                                    actorRole = obj.optString("actorRole", ""),
                                    targetItem = obj.optString("targetItem", ""),
                                    description = obj.optString("description", ""),
                                    previousValue = obj.optString("previousValue", ""),
                                    newValue = obj.optString("newValue", ""),
                                    extraNotes = obj.optString("extraNotes", "")
                                )
                            )
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Download Transaksi Penjualan dari Cloud (/stores/{cleanKey}/transactions.json)
     */
    suspend fun downloadTransactions(
        context: Context,
        licenseKey: String,
        knownProducts: List<Product> = emptyList()
    ): Result<List<Pair<Transaction, List<TransactionItem>>>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/transactions.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null") {
                        val rawPairs = mutableListOf<Pair<String, JSONObject>>()
                        if (str.startsWith("[")) {
                            val array = JSONArray(str)
                            for (i in 0 until array.length()) {
                                val obj = array.optJSONObject(i) ?: continue
                                rawPairs.add("TX-$i" to obj)
                            }
                        } else if (str.startsWith("{")) {
                            val jsonObj = JSONObject(str)
                            val iter = jsonObj.keys()
                            while (iter.hasNext()) {
                                val txKey = iter.next()
                                val obj = jsonObj.optJSONObject(txKey) ?: continue
                                rawPairs.add(txKey to obj)
                            }
                        }

                        val dedupMap = LinkedHashMap<String, Pair<Transaction, List<TransactionItem>>>()
                        for ((fallbackId, obj) in rawPairs) {
                            val txId = obj.optString("id", fallbackId).trim().ifBlank { fallbackId }
                            val totalAmt = obj.optDouble("totalAmount", 0.0)
                            val payStat = obj.optString("paymentStatus", "LUNAS")
                            val tx = Transaction(
                                id = txId,
                                customerName = obj.optString("customerName", "Pelanggan"),
                                timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                                paymentStatus = payStat,
                                paymentMethod = obj.optString("paymentMethod", "TUNAI"),
                                totalAmount = totalAmt,
                                paidAmount = obj.optDouble("paidAmount", if (payStat.equals("PIUTANG", ignoreCase = true)) 0.0 else totalAmt),
                                remainingDebt = obj.optDouble("remainingDebt", if (payStat.equals("PIUTANG", ignoreCase = true)) totalAmt else 0.0)
                            )
                            val itmsList = parseTransactionItemsFromJsonOrSummary(txId, obj, knownProducts)

                            val existing = dedupMap[txId]
                            if (existing == null) {
                                dedupMap[txId] = tx to itmsList
                            } else {
                                val mergedTx = if (tx.paymentStatus.equals("LUNAS", ignoreCase = true)) tx else existing.first
                                val mergedItems = if (existing.second.isNotEmpty()) existing.second else itmsList
                                dedupMap[txId] = mergedTx to mergedItems
                            }
                        }
                        return@withContext Result.success(dedupMap.values.toList())
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadExpenses(
        context: Context,
        licenseKey: String,
        expenses: List<Expense>
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val arr = JSONArray()
            for (exp in expenses) {
                arr.put(JSONObject().apply {
                    put("id", exp.id)
                    put("description", exp.description)
                    put("amount", exp.amount)
                    put("timestamp", exp.timestamp)
                })
            }
            val url = "$baseUrl/stores/$cleanKey/expenses.json"
            val req = Request.Builder().url(url).put(arr.toString().toRequestBody(jsonMediaType)).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(true) else Result.failure(Exception("Cloud HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadExpenses(
        context: Context,
        licenseKey: String
    ): Result<List<Expense>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/expenses.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<Expense>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            list.add(
                                Expense(
                                    id = obj.optInt("id", 0),
                                    description = obj.optString("description", ""),
                                    amount = obj.optDouble("amount", 0.0),
                                    timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                                )
                            )
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadCustomers(
        context: Context,
        licenseKey: String,
        customers: List<Customer>
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val arr = JSONArray()
            for (c in customers) {
                arr.put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("address", c.address)
                })
            }
            val url = "$baseUrl/stores/$cleanKey/customers.json"
            val req = Request.Builder().url(url).put(arr.toString().toRequestBody(jsonMediaType)).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(true) else Result.failure(Exception("Cloud HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadCustomers(
        context: Context,
        licenseKey: String
    ): Result<List<Customer>> = withContext(Dispatchers.IO) {
        val rawKey = licenseKey.trim()
        if (rawKey.isBlank()) return@withContext Result.failure(Exception("Kunci lisensi kosong!"))
        val baseUrl = getFirebaseBaseUrl(context)
        val cleanKey = resolveSyncKey(context, rawKey)

        try {
            val url = "$baseUrl/stores/$cleanKey/customers.json"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string()?.trim() ?: ""
                    if (str.isNotBlank() && str != "null" && str.startsWith("[")) {
                        val list = mutableListOf<Customer>()
                        val array = JSONArray(str)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            list.add(
                                Customer(
                                    id = obj.optInt("id", 0),
                                    name = obj.optString("name", ""),
                                    phone = obj.optString("phone", ""),
                                    address = obj.optString("address", "")
                                )
                            )
                        }
                        return@withContext Result.success(list)
                    }
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * ====================================================================================
     * Fungsi ini bertugas membersihkan node-node root liar yang berantakan (seperti:
     * 'GUN', 'JUDIL', 'YUD', 'YUDI1', 'yudi', 'yudi1', 'auth', 'dpmods_auth', 'keys', 'warkopedia', dll.)
     * dan merestrukturisasinya ke dalam 2 collection utama yang rapi:
     * 1. `/licenses/{licenseKey}`
     * 2. `/stores/{licenseKey}`
     *
     * Setelah data berhasil diamankan di struktur baru, node-node liar dihapus dari root Firebase.
     */
    suspend fun cleanupAndRestructureFirebaseDatabase(
        context: Context,
        currentLicenseKey: String = "",
        repository: CashierRepository? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = getFirebaseBaseUrl(context)
        try {
            // 1. Ambil root database Firebase
            val rootUrl = "$baseUrl/.json"
            val req = Request.Builder().url(rootUrl).get().build()

            var rootBody = ""
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Gagal menghubungi Cloud Server: HTTP ${resp.code}"))
                }
                rootBody = resp.body?.string()?.trim() ?: ""
            }

            if (rootBody.isBlank() || rootBody == "null" || !rootBody.startsWith("{")) {
                return@withContext Result.success("Database Cloud sudah kosong atau bersih.")
            }

            val rootJson = JSONObject(rootBody)
            val allRootKeys = mutableListOf<String>()
            val keysIter = rootJson.keys()
            while (keysIter.hasNext()) {
                allRootKeys.add(keysIter.next())
            }

            var migratedLicensesCount = 0
            var migratedStoresCount = 0
            val deletedKeys = mutableListOf<String>()

            val licensesNode = if (rootJson.has("licenses") && rootJson.get("licenses") is JSONObject) {
                rootJson.getJSONObject("licenses")
            } else JSONObject()

            val storesNode = if (rootJson.has("stores") && rootJson.get("stores") is JSONObject) {
                rootJson.getJSONObject("stores")
            } else JSONObject()

            // 2. Scan node 'keys' jika ada, masukkan ke 'licenses'
            if (rootJson.has("keys") && rootJson.get("keys") is JSONObject) {
                val keysObj = rootJson.getJSONObject("keys")
                val kIter = keysObj.keys()
                while (kIter.hasNext()) {
                    val kName = kIter.next()
                    val valItem = keysObj.opt(kName)
                    val licenseObj = if (valItem is JSONObject) valItem else JSONObject().apply {
                        put("status", "ACTIVE")
                        put("clientName", kName)
                    }
                    licensesNode.put(kName, licenseObj)
                    migratedLicensesCount++
                }
            }

            // 3. Scan node 'kasir_backup' jika ada, masukkan ke 'stores'
            if (rootJson.has("kasir_backup") && rootJson.get("kasir_backup") is JSONObject) {
                val backupObj = rootJson.getJSONObject("kasir_backup")
                val bIter = backupObj.keys()
                while (bIter.hasNext()) {
                    val bKey = bIter.next()
                    val storeData = backupObj.optJSONObject(bKey)
                    if (storeData != null) {
                        storesNode.put(bKey, storeData)
                        migratedStoresCount++
                    }
                }
            }

            // 4. Scan node-node root liar yang berdiri sendiri (seperti GUN, JUDIL, YUD, YUDI1, yudi, yudi1, auth, warkopedia, dpmods_auth)
            val systemRoots = setOf("licenses", "stores")
            for (rKey in allRootKeys) {
                if (rKey in systemRoots) continue

                val nodeVal = rootJson.opt(rKey)

                // Jika berupa objek lisensi / data toko
                if (nodeVal is JSONObject) {
                    val hasProducts = nodeVal.has("products") || nodeVal.has("categories") || nodeVal.has("transactions")
                    val hasLicenseFields = nodeVal.has("hwid") || nodeVal.has("status") || nodeVal.has("expiry")

                    if (hasProducts) {
                        storesNode.put(rKey, nodeVal)
                        migratedStoresCount++
                    }
                    if (hasLicenseFields || !hasProducts) {
                        licensesNode.put(rKey, nodeVal)
                        migratedLicensesCount++
                    }
                } else if (nodeVal is String) {
                    // String lisensi sederhana
                    licensesNode.put(rKey, JSONObject().apply {
                        put("status", "ACTIVE")
                        put("clientName", rKey)
                        put("info", nodeVal)
                    })
                    migratedLicensesCount++
                }

                // Tandai untuk dihapus dari root
                deletedKeys.add(rKey)
            }

            // 5. Simpan licenses dan stores yang sudah bersih ke Firebase
            val saveLicensesReq = Request.Builder()
                .url("$baseUrl/licenses.json")
                .put(licensesNode.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(saveLicensesReq).execute().close()

            val saveStoresReq = Request.Builder()
                .url("$baseUrl/stores.json")
                .put(storesNode.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(saveStoresReq).execute().close()

            // 6. Hapus semua node liar dari root Firebase
            for (delKey in deletedKeys) {
                try {
                    val delUrl = "$baseUrl/$delKey.json"
                    val delReq = Request.Builder().url(delUrl).delete().build()
                    client.newCall(delReq).execute().close()
                    Log.i(TAG, "Deleted legacy root node: $delKey")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to delete root node $delKey: ${e.message}")
                }
            }

            // 7. Jika ada repository dan lisensi aktif, lakukan auto-backup master data toko saat ini ke /stores/{currentLicenseKey}
            if (currentLicenseKey.isNotBlank() && repository != null) {
                backupAllData(context, currentLicenseKey, repository)
            }

            val resultMsg = "Database Berhasil Dirapikan!\n\n" +
                    "• $migratedLicensesCount lisensi ditata di /licenses/\n" +
                    "• $migratedStoresCount data toko distandarisasi di /stores/\n" +
                    "• ${deletedKeys.size} node berantakan (${deletedKeys.take(5).joinToString(", ")}${if (deletedKeys.size > 5) "..." else ""}) telah dibersihkan dari Cloud Database."

            setLastSyncStatus(context, "Database telah dirapikan ke struktur standar (/licenses & /stores).")
            Result.success(resultMsg)
        } catch (e: Exception) {
            Log.e(TAG, "Error cleanupAndRestructureFirebaseDatabase", e)
            val err = "Gagal merapikan database: ${e.localizedMessage}"
            setLastSyncStatus(context, err)
            Result.failure(Exception(err, e))
        }
    }
}
