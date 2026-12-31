package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import android.speech.RecognizerIntent
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.*
import com.example.util.LicenseManager
import com.example.util.LicenseInfo
import com.example.util.LicenseStatusType
import com.example.ui.theme.MyApplicationTheme
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.core.ImageAnalysis
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.google.accompanist.permissions.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import android.graphics.Typeface
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.ui.graphics.Brush

// Helper to format currency to IDR beautifully (e.g. Rp 15.000)
fun formatRupiah(value: Double): String {
    val localeID = Locale("in", "ID")
    val formatter = NumberFormat.getCurrencyInstance(localeID)
    formatter.maximumFractionDigits = 0
    val formatted = formatter.format(value)
    return formatted.replace("Rp", "Rp ").replace("Rp ", "Rp ")
}

// Helper to format timestamps to readable date and time
fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
fun WavyBackground(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // 1. Draw overall bright light background
            drawRect(color = Color(0xFFFAF8FF)) // Bright off-white/violet

            // 2. Beautiful overlapping dense wave gradients at the top
            // Wave 1 (Deepest/Most dense purple)
            val path1 = Path().apply {
                moveTo(0f, 0f)
                lineTo(width, 0f)
                lineTo(width, height * 0.28f)
                cubicTo(
                    width * 0.7f, height * 0.35f,
                    width * 0.3f, height * 0.15f,
                    0f, height * 0.24f
                )
                close()
            }
            drawPath(
                path = path1,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF007A7E), Color(0xFF004D40), Color(0xFF80CBC4)),
                    startY = 0f,
                    endY = height * 0.35f
                )
            )

            // Wave 2 (Medium overlay wave)
            val path2 = Path().apply {
                moveTo(0f, 0f)
                lineTo(width, 0f)
                lineTo(width, height * 0.20f)
                cubicTo(
                    width * 0.6f, height * 0.12f,
                    width * 0.35f, height * 0.26f,
                    0f, height * 0.16f
                )
                close()
            }
            drawPath(
                path = path2,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF00897B).copy(alpha = 0.85f), Color(0xFF26A69A).copy(alpha = 0.85f)),
                    startX = 0f,
                    endX = width
                )
            )

            // Wave 3 (Very soft accent wave for extra depth)
            val path3 = Path().apply {
                moveTo(0f, 0f)
                lineTo(width, 0f)
                lineTo(width, height * 0.12f)
                cubicTo(
                    width * 0.5f, height * 0.18f,
                    width * 0.2f, height * 0.08f,
                    0f, height * 0.10f
                )
                close()
            }
            drawPath(
                path = path3,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFE0F4F4).copy(alpha = 0.6f), Color(0xFF80CBC4).copy(alpha = 0.4f)),
                    start = Offset(0f, 0f),
                    end = Offset(width, height * 0.15f)
                )
            )

            // 3. Dense wavy gradient at the bottom
            // Bottom Wave 1
            val bottomPath1 = Path().apply {
                moveTo(0f, height)
                lineTo(width, height)
                lineTo(width, height * 0.82f)
                cubicTo(
                    width * 0.75f, height * 0.92f,
                    width * 0.25f, height * 0.78f,
                    0f, height * 0.88f
                )
                close()
            }
            drawPath(
                path = bottomPath1,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF80CBC4).copy(alpha = 0.5f), Color(0xFF007A7E).copy(alpha = 0.5f)),
                    startY = height * 0.75f,
                    endY = height
                )
            )

            // Bottom Wave 2 (overlapping)
            val bottomPath2 = Path().apply {
                moveTo(0f, height)
                lineTo(width, height)
                lineTo(width, height * 0.88f)
                cubicTo(
                    width * 0.65f, height * 0.83f,
                    width * 0.35f, height * 0.94f,
                    0f, height * 0.91f
                )
                close()
            }
            drawPath(
                path = bottomPath2,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFE0F4F4).copy(alpha = 0.6f), Color(0xFFC8EDED).copy(alpha = 0.7f)),
                    startX = 0f,
                    endX = width
                )
            )
        }
        content()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(dynamicColor = false) {
                MainAppScreen()
            }
        }
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                com.aaasolusi.gate.AaaSolusiGate.init(this)
            }
        }
    }
}

