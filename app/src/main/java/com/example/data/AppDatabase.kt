package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Category::class,
        Product::class,
        Customer::class,
        Expense::class,
        Promo::class,
        Transaction::class,
        TransactionItem::class,
        StoreConfig::class,
        AppUser::class,
        IncomingStockRequest::class,
        IncomingStockItem::class,
        CashierAuditLog::class,
        ProductVariant::class,
        ProductTopping::class,
        DailyShift::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun promoDao(): PromoDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionItemDao(): TransactionItemDao
    abstract fun storeConfigDao(): StoreConfigDao
    abstract fun appUserDao(): AppUserDao
    abstract fun incomingStockDao(): IncomingStockDao
    abstract fun cashierAuditLogDao(): CashierAuditLogDao
    abstract fun productVariantDao(): ProductVariantDao
    abstract fun productToppingDao(): ProductToppingDao
    abstract fun dailyShiftDao(): DailyShiftDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_shifts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `shiftDate` TEXT NOT NULL,
                        `openTime` INTEGER NOT NULL,
                        `closeTime` INTEGER,
                        `openedBy` TEXT NOT NULL,
                        `closedBy` TEXT,
                        `startingCash` REAL NOT NULL,
                        `cashSales` REAL NOT NULL,
                        `qrisSales` REAL NOT NULL,
                        `transferSales` REAL NOT NULL,
                        `debtSales` REAL NOT NULL,
                        `totalSales` REAL NOT NULL,
                        `totalTransactions` INTEGER NOT NULL,
                        `totalItemsSold` INTEGER NOT NULL,
                        `totalExpenses` REAL NOT NULL,
                        `expectedCash` REAL NOT NULL,
                        `actualCash` REAL NOT NULL,
                        `cashDifference` REAL NOT NULL,
                        `notes` TEXT NOT NULL,
                        `isClosed` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                try {
                    db.execSQL("ALTER TABLE `store_config` ADD COLUMN `shiftStartDate` TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {}
                try {
                    db.execSQL("ALTER TABLE `store_config` ADD COLUMN `shiftStartingCash` REAL NOT NULL DEFAULT 0.0")
                } catch (_: Exception) {}
                try {
                    db.execSQL("ALTER TABLE `store_config` ADD COLUMN `shiftOpenedBy` TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {}
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rekastock_database"
                )
                .addMigrations(MIGRATION_10_11)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
