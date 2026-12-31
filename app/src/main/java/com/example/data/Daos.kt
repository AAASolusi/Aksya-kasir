package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun getCategoriesList(): List<Category>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>)

    @Update
    suspend fun updateCategory(category: Category)

    @Delete
    suspend fun deleteCategory(category: Category)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products")
    suspend fun getProductsList(): List<Product>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Int): Product?

    @Query("SELECT * FROM products WHERE isSynced = 0")
    suspend fun getUnsyncedProducts(): List<Product>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Delete
    suspend fun deleteProducts(products: List<Product>)

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers")
    suspend fun getCustomersList(): List<Customer>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<Customer>)

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses")
    suspend fun getExpensesList(): List<Expense>

    @Query("SELECT SUM(amount) FROM expenses WHERE timestamp >= :startTimestamp")
    fun getExpensesSumSince(startTimestamp: Long): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<Expense>)

    @Update
    suspend fun updateExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)
}

@Dao
interface PromoDao {
    @Query("SELECT * FROM promos ORDER BY id DESC")
    fun getAllPromos(): Flow<List<Promo>>

    @Query("SELECT * FROM promos")
    suspend fun getPromosList(): List<Promo>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromo(promo: Promo)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromos(promos: List<Promo>)

    @Update
    suspend fun updatePromo(promo: Promo)

    @Delete
    suspend fun deletePromo(promo: Promo)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions")
    suspend fun getTransactionsList(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: String): Transaction?

    @Query("SELECT SUM(totalAmount) FROM transactions WHERE timestamp >= :startTimestamp")
    fun getSalesSumSince(startTimestamp: Long): Flow<Double?>

    @Query("SELECT COUNT(*) FROM transactions WHERE timestamp >= :startTimestamp")
    fun getTransactionsCountSince(startTimestamp: Long): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<Transaction>)

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)
}

@Dao
interface TransactionItemDao {
    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId")
    fun getItemsForTransaction(transactionId: String): Flow<List<TransactionItem>>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun getItemsListForTransaction(transactionId: String): List<TransactionItem>

    @Query("SELECT * FROM transaction_items")
    suspend fun getTransactionItemsList(): List<TransactionItem>

    @Query("SELECT ti.* FROM transaction_items ti INNER JOIN transactions t ON ti.transactionId = t.id WHERE t.timestamp >= :sinceTimestamp")
    suspend fun getTransactionItemsSince(sinceTimestamp: Long): List<TransactionItem>

    @Query("SELECT * FROM transaction_items")
    fun getAllTransactionItemsFlow(): Flow<List<TransactionItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionItems(items: List<TransactionItem>)
}

@Dao
interface StoreConfigDao {
    @Query("SELECT * FROM store_config WHERE id = 1 LIMIT 1")
    fun getStoreConfigFlow(): Flow<StoreConfig?>

    @Query("SELECT * FROM store_config WHERE id = 1 LIMIT 1")
    suspend fun getStoreConfig(): StoreConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoreConfig(config: StoreConfig)
}

@Dao
interface AppUserDao {
    @Query("SELECT * FROM app_users ORDER BY phone ASC")
    fun getAllUsers(): Flow<List<AppUser>>

    @Query("SELECT * FROM app_users")
    suspend fun getUsersList(): List<AppUser>

    @Query("SELECT * FROM app_users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): AppUser?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: AppUser)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<AppUser>)

    @Update
    suspend fun updateUser(user: AppUser)

    @Delete
    suspend fun deleteUser(user: AppUser)
}

@Dao
interface IncomingStockDao {
    @Query("SELECT * FROM incoming_stock_requests ORDER BY submittedAt DESC")
    fun getAllRequestsFlow(): Flow<List<IncomingStockRequest>>

    @Query("SELECT * FROM incoming_stock_requests WHERE status = 'PENDING' ORDER BY submittedAt DESC")
    fun getPendingRequestsFlow(): Flow<List<IncomingStockRequest>>

    @Query("SELECT * FROM incoming_stock_requests ORDER BY submittedAt DESC")
    suspend fun getAllRequestsList(): List<IncomingStockRequest>

    @Query("SELECT * FROM incoming_stock_requests WHERE id = :id")
    suspend fun getRequestById(id: Long): IncomingStockRequest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: IncomingStockRequest): Long

    @Update
    suspend fun updateRequest(request: IncomingStockRequest)