@Composable
fun MainAppScreen() {
    val viewModel: CashierViewModel = viewModel()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isOfflineUnlocked by viewModel.isOfflineUnlocked.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val adminPhone = remember(allUsers) {
        allUsers.find { it.isAdmin }?.phone ?: "085888098639"
    }
    
    // Automatically verify license validity on launch and screen changes with Firebase
    LaunchedEffect(currentScreen) {
        viewModel.checkLicenseValidity()
        if (currentScreen != Screen.LOGIN) {
            viewModel.syncLicenseWithFirebase()
        }
    }

    // Register standard hardware back button behavior
    BackHandler(enabled = currentScreen != Screen.DASHBOARD && currentScreen != Screen.LOGIN) {
        viewModel.navigateBack()
    }

    // Offline lock overlay when offline and not authorized by Admin
    if (currentScreen != Screen.LOGIN && !isOnline && !isOfflineUnlocked) {
        OfflineLockOverlay(
            viewModel = viewModel,
            storeName = storeConfig.storeName,
            adminPhone = adminPhone
        )
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }

    val showOpenDayDialog by viewModel.showOpenDayDialog.collectAsStateWithLifecycle()
    val showCloseDayDialog by viewModel.showCloseDayDialog.collectAsStateWithLifecycle()
    val showShiftReceiptDialog by viewModel.showShiftReceiptDialog.collectAsStateWithLifecycle()
    val currentViewingShift by viewModel.currentViewingShift.collectAsStateWithLifecycle()

    if (showOpenDayDialog) {
        OpenDayDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showOpenDayDialog.value = false }
        )
    }

    if (showCloseDayDialog) {
        CloseDayDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showCloseDayDialog.value = false }
        )
    }

    val viewingShift = currentViewingShift
    if (showShiftReceiptDialog && viewingShift != null) {
        ShiftReceiptDialog(
            shift = viewingShift,
            viewModel = viewModel,
            onDismiss = { viewModel.showShiftReceiptDialog.value = false }
        )
    }

    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val pendingIncomingCount by viewModel.pendingIncomingCount.collectAsStateWithLifecycle()
    val isAdmin = loggedInUser?.isAdmin == true
    val floatingNavItems = remember(isAdmin, pendingIncomingCount) {
        buildPrimaryFloatingNavItems(
            isAdmin = isAdmin,
            pendingStockCount = pendingIncomingCount
        )
    }
    val showFloatingNav = shouldShowFloatingNavBar(currentScreen)

    WavyBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent
            ) {
                when (currentScreen) {
                    Screen.LOGIN -> if (LicenseManager.ENABLE_LOGIN_INTERFACE) LoginScreen(viewModel) else DashboardScreen(viewModel)
                    Screen.ADMIN -> DashboardScreen(viewModel)
                    Screen.DASHBOARD -> DashboardScreen(viewModel)
                    Screen.PRODUK -> ProductManagementScreen(viewModel)
                    Screen.STOK -> com.example.ui.StockManagementScreen(viewModel)
                    Screen.KATEGORI -> CategoryManagementScreen(viewModel)
                    Screen.PELANGGAN -> DashboardScreen(viewModel)
                    Screen.PENGELUARAN -> DashboardScreen(viewModel)
                    Screen.PROMO -> PromoManagementScreen(viewModel)
                    Screen.TRANSAKSI_BILLING -> BillingScreen(viewModel)
                    Screen.TRANSAKSI_HISTORY -> TransactionHistoryScreen(viewModel)
                    Screen.TRANSAKSI_SUCCESS -> TransactionSuccessScreen(viewModel)
                    Screen.LAPORAN -> LaporanScreen(viewModel)
                    Screen.BACKUP -> BackupScreen(viewModel)
                    Screen.PENGATURAN -> SettingsScreen(viewModel)
                    Screen.AUDIT_LOG -> com.example.ui.AuditLogScreen(viewModel)
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showFloatingNav,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(160)
                ) + fadeOut(tween(140)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FloatingCapsuleNavBar(
                    items = floatingNavItems,
                    currentScreen = currentScreen,
                    onSelect = { item ->
                        if (item.screen == Screen.DASHBOARD) {
                            viewModel.resetNavigationToDashboard()
                        } else if (currentScreen != item.screen) {
                            viewModel.navigateTo(item.screen)
                        }
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------
// 1. DASHBOARD SCREEN
// ----------------------------------------------------
@Composable
fun DashboardScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val todaySales by viewModel.todaySalesSum.collectAsStateWithLifecycle()
    val todayExpenses by viewModel.todayExpensesSum.collectAsStateWithLifecycle()
    val todayTxCount by viewModel.todayTransactionsCount.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val connectedPrinterName by viewModel.connectedPrinterName.collectAsStateWithLifecycle()
    val shiftState by viewModel.currentShiftState.collectAsStateWithLifecycle()

    var currentRealtimeClock by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val sdf = java.text.SimpleDateFormat("EEEE, dd MMM yyyy • HH:mm:ss", java.util.Locale("id", "ID"))
        while (true) {
            currentRealtimeClock = sdf.format(java.util.Date())
            kotlinx.coroutines.delay(1000)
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
                    // Landscape split layout: Left side displays Fitur Utama prominently at top!
                    Row(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp)
                                .padding(bottom = 160.dp)
                                .navigationBarsPadding()
                        ) {
                            DashboardFiturUtamaSection(viewModel = viewModel, isLandscape = true)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp)
                                .padding(bottom = 160.dp)
                                .navigationBarsPadding()
                        ) {
                        DashboardUserHeader(loggedInUser = loggedInUser, viewModel = viewModel)
                        DashboardBluetoothBar(
                            connectedPrinterName = connectedPrinterName,
                            onConnectClick = { showBluetoothDialog = true }
                        )
                        DashboardShiftController(
                            currentRealtimeClock = currentRealtimeClock,
                            storeConfig = storeConfig,
                            shiftState = shiftState,
                            onOpenShift = { viewModel.requestOpenDay() },
                            onCloseShift = { viewModel.requestCloseDay(isOverdue = shiftState == ShiftState.OVERDUE_NEED_CLOSE) }
                        )
                        DashboardTodayOmzet(todaySales = todaySales, todayTxCount = todayTxCount)
                        DashboardIncomingStockAlert(viewModel = viewModel)
                        DashboardStockOpnameQuickCard(viewModel = viewModel)
                        DashboardLowStockWarning(products = products)
                        DashboardStoreBranding(storeConfig = storeConfig)
                    }
                }
            } else {
                // Portrait layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    DashboardUserHeader(loggedInUser = loggedInUser, viewModel = viewModel)
                    DashboardBluetoothBar(
                        connectedPrinterName = connectedPrinterName,
                        onConnectClick = { showBluetoothDialog = true }
                    )
                    DashboardStoreBranding(storeConfig = storeConfig)
                    DashboardShiftController(
                        currentRealtimeClock = currentRealtimeClock,
                        storeConfig = storeConfig,
                        shiftState = shiftState,
                        onOpenShift = { viewModel.requestOpenDay() },
                        onCloseShift = { viewModel.requestCloseDay(isOverdue = shiftState == ShiftState.OVERDUE_NEED_CLOSE) }
                    )
                    DashboardLowStockWarning(products = products)
                    DashboardTodayOmzet(todaySales = todaySales, todayTxCount = todayTxCount)
                    DashboardIncomingStockAlert(viewModel = viewModel)
                    DashboardStockOpnameQuickCard(viewModel = viewModel)
                    DashboardFiturUtamaSection(viewModel = viewModel, isLandscape = false)
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(164.dp)
                    )
                }
            }
        }

            // Floating capsule TRANSAKSI action positioned smoothly above the floating nav bar
            Button(
                onClick = {
                    when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> {
                            Toast.makeText(context, "⚠️ Kasir lupa tutup hari kemarin! Wajib lakukan Tutup Hari / Collection terlebih dahulu.", Toast.LENGTH_LONG).show()
                            viewModel.requestCloseDay(isOverdue = true)
                        }
                        ShiftState.CLOSED_NEED_OPEN -> {
                            Toast.makeText(context, "Buka kasir terlebih dahulu untuk melakukan transaksi!", Toast.LENGTH_SHORT).show()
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
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFF004D40).copy(alpha = 0.25f),
                        spotColor = Color(0xFF007A7E).copy(alpha = 0.35f)
                    )
                    .testTag("transaksi_main_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF007A7E),
                    contentColor = Color.White
                ),
                shape = CircleShape,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PointOfSale,
                    contentDescription = "Billing",
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "TRANSAKSI",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun DashboardUserHeader(loggedInUser: AppUser?, viewModel: CashierViewModel) {
    val context = LocalContext.current
    val licenseInfo by viewModel.licenseInfo.collectAsStateWithLifecycle()
    val remainingDays = licenseInfo.remainingDays
    val status = licenseInfo.status

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Logo profil samping kiri tulisan kasir1 - Klik 3x untuk membuka dialog PIN
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (loggedInUser?.isAdmin == true) Color(0xFFE0F2F1) else Color(0xFFE1F5FE))
                        .clickable {
                            val now = System.currentTimeMillis()
                            if (now - lastClickTime < 1500L) {
                                clickCount += 1
                            } else {
                                clickCount = 1
                            }
                            lastClickTime = now

                            if (clickCount >= 3) {
                                clickCount = 0
                                showAdminPinDialog = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (loggedInUser?.isAdmin == true) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                        contentDescription = "User profile",
                        tint = if (loggedInUser?.isAdmin == true) Color(0xFF004D40) else Color(0xFF0288D1),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = loggedInUser?.username ?: if (loggedInUser?.isAdmin == true) "Admin Toko" else "Kasir 1",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF1D1B20)
                        )

                        // Status Badge next to user name
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (loggedInUser?.isAdmin == true) Color(0xFF004D40) else Color(0xFF0288D1)
                        ) {
                            Text(
                                text = if (loggedInUser?.isAdmin == true) "ADMIN" else "KASIR",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        // Network Status Pill
                        val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOnline) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                            border = BorderStroke(0.6.dp, if (isOnline) Color(0xFF81C784) else Color(0xFFFFB74D))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) Color(0xFF2E7D32) else Color(0xFFE65100))
                                )
                                Text(
                                    text = if (isOnline) "Online" else "Offline",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOnline) Color(0xFF2E7D32) else Color(0xFFE65100)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (loggedInUser?.isAdmin == true) "Akses Penuh: Monitoring & Verifikasi Stok" else "Akses Kasir: Transaksi, Cetak & Input Stok",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (loggedInUser?.isAdmin == true) Color(0xFF004D40) else Color(0xFF0288D1)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val isSyncing by viewModel.isFirebaseSyncing.collectAsStateWithLifecycle()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF007A7E)
                        ) {
                            Text(
                                text = "Versi App v1.8",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isSyncing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.8.dp,
                                    color = Color(0xFF007A7E)
                                )
                                Text(
                                    text = "Sinkron...",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF007A7E)
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Ter-update (Cloud Real-time)",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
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
                    title = { Text("Verifikasi Akses Admin", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Masukkan PIN Admin untuk beralih ke hak akses Administrator.", fontSize = 13.sp)
                            OutlinedTextField(
                                value = adminPinInput,
                                onValueChange = { adminPinInput = it },
                                label = { Text("PIN Admin") },
                                placeholder = { Text("Masukkan 6 digit PIN Admin") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                isError = pinError != null,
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                        ) {
                            Text("Buka Akses")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showAdminPinDialog = false
                            adminPinInput = ""
                            pinError = null
                        }) {
                            Text("Batal")
                        }
                    }
                )
            }

            // Role Switch Button on Right (Hanya tampil saat Admin untuk ganti ke Kasir, Tersembunyi saat Kasir)
            val isAdmin = loggedInUser?.isAdmin == true
            if (isAdmin) {
                OutlinedButton(
                    onClick = {
                        viewModel.switchToKasir()
                        Toast.makeText(context, "Beralih ke Akun Kasir", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(30.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF007A7E)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Ganti Kasir",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardBluetoothBar(connectedPrinterName: String?, onConnectClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Card(
            onClick = onConnectClick,
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (connectedPrinterName != null) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = "Bluetooth Status",
                    tint = if (connectedPrinterName != null) Color(0xFF2E7D32) else Color(0xFFE65100),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (connectedPrinterName != null) "Printer Terhubung" else "Printer Terputus",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (connectedPrinterName != null) Color(0xFF2E7D32) else Color(0xFFE65100)
                    )
                    Text(
                        text = connectedPrinterName ?: "Hubungkan Printer Kasir",
                        fontSize = 10.sp,
                        color = if (connectedPrinterName != null) Color(0xFF1B5E20) else Color(0xFFE65100)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardStoreBranding(storeConfig: StoreConfig) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF5F5)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = "Store",
                        tint = Color(0xFF007A7E),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = storeConfig.storeName.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF1D1B20)
                    )
                    Text(
                        text = storeConfig.storeAddress,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF007A7E)
                    )
                }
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
    val cardColor = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> Color(0xFFFFEBEE)
        ShiftState.CLOSED_NEED_OPEN -> Color(0xFFFFF8E1)
        ShiftState.OPEN_TODAY -> Color(0xFFEAF5F5)
    }
    val cardBorder = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> BorderStroke(1.5.dp, Color(0xFFE53935))
        ShiftState.CLOSED_NEED_OPEN -> BorderStroke(1.dp, Color(0xFFFFD54F))
        ShiftState.OPEN_TODAY -> BorderStroke(1.dp, Color(0xFFB2DFDB))
    }
    val circleColor = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> Color(0xFFFFCDD2)
        ShiftState.CLOSED_NEED_OPEN -> Color(0xFFFFECB3)
        ShiftState.OPEN_TODAY -> Color(0xFFD2ECEC)
    }
    val iconVector = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> Icons.Default.Warning
        ShiftState.CLOSED_NEED_OPEN -> Icons.Default.Schedule
        ShiftState.OPEN_TODAY -> Icons.Default.CheckCircle
    }
    val iconTint = when (shiftState) {
        ShiftState.OVERDUE_NEED_CLOSE -> Color(0xFFD32F2F)
        ShiftState.CLOSED_NEED_OPEN -> Color(0xFFF57F17)
        ShiftState.OPEN_TODAY -> Color(0xFF007A7E)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(circleColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = "Status Shift",
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> {
                            Text(
                                text = "⚠️ LUPA TUTUP HARI!",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = Color(0xFFC62828)
                            )
                            val shiftDateText = if (storeConfig.shiftStartDate.isNotBlank()) storeConfig.shiftStartDate else "kemarin"
                            Text(
                                text = "Shift $shiftDateText belum ditutup • Transaksi Dikunci",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB71C1C)
                            )
                        }
                        ShiftState.CLOSED_NEED_OPEN -> {
                            Text(
                                text = if (currentRealtimeClock.isNotEmpty()) currentRealtimeClock else "Kasir Tutup",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF1D1B20)
                            )
                            Text(
                                text = "Belum Buka Hari Ini • Wajib Buka Hari",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE65100)
                            )
                        }
                        ShiftState.OPEN_TODAY -> {
                            Text(
                                text = if (currentRealtimeClock.isNotEmpty()) currentRealtimeClock else "Shift Aktif",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF1D1B20)
                            )
                            val openedByText = storeConfig.shiftOpenedBy.ifBlank { storeConfig.ownerName }
                            Text(
                                text = "$openedByText • Modal: ${formatRupiah(storeConfig.shiftStartingCash)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> onCloseShift()
                        ShiftState.CLOSED_NEED_OPEN -> onOpenShift()
                        ShiftState.OPEN_TODAY -> onCloseShift()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> Color(0xFF007A7E)
                        ShiftState.CLOSED_NEED_OPEN -> Color(0xFF007A7E)
                        ShiftState.OPEN_TODAY -> Color(0xFFD2ECEC)
                    },
                    contentColor = when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> Color.White
                        ShiftState.CLOSED_NEED_OPEN -> Color.White
                        ShiftState.OPEN_TODAY -> Color(0xFF004D40)
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = when (shiftState) {
                        ShiftState.OVERDUE_NEED_CLOSE -> "Tutup Hari Sekarang"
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
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0F2F1)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = Color(0xFF007A7E),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Buka Hari (Open Shift)", fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text(todayFormatted, fontSize = 12.sp, color = Color.Gray)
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Setiap hari wajib Buka Hari untuk memulai sesi transaksi baru dan mencatat modal awal kas.",
                            fontSize = 11.sp,
                            color = Color(0xFF166534)
                        )
                    }
                }

                OutlinedTextField(
                    value = openedByName,
                    onValueChange = { openedByName = it },
                    label = { Text("Nama Petugas Kasir") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF007A7E)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = startingCashText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }
                        startingCashText = clean
                    },
                    label = { Text("Modal Kas Awal di Laci (Wajib)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = Color(0xFF007A7E)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Text("Pilihan Cepat Modal Kas:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickAmounts.forEach { amt ->
                        val isSelected = (startingCashText.toDoubleOrNull() ?: -1.0) == amt
                        FilterChip(
                            selected = isSelected,
                            onClick = { startingCashText = amt.toLong().toString() },
                            label = { Text(if (amt == 0.0) "Rp 0" else formatRupiah(amt)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Buka Kasir (Opsional)") },
                    placeholder = { Text("Misal: Pecahan uang kembalian Rp 5rb & Rp 2rb") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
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
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E), contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka Hari & Siap Transaksi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                Text("Batal")
            }
        },
        shape = RoundedCornerShape(20.dp)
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
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isOverdue) Color(0xFFFFCDD2) else Color(0xFFD2ECEC)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOverdue) Icons.Default.Warning else Icons.Default.PointOfSale,
                        contentDescription = null,
                        tint = if (isOverdue) Color(0xFFD32F2F) else Color(0xFF007A7E),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isOverdue) "⚠️ Tutup Hari Kemarin (Collection)" else "Tutup Hari & Settlement",
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = if (isOverdue) Color(0xFFC62828) else Color(0xFF1D1B20)
                    )
                    Text("Rekonsiliasi transaksi tanggal buka hari", fontSize = 11.sp, color = Color.Gray)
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
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        border = BorderStroke(1.5.dp, Color(0xFFE53935)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "⛔ KASIR LUPA TUTUP HARI!",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = Color(0xFFC62828)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Shift dibuka pada $openTimeFormatted dan belum ditutup. Sesuai SOP toko, kasir wajib melakukan Tutup Hari / Collection dan mencetak struk transaksi tanggal tersebut sebelum dapat bertransaksi hari ini.",
                                fontSize = 11.sp,
                                color = Color(0xFFB71C1C)
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Waktu Buka Hari:", fontSize = 11.sp, color = Color.Gray)
                            Text(openTimeFormatted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Petugas Buka:", fontSize = 11.sp, color = Color.Gray)
                            Text(summary.openedBy.ifBlank { "Kasir" }, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Divider(modifier = Modifier.padding(vertical = 2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Transaksi:", fontSize = 12.sp)
                            Text("${summary.totalTransactions} Tx (${summary.totalItemsSold} Barang)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Omzet Penjualan:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(formatRupiah(summary.totalSales), fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF007A7E))
                        }
                        Divider(modifier = Modifier.padding(vertical = 2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• Penjualan Tunai (Cash):", fontSize = 11.sp, color = Color.DarkGray)
                            Text(formatRupiah(summary.cashSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• Pembayaran QRIS:", fontSize = 11.sp, color = Color.DarkGray)
                            Text(formatRupiah(summary.qrisSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• Transfer Bank:", fontSize = 11.sp, color = Color.DarkGray)
                            Text(formatRupiah(summary.transferSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (summary.debtSales > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Piutang / Bon:", fontSize = 11.sp, color = Color.DarkGray)
                                Text(formatRupiah(summary.debtSales), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (summary.totalExpenses > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Total Pengeluaran Kas:", fontSize = 11.sp, color = Color(0xFFC62828))
                                Text("-${formatRupiah(summary.totalExpenses)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                            }
                        }
                        if (summary.soldProducts.isNotEmpty()) {
                            Divider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Detail Produk Terjual (${summary.soldProducts.size} item):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF007A7E)
                            )
                            summary.soldProducts.forEach { prod ->
                                val nameWithVariant = if (prod.variantName.isNotBlank()) {
                                    "${prod.productName} (${prod.variantName})"
                                } else {
                                    prod.productName
                                }
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(nameWithVariant, fontSize = 11.sp, color = Color.DarkGray, modifier = Modifier.weight(1f))
                                        Text(formatRupiah(prod.totalAmount), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text("  ${prod.quantity} x ${formatRupiah(prod.price)}", fontSize = 10.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Modal Kas Awal:", fontSize = 11.sp, color = Color(0xFF004D40))
                            Text(formatRupiah(summary.startingCash), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kas Fisik Seharusnya:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF004D40))
                            Text(
                                formatRupiah(summary.expectedCash),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF004D40)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = closedByName,
                    onValueChange = { closedByName = it },
                    label = { Text("Petugas Kasir Tutup") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF007A7E)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = actualCashText,
                    onValueChange = { input ->
                        actualCashText = input.filter { it.isDigit() }
                    },
                    label = { Text("Uang Fisik Aktual di Laci (Dihitung)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = Color(0xFF007A7E)) },
                    trailingIcon = {
                        TextButton(onClick = { actualCashText = summary.expectedCash.toLong().toString() }) {
                            Text("Samakan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                val diffCardColor = when {
                    cashDifference == 0.0 -> Color(0xFFE8F5E9)
                    cashDifference > 0.0 -> Color(0xFFE3F2FD)
                    else -> Color(0xFFFFEBEE)
                }
                val diffTextColor = when {
                    cashDifference == 0.0 -> Color(0xFF2E7D32)
                    cashDifference > 0.0 -> Color(0xFF1565C0)
                    else -> Color(0xFFC62828)
                }
                val diffIcon = when {
                    cashDifference == 0.0 -> Icons.Default.CheckCircle
                    cashDifference > 0.0 -> Icons.Default.AddCircle
                    else -> Icons.Default.Error
                }
                val diffText = when {
                    cashDifference == 0.0 -> "✅ Uang Kas Pas (Sesuai Rp 0)"
                    cashDifference > 0.0 -> "ℹ️ Uang Kas Lebih (+${formatRupiah(cashDifference)})"
                    else -> "⚠️ Uang Kas Kurang (-${formatRupiah(-cashDifference)})"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = diffCardColor),
                    shape = RoundedCornerShape(12.dp)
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
                    shape = RoundedCornerShape(12.dp)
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
                    containerColor = Color(0xFF007A7E),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tutup Hari & Keluar Struk", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                Text("Tutup")
            }
        },
        shape = RoundedCornerShape(20.dp)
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

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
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
                            color = Color(0xFF1D1B20)
                        )
                        if (storeConfig.storeAddress.isNotBlank()) {
                            Text(
                                text = storeConfig.storeAddress,
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "================================",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "STRUK TUTUP HARI / SETTLEMENT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF007A7E)
                        )
                        Text(
                            text = "REKAP TRANSAKSI HARIAN",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = Color.DarkGray
                        )
                        Text(
                            text = "================================",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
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
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )

                        ShiftReceiptLine(label = "Total Transaksi", value = "${shift.totalTransactions} Tx")
                        ShiftReceiptLine(label = "Total Qty Barang", value = "${shift.totalItemsSold} Pcs")
                        ShiftReceiptLine(label = "TOTAL OMZET", value = formatRupiah(shift.totalSales), isBold = true)

                        Text(
                            text = "--------------------------------",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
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
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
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
                                color = Color(0xFF007A7E)
                            )
                            if (!isLoadingItems && soldItems.isNotEmpty()) {
                                Text(
                                    text = "${soldItems.size} Jenis",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))

                        if (isLoadingItems) {
                            Text(
                                text = "Memuat rincian produk...",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        } else if (soldItems.isEmpty()) {
                            Text(
                                text = "(Tidak ada produk terjual)",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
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
                                        color = Color(0xFF1D1B20)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "  ${item.quantity} x ${formatRupiah(item.price)}",
                                            fontSize = 10.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = formatRupiah(item.totalAmount),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF1D1B20)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "--------------------------------",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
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
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )
                            ShiftReceiptLine(label = "Catatan", value = shift.notes)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "================================",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "STATUS: SUDAH TUTUP HARI",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFF2E7D32)
                        )
                        Text(
                            text = "Dicetak: ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())}",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        viewModel.printShiftCloseReceipt(shift, context)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E), contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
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
                        val sendIntent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Bagikan Struk Tutup Hari"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan Struk (WhatsApp / Teks)")
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold, color = Color.Gray)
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
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            color = if (isBold) Color.Black else Color.DarkGray,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            color = if (isBold) Color(0xFF007A7E) else Color.Black,
            fontWeight = if (isBold) FontWeight.Black else FontWeight.Medium
        )
    }
}

@Composable
fun DashboardLowStockWarning(products: List<Product>) {
    val lowStockProducts = products.filter { it.stockQuantity <= 5 }
    if (lowStockProducts.isNotEmpty()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .border(
                    width = 1.5.dp,
                    color = Color(0xFFC62828).copy(alpha = 0.4f),
                    shape = RoundedCornerShape(20.dp)
                ),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Peringatan Stok",
                        tint = Color(0xFFC62828),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PERINGATAN STOK TIPIS!",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = Color(0xFFC62828),
                        letterSpacing = 0.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ada ${lowStockProducts.size} produk stok <= 5:",
                    fontSize = 11.sp,
                    color = Color.DarkGray,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                color = Color.Black
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFFCDD2))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Sisa: ${prod.stockQuantity}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }
                    }
                    if (lowStockProducts.size > 3) {
                        Text(
                            text = "...dan ${lowStockProducts.size - 3} produk lainnya",
                            fontSize = 10.sp,
                            color = Color.Gray,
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFD2ECEC)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL OMZET HARI INI",
                    color = Color(0xFF004D40),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF80CBC4))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LIVE",
                        color = Color(0xFF004D40),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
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

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "Rp",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF004D40).copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 4.dp, end = 4.dp)
                )
                Text(
                    text = integerPart,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF004D40),
                    letterSpacing = (-1.5).sp
                )
                Text(
                    text = fractionPart,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF004D40),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                    Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFF007A7E)).border(1.5.dp, Color(0xFFD2ECEC), CircleShape))
                    Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFF26A69A)).border(1.5.dp, Color(0xFFD2ECEC), CircleShape))
                    Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFF80CBC4)).border(1.5.dp, Color(0xFFD2ECEC), CircleShape))
                }
                Text(
                    text = "+$todayTxCount Transaksi baru hari ini",
                    color = Color(0xFF004D40),
                    fontSize = 11.sp,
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
        Card(
            onClick = { viewModel.navigateTo(Screen.STOK) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, Color(0xFFFFA000))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFECB3)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Verifikasi Stok Barang Masuk!",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFFBF360C)
                        )
                        Text(
                            text = "Ada $pendingIncomingCount pengajuan stok baru dari Kasir menunggu persetujuan Anda.",
                            fontSize = 11.sp,
                            color = Color(0xFF5D4037)
                        )
                    }
                }
                Button(
                    onClick = { viewModel.navigateTo(Screen.STOK) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Verifikasi", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DashboardStockOpnameQuickCard(viewModel: CashierViewModel) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    if (loggedInUser?.isAdmin == true) {
        Card(
            onClick = { viewModel.navigateTo(Screen.STOK) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF007A7E).copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF007A7E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Rekomendasi Stok Opname",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF004D40)
                        )
                        Text(
                            text = "Audit fisik cerdas: pantau barang fast-moving, stok kritis & nilai aset.",
                            fontSize = 11.sp,
                            color = Color(0xFF004D40).copy(alpha = 0.8f)
                        )
                    }
                }
                Button(
                    onClick = { viewModel.navigateTo(Screen.STOK) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(34.dp)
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

    Text(
        text = if (isAdmin) "FITUR UTAMA (ADMINISTRATOR)" else "FITUR UTAMA (KASIR)",
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        color = Color(0xFF004D40),
        letterSpacing = 2.sp,
        modifier = Modifier.padding(start = 16.dp, top = if (isLandscape) 4.dp else 12.dp, bottom = 8.dp)
    )

    val featureList = if (isAdmin) {
        listOf(
            FeatureItem("Stok & Opname", Icons.Default.FactCheck, Screen.STOK, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Log Aktivitas", Icons.Default.HistoryEdu, Screen.AUDIT_LOG, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Produk", Icons.Default.ShoppingBag, Screen.PRODUK, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Laporan", Icons.Default.Assessment, Screen.LAPORAN, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Riwayat Tx", Icons.Default.ReceiptLong, Screen.TRANSAKSI_HISTORY, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Kategori", Icons.Default.Label, Screen.KATEGORI, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Promo", Icons.Default.LocalOffer, Screen.PROMO, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Pengaturan", Icons.Default.Settings, Screen.PENGATURAN, Color(0xFF007A7E), Color(0xFFE0F2F1))
        )
    } else {
        listOf(
            FeatureItem("Kelola & Edit Stok", Icons.Default.Inventory, Screen.STOK, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Riwayat & Cetak", Icons.Default.ReceiptLong, Screen.TRANSAKSI_HISTORY, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Cetak Laporan", Icons.Default.Print, Screen.LAPORAN, Color(0xFF007A7E), Color(0xFFE0F2F1)),
            FeatureItem("Katalog Produk", Icons.Default.ShoppingBag, Screen.PRODUK, Color(0xFF007A7E), Color(0xFFE0F2F1))
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        val columnsCount = if (isLandscape) {
            if (maxWidth >= 450.dp) 3 else 2
        } else {
            if (maxWidth >= 600.dp) 3 else 2
        }
        val chunkedFeatures = featureList.chunked(columnsCount)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chunkedFeatures.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val itemStats = when (item.title) {
                            "Stok & Verifikasi" -> if (pendingIncomingCount > 0) "$pendingIncomingCount Perlu Verifikasi!" else "Monitoring & Verifikasi"
                            "Input Stok Baru" -> "Penerimaan Barang"
                            "Riwayat & Cetak" -> "Cetak Ulang Nota"
                            "Cetak Laporan" -> "Laporan Penjualan"
                            "Katalog Produk" -> "Lihat Daftar (View)"
                            "Produk" -> "Kelola Katalog & Harga"
                            "Stok" -> "Cek Stok Rendah"
                            "Kategori" -> "Atur Kelompok"
                            "Promo" -> "Diskon 10% - 50%"
                            "Laporan" -> "PDF Grafis & Laba"
                            "Riwayat Tx" -> "Arsip Jurnal"
                            "Pengaturan" -> "Toko & Settings"
                            else -> ""
                        }
                        Card(
                            onClick = { viewModel.navigateTo(item.screen) },
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFF007A7E).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (isLandscape) 10.dp else 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isLandscape) 36.dp else 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(item.bgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.iconColor,
                                        modifier = Modifier.size(if (isLandscape) 20.dp else 22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.title,
                                            fontSize = if (isLandscape) 12.sp else 13.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF111D1D)
                                        )
                                        if (item.title == "Stok & Verifikasi" && pendingIncomingCount > 0) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFE65100),
                                                modifier = Modifier.size(16.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = pendingIncomingCount.toString(),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = itemStats,
                                        fontSize = if (isLandscape) 9.sp else 10.sp,
                                        color = if (item.title == "Stok & Verifikasi" && pendingIncomingCount > 0) Color(0xFFE65100) else Color(0xFF007A7E),
                                        fontWeight = FontWeight.SemiBold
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
fun SummaryCard(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .padding(4.dp)
            .border(
                width = 1.dp,
                color = Color(0xFF007A7E).copy(alpha = 0.12f),
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF007A7E),
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF111D1D),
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

// ----------------------------------------------------
// 2. PRODUCT MANAGEMENT SCREEN
// ----------------------------------------------------
@Composable
fun ProductManagementScreen(viewModel: CashierViewModel) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val isAdmin = loggedInUser?.isAdmin == true

    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allVariants by viewModel.allVariants.collectAsStateWithLifecycle()
    val allToppings by viewModel.allToppings.collectAsStateWithLifecycle()
    val productSalesStats by viewModel.productSalesStats.collectAsStateWithLifecycle()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var selectedProductForVariants by remember { mutableStateOf<Product?>(null) }
    var showToppingManagerDialog by remember { mutableStateOf(false) }

    var showAdminPinDialog by remember { mutableStateOf(false) }
    var adminPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    if (showAdminPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showAdminPinDialog = false
                adminPinInput = ""
                pinError = null
            },
            title = { Text("Akses Khusus Admin", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pengubahan produk dan harga hanya dapat dilakukan oleh Admin. Masukkan PIN Admin untuk melanjutkan.", fontSize = 13.sp)
                    OutlinedTextField(
                        value = adminPinInput,
                        onValueChange = { adminPinInput = it },
                        label = { Text("PIN Admin") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = pinError != null,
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
                                showAddDialog = true
                                Toast.makeText(context, "Akses Admin Aktif", Toast.LENGTH_SHORT).show()
                            } else {
                                pinError = err ?: "PIN Admin salah!"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Buka Akses")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAdminPinDialog = false
                    adminPinInput = ""
                    pinError = null
                }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            OptTopBar(
                title = "Kelola Produk",
                onBack = { viewModel.navigateBack() }
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Color(0xFF007A7E),
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah")
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Search Bar & Filters
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                placeholder = { Text("Cari Produk / SKU...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            )

            // Category Filter Dropdown & Kelola Topping Action
            var categoryDropdownExpanded by remember { mutableStateOf(false) }
            val currentCatName = if (selectedCategoryId == null) "Semua Kategori" else categories.find { it.id == selectedCategoryId }?.name ?: "Kategori"

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { categoryDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFEAF5F5),
                            contentColor = Color(0xFF004D40)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF007A7E))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF007A7E))
                                Text("Filter: $currentCatName", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF007A7E))
                        }
                    }

                    DropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.9f).background(Color.White)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Semua Kategori",
                                    fontWeight = if (selectedCategoryId == null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedCategoryId == null) Color(0xFF007A7E) else Color.Unspecified
                                )
                            },
                            onClick = {
                                selectedCategoryId = null
                                categoryDropdownExpanded = false
                            }
                        )
                        HorizontalDivider()
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        cat.name,
                                        fontWeight = if (selectedCategoryId == cat.id) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedCategoryId == cat.id) Color(0xFF007A7E) else Color.Unspecified
                                    )
                                },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (isAdmin) {
                    FilledTonalButton(
                        onClick = { showToppingManagerDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFFE0F2F1),
                            contentColor = Color(0xFF00695C)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Topping (${allToppings.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Products list
            val filteredList = products.filter {
                (selectedCategoryId == null || it.categoryId == selectedCategoryId) &&
                (it.name.contains(searchQuery, ignoreCase = true) || it.sku.contains(searchQuery, ignoreCase = true))
            }

            if (filteredList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Tidak ada produk. Tambahkan baru!", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredList) { prod ->
                        val catName = categories.find { it.id == prod.categoryId }?.name ?: "Tanpa Kategori"
                        val prodVariants = allVariants.filter { it.productId == prod.id }
                        var showEditDialogForProd by remember { mutableStateOf(false) }

                        Card(
                            onClick = { showEditDialogForProd = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("SKU: ${prod.sku}", fontSize = 11.sp, color = Color.Gray)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Kategori: $catName", fontSize = 11.sp, color = Color(0xFF007A7E))
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatRupiah(prod.price),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF007A7E)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val displayStock = if (prodVariants.isNotEmpty()) prodVariants.sumOf { it.stockQuantity } else prod.stockQuantity
                                        val soldQty = productSalesStats[prod.id] ?: 0
                                        Text(
                                            text = if (prodVariants.isNotEmpty()) "Stok: $displayStock (${prodVariants.size} Varian) • Terjual: $soldQty" else "Stok: $displayStock • Terjual: $soldQty",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (displayStock <= 5) Color.Red else Color.Gray
                                        )
                                    }
                                }

                                // Variant summary & direct action for Admin
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = Color(0xFFF5F5F5), thickness = 1.dp)
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (prodVariants.isNotEmpty()) {
                                        val totalVarStock = prodVariants.sumOf { it.stockQuantity }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = null,
                                                tint = Color(0xFF007A7E),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (prodVariants.size > 1) "${prodVariants.size} Varian Rasa (Total: $totalVarStock Unit)" else "1 Varian Rasa (Total: $totalVarStock Unit)",
                                                fontSize = 11.sp,
                                                color = Color(0xFF007A7E),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Belum ada varian rasa",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }

                                    if (isAdmin) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFFFF3E0),
                                            modifier = Modifier.clickable {
                                                selectedProductForVariants = prod
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Kelola Varian",
                                                    tint = Color(0xFFE65100),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Kelola Varian",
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

                        // Product Detail or Edit Dialog
                        if (showEditDialogForProd) {
                            if (isAdmin) {
                                ProductFormDialog(
                                    isEdit = true,
                                    initialProduct = prod,
                                    categories = categories,
                                    variants = allVariants.filter { it.productId == prod.id },
                                    onDismiss = { showEditDialogForProd = false },
                                    onConfirm = { updated ->
                                        viewModel.updateProduct(updated)
                                        showEditDialogForProd = false
                                    },
                                    onDelete = {
                                        viewModel.deleteProduct(prod)
                                        showEditDialogForProd = false
                                    }
                                )
                            } else {
                                ProductReadOnlyDetailDialog(
                                    product = prod,
                                    categoryName = catName,
                                    variants = allVariants.filter { it.productId == prod.id },
                                    soldCount = productSalesStats[prod.id] ?: 0,
                                    onDismiss = { showEditDialogForProd = false },
                                    onEditStockClicked = {
                                        viewModel.navigateTo(Screen.STOK)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Product Dialog (Admin Only)
    if (showAddDialog && isAdmin) {
        ProductFormDialog(
            isEdit = false,
            initialProduct = null,
            categories = categories,
            onDismiss = { showAddDialog = false },
            onConfirm = { newProd ->
                viewModel.addProduct(newProd.name, newProd.price, newProd.stockQuantity, newProd.categoryId, newProd.sku)
                showAddDialog = false
            }
        )
    }

    // Admin Variant Manager Dialog
    val selProdForVars = selectedProductForVariants
    if (selProdForVars != null && isAdmin) {
        AdminVariantManagerDialog(
            product = selProdForVars,
            variants = allVariants.filter { it.productId == selProdForVars.id },
            viewModel = viewModel,
            onDismiss = { selectedProductForVariants = null }
        )
    }

    // Admin Topping Manager Dialog
    if (showToppingManagerDialog && isAdmin) {
        AdminToppingManagerDialog(
            toppings = allToppings,
            viewModel = viewModel,
            onDismiss = { showToppingManagerDialog = false }
        )
    }
}

@Composable
fun ProductReadOnlyDetailDialog(
    product: Product,
    categoryName: String,
    variants: List<ProductVariant> = emptyList(),
    soldCount: Int = 0,
    onDismiss: () -> Unit,
    onEditStockClicked: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = Color(0xFF007A7E)
                )
                Text(
                    text = "Detail Produk",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(0.8.dp, Color(0xFFE0E0E0))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReadOnlyDetailRow("Nama Produk", product.name)
                        ReadOnlyDetailRow("Kode SKU", product.sku.ifBlank { "-" })
                        ReadOnlyDetailRow("Kategori", categoryName)
                        ReadOnlyDetailRow("Harga Jual", formatRupiah(product.price))
                        ReadOnlyDetailRow("Total Terjual", "$soldCount Unit")
                        val effectiveStock = if (variants.isNotEmpty()) variants.sumOf { it.stockQuantity } else product.stockQuantity
                        ReadOnlyDetailRow(
                            "Stok Fisik",
                            if (variants.isNotEmpty()) "$effectiveStock Unit (${variants.size} Varian Terakumulasi)" else "${product.stockQuantity} Unit"
                        )
                    }
                }

                if (variants.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(0.8.dp, Color(0xFFBBEFDB))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Pilihan Rasa / Varian (${variants.size}):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF007A7E)
                            )
                            variants.forEach { v ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(v.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1D1B20))
                                        if (v.priceAdjustment > 0.0) {
                                            Text("+${formatRupiah(v.priceAdjustment)}", fontSize = 10.sp, color = Color(0xFF007A7E))
                                        }
                                    }
                                    Surface(
                                        color = if (v.stockQuantity > 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (v.stockQuantity > 0) "Stok: ${v.stockQuantity}" else "Habis",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (v.stockQuantity > 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onEditStockClicked != null) {
                    Button(
                        onClick = {
                            onDismiss()
                            onEditStockClicked()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ajukan Koreksi Stok")
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E))
                ) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun ReadOnlyDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
        Text(value, fontSize = 13.sp, color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ProductFormDialog(
    isEdit: Boolean,
    initialProduct: Product?,
    categories: List<Category>,
    variants: List<ProductVariant> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (Product) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val hasVariants = variants.isNotEmpty()
    val accumulatedVariantStock = if (hasVariants) variants.sumOf { it.stockQuantity } else 0
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var priceStr by remember { mutableStateOf(initialProduct?.price?.toInt()?.toString() ?: "") }
    var stockStr by remember { mutableStateOf(if (hasVariants) accumulatedVariantStock.toString() else (initialProduct?.stockQuantity?.toString() ?: "")) }
    var selectedCatId by remember { mutableStateOf(initialProduct?.categoryId ?: (categories.firstOrNull()?.id ?: 1)) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isEdit) "Edit Produk" else "Tambah Produk",
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = Color(0xFF007A7E)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Produk") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Dropdown Kategori
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E))
                    ) {
                        val activeCatName = categories.find { it.id == selectedCatId }?.name ?: "Pilih Kategori"
                        Text("Kategori: $activeCatName", fontWeight = FontWeight.Bold)
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.padding(start = 4.dp))
                    }
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.8f)
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCatId = cat.id
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Harga (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (hasVariants) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = if (variants.size > 1) "Total Stok Terakumulasi: $accumulatedVariantStock Unit" else "Total Stok Produk: $accumulatedVariantStock Unit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF007A7E)
                                )
                                Text(
                                    text = "Total stok dihitung otomatis dari akumulasi ${variants.size} varian rasa.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF004D40)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = if (hasVariants) "$accumulatedVariantStock Unit" else stockStr,
                    onValueChange = { if (!hasVariants) stockStr = it },
                    label = { Text(if (hasVariants) "Total Stok (${variants.size} Varian Terakumulasi)" else "Stok") },
                    readOnly = hasVariants,
                    enabled = !hasVariants,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEdit && onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Text("Hapus", color = Color.Red, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = Color(0xFF007A7E), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val pr = priceStr.toDoubleOrNull() ?: 0.0
                            val st = if (hasVariants) accumulatedVariantStock else (stockStr.toIntOrNull() ?: 0)
                            if (name.isNotBlank()) {
                                onConfirm(
                                    Product(
                                        id = initialProduct?.id ?: 0,
                                        name = name,
                                        price = pr,
                                        stockQuantity = st,
                                        categoryId = selectedCatId,
                                        sku = initialProduct?.sku ?: ""
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun BarcodeScannerDialog(
    onDismiss: () -> Unit,
    onScanResult: (String) -> Unit
) {
    val cameraPermissionState = rememberPermissionState("android.permission.CAMERA")
    
    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    var manualCode by remember { mutableStateOf("") }
    var laserPosition by remember { mutableStateOf(0f) }
    var movingUp by remember { mutableStateOf(false) }
    var isScanningSuccess by remember { mutableStateOf<String?>(null) }
    var autoScanEnabled by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        while (isScanningSuccess == null) {
            kotlinx.coroutines.delay(16)
            if (movingUp) {
                laserPosition -= 0.015f
                if (laserPosition <= 0f) {
                    laserPosition = 0f
                    movingUp = false
                }
            } else {
                laserPosition += 0.015f
                if (laserPosition >= 1f) {
                    laserPosition = 1f
                    movingUp = true
                }
            }
        }
    }

    // List of pre-defined mock popular products for fast simulation
    val popularProducts = listOf(
        Triple("Aqua 600ml", "8992689200055", "Minuman"),
        Triple("Teh Botol Sosro", "8998866200225", "Minuman"),
        Triple("Indomie Goreng", "8991001100224", "Makanan"),
        Triple("Kopi Susu Aren", "8999999043210", "Minuman"),
        Triple("Sembako Paket A", "8991234567890", "Kebutuhan")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .shadow(8.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PINDAI BARCODE",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF007A7E),
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Arahkan kamera ke barcode batang",
                            fontSize = 11.sp,
                            color = Color(0xFF3F4948)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup", tint = Color(0xFF3F4948))
                    }
                }

                // Info Box Scan Real
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF81C784))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Pemindai Barcode Aktif",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF2E7D32)
                            )
                            Text(
                                "Arahkan kamera ke barcode fisik produk Anda untuk mendeteksi secara otomatis. Jika menggunakan emulator/browser, Anda dapat memilih dari daftar simulasi di bawah.",
                                fontSize = 9.sp,
                                color = Color(0xFF1B5E20)
                            )
                        }
                    }
                }

                // Viewfinder simulation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1D1B20))
                        .border(1.5.dp, Color(0xFF007A7E).copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (cameraPermissionState.status.isGranted) {
                        CameraPreview(
                            onBarcodeDetected = { scannedCode ->
                                if (isScanningSuccess == null) {
                                    isScanningSuccess = scannedCode
                                    Toast.makeText(context, "Barcode Terdeteksi: $scannedCode", Toast.LENGTH_SHORT).show()
                                    onScanResult(scannedCode)
                                }
                            }
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideocamOff,
                                contentDescription = "Camera Off",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Akses kamera diperlukan",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isScanningSuccess != null) {
                        // Success green flash overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF4ADE80).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Success",
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "TERDETEKSI!",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    color = Color(0xFF2E7D32),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = isScanningSuccess ?: "",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1D1B20)
                                )
                            }
                        }
                    } else {
                        // Scanner box
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            // Horizontal scanning laser line
                            val laserY = 140.dp * laserPosition
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .offset(y = laserY)
                                    .background(Color(0xFF80CBC4))
                                    .shadow(4.dp, spotColor = Color(0xFF007A7E))
                            )
                        }

                        // Pulsing text
                        Text(
                            text = "Posisikan barcode di dalam kotak...",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                        )
                    }
                }

                // Title for quick scan simulation
                Text(
                    text = "SIMULASI PRODUK BARCODE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF007A7E),
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.align(Alignment.Start)
                )

                // Scrollable layout for simulated products
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    popularProducts.forEach { item ->
                        Card(
                            onClick = {
                                isScanningSuccess = item.second
                                Toast.makeText(context, "Beep! ${item.first} terdeteksi", Toast.LENGTH_SHORT).show()
                                onScanResult(item.second)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF5F5)),
                            border = BorderStroke(1.dp, Color.White)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingBag,
                                            contentDescription = null,
                                            tint = Color(0xFF007A7E),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = item.first,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1D1B20)
                                        )
                                        Text(
                                            text = "Barcode: ${item.second}",
                                            fontSize = 10.sp,
                                            color = Color(0xFF49454F)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFD2ECEC))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "SCAN",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF004D40)
                                    )
                                }
                            }
                        }
                    }
                }

                // Divider
                HorizontalDivider(color = Color(0xFFCAC4D0).copy(alpha = 0.5f))

                // Custom Barcode input or Generator
                Text(
                    text = "CUSTOM BARCODE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF007A7E),
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.align(Alignment.Start)
                )

                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    label = { Text("Masukkan Nomor Barcode / SKU") },
                    placeholder = { Text("E.g. 899123456789") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val randomDigits = (1..12).map { (0..9).random() }.joinToString("")
                            var sum = 0
                            for (i in 0 until 12) {
                                val digit = randomDigits[i].toString().toInt()
                                sum += if (i % 2 == 0) digit else digit * 3
                            }
                            val checksum = (10 - (sum % 10)) % 10
                            manualCode = "$randomDigits$checksum"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E))
                    ) {
                        Text("Buat Barcode Acak", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (manualCode.isNotBlank()) {
                                isScanningSuccess = manualCode
                                Toast.makeText(context, "Beep! Barcode terdeteksi", Toast.LENGTH_SHORT).show()
                                onScanResult(manualCode)
                            } else {
                                Toast.makeText(context, "Masukkan nomor barcode terlebih dahulu", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                    ) {
                        Text("Simulasikan Scan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. STOCK / INVENTORY MANAGEMENT SCREEN
// ----------------------------------------------------
@Composable
fun OldStockManagementScreen(viewModel: CashierViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    var showAddProductDialog by remember { mutableStateOf(false) }
    var selectedProductForAddStock by remember { mutableStateOf<Product?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { OptTopBar(title = "Stok Barang", onBack = { viewModel.navigateBack() }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddProductDialog = true },
                containerColor = Color(0xFF007A7E),
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Tambah Produk Baru", fontWeight = FontWeight.Bold) }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Cari Produk untuk tambah stok...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Category Filter Dropdown
            val selectedCategoryName = categories.find { it.id == selectedCategoryId }?.name ?: "Semua Kategori"

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { categoryDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Kategori: $selectedCategoryName",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Pilih Kategori")
                        }
                    }

                    DropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Semua Kategori",
                                    fontWeight = if (selectedCategoryId == null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedCategoryId == null) Color(0xFF007A7E) else Color.Unspecified
                                )
                            },
                            onClick = {
                                selectedCategoryId = null
                                categoryDropdownExpanded = false
                            }
                        )
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        cat.name,
                                        fontWeight = if (selectedCategoryId == cat.id) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedCategoryId == cat.id) Color(0xFF007A7E) else Color.Unspecified
                                    )
                                },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            val filteredList = products.filter { prod ->
                val matchesSearch = prod.name.contains(searchQuery, ignoreCase = true) || prod.sku.contains(searchQuery, ignoreCase = true)
                val matchesCategory = selectedCategoryId == null || prod.categoryId == selectedCategoryId
                matchesSearch && matchesCategory
            }

            if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada produk ditemukan",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredList) { prod ->
                        val categoryName = categories.find { it.id == prod.categoryId }?.name ?: "Tanpa Kategori"

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Surface(
                                                color = Color(0xFFE0F2F1),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = categoryName,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF007A7E),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(text = "SKU: ${prod.sku}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF007A7E))
                                        }
                                    }

                                    // Stock badge
                                    val stockColor = when {
                                        prod.stockQuantity <= 0 -> Color(0xFFD32F2F)
                                        prod.stockQuantity < 10 -> Color(0xFFE65100)
                                        else -> Color(0xFF2E7D32)
                                    }

                                    Surface(
                                        color = stockColor.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Stok Saat Ini: ${prod.stockQuantity}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = stockColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Addition buttons (Only Add Stock allowed)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tambah Stok Qty:",
                                        fontSize = 12.sp,
                                        color = Color(0xFF007A7E),
                                        fontWeight = FontWeight.Bold
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Quick +1 button
                                        IconButton(
                                            onClick = {
                                                viewModel.updateProduct(prod.copy(stockQuantity = prod.stockQuantity + 1))
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(Color(0xFFE0F2F1), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Tambah 1",
                                                tint = Color(0xFF007A7E),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        // Custom Add Qty Button
                                        Button(
                                            onClick = { selectedProductForAddStock = prod },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+ Input Qty", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Product Dialog from Stock screen
    if (showAddProductDialog) {
        ProductFormDialog(
            isEdit = false,
            initialProduct = null,
            categories = categories,
            onDismiss = { showAddProductDialog = false },
            onConfirm = { newProd ->
                viewModel.addProduct(newProd.name, newProd.price, newProd.stockQuantity, newProd.categoryId, newProd.sku)
                showAddProductDialog = false
            }
        )
    }

    // Custom Add Stock Quantity Dialog
    val prodAddStock = selectedProductForAddStock
    if (prodAddStock != null) {
        val prod = prodAddStock
        var addQtyStr by remember { mutableStateOf("") }
        val addQty = addQtyStr.toIntOrNull() ?: 0

        AlertDialog(
            onDismissRequest = { selectedProductForAddStock = null },
            title = { Text("Tambah Stok Barang", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF004D40))
                    Text(text = "Stok Saat Ini: ${prod.stockQuantity}", fontSize = 13.sp, color = Color.Gray)

                    OutlinedTextField(
                        value = addQtyStr,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) addQtyStr = input
                        },
                        label = { Text("Jumlah Stok Tambahan (Qty)") },
                        placeholder = { Text("Contoh: 10") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (addQty > 0) {
                        Surface(
                            color = Color(0xFFE0F2F1),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Stok Baru: ${prod.stockQuantity} + $addQty = ${prod.stockQuantity + addQty}",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF007A7E),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (addQty > 0) {
                            viewModel.updateProduct(prod.copy(stockQuantity = prod.stockQuantity + addQty))
                        }
                        selectedProductForAddStock = null
                    },
                    enabled = addQty > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Tambah Stok")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProductForAddStock = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

// ----------------------------------------------------
// 4. CATEGORY MANAGEMENT SCREEN
// ----------------------------------------------------
@Composable
fun CategoryManagementScreen(viewModel: CashierViewModel) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            val context = LocalContext.current
            OptTopBar(
                title = "Kategori Produk",
                onBack = { viewModel.navigateBack() }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF007A7E),
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                var showEditDialog by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = cat.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Row {
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = Color.Gray)
                            }
                            IconButton(onClick = { viewModel.deleteCategory(cat) }) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.Red)
                            }
                        }
                    }
                }

                if (showEditDialog) {
                    var editInput by remember { mutableStateOf(cat.name) }
                    AlertDialog(
                        onDismissRequest = { showEditDialog = false },
                        title = { Text("Edit Kategori") },
                        text = {
                            OutlinedTextField(
                                value = editInput,
                                onValueChange = { editInput = it },
                                label = { Text("Nama Kategori") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                if (editInput.isNotBlank()) {
                                    viewModel.updateCategory(cat.copy(name = editInput))
                                    showEditDialog = false
                                }
                            }) {
                                Text("Simpan")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showEditDialog = false }) {
                                Text("Batal")
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var addInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Kategori") },
            text = {
                OutlinedTextField(
                    value = addInput,
                    onValueChange = { addInput = it },
                    label = { Text("Nama Kategori") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (addInput.isNotBlank()) {
                        viewModel.addCategory(addInput)
                        showAddDialog = false
                    }
                }) {
                    Text("Tambah", color = Color(0xFF007A7E))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

// ----------------------------------------------------
// 5. CUSTOMER MANAGEMENT SCREEN
// ----------------------------------------------------
@Composable
fun CustomerManagementScreen(viewModel: CashierViewModel) {
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { OptTopBar(title = "Kelola Pelanggan", onBack = { viewModel.navigateBack() }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF007A7E),
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (customers.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = Color.Gray.copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Belum Ada Pelanggan Terdaftar",
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            Text(
                                text = "Klik tombol + untuk menambah pelanggan baru",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(customers) { cust ->
                    val customerTransactions = remember(transactions, cust.id) {
                        transactions.filter { it.customerId == cust.id }
                    }
                    val totalVisits = customerTransactions.size
                    val totalSpent = customerTransactions.sumOf { it.totalAmount }
                    val loyaltyPoints = (totalSpent / 10000).toInt()

                    var showEditDialog by remember { mutableStateOf(false) }
                    var showHistoryDialog by remember { mutableStateOf(false) }

                    Card(
                        onClick = { showHistoryDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(2.dp),
                        border = BorderStroke(1.dp, Color(0xFFE0F2F1))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Avatar
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE0F2F1)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cust.name.firstOrNull()?.uppercase() ?: "P",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = Color(0xFF007A7E)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = cust.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111D1D))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = Color(0xFF007A7E),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = cust.phone, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF007A7E))
                                    }
                                    if (cust.address.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Home,
                                                contentDescription = null,
                                                tint = Color(0xFF007A7E),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = cust.address, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF37474F))
                                        }
                                    }
                                }
                                Row {
                                    IconButton(onClick = { showEditDialog = true }) {
                                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF007A7E))
                                    }
                                    IconButton(onClick = { viewModel.deleteCustomer(cust) }) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFD32F2F))
                                    }
                                }
                            }

                            // Loyalty Metrics Box
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFEAF5F5), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB300),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Poin", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                                    }
                                    Text(
                                        "$loyaltyPoints Pts",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = Color(0xFF007A7E)
                                    )
                                }

                                Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFFB2DFDB)))

                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingBag,
                                            contentDescription = null,
                                            tint = Color(0xFF007A7E),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kunjungan", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                                    }
                                    Text(
                                        "$totalVisits kali",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF111D1D)
                                    )
                                }

                                Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFFB2DFDB)))

                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1.2f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Payments,
                                            contentDescription = null,
                                            tint = Color(0xFF007A7E),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Belanja", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                                    }
                                    Text(
                                        formatRupiah(totalSpent),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF111D1D)
                                    )
                                }
                            }
                            
                            Text(
                                text = "Ketuk kartu untuk melihat riwayat belanja",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF007A7E),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (showEditDialog) {
                        CustomerFormDialog(
                            isEdit = true,
                            initialCustomer = cust,
                            onDismiss = { showEditDialog = false },
                            onConfirm = { updated ->
                                viewModel.updateCustomer(updated)
                                showEditDialog = false
                            }
                        )
                    }

                    if (showHistoryDialog) {
                        AlertDialog(
                            onDismissRequest = { showHistoryDialog = false },
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = Color(0xFF007A7E)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Riwayat Belanja: ${cust.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 350.dp)
                                ) {
                                    if (customerTransactions.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Belum ada riwayat transaksi", color = Color.Gray, fontSize = 13.sp)
                                        }
                                    } else {
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(customerTransactions) { tx ->
                                                val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                                val dateStr = sdf.format(Date(tx.timestamp))
                                                Card(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(tx.id, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF007A7E))
                                                            Text(
                                                                text = tx.paymentStatus,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (tx.paymentStatus == "LUNAS") Color(0xFF2E7D32) else Color(0xFFC62828)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(dateStr, fontSize = 11.sp, color = Color.Gray)
                                                            Text(formatRupiah(tx.totalAmount), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "Metode: ${tx.paymentMethod}",
                                                            fontSize = 10.sp,
                                                            color = Color.DarkGray
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { showHistoryDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                                ) {
                                    Text("Tutup")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CustomerFormDialog(
            isEdit = false,
            initialCustomer = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newCust ->
                viewModel.addCustomer(newCust.name, newCust.phone, newCust.address)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun CustomerFormDialog(
    isEdit: Boolean,
    initialCustomer: Customer?,
    onDismiss: () -> Unit,
    onConfirm: (Customer) -> Unit
) {
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var address by remember { mutableStateOf(initialCustomer?.address ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Pelanggan" else "Tambah Pelanggan") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("No Telepon") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onConfirm(Customer(id = initialCustomer?.id ?: 0, name = name, phone = phone, address = address))
                }
            }) {
                Text("Simpan", color = Color(0xFF007A7E))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

// ----------------------------------------------------
// 6. EXPENSE MANAGEMENT SCREEN
// ----------------------------------------------------
@Composable
fun ExpenseManagementScreen(viewModel: CashierViewModel) {
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { OptTopBar(title = "Pengeluaran Toko", onBack = { viewModel.navigateBack() }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF007A7E),
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(expenses) { exp ->
                var showEditDialog by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = exp.description, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(text = formatDateTime(exp.timestamp), fontSize = 11.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = formatRupiah(exp.amount), fontWeight = FontWeight.ExtraBold, color = Color(0xFFC62828), fontSize = 15.sp)
                            Row {
                                IconButton(onClick = { showEditDialog = true }) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { viewModel.deleteExpense(exp) }) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (showEditDialog) {
                    ExpenseFormDialog(
                        isEdit = true,
                        initialExpense = exp,
                        onDismiss = { showEditDialog = false },
                        onConfirm = { updated ->
                            viewModel.updateExpense(updated)
                            showEditDialog = false
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        ExpenseFormDialog(
            isEdit = false,
            initialExpense = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newExp ->
                viewModel.addExpense(newExp.description, newExp.amount)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun ExpenseFormDialog(
    isEdit: Boolean,
    initialExpense: Expense?,
    onDismiss: () -> Unit,
    onConfirm: (Expense) -> Unit
) {
    var desc by remember { mutableStateOf(initialExpense?.description ?: "") }
    var amountStr by remember { mutableStateOf(initialExpense?.amount?.toInt()?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Pengeluaran" else "Tambah Pengeluaran") },
        text = {
            Column {
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Deskripsi") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Jumlah (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amountStr.toDoubleOrNull() ?: 0.0
                if (desc.isNotBlank() && amt > 0.0) {
                    onConfirm(Expense(id = initialExpense?.id ?: 0, description = desc, amount = amt, timestamp = initialExpense?.timestamp ?: System.currentTimeMillis()))
                }
            }) {
                Text("Simpan", color = Color(0xFF007A7E))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

// ----------------------------------------------------
// 7. PROMO SETTING SCREEN (Menu Promo 10%, 15% - 50%)
// ----------------------------------------------------
@Composable
fun PromoManagementScreen(viewModel: CashierViewModel) {
    val promos by viewModel.promos.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val selectedPromo by viewModel.selectedPromo.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editingPromo by remember { mutableStateOf<Promo?>(null) }
    var filterTab by remember { mutableStateOf("SEMUA") }

    Scaffold(
        containerColor = Color(0xFFF8F9FA),
        topBar = { OptTopBar(title = "Menu Promo & Diskon", onBack = { viewModel.navigateBack() }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingPromo = null
                    showDialog = true
                },
                containerColor = Color(0xFF007A7E),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Tambah Promo", fontWeight = FontWeight.Bold) }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF004D40))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Promo Diskon 10% - 50%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Berlaku untuk semua produk katalog atau beberapa produk pilihan Anda.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Quick Preset Bar (10%, 15%, 20%, 25%, 30%, 35%, 40%, 45%, 50%)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = Color(0xFFD81B60),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Preset Cepat Diskon Persen (1-Klik Buat):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF263238)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 15, 20, 25, 30, 35, 40, 45, 50).forEach { pct ->
                            Button(
                                onClick = {
                                    editingPromo = Promo(
                                        name = "Promo Diskon $pct%",
                                        type = "diskon_persen",
                                        value = pct.toDouble(),
                                        discountPercent = pct.toDouble(),
                                        applyScope = "ALL",
                                        applicableProductIds = "",
                                        isActive = true
                                    )
                                    showDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (pct >= 40) Color(0xFFFCE4EC) else Color(0xFFE0F2F1),
                                    contentColor = if (pct >= 40) Color(0xFFC2185B) else Color(0xFF007A7E)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(
                                    text = "$pct%",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // Filter Tabs
            // Promo Filter Dropdown
            var promoFilterDropdownExpanded by remember { mutableStateOf(false) }
            val currentPromoFilterLabel = when (filterTab) {
                "PERSEN" -> "Diskon Persen (${promos.count { it.type == "diskon_persen" || it.discountPercent > 0 }})"
                "AKTIF" -> "Promo Aktif (${promos.count { it.isActive }})"
                else -> "Semua Promo (${promos.size})"
            }

            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                OutlinedButton(
                    onClick = { promoFilterDropdownExpanded = true },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFEAF5F5),
                        contentColor = Color(0xFF004D40)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF007A7E))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF007A7E))
                            Text("Filter Promo: $currentPromoFilterLabel", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF007A7E))
                    }
                }

                DropdownMenu(
                    expanded = promoFilterDropdownExpanded,
                    onDismissRequest = { promoFilterDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f).background(Color.White)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Semua Promo (${promos.size})",
                                fontWeight = if (filterTab == "SEMUA") FontWeight.Bold else FontWeight.Normal,
                                color = if (filterTab == "SEMUA") Color(0xFF007A7E) else Color.Unspecified
                            )
                        },
                        onClick = {
                            filterTab = "SEMUA"
                            promoFilterDropdownExpanded = false
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Diskon Persen (${promos.count { it.type == "diskon_persen" || it.discountPercent > 0 }})",
                                fontWeight = if (filterTab == "PERSEN") FontWeight.Bold else FontWeight.Normal,
                                color = if (filterTab == "PERSEN") Color(0xFF007A7E) else Color.Unspecified
                            )
                        },
                        onClick = {
                            filterTab = "PERSEN"
                            promoFilterDropdownExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Promo Aktif (${promos.count { it.isActive }})",
                                fontWeight = if (filterTab == "AKTIF") FontWeight.Bold else FontWeight.Normal,
                                color = if (filterTab == "AKTIF") Color(0xFF007A7E) else Color.Unspecified
                            )
                        },
                        onClick = {
                            filterTab = "AKTIF"
                            promoFilterDropdownExpanded = false
                        }
                    )
                }
            }

            // Promo List
            val displayedPromos = when (filterTab) {
                "PERSEN" -> promos.filter { it.type == "diskon_persen" || it.discountPercent > 0 }
                "AKTIF" -> promos.filter { it.isActive }
                else -> promos
            }

            if (displayedPromos.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Belum ada promo terdaftar",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.DarkGray
                        )
                        Text(
                            text = "Gunakan tombol preset di atas atau tombol '+ Tambah Promo' untuk membuat promo diskon 10%, 15% - 50%.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                editingPromo = Promo(
                                    name = "Promo Diskon 15% Semua Produk",
                                    type = "diskon_persen",
                                    value = 15.0,
                                    discountPercent = 15.0,
                                    applyScope = "ALL",
                                    isActive = true
                                )
                                showDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Buat Promo 15% Sekarang", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    displayedPromos.forEach { promo ->
                        val pct = if (promo.discountPercent > 0.0) promo.discountPercent else if (promo.type == "diskon_persen") promo.value else 0.0
                        val isSelectedInKasir = selectedPromo?.id == promo.id

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelectedInKasir) Color(0xFFF1F8E9) else Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelectedInKasir) Color(0xFF4CAF50) else Color(0xFFE0E0E0)
                            ),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Top Row: Badge, Name, Active Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        // Badge
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (pct > 0.0) Color(0xFFFCE4EC) else Color(0xFFE0F2F1)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (pct > 0.0) "${pct.toInt()}%" else "Rp",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = if (pct > 0.0) Color(0xFFC2185B) else Color(0xFF007A7E)
                                            )
                                        }

                                        Column {
                                            Text(
                                                text = promo.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = Color(0xFF1B2222)
                                            )
                                            if (pct > 0.0) {
                                                Text(
                                                    text = "Diskon ${pct.toInt()}% Potongan",
                                                    fontSize = 11.sp,
                                                    color = Color.Gray
                                                )
                                            } else {
                                                Text(
                                                    text = "Potongan: ${formatRupiah(promo.value)}",
                                                    fontSize = 11.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                    }

                                    // Switch Aktif/Nonaktif
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = promo.isActive,
                                            onCheckedChange = { viewModel.togglePromoStatus(promo) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF007A7E)
                                            )
                                        )
                                    }
                                }

                                // Middle Row: Scope Badge and Min Transaction
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (promo.applyScope == "SELECTED") {
                                        val productCount = promo.applicableProductIds.split(",")
                                            .filter { it.isNotBlank() }.size
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFE3F2FD))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color(0xFF1976D2), modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "$productCount Produk Pilihan",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF1976D2)
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFE8F5E9))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Semua Produk",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF2E7D32)
                                                )
                                            }
                                        }
                                    }

                                    if (promo.minTransaction > 0) {
                                        Text(
                                            text = "Min. Belanja: ${formatRupiah(promo.minTransaction)}",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }

                                // If selected products scope, preview product names
                                if (promo.applyScope == "SELECTED" && promo.applicableProductIds.isNotBlank()) {
                                    val targetIdSet = promo.applicableProductIds.split(",")
                                        .mapNotNull { it.trim().toIntOrNull() }.toSet()
                                    val selectedNames = products.filter { targetIdSet.contains(it.id) }
                                        .joinToString(", ") { it.name }
                                    if (selectedNames.isNotBlank()) {
                                        Text(
                                            text = "Produk: $selectedNames",
                                            fontSize = 11.sp,
                                            color = Color(0xFF546E7A),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Divider(color = Color(0xFFEEEEEE))

                                // Bottom Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (promo.isActive) {
                                        if (isSelectedInKasir) {
                                            Button(
                                                onClick = { viewModel.selectPromo(null) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Aktif di Kasir (Batalkan)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.selectPromo(promo)
                                                    viewModel.navigateTo(Screen.TRANSAKSI_BILLING)
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Gunakan di Kasir", fontSize = 11.sp, color = Color(0xFF007A7E), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Text("Nonaktif", fontSize = 11.sp, color = Color.Gray, fontStyle = FontStyle.Italic)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                editingPromo = promo
                                                showDialog = true
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Promo", tint = Color(0xFF007A7E), modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { viewModel.deletePromo(promo) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Hapus Promo", tint = Color(0xFFD32F2F), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showDialog) {
        PromoFormDialog(
            isEdit = editingPromo?.id != null && editingPromo?.id != 0,
            initialPromo = editingPromo,
            products = products,
            onDismiss = {
                showDialog = false
                editingPromo = null
            },
            onConfirm = { promo ->
                if (editingPromo != null && editingPromo?.id != 0) {
                    viewModel.updatePromo(promo)
                } else {
                    viewModel.addPromo(
                        name = promo.name,
                        type = promo.type,
                        value = promo.value,
                        minTx = promo.minTransaction,
                        discountPercent = promo.discountPercent,
                        applyScope = promo.applyScope,
                        applicableProductIds = promo.applicableProductIds
                    )
                }
                showDialog = false
                editingPromo = null
            },
            onDelete = {
                editingPromo?.let { viewModel.deletePromo(it) }
                showDialog = false
                editingPromo = null
            }
        )
    }
}

@Composable
fun PromoTypeCard(title: String, desc: String, color: Color, iconColor: Color, icon: ImageVector) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1B2222))
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = desc, fontSize = 11.sp, color = Color.Gray, lineHeight = 14.sp)
            }
        }
    }
}

