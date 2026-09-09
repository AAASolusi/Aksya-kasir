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
            storeObj.put("receiptFooter", storeConfig.receiptFooter)
            root.put("storeConfig", storeObj)
        }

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
                isShiftOpen = obj.optBoolean("isShiftOpen", true),
                shiftStartTime = obj.optLong("shiftStartTime", System.currentTimeMillis()),
                receiptFooter = obj.optString("receiptFooter", "Terima kasih atas kunjungan Anda :)")
            )
        }

        repository.restoreFullDatabase(
            categories = categoriesList,
            products = productsList,
            customers = customersList,
            expenses = expensesList,
            promos = promosList,
            transactions = transactionsList,
            transactionItems = transactionItemsList,
            storeConfig = storeConfig
        )

        return "Restore Berhasil!\n" +
                "• ${categoriesList.size} Kategori\n" +
                "• ${productsList.size} Produk\n" +
                "• ${customersList.size} Pelanggan\n" +
                "• ${transactionsList.size} Transaksi\n" +
                "• ${expensesList.size} Pengeluaran"
    }
}
