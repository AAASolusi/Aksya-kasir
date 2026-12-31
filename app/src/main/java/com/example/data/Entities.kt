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
    val price: Double,
    val variantId: Int? = null,
    val variantName: String = "",
    val toppingsSummary: String = "",
    val toppingIds: String = "",
    val notes: String = ""
)

enum class ShiftState {
    OPEN_TODAY,
    OVERDUE_NEED_CLOSE,
    CLOSED_NEED_OPEN
}

@Entity(tableName = "daily_shifts")
data class DailyShift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shiftDate: String, // "yyyy-MM-dd"
    val openTime: Long,
    val closeTime: Long? = null,
    val openedBy: String = "Kasir",
    val closedBy: String? = null,
    val startingCash: Double = 0.0,
    val cashSales: Double = 0.0,
    val qrisSales: Double = 0.0,
    val transferSales: Double = 0.0,
    val debtSales: Double = 0.0,
    val totalSales: Double = 0.0,
    val totalTransactions: Int = 0,
    val totalItemsSold: Int = 0,
    val totalExpenses: Double = 0.0,
    val expectedCash: Double = 0.0,
    val actualCash: Double = 0.0,
    val cashDifference: Double = 0.0,
    val notes: String = "",
    val isClosed: Boolean = false
)

@Entity(tableName = "store_config")
data class StoreConfig(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "LICERIA",
    val storeAddress: String = "pemalang",
    val ownerName: String = "Owner",
    val isShiftOpen: Boolean = false,
    val shiftStartTime: Long = 0L,
    val shiftStartDate: String = "",
    val shiftStartingCash: Double = 0.0,
    val shiftOpenedBy: String = "",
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

@Entity(tableName = "incoming_stock_requests")
data class IncomingStockRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchNumber: String, // e.g. "BM-20260928-1001"
    val submittedByPhone: String,
    val submittedByName: String,
    val submittedAt: Long = System.currentTimeMillis(),
    val notes: String = "", // Catatan supplier / surat jalan
    val totalItemsCount: Int = 0, // Jumlah ragam produk
    val totalQuantity: Int = 0, // Total fisik unit barang masuk
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val verifiedByName: String? = null,
    val verifiedAt: Long? = null,
    val rejectionReason: String? = null
)

@Entity(tableName = "incoming_stock_items")
data class IncomingStockItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val requestId: Long, // Refers to IncomingStockRequest.id
    val productId: Int, // Refers to Product.id
    val productName: String,
    val productSku: String,
    val currentStockBefore: Int, // Stok lama saat kasir input
    val incomingQuantity: Int, // Stok baru masuk yang diinput kasir
    val finalStockAfter: Int? = null // Stok setelah disetujui admin
)

@Entity(tableName = "cashier_audit_logs")
data class CashierAuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String, // "STOCK_ADD", "STOCK_REDUCE", "STOCK_REQUEST", "STOCK_APPROVE", "STOCK_REJECT", "TRANSACTION", "EXPENSE", "PRODUCT_ADD", "PRODUCT_EDIT", "PRODUCT_DELETE", "PIN_CHANGE", "PROMO_CHANGE"
    val actorName: String, // e.g. "Kasir 1", "Admin Toko"
    val actorPhone: String = "",
    val actorRole: String = "KASIR", // "KASIR" or "ADMIN"
    val targetItem: String, // e.g. "Kopi Susu (SKU: KPS-01)", "TR-20260928-1001", "Beban Listrik"
    val description: String, // e.g. "Penambahan stok +20 unit secara manual", "Checkout transaksi kasir Rp 45.000"
    val previousValue: String = "", // e.g. "5 unit", "Rp 15.000"
    val newValue: String = "", // e.g. "25 unit", "Rp 18.000"
    val extraNotes: String = "" // Optional notes or batch reference
)

@Entity(tableName = "product_variants")
data class ProductVariant(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int, // Refers to Product.id
    val name: String, // e.g. "Rasa Rendang", "Rasa Original", "Rasa Aceh"
    val priceAdjustment: Double = 0.0, // Extra price relative to base product price
    val stockQuantity: Int = 20, // Stock specific to this flavor/variant
    val sku: String = ""
)

@Entity(tableName = "product_toppings")
data class ProductTopping(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String, // e.g. "Telor Ceplok", "Nugget 3 Pcs", "Keju Parut", "Sosis Goreng"
    val price: Double = 3000.0,
    val stockQuantity: Int = 50,
    val applicableCategory: String = "ALL" // "ALL", "MAKANAN", "MINUMAN"
)

data class OrderCartItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val product: Product,
    val variant: ProductVariant? = null,
    val toppings: List<ProductTopping> = emptyList(),
    val notes: String = "",
    val quantity: Int = 1,
    val unitDiscount: Double = 0.0
) {
    val unitPrice: Double
        get() = (product.price + (variant?.priceAdjustment ?: 0.0)) + toppings.sumOf { it.price }

    val effectiveUnitPrice: Double
        get() = (unitPrice - unitDiscount).coerceAtLeast(0.0)

    val totalPrice: Double
        get() = effectiveUnitPrice * quantity

    val title: String
        get() = if (variant != null) "${product.name} (${variant.name})" else product.name

    val modifiersSummary: String
        get() {
            val list = mutableListOf<String>()
            if (toppings.isNotEmpty()) {
                val toppingText = toppings
                    .groupingBy { it.name }
                    .eachCount()
                    .entries
                    .joinToString(", ") { (name, count) ->
                        if (count > 1) "$name (x$count)" else name
                    }
                list.add("Topping: $toppingText")
            }
            if (notes.isNotBlank()) {
                list.add("Note: $notes")
            }
            return list.joinToString(" • ")
        }
}

