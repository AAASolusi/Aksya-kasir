package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CashierViewModel
import com.example.data.CashierAuditLog
import com.example.formatDateTime
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val isAdmin = loggedInUser?.isAdmin == true

    val allLogs by viewModel.allAuditLogs.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedRoleFilter by remember { mutableStateOf("ALL") } // "ALL", "KASIR", "ADMIN"
    var selectedCategoryFilter by remember { mutableStateOf("ALL") } // "ALL", "STOCK", "TRANSACTION", "PRODUCT", "EXPENSE", "SECURITY"
    var selectedDateFilter by remember { mutableStateOf("ALL") } // "ALL", "TODAY", "7DAYS", "MONTH"

    var selectedLogDetail by remember { mutableStateOf<CashierAuditLog?>(null) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    // Intercept standard back button
    BackHandler {
        viewModel.navigateBack()
    }

    // Filter computation
    val filteredLogs = remember(allLogs, searchQuery, selectedRoleFilter, selectedCategoryFilter, selectedDateFilter) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        val sevenDaysAgo = todayStart - (6L * 24 * 60 * 60 * 1000)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = cal.timeInMillis

        allLogs.filter { log ->
            // Role Filter
            val matchRole = when (selectedRoleFilter) {
                "KASIR" -> log.actorRole.equals("KASIR", ignoreCase = true)
                "ADMIN" -> log.actorRole.equals("ADMIN", ignoreCase = true)
                else -> true
            }

            // Category Filter
            val matchCategory = when (selectedCategoryFilter) {
                "STOCK" -> log.actionType.contains("STOCK", ignoreCase = true)
                "TRANSACTION" -> log.actionType.equals("TRANSACTION", ignoreCase = true)
                "PRODUCT" -> log.actionType.startsWith("PRODUCT", ignoreCase = true)
                "EXPENSE" -> log.actionType.startsWith("EXPENSE", ignoreCase = true)
                "SECURITY" -> log.actionType.contains("PIN", ignoreCase = true) || log.actionType.contains("AUDIT", ignoreCase = true)
                else -> true
            }

            // Date Filter
            val matchDate = when (selectedDateFilter) {
                "TODAY" -> log.timestamp >= todayStart
                "7DAYS" -> log.timestamp >= sevenDaysAgo
                "MONTH" -> log.timestamp >= monthStart
                else -> true
            }

            // Search Query
            val q = searchQuery.trim().lowercase()
            val matchSearch = if (q.isBlank()) true else {
                log.actorName.lowercase().contains(q) ||
                log.targetItem.lowercase().contains(q) ||
                log.description.lowercase().contains(q) ||
                log.extraNotes.lowercase().contains(q) ||
                log.actionType.lowercase().contains(q)
            }

            matchRole && matchCategory && matchDate && matchSearch
        }
    }

    // KPI Metrics calculation
    val todayStartMillis = remember {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        c.timeInMillis
    }
    val todayLogsCount = remember(allLogs) { allLogs.count { it.timestamp >= todayStartMillis } }
    val stockLogsCount = remember(allLogs) { allLogs.count { it.actionType.contains("STOCK", ignoreCase = true) } }
    val txLogsCount = remember(allLogs) { allLogs.count { it.actionType.equals("TRANSACTION", ignoreCase = true) } }

    Scaffold(
        containerColor = Color(0xFFF7FAFA),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Log Aktivitas (Kasir & Admin)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFF004D40)
                        )
                        Text(
                            text = "Rekam jejak aktivitas kasir & admin dengan tanggal, jam, dan rincian aksi",
                            fontSize = 11.sp,
                            color = Color(0xFF007A7E)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF004D40)
                        )
                    }
                },
                actions = {
                    if (isAdmin && allLogs.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirmDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Bersihkan Log",
                                tint = Color(0xFFB3261E)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // KPI Summary Row (Clean, No-Icon)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    AuditMetricCard(
                        title = "Total Log",
                        count = allLogs.size.toString(),
                        subtitle = "Semua catatan",
                        containerColor = Color(0xFFEDE7F6),
                        contentColor = Color(0xFF512DA8)
                    )
                }
                item {
                    AuditMetricCard(
                        title = "Hari Ini",
                        count = todayLogsCount.toString(),
                        subtitle = "Aktivitas harian",
                        containerColor = Color(0xFFE0F2F1),
                        contentColor = Color(0xFF007A7E)
                    )
                }
                item {
                    AuditMetricCard(
                        title = "Mutasi Stok",
                        count = stockLogsCount.toString(),
                        subtitle = "Pengajuan & Update",
                        containerColor = Color(0xFFE8F5E9),
                        contentColor = Color(0xFF2E7D32)
                    )
                }
                item {
                    AuditMetricCard(
                        title = "Transaksi",
                        count = txLogsCount.toString(),
                        subtitle = "Penjualan kasir",
                        containerColor = Color(0xFFE1F5FE),
                        contentColor = Color(0xFF0288D1)
                    )
                }
            }

            // Search Bar & Filter Header
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search text field
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Cari kasir, nama barang, nota, aksi...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color(0xFFF9F9F9),
                            focusedContainerColor = Color.White,
                            unfocusedBorderColor = Color(0xFFE0E0E0),
                            focusedBorderColor = Color(0xFF007A7E)
                        )
                    )

                    // Role Filter Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Role:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        AuditFilterChip(
                            label = "Semua",
                            selected = selectedRoleFilter == "ALL",
                            onClick = { selectedRoleFilter = "ALL" }
                        )
                        AuditFilterChip(
                            label = "Kasir",
                            selected = selectedRoleFilter == "KASIR",
                            onClick = { selectedRoleFilter = "KASIR" }
                        )
                        AuditFilterChip(
                            label = "Admin",
                            selected = selectedRoleFilter == "ADMIN",
                            onClick = { selectedRoleFilter = "ADMIN" }
                        )
                    }

                    // Category Filter Scroll (Clean text without emojis)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text("Kategori:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        }
                        item {
                            AuditFilterChip(
                                label = "Semua",
                                selected = selectedCategoryFilter == "ALL",
                                onClick = { selectedCategoryFilter = "ALL" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Mutasi Stok",
                                selected = selectedCategoryFilter == "STOCK",
                                onClick = { selectedCategoryFilter = "STOCK" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Transaksi",
                                selected = selectedCategoryFilter == "TRANSACTION",
                                onClick = { selectedCategoryFilter = "TRANSACTION" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Katalog Produk",
                                selected = selectedCategoryFilter == "PRODUCT",
                                onClick = { selectedCategoryFilter = "PRODUCT" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Pengeluaran",
                                selected = selectedCategoryFilter == "EXPENSE",
                                onClick = { selectedCategoryFilter = "EXPENSE" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Keamanan",
                                selected = selectedCategoryFilter == "SECURITY",
                                onClick = { selectedCategoryFilter = "SECURITY" }
                            )
                        }
                    }

                    // Date Filter Row
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text("Waktu:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        }
                        item {
                            AuditFilterChip(
                                label = "Semua Waktu",
                                selected = selectedDateFilter == "ALL",
                                onClick = { selectedDateFilter = "ALL" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Hari Ini",
                                selected = selectedDateFilter == "TODAY",
                                onClick = { selectedDateFilter = "TODAY" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "7 Hari Terakhir",
                                selected = selectedDateFilter == "7DAYS",
                                onClick = { selectedDateFilter = "7DAYS" }
                            )
                        }
                        item {
                            AuditFilterChip(
                                label = "Bulan Ini",
                                selected = selectedDateFilter == "MONTH",
                                onClick = { selectedDateFilter = "MONTH" }
                            )
                        }
                    }
                }
            }

            // Results count label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menampilkan ${filteredLogs.size} dari ${allLogs.size} log aktivitas",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF004D40)
                )

                if (searchQuery.isNotEmpty() || selectedRoleFilter != "ALL" || selectedCategoryFilter != "ALL" || selectedDateFilter != "ALL") {
                    TextButton(
                        onClick = {
                            searchQuery = ""
                            selectedRoleFilter = "ALL"
                            selectedCategoryFilter = "ALL"
                            selectedDateFilter = "ALL"
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Reset Filter", fontSize = 11.sp, color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Log Items List
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE0E0E0))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (allLogs.isEmpty()) "Belum Ada Catatan Aktivitas" else "Tidak Ada Log yang Cocok",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFF1D1B20)
                            )
                            Text(
                                text = if (allLogs.isEmpty()) "Setiap perubahan stok, transaksi kasir, dan penyesuaian data toko akan tercatat otomatis di sini." else "Coba sesuaikan kata kunci pencarian atau pilihan filter di atas.",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
                ) {
                    items(filteredLogs, key = { it.id }) { log ->
                        AuditLogCard(
                            log = log,
                            onClick = { selectedLogDetail = log }
                        )
                    }
                }
            }
        }
    }

    // Modal Dialog Detail Log (Clean Layout)
    if (selectedLogDetail != null) {
        val log = selectedLogDetail!!
        val style = getActionStyle(log.actionType)
        AlertDialog(
            onDismissRequest = { selectedLogDetail = null },
            title = {
                Column {
                    Surface(
                        color = style.bgColor,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, style.borderColor)
                    ) {
                        Text(
                            text = style.label.uppercase(Locale.ROOT),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.textColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Rincian Log #${log.id}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF1D1B20)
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
                    DetailRow(label = "Tanggal Kejadian", value = formatLogDate(log.timestamp))
                    DetailRow(label = "Jam Kejadian", value = "${formatLogTime(log.timestamp)} WIB")
                    DetailRow(label = "Pelaku Aksi", value = "${log.actorName} (Peran: ${log.actorRole.uppercase()})")
                    if (log.actorPhone.isNotBlank()) {
                        DetailRow(label = "No. HP / Akun", value = log.actorPhone)
                    }
                    DetailRow(label = "Jenis Aktivitas", value = style.label)
                    DetailRow(label = "Target / Objek", value = log.targetItem)
                    DetailRow(label = "Aktivitas yang Dilakukan", value = log.description)

                    if (log.previousValue.isNotBlank()) {
                        DetailRow(label = "Nilai Sebelum", value = log.previousValue)
                    }
                    if (log.newValue.isNotBlank()) {
                        DetailRow(label = "Nilai Sesudah", value = log.newValue)
                    }
                    if (log.extraNotes.isNotBlank()) {
                        Surface(
                            color = Color(0xFFFFF8E1),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFE082)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Catatan Tambahan:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                                Text(log.extraNotes, fontSize = 12.sp, color = Color(0xFF5D4037))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedLogDetail = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Tutup")
                }
            }
        )
    }

    // Modal Dialog Konfirmasi Bersihkan Seluruh Log
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Hapus Semua Log Audit?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Tindakan ini akan menghapus seluruh catatan riwayat audit kasir di perangkat ini. Tindakan ini tidak dapat dibatalkan.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        viewModel.clearAllAuditLogs { success ->
                            if (success) {
                                Toast.makeText(context.applicationContext, "Riwayat audit log telah dibersihkan.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Ya, Bersihkan Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 11.sp, color = Color.Gray)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1D1B20))
    }
}

// Clean Minimal Metric Card (No Icon)
@Composable
fun AuditMetricCard(
    title: String,
    count: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color
) {
    Card(
        modifier = Modifier
            .width(130.dp)
            .height(82.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = contentColor)
            Text(
                text = count,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = contentColor
            )
            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuditFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) Color(0xFF007A7E) else Color(0xFFF2F4F4),
        border = if (selected) null else BorderStroke(0.5.dp, Color(0xFFCFD8DC))
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color.White else Color(0xFF37474F),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

// Clean, High-Readability Audit Log Card (No Icon Clutter)
@Composable
fun AuditLogCard(
    log: CashierAuditLog,
    onClick: () -> Unit
) {
    val style = getActionStyle(log.actionType)
    val isKasir = log.actorRole.equals("KASIR", ignoreCase = true)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        border = BorderStroke(1.dp, Color(0xFFE8ECEC))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Baris: Action Tag (Aktivitas) + Role Tag (Kasir / Admin)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Action Tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = style.bgColor,
                    border = BorderStroke(0.8.dp, style.borderColor)
                ) {
                    Text(
                        text = style.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.textColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // Actor Role Tag (Kasir atau Admin)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isKasir) Color(0xFFE0F2F1) else Color(0xFFEDE7F6),
                    border = BorderStroke(0.8.dp, if (isKasir) Color(0xFF80CBC4) else Color(0xFFB39DDB))
                ) {
                    Text(
                        text = if (isKasir) "KASIR: ${log.actorName}" else "ADMIN: ${log.actorName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isKasir) Color(0xFF007A7E) else Color(0xFF512DA8),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Baris Tanggal & Jam Kejadian
            Surface(
                color = Color(0xFFF7FAFA),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.6.dp, Color(0xFFE0E0E0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(13.dp))
                        Text(
                            text = "Tgl: ${formatLogDate(log.timestamp)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF37474F)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(imageVector = Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(13.dp))
                        Text(
                            text = "Jam: ${formatLogTime(log.timestamp)} WIB",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF007A7E)
                        )
                    }
                }
            }

            // Target Item & Description
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = log.targetItem,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = Color(0xFF1D1B20),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = log.description,
                    fontSize = 12.sp,
                    color = Color(0xFF424242),
                    lineHeight = 16.sp
                )
            }

            // Perbandingan Nilai Sebelum & Sesudah jika ada
            if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (log.previousValue.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFF5F5F5),
                            border = BorderStroke(0.5.dp, Color(0xFFE0E0E0)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Sebelum: ${log.previousValue}",
                                fontSize = 10.5.sp,
                                color = Color(0xFF616161),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (log.newValue.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFE0F2F1),
                            border = BorderStroke(0.5.dp, Color(0xFF80CBC4)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Sesudah: ${log.newValue}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF007A7E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Extra notes snippet if present (clean border callout)
            if (log.extraNotes.isNotBlank()) {
                Surface(
                    color = Color(0xFFFAF8F5),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.5.dp, Color(0xFFE8E0D5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Catatan: ${log.extraNotes}",
                        fontSize = 11.sp,
                        color = Color(0xFF6D4C41),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

data class ActionStyle(
    val label: String,
    val textColor: Color,
    val bgColor: Color,
    val borderColor: Color
)

fun getActionStyle(actionType: String): ActionStyle {
    return when {
        actionType.equals("STOCK_OPNAME", ignoreCase = true) -> ActionStyle(
            label = "Stok Opname",
            textColor = Color(0xFF007A7E),
            bgColor = Color(0xFFE0F2F1),
            borderColor = Color(0xFF80CBC4)
        )
        actionType.equals("STOCK_REQUEST", ignoreCase = true) -> ActionStyle(
            label = "Pengajuan Stok",
            textColor = Color(0xFFE65100),
            bgColor = Color(0xFFFFF3E0),
            borderColor = Color(0xFFFFB74D)
        )
        actionType.equals("STOCK_APPROVE", ignoreCase = true) -> ActionStyle(
            label = "Stok Disetujui",
            textColor = Color(0xFF2E7D32),
            bgColor = Color(0xFFE8F5E9),
            borderColor = Color(0xFF81C784)
        )
        actionType.equals("STOCK_REJECT", ignoreCase = true) -> ActionStyle(
            label = "Stok Ditolak",
            textColor = Color(0xFFC62828),
            bgColor = Color(0xFFFFEBEE),
            borderColor = Color(0xFFEF5350)
        )
        actionType.equals("STOCK_EDIT", ignoreCase = true) || actionType.equals("STOCK_ADD", ignoreCase = true) -> ActionStyle(
            label = "Mutasi Stok",
            textColor = Color(0xFF00838F),
            bgColor = Color(0xFFE0F7FA),
            borderColor = Color(0xFF4DD0E1)
        )
        actionType.equals("TRANSACTION", ignoreCase = true) -> ActionStyle(
            label = "Transaksi Kasir",
            textColor = Color(0xFF007A7E),
            bgColor = Color(0xFFE0F2F1),
            borderColor = Color(0xFF80CBC4)
        )
        actionType.equals("PRODUCT_ADD", ignoreCase = true) -> ActionStyle(
            label = "Tambah Produk",
            textColor = Color(0xFF1565C0),
            bgColor = Color(0xFFE3F2FD),
            borderColor = Color(0xFF90CAF9)
        )
        actionType.equals("PRODUCT_EDIT", ignoreCase = true) -> ActionStyle(
            label = "Ubah Produk",
            textColor = Color(0xFF6A1B9A),
            bgColor = Color(0xFFF3E5F5),
            borderColor = Color(0xFFCE93D8)
        )
        actionType.equals("PRODUCT_DELETE", ignoreCase = true) -> ActionStyle(
            label = "Hapus Produk",
            textColor = Color(0xFFD84315),
            bgColor = Color(0xFFFBE9E7),
            borderColor = Color(0xFFFFAB91)
        )
        actionType.equals("EXPENSE", ignoreCase = true) -> ActionStyle(
            label = "Pengeluaran",
            textColor = Color(0xFFF57F17),
            bgColor = Color(0xFFFFFDE7),
            borderColor = Color(0xFFFFF59D)
        )
        actionType.equals("PIN_CHANGE", ignoreCase = true) -> ActionStyle(
            label = "Ubah PIN",
            textColor = Color(0xFF512DA8),
            bgColor = Color(0xFFEDE7F6),
            borderColor = Color(0xFFB39DDB)
        )
        actionType.equals("AUDIT_CLEARED", ignoreCase = true) -> ActionStyle(
            label = "Bersihkan Log",
            textColor = Color(0xFFB3261E),
            bgColor = Color(0xFFFFEBEE),
            borderColor = Color(0xFFEF5350)
        )
        else -> ActionStyle(
            label = "Aktivitas",
            textColor = Color(0xFF455A64),
            bgColor = Color(0xFFECEFF1),
            borderColor = Color(0xFFB0BEC5)
        )
    }
}

fun formatLogDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}

fun formatLogTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}

fun formatTimeSimple(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
