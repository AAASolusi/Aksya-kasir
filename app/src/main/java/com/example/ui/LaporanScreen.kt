package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CashierViewModel
import com.example.exportReportToPdf
import com.example.formatDateTime
import com.example.formatRupiah
import com.example.ui.theme.GlassBorderSubtle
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
import com.example.ui.theme.NavBarPillBorder
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealTertiary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LaporanScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val allTxItems by viewModel.allTransactionItems.collectAsStateWithLifecycle()
    val isLoadingReports by viewModel.isLoadingReports.collectAsStateWithLifecycle()
    val allShifts by viewModel.allShifts.collectAsStateWithLifecycle()

    var selectedPeriod by remember { mutableStateOf(LaporanPeriod.HARI_INI) }

    val (periodStart, periodEnd) = remember(selectedPeriod) {
        val cal = Calendar.getInstance()
        when (selectedPeriod) {
            LaporanPeriod.HARI_INI -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val end = start + (24 * 60 * 60 * 1000L) - 1
                Pair(start, end)
            }
            LaporanPeriod.MINGGU_INI -> {
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val end = start + (7 * 24 * 60 * 60 * 1000L) - 1
                Pair(start, end)
            }
            LaporanPeriod.BULAN_INI -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val nextMonthCal = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.MONTH, 1)
                }
                val end = nextMonthCal.timeInMillis - 1
                Pair(start, end)
            }
        }
    }

    val periodTxs = remember(txs, periodStart, periodEnd) {
        txs.filter { it.timestamp in periodStart..periodEnd && (it.paymentStatus == "LUNAS" || it.paymentStatus == "DP") }
    }
    val periodSales = remember(periodTxs) { periodTxs.sumOf { it.totalAmount } }
    val periodTxCount = remember(periodTxs) { periodTxs.size }

    val (chartPoints, chartLabels) = remember(selectedPeriod, periodTxs, periodStart, periodEnd) {
        when (selectedPeriod) {
            LaporanPeriod.HARI_INI -> {
                val intervals = 4
                val duration = (periodEnd - periodStart + 1) / intervals
                val pts = mutableListOf<Double>()
                for (i in 0..intervals) {
                    val mTime = periodStart + (i * duration)
                    val sum = periodTxs.filter { it.timestamp <= mTime }.sumOf { it.totalAmount }
                    pts.add(sum)
                }
                Pair(pts, listOf("06:00", "12:00", "18:00", "24:00"))
            }
            LaporanPeriod.MINGGU_INI -> {
                val dayDuration = 24 * 60 * 60 * 1000L
                val pts = mutableListOf<Double>()
                for (i in 0..6) {
                    val dStart = periodStart + (i * dayDuration)
                    val dEnd = dStart + dayDuration - 1
                    val sum = periodTxs.filter { it.timestamp in dStart..dEnd }.sumOf { it.totalAmount }
                    pts.add(sum)
                }
                Pair(pts, listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"))
            }
            LaporanPeriod.BULAN_INI -> {
                val wDuration = (periodEnd - periodStart + 1) / 4
                val pts = mutableListOf<Double>()
                for (i in 0..3) {
                    val wStart = periodStart + (i * wDuration)
                    val wEnd = wStart + wDuration - 1
                    val sum = periodTxs.filter { it.timestamp in wStart..wEnd }.sumOf { it.totalAmount }
                    pts.add(sum)
                }
                Pair(pts, listOf("Mgg 1", "Mgg 2", "Mgg 3", "Mgg 4"))
            }
        }
    }

    val categorySalesList = remember(periodTxs, allTxItems, products, categories) {
        val validTxIds = periodTxs.map { it.id }.toSet()
        val periodItems = allTxItems.filter { it.transactionId in validTxIds }

        val prodCatMap = mutableMapOf<Int, String>()
        val catIdToName = categories.associate { it.id to it.name }
        products.forEach { p ->
            prodCatMap[p.id] = catIdToName[p.categoryId] ?: "Umum"
        }

        val catSalesMap = mutableMapOf<String, Double>()
        periodItems.forEach { item ->
            val catName = prodCatMap[item.productId]
                ?: products.find { it.name.equals(item.productName, ignoreCase = true) }?.let { catIdToName[it.categoryId] }
                ?: "Umum"
            catSalesMap[catName] = (catSalesMap[catName] ?: 0.0) + (item.quantity * item.price)
        }

        val baseCategories = if (categories.isNotEmpty()) {
            categories.map { it.name }
        } else {
            listOf("Minuman & Kopi", "Makanan", "Snack")
        }

        val allCategoryNames = (baseCategories + catSalesMap.keys).distinct()
        val totalCategoryAmount = catSalesMap.values.sum()

        val colorPalette = listOf(
            Color(0xFF007A7E),
            Color(0xFF004D40),
            Color(0xFF26A69A),
            Color(0xFF00897B),
            Color(0xFF4DB6AC),
            Color(0xFF80CBC4)
        )

        allCategoryNames.mapIndexed { index, name ->
            val sales = catSalesMap[name] ?: 0.0
            val pct = if (totalCategoryAmount > 0.0) {
                ((sales / totalCategoryAmount) * 100).roundToInt()
            } else 0
            CategorySalesPresentation(
                categoryName = name,
                totalAmount = sales,
                percentage = pct,
                barColor = colorPalette[index % colorPalette.size]
            )
        }.sortedByDescending { it.percentage }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            FrostedGlassTopBar(
                title = "Laporan Penjualan",
                subtitle = "Statistik, laba bersih & ekspor PDF",
                onBack = { viewModel.navigateBack() }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        if (isLoadingReports) {
            Box(modifier = Modifier.padding(innerPadding)) {
                ReportSummarySkeleton()
            }
        } else {
            var reportStartDateMillis by remember {
                mutableStateOf(ReportDateRangeHelper.normalizeStartOfDay(System.currentTimeMillis()))
            }
            var reportEndDateMillis by remember {
                mutableStateOf(ReportDateRangeHelper.normalizeStartOfDay(System.currentTimeMillis()))
            }
            var isCustomRangeSelected by remember { mutableStateOf(false) }
            var showRangePickerDialog by remember { mutableStateOf(false) }
            var showPdfMenu by remember { mutableStateOf(false) }
            var showAllReportActivities by remember { mutableStateOf(false) }

            val idLocale = Locale("id", "ID")
            val sdfReportDate = remember { SimpleDateFormat("dd/MM/yyyy", idLocale) }
            val sdfMonthYear = remember { SimpleDateFormat("MMM yyyy", idLocale) }

            val effectiveStartMillis = if (isCustomRangeSelected) reportStartDateMillis else periodStart
            val effectiveEndMillis = if (isCustomRangeSelected) reportEndDateMillis else periodEnd
            val rangeStartInclusive = remember(effectiveStartMillis) {
                ReportDateRangeHelper.normalizeStartOfDay(effectiveStartMillis)
            }
            val rangeEndInclusive = remember(effectiveEndMillis) {
                ReportDateRangeHelper.normalizeEndOfDayInclusive(effectiveEndMillis)
            }
            val selectedRangeDays = remember(rangeStartInclusive, rangeEndInclusive) {
                ReportDateRangeHelper.calculateInclusiveDays(rangeStartInclusive, rangeEndInclusive)
            }
            val isMultiDayRange = selectedRangeDays > 1

            val selectedRangeTxs = remember(txs, rangeStartInclusive, rangeEndInclusive) {
                txs.filter { it.timestamp in rangeStartInclusive..rangeEndInclusive }
            }
            val selectedRangeExpenses = remember(expenses, rangeStartInclusive, rangeEndInclusive) {
                expenses.filter { it.timestamp in rangeStartInclusive..rangeEndInclusive }
            }

            val rangeSales = remember(selectedRangeTxs) {
                selectedRangeTxs.filter { it.paymentStatus == "LUNAS" || it.paymentStatus == "DP" }.sumOf { it.totalAmount }
            }
            val rangeExpensesTotal = remember(selectedRangeExpenses) {
                selectedRangeExpenses.sumOf { it.amount }
            }
            val rangeNetProfit = rangeSales - rangeExpensesTotal

            if (showRangePickerDialog) {
                ReportDateRangePickerDialog(
                    initialStartMillis = reportStartDateMillis,
                    initialEndMillis = reportEndDateMillis,
                    onDismiss = { showRangePickerDialog = false },
                    onConfirm = { pickedStart, pickedEnd ->
                        val clamped = ReportDateRangeHelper.clampRangeToMaxDays(pickedStart, pickedEnd)
                        reportStartDateMillis = clamped.first
                        reportEndDateMillis = clamped.second
                        isCustomRangeSelected = true
                        showRangePickerDialog = false
                    }
                )
            }

            val reportDateLabel = if (isMultiDayRange) {
                "${sdfReportDate.format(Date(rangeStartInclusive))} - ${sdfReportDate.format(Date(rangeEndInclusive))}"
            } else {
                sdfReportDate.format(Date(rangeStartInclusive))
            }

            val sourceTxsForList = if (!showAllReportActivities) selectedRangeTxs else txs
            val sourceExpensesForList = if (!showAllReportActivities) selectedRangeExpenses else expenses
            val activities = (
                sourceTxsForList.map { ActivityItem(it.id, it.customerName, it.totalAmount, it.timestamp, true) } +
                    sourceExpensesForList.map { ActivityItem(it.description, "Toko", it.amount, it.timestamp, false) }
                ).sortedByDescending { it.timestamp }
            val closedShifts = remember(allShifts) { allShifts.filter { it.isClosed } }

            @Composable
            fun PeriodFilterRow(modifier: Modifier = Modifier) {
                Row(
                    modifier = modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        LaporanPeriod.HARI_INI to "Hari Ini",
                        LaporanPeriod.MINGGU_INI to "Minggu",
                        LaporanPeriod.BULAN_INI to "Bulan"
                    ).forEach { (period, label) ->
                        FrostedCapsuleChip(
                            label = label,
                            selected = !isCustomRangeSelected && selectedPeriod == period,
                            onClick = {
                                isCustomRangeSelected = false
                                selectedPeriod = period
                            },
                            testTag = "laporan_period_${period.name.lowercase()}"
                        )
                    }
                    FrostedCapsuleChip(
                        label = if (isCustomRangeSelected) "$selectedRangeDays Hr" else "Rentang",
                        selected = isCustomRangeSelected,
                        onClick = { showRangePickerDialog = true },
                        icon = Icons.Default.CalendarMonth,
                        testTag = "pilih_tanggal_laporan_button"
                    )
                }
            }

            @Composable
            fun ActionButtonsRow(equalWeight: Boolean, modifier: Modifier = Modifier) {
                Row(
                    modifier = modifier,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            viewModel.printDailyReport(context, rangeStartInclusive, rangeEndInclusive)
                        },
                        modifier = (if (equalWeight) Modifier.weight(1f) else Modifier)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cetak_laporan_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cetak",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }

                    Box(modifier = if (equalWeight) Modifier.weight(1f) else Modifier) {
                        OutlinedButton(
                            onClick = { showPdfMenu = true },
                            modifier = (if (equalWeight) Modifier.fillMaxWidth() else Modifier)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ekspor_pdf_laporan_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NavBarActiveContent),
                            border = BorderStroke(1.dp, NavBarPillBorder),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ekspor PDF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }

                        DropdownMenu(
                            expanded = showPdfMenu,
                            onDismissRequest = { showPdfMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isMultiDayRange) "PDF Rentang ($selectedRangeDays Hari)" else "PDF Harian",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                },
                                modifier = Modifier.testTag("pdf_harian_rentang_button"),
                                onClick = {
                                    showPdfMenu = false
                                    exportReportToPdf(
                                        context = context,
                                        isMonthly = false,
                                        transactions = selectedRangeTxs,
                                        expenses = selectedRangeExpenses,
                                        storeConfig = viewModel.storeConfig.value,
                                        startDateMillis = rangeStartInclusive,
                                        endDateMillis = rangeEndInclusive
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    val (mStart, _) = ReportDateRangeHelper.getFullMonthBounds(rangeStartInclusive)
                                    Text(
                                        text = "PDF Bulan (${sdfMonthYear.format(Date(mStart))})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                },
                                modifier = Modifier.testTag("pdf_bulanan_button"),
                                onClick = {
                                    showPdfMenu = false
                                    val (monthStart, monthEndInclusive) = ReportDateRangeHelper.getFullMonthBounds(rangeStartInclusive)
                                    val monthlyTxs = txs.filter { it.timestamp in monthStart..monthEndInclusive }
                                    val monthlyExpenses = expenses.filter { it.timestamp in monthStart..monthEndInclusive }
                                    exportReportToPdf(
                                        context = context,
                                        isMonthly = true,
                                        transactions = monthlyTxs,
                                        expenses = monthlyExpenses,
                                        storeConfig = viewModel.storeConfig.value,
                                        startDateMillis = monthStart,
                                        endDateMillis = monthEndInclusive
                                    )
                                }
                            )
                        }
                    }
                }
            }

            @Composable
            fun MetricCardsAndProfit() {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrostedGlassCard(
                        backgroundColor = GlassSuccessBg,
                        borderColorEnd = GlassSuccessBorder,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Pendapatan",
                                fontSize = 11.5.sp,
                                color = GlassTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatRupiah(rangeSales),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = GlassSuccessContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FrostedGlassCard(
                        backgroundColor = GlassDangerBg,
                        borderColorEnd = GlassDangerBorder,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Pengeluaran",
                                fontSize = 11.5.sp,
                                color = GlassTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatRupiah(rangeExpensesTotal),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = GlassDangerContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FrostedGlassCard(
                    tinted = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LABA BERSIH",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NavBarActiveContent,
                                letterSpacing = 1.sp
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.85f),
                                border = BorderStroke(0.6.dp, NavBarPillBorder)
                            ) {
                                Text(
                                    text = "${selectedRangeTxs.size} transaksi",
                                    fontSize = 10.sp,
                                    color = NavBarActiveContent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatRupiah(rangeNetProfit),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = if (rangeNetProfit >= 0) TealTertiary else GlassDangerContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = reportDateLabel,
                            fontSize = 11.sp,
                            color = GlassTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            @Composable
            fun ChartAndCategoriesSection(chartHeightDp: Int) {
                FrostedGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        FrostedSectionHeader(
                            title = "Grafik Penjualan",
                            subtitle = when {
                                isCustomRangeSelected -> "Periode $reportDateLabel"
                                selectedPeriod == LaporanPeriod.HARI_INI -> "Kumulatif hari ini"
                                selectedPeriod == LaporanPeriod.MINGGU_INI -> "Per hari minggu ini"
                                else -> "Per minggu bulan ini"
                            }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SalesLineChart(
                            points = chartPoints,
                            labels = chartLabels,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeightDp.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FrostedGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        FrostedSectionHeader(
                            title = "Penjualan per Kategori",
                            subtitle = "Kontribusi omzet per kelompok produk"
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (categorySalesList.isEmpty()) {
                            Text(
                                text = "Belum ada kategori yang terdaftar.",
                                fontSize = 12.sp,
                                color = GlassTextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            categorySalesList.forEach { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.categoryName} (${item.percentage}%)",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = GlassTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatRupiah(item.totalAmount),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = NavBarActiveContent
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape)
                                            .background(GlassPillSurface),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        val fraction = (item.percentage / 100f).coerceIn(0f, 1f)
                                        if (fraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(fraction)
                                                    .clip(CircleShape)
                                                    .background(item.barColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            @Composable
            fun ActivitiesAndShiftHistorySection() {
                FrostedSectionHeader(
                    title = if (!showAllReportActivities) "Aktivitas Periode" else "Semua Aktivitas Keuangan",
                    subtitle = if (!showAllReportActivities) reportDateLabel else "Seluruh catatan pemasukan & pengeluaran"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrostedCapsuleChip(
                        label = "Sesuai Periode (${selectedRangeTxs.size + selectedRangeExpenses.size})",
                        selected = !showAllReportActivities,
                        onClick = { showAllReportActivities = false },
                        testTag = "laporan_filter_periode_chip"
                    )
                    FrostedCapsuleChip(
                        label = "Semua (${txs.size + expenses.size})",
                        selected = showAllReportActivities,
                        onClick = { showAllReportActivities = true },
                        testTag = "laporan_filter_semua_chip"
                    )
                }

                if (activities.isEmpty()) {
                    FrostedGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada aktivitas pada periode ini.",
                                color = GlassTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activities.forEach { act ->
                            FrostedGlassCard(
                                shape = RoundedCornerShape(18.dp),
                                elevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        FrostedIconBadge(
                                            icon = if (act.isIncome) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                            tint = if (act.isIncome) GlassSuccessContent else GlassDangerContent,
                                            containerColor = if (act.isIncome) GlassSuccessBg else GlassDangerBg,
                                            size = 36.dp,
                                            iconSize = 18.dp,
                                            shape = CircleShape
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = act.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = GlassTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatDateTime(act.timestamp),
                                                fontSize = 10.sp,
                                                color = GlassTextSecondary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = (if (act.isIncome) "+" else "-") + formatRupiah(act.amount),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (act.isIncome) GlassSuccessContent else GlassDangerContent,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                FrostedSectionHeader(
                    title = "Riwayat Tutup Hari (${closedShifts.size})",
                    subtitle = "Arsip rekonsiliasi & settlement kasir"
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (closedShifts.isEmpty()) {
                    FrostedGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(18.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada riwayat sesi tutup hari tersimpan.",
                                color = GlassTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        closedShifts.take(15).forEach { shift ->
                            FrostedGlassCard(
                                shape = RoundedCornerShape(20.dp),
                                elevation = 5.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Shift ${shift.shiftDate}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = GlassTextPrimary
                                            )
                                            val openStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(shift.openTime))
                                            val closeStr = if (shift.closeTime != null) {
                                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(shift.closeTime))
                                            } else "-"
                                            Text(
                                                text = "Jam: $openStr - $closeStr • ${shift.openedBy}",
                                                fontSize = 11.sp,
                                                color = GlassTextSecondary
                                            )
                                        }
                                        val diffBadgeColor = when {
                                            shift.cashDifference == 0.0 -> GlassSuccessContent
                                            shift.cashDifference > 0.0 -> Color(0xFF1D4ED8)
                                            else -> GlassDangerContent
                                        }
                                        val diffBadgeText = when {
                                            shift.cashDifference == 0.0 -> "PAS"
                                            shift.cashDifference > 0.0 -> "LEBIH +${formatRupiah(shift.cashDifference)}"
                                            else -> "KURANG -${formatRupiah(-shift.cashDifference)}"
                                        }
                                        Surface(
                                            color = diffBadgeColor.copy(alpha = 0.12f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = diffBadgeText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = diffBadgeColor,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 8.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Omzet (${shift.totalTransactions} Tx):", fontSize = 11.sp, color = GlassTextSecondary)
                                        Text(formatRupiah(shift.totalSales), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Kas Fisik Dihitung:", fontSize = 11.sp, color = GlassTextSecondary)
                                        Text(formatRupiah(shift.actualCash), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GlassTextPrimary)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.currentViewingShift.value = shift
                                                viewModel.showShiftReceiptDialog.value = true
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp),
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, NavBarPillBorder),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp), tint = NavBarActiveContent)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Lihat Struk", fontSize = 11.sp, color = NavBarActiveContent)
                                        }

                                        Button(
                                            onClick = { viewModel.printShiftCloseReceipt(shift, context) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Cetak Struk", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

                if (isLandscape) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Unified Filter & Actions Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PeriodFilterRow(modifier = Modifier.weight(1f))
                            ActionButtonsRow(equalWeight = false)
                        }

                        // Two Independent Scrollable Analytics Columns
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                MetricCardsAndProfit()
                                Spacer(modifier = Modifier.height(14.dp))
                                ChartAndCategoriesSection(chartHeightDp = 165)
                                Spacer(
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .height(104.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                ActivitiesAndShiftHistorySection()
                                Spacer(
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .height(104.dp)
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        PeriodFilterRow(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        MetricCardsAndProfit()
                        Spacer(modifier = Modifier.height(10.dp))
                        ActionButtonsRow(equalWeight = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(14.dp))
                        ChartAndCategoriesSection(chartHeightDp = 190)
                        Spacer(modifier = Modifier.height(20.dp))
                        ActivitiesAndShiftHistorySection()
                        Spacer(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .height(116.dp)
                        )
                    }
                }
            }
        }
    }
}

data class ActivityItem(
    val title: String,
    val subtitle: String,
    val amount: Double,
    val timestamp: Long,
    val isIncome: Boolean
)

@Composable
fun LaporanSummaryRow(title: String, value: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            color = if (bold) GlassTextPrimary else GlassTextSecondary,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

enum class LaporanPeriod {
    HARI_INI,
    MINGGU_INI,
    BULAN_INI
}

data class CategorySalesPresentation(
    val categoryName: String,
    val totalAmount: Double,
    val percentage: Int,
    val barColor: Color
)

@Composable
fun SalesLineChart(
    points: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val width = size.width
            val height = size.height

            if (points.isEmpty()) return@Canvas

            val strokeWidth = 3.5.dp.toPx()
            val pointRadius = 5.dp.toPx()
            val pointBorderWidth = 2.dp.toPx()

            val maxVal = (points.maxOrNull() ?: 1.0).let { if (it <= 0.0) 1.0 else it }
            val minVal = 0.0

            val leftPadding = 12.dp.toPx()
            val rightPadding = 12.dp.toPx()
            val topPadding = 16.dp.toPx()
            val bottomPadding = 16.dp.toPx()

            val usableWidth = (width - leftPadding - rightPadding).coerceAtLeast(1f)
            val usableHeight = (height - topPadding - bottomPadding).coerceAtLeast(1f)

            val count = points.size
            val stepX = if (count > 1) usableWidth / (count - 1) else 0f

            val coords = points.mapIndexed { index, value ->
                val x = leftPadding + index * stepX
                val normalizedY = if (maxVal > minVal) {
                    ((value - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f)
                } else 0f
                val y = height - bottomPadding - (normalizedY * usableHeight)
                Offset(x, y)
            }

            val path = Path()
            coords.forEachIndexed { i, pt ->
                if (i == 0) {
                    path.moveTo(pt.x, pt.y)
                } else {
                    val prev = coords[i - 1]
                    val controlX1 = prev.x + (pt.x - prev.x) / 2f
                    val controlX2 = prev.x + (pt.x - prev.x) / 2f
                    path.cubicTo(controlX1, prev.y, controlX2, pt.y, pt.x, pt.y)
                }
            }

            val fillPath = Path().apply {
                addPath(path)
                lineTo(coords.last().x, height - bottomPadding)
                lineTo(coords.first().x, height - bottomPadding)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x38007A7E),
                        Color(0x16007A7E),
                        Color(0x02007A7E)
                    ),
                    startY = topPadding,
                    endY = height - bottomPadding
                )
            )

            drawPath(
                path = path,
                color = TealPrimary,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            coords.forEach { pt ->
                drawCircle(
                    color = TealTertiary,
                    radius = pointRadius,
                    center = pt,
                    style = Stroke(width = pointBorderWidth)
                )
                drawCircle(
                    color = Color.White,
                    radius = (pointRadius - (pointBorderWidth / 2)).coerceAtLeast(1f),
                    center = pt
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = GlassTextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
