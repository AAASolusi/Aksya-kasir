package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CashierViewModel
import com.example.data.Category
import com.example.data.Product
import com.example.formatRupiah
import java.text.SimpleDateFormat
import java.util.*

enum class OpnameCategoryFilter {
    SEMUA,
    PRIORITAS_TINGGI,
    STOK_KRITIS,
    FAST_MOVING,
    SLOW_MOVING
}

enum class OpnameUrgency(val label: String, val badgeColor: Color, val containerColor: Color) {
    HIGH("Prioritas Tinggi", Color(0xFFC62828), Color(0xFFFFEBEE)),
    CRITICAL_STOCK("Stok Kritis", Color(0xFFE65100), Color(0xFFFFF3E0)),
    FAST_MOVING("Fast Moving", Color(0xFF007A7E), Color(0xFFE0F2F1)),
    SLOW_MOVING("Perputaran Lambat", Color(0xFF37474F), Color(0xFFECEFF1))
}

data class OpnameRecommendationItem(
    val product: Product,
    val categoryName: String,
    val soldQty: Int,
    val assetValue: Double,
    val urgency: OpnameUrgency,
    val reasonExplanation: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockOpnameRecommendationTab(
    viewModel: CashierViewModel,
    products: List<Product>,
    categories: List<Category>
) {
    val context = LocalContext.current
    val productSalesStats by viewModel.productSalesStats.collectAsStateWithLifecycle()
    val allVariants by viewModel.allVariants.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(OpnameCategoryFilter.SEMUA) }
    var selectedProductForOpname by remember { mutableStateOf<Product?>(null) }
    var showWorksheetDialog by remember { mutableStateOf(false) }

    // Map Category IDs to Category Names
    val categoryMap = remember(categories) {
        categories.associate { it.id to it.name }
    }

    // Generate smart recommendations based on real transaction & stock data
    val allRecommendations = remember(products, allVariants, productSalesStats, categoryMap) {
        products.mapNotNull { prod ->
            val effectiveStock = viewModel.getEffectiveProductStock(prod, allVariants)
            val prodWithStock = if (effectiveStock != prod.stockQuantity) prod.copy(stockQuantity = effectiveStock) else prod
            val soldQty = productSalesStats[prod.id] ?: 0
            val assetValue = effectiveStock * prod.price
            val catName = categoryMap[prod.categoryId] ?: "Umum"

            // Determine urgency & reasoning
            val (urgency, reason) = when {
                // 1. Fast moving with critical low stock (highest discrepancy risk)
                soldQty >= 5 && effectiveStock <= 5 -> {
                    OpnameUrgency.HIGH to "Terjual $soldQty unit, sisa stok tinggal $effectiveStock unit. Sangat rentan selisih fisik kasir!"
                }
                // 2. High asset value product
                assetValue >= 500000.0 -> {
                    val soldInfo = if (soldQty > 0) " (terjual $soldQty unit)" else ""
                    OpnameUrgency.HIGH to "Nilai modal tinggi (${formatRupiah(assetValue)})$soldInfo. Prioritas audit untuk mencegah susut finansial."
                }
                // 3. Out of stock or <= 3 units
                effectiveStock <= 3 -> {
                    OpnameUrgency.CRITICAL_STOCK to "Stok sistem $effectiveStock unit. Pastikan rak fisik toko memang benar-benar habis."
                }
                // 4. Fast moving (terlaris)
                soldQty >= 10 -> {
                    OpnameUrgency.FAST_MOVING to "Produk terlaris toko (terjual $soldQty unit). Rekomendasi audit rutin perputaran cepat."
                }
                // 5. Produk dengan penjualan aktif (tetap tampilkan total terjual selama belum di-reset Admin)
                soldQty > 0 -> {
                    OpnameUrgency.FAST_MOVING to "Tercatat terjual $soldQty unit (sisa stok $effectiveStock unit). Rekomendasi cek kesesuaian stok fisik."
                }
                // 6. Slow moving / potential dead stock
                effectiveStock >= 10 && soldQty == 0 -> {
                    OpnameUrgency.SLOW_MOVING to "Stok $effectiveStock unit belum ada penjualan. Cek kondisi fisik, tanggal kedaluwarsa & debu rak."
                }
                else -> null
            } ?: return@mapNotNull null

            OpnameRecommendationItem(
                product = prodWithStock,
                categoryName = catName,
                soldQty = soldQty,
                assetValue = assetValue,
                urgency = urgency,
                reasonExplanation = reason
            )
        }.sortedWith(
            compareBy<OpnameRecommendationItem> {
                when (it.urgency) {
                    OpnameUrgency.HIGH -> 0
                    OpnameUrgency.CRITICAL_STOCK -> 1
                    OpnameUrgency.FAST_MOVING -> 2
                    OpnameUrgency.SLOW_MOVING -> 3
                }
            }.thenByDescending { it.soldQty }
        )
    }

    // Filtered by Search & Chip
    val filteredRecommendations = remember(allRecommendations, searchQuery, selectedFilter) {
        allRecommendations.filter { item ->
            val matchFilter = when (selectedFilter) {
                OpnameCategoryFilter.SEMUA -> true
                OpnameCategoryFilter.PRIORITAS_TINGGI -> item.urgency == OpnameUrgency.HIGH
                OpnameCategoryFilter.STOK_KRITIS -> item.urgency == OpnameUrgency.CRITICAL_STOCK || item.product.stockQuantity <= 5
                OpnameCategoryFilter.FAST_MOVING -> item.urgency == OpnameUrgency.FAST_MOVING || item.soldQty >= 5
                OpnameCategoryFilter.SLOW_MOVING -> item.urgency == OpnameUrgency.SLOW_MOVING
            }

            val matchSearch = searchQuery.isBlank() ||
                    item.product.name.contains(searchQuery, ignoreCase = true) ||
                    item.product.sku.contains(searchQuery, ignoreCase = true) ||
                    item.categoryName.contains(searchQuery, ignoreCase = true)

            matchFilter && matchSearch
        }
    }

    // Quick Metrics
    val totalRecommendedCount = allRecommendations.size
    val highPriorityCount = allRecommendations.count { it.urgency == OpnameUrgency.HIGH }
    val criticalStockCount = allRecommendations.count { it.product.stockQuantity <= 5 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7FAFA)),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 14.dp,
            bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. BANNER & PENJELASAN FITUR ADMIN ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF007A7E)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                        Column {
                            Text(
                                text = "Rekomendasi Stok Opname",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Audit fisik cerdas barang berisiko selisih",
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        // Tombol Cetak / Bagikan Lembar Kerja (Clean text)
                        FilledTonalButton(
                            onClick = { showWorksheetDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF007A7E)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Lembar Audit",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Sistem secara otomatis menganalisis penjualan kasir, sisa stok, dan nilai modal untuk merekomendasikan produk yang paling perlu diaudit fisiknya.",
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // --- 2. STATS OVERVIEW CARDS (Clean Minimalist) ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Total Perlu Opname
                StatMiniCard(
                    title = "Perlu Audit",
                    value = "$totalRecommendedCount Item",
                    containerColor = Color(0xFFE0F2F1),
                    titleColor = Color(0xFF007A7E),
                    modifier = Modifier.weight(1f)
                )

                // Prioritas Tinggi
                StatMiniCard(
                    title = "Prioritas Tinggi",
                    value = "$highPriorityCount Item",
                    containerColor = Color(0xFFFFEBEE),
                    titleColor = Color(0xFFC62828),
                    modifier = Modifier.weight(1f)
                )

                // Stok Kritis
                StatMiniCard(
                    title = "Stok Kritis",
                    value = "$criticalStockCount Item",
                    containerColor = Color(0xFFFFF3E0),
                    titleColor = Color(0xFFE65100),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // --- 3. SEARCH & INPUT ---
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari produk rekomendasi opname / SKU...", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF007A7E),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )
        }

        // --- 4. FILTER CHIPS (Clean Text Without Emojis) ---
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(OpnameCategoryFilter.entries) { filter ->
                    val isSelected = selectedFilter == filter
                    val filterText = when (filter) {
                        OpnameCategoryFilter.SEMUA -> "Semua ($totalRecommendedCount)"
                        OpnameCategoryFilter.PRIORITAS_TINGGI -> "Prioritas Tinggi ($highPriorityCount)"
                        OpnameCategoryFilter.STOK_KRITIS -> "Stok Kritis ($criticalStockCount)"
                        OpnameCategoryFilter.FAST_MOVING -> "Fast Moving"
                        OpnameCategoryFilter.SLOW_MOVING -> "Slow Moving"
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filterText,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF007A7E),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = Color(0xFF37474F)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isSelected) Color(0xFF007A7E) else Color(0xFFCFD8DC)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }

        // --- 5. DAFTAR REKOMENDASI PRODUK ---
        if (filteredRecommendations.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Tidak Ada Rekomendasi Mendesak",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF1B5E20)
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) "Tidak ada produk yang cocok dengan pencarian '$searchQuery'." else "Semua stok terpantau stabil atau belum memenuhi kriteria opname khusus.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredRecommendations, key = { it.product.id }) { item ->
                OpnameRecommendationCard(
                    item = item,
                    onOpnameClicked = {
                        selectedProductForOpname = item.product
                    }
                )
            }
        }
    }

    // --- DIALOG EKSEKUSI STOK OPNAME FISIK ---
    selectedProductForOpname?.let { product ->
        StockOpnameExecutionDialog(
            product = product,
            categoryName = categoryMap[product.categoryId] ?: "Umum",
            onDismiss = { selectedProductForOpname = null },
            onConfirmAdjust = { physicalCount, reasonNotes ->
                viewModel.adjustStockOpname(
                    product = product,
                    actualPhysicalStock = physicalCount,
                    reasonNotes = reasonNotes
                ) { success, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    if (success) {
                        selectedProductForOpname = null
                    }
                }
            }
        )
    }

    // --- DIALOG LEMBAR KERJA (WORKSHEET) STOK OPNAME ---
    if (showWorksheetDialog) {
        StockOpnameWorksheetDialog(
            storeName = storeConfig.storeName,
            recommendations = filteredRecommendations,
            onDismiss = { showWorksheetDialog = false }
        )
    }
}

