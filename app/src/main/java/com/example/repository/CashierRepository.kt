package com.example.repository

import com.example.data.*
import com.example.util.SecurityUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CashierRepository(private val db: AppDatabase) {
    val categories: Flow<List<Category>> = db.categoryDao().getAllCategories()
    val products: Flow<List<Product>> = db.productDao().getAllProducts()
    val customers: Flow<List<Customer>> = db.customerDao().getAllCustomers()
    val expenses: Flow<List<Expense>> = db.expenseDao().getAllExpenses()
    val promos: Flow<List<Promo>> = db.promoDao().getAllPromos()
    val transactions: Flow<List<Transaction>> = db.transactionDao().getAllTransactions()
    val storeConfig: Flow<StoreConfig?> = db.storeConfigDao().getStoreConfigFlow()
    val allUsers: Flow<List<AppUser>> = db.appUserDao().getAllUsers()
    val allIncomingRequests: Flow<List<IncomingStockRequest>> = db.incomingStockDao().getAllRequestsFlow()
    val pendingIncomingRequests: Flow<List<IncomingStockRequest>> = db.incomingStockDao().getPendingRequestsFlow()
    val allAuditLogs: Flow<List<CashierAuditLog>> = db.cashierAuditLogDao().getAllLogsFlow()
    val allVariants: Flow<List<ProductVariant>> = db.productVariantDao().getAllVariants()
    val allToppings: Flow<List<ProductTopping>> = db.productToppingDao().getAllToppings()
    val allShifts: Flow<List<DailyShift>> = db.dailyShiftDao().getAllShiftsFlow()
    val latestShift: Flow<DailyShift?> = db.dailyShiftDao().getLatestShiftFlow()
    val allTransactionItems: Flow<List<TransactionItem>> = db.transactionItemDao().getAllTransactionItemsFlow()

    suspend fun getAllShiftsList(): List<DailyShift> = withContext(Dispatchers.IO) {
        db.dailyShiftDao().getAllShiftsList()
    }

    suspend fun getShiftById(id: Long): DailyShift? = withContext(Dispatchers.IO) {
        db.dailyShiftDao().getShiftById(id)
    }

    suspend fun getActiveShift(): DailyShift? = withContext(Dispatchers.IO) {
        db.dailyShiftDao().getActiveShift()
    }

    suspend fun insertShift(shift: DailyShift): Long = withContext(Dispatchers.IO) {
        db.dailyShiftDao().insertShift(shift)
    }

    suspend fun updateShift(shift: DailyShift) = withContext(Dispatchers.IO) {
        db.dailyShiftDao().updateShift(shift)
    }

    fun getItemsForIncomingRequest(requestId: Long): Flow<List<IncomingStockItem>> =
        db.incomingStockDao().getItemsForRequestFlow(requestId)

    suspend fun getItemsForIncomingRequestList(requestId: Long): List<IncomingStockItem> = withContext(Dispatchers.IO) {
        db.incomingStockDao().getItemsForRequestList(requestId)
    }

    suspend fun submitIncomingStock(
        request: IncomingStockRequest,
        items: List<IncomingStockItem>
    ): Long = withContext(Dispatchers.IO) {
        val reqId = db.incomingStockDao().insertRequest(request)
        val itemsWithId = items.map { it.copy(id = 0L, requestId = reqId) }
        db.incomingStockDao().insertItems(itemsWithId)
        reqId
    }

    suspend fun approveIncomingStock(
        requestId: Long,
        verifiedByName: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = db.incomingStockDao().getRequestById(requestId) ?: return@withContext false
            if (req.status != "PENDING") return@withContext false

            val items = db.incomingStockDao().getItemsForRequestList(requestId)
            val allProducts = db.productDao().getProductsList()
            for (item in items) {
                val prod = db.productDao().getProductById(item.productId)
                    ?: allProducts.find { it.sku == item.productSku || it.name.equals(item.productName, ignoreCase = true) }
                if (prod != null) {
                    val accumulatedStock = (prod.stockQuantity + item.incomingQuantity).coerceAtLeast(0)
                    db.productDao().updateProduct(prod.copy(stockQuantity = accumulatedStock, isSynced = false))
                    db.incomingStockDao().insertItems(listOf(item.copy(finalStockAfter = accumulatedStock)))
                }
            }

            val updatedReq = req.copy(
                status = "APPROVED",
                verifiedByName = verifiedByName,
                verifiedAt = System.currentTimeMillis()
            )
            db.incomingStockDao().updateRequest(updatedReq)
            true
        } catch (e: Exception) {
            android.util.Log.e("CashierRepo", "Error approving incoming stock", e)
            false
        }
    }

    suspend fun rejectIncomingStock(
        requestId: Long,
        verifiedByName: String,
        reason: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = db.incomingStockDao().getRequestById(requestId) ?: return@withContext false
            if (req.status != "PENDING") return@withContext false

            val updatedReq = req.copy(
                status = "REJECTED",
                verifiedByName = verifiedByName,
                verifiedAt = System.currentTimeMillis(),
                rejectionReason = reason
            )
            db.incomingStockDao().updateRequest(updatedReq)
            true
        } catch (e: Exception) {
            android.util.Log.e("CashierRepo", "Error rejecting incoming stock", e)
            false
        }
    }

    suspend fun getUserByPhone(phone: String): AppUser? = db.appUserDao().getUserByPhone(phone)
    suspend fun insertUser(user: AppUser) = withContext(Dispatchers.IO) {
        val hashedPin = if (user.pin.length < 32) SecurityUtils.hashPin(user.pin) else user.pin
        val hashedUser = user.copy(pin = hashedPin)
        db.appUserDao().insertUser(hashedUser)
    }
    suspend fun updateUser(user: AppUser) = withContext(Dispatchers.IO) {
        // If pin is already hashed (long string), keep it as is.
        // Using insertUser (OnConflictStrategy.REPLACE) ensures row is inserted if missing or updated if existing.
        val hashedPin = if (user.pin.length < 32) SecurityUtils.hashPin(user.pin) else user.pin
        val hashedUser = user.copy(pin = hashedPin)
        db.appUserDao().insertUser(hashedUser)
    }
    suspend fun deleteUser(user: AppUser) = withContext(Dispatchers.IO) {
        db.appUserDao().deleteUser(user)
    }

    suspend fun insertUsers(users: List<AppUser>) {
        val processedUsers = users.map { 
            val hashedPin = if (it.pin.length < 32) SecurityUtils.hashPin(it.pin) else it.pin
            it.copy(pin = hashedPin)
        }
        db.appUserDao().insertUsers(processedUsers)
    }

    suspend fun getUsersList(): List<AppUser> = db.appUserDao().getUsersList()

    suspend fun getProductById(id: Int): Product? = db.productDao().getProductById(id)

    fun getExpensesSumSince(startTimestamp: Long): Flow<Double?> = db.expenseDao().getExpensesSumSince(startTimestamp)
    fun getSalesSumSince(startTimestamp: Long): Flow<Double?> = db.transactionDao().getSalesSumSince(startTimestamp)
    fun getTransactionsCountSince(startTimestamp: Long): Flow<Int?> = db.transactionDao().getTransactionsCountSince(startTimestamp)

    fun getItemsForTransaction(transactionId: String): Flow<List<TransactionItem>> =
        db.transactionItemDao().getItemsForTransaction(transactionId)

    // Inserts/Updates/Deletes
    suspend fun insertCategory(category: Category): Long = db.categoryDao().insertCategory(category)
    suspend fun updateCategory(category: Category) = db.categoryDao().updateCategory(category)
    suspend fun deleteCategory(category: Category) = db.categoryDao().deleteCategory(category)

    suspend fun insertProduct(product: Product) {
        db.productDao().insertProduct(product)
    }
    suspend fun insertProducts(products: List<Product>) {
        db.productDao().insertProducts(products)
    }
    suspend fun updateProduct(product: Product) {
        db.productDao().updateProduct(product)
    }
    suspend fun deleteProduct(product: Product) {
        db.productDao().deleteProduct(product)
    }
    suspend fun deleteProducts(products: List<Product>) {
        if (products.isNotEmpty()) db.productDao().deleteProducts(products)
    }
    suspend fun deleteAllProducts() {
        db.productDao().deleteAllProducts()
    }

    suspend fun syncAllPendingProducts() {
        // Local mode active
    }

    suspend fun insertCustomer(customer: Customer) = db.customerDao().insertCustomer(customer)
    suspend fun updateCustomer(customer: Customer) = db.customerDao().updateCustomer(customer)
    suspend fun deleteCustomer(customer: Customer) = db.customerDao().deleteCustomer(customer)

    suspend fun insertExpense(expense: Expense) = db.expenseDao().insertExpense(expense)
    suspend fun updateExpense(expense: Expense) = db.expenseDao().updateExpense(expense)
    suspend fun deleteExpense(expense: Expense) = db.expenseDao().deleteExpense(expense)

    suspend fun insertPromo(promo: Promo) = db.promoDao().insertPromo(promo)
    suspend fun updatePromo(promo: Promo) = db.promoDao().updatePromo(promo)
    suspend fun deletePromo(promo: Promo) = db.promoDao().deletePromo(promo)

    suspend fun getItemsListForTransaction(transactionId: String): List<TransactionItem> = withContext(Dispatchers.IO) {
        db.transactionItemDao().getItemsListForTransaction(transactionId)
    }

    /**
     * Inserts/backfills a transaction and its items from Cloud Sync without deducting stock a second time.
     */
    suspend fun insertSyncedTransactionOnly(transaction: Transaction, items: List<TransactionItem>) = withContext(Dispatchers.IO) {
        db.transactionDao().insertTransaction(transaction)
        if (items.isNotEmpty()) {
            val existingItems = db.transactionItemDao().getItemsListForTransaction(transaction.id)
            if (existingItems.isEmpty()) {
                db.transactionItemDao().insertTransactionItems(
                    items.map { it.copy(id = 0, transactionId = transaction.id) }
                )
            }
        }
    }

    suspend fun insertTransaction(transaction: Transaction, items: List<TransactionItem>) {
        db.transactionDao().insertTransaction(transaction)
        db.transactionItemDao().insertTransactionItems(items.map { it.copy(id = 0, transactionId = transaction.id) })
        
        // Update product stock quantities based on purchase
        for (item in items) {
            // Update flavor/variant stock if specified
            if (item.variantId != null) {
                val variant = db.productVariantDao().getVariantById(item.variantId)
                if (variant != null) {
                    val newVarStock = (variant.stockQuantity - item.quantity).coerceAtLeast(0)
                    db.productVariantDao().updateVariant(variant.copy(stockQuantity = newVarStock))
                }
            }

            // Accumulate total product stock from all variants if product has variants, else deduct directly
            val prod = db.productDao().getProductById(item.productId)
            if (prod != null) {
                val prodVariants = db.productVariantDao().getVariantsListByProduct(item.productId)
                val newStock = if (prodVariants.isNotEmpty()) {
                    prodVariants.sumOf { it.stockQuantity }
                } else {
                    (prod.stockQuantity - item.quantity).coerceAtLeast(0)
                }
                db.productDao().updateProduct(prod.copy(stockQuantity = newStock))
            }

            // Update toppings stock if specified (handles multiple quantities per topping)
            if (item.toppingIds.isNotBlank()) {
                val topIdCounts = item.toppingIds.split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .groupingBy { it }
                    .eachCount()
                for ((tId, countPerItem) in topIdCounts) {
                    val topping = db.productToppingDao().getToppingById(tId)
                    if (topping != null) {
                        val totalDeduct = item.quantity * countPerItem
                        val newTopStock = (topping.stockQuantity - totalDeduct).coerceAtLeast(0)
                        db.productToppingDao().updateTopping(topping.copy(stockQuantity = newTopStock))
                    }
                }
            }
        }
    }

    // Variants and Toppings Methods
    fun getVariantsByProduct(productId: Int): Flow<List<ProductVariant>> = db.productVariantDao().getVariantsByProduct(productId)
    suspend fun getAllVariantsList(): List<ProductVariant> = withContext(Dispatchers.IO) {
        db.productVariantDao().getAllVariantsList()
    }
    suspend fun getVariantsListByProduct(productId: Int): List<ProductVariant> = withContext(Dispatchers.IO) {
        db.productVariantDao().getVariantsListByProduct(productId)
    }
    suspend fun syncProductStockFromVariants(productId: Int) = withContext(Dispatchers.IO) {
        val variants = db.productVariantDao().getVariantsListByProduct(productId)
        if (variants.isNotEmpty()) {
            val totalVariantStock = variants.sumOf { it.stockQuantity }
            val prod = db.productDao().getProductById(productId)
            if (prod != null && prod.stockQuantity != totalVariantStock) {
                db.productDao().updateProduct(prod.copy(stockQuantity = totalVariantStock))
            }
        }
    }
    suspend fun syncAllProductsStockFromVariants() = withContext(Dispatchers.IO) {
        val allProds = db.productDao().getProductsList()
        for (p in allProds) {
            val variants = db.productVariantDao().getVariantsListByProduct(p.id)
            if (variants.isNotEmpty()) {
                val totalVariantStock = variants.sumOf { it.stockQuantity }
                if (p.stockQuantity != totalVariantStock) {
                    db.productDao().updateProduct(p.copy(stockQuantity = totalVariantStock))
                }
            }
        }
    }
    suspend fun insertVariant(variant: ProductVariant) = withContext(Dispatchers.IO) {
        val id = db.productVariantDao().insertVariant(variant)
        syncProductStockFromVariants(variant.productId)
        id
    }
    suspend fun insertVariants(variants: List<ProductVariant>) = withContext(Dispatchers.IO) {
        db.productVariantDao().insertVariants(variants)
        variants.map { it.productId }.distinct().forEach { syncProductStockFromVariants(it) }
    }
    suspend fun updateVariant(variant: ProductVariant) = withContext(Dispatchers.IO) {
        db.productVariantDao().updateVariant(variant)
        syncProductStockFromVariants(variant.productId)
    }
    suspend fun deleteVariant(variant: ProductVariant) = withContext(Dispatchers.IO) {
        val prodId = variant.productId
        db.productVariantDao().deleteVariant(variant)
        syncProductStockFromVariants(prodId)
    }
    suspend fun deleteVariantsByProduct(productId: Int) = withContext(Dispatchers.IO) {
        db.productVariantDao().deleteVariantsByProduct(productId)
    }

    suspend fun getAllToppingsList(): List<ProductTopping> = withContext(Dispatchers.IO) {
        db.productToppingDao().getAllToppingsList()
    }
    suspend fun insertTopping(topping: ProductTopping) = withContext(Dispatchers.IO) {
        db.productToppingDao().insertTopping(topping)
    }
    suspend fun insertToppings(toppings: List<ProductTopping>) = withContext(Dispatchers.IO) {
        db.productToppingDao().insertToppings(toppings)
    }
    suspend fun updateTopping(topping: ProductTopping) = withContext(Dispatchers.IO) {
        db.productToppingDao().updateTopping(topping)
    }
    suspend fun deleteTopping(topping: ProductTopping) = withContext(Dispatchers.IO) {
        db.productToppingDao().deleteTopping(topping)
    }

    suspend fun updateTransaction(transaction: Transaction) = db.transactionDao().updateTransaction(transaction)
    suspend fun deleteTransaction(transaction: Transaction) = db.transactionDao().deleteTransaction(transaction)

    suspend fun getStoreConfig(): StoreConfig? = db.storeConfigDao().getStoreConfig()
    suspend fun saveStoreConfig(config: StoreConfig) = db.storeConfigDao().insertStoreConfig(config)

    // Full Backup & Restore Methods
    suspend fun getAllCategoriesList() = db.categoryDao().getCategoriesList()
    suspend fun getAllProductsList() = db.productDao().getProductsList()
    suspend fun getAllCustomersList() = db.customerDao().getCustomersList()
    suspend fun getAllExpensesList() = db.expenseDao().getExpensesList()
    suspend fun getAllPromosList() = db.promoDao().getPromosList()
    suspend fun getAllTransactionsList() = db.transactionDao().getTransactionsList()
    suspend fun getAllTransactionItemsList() = db.transactionItemDao().getTransactionItemsList()
    suspend fun getTransactionItemsSince(sinceTimestamp: Long) = db.transactionItemDao().getTransactionItemsSince(sinceTimestamp)
    suspend fun getAllIncomingRequestsList() = db.incomingStockDao().getAllRequestsList()
    suspend fun getIncomingItemsForRequest(requestId: Long) = db.incomingStockDao().getItemsForRequestList(requestId)
    suspend fun getAllAuditLogsList() = db.cashierAuditLogDao().getAllLogsList()
    suspend fun insertAuditLog(log: CashierAuditLog): Long = withContext(Dispatchers.IO) { db.cashierAuditLogDao().insertLog(log) }
    suspend fun insertAuditLogs(logs: List<CashierAuditLog>) = withContext(Dispatchers.IO) { db.cashierAuditLogDao().insertLogs(logs) }
    suspend fun clearAllAuditLogs() = withContext(Dispatchers.IO) { db.cashierAuditLogDao().clearAllLogs() }

    suspend fun restoreFullDatabase(
        categories: List<Category>,
        products: List<Product>,
        customers: List<Customer>,
        expenses: List<Expense>,
        promos: List<Promo>,
        transactions: List<Transaction>,
        transactionItems: List<TransactionItem>,
        storeConfig: StoreConfig?,
        users: List<AppUser> = emptyList(),
        incomingRequests: List<IncomingStockRequest> = emptyList(),
        incomingItems: List<IncomingStockItem> = emptyList(),
        auditLogs: List<CashierAuditLog> = emptyList(),
        variants: List<ProductVariant> = emptyList(),
        toppings: List<ProductTopping> = emptyList()
    ) {
        db.clearAllTables()
        if (categories.isNotEmpty()) db.categoryDao().insertCategories(categories)
        if (products.isNotEmpty()) db.productDao().insertProducts(products)
        if (customers.isNotEmpty()) db.customerDao().insertCustomers(customers)
        if (expenses.isNotEmpty()) db.expenseDao().insertExpenses(expenses)
        if (promos.isNotEmpty()) db.promoDao().insertPromos(promos)
        if (transactions.isNotEmpty()) db.transactionDao().insertTransactions(transactions)
        if (transactionItems.isNotEmpty()) {
            db.transactionItemDao().insertTransactionItems(transactionItems.map { it.copy(id = 0) })
        }
        if (storeConfig != null) db.storeConfigDao().insertStoreConfig(storeConfig)
        if (users.isNotEmpty()) db.appUserDao().insertUsers(users)
        for (req in incomingRequests) {
            val reqId = db.incomingStockDao().insertRequest(req)
            val itemsForThisReq = incomingItems.filter { it.requestId == req.id }
            if (itemsForThisReq.isNotEmpty()) {
                db.incomingStockDao().insertItems(itemsForThisReq.map { it.copy(requestId = reqId) })
            }
        }
        if (auditLogs.isNotEmpty()) db.cashierAuditLogDao().insertLogs(auditLogs)
        if (variants.isNotEmpty()) db.productVariantDao().insertVariants(variants)
        if (toppings.isNotEmpty()) db.productToppingDao().insertToppings(toppings)
    }
}