    @Delete
    suspend fun deleteRequest(request: IncomingStockRequest)

    @Query("SELECT * FROM incoming_stock_items WHERE requestId = :requestId")
    fun getItemsForRequestFlow(requestId: Long): Flow<List<IncomingStockItem>>

    @Query("SELECT * FROM incoming_stock_items WHERE requestId = :requestId")
    suspend fun getItemsForRequestList(requestId: Long): List<IncomingStockItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<IncomingStockItem>)

    @Query("DELETE FROM incoming_stock_items WHERE requestId = :requestId")
    suspend fun deleteItemsForRequest(requestId: Long)
}

@Dao
interface CashierAuditLogDao {
    @Query("SELECT * FROM cashier_audit_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<CashierAuditLog>>

    @Query("SELECT * FROM cashier_audit_logs ORDER BY timestamp DESC LIMIT 500")
    suspend fun getAllLogsList(): List<CashierAuditLog>

    @Query("SELECT * FROM cashier_audit_logs WHERE actionType = :actionType ORDER BY timestamp DESC")
    fun getLogsByActionTypeFlow(actionType: String): Flow<List<CashierAuditLog>>

    @Query("SELECT * FROM cashier_audit_logs WHERE actorRole = :actorRole ORDER BY timestamp DESC")
    fun getLogsByRoleFlow(actorRole: String): Flow<List<CashierAuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CashierAuditLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<CashierAuditLog>)

    @Query("DELETE FROM cashier_audit_logs")
    suspend fun clearAllLogs()
}

@Dao
interface ProductVariantDao {
    @Query("SELECT * FROM product_variants ORDER BY id ASC")
    fun getAllVariants(): Flow<List<ProductVariant>>

    @Query("SELECT * FROM product_variants ORDER BY id ASC")
    suspend fun getAllVariantsList(): List<ProductVariant>

    @Query("SELECT * FROM product_variants WHERE productId = :productId ORDER BY id ASC")
    fun getVariantsByProduct(productId: Int): Flow<List<ProductVariant>>

    @Query("SELECT * FROM product_variants WHERE productId = :productId ORDER BY id ASC")
    suspend fun getVariantsListByProduct(productId: Int): List<ProductVariant>

    @Query("SELECT * FROM product_variants WHERE id = :id")
    suspend fun getVariantById(id: Int): ProductVariant?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariant(variant: ProductVariant): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariants(variants: List<ProductVariant>)

    @Update
    suspend fun updateVariant(variant: ProductVariant)

    @Delete
    suspend fun deleteVariant(variant: ProductVariant)

    @Query("DELETE FROM product_variants WHERE productId = :productId")
    suspend fun deleteVariantsByProduct(productId: Int)
}

@Dao
interface ProductToppingDao {
    @Query("SELECT * FROM product_toppings ORDER BY name ASC")
    fun getAllToppings(): Flow<List<ProductTopping>>

    @Query("SELECT * FROM product_toppings ORDER BY name ASC")
    suspend fun getAllToppingsList(): List<ProductTopping>

    @Query("SELECT * FROM product_toppings WHERE id = :id")
    suspend fun getToppingById(id: Int): ProductTopping?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopping(topping: ProductTopping): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertToppings(toppings: List<ProductTopping>)

    @Update
    suspend fun updateTopping(topping: ProductTopping)

    @Delete
    suspend fun deleteTopping(topping: ProductTopping)
}

@Dao
interface DailyShiftDao {
    @Query("SELECT * FROM daily_shifts ORDER BY openTime DESC")
    fun getAllShiftsFlow(): Flow<List<DailyShift>>

    @Query("SELECT * FROM daily_shifts ORDER BY openTime DESC")
    suspend fun getAllShiftsList(): List<DailyShift>

    @Query("SELECT * FROM daily_shifts WHERE id = :id LIMIT 1")
    suspend fun getShiftById(id: Long): DailyShift?

    @Query("SELECT * FROM daily_shifts WHERE isClosed = 0 ORDER BY openTime DESC LIMIT 1")
    suspend fun getActiveShift(): DailyShift?

    @Query("SELECT * FROM daily_shifts ORDER BY openTime DESC LIMIT 1")
    fun getLatestShiftFlow(): Flow<DailyShift?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShift(shift: DailyShift): Long

    @Update
    suspend fun updateShift(shift: DailyShift)

    @Delete
    suspend fun deleteShift(shift: DailyShift)
}

