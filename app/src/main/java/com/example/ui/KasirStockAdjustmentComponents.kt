package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CashierViewModel
import com.example.data.Category
import com.example.data.IncomingStockRequest
import com.example.data.Product
import com.example.formatRupiah
import java.util.Locale

// -------------------------------------------------------------------------------------------------
// TAB KHUSUS KASIR: KELOLA & EDIT STOK KELOLAAN PER PRODUK (APPLY KE ADMIN)
// -------------------------------------------------------------------------------------------------
@Composable
fun KasirManageStockPerProductTab(
    viewModel: CashierViewModel,
    products: List<Product>,
    categories: List<Category>,
    pendingRequests: List<IncomingStockRequest>,
    onNavigateToHistory: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var filterType by remember { mutableStateOf("ALL") } // ALL, LOW, OUT, PENDING
    var selectedProductForAdjustment by remember { mutableStateOf<Product?>(null) }
    var showSopRecommendationDialog by remember { mutableStateOf(false) }

    // Map product IDs that currently have pending adjustment requests
    val pendingProductIds = remember(pendingRequests) {
        val set = mutableSetOf<Int>()
        pendingRequests.forEach { req ->
            if (req.status == "PENDING") {
                // Batch or notes check
                // We'll also tag products
            }
        }
        set
    }

    val lowStockCount = remember(products) { products.count { it.stockQuantity in 1..5 } }
    val outStockCount = remember(products) { products.count { it.stockQuantity <= 0 } }

    val filteredProducts = remember(products, searchQuery, selectedCategoryId, filterType) {
        products.filter { prod ->
            val matchSearch = searchQuery.isBlank() ||
                prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.sku.contains(searchQuery, ignoreCase = true)
            val matchCategory = selectedCategoryId == null || prod.categoryId == selectedCategoryId
            val matchFilter = when (filterType) {
                "LOW" -> prod.stockQuantity in 1..5
                "OUT" -> prod.stockQuantity <= 0
                "PENDING" -> pendingRequests.any { req -> req.status == "PENDING" && req.notes.contains(prod.name) }
                else -> true
            }
            matchSearch && matchCategory && matchFilter
        }
    }

    if (showSopRecommendationDialog) {
        StockAdjustmentSopDialog(onDismiss = { showSopRecommendationDialog = false })
    }

    selectedProductForAdjustment?.let { product ->
        val categoryName = categories.find { it.id == product.categoryId }?.name ?: "Umum"
        CashierProductStockAdjustmentDialog(
            product = product,
            categoryName = categoryName,
            onDismiss = { selectedProductForAdjustment = null },
            onSubmitAdjustment = { targetStock, adjustmentType, reasonNotes ->
                viewModel.submitProductStockAdjustment(
                    product = product,
                    targetStock = targetStock,
                    adjustmentType = adjustmentType,
                    reasonNotes = reasonNotes
                ) { success, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    if (success) {
                        selectedProductForAdjustment = null
                        onNavigateToHistory()
                    }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 48.dp)
    ) {
        // Banner Panduan & Rekomendasi Terbaik Alur Koreksi Stok Kasir
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF80CBC4))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFF007A7E),
                                shape = CircleShape,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Alur Edit Stok Kelolaan Kasir",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF004D40)
                                )
                                Text(
                                    text = "Rekomendasi Best Practice: Apply ke Admin",
                                    fontSize = 11.sp,
                                    color = Color(0xFF004D40).copy(alpha = 0.85f)
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { showSopRecommendationDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF007A7E)
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SOP & Aturan", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        text = "Kasir dapat mengedit stok per produk (Stock Opname, Rusak/Hilang, Restock Tambahan). Setelah diedit, pengajuan wajib diapply ke akun Admin untuk verifikasi demi menjaga akurasi pembukuan dan integritas audit toko.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF004D40),
                        lineHeight = 16.sp
                    )

                    val activePendingCount = pendingRequests.count { it.status == "PENDING" }
                    if (activePendingCount > 0) {
                        Surface(
                            color = Color(0xFFFFF3E0),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToHistory() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HourglassTop,
                                        contentDescription = null,
                                        tint = Color(0xFFE65100),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "$activePendingCount pengajuan sedang menunggu verifikasi Admin",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE65100)
                                    )
                                }
                                Text(
                                    text = "Lihat Status →",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pencarian Produk
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF007A7E)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                placeholder = { Text("Cari produk kelolaan kasir / SKU...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF007A7E),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("kasir_stock_search_input")
            )
        }

        // Filter Kategori Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("Semua Kategori", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF007A7E),
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
                        label = { Text(cat.name, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF007A7E),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Quick Filter Status Stok
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = { filterType = "ALL" },
                    label = { Text("Semua (${products.size})", fontSize = 10.5.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (filterType == "ALL") Color(0xFF007A7E) else Color.White,
                        labelColor = if (filterType == "ALL") Color.White else Color(0xFF004D40)
                    ),
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = { filterType = "LOW" },
                    label = { Text("Tipis <=5 ($lowStockCount)", fontSize = 10.5.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (filterType == "LOW") Color(0xFFE65100) else Color.White,
                        labelColor = if (filterType == "LOW") Color.White else Color(0xFFE65100)
                    ),
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = { filterType = "OUT" },
                    label = { Text("Habis ($outStockCount)", fontSize = 10.5.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (filterType == "OUT") Color(0xFFD32F2F) else Color.White,
                        labelColor = if (filterType == "OUT") Color.White else Color(0xFFD32F2F)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Info Jumlah Produk
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Produk Kelolaan (${filteredProducts.size} item)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = Color(0xFF004D40)
                )
                Text(
                    text = "Klik 'Edit Stok' untuk ajukan",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        // List Produk
        if (filteredProducts.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tidak ada produk yang sesuai kriteria pencarian",
                            fontSize = 13.sp,
                            color = Color.DarkGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredProducts, key = { it.id }) { product ->
                val categoryName = categories.find { it.id == product.categoryId }?.name ?: "Tanpa Kategori"
                val pendingReq = pendingRequests.find { req ->
                    req.status == "PENDING" && (req.notes.contains(product.name) || req.notes.contains("SKU: ${product.sku}"))
                }

                KasirProductStockItemCard(
                    product = product,
                    categoryName = categoryName,
                    pendingRequest = pendingReq,
                    onEditStockClicked = {
                        selectedProductForAdjustment = product
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// KARTU ITEM PRODUK KELOLAAN KASIR
// -------------------------------------------------------------------------------------------------
@Composable
fun KasirProductStockItemCard(
    product: Product,
    categoryName: String,
    pendingRequest: IncomingStockRequest?,
    onEditStockClicked: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(1.5.dp),
        border = BorderStroke(
            1.dp,
            if (pendingRequest != null) Color(0xFFFFB74D) else Color(0xFFECEFF1)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Baris 1: Nama Produk & Badge Stok
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color(0xFF1D1B20),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "SKU: ${product.sku.ifBlank { "-" }} • $categoryName • ${formatRupiah(product.price)}",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                // Badge Stok Sistem Saat Ini
                val (stockBg, stockColor, stockLabel) = when {
                    product.stockQuantity <= 0 -> Triple(Color(0xFFFFEBEE), Color(0xFFD32F2F), "HABIS (0)")
                    product.stockQuantity <= 5 -> Triple(Color(0xFFFFF3E0), Color(0xFFE65100), "${product.stockQuantity} Unit (Tipis)")
                    else -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "${product.stockQuantity} Unit")
                }

                Surface(
                    color = stockBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, stockColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stockLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = stockColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Indikator Pengajuan Sedang Menunggu Persetujuan Admin (Jika Ada)
            if (pendingRequest != null) {
                Surface(
                    color = Color(0xFFFFF8E1),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "⏳ Menunggu Verifikasi Admin (${pendingRequest.batchNumber})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF5F5F5), thickness = 0.8.dp)

            // Baris Aksi Kasir: Tombol Edit Stok & Apply
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stok Sistem: ${product.stockQuantity} Unit",
                    fontSize = 11.sp,
                    color = Color(0xFF004D40),
                    fontWeight = FontWeight.Medium
                )

                Button(
                    onClick = onEditStockClicked,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("btn_edit_stock_${product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edit Stok (Apply)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// DIALOG MODAL EDIT STOK PRODUK & AJUKAN KE ADMIN (CASHIER STOCK ADJUSTMENT)
// -------------------------------------------------------------------------------------------------
@Composable
fun CashierProductStockAdjustmentDialog(
    product: Product,
    categoryName: String,
    onDismiss: () -> Unit,
    onSubmitAdjustment: (targetStock: Int, adjustmentType: String, reason: String) -> Unit
) {
    var targetStockStr by remember { mutableStateOf(product.stockQuantity.toString()) }
    var selectedType by remember { mutableStateOf("Stock Opname (Hitung Fisik)") }
    var reasonNotes by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val adjustmentTypes = listOf(
        "Stock Opname (Hitung Fisik)",
        "Barang Rusak / Kadaluwarsa",
        "Barang Hilang / Selisih Rak",
        "Restock / Barang Tambahan Masuk",
        "Koreksi Salah Input / Retur"
    )

    val targetStock = targetStockStr.toIntOrNull() ?: product.stockQuantity
    val diff = targetStock - product.stockQuantity
    val diffSign = if (diff > 0) "+$diff" else "$diff"
    val assetImpact = diff * product.price

    // Dialog Konfirmasi Apply
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = null,
                    tint = Color(0xFF007A7E),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Kirim Pengajuan ke Admin?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pengajuan koreksi stok untuk ${product.name} akan dikirim ke akun Admin untuk diverifikasi.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )

                    Surface(
                        color = Color(0xFFE0F2F1),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Produk: ${product.name}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF004D40)
                            )
                            Text(
                                text = "Tipe: $selectedType",
                                fontSize = 12.sp,
                                color = Color(0xFF007A7E)
                            )
                            Text(
                                text = "Stok Sistem: ${product.stockQuantity} → Stok Baru: $targetStock ($diffSign Unit)",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = if (diff < 0) Color(0xFFC62828) else Color(0xFF2E7D32)
                            )
                            if (reasonNotes.isNotBlank()) {
                                Text(
                                    text = "Alasan: \"$reasonNotes\"",
                                    fontSize = 11.5.sp,
                                    color = Color.DarkGray
                                )
                            }
                        }
                    }

                    Text(
                        text = "Catatan: Stok di kasir belum berubah sampai Admin menyetujui pengajuan ini.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onSubmitAdjustment(targetStock, selectedType, reasonNotes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    modifier = Modifier.testTag("confirm_apply_to_admin_btn")
                ) {
                    Text("Ya, Kirim (Apply)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EditCalendar,
                    contentDescription = null,
                    tint = Color(0xFF007A7E),
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Edit Stok & Apply ke Admin",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Info Produk
                Surface(
                    color = Color(0xFFF5FBFB),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFB2DFDB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF004D40))
                        Text(
                            "SKU: ${product.sku.ifBlank { "-" }} • $categoryName • ${formatRupiah(product.price)}",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Stok Sistem Saat Ini: ", fontSize = 11.sp, color = Color.Gray)
                            Text("${product.stockQuantity} Unit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                        }
                    }
                }

                // Pilihan Tipe Penyesuaian
                Text(
                    text = "1. Tipe Alasan Penyesuaian:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF004D40)
                )

                var dropdownExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF007A7E))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedType, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f).background(Color.White)
                    ) {
                        adjustmentTypes.forEach { type ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = type,
                                        fontSize = 12.sp,
                                        fontWeight = if (selectedType == type) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedType == type) Color(0xFF007A7E) else Color.DarkGray
                                    )
                                },
                                onClick = {
                                    selectedType = type
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Input Stok Fisik Baru
                Text(
                    text = "2. Stok Fisik Riil Baru:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF004D40)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledIconButton(
                        onClick = {
                            val curr = targetStockStr.toIntOrNull() ?: product.stockQuantity
                            targetStockStr = (curr - 1).coerceAtLeast(0).toString()
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFE0F2F1)),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Kurang 1", tint = Color(0xFF007A7E))
                    }

                    OutlinedTextField(
                        value = targetStockStr,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) {
                                targetStockStr = input
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("kasir_target_stock_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007A7E),
                            focusedTextColor = Color(0xFF004D40)
                        ),
                        placeholder = { Text("0") }
                    )

                    FilledIconButton(
                        onClick = {
                            val curr = targetStockStr.toIntOrNull() ?: product.stockQuantity
                            targetStockStr = (curr + 1).toString()
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFE0F2F1)),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah 1", tint = Color(0xFF007A7E))
                    }
                }

                // Quick Adjustment Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val curr = targetStockStr.toIntOrNull() ?: product.stockQuantity
                            targetStockStr = (curr - 5).coerceAtLeast(0).toString()
                        },
                        label = { Text("-5", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = {
                            targetStockStr = "0"
                        },
                        label = { Text("Habis (0)", fontSize = 10.sp) },
                        modifier = Modifier.weight(1.3f)
                    )
                    AssistChip(
                        onClick = {
                            val curr = targetStockStr.toIntOrNull() ?: product.stockQuantity
                            targetStockStr = (curr + 5).toString()
                        },
                        label = { Text("+5", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = {
                            val curr = targetStockStr.toIntOrNull() ?: product.stockQuantity
                            targetStockStr = (curr + 10).toString()
                        },
                        label = { Text("+10", fontSize = 10.sp) },
                        modifier = Modifier.weight(1.1f)
                    )
                }

                // Kalkulasi Selisih & Nilai Impak Finansial
                Surface(
                    color = if (diff < 0) Color(0xFFFFEBEE) else if (diff > 0) Color(0xFFE8F5E9) else Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (diff < 0) Color(0xFFEF9A9A) else if (diff > 0) Color(0xFFA5D6A7) else Color(0xFFE0E0E0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Selisih Fisik:", fontSize = 11.5.sp, color = Color.DarkGray)
                            Text(
                                text = if (diff == 0) "Tidak Ada Perubahan (0)" else "$diffSign Unit (${if (diff > 0) "Penambahan" else "Pengurangan"})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (diff < 0) Color(0xFFC62828) else if (diff > 0) Color(0xFF2E7D32) else Color.DarkGray
                            )
                        }
                        if (diff != 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Estimasi Nilai Aset Toko:", fontSize = 11.sp, color = Color.Gray)
                                Text(
                                    text = formatRupiah(assetImpact),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = if (diff < 0) Color(0xFFC62828) else Color(0xFF2E7D32)
                                )
                            }
                        }
                    }
                }

                // Keterangan / Alasan Wajib
                Text(
                    text = "3. Alasan / Keterangan Kasir (Wajib):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF004D40)
                )

                OutlinedTextField(
                    value = reasonNotes,
                    onValueChange = { reasonNotes = it },
                    placeholder = { Text("Contoh: Ditemukan 2 botol bocor saat rapikan rak / hasil hitung shift pagi") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007A7E)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("kasir_stock_reason_input")
                )

                // Kotak Edukasi Rekomendasi
                Surface(
                    color = Color(0xFFE8EAF6),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF283593), modifier = Modifier.size(16.dp))
                        Text(
                            text = "Rekomendasi Keamanan: Stok aktif kasir belum berubah sampai Admin menyetujui verifikasi fisik.",
                            fontSize = 10.5.sp,
                            color = Color(0xFF1A237E),
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    showConfirmDialog = true
                },
                enabled = diff != 0 && reasonNotes.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("apply_stock_to_admin_btn")
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Ajukan ke Admin (Apply)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

// -------------------------------------------------------------------------------------------------
// DIALOG REKOMENDASI SOP & ALUR VERIFIKASI STOK (BEST PRACTICE GUIDELINE)
// -------------------------------------------------------------------------------------------------
@Composable
fun StockAdjustmentSopDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = Color(0xFF007A7E),
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Rekomendasi SOP & Best Practice Verifikasi Stok",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SopPointCard(
                    number = "1",
                    title = "Prinsip Dual Control (Kasir Mengajukan, Admin Menyetujui)",
                    body = "Mencegah fraud atau kecurangan di mana kasir mengurangi stok secara mandiri untuk menutupi selisih uang laci atau barang hilang. Setiap edit stok berstatus PENDING hingga Admin memverifikasi."
                )

                SopPointCard(
                    number = "2",
                    title = "Kapan Kasir Mengedit Stok?",
                    body = "• Stock Opname: Pencocokan fisik harian/pergantian shift.\n• Barang Rusak / Kadaluwarsa: Ditemukan kemasan sobek/pecah.\n• Barang Hilang: Selisih fisik rak saat hitung barang.\n• Restock Tambahan: Barang masuk baru yang tiba di toko."
                )

                SopPointCard(
                    number = "3",
                    title = "Pencatatan Audit Trail Lengkap",
                    body = "Sistem secara otomatis merekam nama kasir, jam pengajuan, selisih kuantitas, nilai rupiah, dan nama admin yang menyetujui ke dalam menu Log Audit Toko."
                )

                SopPointCard(
                    number = "4",
                    title = "Notifikasi Transparan",
                    body = "Kasir dapat memantau status pengajuannya di tab Riwayat: Menunggu (Kuning), Disetujui (Hijau), atau Ditolak (Merah lengkap dengan alasan penolakan dari Admin)."
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
            ) {
                Text("Saya Mengerti")
            }
        }
    )
}

@Composable
fun SopPointCard(number: String, title: String, body: String) {
    Surface(
        color = Color(0xFFF5FBFB),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFB2DFDB)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = Color(0xFF007A7E),
                shape = CircleShape,
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(number, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF004D40))
                Text(body, fontSize = 11.sp, color = Color.DarkGray, lineHeight = 15.sp)
            }
        }
    }
}
