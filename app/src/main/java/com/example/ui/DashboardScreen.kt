package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BluetoothPrinterDialog
import com.example.CashierViewModel
import com.example.Screen
import com.example.data.ShiftState
import com.example.data.AppUser
import com.example.data.Product
import com.example.data.StoreConfig
import com.example.evaluateShiftState
import com.example.formatRupiah
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassDangerBg
import com.example.ui.theme.GlassDangerBorder
import com.example.ui.theme.GlassDangerContent
import com.example.ui.theme.GlassPillSurface
import com.example.ui.theme.GlassSuccessBg
import com.example.ui.theme.GlassSuccessBorder
import com.example.ui.theme.GlassSuccessContent
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.GlassWarningBg
import com.example.ui.theme.GlassWarningBorder
import com.example.ui.theme.GlassWarningContent
import com.example.ui.theme.NavBarActiveContent
import com.example.ui.theme.NavBarBadge
import com.example.ui.theme.NavBarPillBorder
import com.example.ui.theme.NavBarPillEnd
import com.example.ui.theme.NavBarPillStart
import com.example.ui.theme.NavBarShadow
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealTertiary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val todaySales by viewModel.todaySalesSum.collectAsStateWithLifecycle()
    val todayTxCount by viewModel.todayTransactionsCount.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val connectedPrinterName by viewModel.connectedPrinterName.collectAsStateWithLifecycle()
    val shiftState by viewModel.currentShiftState.collectAsStateWithLifecycle()

    var currentRealtimeClock by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("EEEE, dd MMM yyyy • HH:mm:ss", Locale("id", "ID"))
        while (true) {
            currentRealtimeClock = sdf.format(Date())
            delay(1000)
        }
    }

    var showBluetoothDialog by remember { mutableStateOf(false) }

    if (showBluetoothDialog) {
        BluetoothPrinterDialog(
            viewModel = viewModel,
            onDismiss = { showBluetoothDialog = false }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isLandscape = maxWidth > maxHeight

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp)
                                .padding(bottom = 148.dp)
                                .navigationBarsPadding()
                        ) {
                            DashboardUserHeader(
                                loggedInUser = loggedInUser,
                                storeConfig = storeConfig,
                                connectedPrinterName = connectedPrinterName,
                                onPrinterClick = { showBluetoothDialog = true },
                                viewModel = viewModel
                            )
                            DashboardHeroShiftOmzet(
                                currentRealtimeClock = currentRealtimeClock,
                                storeConfig = storeConfig,
                                shiftState = shiftState,
                                todaySales = todaySales,
                                todayTxCount = todayTxCount,
                                onOpenShift = { viewModel.requestOpenDay() },
                                onCloseShift = { viewModel.requestCloseDay(isOverdue = shiftState == ShiftState.OVERDUE_NEED_CLOSE) }
                            )
                            DashboardIncomingStockAlert(viewModel = viewModel)
                            DashboardLowStockWarning(products = products)
                            DashboardStockOpnameQuickCard(viewModel = viewModel)
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Column(
                            modifier = Modifier
                                .weight(1.12f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp)
                                .padding(bottom = 148.dp)
                                .navigationBarsPadding()
                        ) {
                            DashboardFiturUtamaSection(viewModel = viewModel, isLandscape = true)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp)
                    ) {
                        DashboardUserHeader(
                            loggedInUser = loggedInUser,
                            storeConfig = storeConfig,
                            connectedPrinterName = connectedPrinterName,
                            onPrinterClick = { showBluetoothDialog = true },
                            viewModel = viewModel
                        )
                        DashboardHeroShiftOmzet(
                            currentRealtimeClock = currentRealtimeClock,
                            storeConfig = storeConfig,
                            shiftState = shiftState,
                            todaySales = todaySales,
                            todayTxCount = todayTxCount,
                            onOpenShift = { viewModel.requestOpenDay() },
                            onCloseShift = { viewModel.requestCloseDay(isOverdue = shiftState == ShiftState.OVERDUE_NEED_CLOSE) }
                        )
                        DashboardIncomingStockAlert(viewModel = viewModel)
                        DashboardLowStockWarning(products = products)
                        DashboardStockOpnameQuickCard(viewModel = viewModel)
                        DashboardFiturUtamaSection(viewModel = viewModel, isLandscape = false)
                        Spacer(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .height(168.dp)
                        )
                    }
                }
            }

            // Floating capsule TRANSAKSI action hovering cleanly above the floating nav bar
            Button(
                onClick = {
                    when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> {
                            Toast.makeText(
                                context,
                                "Kasir lupa tutup hari kemarin! Wajib lakukan Tutup Hari / Collection terlebih dahulu.",
                                Toast.LENGTH_LONG
                            ).show()
                            viewModel.requestCloseDay(isOverdue = true)
                        }
                        ShiftState.CLOSED_NEED_OPEN -> {
                            Toast.makeText(
                                context,
                                "Buka kasir terlebih dahulu untuk melakukan transaksi!",
                                Toast.LENGTH_SHORT
                            ).show()
                            viewModel.requestOpenDay()
                        }
                        ShiftState.OPEN_TODAY -> {
                            viewModel.navigateTo(Screen.TRANSAKSI_BILLING)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 86.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = NavBarShadow.copy(alpha = 0.25f),
                        spotColor = TealPrimary.copy(alpha = 0.35f)
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
                    .testTag("transaksi_main_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    contentColor = Color.White
                ),
                shape = CircleShape,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PointOfSale,
                    contentDescription = "Mulai Transaksi",
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "TRANSAKSI",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

@Composable
fun DashboardUserHeader(
    loggedInUser: AppUser?,
    storeConfig: StoreConfig,
    connectedPrinterName: String?,
    onPrinterClick: () -> Unit,
    viewModel: CashierViewModel
) {
    val context = LocalContext.current
    val isAdmin = loggedInUser?.isAdmin == true
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isFirebaseSyncing.collectAsStateWithLifecycle()
    val isPrinterConnected = connectedPrinterName != null

    FrostedGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            var clickCount by remember { mutableStateOf(0) }
            var lastClickTime by remember { mutableStateOf(0L) }
            var showAdminPinDialog by remember { mutableStateOf(false) }
            var adminPinInput by remember { mutableStateOf("") }
            var pinError by remember { mutableStateOf<String?>(null) }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Avatar icon - triple-tap opens admin PIN dialog
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (isAdmin) listOf(NavBarPillStart, NavBarPillEnd)
                                else listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD))
                            )
                        )
                        .border(1.dp, if (isAdmin) NavBarPillBorder else Color(0x330284C7), CircleShape)
                        .clickable {
                            val now = System.currentTimeMillis()
                            clickCount = if (now - lastClickTime < 1500L) clickCount + 1 else 1
                            lastClickTime = now
                            if (clickCount >= 3) {
                                clickCount = 0
                                showAdminPinDialog = true
                            }
                        }
                        .testTag("dashboard_user_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                        contentDescription = "Profil Pengguna",
                        tint = if (isAdmin) NavBarActiveContent else Color(0xFF0369A1),
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = storeConfig.storeName.ifBlank { "Aksya Kasir" },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isAdmin) TealTertiary else Color(0xFF0284C7)
                        ) {
                            Text(
                                text = if (isAdmin) "ADMIN" else "KASIR",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = loggedInUser?.username ?: if (isAdmin) "Admin Toko" else "Kasir 1",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = GlassTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(GlassTextSecondary.copy(alpha = 0.45f))
                        )
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(10.dp),
                                strokeWidth = 1.5.dp,
                                color = TealPrimary
                            )
                            Text(
                                text = "Sinkron",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isOnline) GlassSuccessContent else GlassWarningContent)
                            )
                            Text(
                                text = if (isOnline) "Online" else "Offline",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOnline) GlassSuccessContent else GlassWarningContent
                            )
                        }
                    }
                }
            }

            if (showAdminPinDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showAdminPinDialog = false
                        adminPinInput = ""
                        pinError = null
                    },
                    containerColor = Color(0xFFF9FDFD),
                    title = { Text("Verifikasi Akses Admin", fontWeight = FontWeight.Bold, color = GlassTextPrimary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Masukkan PIN Admin untuk beralih ke hak akses Administrator.",
                                fontSize = 13.sp,
                                color = GlassTextSecondary
                            )
                            OutlinedTextField(
                                value = adminPinInput,
                                onValueChange = { adminPinInput = it },
                                label = { Text("PIN Admin") },
                                placeholder = { Text("Masukkan 6 digit PIN Admin") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                isError = pinError != null,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (pinError != null) {
                                Text(pinError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.switchToAdmin(adminPinInput.trim()) { success, err ->
                                    if (success) {
                                        showAdminPinDialog = false
                                        adminPinInput = ""
                                        pinError = null
                                        Toast.makeText(context, "Berhasil masuk sebagai Admin!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        pinError = err ?: "PIN Admin salah!"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Buka Akses", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showAdminPinDialog = false
                                adminPinInput = ""
                                pinError = null
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Batal", color = GlassTextSecondary)
                        }
                    },
                    shape = RoundedCornerShape(24.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Compact printer status pill (preserves dashboard_bluetooth_bar test tag)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(if (isPrinterConnected) GlassSuccessBg else GlassWarningBg)
                        .border(
                            width = 1.dp,
                            color = if (isPrinterConnected) GlassSuccessBorder else GlassWarningBorder,
                            shape = CircleShape
                        )
                        .clickable(onClick = onPrinterClick)
                        .padding(horizontal = 10.dp)
                        .testTag("dashboard_bluetooth_bar"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = if (isPrinterConnected) "Printer Terhubung" else "Hubungkan Printer",
                            tint = if (isPrinterConnected) GlassSuccessContent else GlassWarningContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isPrinterConnected) GlassSuccessContent else GlassWarningContent)
                        )
                    }
                }

                if (isAdmin) {
                    OutlinedButton(
                        onClick = {
                            viewModel.switchToKasir()
                            Toast.makeText(context, "Beralih ke Akun Kasir", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NavBarPillBorder),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GlassPillSurface,
                            contentColor = NavBarActiveContent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Beralih ke Kasir",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Kasir",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardHeroShiftOmzet(
    currentRealtimeClock: String,
    storeConfig: StoreConfig,
    shiftState: ShiftState = evaluateShiftState(storeConfig),
    todaySales: Double,
    todayTxCount: Int,
    onOpenShift: () -> Unit,
    onCloseShift: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val badgeBg = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> GlassDangerBg
        ShiftState.CLOSED_NEED_OPEN -> GlassWarningBg
        ShiftState.OPEN_TODAY -> GlassSuccessBg
    }
    val badgeBorder = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> GlassDangerBorder
        ShiftState.CLOSED_NEED_OPEN -> GlassWarningBorder
        ShiftState.OPEN_TODAY -> GlassSuccessBorder
    }
    val badgeTint = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> GlassDangerContent
        ShiftState.CLOSED_NEED_OPEN -> GlassWarningContent
        ShiftState.OPEN_TODAY -> GlassSuccessContent
    }
    val badgeText = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> "LUPA TUTUP"
        ShiftState.CLOSED_NEED_OPEN -> "SHIFT TUTUP"
        ShiftState.OPEN_TODAY -> "SHIFT BUKA"
    }

    val salesFormatted = formatRupiah(todaySales).replace("Rp", "").trim()
    val lastDotIdx = salesFormatted.lastIndexOf('.')
    val integerPart: String
    val fractionPart: String
    if (lastDotIdx != -1) {
        integerPart = salesFormatted.substring(0, lastDotIdx)
        fractionPart = salesFormatted.substring(lastDotIdx)
    } else {
        integerPart = salesFormatted
        fractionPart = ".000"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = NavBarShadow.copy(alpha = 0.14f),
                spotColor = TealPrimary.copy(alpha = 0.22f),
                clip = false
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFE0F7F5), NavBarPillStart, NavBarPillEnd)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(GlassBorderHighlight, NavBarPillBorder)),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top Row: Shift status pill (left) + Shift action pill (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        border = BorderStroke(0.8.dp, badgeBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(badgeTint)
                            )
                            Text(
                                text = badgeText,
                                color = badgeTint,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (shiftState) {
                            ShiftState.OVERDUE_NEED_CLOSE -> "Shift ${storeConfig.shiftStartDate.ifBlank { "kemarin" }} terkunci"
                            ShiftState.CLOSED_NEED_OPEN -> currentRealtimeClock.ifEmpty { "Belum buka hari ini" }
                            ShiftState.OPEN_TODAY -> currentRealtimeClock.ifEmpty { "Shift aktif" }
                        },
                        color = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) GlassDangerContent else GlassTextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        when (shiftState) {
                            ShiftState.OVERDUE_NEED_CLOSE -> onCloseShift()
                            ShiftState.CLOSED_NEED_OPEN -> onOpenShift()
                            ShiftState.OPEN_TODAY -> onCloseShift()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (shiftState == ShiftState.OPEN_TODAY) Color.White.copy(alpha = 0.9f) else TealPrimary,
                        contentColor = if (shiftState == ShiftState.OPEN_TODAY) NavBarActiveContent else Color.White
                    ),
                    border = if (shiftState == ShiftState.OPEN_TODAY) BorderStroke(1.dp, NavBarPillBorder) else null,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = when (shiftState) {
                            ShiftState.OVERDUE_NEED_CLOSE -> "Tutup"
                            ShiftState.CLOSED_NEED_OPEN -> "Buka Hari"
                            ShiftState.OPEN_TODAY -> "Tutup Hari"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(NavBarPillBorder)
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Omzet label (left) + Live tx badge (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL OMZET HARI INI",
                    color = NavBarActiveContent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.85f),
                    border = BorderStroke(0.6.dp, NavBarPillBorder)
                ) {
                    Text(
                        text = "$todayTxCount transaksi",
                        color = NavBarActiveContent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Rp",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavBarActiveContent.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 4.dp, end = 4.dp)
                )
                Text(
                    text = integerPart,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = TealTertiary,
                    letterSpacing = (-1.4).sp
                )
                Text(
                    text = fractionPart,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavBarActiveContent,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            if (shiftState == ShiftState.OPEN_TODAY) {
                Spacer(modifier = Modifier.height(4.dp))
                val openedByText = storeConfig.shiftOpenedBy.ifBlank { storeConfig.ownerName }
                Text(
                    text = "$openedByText • Modal awal ${formatRupiah(storeConfig.shiftStartingCash)}",
                    color = NavBarActiveContent.copy(alpha = 0.85f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DashboardBluetoothBar(connectedPrinterName: String?, onConnectClick: () -> Unit) {
    val isConnected = connectedPrinterName != null
    FrostedGlassCard(
        onClick = onConnectClick,
        shape = CircleShape,
        backgroundColor = if (isConnected) GlassSuccessBg else GlassWarningBg,
        borderColorStart = GlassBorderHighlight,
        borderColorEnd = if (isConnected) GlassSuccessBorder else GlassWarningBorder,
        elevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("dashboard_bluetooth_bar")
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FrostedIconBadge(
                    icon = Icons.Default.Bluetooth,
                    tint = if (isConnected) GlassSuccessContent else GlassWarningContent,
                    containerColor = Color.White.copy(alpha = 0.85f),
                    borderColor = if (isConnected) GlassSuccessBorder else GlassWarningBorder,
                    size = 32.dp,
                    iconSize = 17.dp,
                    shape = CircleShape
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isConnected) "Printer Terhubung" else "Printer Terputus",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isConnected) GlassSuccessContent else GlassWarningContent
                    )
                    Text(
                        text = connectedPrinterName ?: "Ketuk untuk hubungkan printer kasir",
                        fontSize = 10.sp,
                        color = GlassTextSecondary
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) GlassSuccessContent else GlassWarningContent)
            )
        }
    }
}

@Composable
fun DashboardStoreBranding(storeConfig: StoreConfig) {
    FrostedGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        tinted = true,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FrostedIconBadge(
                icon = Icons.Default.Storefront,
                tint = TealPrimary,
                containerColor = Color.White.copy(alpha = 0.92f),
                size = 38.dp,
                iconSize = 20.dp,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = storeConfig.storeName.uppercase(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = GlassTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = storeConfig.storeAddress,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = NavBarActiveContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DashboardShiftController(
    currentRealtimeClock: String,
    storeConfig: StoreConfig,
    shiftState: ShiftState = evaluateShiftState(storeConfig),
    onOpenShift: () -> Unit,
    onCloseShift: () -> Unit
) {
    val bgColor = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> GlassDangerBg
        ShiftState.CLOSED_NEED_OPEN -> GlassWarningBg
        ShiftState.OPEN_TODAY -> Color(0xE8EAF7F6)
    }
    val borderEnd = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> GlassDangerBorder
        ShiftState.CLOSED_NEED_OPEN -> GlassWarningBorder
        ShiftState.OPEN_TODAY -> GlassBorderSubtle
    }
    val iconVector = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> Icons.Default.Warning
        ShiftState.CLOSED_NEED_OPEN -> Icons.Default.Schedule
        ShiftState.OPEN_TODAY -> Icons.Default.CheckCircle
    }
    val iconTint = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> GlassDangerContent
        ShiftState.CLOSED_NEED_OPEN -> GlassWarningContent
        ShiftState.OPEN_TODAY -> TealPrimary
    }

    FrostedGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(22.dp),
        backgroundColor = bgColor,
        borderColorEnd = borderEnd,
        elevation = 5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedIconBadge(
                    icon = iconVector,
                    tint = iconTint,
                    containerColor = Color.White.copy(alpha = 0.85f),
                    borderColor = borderEnd,
                    size = 40.dp,
                    iconSize = 20.dp,
                    shape = CircleShape
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> {
                            Text(
                                text = "LUPA TUTUP HARI!",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = GlassDangerContent
                            )
                            val shiftDateText = storeConfig.shiftStartDate.ifBlank { "kemarin" }
                            Text(
                                text = "Shift $shiftDateText belum ditutup • Terkunci",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassDangerContent
                            )
                        }
                        ShiftState.CLOSED_NEED_OPEN -> {
                            Text(
                                text = currentRealtimeClock.ifEmpty { "Kasir Tutup" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Belum Buka Hari Ini • Wajib Buka Hari",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlassWarningContent
                            )
                        }
                        ShiftState.OPEN_TODAY -> {
                            Text(
                                text = currentRealtimeClock.ifEmpty { "Shift Aktif" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val openedByText = storeConfig.shiftOpenedBy.ifBlank { storeConfig.ownerName }
                            Text(
                                text = "$openedByText • Modal: ${formatRupiah(storeConfig.shiftStartingCash)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlassSuccessContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> onCloseShift()
                        ShiftState.CLOSED_NEED_OPEN -> onOpenShift()
                        ShiftState.OPEN_TODAY -> onCloseShift()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (shiftState == ShiftState.OPEN_TODAY) NavBarPillStart else TealPrimary,
                    contentColor = if (shiftState == ShiftState.OPEN_TODAY) NavBarActiveContent else Color.White
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> "Tutup"
                        ShiftState.CLOSED_NEED_OPEN -> "Buka Hari"
                        ShiftState.OPEN_TODAY -> "Tutup Hari"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DashboardLowStockWarning(products: List<Product>) {
    val lowStockProducts = products.filter { it.stockQuantity <= 5 }
    if (lowStockProducts.isNotEmpty()) {
        FrostedGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            backgroundColor = GlassDangerBg,
            borderColorEnd = GlassDangerBorder,
            elevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Peringatan Stok",
                        tint = GlassDangerContent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PERINGATAN STOK TIPIS",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        color = GlassDangerContent,
                        letterSpacing = 0.6.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ada ${lowStockProducts.size} produk stok <= 5:",
                    fontSize = 11.sp,
                    color = GlassTextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    lowStockProducts.take(3).forEach { prod ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• ${prod.name}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.85f),
                                border = BorderStroke(0.6.dp, GlassDangerBorder)
                            ) {
                                Text(
                                    text = "Sisa ${prod.stockQuantity}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GlassDangerContent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (lowStockProducts.size > 3) {
                        Text(
                            text = "...dan ${lowStockProducts.size - 3} produk lainnya",
                            fontSize = 10.sp,
                            color = GlassTextSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardTodayOmzet(todaySales: Double, todayTxCount: Int) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = NavBarShadow.copy(alpha = 0.14f),
                spotColor = TealPrimary.copy(alpha = 0.22f),
                clip = false
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFE0F7F5), NavBarPillStart, NavBarPillEnd)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(GlassBorderHighlight, NavBarPillBorder)),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL OMZET HARI INI",
                    color = NavBarActiveContent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.3.sp
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.85f),
                    border = BorderStroke(0.8.dp, NavBarPillBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(GlassSuccessContent)
                        )
                        Text(
                            text = "LIVE",
                            color = NavBarActiveContent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val salesFormatted = formatRupiah(todaySales).replace("Rp", "").trim()
            val lastDotIdx = salesFormatted.lastIndexOf('.')
            val integerPart: String
            val fractionPart: String
            if (lastDotIdx != -1) {
                integerPart = salesFormatted.substring(0, lastDotIdx)
                fractionPart = salesFormatted.substring(lastDotIdx)
            } else {
                integerPart = salesFormatted
                fractionPart = ".000"
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Rp",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavBarActiveContent.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 5.dp, end = 4.dp)
                )
                Text(
                    text = integerPart,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = TealTertiary,
                    letterSpacing = (-1.5).sp
                )
                Text(
                    text = fractionPart,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavBarActiveContent,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(TealPrimary)
                            .border(1.5.dp, NavBarPillStart, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF26A69A))
                            .border(1.5.dp, NavBarPillStart, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF80CBC4))
                            .border(1.5.dp, NavBarPillStart, CircleShape)
                    )
                }
                Text(
                    text = "+$todayTxCount transaksi baru hari ini",
                    color = NavBarActiveContent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DashboardIncomingStockAlert(viewModel: CashierViewModel) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val pendingIncomingCount by viewModel.pendingIncomingCount.collectAsStateWithLifecycle()

    if (loggedInUser?.isAdmin == true && pendingIncomingCount > 0) {
        FrostedGlassCard(
            onClick = { viewModel.navigateTo(Screen.STOK) },
            backgroundColor = GlassWarningBg,
            borderColorEnd = GlassWarningBorder,
            shape = RoundedCornerShape(20.dp),
            elevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrostedIconBadge(
                        icon = Icons.Default.NotificationsActive,
                        tint = NavBarBadge,
                        containerColor = Color.White.copy(alpha = 0.85f),
                        borderColor = GlassWarningBorder,
                        shape = CircleShape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Column {
                        Text(
                            text = "Verifikasi Stok Masuk",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = GlassWarningContent
                        )
                        Text(
                            text = "$pendingIncomingCount pengajuan stok dari Kasir menunggu.",
                            fontSize = 11.sp,
                            color = GlassTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { viewModel.navigateTo(Screen.STOK) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cek", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DashboardStockOpnameQuickCard(viewModel: CashierViewModel) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    if (loggedInUser?.isAdmin == true) {
        FrostedGlassCard(
            onClick = { viewModel.navigateTo(Screen.STOK) },
            tinted = true,
            shape = RoundedCornerShape(20.dp),
            elevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrostedIconBadge(
                        icon = Icons.Default.FactCheck,
                        tint = Color.White,
                        containerColor = TealPrimary,
                        borderColor = Color.Transparent,
                        shape = CircleShape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Column {
                        Text(
                            text = "Rekomendasi Stok Opname",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = GlassTextPrimary
                        )
                        Text(
                            text = "Audit fisik barang fast-moving, stok kritis & nilai aset.",
                            fontSize = 11.sp,
                            color = GlassTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { viewModel.navigateTo(Screen.STOK) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Opname", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DashboardFiturUtamaSection(viewModel: CashierViewModel, isLandscape: Boolean) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val pendingIncomingCount by viewModel.pendingIncomingCount.collectAsStateWithLifecycle()
    val isAdmin = loggedInUser?.isAdmin == true

    FrostedSectionHeader(
        title = if (isAdmin) "Fitur Utama (Admin)" else "Fitur Utama (Kasir)",
        subtitle = if (isAdmin) "Kelola operasional toko" else "Akses cepat shift kasir",
        modifier = Modifier.padding(
            start = 16.dp,
            end = 16.dp,
            top = if (isLandscape) 6.dp else 14.dp,
            bottom = 10.dp
        )
    )

    val featureList = if (isAdmin) {
        listOf(
            FeatureItem("Produk", Icons.Default.ShoppingBag, Screen.PRODUK, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Kategori", Icons.Default.Label, Screen.KATEGORI, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Promo", Icons.Default.LocalOffer, Screen.PROMO, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Log Aktivitas", Icons.Default.HistoryEdu, Screen.AUDIT_LOG, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Stok & Opname", Icons.Default.FactCheck, Screen.STOK, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Riwayat Tx", Icons.Default.ReceiptLong, Screen.TRANSAKSI_HISTORY, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Laporan", Icons.Default.Assessment, Screen.LAPORAN, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Pengaturan", Icons.Default.Settings, Screen.PENGATURAN, NavBarActiveContent, GlassPillSurface)
        )
    } else {
        listOf(
            FeatureItem("Katalog Produk", Icons.Default.ShoppingBag, Screen.PRODUK, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Kelola Stok", Icons.Default.Inventory, Screen.STOK, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Riwayat Nota", Icons.Default.ReceiptLong, Screen.TRANSAKSI_HISTORY, NavBarActiveContent, GlassPillSurface),
            FeatureItem("Laporan", Icons.Default.Print, Screen.LAPORAN, NavBarActiveContent, GlassPillSurface)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        val columnsCount = if (isLandscape) {
            if (maxWidth >= 450.dp) 3 else 2
        } else {
            if (maxWidth >= 600.dp) 3 else 2
        }
        val chunkedFeatures = featureList.chunked(columnsCount)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            chunkedFeatures.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        val itemStats = when (item.title) {
                            "Stok & Opname" -> if (pendingIncomingCount > 0) "$pendingIncomingCount Perlu Cek" else "Cek & Opname"
                            "Log Aktivitas" -> "Audit Kasir"
                            "Riwayat Nota" -> "Cetak Ulang"
                            "Katalog Produk" -> "Daftar Harga"
                            "Produk" -> "Katalog Harga"
                            "Kategori" -> "Kelompok Menu"
                            "Promo" -> "Diskon Aktif"
                            "Laporan" -> "PDF & Laba"
                            "Riwayat Tx" -> "Arsip Nota"
                            "Pengaturan" -> "Toko & Printer"
                            "Kelola Stok" -> "Input & Cek"
                            else -> ""
                        }
                        FrostedGlassCard(
                            onClick = { viewModel.navigateTo(item.screen) },
                            shape = RoundedCornerShape(20.dp),
                            elevation = 5.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (isLandscape) 10.dp else 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    FrostedIconBadge(
                                        icon = item.icon,
                                        tint = item.iconColor,
                                        containerColor = item.bgColor,
                                        size = if (isLandscape) 38.dp else 42.dp,
                                        iconSize = if (isLandscape) 19.dp else 21.dp,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    if (item.title == "Stok & Opname" && pendingIncomingCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(NavBarBadge)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontSize = if (isLandscape) 12.sp else 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GlassTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = itemStats,
                                        fontSize = if (isLandscape) 9.5.sp else 10.sp,
                                        color = if (item.title == "Stok & Opname" && pendingIncomingCount > 0) NavBarBadge else GlassTextSecondary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    repeat(columnsCount - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    FrostedGlassCard(
        modifier = modifier.padding(4.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FrostedIconBadge(
                icon = icon,
                tint = color,
                containerColor = GlassPillSurface,
                size = 38.dp,
                iconSize = 20.dp,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = NavBarActiveContent,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = GlassTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class FeatureItem(
    val title: String,
    val icon: ImageVector,
    val screen: Screen,
    val iconColor: Color,
    val bgColor: Color
)
