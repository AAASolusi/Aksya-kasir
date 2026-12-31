package com.example.ui

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.data.Expense
import com.example.data.StoreConfig
import com.example.data.Transaction
import com.example.formatRupiah
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyReportRecapRow(
    val dayStartMillis: Long,
    val dateLabel: String,
    val txCount: Int,
    val lunasSales: Double,
    val expenseTotal: Double,
    val netProfit: Double
)

object ReportDateRangeHelper {
    const val MAX_RANGE_DAYS = 90

    fun normalizeStartOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun normalizeEndOfDayInclusive(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = normalizeStartOfDay(millis)
            add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis - 1L
    }

    fun getFullMonthBounds(anchorDateMillis: Long): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = anchorDateMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = startCal.timeInMillis
        val lastDay = startCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            set(Calendar.DAY_OF_MONTH, lastDay)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return Pair(startMillis, endCal.timeInMillis)
    }

    fun calculateInclusiveDays(startMillis: Long, endMillis: Long): Int {
        val startCal = Calendar.getInstance().apply { timeInMillis = normalizeStartOfDay(startMillis) }
        val endCal = Calendar.getInstance().apply { timeInMillis = normalizeStartOfDay(endMillis) }
        if (endCal.before(startCal)) return 0
        var count = 0
        val iter = startCal.clone() as Calendar
        while (!iter.after(endCal) && count <= 400) {
            count++
            iter.add(Calendar.DAY_OF_MONTH, 1)
        }
        return count
    }

    fun clampRangeToMaxDays(startMillis: Long, endMillis: Long, maxDays: Int = MAX_RANGE_DAYS): Pair<Long, Long> {
        val normStart = normalizeStartOfDay(startMillis)
        val normEnd = normalizeStartOfDay(endMillis)
        if (normEnd < normStart) {
            return Pair(normStart, normStart)
        }
        val maxEndCal = Calendar.getInstance().apply {
            timeInMillis = normStart
            add(Calendar.DAY_OF_MONTH, maxDays - 1)
        }
        val clampedEnd = minOf(normEnd, maxEndCal.timeInMillis)
        return Pair(normStart, clampedEnd)
    }

    fun buildDailyRecapRows(
        startDateMillis: Long,
        endDateMillis: Long,
        transactions: List<Transaction>,
        expenses: List<Expense>,
        locale: Locale = Locale("id", "ID")
    ): List<DailyReportRecapRow> {
        val normStart = normalizeStartOfDay(startDateMillis)
        val normEnd = normalizeStartOfDay(endDateMillis)
        if (normEnd < normStart) return emptyList()

        val rows = mutableListOf<DailyReportRecapRow>()
        val iter = Calendar.getInstance().apply { timeInMillis = normStart }
        val endCal = Calendar.getInstance().apply { timeInMillis = normEnd }
        val sdf = SimpleDateFormat("dd/MM/yyyy (EEE)", locale)

        var safety = 0
        while (!iter.after(endCal) && safety < 370) {
            val dayStart = iter.timeInMillis
            val nextDayCal = (iter.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, 1)
            }
            val dayEndExclusive = nextDayCal.timeInMillis

            val dayTxs = transactions.filter { it.timestamp in dayStart until dayEndExclusive }
            val lunasTxs = dayTxs.filter { it.paymentStatus == "LUNAS" }
            val lunasSum = lunasTxs.sumOf { it.totalAmount }
            val dayExpSum = expenses.filter { it.timestamp in dayStart until dayEndExclusive }.sumOf { it.amount }

            rows.add(
                DailyReportRecapRow(
                    dayStartMillis = dayStart,
                    dateLabel = sdf.format(Date(dayStart)),
                    txCount = dayTxs.size,
                    lunasSales = lunasSum,
                    expenseTotal = dayExpSum,
                    netProfit = lunasSum - dayExpSum
                )
            )
            iter.add(Calendar.DAY_OF_MONTH, 1)
            safety++
        }
        return rows
    }

    fun estimatePdfPageCount(isMonthly: Boolean, dailyRowCount: Int, activityCount: Int): Int {
        val bottomLimit = 790f
        var pageCount = 1
        var y = 38f + 16f + 13f + 16f + 14f + 13f + 14f + 92f // header + summary box

        if (isMonthly || dailyRowCount > 1) {
            y += 8f + 24f // recap title + table header
            repeat(dailyRowCount) {
                if (y > bottomLimit - 18f) {
                    pageCount++
                    y = 38f + 14f + 16f + 24f
                }
                y += 15f
            }
            if (y > bottomLimit - 24f) {
                pageCount++
                y = 38f + 14f + 16f
            }
            y += 28f
        }

        if (y > bottomLimit - 55f) {
            pageCount++
            y = 38f + 14f + 16f
        }
        y += 8f + 24f // activity title + table header
        if (activityCount == 0) {
            y += 20f
        } else {
            repeat(activityCount) {
                if (y > bottomLimit - 16f) {
                    pageCount++
                    y = 38f + 14f + 16f + 24f
                }
                y += 15f
            }
        }
        return pageCount
    }

    fun ellipsizeByCharCount(text: String, maxChars: Int): String {
        val clean = text.trim()
        if (clean.length <= maxChars) return clean
        return if (maxChars > 3) clean.take(maxChars - 3) + "..." else clean.take(maxChars)
    }
}

