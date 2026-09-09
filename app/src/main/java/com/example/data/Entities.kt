package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Double,
    val stockQuantity: Int,
    val categoryId: Int, // Refers to Category.id
    val sku: String,
    val isSynced: Boolean = true
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val address: String
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val description: String,
    val amount: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "promos")
data class Promo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "diskon_persen", "diskon_barang", "bundling", "total_transaksi"
    val value: Double, // nominal potongan atau persentase
    val minTransaction: Double = 0.0, // untuk diskon total_transaksi
    val isActive: Boolean = true,
    val discountPercent: Double = 0.0, // 10.0, 15.0, s/d 50.0%
    val applyScope: String = "ALL", // "ALL" = Semua Produk, "SELECTED" = Beberapa Produk
    val applicableProductIds: String = "" // ID produk terpilih dipisah koma
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey val id: String, // format: TR-yyyyMMddHHmmss
    val customerId: Int? = null,
    val customerName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val paymentStatus: String, // "LUNAS", "DP", "PIUTANG"
    val paymentMethod: String, // "CASH", "QRIS", "PIUTANG"
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingDebt: Double = 0.0,
    val dueDateTimestamp: Long? = null
)

@Entity(tableName = "transaction_items")
data class TransactionItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: String,
    val productId: Int,
    val productName: String,
    val quantity: Int,
    val price: Double
)

@Entity(tableName = "store_config")
data class StoreConfig(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "LICERIA",
    val storeAddress: String = "pemalang",
    val ownerName: String = "Owner",
    val isShiftOpen: Boolean = true,
    val shiftStartTime: Long = System.currentTimeMillis(),
    val isBarcodeEnabled: Boolean = true,
    val receiptFooter: String = "Terima kasih atas kunjungan Anda :)"
)

@Entity(tableName = "app_users")
data class AppUser(
    @PrimaryKey val phone: String,
    val pin: String,
    val activeUntil: Long, // expiry timestamp
    val deviceId: String? = null, // bound device UUID
    val isAdmin: Boolean = false,
    val username: String = "",
    val storeName: String = "",
    val storeAddress: String = ""
)
