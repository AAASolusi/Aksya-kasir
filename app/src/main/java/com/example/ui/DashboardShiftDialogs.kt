package com.example.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CashierViewModel
import com.example.ShiftSoldProductItem
import com.example.ShiftSummaryData
import com.example.data.DailyShift
import com.example.formatRupiah
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardSurfaceTinted
import com.example.ui.theme.GlassDangerBg
import com.example.ui.theme.GlassDangerBorder
import com.example.ui.theme.GlassDangerContent
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.GlassPillSurface
import com.example.ui.theme.GlassSuccessBg
import com.example.ui.theme.GlassSuccessBorder
import com.example.ui.theme.GlassSuccessContent
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.NavBarActiveContent
import com.example.ui.theme.TealPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OpenDayDialog(
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()

    var startingCashText by remember { mutableStateOf("100000") }
    var openedByName by remember {
        mutableStateOf(loggedInUser?.username?.ifBlank { null } ?: storeConfig.ownerName.ifBlank { "Kasir 1" })
    }
    var notes by remember { mutableStateOf("") }
    val todayFormatted = remember {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(Date())
    }

    val quickAmounts = listOf(0.0, 50000.0, 100000.0, 200000.0, 500000.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF9FDFD),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FrostedIconBadge(
                    icon = Icons.Default.Storefront,
                    tint = TealPrimary,
                    containerColor = GlassPillSurface,
                    shape = CircleShape,
                    size = 42.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Buka Hari (Open Shift)", fontWeight = FontWeight.Black, fontSize = 17.sp, color = GlassTextPrimary)
                    Text(todayFormatted, fontSize = 12.sp, color = GlassTextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GlassSuccessBg),
                    border = BorderStroke(1.dp, GlassSuccessBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = GlassSuccessContent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Setiap hari wajib Buka Hari untuk memulai sesi transaksi baru dan mencatat modal awal kas.",
                            fontSize = 11.sp,
                            color = GlassSuccessContent
                        )
                    }
                }

                OutlinedTextField(
                    value = openedByName,
                    onValueChange = { openedByName = it },
                    label = { Text("Nama Petugas Kasir") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = TealPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = startingCashText,
                    onValueChange = { input -> startingCashText = input.filter { it.isDigit() } },
                    label = { Text("Modal Kas Awal di Laci (Wajib)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = TealPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                Text("Pilihan Cepat Modal Kas:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlassTextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickAmounts.forEach { amt ->
                        val isSelected = (startingCashText.toDoubleOrNull() ?: -1.0) == amt
                        FrostedCapsuleChip(
                            label = if (amt == 0.0) "Rp 0" else formatRupiah(amt),
                            selected = isSelected,
                            onClick = { startingCashText = amt.toLong().toString() }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Buka Kasir (Opsional)") },
                    placeholder = { Text("Misal: Pecahan uang kembalian Rp 5rb & Rp 2rb") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cash = startingCashText.toDoubleOrNull() ?: 0.0
                    viewModel.openDay(
                        startingCash = cash,
                        openedBy = openedByName.trim(),
                        notes = notes.trim(),
                        context = context
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka Hari", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Batal", color = GlassTextSecondary)
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun CloseDayDialog(
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isOverdue by viewModel.isOverdueClosePrompt.collectAsStateWithLifecycle()
    val shiftSummary by viewModel.currentShiftSummary.collectAsStateWithLifecycle()
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()

    val summary = shiftSummary ?: remember(storeConfig) {
        ShiftSummaryData(
            shiftDate = storeConfig.shiftStartDate,
            openTime = storeConfig.shiftStartTime,
            openedBy = storeConfig.shiftOpenedBy,
            startingCash = storeConfig.shiftStartingCash
        )
    }

    var actualCashText by remember(summary.expectedCash) {
        mutableStateOf(summary.expectedCash.toLong().toString())
    }
    var closedByName by remember {
        mutableStateOf(loggedInUser?.username?.ifBlank { null } ?: storeConfig.ownerName.ifBlank { "Kasir 1" })
    }
    var notes by remember { mutableStateOf("") }

    val actualCash = actualCashText.toDoubleOrNull() ?: 0.0
    val cashDifference = actualCash - summary.expectedCash

    val sdfDisplay = remember { SimpleDateFormat("EEEE, dd MMM yyyy HH:mm", Locale("id", "ID")) }
    val openTimeFormatted = remember(summary.openTime) {
        if (summary.openTime > 0L) sdfDisplay.format(Date(summary.openTime)) else "-"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF9FDFD),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FrostedIconBadge(
                    icon = if (isOverdue) Icons.Default.Warning else Icons.Default.PointOfSale,
                    tint = if (isOverdue) GlassDangerContent else TealPrimary,
                    containerColor = if (isOverdue) GlassDangerBg else GlassPillSurface,
                    borderColor = if (isOverdue) GlassDangerBorder else GlassBorderSubtle,
                    shape = CircleShape,
                    size = 42.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isOverdue) "Tutup Hari Kemarin" else "Tutup Hari & Settlement",
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = if (isOverdue) GlassDangerContent else GlassTextPrimary
                    )
                    Text("Rekonsiliasi transaksi tanggal buka hari", fontSize = 11.sp, color = GlassTextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isOverdue) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = GlassDangerBg),
                        border = BorderStroke(1.2.dp, GlassDangerBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "KASIR LUPA TUTUP HARI",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = GlassDangerContent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Shift dibuka pada $openTimeFormatted dan belum ditutup. Sesuai SOP toko, kasir wajib melakukan Tutup Hari / Collection sebelum bertransaksi hari ini.",
                                fontSize = 11.sp,
                                color = GlassDangerContent
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GlassBorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Waktu Buka Hari:", fontSize = 11.sp, color = GlassTextSecondary)
                            Text(openTimeFormatted, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Petugas Buka:", fontSize = 11.sp, color = GlassTextSecondary)
                            Text(summary.openedBy.ifBlank { "Kasir" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
                        }
                        HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Transaksi:", fontSize = 12.sp, color = GlassTextSecondary)
                            Text("${summary.totalTransactions} Tx (${summary.totalItemsSold} Barang)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Omzet Penjualan:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
                            Text(formatRupiah(summary.totalSales), fontSize = 13.sp, fontWeight = FontWeight.Black, color = TealPrimary)
                        }
                        HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• Penjualan Tunai (Cash):", fontSize = 11.sp, color = GlassTextSecondary)
                            Text(formatRupiah(summary.cashSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlassTextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• Pembayaran QRIS:", fontSize = 11.sp, color = GlassTextSecondary)
                            Text(formatRupiah(summary.qrisSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlassTextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• Transfer Bank:", fontSize = 11.sp, color = GlassTextSecondary)
                            Text(formatRupiah(summary.transferSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlassTextPrimary)
                        }
                        if (summary.debtSales > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Piutang / Bon:", fontSize = 11.sp, color = GlassTextSecondary)
                                Text(formatRupiah(summary.debtSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlassTextPrimary)
                            }
                        }
                        if (summary.totalExpenses > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Total Pengeluaran Kas:", fontSize = 11.sp, color = GlassDangerContent)
                                Text("-${formatRupiah(summary.totalExpenses)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlassDangerContent)
                            }
                        }
                        if (summary.soldProducts.isNotEmpty()) {
                            HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Detail Produk Terjual (${summary.soldProducts.size} item):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary
                            )
                            summary.soldProducts.forEach { prod ->
                                val nameWithVariant = if (prod.variantName.isNotBlank()) {
                                    "${prod.productName} (${prod.variantName})"
                                } else {
                                    prod.productName
                                }
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(nameWithVariant, fontSize = 11.sp, color = GlassTextPrimary, modifier = Modifier.weight(1f))
                                        Text(formatRupiah(prod.totalAmount), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlassTextPrimary)
                                    }
                                    Text("  ${prod.quantity} x ${formatRupiah(prod.price)}", fontSize = 10.sp, color = GlassTextSecondary)
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GlassCardSurfaceTinted),
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Modal Kas Awal:", fontSize = 11.sp, color = NavBarActiveContent)
                            Text(formatRupiah(summary.startingCash), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NavBarActiveContent)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kas Fisik Seharusnya:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavBarActiveContent)
                            Text(
                                formatRupiah(summary.expectedCash),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = NavBarActiveContent
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = closedByName,
                    onValueChange = { closedByName = it },
                    label = { Text("Petugas Kasir Tutup") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = TealPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = actualCashText,
                    onValueChange = { input -> actualCashText = input.filter { it.isDigit() } },
                    label = { Text("Uang Fisik Aktual di Laci (Dihitung)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = TealPrimary) },
                    trailingIcon = {
                        TextButton(onClick = { actualCashText = summary.expectedCash.toLong().toString() }) {
                            Text("Samakan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                val diffCardColor = when {
                    cashDifference == 0.0 -> GlassSuccessBg
                    cashDifference > 0.0 -> Color(0xFFEFF6FF)
                    else -> GlassDangerBg
                }
                val diffTextColor = when {
                    cashDifference == 0.0 -> GlassSuccessContent
                    cashDifference > 0.0 -> Color(0xFF1D4ED8)
                    else -> GlassDangerContent
                }
                val diffIcon = when {
                    cashDifference == 0.0 -> Icons.Default.CheckCircle
                    cashDifference > 0.0 -> Icons.Default.AddCircle
                    else -> Icons.Default.Error
                }
                val diffText = when {
                    cashDifference == 0.0 -> "Uang Kas Pas (Sesuai Rp 0)"
                    cashDifference > 0.0 -> "Uang Kas Lebih (+${formatRupiah(cashDifference)})"
                    else -> "Uang Kas Kurang (-${formatRupiah(-cashDifference)})"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = diffCardColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(diffIcon, contentDescription = null, tint = diffTextColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = diffText, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = diffTextColor)
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Penutupan / Collection") },
                    placeholder = { Text("Misal: Uang fisik disetor Rp 500rb, sisa untuk modal besok") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.closeDay(
                        actualCash = actualCash,
                        closedBy = closedByName.trim(),
                        notes = notes.trim(),
                        context = context
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    contentColor = Color.White
                ),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tutup & Cetak", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Tutup", color = GlassTextSecondary)
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun ShiftReceiptDialog(
    shift: DailyShift,
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val sdfDate = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    var soldItems by remember(shift.id, shift.openTime) {
        mutableStateOf<List<ShiftSoldProductItem>>(emptyList())
    }
    var isLoadingItems by remember(shift.id, shift.openTime) {
        mutableStateOf(true)
    }

    LaunchedEffect(shift.id, shift.openTime) {
        isLoadingItems = true
        soldItems = viewModel.getSoldItemsForShift(shift)
        isLoadingItems = false
    }

    Dialog(onDismissRequest = onDismiss) {
        FrostedGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            backgroundColor = Color(0xFAFFFFFF)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FBFB)),
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = storeConfig.storeName.ifBlank { "WARKOPEDIA" }.uppercase(),
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            color = GlassTextPrimary
                        )
                        if (storeConfig.storeAddress.isNotBlank()) {
                            Text(
                                text = storeConfig.storeAddress,
                                fontSize = 11.sp,
                                color = GlassTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "================================",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "STRUK TUTUP HARI / SETTLEMENT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TealPrimary
                        )
                        Text(
                            text = "REKAP TRANSAKSI HARIAN",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = GlassTextSecondary
                        )
                        Text(
                            text = "================================",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        ShiftReceiptLine(label = "Tgl Buka Hari", value = sdfDate.format(Date(shift.openTime)))
                        ShiftReceiptLine(label = "Tgl Tutup Hari", value = sdfDate.format(Date(shift.closeTime ?: System.currentTimeMillis())))
                        ShiftReceiptLine(label = "Kasir Buka", value = shift.openedBy)
                        if (!shift.closedBy.isNullOrBlank()) {
                            ShiftReceiptLine(label = "Kasir Tutup", value = shift.closedBy)
                        }

                        Text(
                            text = "--------------------------------",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )

                        ShiftReceiptLine(label = "Total Transaksi", value = "${shift.totalTransactions} Tx")
                        ShiftReceiptLine(label = "Total Qty Barang", value = "${shift.totalItemsSold} Pcs")
                        ShiftReceiptLine(label = "TOTAL OMZET", value = formatRupiah(shift.totalSales), isBold = true)

                        Text(
                            text = "--------------------------------",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )

                        ShiftReceiptLine(label = "Tunai (Cash)", value = formatRupiah(shift.cashSales))
                        ShiftReceiptLine(label = "QRIS", value = formatRupiah(shift.qrisSales))
                        ShiftReceiptLine(label = "Transfer Bank", value = formatRupiah(shift.transferSales))
                        if (shift.debtSales > 0.0) {
                            ShiftReceiptLine(label = "Piutang / Bon", value = formatRupiah(shift.debtSales))
                        }

                        Text(
                            text = "--------------------------------",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DETAIL PRODUK TERJUAL",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = TealPrimary
                            )
                            if (!isLoadingItems && soldItems.isNotEmpty()) {
                                Text(
                                    text = "${soldItems.size} Jenis",
                                    fontSize = 10.sp,
                                    color = GlassTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))

                        if (isLoadingItems) {
                            Text(
                                text = "Memuat rincian produk...",
                                fontSize = 11.sp,
                                color = GlassTextSecondary,
                                fontStyle = FontStyle.Italic
                            )
                        } else if (soldItems.isEmpty()) {
                            Text(
                                text = "(Tidak ada produk terjual)",
                                fontSize = 11.sp,
                                color = GlassTextSecondary,
                                fontStyle = FontStyle.Italic
                            )
                        } else {
                            soldItems.forEach { item ->
                                val nameWithVariant = if (item.variantName.isNotBlank()) {
                                    "${item.productName} (${item.variantName})"
                                } else {
                                    item.productName
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = nameWithVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = GlassTextPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "  ${item.quantity} x ${formatRupiah(item.price)}",
                                            fontSize = 10.sp,
                                            color = GlassTextSecondary
                                        )
                                        Text(
                                            text = formatRupiah(item.totalAmount),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GlassTextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "--------------------------------",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )

                        ShiftReceiptLine(label = "Modal Kas Awal", value = formatRupiah(shift.startingCash))
                        ShiftReceiptLine(label = "(+) Penjualan Tunai", value = formatRupiah(shift.cashSales))
                        if (shift.totalExpenses > 0.0) {
                            ShiftReceiptLine(label = "(-) Pengeluaran Kas", value = "-${formatRupiah(shift.totalExpenses)}")
                        }
                        ShiftReceiptLine(label = "Kas Seharusnya", value = formatRupiah(shift.expectedCash))
                        ShiftReceiptLine(label = "Kas Fisik Aktual", value = formatRupiah(shift.actualCash), isBold = true)

                        val diffLabel = when {
                            shift.cashDifference == 0.0 -> "PAS (Rp 0)"
                            shift.cashDifference > 0.0 -> "LEBIH (+${formatRupiah(shift.cashDifference)})"
                            else -> "KURANG (-${formatRupiah(-shift.cashDifference)})"
                        }
                        ShiftReceiptLine(label = "Selisih Kas", value = diffLabel, isBold = true)

                        if (shift.notes.isNotBlank()) {
                            Text(
                                text = "--------------------------------",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )
                            ShiftReceiptLine(label = "Catatan", value = shift.notes)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "================================",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "STATUS: SUDAH TUTUP HARI",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = GlassSuccessContent
                        )
                        Text(
                            text = "Dicetak: ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())}",
                            fontSize = 10.sp,
                            color = GlassTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.printShiftCloseReceipt(shift, context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak Struk Thermal Bluetooth", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        val shareText = buildString {
                            appendLine("=== STRUK TUTUP HARI / SETTLEMENT ===")
                            appendLine(storeConfig.storeName)
                            appendLine(storeConfig.storeAddress)
                            appendLine("Tgl Buka: ${sdfDate.format(Date(shift.openTime))}")
                            appendLine("Tgl Tutup: ${sdfDate.format(Date(shift.closeTime ?: System.currentTimeMillis()))}")
                            appendLine("Kasir: ${shift.openedBy} / ${shift.closedBy ?: '-'}")
                            appendLine("--------------------------------")
                            appendLine("Total Transaksi: ${shift.totalTransactions} Tx")
                            appendLine("Total Qty Barang: ${shift.totalItemsSold} Pcs")
                            appendLine("Total Omzet: ${formatRupiah(shift.totalSales)}")
                            appendLine("Tunai: ${formatRupiah(shift.cashSales)}")
                            appendLine("QRIS: ${formatRupiah(shift.qrisSales)}")
                            appendLine("Transfer: ${formatRupiah(shift.transferSales)}")
                            appendLine("--------------------------------")
                            appendLine("Modal Awal: ${formatRupiah(shift.startingCash)}")
                            appendLine("Kas Seharusnya: ${formatRupiah(shift.expectedCash)}")
                            appendLine("Kas Fisik: ${formatRupiah(shift.actualCash)}")
                            val diffStr = if (shift.cashDifference == 0.0) "PAS" else if (shift.cashDifference > 0) "+${formatRupiah(shift.cashDifference)}" else "-${formatRupiah(-shift.cashDifference)}"
                            appendLine("Selisih: $diffStr")
                            if (shift.notes.isNotBlank()) appendLine("Catatan: ${shift.notes}")
                            appendLine("=== SUDAH TUTUP HARI ===")
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Struk Tutup Hari"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GlassBorderSubtle)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = NavBarActiveContent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan Struk (WhatsApp / Teks)", color = NavBarActiveContent)
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold, color = GlassTextSecondary)
                }
            }
        }
    }
}

@Composable
fun ShiftReceiptLine(label: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = if (isBold) GlassTextPrimary else GlassTextSecondary,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = if (isBold) TealPrimary else GlassTextPrimary,
            fontWeight = if (isBold) FontWeight.Black else FontWeight.Medium
        )
    }
}