@Composable
fun ReportDateRangePickerDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (startMillis: Long, endMillis: Long) -> Unit
) {
    val context = LocalContext.current
    val idLocale = remember { Locale("id", "ID") }
    val sdfShort = remember { SimpleDateFormat("dd MMM yyyy", idLocale) }

    var startMillis by remember { mutableStateOf(ReportDateRangeHelper.normalizeStartOfDay(initialStartMillis)) }
    var endMillis by remember { mutableStateOf(ReportDateRangeHelper.normalizeStartOfDay(initialEndMillis)) }
    var warningMessage by remember { mutableStateOf<String?>(null) }

    val inclusiveDays = remember(startMillis, endMillis) {
        ReportDateRangeHelper.calculateInclusiveDays(startMillis, endMillis)
    }

    fun applyValidatedRange(newStart: Long, newEnd: Long) {
        val normStart = ReportDateRangeHelper.normalizeStartOfDay(newStart)
        val normEnd = ReportDateRangeHelper.normalizeStartOfDay(newEnd)
        if (normEnd < normStart) {
            startMillis = normStart
            endMillis = normStart
            warningMessage = "Tanggal akhir disesuaikan agar tidak mendahului tanggal mulai."
            return
        }
        val rawDays = ReportDateRangeHelper.calculateInclusiveDays(normStart, normEnd)
        if (rawDays > ReportDateRangeHelper.MAX_RANGE_DAYS) {
            val clamped = ReportDateRangeHelper.clampRangeToMaxDays(normStart, normEnd, ReportDateRangeHelper.MAX_RANGE_DAYS)
            startMillis = clamped.first
            endMillis = clamped.second
            warningMessage = "Rentang maksimal 90 hari. Tanggal akhir otomatis disesuaikan ke hari ke-90."
        } else {
            startMillis = normStart
            endMillis = normEnd
            warningMessage = null
        }
    }

    fun pickDate(isStart: Boolean) {
        val current = if (isStart) startMillis else endMillis
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                if (isStart) {
                    val targetEnd = if (endMillis < picked) picked else endMillis
                    applyValidatedRange(picked, targetEnd)
                } else {
                    if (picked < startMillis) {
                        applyValidatedRange(picked, startMillis)
                    } else {
                        applyValidatedRange(startMillis, picked)
                    }
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        if (!isStart) {
            dialog.datePicker.minDate = startMillis
            val maxEndCal = Calendar.getInstance().apply {
                timeInMillis = startMillis
                add(Calendar.DAY_OF_MONTH, ReportDateRangeHelper.MAX_RANGE_DAYS - 1)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
            }
            dialog.datePicker.maxDate = maxEndCal.timeInMillis
        }
        dialog.show()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("report_date_range_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = Color(0xFF007A7E),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Pilih Tanggal / Rentang",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1D1B20)
                        )
                        Text(
                            text = "Pilih 1 hari atau rentang tanggal (1 – 90 hari)",
                            fontSize = 11.sp,
                            color = Color(0xFF757575)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Pilihan Cepat",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF004D40)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val todayNorm = remember { ReportDateRangeHelper.normalizeStartOfDay(System.currentTimeMillis()) }

                    val presets = remember(startMillis, todayNorm) {
                        val fullMonth = ReportDateRangeHelper.getFullMonthBounds(startMillis)
                        val monthEndStartOfDay = ReportDateRangeHelper.normalizeStartOfDay(fullMonth.second)
                        val monthDays = ReportDateRangeHelper.calculateInclusiveDays(fullMonth.first, monthEndStartOfDay)

                        fun daysAgo(days: Int): Long {
                            return Calendar.getInstance().apply {
                                timeInMillis = todayNorm
                                add(Calendar.DAY_OF_MONTH, -(days - 1))
                            }.timeInMillis
                        }

                        listOf(
                            Triple("Hari Ini (1 Hr)", todayNorm, todayNorm),
                            Triple("7 Hari", daysAgo(7), todayNorm),
                            Triple("1 Bulan (1-$monthDays)", fullMonth.first, monthEndStartOfDay),
                            Triple("30 Hari", daysAgo(30), todayNorm),
                            Triple("60 Hari", daysAgo(60), todayNorm),
                            Triple("90 Hari", daysAgo(90), todayNorm)
                        )
                    }

                    presets.forEachIndexed { idx, (label, pStart, pEnd) ->
                        val selected = startMillis == pStart && endMillis == pEnd
                        FilterChip(
                            selected = selected,
                            onClick = { applyValidatedRange(pStart, pEnd) },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("preset_range_chip_$idx"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE0F2F1),
                                selectedLabelColor = Color(0xFF004D40)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Start Date Box
                    OutlinedCard(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickDate(isStart = true) }
                            .testTag("pick_start_date_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF007A7E))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Dari Tanggal", fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pilih tanggal mulai",
                                    tint = Color(0xFF007A7E),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sdfShort.format(Date(startMillis)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF1D1B20)
                                )
                            }
                        }
                    }

                    // End Date Box
                    OutlinedCard(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickDate(isStart = false) }
                            .testTag("pick_end_date_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF007A7E))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Sampai Tanggal", fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pilih tanggal akhir",
                                    tint = Color(0xFF007A7E),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sdfShort.format(Date(endMillis)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF1D1B20)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = Color(0xFFE0F2F1),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Durasi Terpilih:",
                            fontSize = 12.sp,
                            color = Color(0xFF004D40)
                        )
                        Text(
                            text = "$inclusiveDays Hari (Maks. 90 Hari)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF007A7E)
                        )
                    }
                }

                if (warningMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = warningMessage!!,
                            fontSize = 11.sp,
                            color = Color(0xFFE65100)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cancel_date_range_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Batal", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onConfirm(startMillis, endMillis) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("apply_date_range_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Terapkan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Generates a complete, multi-page A4 PDF Document without truncating days or activities.
 * For Monthly reports (or multi-day ranges > 1 day), includes a full day-by-day recap table
 * from startDateMillis through endDateMillis (e.g., tgl 1 s/d 28/29/30/31 or 1–90 days)
 * followed by all financial activities across as many pages as needed.
 */
fun generateReportPdfDocument(
    isMonthly: Boolean,
    transactions: List<Transaction>,
    expenses: List<Expense>,
    storeConfig: StoreConfig,
    startDateMillis: Long? = null,
    endDateMillis: Long? = null
): Pair<PdfDocument, Int> {
    val idLocale = Locale("id", "ID")
    val sdfFullDate = SimpleDateFormat("dd MMMM yyyy", idLocale)
    val sdfShortDate = SimpleDateFormat("dd/MM/yyyy", idLocale)
    val sdfPrintTime = SimpleDateFormat("dd MMMM yyyy HH:mm", idLocale)
    val sdfItemTime = SimpleDateFormat("dd/MM/yy HH:mm", idLocale)

    val resolvedBounds: Pair<Long, Long> = if (startDateMillis != null && endDateMillis != null) {
        Pair(
            ReportDateRangeHelper.normalizeStartOfDay(startDateMillis),
            ReportDateRangeHelper.normalizeEndOfDayInclusive(endDateMillis)
        )
    } else if (isMonthly) {
        val anchor = transactions.maxOfOrNull { it.timestamp } ?: System.currentTimeMillis()
        ReportDateRangeHelper.getFullMonthBounds(anchor)
    } else {
        val anchor = startDateMillis ?: transactions.maxOfOrNull { it.timestamp } ?: System.currentTimeMillis()
        Pair(
            ReportDateRangeHelper.normalizeStartOfDay(anchor),
            ReportDateRangeHelper.normalizeEndOfDayInclusive(anchor)
        )
    }

    val rangeStart = resolvedBounds.first
    val rangeEnd = resolvedBounds.second
    val totalDays = ReportDateRangeHelper.calculateInclusiveDays(rangeStart, rangeEnd)

    val pdfDocument = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val bottomLimit = 790f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 16f
        color = android.graphics.Color.parseColor("#004D40")
    }
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 11.5f
        color = android.graphics.Color.parseColor("#007A7E")
    }
    val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 9.5f
        color = android.graphics.Color.WHITE
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = 9.5f
        color = android.graphics.Color.BLACK
    }
    val mutedBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = 9f
        color = android.graphics.Color.DKGRAY
    }
    val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 9.5f
        color = android.graphics.Color.BLACK
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = 8.5f
        color = android.graphics.Color.GRAY
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#D0D7DE")
        strokeWidth = 0.8f
    }
    val zebraFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#F4FAF9")
        style = Paint.Style.FILL
    }
    val headerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#007A7E")
        style = Paint.Style.FILL
    }
    val summaryBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#E0F2F1")
        style = Paint.Style.FILL
    }

    var pageNumber = 1
    var currentPage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas = currentPage.canvas
    var y = 38f

    val reportTitle = when {
        isMonthly -> "LAPORAN PENJUALAN BULANAN (FULL 1 BULAN)"
        totalDays > 1 -> "LAPORAN PENJUALAN RENTANG ($totalDays HARI)"
        else -> "LAPORAN PENJUALAN HARIAN"
    }
    val periodSubtitle = if (totalDays > 1 || isMonthly) {
        "${sdfFullDate.format(Date(rangeStart))} s/d ${sdfFullDate.format(Date(rangeEnd))} ($totalDays Hari)"
    } else {
        sdfFullDate.format(Date(rangeStart))
    }

    fun drawPageFooter(pNum: Int) {
        canvas.drawLine(40f, 808f, 555f, 808f, linePaint)
        canvas.drawText(
            "${storeConfig.storeName.ifBlank { "Aksya Kasir" }} • $periodSubtitle",
            40f,
            822f,
            footerPaint
        )
        val pageLabel = "Halaman $pNum"
        val labelWidth = footerPaint.measureText(pageLabel)
        canvas.drawText(pageLabel, 555f - labelWidth, 822f, footerPaint)
    }

    fun startNewPage(onNewPageHeader: (() -> Unit)? = null) {
        drawPageFooter(pageNumber)
        pdfDocument.finishPage(currentPage)
        pageNumber++
        currentPage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = currentPage.canvas
        y = 38f
        canvas.drawText("${storeConfig.storeName.ifBlank { "AKSYA KASIR" }.uppercase()} — $reportTitle (Lanjutan)", 40f, y, mutedBodyPaint)
        y += 14f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 16f
        onNewPageHeader?.invoke()
    }

    // --- Page 1 Top Header ---
    canvas.drawText(storeConfig.storeName.ifBlank { "AKSYA KASIR" }.uppercase(), 40f, y, titlePaint)
    y += 16f
    if (storeConfig.storeAddress.isNotBlank()) {
        canvas.drawText(storeConfig.storeAddress, 40f, y, bodyPaint)
        y += 13f
    }
    if (storeConfig.ownerName.isNotBlank()) {
        canvas.drawText("Pemilik: ${storeConfig.ownerName}", 40f, y, bodyPaint)
        y += 16f
    } else {
        y += 6f
    }

    canvas.drawText(reportTitle, 40f, y, headerPaint)
    y += 14f
    canvas.drawText("Periode Laporan: $periodSubtitle", 40f, y, boldBodyPaint)
    y += 13f
    canvas.drawText("Tanggal Cetak: ${sdfPrintTime.format(Date())}", 40f, y, mutedBodyPaint)
    y += 14f

    // --- Financial Summary Box ---
    val lunasTransactions = transactions.filter { it.paymentStatus == "LUNAS" }
    val totalSales = lunasTransactions.sumOf { it.totalAmount }
    val totalExpenses = expenses.sumOf { it.amount }
    val netProfit = totalSales - totalExpenses

    fun drawRightText(text: String, rightX: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, rightX - w, baselineY, paint)
    }

    val summaryRect = RectF(40f, y, 555f, y + 76f)
    canvas.drawRoundRect(summaryRect, 8f, 8f, summaryBoxPaint)
    var sy = y + 16f
    canvas.drawText("RINGKASAN KEUANGAN (${transactions.size} Transaksi • ${lunasTransactions.size} Lunas)", 52f, sy, headerPaint)
    sy += 16f
    canvas.drawText("Total Penjualan Bersih (Lunas):", 52f, sy, bodyPaint)
    drawRightText(formatRupiah(totalSales), 543f, sy, boldBodyPaint)
    sy += 14f
    canvas.drawText("Total Pengeluaran Toko:", 52f, sy, bodyPaint)
    drawRightText(formatRupiah(totalExpenses), 543f, sy, boldBodyPaint)
    sy += 15f
    canvas.drawText("Keuntungan Bersih (Laba):", 52f, sy, boldBodyPaint)
    val profitPaint = Paint(boldBodyPaint).apply {
        color = if (netProfit >= 0) android.graphics.Color.parseColor("#00695C") else android.graphics.Color.parseColor("#C62828")
    }
    drawRightText(formatRupiah(netProfit), 543f, sy, profitPaint)
    y += 92f

    fun ellipsizeToWidth(text: String, maxWidth: Float, paint: Paint): String {
        val clean = text.trim()
        if (paint.measureText(clean) <= maxWidth) return clean
        val ellipsis = "..."
        val ellipsisW = paint.measureText(ellipsis)
        var end = clean.length
        while (end > 1 && paint.measureText(clean, 0, end) + ellipsisW > maxWidth) {
            end--
        }
        return clean.take(end).trimEnd() + ellipsis
    }

    // --- Section 1: Complete Daily Recap Table (for Monthly or Multi-Day Range) ---
    if (isMonthly || totalDays > 1) {
        val dailyRows = ReportDateRangeHelper.buildDailyRecapRows(
            startDateMillis = rangeStart,
            endDateMillis = rangeEnd,
            transactions = transactions,
            expenses = expenses,
            locale = idLocale
        )

        val recapTitle = if (isMonthly) {
            "REKAP HARIAN LENGKAP (TGL 1 S/D $totalDays - FULL 1 BULAN)"
        } else {
            "REKAP HARIAN PER TANGGAL (${sdfShortDate.format(Date(rangeStart))} - ${sdfShortDate.format(Date(rangeEnd))})"
        }
        canvas.drawText(recapTitle, 40f, y, headerPaint)
        y += 8f

        fun drawDailyTableHeader() {
            val rect = RectF(40f, y, 555f, y + 18f)
            canvas.drawRoundRect(rect, 4f, 4f, headerFillPaint)
            val textY = y + 12.5f
            canvas.drawText("No", 46f, textY, tableHeaderPaint)
            canvas.drawText("Tanggal", 72f, textY, tableHeaderPaint)
            drawRightText("Jml Tx", 232f, textY, tableHeaderPaint)
            drawRightText("Penjualan (Lunas)", 340f, textY, tableHeaderPaint)
            drawRightText("Pengeluaran", 445f, textY, tableHeaderPaint)
            drawRightText("Laba Bersih", 549f, textY, tableHeaderPaint)
            y += 24f
        }

        drawDailyTableHeader()

        dailyRows.forEachIndexed { idx, row ->
            if (y > bottomLimit - 18f) {
                startNewPage(onNewPageHeader = { drawDailyTableHeader() })
            }
            if (idx % 2 == 1) {
                canvas.drawRect(40f, y - 10f, 555f, y + 5f, zebraFillPaint)
            }
            val rowPaint = if (row.txCount > 0 || row.expenseTotal > 0.0) boldBodyPaint else mutedBodyPaint
            canvas.drawText("${idx + 1}", 46f, y, mutedBodyPaint)
            canvas.drawText(row.dateLabel, 72f, y, bodyPaint)
            drawRightText("${row.txCount} Tx", 232f, y, bodyPaint)
            drawRightText(formatRupiah(row.lunasSales), 340f, y, rowPaint)
            drawRightText(formatRupiah(row.expenseTotal), 445f, y, bodyPaint)

            val netRowPaint = Paint(rowPaint).apply {
                color = when {
                    row.netProfit > 0 -> android.graphics.Color.parseColor("#2E7D32")
                    row.netProfit < 0 -> android.graphics.Color.parseColor("#C62828")
                    else -> android.graphics.Color.DKGRAY
                }
            }
            drawRightText(formatRupiah(row.netProfit), 549f, y, netRowPaint)
            y += 15f
        }

        // Total row at bottom of daily recap
        if (y > bottomLimit - 24f) {
            startNewPage()
        }
        canvas.drawLine(40f, y - 6f, 555f, y - 6f, linePaint)
        y += 6f
        canvas.drawText("TOTAL ($totalDays HARI)", 72f, y, boldBodyPaint)
        drawRightText("${transactions.size} Tx", 232f, y, boldBodyPaint)
        drawRightText(formatRupiah(totalSales), 340f, y, boldBodyPaint)
        drawRightText(formatRupiah(totalExpenses), 445f, y, boldBodyPaint)
        drawRightText(formatRupiah(netProfit), 549f, y, profitPaint)
        y += 22f
    }

    // --- Section 2: Complete Financial Activities List (All Rows, Paginated) ---
    val combinedActivities = (
        transactions.map {
            val cust = if (it.customerName.isNotBlank()) it.customerName else "Umum"
            val statusSuffix = if (it.paymentStatus != "LUNAS") " [${it.paymentStatus}]" else ""
            Triple("${it.id} ($cust)$statusSuffix", "Penjualan", Pair(it.timestamp, it.totalAmount))
        } + expenses.map {
            Triple(it.description.ifBlank { "Pengeluaran Toko" }, "Pengeluaran", Pair(it.timestamp, -it.amount))
        }
    ).sortedBy { it.third.first }

    if (y > bottomLimit - 55f) {
        startNewPage()
    }

    canvas.drawText("RINCIAN AKTIVITAS KEUANGAN (${combinedActivities.size} Data)", 40f, y, headerPaint)
    y += 8f

    fun drawActivityTableHeader() {
        val rect = RectF(40f, y, 555f, y + 18f)
        canvas.drawRoundRect(rect, 4f, 4f, headerFillPaint)
        val textY = y + 12.5f
        canvas.drawText("No", 46f, textY, tableHeaderPaint)
        canvas.drawText("Keterangan Transaksi / Biaya", 74f, textY, tableHeaderPaint)
        canvas.drawText("Tipe", 290f, textY, tableHeaderPaint)
        canvas.drawText("Waktu", 358f, textY, tableHeaderPaint)
        drawRightText("Nominal", 549f, textY, tableHeaderPaint)
        y += 24f
    }

    drawActivityTableHeader()

    if (combinedActivities.isEmpty()) {
        canvas.drawText("Tidak ada transaksi atau pengeluaran pada periode ini.", 46f, y + 4f, mutedBodyPaint)
        y += 20f
    } else {
        combinedActivities.forEachIndexed { idx, act ->
            if (y > bottomLimit - 16f) {
                startNewPage(onNewPageHeader = { drawActivityTableHeader() })
            }
            if (idx % 2 == 1) {
                canvas.drawRect(40f, y - 10f, 555f, y + 5f, zebraFillPaint)
            }
            canvas.drawText("${idx + 1}", 46f, y, mutedBodyPaint)
            val title = ellipsizeToWidth(act.first, 208f, bodyPaint)
            canvas.drawText(title, 74f, y, bodyPaint)
            canvas.drawText(act.second, 290f, y, bodyPaint)

            val itemDate = sdfItemTime.format(Date(act.third.first))
            canvas.drawText(itemDate, 358f, y, bodyPaint)

            val amt = act.third.second
            val amtText = (if (amt >= 0) "+" else "-") + formatRupiah(kotlin.math.abs(amt))
            val colorPaint = Paint(boldBodyPaint).apply {
                color = if (amt >= 0) android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.parseColor("#C62828")
            }
            drawRightText(amtText, 549f, y, colorPaint)
            y += 15f
        }
    }

    drawPageFooter(pageNumber)
    pdfDocument.finishPage(currentPage)

    return Pair(pdfDocument, pageNumber)
}