// ----------------------------------------------------
// PROMO FORM DIALOG (Support 10%, 15% - 50% & Product Selection)
// ----------------------------------------------------
@Composable
fun PromoFormDialog(
    isEdit: Boolean,
    initialPromo: Promo?,
    products: List<Product>,
    onDismiss: () -> Unit,
    onConfirm: (Promo) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initialPromo?.name ?: "Promo Diskon 15%") }
    var promoType by remember { mutableStateOf(initialPromo?.type ?: "diskon_persen") }
    var percentValue by remember {
        mutableStateOf(
            if ((initialPromo?.discountPercent ?: 0.0) > 0.0) {
                initialPromo?.discountPercent ?: 15.0
            } else if (initialPromo?.type == "diskon_persen" && (initialPromo.value > 0.0)) {
                initialPromo.value
            } else {
                15.0
            }
        )
    }
    var nominalStr by remember { mutableStateOf(if (initialPromo?.type != "diskon_persen") initialPromo?.value?.toInt()?.toString() ?: "" else "") }
    var minTxStr by remember { mutableStateOf(initialPromo?.minTransaction?.toInt()?.toString() ?: "0") }
    var applyScope by remember { mutableStateOf(initialPromo?.applyScope ?: "ALL") } // "ALL" or "SELECTED"
    var selectedProductIds by remember {
        mutableStateOf(
            initialPromo?.applicableProductIds?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }?.toSet() ?: emptySet()
        )
    }
    var productSearch by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(initialPromo?.isActive ?: true) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEdit) "Edit Promo" else "Tambah Promo Baru",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF004D40)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", modifier = Modifier.size(20.dp))
                    }
                }

                // 1. Promo Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Promo") },
                    placeholder = { Text("Contoh: Promo 15% Semua Produk") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                // 2. Promo Type Selector
                Text("Jenis Promo:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = promoType == "diskon_persen",
                        onClick = { promoType = "diskon_persen" },
                        label = { Text("Diskon Persen (%)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = promoType == "total_transaksi",
                        onClick = { promoType = "total_transaksi" },
                        label = { Text("Potongan Nominal", fontSize = 11.sp) }
                    )
                }

                // 3. Percentage Selector (10%, 15% - 50%)
                if (promoType == "diskon_persen") {
                    Text(
                        text = "Pilih Cepat Persentase Diskon (10% - 50%):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007A7E)
                    )
                    // Chips for 10%, 15%, 20%, 25%, 30%, 35%, 40%, 45%, 50%
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10, 15, 20, 25, 30, 35, 40, 45, 50).forEach { pct ->
                            val isSelected = percentValue.toInt() == pct
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    percentValue = pct.toDouble()
                                    if (name.isBlank() || name.startsWith("Promo Diskon")) {
                                        name = "Promo Diskon $pct% ${if (applyScope == "ALL") "Semua Produk" else ""}".trim()
                                    }
                                },
                                label = { Text("$pct%", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF007A7E),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    // Custom slider or manual display
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Besaran Diskon: ${percentValue.toInt()}%", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF007A7E))
                    }
                    Slider(
                        value = percentValue.toFloat(),
                        onValueChange = { percentValue = it.toInt().toDouble() },
                        valueRange = 5f..75f,
                        steps = 13,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF007A7E),
                            activeTrackColor = Color(0xFF007A7E)
                        )
                    )
                } else {
                    OutlinedTextField(
                        value = nominalStr,
                        onValueChange = { nominalStr = it },
                        label = { Text("Nominal Potongan (Rp)") },
                        placeholder = { Text("Contoh: 10000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )
                }

                Divider()

                // 4. Scope Selection (Semua Produk vs Beberapa Produk)
                Text("Berlaku Untuk Produk:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        onClick = {
                            applyScope = "ALL"
                            if (name.contains("Beberapa")) {
                                name = name.replace("Beberapa Produk", "Semua Produk")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (applyScope == "ALL") Color(0xFFE0F2F1) else Color(0xFFF5F5F5)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (applyScope == "ALL") Color(0xFF007A7E) else Color.Transparent
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (applyScope == "ALL") Color(0xFF007A7E) else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Semua Produk",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (applyScope == "ALL") Color(0xFF007A7E) else Color.DarkGray
                            )
                            Text("Seluruh katalog", fontSize = 10.sp, color = Color.Gray)
                        }
                    }

                    Card(
                        onClick = {
                            applyScope = "SELECTED"
                            if (name.contains("Semua Produk")) {
                                name = name.replace("Semua Produk", "Beberapa Produk")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (applyScope == "SELECTED") Color(0xFFE0F2F1) else Color(0xFFF5F5F5)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (applyScope == "SELECTED") Color(0xFF007A7E) else Color.Transparent
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = if (applyScope == "SELECTED") Color(0xFF007A7E) else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Beberapa Produk",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (applyScope == "SELECTED") Color(0xFF007A7E) else Color.DarkGray
                            )
                            Text("${selectedProductIds.size} produk terpilih", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }

                // If "Beberapa Produk" is chosen, show product picker
                if (applyScope == "SELECTED") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pilih Produk Promo (${selectedProductIds.size} dipilih):",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF007A7E)
                                )
                                Row {
                                    TextButton(
                                        onClick = { selectedProductIds = products.map { it.id }.toSet() },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Pilih Semua", fontSize = 11.sp)
                                    }
                                    TextButton(
                                        onClick = { selectedProductIds = emptySet() },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Reset", fontSize = 11.sp, color = Color.Red)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = productSearch,
                                onValueChange = { productSearch = it },
                                placeholder = { Text("Cari produk...", fontSize = 12.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            val filteredProducts = products.filter {
                                it.name.contains(productSearch, ignoreCase = true) ||
                                it.sku.contains(productSearch, ignoreCase = true)
                            }

                            if (filteredProducts.isEmpty()) {
                                Text(
                                    text = "Tidak ada produk ditemukan.",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    filteredProducts.forEach { prod ->
                                        val isChecked = selectedProductIds.contains(prod.id)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isChecked) Color(0xFFE0F2F1) else Color.White)
                                                .clickable {
                                                    selectedProductIds = if (isChecked) {
                                                        selectedProductIds - prod.id
                                                    } else {
                                                        selectedProductIds + prod.id
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { checked ->
                                                        selectedProductIds = if (checked) {
                                                            selectedProductIds + prod.id
                                                        } else {
                                                            selectedProductIds - prod.id
                                                        }
                                                    },
                                                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF007A7E))
                                                )
                                                Column {
                                                    Text(text = prod.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                    Text(text = formatRupiah(prod.price), fontSize = 10.sp, color = Color.Gray)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Min Transaction (Optional)
                OutlinedTextField(
                    value = minTxStr,
                    onValueChange = { minTxStr = it },
                    label = { Text("Minimum Belanja (Rp)") },
                    placeholder = { Text("0 jika tanpa minimum") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                // 6. Active Status Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Status Promo Aktif", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Promo langsung bisa dipakai di kasir", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF007A7E)
                        )
                    )
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEdit && onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Hapus", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val v = if (promoType == "diskon_persen") percentValue else (nominalStr.toDoubleOrNull() ?: 0.0)
                            val mt = minTxStr.toDoubleOrNull() ?: 0.0
                            val targetIdsStr = selectedProductIds.joinToString(",")
                            val finalName = if (name.isNotBlank()) name else "Promo Diskon ${percentValue.toInt()}%"

                            onConfirm(
                                Promo(
                                    id = initialPromo?.id ?: 0,
                                    name = finalName,
                                    type = promoType,
                                    value = v,
                                    minTransaction = mt,
                                    isActive = isActive,
                                    discountPercent = if (promoType == "diskon_persen") percentValue else 0.0,
                                    applyScope = applyScope,
                                    applicableProductIds = targetIdsStr
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Simpan Promo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// PROMO SELECTION DIALOG (For Cashier / Billing Screen)
// ----------------------------------------------------
@Composable
fun PromoSelectionDialog(
    activePromos: List<Promo>,
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val selectedPromo by viewModel.selectedPromo.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pilih Promo / Diskon", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedPromo != null) {
                    OutlinedButton(
                        onClick = {
                            viewModel.selectPromo(null)
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hapus / Batalkan Penggunaan Promo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Divider(modifier = Modifier.padding(vertical = 4.dp))
                }

                if (activePromos.isEmpty()) {
                    Text(
                        text = "Tidak ada promo yang aktif saat ini. Buka Menu Promo untuk membuat diskon baru.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    activePromos.forEach { promo ->
                        val isSelected = selectedPromo?.id == promo.id
                        val previewDiscount = viewModel.calculatePromoDiscountPreview(promo)
                        val pct = if (promo.discountPercent > 0.0) promo.discountPercent else if (promo.type == "diskon_persen") promo.value else 0.0

                        Card(
                            onClick = {
                                viewModel.selectPromo(promo)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFFE0F2F1) else Color(0xFFF9F9F9)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Color(0xFF007A7E) else Color(0xFFE0E0E0)
                            ),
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (pct > 0.0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFF007A7E))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${pct.toInt()}%",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(promo.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    val scopeText = if (promo.applyScope == "SELECTED") "Beberapa Produk Pilihan" else "Semua Produk"
                                    Text(
                                        text = "$scopeText ${if (promo.minTransaction > 0) "• Min ${formatRupiah(promo.minTransaction)}" else ""}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                    if (previewDiscount > 0.0) {
                                        Text(
                                            text = "Hemat ${formatRupiah(previewDiscount)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.selectPromo(promo)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = Color(0xFF007A7E))
            }
        }
    )
}

@Composable
fun OrderCartItemRow(
    item: OrderCartItem,
    viewModel: CashierViewModel
) {
    var showDiscountDialog by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf(if (item.unitDiscount > 0.0) item.unitDiscount.toInt().toString() else "") }

    if (showDiscountDialog) {
        AlertDialog(
            onDismissRequest = { showDiscountDialog = false },
            title = { Text("Atur Diskon: ${item.title}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pilih Cepat Diskon Persen:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10, 15, 20, 25, 30, 35, 40, 50).forEach { pct ->
                            Button(
                                onClick = {
                                    val cut = (item.unitPrice * pct / 100.0).toInt()
                                    discountInput = cut.toString()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE0F2F1),
                                    contentColor = Color(0xFF007A7E)
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("$pct%", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text("Atau masukkan nominal potongan (Rp) per unit:", fontSize = 12.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = discountInput,
                        onValueChange = { discountInput = it },
                        placeholder = { Text("Contoh: 5000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (discountInput.isNotBlank()) {
                        val discVal = discountInput.toDoubleOrNull() ?: 0.0
                        val finalUnitPrice = (item.unitPrice - discVal).coerceAtLeast(0.0)
                        Text(
                            text = "Harga per unit setelah diskon: ${formatRupiah(finalUnitPrice)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val disc = discountInput.toDoubleOrNull() ?: 0.0
                        viewModel.setOrderCartItemDiscount(item.id, disc)
                        showDiscountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                Row {
                    if (item.unitDiscount > 0.0) {
                        TextButton(onClick = {
                            viewModel.setOrderCartItemDiscount(item.id, 0.0)
                            showDiscountDialog = false
                        }) {
                            Text("Hapus Diskon", color = Color.Red)
                        }
                    }
                    TextButton(onClick = { showDiscountDialog = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF1D1B20)
                )
                if (item.modifiersSummary.isNotBlank()) {
                    Text(
                        text = item.modifiersSummary,
                        fontSize = 11.sp,
                        color = Color(0xFF007A7E),
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@ ${formatRupiah(item.effectiveUnitPrice)}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (item.unitDiscount > 0.0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFCE4EC))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "-${formatRupiah(item.unitDiscount)}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC2185B)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sub: ${formatRupiah(item.totalPrice)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D1B20)
                    )
                }
            }

            // Controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showDiscountDialog = true },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = "Diskon Item",
                        tint = if (item.unitDiscount > 0.0) Color(0xFFC2185B) else Color.Gray,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.minusOrderCartItem(item.id) },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (item.quantity == 1) Icons.Default.Delete else Icons.Default.Remove,
                        contentDescription = null,
                        tint = if (item.quantity == 1) Color(0xFFC62828) else Color.DarkGray,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = item.quantity.toString(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { viewModel.plusOrderCartItem(item.id) },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
fun CartItemRow(
    entry: Map.Entry<Product, Int>,
    cartItemDiscounts: Map<Int, Double>,
    viewModel: CashierViewModel
) {
    val p = entry.key
    val qty = entry.value
    val itemDiscount = cartItemDiscounts[p.id] ?: 0.0
    var showDiscountDialog by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf(if (itemDiscount > 0.0) itemDiscount.toInt().toString() else "") }

    if (showDiscountDialog) {
        AlertDialog(
            onDismissRequest = { showDiscountDialog = false },
            title = { Text("Atur Diskon: ${p.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pilih Cepat Diskon Persen:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10, 15, 20, 25, 30, 35, 40, 50).forEach { pct ->
                            Button(
                                onClick = {
                                    val cut = (p.price * pct / 100.0).toInt()
                                    discountInput = cut.toString()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE0F2F1),
                                    contentColor = Color(0xFF007A7E)
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("$pct%", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text("Atau masukkan nominal potongan (Rp) per unit:", fontSize = 12.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = discountInput,
                        onValueChange = { discountInput = it },
                        placeholder = { Text("Contoh: 5000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (discountInput.isNotBlank()) {
                        val discVal = discountInput.toDoubleOrNull() ?: 0.0
                        val finalUnitPrice = (p.price - discVal).coerceAtLeast(0.0)
                        Text(
                            text = "Harga per unit setelah diskon: ${formatRupiah(finalUnitPrice)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val disc = discountInput.toDoubleOrNull() ?: 0.0
                        viewModel.setItemDiscount(p.id, disc)
                        showDiscountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                Row {
                    if (itemDiscount > 0.0) {
                        TextButton(onClick = {
                            viewModel.setItemDiscount(p.id, 0.0)
                            showDiscountDialog = false
                        }) {
                            Text("Hapus Diskon", color = Color.Red)
                        }
                    }
                    TextButton(onClick = { showDiscountDialog = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = p.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "@ ${formatRupiah(p.price)}", fontSize = 11.sp, color = Color.Gray)
                if (itemDiscount > 0.0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFCE4EC))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "-${formatRupiah(itemDiscount)}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC2185B)
                        )
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { showDiscountDialog = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalOffer,
                    contentDescription = "Diskon Item",
                    tint = if (itemDiscount > 0.0) Color(0xFFC2185B) else Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = { viewModel.removeFromCart(p) }, modifier = Modifier.size(24.dp)) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            AnimatedContent(
                targetState = qty,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInVertically { height -> height } + fadeIn()) togetherWith
                                (slideOutVertically { height -> -height } + fadeOut())
                    } else {
                        (slideInVertically { height -> -height } + fadeIn()) togetherWith
                                (slideOutVertically { height -> height } + fadeOut())
                    }.using(
                        SizeTransform(clip = false)
                    )
                },
                label = "cart_item_qty"
            ) { currentQty ->
                Text(
                    text = "$currentQty",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    fontSize = 14.sp
                )
            }
            IconButton(onClick = { viewModel.addToCart(p) }, modifier = Modifier.size(24.dp)) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            val finalPrice = (p.price - itemDiscount).coerceAtLeast(0.0)
            AnimatedContent(
                targetState = finalPrice * qty,
                label = "cart_item_price",
                transitionSpec = {
                    (slideInVertically { height -> height } + fadeIn()) togetherWith
                            (slideOutVertically { height -> -height } + fadeOut())
                }
            ) { currentPrice ->
                Text(
                    text = formatRupiah(currentPrice),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF1B2222),
                    modifier = Modifier.widthIn(min = 70.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ColumnScope.ProductCatalogSection(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    micPermissionState: PermissionState,
    speechRecognizerLauncher: androidx.activity.result.ActivityResultLauncher<Intent>,
    storeConfig: StoreConfig,
    showBillingScanner: Boolean,
    onShowBillingScannerChange: (Boolean) -> Unit,
    categories: List<Category>,
    products: List<Product>,
    selectedCatId: Int?,
    onSelectCategoryId: (Int?) -> Unit,
    isLoadingProducts: Boolean,
    filteredProds: List<Product>,
    viewModel: CashierViewModel,
    isLandscape: Boolean,
    context: Context,
    onProductClick: (Product) -> Unit = { viewModel.addToCart(it) }
) {
    // Products to choose from catalog
    Text(
        text = "KATALOG BARANG",
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        color = Color.Gray,
        modifier = Modifier.padding(bottom = 4.dp)
    )

    // Search catalog with Voice Input and Barcode Scan Button
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Cari barang catalog...") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = {
                if (micPermissionState.status.isGranted) {
                    try {
                        val startSpeechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Sebutkan nama barang...")
                        }
                        speechRecognizerLauncher.launch(startSpeechIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Fitur suara tidak tersedia di perangkat ini", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    micPermissionState.launchPermissionRequest()
                }
            },
            modifier = Modifier
                .size(56.dp)
                .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Input Suara",
                tint = Color(0xFF2E7D32)
            )
        }
        if (storeConfig.isBarcodeEnabled) {
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { onShowBillingScannerChange(true) },
                modifier = Modifier
                    .size(56.dp)
                    .background(Color(0xFFD2ECEC), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Pindai Barcode",
                    tint = Color(0xFF004D40)
                )
            }
        }
    }

    // Category filters (Responsive CategoryFilterBar)
    CategoryFilterBar(
        categories = categories,
        products = products,
        selectedCategoryId = selectedCatId,
        onSelectCategory = onSelectCategoryId
    )

    if (isLoadingProducts) {
        ProductGridSkeleton(count = 6, modifier = Modifier.weight(1f))
    } else if (filteredProds.isEmpty()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Katalog kosong / stok habis.", color = Color.Gray)
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isLandscape) 3 else 2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = if (isLandscape) 16.dp else 80.dp)
        ) {
            items(filteredProds, key = { it.id }) { prod ->
                val prodVariants = viewModel.allVariants.value.filter { it.productId == prod.id }
                val hasVariants = prodVariants.isNotEmpty()
                val effectiveStock = if (hasVariants) prodVariants.sumOf { it.stockQuantity } else prod.stockQuantity
                AnimatedCatalogProductCard(
                    prod = prod,
                    hasVariants = hasVariants,
                    effectiveStock = effectiveStock,
                    variantCount = prodVariants.size,
                    onAddToCart = { onProductClick(prod) }
                )
            }
        }
    }
}

@Composable
fun AnimatedCatalogProductCard(
    prod: Product,
    hasVariants: Boolean = false,
    effectiveStock: Int = prod.stockQuantity,
    variantCount: Int = 0,
    onAddToCart: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    var showBadgeAnim by remember { mutableStateOf(false) }

    Card(
        onClick = {
            onAddToCart()
            coroutineScope.launch {
                showBadgeAnim = true
                scaleAnim.animateTo(0.92f, animationSpec = tween(70, easing = FastOutSlowInEasing))
                scaleAnim.animateTo(1.05f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                scaleAnim.animateTo(1f, animationSpec = tween(100))
                kotlinx.coroutines.delay(650)
                showBadgeAnim = false
            }
        },
        modifier = Modifier
            .padding(4.dp)
            .scale(scaleAnim.value),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = prod.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (hasVariants) "Stok: $effectiveStock ($variantCount Varian)" else "Stok: $effectiveStock",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                    if (hasVariants) {
                        Surface(
                            color = Color(0xFFE0F2F1),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Pilihan Rasa ($variantCount)",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF007A7E),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRupiah(prod.price),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFF007A7E)
                    )
                    AnimatedContent(
                        targetState = showBadgeAnim,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                                    (scaleOut() + fadeOut())
                        },
                        label = "add_btn_anim"
                    ) { isAdded ->
                        if (isAdded) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2E7D32)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Ditambahkan",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF007A7E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hasVariants) Icons.Default.Tune else Icons.Default.Add,
                                    contentDescription = if (hasVariants) "Pilih Rasa" else "Tambah",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Floating +1 Pop Badge Animation
            androidx.compose.animation.AnimatedVisibility(
                visible = showBadgeAnim,
                enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { 20 }) + scaleIn(),
                exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { -20 }) + scaleOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF004D40),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "+1",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 8. BILLING / TRANSAKSI SCREEN
// ----------------------------------------------------
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun BillingScreen(viewModel: CashierViewModel) {
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val promos by viewModel.promos.collectAsStateWithLifecycle()

    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val orderCart by viewModel.orderCart.collectAsStateWithLifecycle()
    val allVariants by viewModel.allVariants.collectAsStateWithLifecycle()
    val allToppings by viewModel.allToppings.collectAsStateWithLifecycle()
    val cartItemDiscounts by viewModel.cartItemDiscounts.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val manualCustomerName by viewModel.manualCustomerName.collectAsStateWithLifecycle()
    val selectedPromo by viewModel.selectedPromo.collectAsStateWithLifecycle()
    val paymentMethod by viewModel.paymentMethod.collectAsStateWithLifecycle()
    val paidAmount by viewModel.paidAmount.collectAsStateWithLifecycle()
    val isLoadingProducts by viewModel.isLoadingProducts.collectAsStateWithLifecycle()
    val shiftState by viewModel.currentShiftState.collectAsStateWithLifecycle()

    var customizingProduct by remember { mutableStateOf<Product?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf<Int?>(null) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showBillingScanner by remember { mutableStateOf(false) }
    var showPromoSelectionDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val micPermissionState = rememberPermissionState("android.permission.RECORD_AUDIO")
    
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (spokenText.isNotBlank()) {
                viewModel.addProductToCartByVoice(spokenText, context)
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            OptTopBar(
                title = "Kasir Baru",
                onBack = { viewModel.navigateBack() },
                actions = {
                    IconButton(onClick = { viewModel.clearCart() }) {
                        Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Cart", tint = Color.Red)
                    }
                }
            )
        },
        bottomBar = {
            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (!isLandscape) {
                val isCartNotEmpty = orderCart.isNotEmpty() || cart.isNotEmpty()
                val totalItemCount = if (orderCart.isNotEmpty()) orderCart.sumOf { it.quantity } else cart.values.sum()
                // Cart Summary Bottom Bar with smooth slide and fade animations
                androidx.compose.animation.AnimatedVisibility(
                    visible = isCartNotEmpty,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                Surface(
                    tonalElevation = 8.dp,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            AnimatedContent(
                                targetState = totalItemCount,
                                label = "cart_item_count",
                                transitionSpec = {
                                    (slideInVertically { height -> height } + fadeIn()) togetherWith
                                            (slideOutVertically { height -> -height } + fadeOut())
                                }
                            ) { itemCount ->
                                Text(text = "Total ($itemCount Item)", fontSize = 12.sp, color = Color.Gray)
                            }
                            AnimatedContent(
                                targetState = viewModel.getCartTotal(),
                                label = "cart_total",
                                transitionSpec = {
                                    (slideInVertically { height -> height } + fadeIn()) togetherWith
                                            (slideOutVertically { height -> -height } + fadeOut())
                                }
                            ) { total ->
                                Text(
                                    text = formatRupiah(total),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = Color(0xFF007A7E)
                                )
                            }
                        }
                        Button(
                            onClick = { showCheckoutSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.height(48.dp).testTag("bayar_cart_button")
                        ) {
                            Text("Bayar Sekarang", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val context = LocalContext.current

        val allVariantsState by viewModel.allVariants.collectAsStateWithLifecycle()
        val filteredProds = products.filter { prod ->
            val pVars = allVariantsState.filter { it.productId == prod.id }
            val effectiveStock = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
            (selectedCatId == null || prod.categoryId == selectedCatId) &&
            (prod.name.contains(searchQuery, ignoreCase = true) || prod.sku.contains(searchQuery, ignoreCase = true)) &&
            effectiveStock > 0 // only show with stock
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (shiftState != ShiftState.OPEN_TODAY) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) Color(0xFFFFEBEE) else Color(0xFFFFF8E1)
                    ),
                    border = BorderStroke(1.5.dp, if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) Color(0xFFE53935) else Color(0xFFFFB300)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) Icons.Default.Warning else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) Color(0xFFD32F2F) else Color(0xFFF57F17),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) "⚠️ TRANSAKSI DIKUNCI (LUPA TUTUP HARI)" else "KASIR BELUM BUKA HARI INI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) Color(0xFFC62828) else Color(0xFFBF360C)
                            )
                            Text(
                                text = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE)
                                    "Wajib lakukan Tutup Hari & collection tanggal sebelumnya terlebih dahulu."
                                else
                                    "Wajib Buka Hari terlebih dahulu untuk melakukan transaksi.",
                                fontSize = 11.sp,
                                color = Color.DarkGray
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) {
                                    viewModel.requestCloseDay(isOverdue = true)
                                } else {
                                    viewModel.requestOpenDay()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF007A7E),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (shiftState == ShiftState.OVERDUE_NEED_CLOSE) "Tutup Hari" else "Buka Hari",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val isCartNotEmpty = orderCart.isNotEmpty() || cart.isNotEmpty()
            val totalItemCount = if (orderCart.isNotEmpty()) orderCart.sumOf { it.quantity } else cart.values.sum()

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // LEFT COLUMN: Cart (takes 4.2f out of 10f space)
                    Column(
                        modifier = Modifier
                            .weight(4.2f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = "KERANJANG BELANJA",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(Color(0xFFE0F2F1).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            if (!isCartNotEmpty) {
                                item {
                                    Box(
                                        modifier = Modifier.fillParentMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.ShoppingCart,
                                                contentDescription = null,
                                                tint = Color.LightGray,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Keranjang Kosong", color = Color.Gray, fontSize = 14.sp)
                                        }
                                    }
                                }
                            } else if (orderCart.isNotEmpty()) {
                                items(orderCart, key = { it.id }) { item ->
                                    OrderCartItemRow(item = item, viewModel = viewModel)
                                }
                            } else {
                                items(cart.entries.toList(), key = { it.key.id }) { entry ->
                                    CartItemRow(entry = entry, cartItemDiscounts = cartItemDiscounts, viewModel = viewModel)
                                }
                            }
                        }

                        if (isCartNotEmpty) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1).copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "Total ($totalItemCount Item)", fontSize = 11.sp, color = Color.Gray)
                                        Text(
                                            text = formatRupiah(viewModel.getCartTotal()),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = Color(0xFF007A7E)
                                        )
                                    }
                                    Button(
                                        onClick = { showCheckoutSheet = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp).testTag("bayar_cart_button_landscape")
                                    ) {
                                        Text("Bayar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // RIGHT COLUMN: Catalog (takes 5.8f out of 10f space)
                    Column(
                        modifier = Modifier
                            .weight(5.8f)
                            .fillMaxHeight()
                    ) {
                        ProductCatalogSection(
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            micPermissionState = micPermissionState,
                            speechRecognizerLauncher = speechRecognizerLauncher,
                            storeConfig = storeConfig,
                            showBillingScanner = showBillingScanner,
                            onShowBillingScannerChange = { showBillingScanner = it },
                            categories = categories,
                            products = products,
                            selectedCatId = selectedCatId,
                            onSelectCategoryId = {
                                selectedCatId = it
                                viewModel.triggerProductsLoading()
                            },
                            isLoadingProducts = isLoadingProducts,
                            filteredProds = filteredProds,
                            viewModel = viewModel,
                            isLandscape = true,
                            context = context,
                            onProductClick = { prod ->
                                val hasVariants = allVariants.any { it.productId == prod.id }
                                if (hasVariants || allToppings.isNotEmpty()) {
                                    customizingProduct = prod
                                } else {
                                    viewModel.addToCart(prod)
                                }
                            }
                        )
                    }
                }
            } else {
                // Portrait mode: Cart is at top (if not empty), catalog is below it
                AnimatedVisibility(
                    visible = isCartNotEmpty,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        Text(
                            text = "KERANJANG BELANJA",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .background(Color(0xFFE0F2F1).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            if (orderCart.isNotEmpty()) {
                                items(orderCart, key = { it.id }) { item ->
                                    OrderCartItemRow(item = item, viewModel = viewModel)
                                }
                            } else {
                                items(cart.entries.toList(), key = { it.key.id }) { entry ->
                                    CartItemRow(entry = entry, cartItemDiscounts = cartItemDiscounts, viewModel = viewModel)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                ProductCatalogSection(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    micPermissionState = micPermissionState,
                    speechRecognizerLauncher = speechRecognizerLauncher,
                    storeConfig = storeConfig,
                    showBillingScanner = showBillingScanner,
                    onShowBillingScannerChange = { showBillingScanner = it },
                    categories = categories,
                    products = products,
                    selectedCatId = selectedCatId,
                    onSelectCategoryId = {
                        selectedCatId = it
                        viewModel.triggerProductsLoading()
                    },
                    isLoadingProducts = isLoadingProducts,
                    filteredProds = filteredProds,
                    viewModel = viewModel,
                    isLandscape = false,
                    context = context,
                    onProductClick = { prod ->
                        val hasVariants = allVariants.any { it.productId == prod.id }
                        if (hasVariants || allToppings.isNotEmpty()) {
                            customizingProduct = prod
                        } else {
                            viewModel.addToCart(prod)
                        }
                    }
                )
            }
        }
    }

    val custProd = customizingProduct
    if (custProd != null) {
        val prodToCustomize = custProd
        val variantsForProd = allVariants.filter { it.productId == prodToCustomize.id }
        ProductCustomizerDialog(
            product = prodToCustomize,
            variants = variantsForProd,
            toppings = allToppings,
            onDismiss = { customizingProduct = null },
            onConfirm = { variant, selectedToppings, notes, qty ->
                viewModel.addOrderToCart(
                    product = prodToCustomize,
                    variant = variant,
                    toppings = selectedToppings,
                    notes = notes,
                    quantity = qty
                )
                customizingProduct = null
            }
        )
    }

    // CHECKOUT BOTTOM DIALOG SHEET
    if (showCheckoutSheet) {
        val context = LocalContext.current
        Dialog(onDismissRequest = { showCheckoutSheet = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Selesaikan Transaksi", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF004D40))

                    // 1. Customer Input (Nama Pelanggan)
                    Text("Nama Pelanggan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualCustomerName,
                            onValueChange = { viewModel.setManualCustomerName(it) },
                            placeholder = { Text("Isi nama pelanggan (opsional)...") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        var customerExpanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { customerExpanded = true },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(selectedCustomer?.name ?: "Daftar", fontSize = 12.sp)
                            }
                            DropdownMenu(
                                expanded = customerExpanded,
                                onDismissRequest = { customerExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Kosongkan (Umum)") },
                                    onClick = {
                                        viewModel.selectCustomer(null)
                                        viewModel.setManualCustomerName("")
                                        customerExpanded = false
                                    }
                                )
                                customers.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text(c.name) },
                                        onClick = {
                                            viewModel.selectCustomer(c)
                                            viewModel.setManualCustomerName(c.name)
                                            customerExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 2. Payment Method
                    Text("Metode Pembayaran", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("CASH", "QRIS", "PIUTANG").forEach { method ->
                            Card(
                                onClick = { viewModel.setPaymentMethod(method) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (paymentMethod == method) Color(0xFFE0F2F1) else Color(0xFFF5F5F5)
                                ),
                                border = BorderStroke(
                                    width = if (paymentMethod == method) 1.5.dp else 1.dp,
                                    color = if (paymentMethod == method) Color(0xFF007A7E) else Color.Transparent
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = method, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (paymentMethod == method) Color(0xFF007A7E) else Color.DarkGray)
                                }
                            }
                        }
                    }

                    // 4. Paid input (if Cash)
                    if (paymentMethod == "CASH") {
                        OutlinedTextField(
                            value = paidAmount,
                            onValueChange = { viewModel.setPaidAmount(it.filter { ch -> ch.isDigit() }) },
                            label = { Text("Jumlah Bayar") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            placeholder = { Text("Masukkan nominal bayar...") },
                            trailingIcon = {
                                if (paidAmount.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setPaidAmount("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Kosongkan nominal", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        )

                        // Quick cash chips (scrollable, accessible 48dp touch targets)
                        val grandTotal = viewModel.getCartTotal().toInt()
                        val quickOptions = remember(grandTotal) {
                            val list = mutableListOf<Pair<String, Int>>()
                            if (grandTotal > 0) list.add("Uang Pas" to grandTotal)
                            listOf(10000, 20000, 50000, 100000).forEach { denom ->
                                if (denom != grandTotal) list.add(formatRupiah(denom.toDouble()) to denom)
                            }
                            list
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickOptions.forEach { (label, cash) ->
                                val isSelected = paidAmount.toIntOrNull() == cash
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.setPaidAmount(cash.toString()) },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFE0F2F1),
                                        selectedLabelColor = Color(0xFF004D40)
                                    )
                                )
                            }
                        }
                    }

                    // 3. Promo & Diskon (10% - 50%)
                    Text("Promo / Diskon Transaksi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    val activePromos = promos.filter { it.isActive }
                    val selPromo = selectedPromo
                    if (selPromo != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFE0F2F1),
                            border = BorderStroke(1.dp, Color(0xFF007A7E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = Color(0xFF007A7E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = selPromo.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF004D40)
                                        )
                                        val discText = if (selPromo.discountPercent > 0.0) {
                                            "Diskon ${selPromo.discountPercent.toInt()}% (${if (selPromo.applyScope == "SELECTED") "Produk Pilihan" else "Semua Produk"})"
                                        } else {
                                            "Potongan ${formatRupiah(selPromo.value)}"
                                        }
                                        Text(
                                            text = discText,
                                            fontSize = 11.sp,
                                            color = Color(0xFF007A7E)
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { showPromoSelectionDialog = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text("Ganti", fontSize = 11.sp, color = Color(0xFF007A7E), fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { viewModel.selectPromo(null) }
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Hapus promo", tint = Color.Red, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showPromoSelectionDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E))
                            ) {
                                Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pilih Promo / Kupon Diskon", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            if (activePromos.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activePromos.take(6).forEach { p ->
                                        val label = if (p.discountPercent > 0.0) "${p.discountPercent.toInt()}%" else p.name
                                        AssistChip(
                                            onClick = { viewModel.selectPromo(p) },
                                            label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Percent, contentDescription = null, modifier = Modifier.size(12.dp))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Divider()

                    // Calculations
                    val subTotal = viewModel.getCartSubtotal()
                    val diskon = viewModel.getCartDiscount()
                    val diskonItem = viewModel.getCartItemDiscountsTotal()
                    val totalAkhir = viewModel.getCartTotal()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", fontSize = 12.sp, color = Color.Gray)
                            Text(formatRupiah(subTotal), fontSize = 12.sp)
                        }
                        if (diskonItem > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Diskon Item", fontSize = 12.sp, color = Color(0xFFC2185B))
                                Text("-${formatRupiah(diskonItem)}", fontSize = 12.sp, color = Color(0xFFC2185B))
                            }
                        }
                        if (diskon > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Diskon Voucher", fontSize = 12.sp, color = Color(0xFFD81B60))
                                Text("-${formatRupiah(diskon)}", fontSize = 12.sp, color = Color(0xFFD81B60))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Akhir", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(formatRupiah(totalAkhir), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF007A7E))
                        }
                        if (paymentMethod == "CASH" && paidAmount.isNotBlank()) {
                            val paidVal = paidAmount.toDoubleOrNull() ?: 0.0
                            val shortfall = totalAkhir - paidVal
                            if (shortfall > 0.0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Kurang Bayar", fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.SemiBold)
                                    Text(formatRupiah(shortfall), fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Kembalian", fontSize = 12.sp, color = Color.Gray)
                                    Text(formatRupiah(viewModel.getChangeAmount()), fontSize = 12.sp, color = Color(0xFF007A7E), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    var isProcessingCheckout by remember { mutableStateOf(false) }

                    Button(
                        onClick = {
                            if (!isProcessingCheckout) {
                                isProcessingCheckout = true
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(250)
                                    viewModel.checkout(context)
                                    isProcessingCheckout = false
                                    showCheckoutSheet = false
                                }
                            }
                        },
                        enabled = !isProcessingCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_checkout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        if (isProcessingCheckout) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Memproses Transaksi...", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Selesaikan Transaksi", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showPromoSelectionDialog) {
        PromoSelectionDialog(
            activePromos = promos.filter { it.isActive },
            viewModel = viewModel,
            onDismiss = { showPromoSelectionDialog = false }
        )
    }

    if (showBillingScanner) {
        BarcodeScannerDialog(
            onDismiss = { showBillingScanner = false },
            onScanResult = { scannedCode ->
                val matchedProd = products.find { it.sku == scannedCode }
                if (matchedProd != null) {
                    val pVars = viewModel.allVariants.value.filter { it.productId == matchedProd.id }
                    val effectiveStock = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else matchedProd.stockQuantity
                    if (effectiveStock > 0) {
                        viewModel.addToCart(matchedProd)
                        Toast.makeText(context, "${matchedProd.name} ditambahkan ke keranjang", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Stok produk ${matchedProd.name} habis!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Barcode $scannedCode tidak terdaftar di katalog!", Toast.LENGTH_LONG).show()
                }
                showBillingScanner = false
            }
        )
    }
}

// ----------------------------------------------------
// 9. TRANSACTION SUCCESS SCREEN (Screenshot 4)
// ----------------------------------------------------
@Composable
fun TransactionSuccessScreen(viewModel: CashierViewModel) {
    val tx by viewModel.lastCreatedTransaction.collectAsStateWithLifecycle()
    val items by viewModel.lastCreatedItems.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Checkmark Circle with bouncy scale entrance animation
            AnimatedVisibility(
                visible = isVisible,
                enter = scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + fadeIn(animationSpec = tween(400))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Sukses",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Transaksi Berhasil",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B2222)
                        )
                        Text(
                            text = "Struk siap dicetak / dibagikan",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            // Receipt Card with slide & fade entrance animation
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(450, delayMillis = 120, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(450, delayMillis = 120))
            ) {
                val currentTx = tx
                if (currentTx != null) {
                    WarkopediaReceiptCard(
                        transactionId = currentTx.id,
                        timestamp = currentTx.timestamp,
                        customerName = currentTx.customerName,
                        paymentMethod = currentTx.paymentMethod,
                        items = items,
                        totalAmount = currentTx.totalAmount,
                        paidAmount = currentTx.paidAmount,
                        receiptFooter = storeConfig.receiptFooter
                    )
                }
            }

            // Action Buttons with staggered slide & fade animation
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { 60 },
                    animationSpec = tween(400, delayMillis = 260, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(400, delayMillis = 260))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val activeTx = tx
                            if (activeTx != null) {
                                viewModel.printReceipt(activeTx, items, context)
                            } else {
                                Toast.makeText(context, "Data transaksi tidak valid!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cetak Struk")
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetNavigationToDashboard() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("transaksi_baru_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Transaksi Baru")
                    }
                }
            }
        }
    }
}

@Composable
fun WarkopediaReceiptCard(
    transactionId: String,
    timestamp: Long,
    customerName: String,
    paymentMethod: String,
    items: List<TransactionItem>,
    totalAmount: Double,
    paidAmount: Double,
    modifier: Modifier = Modifier,
    receiptFooter: String = "Terima kasih atas kunjungan Anda :)"
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Logo Image
            Image(
                painter = painterResource(id = R.drawable.logo_warkopedia),
                contentDescription = "Logo Warkopedia",
                modifier = Modifier
                    .height(64.dp)
                    .fillMaxWidth(),
                contentScale = ContentScale.Fit
            )

            Text(
                text = "WARKOPEDIA KAYS MUCHTAR RAYA",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF1B2222),
                textAlign = TextAlign.Center
            )

            Text(
                text = "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang",
                fontSize = 10.sp,
                color = Color.DarkGray,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Text(
                text = "#Nongkrongjadilengkap",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                color = Color(0xFFC62828),
                textAlign = TextAlign.Center
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray)

            // Transaction Info
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("No. Transaksi", fontSize = 11.sp, color = Color.Gray)
                    Text(transactionId, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Waktu", fontSize = 11.sp, color = Color.Gray)
                    Text(formatDateTime(timestamp), fontSize = 11.sp)
                }
                if (customerName.isNotBlank() && customerName != "Umum") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pelanggan", fontSize = 11.sp, color = Color.Gray)
                        Text(customerName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Metode Pembayaran", fontSize = 11.sp, color = Color.Gray)
                    Text(paymentMethod, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray)

            // Item Purchases
            Text(
                text = "Item Pembelian",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF004D40),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { itm ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = itm.productName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(text = "${formatRupiah(itm.price)} / pcs", fontSize = 10.sp, color = Color.Gray)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "x ${itm.quantity}", fontSize = 12.sp, modifier = Modifier.padding(end = 12.dp))
                            Text(text = formatRupiah(itm.price * itm.quantity), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray)

            // Totals
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val sub = items.sumOf { it.price * it.quantity }
                val discountAmount = (sub - totalAmount).coerceAtLeast(0.0)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", fontSize = 12.sp, color = Color.Gray)
                    Text(formatRupiah(sub), fontSize = 12.sp)
                }

                if (discountAmount > 0.0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Diskon / Potongan", fontSize = 12.sp, color = Color(0xFFD81B60), fontWeight = FontWeight.SemiBold)
                        Text("-${formatRupiah(discountAmount)}", fontSize = 12.sp, color = Color(0xFFD81B60), fontWeight = FontWeight.Bold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Akhir", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(formatRupiah(totalAmount), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF007A7E))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Jumlah Bayar", fontSize = 12.sp, color = Color.Gray)
                    Text(formatRupiah(paidAmount), fontSize = 12.sp)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Kembali", fontSize = 12.sp, color = Color.Gray)
                    val change = (paidAmount - totalAmount).coerceAtLeast(0.0)
                    Text(formatRupiah(change), fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray)

            // Footer Thank You
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = receiptFooter.ifBlank { "Terima kasih atas kunjungan Anda :)" },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF004D40),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ----------------------------------------------------
// 10. TRANSACTION HISTORY SCREEN
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val activeTxDetail by viewModel.activeTransactionDetail.collectAsStateWithLifecycle()
    val activeItems by viewModel.activeTransactionDetailItems.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var showDetailDialog by remember { mutableStateOf(false) }

    // Date Filtering States: null = ALL, otherwise millis representing start of day
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    var selectedDateLabel by remember { mutableStateOf("Semua Tanggal") }
    var selectedPaymentStatusFilter by remember { mutableStateOf("SEMUA") }
    var selectedPaymentMethodFilter by remember { mutableStateOf("SEMUA") }

    val idLocale = Locale("id", "ID")
    val dateFormatTitle = remember { SimpleDateFormat("EEEE, dd MMMM yyyy", idLocale) }
    val dateFormatShort = remember { SimpleDateFormat("dd/MM/yyyy", idLocale) }

    fun openDatePicker(currentMillis: Long = System.currentTimeMillis()) {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        val dpd = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                selectedDateMillis = selectedCal.timeInMillis
                selectedDateLabel = dateFormatShort.format(Date(selectedCal.timeInMillis))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        dpd.show()
    }

    // Filter transactions by date, search query, status, and method
    val filteredList = remember(txs, searchQuery, selectedDateMillis, selectedPaymentStatusFilter, selectedPaymentMethodFilter) {
        txs.filter { tx ->
            val matchesQuery = tx.id.contains(searchQuery, ignoreCase = true) ||
                    tx.customerName.contains(searchQuery, ignoreCase = true)

            val dateMillis = selectedDateMillis
            val matchesDate = if (dateMillis != null) {
                val startOfDay = dateMillis
                val endOfDay = startOfDay + (24 * 60 * 60 * 1000L)
                tx.timestamp in startOfDay until endOfDay
            } else true

            val matchesStatus = when (selectedPaymentStatusFilter) {
                "LUNAS" -> tx.paymentStatus == "LUNAS"
                "PIUTANG" -> tx.paymentStatus != "LUNAS"
                else -> true
            }

            val matchesMethod = when (selectedPaymentMethodFilter) {
                "SEMUA" -> true
                else -> tx.paymentMethod.equals(selectedPaymentMethodFilter, ignoreCase = true)
            }

            matchesQuery && matchesDate && matchesStatus && matchesMethod
        }
    }

    val totalAmountFiltered = remember(filteredList) {
        filteredList.sumOf { it.totalAmount }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { OptTopBar(title = "Riwayat & Cetak Transaksi", onBack = { viewModel.navigateBack() }) },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // DATE SELECTION CHIPS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Semua Tanggal Chip
                FilterChip(
                    selected = selectedDateMillis == null,
                    onClick = {
                        selectedDateMillis = null
                        selectedDateLabel = "Semua Tanggal"
                    },
                    label = { Text("Semua Tanggal", fontSize = 12.sp) },
                    leadingIcon = if (selectedDateMillis == null) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null
                )

                // Hari Ini Chip
                val todayStart = remember {
                    Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                FilterChip(
                    selected = selectedDateMillis == todayStart,
                    onClick = {
                        selectedDateMillis = todayStart
                        selectedDateLabel = "Hari Ini"
                    },
                    label = { Text("Hari Ini", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )

                // Kemarin Chip
                val yesterdayStart = remember {
                    Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_MONTH, -1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                FilterChip(
                    selected = selectedDateMillis == yesterdayStart,
                    onClick = {
                        selectedDateMillis = yesterdayStart
                        selectedDateLabel = "Kemarin"
                    },
                    label = { Text("Kemarin", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )

                // Pilih Tanggal Custom Chip
                val isCustomDate = selectedDateMillis != null && selectedDateMillis != todayStart && selectedDateMillis != yesterdayStart
                FilterChip(
                    selected = isCustomDate,
                    onClick = { openDatePicker(selectedDateMillis ?: System.currentTimeMillis()) },
                    label = {
                        Text(
                            if (isCustomDate) "📅 $selectedDateLabel" else "Pilih Tanggal...",
                            fontSize = 12.sp,
                            fontWeight = if (isCustomDate) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // DATE SUMMARY & PRINT DAILY REPORT CARD
            if (selectedDateMillis != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Color(0xFF004D40), modifier = Modifier.size(16.dp))
                                Text(
                                    text = dateFormatTitle.format(Date(selectedDateMillis!!)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF004D40)
                                )
                            }
                            IconButton(
                                onClick = {
                                    selectedDateMillis = null
                                    selectedDateLabel = "Semua Tanggal"
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus filter tanggal", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = "${filteredList.size} Transaksi ditemukan  •  Total: ${formatRupiah(totalAmountFiltered)}",
                            fontSize = 12.sp,
                            color = Color(0xFF007A7E),
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { viewModel.printDailyReport(context, selectedDateMillis!!) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cetak Rekap Penjualan Tanggal Ini di Printer", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                // Quick Print Report for Today when all dates selected
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.printDailyReport(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak Rekap Hari Ini", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { openDatePicker() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih Tanggal Cetak", fontSize = 12.sp)
                    }
                }
            }

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari No. Transaksi / Nama Pelanggan") },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Secondary Filter Dropdowns: Status & Metode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Status Filter Dropdown
                var statusDropdownExpanded by remember { mutableStateOf(false) }
                val currentStatusLabel = when (selectedPaymentStatusFilter) {
                    "LUNAS" -> "Lunas"
                    "PIUTANG" -> "Piutang / DP"
                    else -> "Semua Status"
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { statusDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(38.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF5F5F5), contentColor = Color(0xFF1D1B20)),
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(currentStatusLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = statusDropdownExpanded,
                        onDismissRequest = { statusDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Semua Status", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentStatusFilter = "SEMUA"
                                statusDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Lunas", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentStatusFilter = "LUNAS"
                                statusDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Piutang / DP", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentStatusFilter = "PIUTANG"
                                statusDropdownExpanded = false
                            }
                        )
                    }
                }

                // Method Filter Dropdown
                var methodDropdownExpanded by remember { mutableStateOf(false) }
                val currentMethodLabel = when (selectedPaymentMethodFilter) {
                    "CASH" -> "CASH"
                    "QRIS" -> "QRIS"
                    "TRANSFER" -> "TRANSFER"
                    else -> "Semua Metode"
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { methodDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(38.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF5F5F5), contentColor = Color(0xFF1D1B20)),
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(currentMethodLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = methodDropdownExpanded,
                        onDismissRequest = { methodDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Semua Metode", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentMethodFilter = "SEMUA"
                                methodDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("CASH", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentMethodFilter = "CASH"
                                methodDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("QRIS", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentMethodFilter = "QRIS"
                                methodDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("TRANSFER", fontSize = 12.sp) },
                            onClick = {
                                selectedPaymentMethodFilter = "TRANSFER"
                                methodDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(56.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Tidak ada transaksi pada filter / tanggal ini.", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    )
                ) {
                    items(filteredList, key = { it.id }) { tx ->
                        val isPaid = tx.paymentStatus == "LUNAS"

                        Card(
                            onClick = {
                                viewModel.selectTransactionDetail(tx)
                                showDetailDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = tx.id, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                    // Status Badge (LUNAS, DP, PIUTANG)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when (tx.paymentStatus) {
                                                    "LUNAS" -> Color(0xFFE8F5E9)
                                                    "DP" -> Color(0xFFFFF3E0)
                                                    else -> Color(0xFFFFEBEE)
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = tx.paymentStatus,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (tx.paymentStatus) {
                                                "LUNAS" -> Color(0xFF2E7D32)
                                                "DP" -> Color(0xFFEF6C00)
                                                else -> Color(0xFFC62828)
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color(0xFF007A7E))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = formatDateTime(tx.timestamp), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF007A7E))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Person, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.DarkGray)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = tx.customerName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF111D1D))
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Total Transaksi", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color.Gray)
                                        Text(text = formatRupiah(tx.totalAmount), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF007A7E))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFE0F2F1))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(text = tx.paymentMethod, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF004D40))
                                        }
                                    }
                                }

                                // Warning text for debts
                                if (!isPaid) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.4f))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Jatuh tempo: ${tx.dueDateTimestamp?.let { formatDateTime(it) } ?: "Segera"}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFC62828),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Sisa: ${formatRupiah(tx.remainingDebt)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Red
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(6.dp))

                                // Quick Action Row: Cetak Ulang & Rincian
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            viewModel.selectTransactionDetail(tx)
                                            showDetailDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Lihat Rincian", fontSize = 12.sp, color = Color.DarkGray)
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Button(
                                        onClick = {
                                            viewModel.reprintTransaction(tx, context)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cetak Ulang Struk", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail Receipt Dialog with payment settlement
    val detailTx = activeTxDetail
    if (showDetailDialog && detailTx != null) {
        val detail = detailTx
        Dialog(onDismissRequest = { showDetailDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Rincian Struk Transaksi", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF004D40))
                        IconButton(onClick = { showDetailDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup")
                        }
                    }

                    WarkopediaReceiptCard(
                        transactionId = detail.id,
                        timestamp = detail.timestamp,
                        customerName = detail.customerName,
                        paymentMethod = detail.paymentMethod,
                        items = activeItems,
                        totalAmount = detail.totalAmount,
                        paidAmount = detail.paidAmount
                    )

                    if (detail.paymentStatus != "LUNAS") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Kekurangan (Hutang)", fontSize = 12.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                            Text(text = formatRupiah(detail.remainingDebt), fontSize = 12.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                        }

                        // Settlement button (Debt/Piutang payment)
                        Button(
                            onClick = {
                                viewModel.settleTransactionDebt(detail)
                                Toast.makeText(context, "Hutang berhasil dilunasi!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("lunas_settle_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                        ) {
                            Text("Bayar Pelunasan (Lunas)", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.printReceipt(detail, activeItems, context)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cetak Ulang Struk", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { showDetailDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Tutup")
                        }
                    }
                }
            }
        }
    }
}

fun size12Modifier() = Modifier.size(12.dp)

// ----------------------------------------------------
// 11. REPORTS / LAPORAN SCREEN (Dynamic Canvas Graph)
// ----------------------------------------------------
@Composable
fun LaporanScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val allTxItems by viewModel.allTransactionItems.collectAsStateWithLifecycle()
    val isLoadingReports by viewModel.isLoadingReports.collectAsStateWithLifecycle()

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
                val lbls = listOf("06:00", "12:00", "18:00", "24:00")
                Pair(pts, lbls)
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
                val lbls = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                Pair(pts, lbls)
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
                val lbls = listOf("Mgg 1", "Mgg 2", "Mgg 3", "Mgg 4")
                Pair(pts, lbls)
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
            Color(0xFF007A7E), // Teal Primary
            Color(0xFF004D40), // Teal Tertiary (Dark)
            Color(0xFF26A69A), // Teal Accent
            Color(0xFF00897B), // Teal Medium
            Color(0xFF4DB6AC), // Teal Soft
            Color(0xFF80CBC4)  // Teal Light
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

    val totalSales = txs.filter { it.paymentStatus == "LUNAS" }.sumOf { it.totalAmount }
    val totalExpenses = expenses.sumOf { it.amount }
    val netProfit = totalSales - totalExpenses

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { OptTopBar(title = "Laporan Penjualan", onBack = { viewModel.navigateBack() }) },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        if (isLoadingReports) {
            Box(modifier = Modifier.padding(innerPadding)) {
                ReportSummarySkeleton()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Filter Period Pills: Hari Ini, Minggu Ini, Bulan Ini
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        LaporanPeriod.HARI_INI to "Hari Ini",
                        LaporanPeriod.MINGGU_INI to "Minggu Ini",
                        LaporanPeriod.BULAN_INI to "Bulan Ini"
                    ).forEach { (period, label) ->
                        val isSelected = selectedPeriod == period
                        val bgColor = if (isSelected) Color(0xFF007A7E) else Color.White
                        val textColor = if (isSelected) Color.White else Color(0xFF007A7E)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(bgColor)
                                .clickable { selectedPeriod = period }
                                .padding(horizontal = 22.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = textColor,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Summary Metric Cards: Total Penjualan, Jumlah Transaksi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Total Penjualan Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Total Penjualan",
                                fontSize = 12.sp,
                                color = Color(0xFF757575)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatRupiah(periodSales),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D1B20)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE8F5E9))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Aktif",
                                    fontSize = 11.sp,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Jumlah Transaksi Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Jumlah Transaksi",
                                fontSize = 12.sp,
                                color = Color(0xFF757575)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$periodTxCount",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D1B20)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE8F5E9))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$periodTxCount Transaksi",
                                    fontSize = 11.sp,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Card: Grafik Penjualan
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Grafik Penjualan",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1D1B20)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        SalesLineChart(
                            points = chartPoints,
                            labels = chartLabels,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Card: Penjualan per Kategori
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Penjualan per Kategori",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1D1B20)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (categorySalesList.isEmpty()) {
                            Text(
                                text = "Belum ada kategori yang terdaftar.",
                                fontSize = 12.sp,
                                color = Color.Gray,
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
                                            text = item.categoryName,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1D1B20)
                                        )
                                        Text(
                                            text = "${item.percentage}%",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1D1B20)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFFE0F2F1)),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        val fraction = (item.percentage / 100f).coerceIn(0f, 1f)
                                        if (fraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(fraction)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(item.barColor)
                                            )
                                        }
                                        // Small decorative dot at the right end of the track
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 6.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(item.barColor.copy(alpha = 0.5f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Ringkasan Laporan Penjualan",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.DarkGray,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            var reportStartDateMillis by remember {
                mutableStateOf(ReportDateRangeHelper.normalizeStartOfDay(System.currentTimeMillis()))
            }
            var reportEndDateMillis by remember {
                mutableStateOf(ReportDateRangeHelper.normalizeStartOfDay(System.currentTimeMillis()))
            }
            var showRangePickerDialog by remember { mutableStateOf(false) }

            val idLocale = Locale("id", "ID")
            val sdfReportDate = remember { SimpleDateFormat("dd/MM/yyyy", idLocale) }
            val sdfMonthYear = remember { SimpleDateFormat("MMM yyyy", idLocale) }

            val selectedRangeDays = remember(reportStartDateMillis, reportEndDateMillis) {
                ReportDateRangeHelper.calculateInclusiveDays(reportStartDateMillis, reportEndDateMillis)
            }
            val isMultiDayRange = selectedRangeDays > 1

            val rangeStartInclusive = remember(reportStartDateMillis) {
                ReportDateRangeHelper.normalizeStartOfDay(reportStartDateMillis)
            }
            val rangeEndInclusive = remember(reportEndDateMillis) {
                ReportDateRangeHelper.normalizeEndOfDayInclusive(reportEndDateMillis)
            }

            val selectedRangeTxs = remember(txs, rangeStartInclusive, rangeEndInclusive) {
                txs.filter { it.timestamp in rangeStartInclusive..rangeEndInclusive }
            }
            val selectedRangeExpenses = remember(expenses, rangeStartInclusive, rangeEndInclusive) {
                expenses.filter { it.timestamp in rangeStartInclusive..rangeEndInclusive }
            }

            val rangeSales = remember(selectedRangeTxs) {
                selectedRangeTxs.filter { it.paymentStatus == "LUNAS" }.sumOf { it.totalAmount }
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
                        showRangePickerDialog = false
                    }
                )
            }

            val reportDateLabel = if (isMultiDayRange) {
                "${sdfReportDate.format(Date(reportStartDateMillis))} - ${sdfReportDate.format(Date(reportEndDateMillis))} ($selectedRangeDays Hari)"
            } else {
                sdfReportDate.format(Date(reportStartDateMillis))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tanggal Laporan: $reportDateLabel",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF004D40),
                    modifier = Modifier.weight(1f)
                )

                TextButton(
                    onClick = { showRangePickerDialog = true },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pilih_tanggal_laporan_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "Pilih rentang tanggal", modifier = Modifier.size(15.dp), tint = Color(0xFF007A7E))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pilih Tanggal", fontSize = 12.sp, color = Color(0xFF007A7E), fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.printDailyReport(context, reportStartDateMillis, reportEndDateMillis)
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cetak_laporan_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    val printBtnText = if (isMultiDayRange) {
                        "Cetak ($selectedRangeDays Hr)"
                    } else {
                        "Cetak (${sdfReportDate.format(Date(reportStartDateMillis))})"
                    }
                    Text(printBtnText, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = {
                        exportReportToPdf(
                            context = context,
                            isMonthly = false,
                            transactions = selectedRangeTxs,
                            expenses = selectedRangeExpenses,
                            storeConfig = viewModel.storeConfig.value,
                            startDateMillis = rangeStartInclusive,
                            endDateMillis = rangeEndInclusive
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pdf_harian_rentang_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                    border = BorderStroke(1.dp, Color(0xFF007A7E)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isMultiDayRange) "PDF ($selectedRangeDays Hr)" else "PDF Harian",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        val (monthStart, monthEndInclusive) = ReportDateRangeHelper.getFullMonthBounds(reportStartDateMillis)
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
                    },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pdf_bulanan_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                    border = BorderStroke(1.dp, Color(0xFF007A7E)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "PDF Bulanan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            val fullMonthInfo = remember(reportStartDateMillis) {
                val (mStart, mEnd) = ReportDateRangeHelper.getFullMonthBounds(reportStartDateMillis)
                val lastDayNum = ReportDateRangeHelper.calculateInclusiveDays(mStart, mEnd)
                "PDF Bulanan mencakup full tgl 1 – $lastDayNum ${sdfMonthYear.format(Date(mStart))}"
            }
            Text(
                text = fullMonthInfo,
                fontSize = 11.sp,
                color = Color(0xFF757575),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Total statistics rows (reflecting selected date / 1-90 day range)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ringkasan Periode ($reportDateLabel)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF007A7E)
                    )
                    LaporanSummaryRow(title = "Total Pendapatan Bersih", value = formatRupiah(rangeSales), color = Color(0xFF2E7D32))
                    LaporanSummaryRow(title = "Total Pengeluaran Toko", value = formatRupiah(rangeExpensesTotal), color = Color(0xFFC62828))
                    Divider()
                    LaporanSummaryRow(
                        title = "Keuntungan Bersih",
                        value = formatRupiah(rangeNetProfit),
                        color = if (rangeNetProfit >= 0) Color(0xFF007A7E) else Color.Red,
                        bold = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Revenue and Expense Details (defaults to matching the selected date / range!)
            var showAllReportActivities by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (!showAllReportActivities) "Aktivitas ($reportDateLabel)" else "Semua Aktivitas Keuangan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.DarkGray,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showAllReportActivities,
                    onClick = { showAllReportActivities = false },
                    label = { Text("Sesuai Periode (${selectedRangeTxs.size + selectedRangeExpenses.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("laporan_filter_periode_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFE0F2F1),
                        selectedLabelColor = Color(0xFF004D40)
                    )
                )
                FilterChip(
                    selected = showAllReportActivities,
                    onClick = { showAllReportActivities = true },
                    label = { Text("Semua (${txs.size + expenses.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("laporan_filter_semua_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFE0F2F1),
                        selectedLabelColor = Color(0xFF004D40)
                    )
                )
            }

            val sourceTxsForList = if (!showAllReportActivities) selectedRangeTxs else txs
            val sourceExpensesForList = if (!showAllReportActivities) selectedRangeExpenses else expenses
            val activities = (sourceTxsForList.map { ActivityItem(it.id, it.customerName, it.totalAmount, it.timestamp, true) } +
                              sourceExpensesForList.map { ActivityItem(it.description, "Toko", it.amount, it.timestamp, false) })
                .sortedByDescending { it.timestamp }

            if (activities.isEmpty()) {
                Text("Belum ada aktivitas pada periode ini.", color = Color.Gray, fontSize = 12.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                    activities.forEach { act ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = act.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = formatDateTime(act.timestamp), fontSize = 10.sp, color = Color.Gray)
                                }
                                Text(
                                    text = (if (act.isIncome) "+" else "-") + formatRupiah(act.amount),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (act.isIncome) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                val allShifts by viewModel.allShifts.collectAsStateWithLifecycle()
                val closedShifts = remember(allShifts) { allShifts.filter { it.isClosed } }

                Text(
                    text = "Riwayat Tutup Hari & Collection (${closedShifts.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (closedShifts.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(modifier = Modifier.padding(16.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Belum ada riwayat sesi tutup hari tersimpan.", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        closedShifts.take(15).forEach { shift ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(1.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Shift ${shift.shiftDate}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color(0xFF1D1B20)
                                            )
                                            val openStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(shift.openTime))
                                            val closeStr = if (shift.closeTime != null) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(shift.closeTime)) else "-"
                                            Text(
                                                text = "Jam: $openStr - $closeStr • ${shift.openedBy}",
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                        val diffBadgeColor = when {
                                            shift.cashDifference == 0.0 -> Color(0xFF2E7D32)
                                            shift.cashDifference > 0.0 -> Color(0xFF1565C0)
                                            else -> Color(0xFFC62828)
                                        }
                                        val diffBadgeText = when {
                                            shift.cashDifference == 0.0 -> "PAS"
                                            shift.cashDifference > 0.0 -> "LEBIH +${formatRupiah(shift.cashDifference)}"
                                            else -> "KURANG -${formatRupiah(-shift.cashDifference)}"
                                        }
                                        Surface(
                                            color = diffBadgeColor.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = diffBadgeText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = diffBadgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Omzet (${shift.totalTransactions} Tx):", fontSize = 11.sp, color = Color.Gray)
                                        Text(formatRupiah(shift.totalSales), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Kas Fisik Dihitung:", fontSize = 11.sp, color = Color.Gray)
                                        Text(formatRupiah(shift.actualCash), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.currentViewingShift.value = shift
                                                viewModel.showShiftReceiptDialog.value = true
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Lihat Struk", fontSize = 11.sp)
                                        }

                                        Button(
                                            onClick = {
                                                viewModel.printShiftCloseReceipt(shift, context)
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                            shape = RoundedCornerShape(8.dp),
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
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(112.dp)
                )
            }
        }
    }
}
}

data class ActivityItem(val title: String, val subtitle: String, val amount: Double, val timestamp: Long, val isIncome: Boolean)

@Composable
fun LaporanSummaryRow(title: String, value: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, fontSize = 13.sp, color = if (bold) Color.Black else Color.Gray, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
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
                val normalizedY = if (maxVal > minVal) ((value - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f) else 0f
                val y = height - bottomPadding - (normalizedY * usableHeight)
                Offset(x, y)
            }

            // Build smooth curve path
            val path = Path()
            coords.forEachIndexed { i, pt ->
                if (i == 0) {
                    path.moveTo(pt.x, pt.y)
                } else {
                    val prev = coords[i - 1]
                    val controlX1 = prev.x + (pt.x - prev.x) / 2f
                    val controlY1 = prev.y
                    val controlX2 = prev.x + (pt.x - prev.x) / 2f
                    val controlY2 = pt.y
                    path.cubicTo(controlX1, controlY1, controlX2, controlY2, pt.x, pt.y)
                }
            }

            // Fill gradient under curve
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
                        Color(0x35007A7E),
                        Color(0x15007A7E),
                        Color(0x02007A7E)
                    ),
                    startY = topPadding,
                    endY = height - bottomPadding
                )
            )

            // Draw line stroke
            drawPath(
                path = path,
                color = Color(0xFF007A7E),
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Draw circular node points
            coords.forEach { pt ->
                // Outer circle border
                drawCircle(
                    color = Color(0xFF004D40),
                    radius = pointRadius,
                    center = pt,
                    style = Stroke(width = pointBorderWidth)
                )
                // Inner white circle
                drawCircle(
                    color = Color.White,
                    radius = (pointRadius - (pointBorderWidth / 2)).coerceAtLeast(1f),
                    center = pt
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Time / date labels at bottom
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
                    color = Color(0xFF757575),
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

// ----------------------------------------------------
// SYSTEM COMPOSABLE UTIL: OPTIMIZED TOP APP BAR
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(text = title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xFF007A7E),
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White
        )
    )
}

// ----------------------------------------------------
// CAMERA PREVIEW AND PDF REPORT EXPORT FUNCTIONS
// ----------------------------------------------------
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onBarcodeDetected: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(lifecycleOwner) {
        val executor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                
                cameraProvider.unbindAll()
                
                if (onBarcodeDetected != null) {
                    val barcodeScanner = try {
                        BarcodeScanning.getClient()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        null
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        
                    imageAnalysis.setAnalyzer(executor) { imageProxy ->
                        @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
                        val mediaImage = imageProxy.image
                        if (mediaImage != null && barcodeScanner != null) {
                            try {
                                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                barcodeScanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        for (barcode in barcodes) {
                                            val rawValue = barcode.rawValue
                                            if (rawValue != null && rawValue.isNotBlank()) {
                                                onBarcodeDetected(rawValue)
                                                break
                                            }
                                        }
                                    }
                                    .addOnFailureListener {
                                        it.printStackTrace()
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                imageProxy.close()
                            }
                        } else {
                            imageProxy.close()
                        }
                    }
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } else {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, executor)
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

fun exportReportToPdf(
    context: Context,
    isMonthly: Boolean,
    transactions: List<Transaction>,
    expenses: List<Expense>,
    storeConfig: StoreConfig,
    startDateMillis: Long? = null,
    endDateMillis: Long? = null
) {
    shareReportPdfToSystem(
        context = context,
        isMonthly = isMonthly,
        transactions = transactions,
        expenses = expenses,
        storeConfig = storeConfig,
        startDateMillis = startDateMillis,
        endDateMillis = endDateMillis
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun BluetoothPrinterDialog(
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val devices by viewModel.bluetoothDevices.collectAsStateWithLifecycle()
    val isScanning by viewModel.isBluetoothScanning.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.bluetoothConnectionStatus.collectAsStateWithLifecycle()
    val connectedPrinterName by viewModel.connectedPrinterName.collectAsStateWithLifecycle()

    var manualMac by remember { mutableStateOf("") }
    var showHelp by remember { mutableStateOf(false) }

    // Request connect permission on newer Android versions, otherwise location for discovery
    val connectPermissionState = rememberPermissionState(
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            "android.permission.BLUETOOTH_CONNECT"
        } else {
            "android.permission.ACCESS_FINE_LOCATION"
        }
    )

    LaunchedEffect(Unit) {
        if (!connectPermissionState.status.isGranted) {
            connectPermissionState.launchPermissionRequest()
        } else {
            viewModel.startBluetoothScan(context)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = null,
                        tint = Color(0xFF007A7E),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Printer Bluetooth", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                IconButton(onClick = { showHelp = !showHelp }) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "Bantuan",
                        tint = Color(0xFF007A7E)
                    )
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
                // Troubleshooting Help Box
                if (showHelp) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "💡 Cara Menghubungkan Printer Bluetooth:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFFE65100)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "1. Hidupkan Printer Thermal Bluetooth Anda.\n" +
                                       "2. Buka Pengaturan HP -> Bluetooth, lalu Pasangkan (Pair) printer (PIN default: 0000 / 1234).\n" +
                                       "3. Tekan 'Pindai Lagi' di bawah atau masukkan MAC Address printer jika tidak muncul.\n" +
                                       "4. Klik 'Hubungkan' dan gunakan tombol 'Tes Cetak' untuk uji kertas.",
                                fontSize = 11.sp,
                                color = Color(0xFF5D4037),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Connection status card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (connectedPrinterName != null) Color(0xFFE8F5E9) else Color(0xFFF5F5F5)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (connectedPrinterName != null) Icons.Default.BluetoothConnected else Icons.Default.BluetoothDisabled,
                                contentDescription = null,
                                tint = if (connectedPrinterName != null) Color(0xFF2E7D32) else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Status: $connectionStatus",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (connectedPrinterName != null) Color(0xFF2E7D32) else Color.Black
                                )
                                if (connectedPrinterName != null) {
                                    Text(
                                        text = "Aktif: $connectedPrinterName",
                                        fontSize = 11.sp,
                                        color = Color.DarkGray
                                    )
                                }
                            }
                        }

                        if (connectedPrinterName != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.printTestReceipt(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tes Cetak Struk", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { viewModel.disconnectPrinter() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text("Putuskan", fontSize = 11.sp, color = Color.Red)
                                }
                            }
                        }
                    }
                }

                // List Devices Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Perangkat Bluetooth",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        TextButton(
                            onClick = {
                                if (connectPermissionState.status.isGranted) {
                                    viewModel.startBluetoothScan(context)
                                } else {
                                    connectPermissionState.launchPermissionRequest()
                                }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Pindai Lagi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // List Devices
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (devices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tidak ada perangkat terdeteksi.", color = Color.Gray, fontSize = 12.sp)
                        }
                    } else {
                        devices.forEach { dev ->
                            val isCurrent = connectedPrinterName == dev.first
                            Card(
                                onClick = {
                                    if (isCurrent) {
                                        viewModel.disconnectPrinter()
                                    } else {
                                        viewModel.connectToPrinter(dev.first, dev.second, context)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCurrent) Color(0xFFE8F5E9) else Color(0xFFF9F9F9)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isCurrent) Color(0xFF2E7D32) else Color.LightGray.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.first, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text(dev.second, fontSize = 10.sp, color = Color.Gray)
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isCurrent) Color(0xFFC8E6C9) else Color(0xFFE0F2F1))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isCurrent) "Aktif" else "Hubungkan",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) Color(0xFF2E7D32) else Color(0xFF007A7E)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Manual MAC Input Option
                Divider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray.copy(alpha = 0.5f))
                Text(
                    text = "Sambung Manual via MAC Address",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualMac,
                        onValueChange = { manualMac = it },
                        placeholder = { Text("00:11:22:33:44:55", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        shape = RoundedCornerShape(8.dp)
                    )
                    Button(
                        onClick = {
                            if (manualMac.isNotBlank()) {
                                viewModel.connectToPrinter("Printer Thermal Custom", manualMac.trim().uppercase(), context)
                            } else {
                                Toast.makeText(context, "Masukkan MAC Address printer!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(8.dp),
                        enabled = manualMac.isNotBlank()
                    ) {
                        Text("Hubungkan", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
            ) {
                Text("Selesai")
            }
        }
    )
}

// ----------------------------------------------------
// 12. BACKUP & RESTORE DATABASE SCREEN
// ----------------------------------------------------
@Composable
fun BackupScreen(viewModel: CashierViewModel) {
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    var lastBackupPath by remember { mutableStateOf<String?>(null) }
    var lastBackupFile by remember { mutableStateOf<File?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    var selectedFileContent by remember { mutableStateOf<String?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }

    // System File Picker for restoring JSON file directly without manual typing
    val restoreFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val content = inputStream.bufferedReader().use { it.readText() }
                    if (content.isNotBlank()) {
                        selectedFileContent = content
                        var name = "File Cadangan (.json)"
                        try {
                            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (nameIdx != -1 && cursor.moveToFirst()) {
                                    name = cursor.getString(nameIdx)
                                }
                            }
                        } catch (_: Exception) {}
                        selectedFileName = name
                        showRestoreConfirmDialog = true
                    } else {
                        Toast.makeText(context, "File cadangan kosong!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal membaca file cadangan: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { OptTopBar(title = "Backup & Pulihkan Database", onBack = { viewModel.navigateBack() }) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Cadangkan & Pulihkan Data Toko (JSON)",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF004D40),
                modifier = Modifier.padding(top = 8.dp)
            )

            // Status Database
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Storage, contentDescription = null, tint = Color(0xFF007A7E))
                        Text("Status Database Lokalan (Room)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF004D40))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${products.size}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF007A7E))
                            Text("Produk", fontSize = 11.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${categories.size}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF007A7E))
                            Text("Kategori", fontSize = 11.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${customers.size}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF007A7E))
                            Text("Pelanggan", fontSize = 11.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${transactions.size}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF007A7E))
                            Text("Transaksi", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // SECTION 1: EXPORT BACKUP
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE8F5E9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null, tint = Color(0xFF2E7D32))
                        }
                        Column {
                            Text("1. Cadangkan ke Penyimpanan Internal", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1D1B20))
                            Text("Simpan cadangan lengkap dalam format JSON", fontSize = 11.sp, color = Color.Gray)
                        }
                    }

                    Text(
                        text = "Ekspor seluruh database toko (Katalog, Transaksi, Laporan, Pengeluaran, Pelanggan, dan Setting) menjadi file JSON di folder Dokumen HP.",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )

                    Button(
                        onClick = {
                            isExporting = true
                            viewModel.exportBackup(context) { success, json, file ->
                                isExporting = false
                                if (success) {
                                    lastBackupPath = file?.absolutePath
                                    lastBackupFile = file
                                    Toast.makeText(context, "Backup Berhasil Disimpan!\n${file?.name}", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Gagal backup: $json", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        enabled = !isExporting
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Membuat File Backup...")
                        } else {
                            Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cadangkan Database Sekarang", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (lastBackupPath != null) {
                        Surface(
                            color = Color(0xFFEAF5F5),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("File Tersimpan di Perangkat:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF007A7E))
                                Text(lastBackupPath ?: "", fontSize = 11.sp, color = Color.DarkGray, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        lastBackupFile?.let { f ->
                                            try {
                                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/json"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan File Backup"))
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Gagal membagikan: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bagikan / Kirim File Backup", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // TOMBOL 2: PULIHKAN / RESTORE DATABASE
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE0F2F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = Color(0xFF007A7E))
                        }
                        Column {
                            Text("2. Pulihkan Database", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF1D1B20))
                            Text("Pilih file cadangan JSON dari penyimpanan HP", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    Text(
                        text = "Tekan tombol di bawah untuk memilih file backup (.json). Data toko akan dipulihkan secara otomatis tanpa perlu mengisi manual.",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )

                    Button(
                        onClick = {
                            restoreFilePicker.launch("*/*")
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        enabled = !isRestoring
                    ) {
                        if (isRestoring) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Memulihkan Data...")
                        } else {
                            Icon(imageVector = Icons.Default.RestorePage, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pilih File & Pulihkan Database", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // CONFIRM RESTORE DIALOG
    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            icon = { Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFF007A7E)) },
            title = { Text("Konfirmasi Pulihkan Database?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "File: ${selectedFileName ?: "File Cadangan"}\n\n" +
                    "Sistem akan membaca dan menggabungkan data produk, pelanggan, dan transaksi ke dalam database lokal toko Anda. Lanjutkan proses pemulihan?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val content = selectedFileContent
                        if (!content.isNullOrBlank()) {
                            showRestoreConfirmDialog = false
                            isRestoring = true
                            viewModel.restoreBackup(content) { success, summary ->
                                isRestoring = false
                                Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Ya, Pulihkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

// ----------------------------------------------------
// 13. SETTINGS / PENGATURAN SCREEN
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: CashierViewModel) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val loggedInUser by viewModel.loggedInUser.collectAsStateWithLifecycle()
    val isAdmin = loggedInUser?.isAdmin == true

    var showEditStoreDialog by remember { mutableStateOf(false) }
    var showCleanupConfirmDialog by remember { mutableStateOf(false) }
    var cleanupResultDialogText by remember { mutableStateOf<String?>(null) }
    var showChangeAdminPinDialog by remember { mutableStateOf(false) }
    var showChangeKasirPinDialog by remember { mutableStateOf(false) }
    var showResetTotalSoldDialog by remember { mutableStateOf(false) }

    val lastSalesResetTimestamp by viewModel.lastSalesResetTimestamp.collectAsStateWithLifecycle()
    val productSalesStats by viewModel.productSalesStats.collectAsStateWithLifecycle()
    val totalSoldSum = remember(productSalesStats) { productSalesStats.values.sum() }
    val lastResetText = remember(lastSalesResetTimestamp) {
        if (lastSalesResetTimestamp > 0L) {
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
            sdf.format(Date(lastSalesResetTimestamp))
        } else {
            "Belum pernah di-reset (sejak awal)"
        }
    }
    val allAuditLogs by viewModel.allAuditLogs.collectAsStateWithLifecycle()
    val kasirLogsCount = remember(allAuditLogs) { allAuditLogs.count { it.actorRole.equals("KASIR", ignoreCase = true) } }
    val adminLogsCount = remember(allAuditLogs) { allAuditLogs.count { it.actorRole.equals("ADMIN", ignoreCase = true) } }
    val latestLog = remember(allAuditLogs) { allAuditLogs.maxByOrNull { it.timestamp } }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            OptTopBar(
                title = "Pengaturan Aplikasi",
                onBack = { viewModel.navigateBack() }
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // CARD 1: INFORMASI TOKO
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD2ECEC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = null,
                                tint = Color(0xFF007A7E)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Informasi Toko", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111D1D))
                            Text("Pengaturan profil & identitas usaha", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF007A7E))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFB2DFDB).copy(alpha = 0.6f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row {
                            Text("Nama Toko: ", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF007A7E))
                            Text(storeConfig.storeName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF111D1D))
                        }
                        Row {
                            Text("Alamat: ", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF007A7E))
                            Text(storeConfig.storeAddress, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color(0xFF111D1D))
                        }
                        Row {
                            Text("Kasir / Owner: ", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF007A7E))
                            Text(storeConfig.ownerName, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color(0xFF111D1D))
                        }
                        Row {
                            Text("Pesan Footer Struk: ", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF007A7E))
                            Text(storeConfig.receiptFooter.ifBlank { "Terima kasih atas kunjungan Anda :)" }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF004D40))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { showEditStoreDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Informasi Toko", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // CARD 2: KEAMANAN & UBAH PIN ADMIN / KASIR
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEDE7F6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFF512DA8)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keamanan & Ubah PIN", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF1D1B20))
                            Text("Kelola proteksi PIN akses Administrator & Kasir", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Akun Aktif Saat Ini:", fontSize = 12.sp, color = Color.Gray)
                            Text(
                                text = loggedInUser?.username?.ifBlank { if (isAdmin) "Administrator" else "Kasir" } ?: (if (isAdmin) "Administrator" else "Kasir"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF1D1B20)
                            )
                        }
                        Surface(
                            color = if (isAdmin) Color(0xFFE8F5E9) else Color(0xFFE0F2F1),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isAdmin) Color(0xFF81C784) else Color(0xFF80CBC4))
                        ) {
                            Text(
                                text = if (isAdmin) "AKUN ADMIN" else "AKUN KASIR",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAdmin) Color(0xFF2E7D32) else Color(0xFF007A7E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = Color(0xFF512DA8),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "PIN Admin terlindungi secara rahasia dan tidak dapat dilihat oleh akun Kasir.",
                                fontSize = 11.sp,
                                color = Color(0xFF424242)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showChangeAdminPinDialog = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ubah PIN Admin", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        if (isAdmin) {
                            OutlinedButton(
                                onClick = { showChangeKasirPinDialog = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFF007A7E)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E))
                            ) {
                                Icon(imageVector = Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ubah PIN Kasir", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                }
            }

            // CARD: LOG AKTIVITAS (KASIR & ADMIN)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.HistoryEdu,
                                contentDescription = null,
                                tint = Color(0xFF007A7E)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Log Aktivitas (Kasir & Admin)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111D1D))
                            Text("Riwayat aktivitas operasional kasir & admin dengan tanggal dan jam", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    // Summary Badges Row (Total, Kasir, Admin)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF7FAFA),
                            border = BorderStroke(1.dp, Color(0xFFB2DFDB))
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total Log", fontSize = 10.5.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                                Text("${allAuditLogs.size}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007A7E))
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFE0F7FA).copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Color(0xFF80DEEA))
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Aktivitas Kasir", fontSize = 10.5.sp, color = Color(0xFF006064), fontWeight = FontWeight.Medium)
                                Text("$kasirLogsCount", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00838F))
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEDE7F6).copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Color(0xFFB39DDB))
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Aktivitas Admin", fontSize = 10.5.sp, color = Color(0xFF311B92), fontWeight = FontWeight.Medium)
                                Text("$adminLogsCount", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF512DA8))
                            }
                        }
                    }

                    // Preview Latest Activity if exists
                    if (latestLog != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFAFAFA),
                            border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isKasir = latestLog.actorRole.equals("KASIR", ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (isKasir) Color(0xFFE0F2F1) else Color(0xFFEDE7F6)
                                    ) {
                                        Text(
                                            text = if (isKasir) "KASIR: ${latestLog.actorName}" else "ADMIN: ${latestLog.actorName}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isKasir) Color(0xFF007A7E) else Color(0xFF512DA8),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    val sdfDate = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                                    Text(
                                        text = sdfDate.format(Date(latestLog.timestamp)),
                                        fontSize = 10.5.sp,
                                        color = Color.Gray,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = "${latestLog.targetItem}: ${latestLog.description}",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF333333),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.navigateTo(Screen.AUDIT_LOG) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.HistoryEdu, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Log Aktivitas Lengkap", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // CARD 3: FITUR & PEMINDAI BARCODE
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD2ECEC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = Color(0xFF004D40)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pemindai Barcode", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Pengaturan tombol pemindai barcode", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tombol Barcode Kasir", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                text = if (storeConfig.isBarcodeEnabled) "Tombol pemindai barcode aktif di layar kasir" else "Tombol pemindai barcode dinonaktifkan",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = storeConfig.isBarcodeEnabled,
                            onCheckedChange = { viewModel.setBarcodeEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF007A7E)
                            )
                        )
                    }
                }
            }

            // CARD 3: PENGATURAN PRINTER BLUETOOTH
            val connectedPrinterName by viewModel.connectedPrinterName.collectAsStateWithLifecycle()
            val printerPaperSize by viewModel.printerPaperSize.collectAsStateWithLifecycle()
            var showBluetoothDialogInSettings by remember { mutableStateOf(false) }

            if (showBluetoothDialogInSettings) {
                BluetoothPrinterDialog(
                    viewModel = viewModel,
                    onDismiss = { showBluetoothDialogInSettings = false }
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE8F5E9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pengaturan Printer Kasir", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Kelola koneksi & ukuran kertas hasil cetak", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    if (connectedPrinterName == null) {
                        // Printer not connected
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BluetoothDisabled,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Printer Bluetooth belum terhubung",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Button(
                                onClick = { showBluetoothDialogInSettings = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hubungkan Printer", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    } else {
                        // Printer is connected
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Printer Aktif", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF007A7E))
                                    Text(connectedPrinterName ?: "-", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                TextButton(
                                    onClick = { showBluetoothDialogInSettings = true },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF007A7E))
                                ) {
                                    Text("Ganti Printer", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))

                            Text(
                                text = "Ukuran Kertas & Layout Hasil Cetak",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = Color.DarkGray
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 58mm Option
                                Card(
                                    onClick = { viewModel.setPrinterPaperSize("58mm") },
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (printerPaperSize == "58mm") Color(0xFFE0F2F1) else Color.White
                                    ),
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (printerPaperSize == "58mm") Color(0xFF007A7E) else Color.LightGray.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "58mm (Kecil)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (printerPaperSize == "58mm") Color(0xFF007A7E) else Color.Black
                                        )
                                        Text(
                                            text = "Kapasitas 32 karakter per baris",
                                            fontSize = 10.sp,
                                            color = Color.Gray,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                // 80mm Option
                                Card(
                                    onClick = { viewModel.setPrinterPaperSize("80mm") },
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (printerPaperSize == "80mm") Color(0xFFE0F2F1) else Color.White
                                    ),
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (printerPaperSize == "80mm") Color(0xFF007A7E) else Color.LightGray.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "80mm (Besar)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (printerPaperSize == "80mm") Color(0xFF007A7E) else Color.Black
                                        )
                                        Text(
                                            text = "Kapasitas 48 karakter per baris",
                                            fontSize = 10.sp,
                                            color = Color.Gray,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = { viewModel.printTestReceipt(context) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0F2F1), contentColor = Color(0xFF007A7E)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF007A7E).copy(alpha = 0.4f))
                            ) {
                                Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cetak Struk Uji Coba (Test Print)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // CARD: PEMBARUAN APLIKASI (AUTO-UPDATE)
            val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
            val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = Color(0xFF007A7E)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pembaruan Aplikasi", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Pengecekan versi rilis terbaru secara otomatis", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    // Current version info row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Versi Terpasang Saat Ini:", fontSize = 12.sp, color = Color.Gray)
                            Text(
                                text = "v${com.example.BuildConfig.VERSION_NAME} (Build ${com.example.BuildConfig.VERSION_CODE})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF1D1B20)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(1.dp, Color(0xFF81C784))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text("Auto-Update Aktif", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                            }
                        }
                    }

                    // Result card feedback if available
                    if (updateCheckResult != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        when (val res = updateCheckResult) {
                            is com.example.util.UpdateCheckResult.UpdateAvailable -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFFF3E0),
                                    border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.NewReleases, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(18.dp))
                                            Text("Versi Baru Ditemukan: v${res.info.versionName}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFE65100))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(res.info.changelog.take(120) + if (res.info.changelog.length > 120) "..." else "", fontSize = 11.sp, color = Color(0xFF5D4037))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { viewModel.openUpdateDialog() },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Lihat Detail & Unduh Update", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            is com.example.util.UpdateCheckResult.NoUpdateAvailable -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFE8F5E9),
                                    border = BorderStroke(1.dp, Color(0xFF81C784)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                        Text("Aplikasi Anda sudah versi terbaru (v${res.currentVersion})", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF2E7D32))
                                    }
                                }
                            }
                            is com.example.util.UpdateCheckResult.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFEBEE),
                                    border = BorderStroke(1.dp, Color(0xFFEF5350)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                                        Text(res.message, fontSize = 11.sp, color = Color(0xFFC62828))
                                    }
                                }
                            }
                            else -> {}
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Check Now Button
                    Button(
                        onClick = {
                            viewModel.checkForUpdates(manual = true) { res ->
                                when (res) {
                                    is com.example.util.UpdateCheckResult.UpdateAvailable -> {
                                        Toast.makeText(context, "Pembaruan v${res.info.versionName} tersedia!", Toast.LENGTH_SHORT).show()
                                    }
                                    is com.example.util.UpdateCheckResult.NoUpdateAvailable -> {
                                        Toast.makeText(context, "Aplikasi Anda sudah versi terbaru!", Toast.LENGTH_SHORT).show()
                                    }
                                    is com.example.util.UpdateCheckResult.Error -> {
                                        Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isCheckingUpdate
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Memeriksa Pembaruan...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Periksa Pembaruan Sekarang", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // CARD: BACKUP & SINKRONISASI DATA
            val firebaseSyncStatus by viewModel.firebaseSyncStatus.collectAsStateWithLifecycle()
            val isFirebaseSyncing by viewModel.isFirebaseSyncing.collectAsStateWithLifecycle()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFF3E0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = Color(0xFFE65100)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Backup & Sinkronisasi Data", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Cadangkan & pulihkan produk, kategori & transaksi", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    // Status
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF8E1),
                        border = BorderStroke(1.dp, Color(0xFFFFE082)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(16.dp))
                            Text(
                                text = "Status: $firebaseSyncStatus",
                                fontSize = 12.sp,
                                color = Color(0xFFE65100),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Backup manual button
                    Button(
                        onClick = {
                            viewModel.backupAllDataToFirebase { success, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        enabled = !isFirebaseSyncing,
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isFirebaseSyncing) "Sedang Mencadangkan..." else "Cadangkan Data Sekarang",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Restore on reinstall / ganti HP button
                    OutlinedButton(
                        onClick = {
                            viewModel.restoreAllDataFromFirebase { success, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF007A7E)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                        enabled = !isFirebaseSyncing,
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isFirebaseSyncing) "Sedang Memulihkan..." else "Pulihkan Semua Data Sekarang",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Clean duplicate products button
                    OutlinedButton(
                        onClick = {
                            viewModel.cleanupDuplicateProducts { deletedCount ->
                                if (deletedCount > 0) {
                                    Toast.makeText(context, "Berhasil membersihkan $deletedCount produk duplikat!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Tidak ada produk duplikat ditemukan. Data sudah rapi!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF007A7E)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Bersihkan Produk Duplikat",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Rapihkan Struktur Database Firebase
                    Button(
                        onClick = { showCleanupConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        enabled = !isFirebaseSyncing,
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isFirebaseSyncing) "Sedang Merapikan Database..." else "Rapihkan Struktur Database Cloud",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // CARD: RESET TOTAL TERJUAL
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = Color(0xFF007A7E)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reset Total Terjual", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111D1D))
                            Text("Atur ulang angka akumulasi penjualan produk menjadi nol (0)", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    // Info box
                    Surface(
                        color = Color(0xFFF7FAFA),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFB2DFDB)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Akumulasi Terjual Saat Ini:", fontSize = 12.sp, color = Color.DarkGray)
                                Surface(
                                    color = if (totalSoldSum > 0) Color(0xFFE0F2F1) else Color(0xFFEEEEEE),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "$totalSoldSum Unit",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (totalSoldSum > 0) Color(0xFF007A7E) else Color.Gray,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Waktu Reset Terakhir:", fontSize = 11.5.sp, color = Color.Gray)
                                Text(lastResetText, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = Color(0xFF424242))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "• Riwayat nota transaksi masa lalu tetap tersimpan aman dan tidak terhapus.\n• Fitur ini menyetel ulang akumulasi penjualan produk kembali ke 0 untuk memulai periode atau pembukuan baru.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { showResetTotalSoldDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Total Terjual Menjadi Nol", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // CARD 4: OTORISASI MODE OFFLINE KASIR (ADMIN ONLY)
            if (loggedInUser?.isAdmin == true) {
                val todayOfflineCode by viewModel.todayOfflineAuthCode.collectAsStateWithLifecycle()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE0F2F1)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = Color(0xFF007A7E)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Otorisasi Mode Offline Kasir", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("Kode verifikasi untuk mengizinkan kasir saat tanpa internet", fontSize = 12.sp, color = Color.Gray)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                        Text(
                            "Jika kasir mengalami putus koneksi internet, berikan kode dinamis hari ini atau gunakan PIN Admin:",
                            fontSize = 12.sp,
                            color = Color(0xFF424242)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            color = Color(0xFFF7FAFA),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFB2DFDB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Kode Otorisasi Hari Ini:", fontSize = 11.sp, color = Color.Gray)
                                    Text(
                                        text = todayOfflineCode,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        color = Color(0xFF007A7E)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Kode Offline", todayOfflineCode))
                                        Toast.makeText(context, "Kode offline $todayOfflineCode disalin!", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Salin Kode", fontSize = 11.5.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "• Kasir juga bisa membuka kunci offline dengan memasukkan PIN Admin Anda.\n• Ketika perangkat online kembali, aplikasi akan otomatis menyinkronkan seluruh transaksi ke server.",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // CARD 5: LISENSI APLIKASI
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD2ECEC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = Color(0xFF007A7E)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lisensi Aplikasi (Aksya Pro)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Informasi lisensi terikat perangkat", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status Lisensi:", fontSize = 13.sp, color = Color.Gray)
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE8F5E9), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "AKTIF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val savedKey = remember { LicenseManager.getSavedLicenseKey(context) ?: "-" }
                    val currentHwid = remember { LicenseManager.getDeviceHWID(context) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Kunci Aktif:", fontSize = 13.sp, color = Color.Gray)
                        Text(savedKey, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("HWID Perangkat:", fontSize = 13.sp, color = Color.Gray)
                        Text(
                            text = if (currentHwid.length > 18) currentHwid.take(18) + "..." else currentHwid,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            com.aaasolusi.gate.AaaSolusiGate.clearSavedSession(context)
                            LicenseManager.clearLicense(context)
                            Toast.makeText(context, "Lisensi dihapus. Silakan login kembali.", Toast.LENGTH_SHORT).show()
                            val hostActivity = context as? Activity
                            if (hostActivity != null) {
                                com.aaasolusi.gate.AaaSolusiGate.init(hostActivity)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hapus Lisensi & Logout", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(112.dp)
            )
        }
    }

    // DIALOG EDIT INFORMASI TOKO
    if (showEditStoreDialog) {
        var nameInput by remember { mutableStateOf(storeConfig.storeName) }
        var addressInput by remember { mutableStateOf(storeConfig.storeAddress) }
        var ownerInput by remember { mutableStateOf(storeConfig.ownerName) }
        var footerInput by remember { mutableStateOf(storeConfig.receiptFooter) }

        AlertDialog(
            onDismissRequest = { showEditStoreDialog = false },
            title = { Text("Edit Informasi Toko & Struk") },
            text = {
                Column {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nama Toko") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        label = { Text("Alamat") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                    OutlinedTextField(
                        value = ownerInput,
                        onValueChange = { ownerInput = it },
                        label = { Text("Nama Owner") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                    OutlinedTextField(
                        value = footerInput,
                        onValueChange = { footerInput = it },
                        label = { Text("Pesan Footer Struk (Ucapan)") },
                        placeholder = { Text("Contoh: Terima kasih atas kunjungan Anda :)") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nameInput.isNotBlank() && addressInput.isNotBlank()) {
                        viewModel.updateStoreInfo(nameInput, addressInput, ownerInput, footerInput)
                        showEditStoreDialog = false
                    }
                }) {
                    Text("Simpan", color = Color(0xFF007A7E))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditStoreDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // DIALOG KONFIRMASI RAPIHKAN DATABASE CLOUD
    if (showCleanupConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCleanupConfirmDialog = false },
            icon = { Icon(imageVector = Icons.Default.AutoFixHigh, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(32.dp)) },
            title = { Text("Rapihkan Database Cloud?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Fitur ini akan merestrukturisasi dan merapikan database Cloud Server Anda menjadi 2 kumpulan terpadu & simpel:\n\n" +
                    "1. /licenses/ -> Menyimpan lisensi & HWID secara terstandarisasi.\n" +
                    "2. /stores/ -> Menyimpan katalog produk, pengajuan stok kasir, transaksi, dan setting usaha secara rapi.\n\n" +
                    "Node-node liar/berantakan di root database akan dibersihkan secara aman. Lanjutkan proses perapihan?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCleanupConfirmDialog = false
                        viewModel.cleanupAndRestructureFirebaseDatabase { success, msg ->
                            cleanupResultDialogText = msg
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Ya, Rapihkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanupConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // DIALOG HASIL PERAPIHAN DATABASE
    if (cleanupResultDialogText != null) {
        AlertDialog(
            onDismissRequest = { cleanupResultDialogText = null },
            icon = { Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(32.dp)) },
            title = { Text("Laporan Perapihan Database", fontWeight = FontWeight.Bold) },
            text = {
                Text(cleanupResultDialogText ?: "")
            },
            confirmButton = {
                Button(
                    onClick = { cleanupResultDialogText = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Tutup")
                }
            }
        )
    }

    // DIALOG UBAH PIN ADMIN
    if (showChangeAdminPinDialog) {
        ChangeAdminPinDialog(
            viewModel = viewModel,
            onDismiss = { showChangeAdminPinDialog = false }
        )
    }

    // DIALOG UBAH PIN KASIR
    if (showChangeKasirPinDialog) {
        ChangeKasirPinDialog(
            viewModel = viewModel,
            onDismiss = { showChangeKasirPinDialog = false }
        )
    }

    // DIALOG KONFIRMASI RESET TOTAL TERJUAL
    if (showResetTotalSoldDialog) {
        AlertDialog(
            onDismissRequest = { showResetTotalSoldDialog = false },
            icon = { Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(32.dp)) },
            title = { Text("Reset Total Terjual ke Nol?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Apakah Anda yakin ingin mengatur ulang total terjual seluruh produk kembali menjadi 0 unit?\n\n" +
                    "Catatan:\n" +
                    "• Seluruh riwayat nota transaksi tetap tersimpan dengan aman di database.\n" +
                    "• Angka akumulasi penjualan produk akan dimulai ulang dari 0 mulai dari saat ini."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetTotalSoldDialog = false
                        viewModel.resetTotalSoldStats { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Ya, Reset Menjadi Nol")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetTotalSoldDialog = false }) {
                    Text("Batal", color = Color.Gray)
                }
            }
        )
    }
}

// ----------------------------------------------------
// DIALOG UBAH PIN ADMIN & KASIR
// ----------------------------------------------------
@Composable
fun ChangeAdminPinDialog(
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var oldPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }

    var showOldPin by remember { mutableStateOf(false) }
    var showNewPin by remember { mutableStateOf(false) }
    var showConfirmPin by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEDE7F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color(0xFF512DA8),
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Ubah PIN Admin",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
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
                Text(
                    text = "Gunakan PIN baru minimal 4 digit angka untuk mengamankan akses Administrator.",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )

                if (errorMessage != null) {
                    Surface(
                        color = Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFEF5350)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                            Text(text = errorMessage!!, color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // PIN Lama
                OutlinedTextField(
                    value = oldPinInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) oldPinInput = it },
                    label = { Text("PIN Lama Admin") },
                    placeholder = { Text("Masukkan PIN lama") },
                    visualTransformation = if (showOldPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showOldPin = !showOldPin }) {
                            Icon(
                                imageVector = if (showOldPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showOldPin) "Sembunyikan PIN" else "Lihat PIN",
                                tint = Color.Gray
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // PIN Baru
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) newPinInput = it },
                    label = { Text("PIN Baru Admin") },
                    placeholder = { Text("Minimal 4 digit angka") },
                    visualTransformation = if (showNewPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNewPin = !showNewPin }) {
                            Icon(
                                imageVector = if (showNewPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showNewPin) "Sembunyikan PIN" else "Lihat PIN",
                                tint = Color.Gray
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Konfirmasi PIN Baru
                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) confirmPinInput = it },
                    label = { Text("Konfirmasi PIN Baru") },
                    placeholder = { Text("Ulangi PIN baru") },
                    visualTransformation = if (showConfirmPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showConfirmPin = !showConfirmPin }) {
                            Icon(
                                imageVector = if (showConfirmPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showConfirmPin) "Sembunyikan PIN" else "Lihat PIN",
                                tint = Color.Gray
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMessage = null
                    val cleanOld = oldPinInput.trim()
                    val cleanNew = newPinInput.trim()
                    val cleanConfirm = confirmPinInput.trim()

                    if (cleanOld.isBlank()) {
                        errorMessage = "PIN Lama Admin wajib diisi!"
                        return@Button
                    }
                    if (cleanNew.length < 4) {
                        errorMessage = "PIN Baru minimal 4 digit angka!"
                        return@Button
                    }
                    if (cleanNew != cleanConfirm) {
                        errorMessage = "Konfirmasi PIN Baru tidak cocok!"
                        return@Button
                    }

                    isLoading = true
                    viewModel.changeAdminPin(cleanOld, cleanNew) { success, msg ->
                        isLoading = false
                        if (success) {
                            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
                            onDismiss()
                        } else {
                            errorMessage = msg
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan PIN Baru")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ChangeKasirPinDialog(
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showNewPin by remember { mutableStateOf(false) }
    var showConfirmPin by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0F2F1)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color(0xFF007A7E),
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Ubah PIN Akun Kasir",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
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
                Text(
                    text = "Sebagai Admin, Anda dapat memperbarui PIN akun Kasir untuk kemudahan operasional kasir.",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )

                if (errorMessage != null) {
                    Surface(
                        color = Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFEF5350)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                            Text(text = errorMessage!!, color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // PIN Baru Kasir
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) newPinInput = it },
                    label = { Text("PIN Baru Kasir") },
                    placeholder = { Text("Minimal 4 digit angka") },
                    visualTransformation = if (showNewPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNewPin = !showNewPin }) {
                            Icon(
                                imageVector = if (showNewPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showNewPin) "Sembunyikan PIN" else "Lihat PIN",
                                tint = Color.Gray
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Konfirmasi PIN Baru Kasir
                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) confirmPinInput = it },
                    label = { Text("Konfirmasi PIN Kasir") },
                    placeholder = { Text("Ulangi PIN baru") },
                    visualTransformation = if (showConfirmPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showConfirmPin = !showConfirmPin }) {
                            Icon(
                                imageVector = if (showConfirmPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showConfirmPin) "Sembunyikan PIN" else "Lihat PIN",
                                tint = Color.Gray
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMessage = null
                    if (newPinInput.length < 4) {
                        errorMessage = "PIN Kasir minimal 4 digit angka!"
                        return@Button
                    }
                    if (newPinInput != confirmPinInput) {
                        errorMessage = "Konfirmasi PIN Kasir tidak cocok!"
                        return@Button
                    }

                    isLoading = true
                    viewModel.changeKasirPin(newPinInput) { success, msg ->
                        isLoading = false
                        if (success) {
                            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
                            onDismiss()
                        } else {
                            errorMessage = msg
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan PIN Kasir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

// ----------------------------------------------------
// LOGIN, FORGOT PIN, AND ADMIN INTERFACES
// ----------------------------------------------------



@Composable
fun ForgotPinWizardDialog(viewModel: CashierViewModel, onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(1) } // 1: Select phone & method, 2: Verification, 3: New PIN
    var phoneInput by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("OTP") } // "OTP" or "ADMIN_AUTH"
    
    // OTP State
    var otpInput by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf("") }
    
    // Admin Auth State
    var adminPhoneInput by remember { mutableStateOf("") }
    var adminPinInput by remember { mutableStateOf("") }
    
    // New PIN State
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }
    var targetUser by remember { mutableStateOf<AppUser?>(null) }
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = when(step) {
                        1 -> "Lupa PIN (Kasir & Admin)"
                        2 -> if (selectedMethod == "OTP") "Verifikasi SMS OTP" else "Otorisasi PIN Admin"
                        else -> "Buat PIN Baru"
                    },
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF007A7E)
                )
                Text(
                    text = "Akses Pemulihan Akun Kasir & Admin",
                    fontSize = 11.sp,
                    color = Color.Gray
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
                if (dialogError != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFECE5)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = dialogError ?: "",
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                when(step) {
                    1 -> {
                        Text(
                            text = "Masukkan nomor telepon akun Anda (Admin atau Kasir) yang terdaftar, lalu pilih metode pemulihan:",
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("No. Telepon Akun") },
                            placeholder = { Text("Contoh: 085888098639 (Admin) / 0812...") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = Color.Gray)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pilih Metode Verifikasi:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF007A7E)
                        )

                        // Radio options
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMethod = "OTP" },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedMethod == "OTP") Color(0xFFEAF5F5) else Color(0xFFFAFAFA)
                            ),
                            border = BorderStroke(1.dp, if (selectedMethod == "OTP") Color(0xFF007A7E) else Color.LightGray),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedMethod == "OTP",
                                    onClick = { selectedMethod = "OTP" }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Kode OTP SMS", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Simulasi SMS kode OTP 4 digit ke nomor HP terdaftar (Berlaku untuk Admin & Kasir)", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMethod = "ADMIN_AUTH" },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedMethod == "ADMIN_AUTH") Color(0xFFEAF5F5) else Color(0xFFFAFAFA)
                            ),
                            border = BorderStroke(1.dp, if (selectedMethod == "ADMIN_AUTH") Color(0xFF007A7E) else Color.LightGray),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedMethod == "ADMIN_AUTH",
                                    onClick = { selectedMethod = "ADMIN_AUTH" }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Otorisasi PIN Admin", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Gunakan persetujuan Nomor HP & PIN Admin aktif untuk reset PIN", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                    2 -> {
                        if (selectedMethod == "OTP") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Verifikasi SMS terkirim ke $phoneInput!",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Simulasi kode OTP SMS: $generatedOtp",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        color = Color(0xFF1B5E20)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { otpInput = it },
                                label = { Text("Masukkan 4 Digit OTP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = "Otorisasi Admin: Masukkan Nomor Telepon dan PIN Admin terdaftar untuk mengizinkan reset PIN akun $phoneInput.",
                                fontSize = 13.sp,
                                color = Color.DarkGray
                            )
                            OutlinedTextField(
                                value = adminPhoneInput,
                                onValueChange = { adminPhoneInput = it },
                                label = { Text("No. Telepon Admin") },
                                placeholder = { Text("Contoh: 085888098639") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = adminPinInput,
                                onValueChange = { adminPinInput = it },
                                label = { Text("PIN Admin") },
                                placeholder = { Text("Masukkan PIN Admin") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.Gray)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    3 -> {
                        Text(
                            text = "Verifikasi berhasil! Masukkan PIN 4-6 digit baru untuk nomor $phoneInput (${targetUser?.username ?: "Pengguna"}).",
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { newPinInput = it },
                            label = { Text("PIN Baru") },
                            placeholder = { Text("Masukkan 6 digit PIN baru") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPinInput,
                            onValueChange = { confirmPinInput = it },
                            label = { Text("Konfirmasi PIN Baru") },
                            placeholder = { Text("Ulangi PIN baru") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    dialogError = null
                    when(step) {
                        1 -> {
                            if (phoneInput.isBlank()) {
                                dialogError = "Nomor telepon wajib diisi!"
                                return@Button
                            }
                            scope.launch {
                                val u = viewModel.getUserByPhone(phoneInput.trim()) ?: viewModel.allUsers.value.find { it.phone == phoneInput.trim() }
                                if (u == null) {
                                    dialogError = "Nomor telepon tidak terdaftar sebagai pengguna atau admin!"
                                } else {
                                    targetUser = u
                                    if (selectedMethod == "OTP") {
                                        val randomOtp = (1000..9999).random().toString()
                                        generatedOtp = randomOtp
                                        step = 2
                                    } else {
                                        step = 2
                                    }
                                }
                            }
                        }
                        2 -> {
                            if (selectedMethod == "OTP") {
                                if (otpInput == generatedOtp) {
                                    step = 3
                                } else {
                                    dialogError = "Kode OTP tidak cocok! Periksa kembali kode SMS OTP."
                                }
                            } else {
                                if (adminPhoneInput.isBlank() || adminPinInput.isBlank()) {
                                    dialogError = "Nomor HP dan PIN Admin wajib diisi!"
                                    return@Button
                                }
                                scope.launch {
                                    val adminUser = viewModel.getUserByPhone(adminPhoneInput.trim()) ?: viewModel.allUsers.value.find { it.phone == adminPhoneInput.trim() && it.isAdmin }
                                    if (adminUser == null || !adminUser.isAdmin) {
                                        dialogError = "Nomor Telepon bukan akun Administrator!"
                                        return@launch
                                    }
                                    if (!viewModel.verifyAdminPin(adminPinInput.trim())) {
                                        dialogError = "PIN Admin salah!"
                                        return@launch
                                    }
                                    // Verified admin!
                                    step = 3
                                }
                            }
                        }
                        3 -> {
                            if (newPinInput.length < 4) {
                                dialogError = "PIN minimal terdiri dari 4 digit!"
                                return@Button
                            }
                            if (newPinInput != confirmPinInput) {
                                dialogError = "Konfirmasi PIN baru tidak cocok!"
                                return@Button
                            }
                            viewModel.resetPinWithSmsOtp(phoneInput, newPinInput) { success, msg ->
                                if (success) {
                                    Toast.makeText(context, "PIN berhasil diperbarui! Silakan login kembali.", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                } else {
                                    dialogError = msg
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
            ) {
                Text(
                    text = when(step) {
                        1 -> "LANJUTKAN"
                        2 -> "VERIFIKASI"
                        else -> "SIMPAN PIN BARU"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (step > 1) {
                        step -= 1
                        dialogError = null
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(if (step > 1) "Kembali" else "Batal")
            }
        }
    )
}

@Composable
fun AdminScreen(viewModel: CashierViewModel) {
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    // Dialog inputs
    var phoneInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var storeNameInput by remember { mutableStateOf("") }
    var storeAddressInput by remember { mutableStateOf("") }
    var activeDaysInput by remember { mutableStateOf("30") }
    var isAdminToggle by remember { mutableStateOf(false) }
    var addError by remember { mutableStateOf<String?>(null) }

    // Edit Dialog inputs
    var showEditDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<AppUser?>(null) }
    var editPhoneInput by remember { mutableStateOf("") }
    var editPinInput by remember { mutableStateOf("") }
    var editUsernameInput by remember { mutableStateOf("") }
    var editStoreNameInput by remember { mutableStateOf("") }
    var editStoreAddressInput by remember { mutableStateOf("") }
    var editActiveDaysInput by remember { mutableStateOf("30") }
    var editIsAdminToggle by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFF007A7E),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Aksya Kasir - Admin Panel", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Kelola pendaftaran & masa aktif pengguna", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                    }
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.navigateTo(Screen.DASHBOARD) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Buka Kasir", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        IconButton(onClick = { viewModel.resetNavigationToDashboard() }) {
                            Icon(imageVector = Icons.Default.Home, contentDescription = "Dashboard", tint = Color.White)
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    phoneInput = ""
                    pinInput = ""
                    usernameInput = ""
                    storeNameInput = ""
                    storeAddressInput = ""
                    activeDaysInput = "30"
                    isAdminToggle = false
                    addError = null
                    showAddDialog = true
                },
                containerColor = Color(0xFF007A7E),
                contentColor = Color.White
            ) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Tambah Pengguna")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Text(
                text = "Daftar Pengguna Aktif (${users.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color(0xFF1D1B20),
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (users.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada pengguna terdaftar.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(users) { user ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(if (user.isAdmin) Color(0xFFD2ECEC) else Color(0xFFE8F5E9)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (user.isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                                                contentDescription = null,
                                                tint = if (user.isAdmin) Color(0xFF007A7E) else Color(0xFF2E7D32)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = if (user.username.isNotEmpty()) "${user.username} (${user.phone})" else user.phone,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = Color(0xFF1D1B20)
                                            )
                                            Text(
                                                text = "Hak Akses: ${if (user.isAdmin) "Administrator" else "Kasir"} • PIN: ••••••",
                                                fontSize = 12.sp,
                                                color = if (user.isAdmin) Color(0xFF007A7E) else Color.Gray,
                                                fontWeight = FontWeight.Medium
                                            )
                                            if (user.storeName.isNotEmpty() || user.storeAddress.isNotEmpty()) {
                                                Text(
                                                    text = "Toko: ${user.storeName} (${user.storeAddress})",
                                                    fontSize = 11.sp,
                                                    color = Color.DarkGray
                                                )
                                            }
                                        }
                                    }
                                    
                                    // Status tag (Active/Expired)
                                    val isExpired = !user.isAdmin && user.activeUntil < System.currentTimeMillis()
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = when {
                                                user.isAdmin -> Color(0xFFD2ECEC)
                                                isExpired -> Color(0xFFFFECE5)
                                                else -> Color(0xFFE8F5E9)
                                            }
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                user.isAdmin -> "Sistem"
                                                isExpired -> "Kedaluwarsa"
                                                else -> "Aktif"
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                user.isAdmin -> Color(0xFF007A7E)
                                                isExpired -> Color(0xFFD32F2F)
                                                else -> Color(0xFF2E7D32)
                                            }
                                        )
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.4f))

                                // Device Bind & Subscription Expiry Info
                                val expiryFormatted = if (user.isAdmin) "Selamanya (Admin)" else {
                                    val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale("id", "ID"))
                                    sdf.format(java.util.Date(user.activeUntil))
                                }
                                Text(
                                    text = "Masa Aktif: $expiryFormatted",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF49454F)
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "ID Perangkat: ${user.deviceId?.take(16) ?: "Belum Terhubung"}",
                                    fontSize = 11.sp,
                                    color = if (user.deviceId != null) Color(0xFF2E7D32) else Color.Gray,
                                    fontWeight = FontWeight.Medium
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Reset Device Button
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.resetUserDeviceId(user)
                                            Toast.makeText(context, "ID Perangkat pengguna berhasil direset!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF007A7E)),
                                        border = BorderStroke(1.dp, Color(0xFF007A7E)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                        enabled = user.deviceId != null
                                    ) {
                                        Icon(imageVector = Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reset Device", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Edit User Button
                                    IconButton(
                                        onClick = {
                                            editingUser = user
                                            editUsernameInput = user.username
                                            editPhoneInput = user.phone
                                            editPinInput = ""
                                            editStoreNameInput = user.storeName
                                            editStoreAddressInput = user.storeAddress
                                            editIsAdminToggle = user.isAdmin
                                            val remainingMillis = user.activeUntil - System.currentTimeMillis()
                                            val remainingDays = (remainingMillis / (24L * 60 * 60 * 1000)).coerceAtLeast(0)
                                            editActiveDaysInput = remainingDays.toString()
                                            editError = null
                                            showEditDialog = true
                                        },
                                        modifier = Modifier
                                            .background(Color(0xFFE0F2F1), shape = RoundedCornerShape(8.dp))
                                            .size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit",
                                            tint = Color(0xFF007A7E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Extend / Edit Expiry Button (not for admin)
                                    if (!user.isAdmin) {
                                        Button(
                                            onClick = {
                                                viewModel.updateUserExpiry(user, 30) // extend by 30 days
                                                Toast.makeText(context, "Masa aktif ditambah 30 hari!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(vertical = 4.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Update, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+30 Hari", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        
                                        // Delete Button
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteUser(user)
                                                Toast.makeText(context, "Pengguna berhasil dihapus!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .background(Color(0xFFF1F5F9), shape = RoundedCornerShape(8.dp))
                                                .size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Hapus",
                                                tint = Color(0xFF007A7E),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add User Dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Daftarkan Pengguna Baru", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (addError != null) {
                        Text(text = addError ?: "", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text("Nama Pengguna") },
                        placeholder = { Text("Contoh: Budi Santoso") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("No. Telepon") },
                        placeholder = { Text("Contoh: 08123456789") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("PIN") },
                        placeholder = { Text("Masukkan 6 digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = storeNameInput,
                        onValueChange = { storeNameInput = it },
                        label = { Text("Nama Toko") },
                        placeholder = { Text("Contoh: Toko Berkah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = storeAddressInput,
                        onValueChange = { storeAddressInput = it },
                        label = { Text("Alamat Toko") },
                        placeholder = { Text("Contoh: Jl. Sudirman No. 12") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!isAdminToggle) {
                        OutlinedTextField(
                            value = activeDaysInput,
                            onValueChange = { activeDaysInput = it },
                            label = { Text("Masa Aktif (Hari)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daftarkan sebagai Administrator", fontSize = 13.sp)
                        Switch(
                            checked = isAdminToggle,
                            onCheckedChange = { isAdminToggle = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        addError = null
                        if (usernameInput.isBlank() || phoneInput.isBlank() || pinInput.isBlank() || storeNameInput.isBlank() || storeAddressInput.isBlank()) {
                            addError = "Nama Pengguna, No telepon, PIN, Nama Toko, Alamat Toko wajib diisi!"
                            return@Button
                        }
                        if (pinInput.length < 4) {
                            addError = "PIN minimal 4 digit!"
                            return@Button
                        }
                        val days = activeDaysInput.toIntOrNull() ?: 30
                        viewModel.registerUser(
                            phone = phoneInput,
                            pin = pinInput,
                            activeUntilDays = days,
                            isAdmin = isAdminToggle,
                            username = usernameInput,
                            storeName = storeNameInput,
                            storeAddress = storeAddressInput
                        ) { success, msg ->
                            if (success) {
                                Toast.makeText(context, "Pengguna berhasil didaftarkan!", Toast.LENGTH_SHORT).show()
                                showAddDialog = false
                            } else {
                                addError = msg
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Daftarkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Edit User Dialog
    val userToEdit = editingUser
    if (showEditDialog && userToEdit != null) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Pengguna", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (editError != null) {
                        Text(text = editError ?: "", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = editUsernameInput,
                        onValueChange = { editUsernameInput = it },
                        label = { Text("Nama Pengguna") },
                        placeholder = { Text("Contoh: Budi Santoso") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editPhoneInput,
                        onValueChange = { editPhoneInput = it },
                        label = { Text("No. Telepon") },
                        placeholder = { Text("Contoh: 08123456789") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editPinInput,
                        onValueChange = { editPinInput = it },
                        label = { Text("PIN Baru (Kosongkan jika tidak diubah)") },
                        placeholder = { Text("Masukkan PIN baru (min 4 digit)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editStoreNameInput,
                        onValueChange = { editStoreNameInput = it },
                        label = { Text("Nama Toko") },
                        placeholder = { Text("Contoh: Toko Berkah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editStoreAddressInput,
                        onValueChange = { editStoreAddressInput = it },
                        label = { Text("Alamat Toko") },
                        placeholder = { Text("Contoh: Jl. Sudirman No. 12") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!editIsAdminToggle) {
                        OutlinedTextField(
                            value = editActiveDaysInput,
                            onValueChange = { editActiveDaysInput = it },
                            label = { Text("Masa Aktif (Hari)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daftarkan sebagai Administrator", fontSize = 13.sp)
                        Switch(
                            checked = editIsAdminToggle,
                            onCheckedChange = { editIsAdminToggle = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        editError = null
                        if (editUsernameInput.isBlank() || editPhoneInput.isBlank() || editStoreNameInput.isBlank() || editStoreAddressInput.isBlank()) {
                            editError = "Nama Pengguna, No telepon, Nama Toko, Alamat Toko wajib diisi!"
                            return@Button
                        }
                        if (editPinInput.isNotBlank() && editPinInput.length < 4) {
                            editError = "PIN Baru minimal 4 digit!"
                            return@Button
                        }
                        val finalPin = if (editPinInput.isNotBlank()) editPinInput else userToEdit.pin
                        val days = editActiveDaysInput.toIntOrNull() ?: 30
                        viewModel.updateUserDetails(
                            oldUser = userToEdit,
                            newUsername = editUsernameInput,
                            newPhone = editPhoneInput,
                            newPin = finalPin,
                            newStoreName = editStoreNameInput,
                            newStoreAddress = editStoreAddressInput,
                            newIsAdmin = editIsAdminToggle,
                            activeDays = days
                        ) { success, msg ->
                            if (success) {
                                Toast.makeText(context, "Pengguna berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                                showEditDialog = false
                            } else {
                                editError = msg
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

