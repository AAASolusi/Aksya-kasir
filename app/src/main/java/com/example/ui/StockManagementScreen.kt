package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.IncomingStockItem
import com.example.data.IncomingStockRequest
import com.example.data.Product
import com.example.data.ProductVariant
import com.example.formatDateTime
import com.example.formatRupiah
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockManagementScreen(viewModel: CashierViewModel) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val isAdmin = loggedInUser?.isAdmin == true

    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allVariants by viewModel.allVariants.collectAsStateWithLifecycle()
    val allIncomingRequests by viewModel.allIncomingRequests.collectAsStateWithLifecycle()
    val pendingIncomingRequests by viewModel.pendingIncomingRequests.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingIncomingCount.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isAdmin) "Monitoring & Verifikasi Stok" else "Kelola & Koreksi Stok Kasir",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isAdmin) "Akun Administrator • Hak Akses Verifikasi" else "Akun Kasir • Edit Stok & Apply ke Admin",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = { viewModel.navigateTo(com.example.Screen.AUDIT_LOG) }) {
                            Icon(
                                imageVector = Icons.Default.HistoryEdu,
                                contentDescription = "Log Audit Kasir",
                                tint = Color.White
                            )
                        }
                    }
                    Surface(
                        color = if (isAdmin) Color(0xFF004D40) else Color(0xFF0288D1),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = if (isAdmin) "ADMIN" else "KASIR",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF007A7E))
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Header Row
            if (isAdmin) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.White,
                    contentColor = Color(0xFF007A7E),
                    edgePadding = 8.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color(0xFF007A7E)
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Verifikasi",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                if (pendingCount > 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = Color(0xFFE65100),
                                        shape = CircleShape,
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = pendingCount.toString(),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                "Rekomendasi Opname",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                "Monitoring Stok",
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = {
                            Text(
                                "Riwayat",
                                fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            } else {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.White,
                    contentColor = Color(0xFF007A7E),
                    edgePadding = 8.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color(0xFF007A7E)
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Edit Stok Kelolaan",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Barang Masuk Supplier",
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Riwayat Pengajuan",
                                    fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                if (pendingCount > 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = Color(0xFFE65100),
                                        shape = CircleShape,
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = pendingCount.toString(),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Katalog Inventaris",
                                    fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    )
                }
            }

            // Tab Content
            if (isAdmin) {
                when (selectedTab) {
                    0 -> AdminStockVerificationTab(
                        viewModel = viewModel,
                        pendingRequests = pendingIncomingRequests
                    )
                    1 -> StockOpnameRecommendationTab(
                        viewModel = viewModel,
                        products = products,
                        categories = categories
                    )
                    2 -> StockMonitoringTab(
                        viewModel = viewModel,
                        products = products,
                        categories = categories,
                        isAdmin = true,
                        variants = allVariants
                    )
                    3 -> IncomingStockHistoryTab(
                        viewModel = viewModel,
                        requests = allIncomingRequests
                    )
                }
            } else {
                when (selectedTab) {
                    0 -> KasirManageStockPerProductTab(
                        viewModel = viewModel,
                        products = products,
                        categories = categories,
                        pendingRequests = pendingIncomingRequests,
                        onNavigateToHistory = {
                            selectedTab = 2 // Switch to history tab!
                        }
                    )
                    1 -> KasirInputStockTab(
                        viewModel = viewModel,
                        products = products,
                        onSubmitted = {
                            selectedTab = 2 // Switch to history tab after submission!
                        }
                    )
                    2 -> IncomingStockHistoryTab(
                        viewModel = viewModel,
                        requests = allIncomingRequests
                    )
                    3 -> StockMonitoringTab(
                        viewModel = viewModel,
                        products = products,
                        categories = categories,
                        isAdmin = false,
                        variants = allVariants
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TAB 0 (KASIR): INPUT STOK BARANG BARU DATANG
// -------------------------------------------------------------------------------------------------
@Composable
fun KasirInputStockTab(
    viewModel: CashierViewModel,
    products: List<Product>,
    onSubmitted: () -> Unit
) {
    val context = LocalContext.current
    var supplierNotes by remember { mutableStateOf("") }
    var draftItems by remember { mutableStateOf<List<CashierViewModel.IncomingDraftItem>>(emptyList()) }

    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var incomingQtyStr by remember { mutableStateOf("") }
    var showProductPicker by remember { mutableStateOf(false) }
    var showConfirmApplyDialog by remember { mutableStateOf(false) }

    val incomingQty = incomingQtyStr.toIntOrNull() ?: 0

    if (showConfirmApplyDialog) {
        val totalQty = draftItems.sumOf { it.incomingQuantity }
        AlertDialog(
            onDismissRequest = { showConfirmApplyDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = null,
                    tint = Color(0xFF007A7E),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Ajukan Stok Barang Baru ke Admin?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Total $totalQty unit dari ${draftItems.size} jenis produk akan diajukan ke akun Admin untuk diverifikasi.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                    if (supplierNotes.isNotBlank()) {
                        Text(
                            text = "Catatan: \"$supplierNotes\"",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF004D40)
                        )
                    }
                    Surface(
                        color = Color(0xFFE0F2F1),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Setelah Admin menyetujui, stok barang akan otomatis terakumulasi ke stok toko yang sudah ada.",
                            fontSize = 12.sp,
                            color = Color(0xFF004D40),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmApplyDialog = false
                        viewModel.submitIncomingStock(draftItems, supplierNotes) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            if (success) {
                                draftItems = emptyList()
                                supplierNotes = ""
                                onSubmitted()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Ya, Ajukan (Apply)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmApplyDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showProductPicker) {
        ProductSelectionDialog(
            products = products,
            onDismiss = { showProductPicker = false },
            onSelectProduct = { prod ->
                selectedProduct = prod
                showProductPicker = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        )
    ) {
        // Information Banner Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = Color(0xFF007A7E),
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "Alur Penerimaan Barang Masuk",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF004D40)
                        )
                        Text(
                            text = "Kasir input barang yang baru tiba dari supplier. Setelah klik 'Apply', pengajuan masuk ke akun Admin untuk diverifikasi & diakumulasikan ke stok toko.",
                            fontSize = 11.sp,
                            color = Color(0xFF004D40).copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Section: Info Supplier & Surat Jalan
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "1. Keterangan Pengiriman / Supplier",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF004D40)
                    )
                    OutlinedTextField(
                        value = supplierNotes,
                        onValueChange = { supplierNotes = it },
                        label = { Text("Nama Supplier / No. Surat Jalan / Catatan") },
                        placeholder = { Text("Contoh: Supplier PT Sumber Makmur, DO #1204") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Section: Input Item Baru Masuk
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Pilih Produk & Jumlah Stok Masuk",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF004D40)
                    )

                    // Product Selector Box
                    OutlinedCard(
                        onClick = { showProductPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedProduct?.name ?: "Ketuk untuk memilih barang dari katalog...",
                                    fontWeight = if (selectedProduct != null) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    color = if (selectedProduct != null) Color(0xFF1D1B20) else Color.Gray
                                )
                                if (selectedProduct != null) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "SKU: ${selectedProduct!!.sku} • Stok Saat Ini: ${selectedProduct!!.stockQuantity} unit",
                                        fontSize = 11.sp,
                                        color = Color(0xFF007A7E),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Pilih Produk",
                                tint = Color(0xFF007A7E)
                            )
                        }
                    }

                    // Qty Field
                    OutlinedTextField(
                        value = incomingQtyStr,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) incomingQtyStr = input
                        },
                        label = { Text("Jumlah Stok Baru Masuk (Unit)") },
                        placeholder = { Text("Contoh: 20") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Quick Qty Increments
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 10, 20, 50, 100).forEach { inc ->
                            OutlinedButton(
                                onClick = {
                                    val cur = incomingQtyStr.toIntOrNull() ?: 0
                                    incomingQtyStr = (cur + inc).toString()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                            ) {
                                Text("+$inc", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Calculation Preview
                    if (selectedProduct != null && incomingQty > 0) {
                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Estimasi Akumulasi:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF2E7D32)
                                )
                                Text(
                                    text = "${selectedProduct!!.stockQuantity} + $incomingQty = ${selectedProduct!!.stockQuantity + incomingQty} unit",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B5E20)
                                )
                            }
                        }
                    }

                    // Add to draft button
                    Button(
                        onClick = {
                            if (selectedProduct == null) {
                                Toast.makeText(context, "Pilih produk terlebih dahulu!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (incomingQty <= 0) {
                                Toast.makeText(context, "Jumlah stok masuk harus lebih dari 0!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val prod = selectedProduct!!
                            val existingIndex = draftItems.indexOfFirst { it.product.id == prod.id }
                            draftItems = if (existingIndex >= 0) {
                                draftItems.mapIndexed { idx, item ->
                                    if (idx == existingIndex) {
                                        item.copy(incomingQuantity = item.incomingQuantity + incomingQty)
                                    } else item
                                }
                            } else {
                                draftItems + CashierViewModel.IncomingDraftItem(prod, incomingQty)
                            }

                            Toast.makeText(context, "${prod.name} (+$incomingQty unit) ditambahkan ke daftar!", Toast.LENGTH_SHORT).show()
                            selectedProduct = null
                            incomingQtyStr = ""
                        },
                        enabled = selectedProduct != null && incomingQty > 0,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah ke Daftar Penerimaan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Section: Daftar Barang Masuk yang Siap Diajukan
        item {
            Text(
                text = "3. Daftar Barang Siap Diajukan (${draftItems.size} Jenis Produk)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF004D40),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (draftItems.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = Color.LightGray,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Daftar penerimaan barang masih kosong.",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = "Pilih produk dan masukkan jumlahnya di atas untuk memulai.",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        } else {
            items(draftItems) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "SKU: ${item.product.sku} • Stok Lama: ${item.product.stockQuantity} unit",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "+${item.incomingQuantity} Unit Baru  ➜  Total Nanti: ${item.product.stockQuantity + item.incomingQuantity} Unit",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                draftItems = draftItems.filterNot { it.product.id == item.product.id }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Hapus",
                                tint = Color(0xFFD32F2F),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Summary Card & Big Apply Button
            item {
                val totalQty = draftItems.sumOf { it.incomingQuantity }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF5F5)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Ragam Produk:", fontSize = 12.sp, color = Color(0xFF004D40))
                            Text("${draftItems.size} Jenis Barang", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF004D40))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Stok Baru Masuk:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF004D40))
                            Text("$totalQty UNIT", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFF007A7E))
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { showConfirmApplyDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                        ) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "APPLY / AJUKAN KE AKUN ADMIN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TAB 0 (ADMIN): VERIFIKASI STOK BARANG MASUK
// -------------------------------------------------------------------------------------------------
@Composable
fun AdminStockVerificationTab(
    viewModel: CashierViewModel,
    pendingRequests: List<IncomingStockRequest>
) {
    val context = LocalContext.current
    var selectedRequestForApprove by remember { mutableStateOf<IncomingStockRequest?>(null) }
    var selectedRequestForReject by remember { mutableStateOf<IncomingStockRequest?>(null) }
    var rejectReasonInput by remember { mutableStateOf("") }

    // Dialog Approval
    if (selectedRequestForApprove != null) {
        val req = selectedRequestForApprove!!
        val isAdjustment = req.batchNumber.startsWith("ADJ-") || req.notes.contains("KOREKSI STOK")
        val diffSign = if (req.totalQuantity > 0) "+${req.totalQuantity}" else "${req.totalQuantity}"
        AlertDialog(
            onDismissRequest = { selectedRequestForApprove = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (isAdjustment) "Setujui Koreksi Stok Produk?" else "Setujui & Akumulasikan Stok?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAdjustment)
                            "Apakah Anda memverifikasi penyesuaian stok fisik yang diajukan oleh kasir?"
                        else
                            "Apakah Anda memverifikasi bahwa barang fisik telah sesuai?",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                    Surface(
                        color = if (req.totalQuantity < 0) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (isAdjustment) "Pengajuan Koreksi: ${req.batchNumber}" else "Batch: ${req.batchNumber}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (req.totalQuantity < 0) Color(0xFFB71C1C) else Color(0xFF1B5E20)
                            )
                            Text(
                                text = if (isAdjustment)
                                    "Perubahan Stok: $diffSign unit (${req.totalItemsCount} produk)"
                                else
                                    "Total Tambahan: ${req.totalQuantity} unit (${req.totalItemsCount} jenis produk)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (req.totalQuantity < 0) Color(0xFFC62828) else Color(0xFF2E7D32)
                            )
                            if (req.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Catatan Kasir: \"${req.notes}\"",
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isAdjustment)
                                    "Stok produk di sistem akan langsung disesuaikan sebesar $diffSign unit dan status pengajuan menjadi APPROVED."
                                else
                                    "Stok produk di database akan otomatis terakumulasi bertambah ${req.totalQuantity} unit.",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (req.totalQuantity < 0) Color(0xFFB71C1C) else Color(0xFF1B5E20)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reqId = req.id
                        selectedRequestForApprove = null
                        viewModel.approveIncomingStock(reqId) { success, msg ->
                            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text(if (isAdjustment) "Setujui Koreksi Stok" else "Setujui (Akumulasi Stok)")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRequestForApprove = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Rejection
    if (selectedRequestForReject != null) {
        val req = selectedRequestForReject!!
        val isAdjustment = req.batchNumber.startsWith("ADJ-") || req.notes.contains("KOREKSI STOK")
        AlertDialog(
            onDismissRequest = {
                selectedRequestForReject = null
                rejectReasonInput = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (isAdjustment) "Tolak Pengajuan Koreksi Stok?" else "Tolak Pengajuan Stok?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pengajuan ${req.batchNumber} akan ditolak dan stok produk TIDAK AKAN berubah.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                    OutlinedTextField(
                        value = rejectReasonInput,
                        onValueChange = { rejectReasonInput = it },
                        label = { Text("Alasan Penolakan") },
                        placeholder = { Text("Contoh: Stok di gudang masih ada / hitung ulang fisik") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reqId = req.id
                        val reason = rejectReasonInput
                        selectedRequestForReject = null
                        rejectReasonInput = ""
                        viewModel.rejectIncomingStock(reqId, reason) { success, msg ->
                            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Tolak Pengajuan")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedRequestForReject = null
                    rejectReasonInput = ""
                }) {
                    Text("Batal")
                }
            }
        )
    }

    if (pendingRequests.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Semua Stok Terverifikasi",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF004D40)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tidak ada pengajuan barang baru masuk yang menunggu persetujuan Admin saat ini.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            )
        ) {
            item {
                Surface(
                    color = Color(0xFFFFF3E0),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFB74D))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Ada ${pendingRequests.size} pengajuan stok baru dari Kasir menunggu verifikasi & persetujuan Anda.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }

            items(pendingRequests, key = { it.id }) { req ->
                PendingVerificationCard(
                    request = req,
                    viewModel = viewModel,
                    onApprove = { selectedRequestForApprove = req },
                    onReject = { selectedRequestForReject = req }
                )
            }
        }
    }
}

@Composable
fun PendingVerificationCard(
    request: IncomingStockRequest,
    viewModel: CashierViewModel,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val itemsFlow = remember(request.id) { viewModel.getItemsForIncomingRequest(request.id) }
    val items by itemsFlow.collectAsStateWithLifecycle(emptyList())
    val products by viewModel.products.collectAsStateWithLifecycle()

    val isAdjustment = request.batchNumber.startsWith("ADJ-") || request.notes.contains("KOREKSI STOK")
    val diffSign = if (request.totalQuantity > 0) "+${request.totalQuantity}" else "${request.totalQuantity}"

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        border = BorderStroke(1.5.dp, if (isAdjustment) Color(0xFF007A7E).copy(alpha = 0.4f) else Color(0xFFFFA000).copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = request.batchNumber,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = Color(0xFF007A7E)
                    )
                    Text(
                        text = formatDateTime(request.submittedAt),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                Surface(
                    color = if (isAdjustment) Color(0xFFE0F2F1) else Color(0xFFFFF3E0),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (isAdjustment) Color(0xFF80CBC4) else Color(0xFFFFB74D))
                ) {
                    Text(
                        text = if (isAdjustment) "KOREKSI STOK KASIR" else "MENUNGGU VERIFIKASI",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isAdjustment) Color(0xFF007A7E) else Color(0xFFE65100),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Sender Info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color(0xFF007A7E),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Diajukan oleh: ${request.submittedByName} (${request.submittedByPhone})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (request.notes.isNotBlank()) {
                Surface(
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAdjustment) "Keterangan Kasir: \"${request.notes}\"" else "Supplier / Catatan: \"${request.notes}\"",
                        fontSize = 11.sp,
                        color = Color(0xFF424242),
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Total Badge Box
            Surface(
                color = if (isAdjustment && request.totalQuantity < 0) Color(0xFFFFEBEE) else Color(0xFFE0F2F1),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAdjustment) "PENGAJUAN PERUBAHAN STOK:" else "TOTAL BARANG BARU MASUK:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isAdjustment && request.totalQuantity < 0) Color(0xFFC62828) else Color(0xFF004D40)
                    )
                    Text(
                        text = "$diffSign UNIT (${request.totalItemsCount} ${if (isAdjustment) "PRODUK" else "JENIS"})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isAdjustment && request.totalQuantity < 0) Color(0xFFC62828) else Color(0xFF007A7E)
                    )
                }
            }

            // Items Breakdown & Stock Impact Analysis Table
            Text(
                text = "Analisa Perbandingan & Dampak Stok:",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color(0xFF007A7E)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { item ->
                    val liveProd = products.find { it.id == item.productId || (it.sku.isNotBlank() && it.sku == item.productSku) }
                    val currentLiveStock = liveProd?.stockQuantity ?: item.currentStockBefore
                    val stockBeforeInput = item.currentStockBefore
                    val incomingQty = item.incomingQuantity
                    val isReduction = incomingQty < 0
                    val diffSignItem = if (incomingQty > 0) "+$incomingQty" else "$incomingQty"
                    val finalAccumulatedStock = (currentLiveStock + incomingQty).coerceAtLeast(0)
                    val soldSinceInput = (stockBeforeInput - currentLiveStock).coerceAtLeast(0)
                    val percentIncrease = if (currentLiveStock > 0) ((incomingQty.toDouble() / currentLiveStock.toDouble()) * 100.0) else 100.0

                    Surface(
                        color = Color(0xFFF4FBFB),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFB2DFDB)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.productName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1D1B20)
                                )
                                Surface(
                                    color = when {
                                        isReduction -> Color(0xFFFFEBEE)
                                        currentLiveStock <= 0 -> Color(0xFFFFEBEE)
                                        currentLiveStock < 10 -> Color(0xFFFFF3E0)
                                        else -> Color(0xFFE8F5E9)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isReduction -> "⚠️ Pengurangan ($diffSignItem Unit)"
                                            currentLiveStock <= 0 -> "🔴 Pulihkan Stok Kosong"
                                            currentLiveStock < 10 -> "🟠 Isi Ulang Stok Menipis"
                                            else -> "🟢 Top-Up Stok Rutin"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isReduction -> Color(0xFFC62828)
                                            currentLiveStock <= 0 -> Color(0xFFC62828)
                                            currentLiveStock < 10 -> Color(0xFFE65100)
                                            else -> Color(0xFF2E7D32)
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = "SKU: ${item.productSku.ifBlank { "-" }}",
                                fontSize = 10.sp,
                                color = Color.Gray
                            )

                            HorizontalDivider(color = Color(0xFFE0F2F1))

                            // 4 Column Matrix Row: Stok Input -> Stok Live -> Pengajuan Baru -> Hasil Akhir
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text("Stok Awal Kasir", fontSize = 10.sp, color = Color.Gray)
                                    Text("$stockBeforeInput Unit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text("Stok Live Terkini", fontSize = 10.sp, color = Color.Gray)
                                    Text("$currentLiveStock Unit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                                    if (soldSinceInput > 0) {
                                        Text("(Terjual: -$soldSinceInput)", fontSize = 9.sp, color = Color(0xFFD32F2F))
                                    }
                                }
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(if (isReduction) "Koreksi" else "Pengajuan", fontSize = 10.sp, color = Color.Gray)
                                    Text("$diffSignItem Unit", fontSize = 11.sp, fontWeight = FontWeight.Black, color = if (isReduction) Color(0xFFC62828) else Color(0xFF2E7D32))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Proyeksi Akhir", fontSize = 10.sp, color = Color.Gray)
                                    Text("=$finalAccumulatedStock Unit", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF1B5E20))
                                }
                            }

                            // Kenaikan / Penurunan Ratio Banner
                            Surface(
                                color = if (isReduction) Color(0xFFFFEBEE) else Color(0xFFE0F2F1),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isReduction) "📉 Dampak Selisih Pengurangan:" else "📈 Kenaikan Stok pasca-Approval:",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isReduction) Color(0xFFB71C1C) else Color(0xFF004D40)
                                    )
                                    Text(
                                        text = if (isReduction)
                                            "$diffSignItem Unit"
                                        else
                                            "+${String.format(Locale.US, "%.1f", percentIncrease)}%",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isReduction) Color(0xFFC62828) else Color(0xFF007A7E)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                    border = BorderStroke(1.dp, Color(0xFF007A7E))
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tolak", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1.5f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isAdjustment) "Setujui Koreksi" else "Setujui (Akumulasi)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TAB RIWAYAT: RIWAYAT PENGAJUAN / VERIFIKASI STOK
// -------------------------------------------------------------------------------------------------
@Composable
fun IncomingStockHistoryTab(
    viewModel: CashierViewModel,
    requests: List<IncomingStockRequest>
) {
    if (requests.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Belum ada riwayat penerimaan barang masuk.",
                fontSize = 13.sp,
                color = Color.Gray
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            )
        ) {
            items(requests, key = { it.id }) { req ->
                IncomingStockHistoryCard(request = req, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun IncomingStockHistoryCard(
    request: IncomingStockRequest,
    viewModel: CashierViewModel
) {
    var expanded by remember { mutableStateOf(false) }
    val itemsFlow = remember(request.id) { viewModel.getItemsForIncomingRequest(request.id) }
    val items by itemsFlow.collectAsStateWithLifecycle(emptyList())

    val isAdjustment = request.batchNumber.startsWith("ADJ-") || request.notes.contains("KOREKSI STOK")
    val diffSign = if (request.totalQuantity > 0) "+${request.totalQuantity}" else "${request.totalQuantity}"

    val statusColor = when (request.status) {
        "APPROVED" -> Color(0xFF2E7D32)
        "REJECTED" -> Color(0xFFD32F2F)
        else -> Color(0xFFE65100)
    }

    val statusBg = when (request.status) {
        "APPROVED" -> Color(0xFFE8F5E9)
        "REJECTED" -> Color(0xFFFFEBEE)
        else -> Color(0xFFFFF3E0)
    }

    val statusLabel = when (request.status) {
        "APPROVED" -> if (isAdjustment) "KOREKSI DISETUJUI & DITERAPKAN" else "DISETUJUI & STOK DIAKUMULASI"
        "REJECTED" -> "DITOLAK ADMIN"
        else -> "MENUNGGU VERIFIKASI ADMIN"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = request.batchNumber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF007A7E)
                    )
                    Text(
                        text = formatDateTime(request.submittedAt),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Kasir: ${request.submittedByName} • Total $diffSign Unit (${request.totalItemsCount} ${if (isAdjustment) "Produk" else "Jenis Barang"})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            if (request.notes.isNotBlank()) {
                Text(
                    text = "Catatan: \"${request.notes}\"",
                    fontSize = 11.sp,
                    color = Color.DarkGray
                )
            }

            if (request.status == "APPROVED" && request.verifiedByName != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "✓ Disetujui oleh: ${request.verifiedByName} pada ${formatDateTime(request.verifiedAt ?: 0L)}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (request.status == "REJECTED") {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "✗ Ditolak: ${request.rejectionReason ?: "Alasan tidak disertakan"}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD32F2F),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (expanded) "Sembunyikan Rincian" else "Lihat Rincian Barang (${items.size})",
                        fontSize = 11.sp,
                        color = Color(0xFF007A7E),
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Color(0xFF007A7E),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items.forEach { item ->
                        val itemSign = if (item.incomingQuantity > 0) "+${item.incomingQuantity}" else "${item.incomingQuantity}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF9F9F9), RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.productName, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text("SKU: ${item.productSku}", fontSize = 10.sp, color = Color.Gray)
                            }
                            Text(
                                text = "$itemSign Unit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.incomingQuantity < 0) Color(0xFFC62828) else Color(0xFF007A7E)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TAB MONITORING STOK / KATALOG STOK (VIEW / MANAGE)
// -------------------------------------------------------------------------------------------------
@Composable
fun StockMonitoringTab(
    viewModel: CashierViewModel,
    products: List<Product>,
    categories: List<Category>,
    isAdmin: Boolean,
    variants: List<ProductVariant> = emptyList()
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var filterStockType by remember { mutableStateOf("ALL") } // ALL, LOW, OUT
    val productSalesStats by viewModel.productSalesStats.collectAsStateWithLifecycle()

    val lowStockCount = remember(products, variants) {
        products.count { prod ->
            val pVars = variants.filter { it.productId == prod.id }
            val effective = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
            effective in 1..5
        }
    }
    val outStockCount = remember(products, variants) {
        products.count { prod ->
            val pVars = variants.filter { it.productId == prod.id }
            val effective = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
            effective <= 0
        }
    }
    val totalPhysicalStock = remember(products, variants) {
        products.sumOf { prod ->
            val pVars = variants.filter { it.productId == prod.id }
            if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
        }
    }
    val totalAssetValue = remember(products, variants) {
        products.sumOf { prod ->
            val pVars = variants.filter { it.productId == prod.id }
            val effective = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
            prod.price * effective
        }
    }
    val context = LocalContext.current
    var selectedProductForAdjustment by remember { mutableStateOf<Product?>(null) }

    val filteredList = remember(products, variants, searchQuery, selectedCategoryId, filterStockType) {
        products.filter { prod ->
            val pVars = variants.filter { it.productId == prod.id }
            val effective = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
            val matchSearch = prod.name.contains(searchQuery, ignoreCase = true) || prod.sku.contains(searchQuery, ignoreCase = true)
            val matchCat = selectedCategoryId == null || prod.categoryId == selectedCategoryId
            val matchStock = when (filterStockType) {
                "LOW" -> effective in 1..5
                "OUT" -> effective <= 0
                else -> true
            }
            matchSearch && matchCat && matchStock
        }
    }

    selectedProductForAdjustment?.let { product ->
        val catName = categories.find { it.id == product.categoryId }?.name ?: "Umum"
        CashierProductStockAdjustmentDialog(
            product = product,
            categoryName = catName,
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
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        )
    ) {
        // Metric Overview
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF5F5)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Ringkasan Inventaris Toko",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF004D40)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Ragam SKU", fontSize = 11.sp, color = Color.Gray)
                            Text("${products.size} Produk", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF004D40))
                        }
                        Column {
                            Text("Total Fisik Stok", fontSize = 11.sp, color = Color.Gray)
                            Text("$totalPhysicalStock Unit", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Nilai Aset Stok", fontSize = 11.sp, color = Color.Gray)
                            Text(formatRupiah(totalAssetValue), fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFF004D40))
                        }
                    }
                    if (lowStockCount > 0 || outStockCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFB2DFDB))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (lowStockCount > 0) {
                                Surface(
                                    color = Color(0xFFFFF3E0),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { filterStockType = if (filterStockType == "LOW") "ALL" else "LOW" }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = Color(0xFFE65100),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$lowStockCount Menipis",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE65100)
                                        )
                                    }
                                }
                            }
                            if (outStockCount > 0) {
                                Surface(
                                    color = Color(0xFFFFEBEE),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { filterStockType = if (filterStockType == "OUT") "ALL" else "OUT" }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFC62828),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$outStockCount Habis",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFC62828)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notice for Kasir
        if (!isAdmin) {
            item {
                Surface(
                    color = Color(0xFFE0F2F1),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF80CBC4))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF007A7E),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Mode Kasir: Anda dapat mengecek stok dan menekan tombol 'Edit Stok' pada tiap produk untuk mengajukan koreksi fisik ke Admin.",
                            fontSize = 11.sp,
                            color = Color(0xFF004D40)
                        )
                    }
                }
            }
        }

        // Search & Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari produk") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Hapus pencarian", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                placeholder = { Text("Cari nama produk / SKU...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Single-tap Stock Status Filter Chips (accessible 48dp targets)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterOptions = listOf(
                    Triple("ALL", "Semua (${products.size})", Color(0xFF007A7E)),
                    Triple("LOW", "Tipis ≤5 ($lowStockCount)", Color(0xFFE65100)),
                    Triple("OUT", "Habis ($outStockCount)", Color(0xFFC62828))
                )
                filterOptions.forEach { (key, label, activeTint) ->
                    val isSelected = filterStockType == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { filterStockType = key },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = activeTint.copy(alpha = 0.14f),
                            selectedLabelColor = activeTint
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            selectedBorderColor = activeTint
                        )
                    )
                }
            }
        }

        // Products List
        if (filteredList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = Color(0xFF90A4AE),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Tidak ada produk yang cocok",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF37474F)
                        )
                        Text(
                            text = "Ubah kata kunci pencarian atau pilih filter status stok lainnya.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        if (searchQuery.isNotEmpty() || filterStockType != "ALL" || selectedCategoryId != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    filterStockType = "ALL"
                                    selectedCategoryId = null
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                                border = BorderStroke(1.dp, Color(0xFF007A7E))
                            ) {
                                Text("Reset Filter", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredList) { prod ->
                val categoryName = categories.find { it.id == prod.categoryId }?.name ?: "Tanpa Kategori"

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val soldQty = productSalesStats[prod.id] ?: 0
                            Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "SKU: ${prod.sku} • $categoryName • ${formatRupiah(prod.price)}",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Terjual: $soldQty unit",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF007A7E)
                            )
                        }

                        // Stock indicator badge
                        val prodVariants = variants.filter { it.productId == prod.id }
                        val effectiveStock = if (prodVariants.isNotEmpty()) prodVariants.sumOf { it.stockQuantity } else prod.stockQuantity
                        val stockColor = when {
                            effectiveStock <= 0 -> Color(0xFFD32F2F)
                            effectiveStock <= 5 -> Color(0xFFE65100)
                            else -> Color(0xFF2E7D32)
                        }
                        val stockBg = when {
                            effectiveStock <= 0 -> Color(0xFFFFEBEE)
                            effectiveStock <= 5 -> Color(0xFFFFF3E0)
                            else -> Color(0xFFE8F5E9)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = stockBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, stockColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = if (effectiveStock <= 0) "HABIS (0)" else if (prodVariants.isNotEmpty()) "$effectiveStock Unit (${prodVariants.size} Varian)" else "$effectiveStock Unit",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = stockColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (!isAdmin) {
                                OutlinedButton(
                                    onClick = { selectedProductForAdjustment = prod },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFFE0F2F1),
                                        contentColor = Color(0xFF007A7E)
                                    ),
                                    border = BorderStroke(1.dp, Color(0xFF007A7E)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Edit Stok", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// DIALOG PILIH PRODUK UNTUK INPUT BARANG MASUK
// -------------------------------------------------------------------------------------------------
@Composable
fun ProductSelectionDialog(
    products: List<Product>,
    onDismiss: () -> Unit,
    onSelectProduct: (Product) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(products, searchQuery) {
        if (searchQuery.isBlank()) products
        else products.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.sku.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Pilih Produk dari Katalog", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Cari produk...") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered) { prod ->
                        Surface(
                            onClick = { onSelectProduct(prod) },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF9F9F9),
                            border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "SKU: ${prod.sku} • ${formatRupiah(prod.price)}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                                Surface(
                                    color = Color(0xFFE0F2F1),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Stok: ${prod.stockQuantity}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF007A7E),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