fun shareReportPdfToSystem(
    context: Context,
    isMonthly: Boolean,
    transactions: List<Transaction>,
    expenses: List<Expense>,
    storeConfig: StoreConfig,
    startDateMillis: Long? = null,
    endDateMillis: Long? = null
) {
    try {
        val (pdfDocument, _) = generateReportPdfDocument(
            isMonthly = isMonthly,
            transactions = transactions,
            expenses = expenses,
            storeConfig = storeConfig,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )

        val idLocale = Locale("id", "ID")
        val fileTag = when {
            isMonthly && startDateMillis != null -> SimpleDateFormat("MMMM_yyyy", idLocale).format(Date(startDateMillis))
            startDateMillis != null && endDateMillis != null && ReportDateRangeHelper.calculateInclusiveDays(startDateMillis, endDateMillis) > 1 -> {
                val s = SimpleDateFormat("ddMMyyyy", idLocale).format(Date(startDateMillis))
                val e = SimpleDateFormat("ddMMyyyy", idLocale).format(Date(endDateMillis))
                "${s}_sd_${e}"
            }
            startDateMillis != null -> SimpleDateFormat("ddMMyyyy", idLocale).format(Date(startDateMillis))
            else -> "${System.currentTimeMillis()}"
        }

        val prefix = when {
            isMonthly -> "Laporan_Bulanan"
            startDateMillis != null && endDateMillis != null && ReportDateRangeHelper.calculateInclusiveDays(startDateMillis, endDateMillis) > 1 -> "Laporan_Rentang"
            else -> "Laporan_Harian"
        }

        val fileName = "${prefix}_${fileTag}.pdf"
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { outputStream ->
            pdfDocument.writeTo(outputStream)
        }
        pdfDocument.close()

        val fileUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Laporan PDF"))
        Toast.makeText(context, "Laporan PDF berhasil dibuat ($fileName)!", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Gagal mengekspor: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
