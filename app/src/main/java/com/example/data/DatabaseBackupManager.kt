package com.example.data

import android.content.Context
import android.os.Environment
import com.example.repository.CashierRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DatabaseBackupManager {

    suspend fun exportToJsonString(repository: CashierRepository): String {
        val root = JSONObject()
        root.put("appName", "Warkopedia Kasir")
        root.put("version", 1)
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        root.put("backupDate", sdf.format(Date()))
        root.put("timestamp", System.currentTimeMillis())

        // 1. Categories
        val catArray = JSONArray()
        repository.getAllCategoriesList().forEach { cat ->
            val obj = JSONObject()
            obj.put("id", cat.id)
            obj.put("name", cat.name)
            catArray.put(obj)
        }
        root.put("categories", catArray)

        // 2. Products
        val prodArray = JSONArray()
        repository.getAllProductsList().forEach { prod ->
            val obj = JSONObject()
            obj.put("id", prod.id)
            obj.put("name", prod.name)
            obj.put("price", prod.price)
            obj.put("stockQuantity", prod.stockQuantity)
            obj.put("categoryId", prod.categoryId)
            obj.put("sku", prod.sku)
            prodArray.put(obj)
        }
        root.put("products", prodArray)

        // 3. Customers
        val custArray = JSONArray()
        repository.getAllCustomersList().forEach { cust ->
            val obj = JSONObject()
            obj.put("id", cust.id)
            obj.put("name", cust.name)
            obj.put("phone", cust.phone)
            obj.put("address", cust.address)
            custArray.put(obj)
        }
        root.put("customers", custArray)

        // 4. Expenses
        val expArray = JSONArray()
        repository.getAllExpensesList().forEach { exp ->
            val obj = JSONObject()
            obj.put("id", exp.id)
            obj.put("description", exp.description)
            obj.put("amount", exp.amount)
            obj.put("timestamp", exp.timestamp)
            expArray.put(obj)
        }
        root.put("expenses", expArray)

        // 5. Promos
        val promoArray = JSONArray()
        repository.getAllPromosList().forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("type", p.type)
            obj.put("value", p.value)
            obj.put("minTransaction", p.minTransaction)
            obj.put("isActive", p.isActive)
            obj.put("discountPercent", p.discountPercent)
            obj.put("applyScope", p.applyScope)
            obj.put("applicableProductIds", p.applicableProductIds)
            promoArray.put(obj)
        }
        root.put("promos", promoArray)

        // 6. Transactions
        val txArray = JSONArray()
        repository.getAllTransactionsList().forEach { tx ->
            val obj = JSONObject()
            obj.put("id", tx.id)
            if (tx.customerId != null) obj.put("customerId", tx.customerId)
            obj.put("customerName", tx.customerName)
            obj.put("timestamp", tx.timestamp)
            obj.put("paymentStatus", tx.paymentStatus)
            obj.put("paymentMethod", tx.paymentMethod)
            obj.put("totalAmount", tx.totalAmount)
            obj.put("paidAmount", tx.paidAmount)
            obj.put("remainingDebt", tx.remainingDebt)
            if (tx.dueDateTimestamp != null) obj.put("dueDateTimestamp", tx.dueDateTimestamp)
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        // 7. Transaction Items
        val itemArray = JSONArray()
        repository.getAllTransactionItemsList().forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("transactionId", item.transactionId)
            obj.put("productId", item.productId)
            obj.put("productName", item.productName)
            obj.put("quantity", item.quantity)
            obj.put("price", item.price)
            itemArray.put(obj)
        }
        root.put("transactionItems", itemArray)

        // 8. Store Config
        val storeConfig = repository.getStoreConfig()
        if (storeConfig != null) {
            val storeObj = JSONObject()
            storeObj.put("id", storeConfig.id)
            storeObj.put("storeName", storeConfig.storeName)
            storeObj.put("storeAddress", storeConfig.storeAddress)
            storeObj.put("ownerName", storeConfig.ownerName)
            storeObj.put("isShiftOpen", storeConfig.isShiftOpen)
            storeObj.put("shiftStartTime", storeConfig.shiftStartTime)
            storeObj.put("shiftStartDate", storeConfig.shiftStartDate)
            storeObj.put("shiftStartingCash", storeConfig.shiftStartingCash)
            storeObj.put("shiftOpenedBy", storeConfig.shiftOpenedBy)
            storeObj.put("receiptFooter", storeConfig.receiptFooter)
            root.put("storeConfig", storeObj)
        }

        // 9. Users
        val users = repository.getUsersList()
        val userArray = JSONArray()
        users.forEach { u ->
            val uObj = JSONObject()
            uObj.put("phone", u.phone)
            uObj.put("username", u.username)
            uObj.put("pin", u.pin)
            uObj.put("isAdmin", u.isAdmin)
            uObj.put("activeUntil", u.activeUntil)
            uObj.put("deviceId", u.deviceId ?: "")
            uObj.put("storeName", u.storeName)
            uObj.put("storeAddress", u.storeAddress)
            userArray.put(uObj)
        }
        root.put("users", userArray)

        // 10. Incoming Stock Requests (Pengajuan Barang Masuk Kasir & Verifikasi Admin)
        val incomingRequests = repository.getAllIncomingRequestsList()
        val incArray = JSONArray()
        incomingRequests.forEach { req ->
            val reqObj = JSONObject()
            reqObj.put("id", req.id)
            reqObj.put("batchNumber", req.batchNumber)
            reqObj.put("submittedByPhone", req.submittedByPhone)
            reqObj.put("submittedByName", req.submittedByName)
            reqObj.put("submittedAt", req.submittedAt)
            reqObj.put("notes", req.notes)
            reqObj.put("totalItemsCount", req.totalItemsCount)
            reqObj.put("totalQuantity", req.totalQuantity)
            reqObj.put("status", req.status)
            if (req.verifiedByName != null) reqObj.put("verifiedByName", req.verifiedByName)
            if (req.verifiedAt != null) reqObj.put("verifiedAt", req.verifiedAt)
            if (req.rejectionReason != null) reqObj.put("rejectionReason", req.rejectionReason)

            val reqItems = repository.getIncomingItemsForRequest(req.id)
            val itemsArr = JSONArray()
            reqItems.forEach { itm ->
                val itmObj = JSONObject()
                itmObj.put("id", itm.id)
                itmObj.put("requestId", itm.requestId)
                itmObj.put("productId", itm.productId)
                itmObj.put("productName", itm.productName)
                itmObj.put("productSku", itm.productSku)
                itmObj.put("currentStockBefore", itm.currentStockBefore)
                itmObj.put("incomingQuantity", itm.incomingQuantity)
                if (itm.finalStockAfter != null) itmObj.put("finalStockAfter", itm.finalStockAfter)
                itemsArr.put(itmObj)
            }
            reqObj.put("items", itemsArr)
            incArray.put(reqObj)
        }
        root.put("incomingStock", incArray)

        // 11. Cashier Audit Logs
        val auditLogs = repository.getAllAuditLogsList()
        val logArray = JSONArray()
        auditLogs.forEach { log ->
            val logObj = JSONObject()
            logObj.put("id", log.id)
            logObj.put("timestamp", log.timestamp)
            logObj.put("actionType", log.actionType)
            logObj.put("actorName", log.actorName)
            logObj.put("actorPhone", log.actorPhone)
            logObj.put("actorRole", log.actorRole)
            logObj.put("targetItem", log.targetItem)
            logObj.put("description", log.description)
            logObj.put("previousValue", log.previousValue)
            logObj.put("newValue", log.newValue)
            logObj.put("extraNotes", log.extraNotes)
            logArray.put(logObj)
        }
        root.put("auditLogs", logArray)

        return root.toString(2)
    }

    fun saveBackupToFile(context: Context, jsonString: String, isAuto: Boolean = false): File {
        val fileName = if (isAuto) {
            "warkopedia_autobackup.json"
        } else {
            val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            "warkopedia_backup_${sdf.format(Date())}.json"
        }
        
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        if (!dir.exists()) {
            dir.mkdirs()
        }
        
        val file = File(dir, fileName)
        file.writeText(jsonString)
        return file
    }

    suspend fun restoreFromJsonString(jsonString: String, repository: CashierRepository): String {
        val root = JSONObject(jsonString)

        val categoriesList = mutableListOf<Category>()
        if (root.has("categories")) {
            val arr = root.getJSONArray("categories")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                categoriesList.add(
                    Category(
                        id = obj.optInt("id", 0),
                        name = obj.getString("name")
                    )
                )
            }
        }

        val productsList = mutableListOf<Product>()
        if (root.has("products")) {
            val arr = root.getJSONArray("products")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                productsList.add(
                    Product(
                        id = obj.optInt("id", 0),
                        name = obj.getString("name"),
                        price = obj.getDouble("price"),
                        stockQuantity = obj.getInt("stockQuantity"),
                        categoryId = obj.getInt("categoryId"),
                        sku = obj.optString("sku", "")
                    )
                )
            }
        }

        val customersList = mutableListOf<Customer>()
        if (root.has("customers")) {
            val arr = root.getJSONArray("customers")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                customersList.add(
                    Customer(
                        id = obj.optInt("id", 0),
                        name = obj.getString("name"),
                        phone = obj.optString("phone", ""),
                        address = obj.optString("address", "")
                    )
                )
            }
        }

        val expensesList = mutableListOf<Expense>()
        if (root.has("expenses")) {
            val arr = root.getJSONArray("expenses")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                expensesList.add(
                    Expense(
                        id = obj.optInt("id", 0),
                        description = obj.getString("description"),
                        amount = obj.getDouble("amount"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        val promosList = mutableListOf<Promo>()
        if (root.has("promos")) {
            val arr = root.getJSONArray("promos")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                promosList.add(
                    Promo(
                        id = obj.optInt("id", 0),
                        name = obj.getString("name"),
                        type = obj.getString("type"),
                        value = obj.getDouble("value"),
                        minTransaction = obj.optDouble("minTransaction", 0.0),
                        isActive = obj.optBoolean("isActive", true),
                        discountPercent = obj.optDouble("discountPercent", if (obj.optString("type") == "diskon_persen") obj.optDouble("value", 0.0) else 0.0),
                        applyScope = obj.optString("applyScope", "ALL"),
                        applicableProductIds = obj.optString("applicableProductIds", "")
                    )
                )
            }
        }

        val transactionsList = mutableListOf<Transaction>()
        if (root.has("transactions")) {
            val arr = root.getJSONArray("transactions")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                transactionsList.add(
                    Transaction(
                        id = obj.getString("id"),
                        customerId = if (obj.has("customerId") && !obj.isNull("customerId")) obj.getInt("customerId") else null,
                        customerName = obj.optString("customerName", "Umum"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        paymentStatus = obj.optString("paymentStatus", "LUNAS"),
                        paymentMethod = obj.optString("paymentMethod", "CASH"),
                        totalAmount = obj.getDouble("totalAmount"),
                        paidAmount = obj.getDouble("paidAmount"),
                        remainingDebt = obj.optDouble("remainingDebt", 0.0),
                        dueDateTimestamp = if (obj.has("dueDateTimestamp") && !obj.isNull("dueDateTimestamp")) obj.getLong("dueDateTimestamp") else null
                    )
                )
            }
        }

        val transactionItemsList = mutableListOf<TransactionItem>()
        if (root.has("transactionItems")) {
            val arr = root.getJSONArray("transactionItems")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                transactionItemsList.add(
                    TransactionItem(
                        id = obj.optInt("id", 0),
                        transactionId = obj.getString("transactionId"),
                        productId = obj.getInt("productId"),
                        productName = obj.getString("productName"),
                        quantity = obj.getInt("quantity"),
                        price = obj.getDouble("price")
                    )
                )
            }
        }

        var storeConfig: StoreConfig? = null
        if (root.has("storeConfig") && !root.isNull("storeConfig")) {
            val obj = root.getJSONObject("storeConfig")
            storeConfig = StoreConfig(
                id = obj.optInt("id", 1),
                storeName = obj.optString("storeName", "Warkopedia"),
                storeAddress = obj.optString("storeAddress", ""),
                ownerName = obj.optString("ownerName", "Owner"),
                isShiftOpen = obj.optBoolean("isShiftOpen", false),
                shiftStartTime = obj.optLong("shiftStartTime", 0L),
                shiftStartDate = obj.optString("shiftStartDate", ""),
                shiftStartingCash = obj.optDouble("shiftStartingCash", 0.0),
                shiftOpenedBy = obj.optString("shiftOpenedBy", ""),
                receiptFooter = obj.optString("receiptFooter", "Terima kasih atas kunjungan Anda :)")
            )
        }

        val usersList = mutableListOf<AppUser>()
        if (root.has("users")) {
            val arr = root.getJSONArray("users")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                usersList.add(
                    AppUser(
                        phone = obj.optString("phone", "081234567890"),
                        pin = obj.optString("pin", "123456"),
                        activeUntil = obj.optLong("activeUntil", Long.MAX_VALUE),
                        deviceId = obj.optString("deviceId", "").takeIf { it.isNotBlank() && it != "null" },
                        isAdmin = obj.optBoolean("isAdmin", false),
                        username = obj.optString("username", "User"),
                        storeName = obj.optString("storeName", ""),
                        storeAddress = obj.optString("storeAddress", "")
                    )
                )
            }
        }

        val incomingRequestsList = mutableListOf<IncomingStockRequest>()
        val incomingItemsList = mutableListOf<IncomingStockItem>()
        if (root.has("incomingStock")) {
            val arr = root.getJSONArray("incomingStock")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val reqId = obj.optLong("id", (i + 1).toLong())
                incomingRequestsList.add(
                    IncomingStockRequest(
                        id = reqId,
                        batchNumber = obj.optString("batchNumber", "BM-${System.currentTimeMillis()}-$i"),
                        submittedByPhone = obj.optString("submittedByPhone", "-"),
                        submittedByName = obj.optString("submittedByName", "Kasir"),
                        submittedAt = obj.optLong("submittedAt", System.currentTimeMillis()),
                        notes = obj.optString("notes", ""),
                        totalItemsCount = obj.optInt("totalItemsCount", 0),
                        totalQuantity = obj.optInt("totalQuantity", 0),
                        status = obj.optString("status", "PENDING"),
                        verifiedByName = obj.optString("verifiedByName", "").takeIf { it.isNotBlank() && it != "null" },
                        verifiedAt = if (obj.has("verifiedAt") && !obj.isNull("verifiedAt")) obj.optLong("verifiedAt") else null,
                        rejectionReason = obj.optString("rejectionReason", "").takeIf { it.isNotBlank() && it != "null" }
                    )
                )

                val itmsArr = obj.optJSONArray("items") ?: JSONArray()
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
        }

        // 11. Audit Logs
        val auditLogsList = mutableListOf<CashierAuditLog>()
        val logsArray = root.optJSONArray("auditLogs")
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

        repository.restoreFullDatabase(
            categories = categoriesList,
            products = productsList,
            customers = customersList,
            expenses = expensesList,
            promos = promosList,
            transactions = transactionsList,
            transactionItems = transactionItemsList,
            storeConfig = storeConfig,
            users = usersList,
            incomingRequests = incomingRequestsList,
            incomingItems = incomingItemsList,
            auditLogs = auditLogsList
        )

        return "Restore Berhasil!\n" +
                "• ${categoriesList.size} Kategori\n" +
                "• ${productsList.size} Produk\n" +
                "• ${incomingRequestsList.size} Pengajuan Stok Masuk\n" +
                "• ${auditLogsList.size} Log Audit Aktivitas\n" +
                "• ${customersList.size} Pelanggan\n" +
                "• ${transactionsList.size} Transaksi\n" +
                "• ${expensesList.size} Pengeluaran"
    }
}