// -------------------------------------------------------------------------------------------------
// KARTU ITEM REKOMENDASI OPNAME (Clean & Modern)
// -------------------------------------------------------------------------------------------------
@Composable
fun OpnameRecommendationCard(
    item: OpnameRecommendationItem,
    onOpnameClicked: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, item.urgency.badgeColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Baris: Badge Urgensi + Kategori & SKU
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Badge Urgensi (Clean Text Pill)
                Surface(
                    color = item.urgency.containerColor,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, item.urgency.badgeColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = item.urgency.label.uppercase(Locale.ROOT),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = item.urgency.badgeColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                // Kategori & SKU
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = item.categoryName,
                            fontSize = 10.sp,
                            color = Color(0xFF616161),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (item.product.sku.isNotBlank()) {
                        Text(
                            text = "SKU: ${item.product.sku}",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            // Nama Produk & Harga
            Column {
                Text(
                    text = item.product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF212121),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Harga: ${formatRupiah(item.product.price)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF007A7E)
                )
            }

            // Alasan Rekomendasi Cerdas (Clean Accent Container)
            Surface(
                color = Color(0xFFF9FBFB),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.8.dp, Color(0xFFE0F2F1)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.reasonExplanation,
                    fontSize = 11.5.sp,
                    color = Color(0xFF37474F),
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Divider(color = Color(0xFFF0F0F0), thickness = 0.8.dp)

            // Baris Bawah: Metrik & Tombol Opname
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Stok Sistem
                    Column {
                        Text(
                            text = "Stok Sistem",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "${item.product.stockQuantity} unit",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.product.stockQuantity <= 5) Color(0xFFC62828) else Color(0xFF2E7D32)
                        )
                    }

                    // Total Terjual
                    Column {
                        Text(
                            text = "Terjual",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "${item.soldQty} unit",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF007A7E)
                        )
                    }

                    // Nilai Aset
                    Column {
                        Text(
                            text = "Nilai Modal",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = formatRupiah(item.assetValue),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF424242)
                        )
                    }
                }

                // Tombol Eksekusi Opname (Clean Button)
                Button(
                    onClick = onOpnameClicked,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Hitung Fisik",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// DIALOG EKSEKUSI HITUNG FISIK OPNAME
// -------------------------------------------------------------------------------------------------
@Composable
fun StockOpnameExecutionDialog(
    product: Product,
    categoryName: String,
    onDismiss: () -> Unit,
    onConfirmAdjust: (Int, String) -> Unit
) {
    var physicalCountStr by remember { mutableStateOf(product.stockQuantity.toString()) }
    var selectedReasonChip by remember { mutableStateOf("Audit Fisik Berkala") }
    var customNotes by remember { mutableStateOf("") }

    val physicalCount = physicalCountStr.toIntOrNull() ?: 0
    val delta = physicalCount - product.stockQuantity
    val unitPrice = product.price

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Hitung Fisik Stok Opname",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1D1B20)
                )
                Text(
                    text = product.name,
                    fontSize = 12.sp,
                    color = Color(0xFF007A7E),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Info Produk & Stok Sekarang
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Kategori: $categoryName",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                            if (product.sku.isNotBlank()) {
                                Text(
                                    text = "SKU: ${product.sku}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Stok Sistem",
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = "${product.stockQuantity} unit",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF007A7E)
                            )
                        }
                    }
                }

                // Input Hasil Hitung Fisik
                Text(
                    text = "JUMLAH FISIK NYATA DI TOKO / RAK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF007A7E)
                )

                OutlinedTextField(
                    value = physicalCountStr,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 6) {
                            physicalCountStr = input
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah Fisik Nyata (Unit/Pcs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007A7E),
                        unfocusedBorderColor = Color(0xFFB2DFDB)
                    )
                )

                // Indikator Selisih (Delta) Realtime (Clean Text)
                Surface(
                    color = when {
                        delta < 0 -> Color(0xFFFFEBEE)
                        delta > 0 -> Color(0xFFE3F2FD)
                        else -> Color(0xFFE8F5E9)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            delta < 0 -> Color(0xFFEF9A9A)
                            delta > 0 -> Color(0xFF90CAF9)
                            else -> Color(0xFFA5D6A7)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    delta < 0 -> "Selisih Kurang (Minus)"
                                    delta > 0 -> "Selisih Lebih (Plus)"
                                    else -> "Stok Fisik Sesuai Sistem"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    delta < 0 -> Color(0xFFC62828)
                                    delta > 0 -> Color(0xFF1565C0)
                                    else -> Color(0xFF2E7D32)
                                }
                            )
                            Text(
                                text = if (delta > 0) "+$delta unit" else "$delta unit",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = when {
                                    delta < 0 -> Color(0xFFC62828)
                                    delta > 0 -> Color(0xFF1565C0)
                                    else -> Color(0xFF2E7D32)
                                }
                            )
                        }

                        if (delta != 0) {
                            val discrepancyValue = kotlin.math.abs(delta) * unitPrice
                            Text(
                                text = if (delta < 0) {
                                    "Potensi barang susut / hilang: -${formatRupiah(discrepancyValue)}"
                                } else {
                                    "Kelebihan stok fisik: +${formatRupiah(discrepancyValue)}"
                                },
                                fontSize = 11.sp,
                                color = if (delta < 0) Color(0xFFB71C1C) else Color(0xFF0D47A1),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Pilih Alasan Cepat
                Text(
                    text = "ALASAN PENYESUAIAN STOK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF007A7E)
                )

                val reasons = listOf(
                    "Audit Fisik Berkala",
                    "Barang Rusak / Expired",
                    "Koreksi Salah Input Kasir",
                    "Barang Tertumpuk di Gudang",
                    "Bonus dari Supplier"
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.chunked(2).forEach { rowReasons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowReasons.forEach { r ->
                                val isSelected = selectedReasonChip == r
                                Surface(
                                    color = if (isSelected) Color(0xFF007A7E) else Color(0xFFF5F5F5),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF007A7E) else Color(0xFFE0E0E0)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedReasonChip = r }
                                ) {
                                    Text(
                                        text = r,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else Color(0xFF424242),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (rowReasons.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Catatan Tambahan (Opsional)
                OutlinedTextField(
                    value = customNotes,
                    onValueChange = { customNotes = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan Tambahan (Opsional)") },
                    placeholder = { Text("Contoh: Rak B3, diperiksa oleh Budi") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalReason = if (customNotes.isNotBlank()) "$selectedReasonChip - $customNotes" else selectedReasonChip
                    onConfirmAdjust(physicalCount, finalReason)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Simpan Hasil Opname")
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
// DIALOG LEMBAR KERJA STOK OPNAME (WORKSHEET)
// -------------------------------------------------------------------------------------------------
@Composable
fun StockOpnameWorksheetDialog(
    storeName: String,
    recommendations: List<OpnameRecommendationItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val todayDateStr = remember {
        SimpleDateFormat("dd MMMM yyyy HH:mm", Locale("id", "ID")).format(Date())
    }

    // Generate formatted checklist text
    val worksheetText = remember(storeName, recommendations, todayDateStr) {
        val sb = StringBuilder()
        sb.appendLine("==========================================")
        sb.appendLine("   LEMBAR KERJA STOK OPNAME FISIK")
        sb.appendLine("   ${storeName.uppercase(Locale.ROOT)}")
        sb.appendLine("   Tanggal: $todayDateStr")
        sb.appendLine("==========================================")
        sb.appendLine("Petugas Pemeriksa: [ __________________ ]")
        sb.appendLine("Catatan Gudang/Rak: [ __________________ ]")
        sb.appendLine("------------------------------------------")
        sb.appendLine("DAFTAR REKOMENDASI BARANG AUDIT (${recommendations.size} ITEM):")
        sb.appendLine("")

        recommendations.forEachIndexed { index, item ->
            sb.appendLine("${index + 1}. ${item.product.name}")
            sb.appendLine("   Barcode/SKU : ${if (item.product.sku.isNotBlank()) item.product.sku else "-"}")
            sb.appendLine("   Kategori    : ${item.categoryName}")
            sb.appendLine("   Stok Sistem : ${item.product.stockQuantity} unit")
            sb.appendLine("   HITUNG FISIK: [ ______ ] unit")
            sb.appendLine("   Kondisi     : [  ] Baik   [  ] Rusak   [  ] Exp")
            sb.appendLine("   Catatan     : ________________________")
            sb.appendLine("------------------------------------------")
        }

        sb.appendLine("")
        sb.appendLine("Tanda Tangan Petugas:         Tanda Tangan Admin:")
        sb.appendLine("")
        sb.appendLine("( _________________ )       ( _________________ )")
        sb.appendLine("==========================================")
        sb.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Lembar Audit Stok Opname",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1D1B20)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Daftar audit ${recommendations.size} barang rekomendasi siap disalin atau dibagikan ke staf kasir untuk cek fisik rak:",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )

                Surface(
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0))
                ) {
                    Text(
                        text = worksheetText,
                        fontSize = 10.5.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = Color(0xFF212121),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Lembar Stok Opname", worksheetText))
                        Toast.makeText(context, "Lembar Opname disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Salin")
                }

                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Lembar Stok Opname - $storeName")
                            putExtra(Intent.EXTRA_TEXT, worksheetText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Lembar Stok Opname"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Bagikan")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

// -------------------------------------------------------------------------------------------------
// STAT MINI CARD COMPONENT (Clean Minimalist, No Icon)
// -------------------------------------------------------------------------------------------------
@Composable
fun StatMiniCard(
    title: String,
    value: String,
    containerColor: Color,
    titleColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF212121),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
