package com.example.repository

import com.example.data.*
import com.example.util.SecurityUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class CashierRepository(private val db: AppDatabase) {
    val categories: Flow<List<Category>> = db.categoryDao().getAllCategories()
    val products: Flow<List<Product>> = db.productDao().getAllProducts()
    val customers: Flow<List<Customer>> = db.customerDao().getAllCustomers()
    val expenses: Flow<List<Expense>> = db.expenseDao().getAllExpenses()
    val promos: Flow<List<Promo>> = db.promoDao().getAllPromos()
    val transactions: Flow<List<Transaction>> = db.transactionDao().getAllTransactions()
    val storeConfig: Flow<StoreConfig?> = db.storeConfigDao().getStoreConfigFlow()
    val allUsers: Flow<List<AppUser>> = db.appUserDao().getAllUsers()

    suspend fun getUserByPhone(phone: String): AppUser? = db.appUserDao().getUserByPhone(phone)
    suspend fun insertUser(user: AppUser) {
        val hashedUser = user.copy(pin = SecurityUtils.hashPin(user.pin))
        db.appUserDao().insertUser(hashedUser)
    }
    suspend fun updateUser(user: AppUser) {
        // If pin is already hashed (long string), keep it as is.
        val hashedPin = if (user.pin.length < 32) SecurityUtils.hashPin(user.pin) else user.pin
        val hashedUser = user.copy(pin = hashedPin)
        db.appUserDao().updateUser(hashedUser)
    }
    suspend fun deleteUser(user: AppUser) {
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
    suspend fun updateProduct(product: Product) {
        db.productDao().updateProduct(product)
    }
    suspend fun deleteProduct(product: Product) {
        db.productDao().deleteProduct(product)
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

    suspend fun insertTransaction(transaction: Transaction, items: List<TransactionItem>) {
        db.transactionDao().insertTransaction(transaction)
        db.transactionItemDao().insertTransactionItems(items)
        
        // Update product stock quantities based on purchase
        for (item in items) {
            val prod = db.productDao().getProductById(item.productId)
            if (prod != null) {
                val newStock = (prod.stockQuantity - item.quantity).coerceAtLeast(0)
                db.productDao().updateProduct(prod.copy(stockQuantity = newStock))
            }
        }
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

    suspend fun restoreFullDatabase(
        categories: List<Category>,
        products: List<Product>,
        customers: List<Customer>,
        expenses: List<Expense>,
        promos: List<Promo>,
        transactions: List<Transaction>,
        transactionItems: List<TransactionItem>,
        storeConfig: StoreConfig?
    ) {
        if (categories.isNotEmpty()) db.categoryDao().insertCategories(categories)
        if (products.isNotEmpty()) db.productDao().insertProducts(products)
        if (customers.isNotEmpty()) db.customerDao().insertCustomers(customers)
        if (expenses.isNotEmpty()) db.expenseDao().insertExpenses(expenses)
        if (promos.isNotEmpty()) db.promoDao().insertPromos(promos)
        if (transactions.isNotEmpty()) db.transactionDao().insertTransactions(transactions)
        if (transactionItems.isNotEmpty()) db.transactionItemDao().insertTransactionItems(transactionItems)
        if (storeConfig != null) db.storeConfigDao().insertStoreConfig(storeConfig)
    }
}
