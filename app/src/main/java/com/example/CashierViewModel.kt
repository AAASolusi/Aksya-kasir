package com.example

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.repository.CashierRepository
import com.example.repository.LicenseRepositoryImpl
import com.example.repository.LicenseValidationResult
import com.example.util.SecurityUtils
import com.example.util.LicenseManager
import com.example.util.LicenseExpiryManager
import com.example.util.LicenseInfo
import com.example.util.LicenseStatusType
import com.example.util.NetworkMonitor
import com.example.util.OfflineAuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import com.example.util.AppUpdateInfo
import com.example.util.AppUpdateManager
import com.example.util.DownloadProgress
import com.example.util.DownloadStatus
import com.example.util.FirebaseSyncManager
import com.example.util.UpdateCheckResult
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

enum class Screen {
    LOGIN,
    ADMIN, // Admin user management screen
    DASHBOARD,
    PRODUK,
    STOK,
    KATEGORI,
    PELANGGAN,
    PENGELUARAN,
    LAPORAN,
    PROMO,
    TRANSAKSI_BILLING, // Active billing / cashier screen
    TRANSAKSI_HISTORY, // Transaction history screen
    TRANSAKSI_SUCCESS, // Transaction success screen
    BACKUP, // Backup & Restore local database screen
    PENGATURAN, // App Settings screen
    AUDIT_LOG // Audit & Log Aktivitas Kasir & Admin
}

data class ShiftSoldProductItem(
    val productName: String = "",
    val variantName: String = "",
    val price: Double = 0.0,
    val quantity: Int = 0,
    val totalAmount: Double = 0.0
)

data class ShiftSummaryData(
    val shiftDate: String = "",
    val openTime: Long = 0L,
    val closeTime: Long = 0L,
    val openedBy: String = "",
    val startingCash: Double = 0.0,
    val totalSales: Double = 0.0,
    val totalTransactions: Int = 0,
    val totalItemsSold: Int = 0,
    val cashSales: Double = 0.0,
    val qrisSales: Double = 0.0,
    val transferSales: Double = 0.0,
    val debtSales: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val expectedCash: Double = 0.0,
    val soldProducts: List<ShiftSoldProductItem> = emptyList()
)

fun evaluateShiftState(config: StoreConfig, currentTimeMillis: Long = System.currentTimeMillis()): ShiftState {
    if (!config.isShiftOpen) {
        return ShiftState.CLOSED_NEED_OPEN
    }
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(currentTimeMillis))
    val shiftDateStr = if (config.shiftStartDate.isNotBlank()) {
        config.shiftStartDate
    } else if (config.shiftStartTime > 0L) {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(config.shiftStartTime))
    } else {
        todayStr
    }
    return if (shiftDateStr < todayStr) {
        ShiftState.OVERDUE_NEED_CLOSE
    } else {
        ShiftState.OPEN_TODAY
    }
}

class CashierViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CashierRepository(AppDatabase.getDatabase(application))

    private fun decryptValue(arr: IntArray): String {
        val sb = StringBuilder()
        for (x in arr) {
            sb.append((x xor 42).toChar())
        }
        return sb.toString()
    }

    // --- Firebase Cloud Sync & Backup States ---
    private val _firebaseDbUrl = MutableStateFlow(FirebaseSyncManager.getFirebaseBaseUrl(application))
    val firebaseDbUrl: StateFlow<String> = _firebaseDbUrl.asStateFlow()

    private val _isFirebaseAutoSync = MutableStateFlow(FirebaseSyncManager.isAutoSyncEnabled(application))
    val isFirebaseAutoSync: StateFlow<Boolean> = _isFirebaseAutoSync.asStateFlow()

    private val _firebaseSyncStatus = MutableStateFlow(FirebaseSyncManager.getLastSyncStatus(application))
    val firebaseSyncStatus: StateFlow<String> = _firebaseSyncStatus.asStateFlow()

    private val _isFirebaseSyncing = MutableStateFlow(false)
    val isFirebaseSyncing: StateFlow<Boolean> = _isFirebaseSyncing.asStateFlow()

    // Aliases for compatibility
    val googleSheetUrl: StateFlow<String> get() = _firebaseDbUrl.asStateFlow()
    val isGoogleSheetAutoSync: StateFlow<Boolean> get() = _isFirebaseAutoSync.asStateFlow()
    val googleSheetSyncStatus: StateFlow<String> get() = _firebaseSyncStatus.asStateFlow()
    val isGoogleSheetSyncing: StateFlow<Boolean> get() = _isFirebaseSyncing.asStateFlow()

    // Default Local Active Users for Admin and Kasir roles
    val defaultAdminUser = AppUser(
        phone = "085888098639",
        pin = "888888",
        activeUntil = Long.MAX_VALUE,
        deviceId = null,
        isAdmin = true,
        username = "Admin Toko",
        storeName = "Toko Saya",
        storeAddress = "Alamat Toko"
    )

    val defaultKasirUser = AppUser(
        phone = "081234567890",
        pin = "123456",
        activeUntil = Long.MAX_VALUE,
        deviceId = null,
        isAdmin = false,
        username = "Kasir 1",
        storeName = "Toko Saya",
        storeAddress = "Alamat Toko"
    )

    // User Session states - default to Kasir
    private val _loggedInUser = MutableStateFlow<AppUser?>(defaultKasirUser)
    val loggedInUser: StateFlow<AppUser?> = _loggedInUser.asStateFlow()

    private val _currentDeviceId = MutableStateFlow<String>("")
    val currentDeviceId: StateFlow<String> = _currentDeviceId.asStateFlow()

    val allUsers: StateFlow<List<AppUser>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cloud Sync Real-time states
    private val _isAutoSyncEnabled = MutableStateFlow(false)
    val isAutoSyncEnabled: StateFlow<Boolean> = _isAutoSyncEnabled.asStateFlow()

    private val _cloudProjectId = MutableStateFlow("Local-Database")
    val cloudProjectId: StateFlow<String> = _cloudProjectId.asStateFlow()

    private val _cloudSyncUrl = MutableStateFlow("")
    val cloudSyncUrl: StateFlow<String> = _cloudSyncUrl.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow("Database Lokal (Aktif)")
    val cloudSyncStatus: StateFlow<String> = _cloudSyncStatus.asStateFlow()

    private val _cloudSyncLogs = MutableStateFlow<List<String>>(emptyList())
    val cloudSyncLogs: StateFlow<List<String>> = _cloudSyncLogs.asStateFlow()

    private var isSyncInProgress = false

    // --- Bluetooth Printer Connection States & Methods ---
    private val _connectedPrinterName = MutableStateFlow<String?>(null)
    val connectedPrinterName: StateFlow<String?> = _connectedPrinterName.asStateFlow()

    private val _connectedPrinterAddress = MutableStateFlow<String?>(null)
    val connectedPrinterAddress: StateFlow<String?> = _connectedPrinterAddress.asStateFlow()

    private val _printerPaperSize = MutableStateFlow<String>("58mm")
    val printerPaperSize: StateFlow<String> = _printerPaperSize.asStateFlow()

    fun setPrinterPaperSize(size: String) {
        _printerPaperSize.value = size
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        sharedPref.edit().putString("printer_paper_size", size).apply()
    }

    private val _bluetoothDevices = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val bluetoothDevices: StateFlow<List<Pair<String, String>>> = _bluetoothDevices.asStateFlow()

    private val _isBluetoothScanning = MutableStateFlow(false)
    val isBluetoothScanning: StateFlow<Boolean> = _isBluetoothScanning.asStateFlow()

    private val _bluetoothConnectionStatus = MutableStateFlow("Terputus")
    val bluetoothConnectionStatus: StateFlow<String> = _bluetoothConnectionStatus.asStateFlow()

    private var activeBluetoothSocket: BluetoothSocket? = null

    // --- In-App Auto Update States & Manager ---
    private val appUpdateManager = AppUpdateManager(application)

    private val _updateEndpointUrl = MutableStateFlow<String>(
        run {
            val saved = application.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                .getString("update_endpoint_url", null)
            if (saved.isNullOrBlank() || saved.contains("yudiprahara3")) {
                AppUpdateManager.DEFAULT_UPDATE_URL
            } else {
                saved
            }
        }
    )
    val updateEndpointUrl: StateFlow<String> = _updateEndpointUrl.asStateFlow()

    private val _isAutoCheckUpdate = MutableStateFlow<Boolean>(
        application.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            .getBoolean("is_auto_check_update", true)
    )
    val isAutoCheckUpdate: StateFlow<Boolean> = _isAutoCheckUpdate.asStateFlow()

    private val _updateCheckResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateCheckResult: StateFlow<UpdateCheckResult?> = _updateCheckResult.asStateFlow()

    private val _downloadProgress = MutableStateFlow<DownloadProgress>(DownloadProgress())
    val downloadProgress: StateFlow<DownloadProgress> = _downloadProgress.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow<Boolean>(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow<Boolean>(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var activeDownloadJob: Job? = null

    private fun shouldRequireLogin(): Boolean =
        LicenseManager.ENABLE_LOGIN_INTERFACE && !LicenseManager.isLicensed(getApplication<Application>())

    private val initialScreen: Screen =
        if (!LicenseManager.ENABLE_LOGIN_INTERFACE || LicenseManager.isLicensed(application)) {
            Screen.DASHBOARD
        } else {
            Screen.LOGIN
        }

    // Custom navigation stack for back navigation support
    private val _navigationStack = MutableStateFlow<List<Screen>>(listOf(initialScreen))
    val currentScreen: StateFlow<Screen> = _navigationStack
        .map { it.lastOrNull() ?: if (shouldRequireLogin()) Screen.LOGIN else Screen.DASHBOARD }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialScreen)

    // License Info StateFlow for UI badges and status monitoring
    private val _licenseInfo = MutableStateFlow(LicenseManager.getLicenseStatusInfo(application))
    val licenseInfo: StateFlow<LicenseInfo> = _licenseInfo.asStateFlow()

    // Real-time Online & Offline Lock Monitor
    private val networkMonitor = NetworkMonitor(application)
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _isOfflineUnlocked = MutableStateFlow(OfflineAuthManager.isOfflineUnlocked(application))
    val isOfflineUnlocked: StateFlow<Boolean> = _isOfflineUnlocked.asStateFlow()

    val todayOfflineAuthCode: StateFlow<String> = MutableStateFlow(
        OfflineAuthManager.generateDailyOfflineCode(LicenseManager.getDeviceHWID(application))
    ).asStateFlow()

    private var licenseExpiryTimerJob: Job? = null
    private val expiryListener: (String) -> Unit = { _ ->
        viewModelScope.launch(Dispatchers.Main) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            if (LicenseManager.ENABLE_LOGIN_INTERFACE) {
                _navigationStack.value = listOf(Screen.LOGIN)
            }
        }
    }

    fun refreshLicenseInfo() {
        val app = getApplication<Application>()
        _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
    }

    /**
     * Starts a background timer that continuously verifies license expiry every 24 hours.
     * If the current date exceeds the expiry date, it immediately updates the status
     * and forces navigation back to Screen.LOGIN.
     */
    fun startLicenseExpiryChecker() {
        licenseExpiryTimerJob?.cancel()
        licenseExpiryTimerJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val app = getApplication<Application>()
                val isValid = LicenseManager.isLicensed(app)
                _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)

                if (!isValid && LicenseManager.ENABLE_LOGIN_INTERFACE) {
                    withContext(Dispatchers.Main) {
                        _navigationStack.value = listOf(Screen.LOGIN)
                    }
                }

                // Check again in 24 hours
                delay(LicenseExpiryManager.CHECK_INTERVAL_MS)
            }
        }
    }

    fun checkLicenseValidity(): Boolean {
        val app = getApplication<Application>()
        val isValid = LicenseManager.isLicensed(app)
        _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
        if (!isValid && LicenseManager.ENABLE_LOGIN_INTERFACE) {
            _navigationStack.value = listOf(Screen.LOGIN)
        }
        return if (LicenseManager.ENABLE_LOGIN_INTERFACE) isValid else true
    }

    /**
     * Actively initializes and queries Firebase node path (https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app/)
     * using the saved license key to ensure the active period and authorization status in real-time.
     * If the active period is expired or revoked on Firebase, automatically resets the session to Screen.LOGIN.
     */
    fun syncLicenseWithFirebase() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val savedKey = LicenseManager.getSavedLicenseKey(app) ?: return@launch
            val hwid = LicenseManager.getDeviceHWID(app)
            val repo = LicenseRepositoryImpl.getInstance()

            when (val res = repo.checkLicenseStatus(savedKey, hwid)) {
                is LicenseValidationResult.Success -> {
                    // Update latest expiry date from Firebase while preserving resolved cloud key casing
                    LicenseManager.saveLicense(
                        context = app,
                        key = savedKey,
                        hwid = hwid,
                        expiry = res.expiry,
                        resolvedCloudKey = res.resolvedKey
                    )
                    _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)

                    // Background: Otomatis sinkronkan & catat lisensi di Firebase Realtime Database
                    launch(Dispatchers.IO) {
                        val store = storeConfig.value.storeName
                        val regRes = FirebaseSyncManager.registerOrCheckLicense(app, savedKey, store, hwid)
                        if (regRes.isSuccess) {
                            val restoredAdminHash = getSavedAdminPinHash()
                            if (!restoredAdminHash.isNullOrBlank()) {
                                val currentUsers = repository.getUsersList()
                                for (admin in currentUsers.filter { it.isAdmin }) {
                                    if (admin.pin != restoredAdminHash) {
                                        repository.updateUser(admin.copy(pin = restoredAdminHash))
                                    }
                                }
                                val currentLoggedIn = _loggedInUser.value
                                if (currentLoggedIn?.isAdmin == true && currentLoggedIn.pin != restoredAdminHash) {
                                    _loggedInUser.value = currentLoggedIn.copy(pin = restoredAdminHash)
                                }
                            }
                        }
                    }
                }
                is LicenseValidationResult.Revoked -> {
                    if (LicenseManager.ENABLE_LOGIN_INTERFACE) {
                        val expDate = res.message.substringAfter("kedaluwarsa pada ", "").trim().removeSuffix(".")
                        LicenseManager.markAsExpired(app, expDate)
                        _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                        _navigationStack.value = listOf(Screen.LOGIN)
                    }
                }
                is LicenseValidationResult.UsedOnOtherDevice -> {
                    if (LicenseManager.ENABLE_LOGIN_INTERFACE) {
                        LicenseManager.markAsRevoked(app, res.message)
                        _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                        _navigationStack.value = listOf(Screen.LOGIN)
                    }
                }
                is LicenseValidationResult.NotFound -> {
                    if (LicenseManager.ENABLE_LOGIN_INTERFACE) {
                        LicenseManager.markAsRevoked(app, res.message)
                        _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                        _navigationStack.value = listOf(Screen.LOGIN)
                    }
                }
                is LicenseValidationResult.Error -> {
                    // Offline or temporary network glitch: fallback to local expiration check
                    checkLicenseValidity()
                }
            }
        }
    }

    fun navigateTo(screen: Screen) {
        if (!LicenseManager.ENABLE_LOGIN_INTERFACE && screen == Screen.LOGIN) {
            _navigationStack.value = listOf(Screen.DASHBOARD)
            return
        }
        if (screen != Screen.LOGIN && shouldRequireLogin()) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            _navigationStack.value = listOf(Screen.LOGIN)
            return
        }
        _navigationStack.value = _navigationStack.value + screen
    }

    fun navigateBack() {
        if (shouldRequireLogin()) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            _navigationStack.value = listOf(Screen.LOGIN)
            return
        }
        val current = _navigationStack.value
        if (current.size > 1 && current.last() != Screen.DASHBOARD) {
            _navigationStack.value = current.dropLast(1)
        } else {
            _navigationStack.value = listOf(Screen.DASHBOARD)
        }
    }

    fun resetNavigationToDashboard() {
        if (shouldRequireLogin()) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            _navigationStack.value = listOf(Screen.LOGIN)
            return
        }
        _navigationStack.value = listOf(Screen.DASHBOARD)
    }

    private var realTimeSyncJob: Job? = null

    // Exposed Flows from Repository
    val categories: StateFlow<List<Category>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<Product>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<Customer>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<Expense>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val promos: StateFlow<List<Promo>> = repository.promos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storeConfig: StateFlow<StoreConfig> = repository.storeConfig
        .map { it ?: StoreConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreConfig())

    val allShifts: StateFlow<List<DailyShift>> = repository.allShifts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactionItems: StateFlow<List<TransactionItem>> = repository.allTransactionItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentShiftState: StateFlow<ShiftState> = storeConfig
        .map { config -> evaluateShiftState(config) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShiftState.CLOSED_NEED_OPEN)

    val showOpenDayDialog = MutableStateFlow(false)
    val showCloseDayDialog = MutableStateFlow(false)
    val isOverdueClosePrompt = MutableStateFlow(false)
    val showShiftReceiptDialog = MutableStateFlow(false)
    val currentViewingShift = MutableStateFlow<DailyShift?>(null)
    val currentShiftSummary = MutableStateFlow<ShiftSummaryData?>(null)

    // Incoming Stock StateFlows
    val allIncomingRequests: StateFlow<List<IncomingStockRequest>> = repository.allIncomingRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingIncomingRequests: StateFlow<List<IncomingStockRequest>> = repository.pendingIncomingRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingIncomingCount: StateFlow<Int> = repository.pendingIncomingRequests
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Audit Log StateFlow
    val allAuditLogs: StateFlow<List<CashierAuditLog>> = repository.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cart and Active Transaction states
    val allVariants: StateFlow<List<ProductVariant>> = repository.allVariants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allToppings: StateFlow<List<ProductTopping>> = repository.allToppings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _orderCart = MutableStateFlow<List<OrderCartItem>>(emptyList())
    val orderCart: StateFlow<List<OrderCartItem>> = _orderCart.asStateFlow()

    private val _cart = MutableStateFlow<Map<Product, Int>>(emptyMap())
    val cart: StateFlow<Map<Product, Int>> = _cart.asStateFlow()

    private val _cartItemDiscounts = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val cartItemDiscounts: StateFlow<Map<Int, Double>> = _cartItemDiscounts.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    val selectedCustomer: StateFlow<Customer?> = _selectedCustomer.asStateFlow()

    private val _manualCustomerName = MutableStateFlow<String>("")
    val manualCustomerName: StateFlow<String> = _manualCustomerName.asStateFlow()

    private val _selectedPromo = MutableStateFlow<Promo?>(null)
    val selectedPromo: StateFlow<Promo?> = _selectedPromo.asStateFlow()

    private val _paymentMethod = MutableStateFlow<String>("CASH") // "CASH", "QRIS", "PIUTANG"
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    private val _paidAmount = MutableStateFlow<String>("")
    val paidAmount: StateFlow<String> = _paidAmount.asStateFlow()

    // Post-Transaction Success data
    private val _lastCreatedTransaction = MutableStateFlow<Transaction?>(null)
    val lastCreatedTransaction: StateFlow<Transaction?> = _lastCreatedTransaction.asStateFlow()

    private val _lastCreatedItems = MutableStateFlow<List<TransactionItem>>(emptyList())
    val lastCreatedItems: StateFlow<List<TransactionItem>> = _lastCreatedItems.asStateFlow()

    // Transaction Details View state
    private val _activeTransactionDetail = MutableStateFlow<Transaction?>(null)
    val activeTransactionDetail: StateFlow<Transaction?> = _activeTransactionDetail.asStateFlow()

    val activeTransactionDetailItems: StateFlow<List<TransactionItem>> = _activeTransactionDetail
        .flatMapLatest { transaction ->
            if (transaction != null) {
                repository.getItemsForTransaction(transaction.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Metrics computed from current flows (filtered for today)
    val startOfToday: Long
        get() {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

    val todaySalesSum: StateFlow<Double> = transactions
        .map { list ->
            list.filter { it.timestamp >= startOfToday && it.paymentStatus != "PIUTANG" }
                .sumOf { it.totalAmount }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val todayExpensesSum: StateFlow<Double> = expenses
        .map { list ->
            list.filter { it.timestamp >= startOfToday }.sumOf { it.amount }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val todayTransactionsCount: StateFlow<Int> = transactions
        .map { list ->
            list.count { it.timestamp >= startOfToday }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Product Sales Stats & Reset Timestamp
    private val _lastSalesResetTimestamp = MutableStateFlow<Long>(
        application.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            .getLong("sales_stats_reset_timestamp", 0L)
    )
    val lastSalesResetTimestamp: StateFlow<Long> = _lastSalesResetTimestamp.asStateFlow()

    private val _productSalesStats = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val productSalesStats: StateFlow<Map<Int, Int>> = _productSalesStats.asStateFlow()

    // Loading Skeleton & Shimmer States
    private val _isLoadingProducts = MutableStateFlow<Boolean>(false)
    val isLoadingProducts: StateFlow<Boolean> = _isLoadingProducts.asStateFlow()

    private val _isLoadingReports = MutableStateFlow<Boolean>(false)
    val isLoadingReports: StateFlow<Boolean> = _isLoadingReports.asStateFlow()

    init {
        // Enforce license verification on startup (local & Firebase)
        checkLicenseValidity()
        syncLicenseWithFirebase()

        // Register global background expiry listener and start 24h background timer
        LicenseExpiryManager.addExpiryListener(expiryListener)
        startLicenseExpiryChecker()

        // Start background real-time cloud sync polling loop for multi-device internet sync
        startRealTimeCloudSyncLoop()

        // Generate or retrieve unique Device ID
        val sharedPref = application.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        var devId = sharedPref.getString("device_id", null)
        if (devId == null) {
            devId = UUID.randomUUID().toString()
            sharedPref.edit().putString("device_id", devId).apply()
        }
        _currentDeviceId.value = devId

        addSyncLog("Database Lokal (SQLite/Room) aktif secara penuh.")

        // Seed default Admin and Kasir in Room DB if empty
        viewModelScope.launch {
            try {
                val users = repository.getUsersList()
                val savedAdminHash = getSavedAdminPinHash() ?: SecurityUtils.hashPin("888888")
                val seededAdmin = defaultAdminUser.copy(pin = savedAdminHash)
                
                val existingAdmin = users.find { it.phone == "085888098639" || it.isAdmin }
                if (existingAdmin == null) {
                    repository.insertUser(seededAdmin)
                }
                val existingKasir = users.find { it.phone == "081234567890" || (!it.isAdmin && it.username == "Kasir 1") }
                if (existingKasir == null) {
                    repository.insertUser(defaultKasirUser)
                }
            } catch (_: Exception) {}
        }

        // Check store config, cleanup duplicates, and seed initial menu if database is empty
        viewModelScope.launch {
            try {
                val config = repository.getStoreConfig()
                if (config == null) {
                    repository.saveStoreConfig(StoreConfig(storeName = "WarkoPedia", storeAddress = "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang"))
                } else if (config.storeName == "LICERIA" || config.storeName.isBlank() || config.storeAddress == "#Nongkrongjadilengkap") {
                    repository.saveStoreConfig(config.copy(storeName = "WarkoPedia", storeAddress = "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang"))
                }
                cleanupDuplicateProducts()

                val allProds = repository.getAllProductsList()
                if (allProds.isEmpty()) {
                    seedWarkopediaMenu(force = false)
                }
                seedDefaultVariantsAndToppingsIfEmpty()
            } catch (_: Exception) {}
        }

        // Monitor network changes and trigger automatic background sync when returning online
        viewModelScope.launch {
            try {
                var wasOnline = networkMonitor.isCurrentlyOnline()
                networkMonitor.isOnline.collect { online ->
                    if (online && !wasOnline) {
                        addSyncLog("Koneksi Internet Aktif: Memulai sinkronisasi otomatis ke Cloud Server...")
                        val app = getApplication<Application>()
                        val key = LicenseManager.getSavedLicenseKey(app)
                        if (!key.isNullOrBlank()) {
                            val hwid = LicenseManager.getDeviceHWID(app)
                            val store = storeConfig.value.storeName
                            launch(Dispatchers.IO) {
                                FirebaseSyncManager.backupAllData(app, key, repository, store, hwid)
                            }
                        }
                    }
                    wasOnline = online
                }
            } catch (_: Exception) {}
        }

        // Auto delete any "kripik pisang" / "keripik pisang" or "yyyyyyy" products
        viewModelScope.launch {
            try {
                val allProds = repository.products.first()
                allProds.filter { 
                    it.name.contains("kripik pisang", ignoreCase = true) || 
                    it.name.contains("keripik pisang", ignoreCase = true) ||
                    it.name.contains("yyyyyyy", ignoreCase = true)
                }.forEach { prod ->
                    repository.deleteProduct(prod)
                }
            } catch (_: Exception) {}
        }

        // Load saved printer and start auto-reconnect
        loadSavedPrinterPreferences(sharedPref)

        // Reactive observer so Total Terjual is always up-to-date unless Admin resets it in Settings
        viewModelScope.launch(Dispatchers.Default) {
            combine(
                repository.products,
                repository.transactions,
                repository.allTransactionItems,
                repository.allAuditLogs,
                _lastSalesResetTimestamp
            ) { prods, txs, txItems, logs, resetTs ->
                try {
                    calculateProductSalesStatsMap(prods, txs, txItems, logs, resetTs)
                } catch (_: Exception) {
                    emptyMap()
                }
            }
                .catch { emit(emptyMap()) }
                .collect { computedMap ->
                    _productSalesStats.value = computedMap
                }
        }
        refreshProductSalesStats()

        // Sync accumulated product stock with variants
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.syncAllProductsStockFromVariants()
            } catch (_: Exception) {}
        }

        // Auto restore/sync products & transactions from Firebase on app reinstall / startup
        viewModelScope.launch {
            delay(1000)
            val app = getApplication<Application>()
            if (LicenseManager.isLicensed(app)) {
                val prods = repository.getAllProductsList()
                val txs = repository.getAllTransactionsList()
                val txItems = repository.getAllTransactionItemsList()
                // If local database has no products or no transaction items (clean reinstall / missing items)
                if (prods.isEmpty() || (txs.isEmpty() && txItems.isEmpty())) {
                    restoreAllDataFromFirebase { success, msg ->
                        if (success) {
                            addSyncLog("Auto-Restore on Reinstall: $msg")
                        }
                    }
                }
            }
        }

        // Always check for App Updates on app launch (forced auto-check)
        viewModelScope.launch {
            delay(1500) // slight delay to allow UI to settle
            checkForUpdates(manual = false)
        }
    }

    suspend fun getUserByPhone(phone: String): AppUser? {
        val trimmed = phone.trim()
        var u = repository.getUserByPhone(trimmed)
        if (u == null && (trimmed == "085888098639" || trimmed == "0811223344")) {
            val admin = AppUser(
                phone = "085888098639",
                pin = "888888",
                activeUntil = Long.MAX_VALUE,
                deviceId = null,
                isAdmin = true,
                username = "Administrator"
            )
            repository.insertUser(admin)
            u = repository.getUserByPhone("085888098639")
        }
        return u
    }

    // Authentication Functions
    fun login(phone: String, pin: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val cleanPhone = phone.trim()
            var user = getUserByPhone(cleanPhone)

            if (user == null) {
                onResult("Nomor telepon ($cleanPhone) tidak terdaftar sebagai pengguna atau admin!")
                return@launch
            }

            val cleanPin = pin.trim()
            val isPinValid = if (user.isAdmin) {
                verifyAdminPin(cleanPin) || user.pin == cleanPin || user.pin == SecurityUtils.hashPin(cleanPin) || user.pin == SecurityUtils.hashPin(SecurityUtils.hashPin(cleanPin))
            } else {
                val hashedInputPin = SecurityUtils.hashPin(cleanPin)
                val doubleHashedInputPin = SecurityUtils.hashPin(hashedInputPin)
                user.pin == hashedInputPin || user.pin == cleanPin || user.pin == doubleHashedInputPin
            }
            
            if (!isPinValid) {
                onResult("PIN salah!")
                return@launch
            }
            
            // Auto repair pin if it was stored double-hashed or unhashed
            val expectedHash = SecurityUtils.hashPin(cleanPin)
            if (user.pin != expectedHash) {
                val repairedUser = user.copy(pin = expectedHash)
                repository.updateUser(repairedUser)
                user = repairedUser
            }

            // Check expiry unless they are Admin
            if (!user.isAdmin && user.activeUntil < System.currentTimeMillis()) {
                onResult("Masa aktif pengguna telah habis! Silakan hubungi Admin.")
                return@launch
            }
            // Check Device ID restriction
            val myDeviceId = _currentDeviceId.value
            if (user.deviceId != null && user.deviceId != myDeviceId) {
                onResult("Perangkat tidak cocok! Akun ini hanya dapat diakses melalui 1 perangkat yang terdaftar.")
                return@launch
            }

            // If deviceId is null, bind it now to this device
            if (user.deviceId == null) {
                val updatedUser = user.copy(deviceId = myDeviceId)
                repository.updateUser(updatedUser)
                _loggedInUser.value = updatedUser
            } else {
                _loggedInUser.value = user
            }

            // Navigation decision
            if (user.isAdmin) {
                _navigationStack.value = listOf(Screen.ADMIN)
            } else {
                _navigationStack.value = listOf(Screen.DASHBOARD)
            }
            onResult(null) // Success
        }
    }

    fun logout() {
        _loggedInUser.value = defaultKasirUser
        _navigationStack.value = listOf(Screen.DASHBOARD)
    }

    fun registerUser(
        phone: String,
        pin: String,
        activeUntilDays: Int,
        isAdmin: Boolean,
        username: String,
        storeName: String,
        storeAddress: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            if (username.isBlank() || phone.isBlank() || pin.length < 4 || storeName.isBlank() || storeAddress.isBlank()) {
                onResult(false, "Nama Pengguna, No telepon, PIN (min. 4 digit), Nama Toko, Alamat Toko wajib diisi!")
                return@launch
            }
            val existing = repository.getUserByPhone(phone)
            if (existing != null) {
                onResult(false, "Nomor telepon sudah terdaftar!")
                return@launch
            }
            val expiry = if (isAdmin) Long.MAX_VALUE else (System.currentTimeMillis() + activeUntilDays * 24L * 60 * 60 * 1000)
            val newUser = AppUser(
                phone = phone,
                pin = SecurityUtils.hashPin(pin),
                activeUntil = expiry,
                deviceId = null,
                isAdmin = isAdmin,
                username = username,
                storeName = storeName,
                storeAddress = storeAddress
            )
            repository.insertUser(newUser)
            onResult(true, "Pengguna berhasil didaftarkan!")
        }
    }

    fun updateUserDetails(
        oldUser: AppUser,
        newUsername: String,
        newPhone: String,
        newPin: String,
        newStoreName: String,
        newStoreAddress: String,
        newIsAdmin: Boolean,
        activeDays: Int,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            if (newUsername.isBlank() || newPhone.isBlank() || newPin.length < 4 || newStoreName.isBlank() || newStoreAddress.isBlank()) {
                onResult(false, "Nama Pengguna, No telepon, PIN (min. 4 digit), Nama Toko, Alamat Toko wajib diisi!")
                return@launch
            }
            val newExpiry = if (newIsAdmin) {
                oldUser.activeUntil
            } else {
                System.currentTimeMillis() + activeDays * 24L * 60 * 60 * 1000
            }
            if (oldUser.phone != newPhone) {
                val existing = repository.getUserByPhone(newPhone)
                if (existing != null) {
                    onResult(false, "Nomor telepon baru sudah terdaftar!")
                    return@launch
                }
                repository.deleteUser(oldUser)
                val updatedUser = AppUser(
                    phone = newPhone,
                    pin = SecurityUtils.hashPin(newPin),
                    activeUntil = newExpiry,
                    deviceId = oldUser.deviceId,
                    isAdmin = newIsAdmin,
                    username = newUsername,
                    storeName = newStoreName,
                    storeAddress = newStoreAddress
                )
                repository.insertUser(updatedUser)
            } else {
                val updatedUser = AppUser(
                    phone = oldUser.phone,
                    pin = SecurityUtils.hashPin(newPin),
                    activeUntil = newExpiry,
                    deviceId = oldUser.deviceId,
                    isAdmin = newIsAdmin,
                    username = newUsername,
                    storeName = newStoreName,
                    storeAddress = newStoreAddress
                )
                repository.updateUser(updatedUser)
            }
            onResult(true, "Pengguna berhasil diperbarui!")
        }
    }

    fun updateUserExpiry(user: AppUser, daysToSet: Int) {
        viewModelScope.launch {
            val newExpiry = System.currentTimeMillis() + daysToSet * 24L * 60 * 60 * 1000
            repository.updateUser(user.copy(activeUntil = newExpiry))
        }
    }

    fun resetUserDeviceId(user: AppUser) {
        viewModelScope.launch {
            repository.updateUser(user.copy(deviceId = null))
        }
    }

    fun deleteUser(user: AppUser) {
        viewModelScope.launch {
            repository.deleteUser(user)
        }
    }

    fun changeUserPin(user: AppUser, newPin: String) {
        viewModelScope.launch {
            repository.updateUser(user.copy(pin = SecurityUtils.hashPin(newPin)))
            autoSyncProductsAndCategories()
            triggerAutoBackup()
        }
    }

    fun getSavedAdminPinHash(): String? {
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        return sharedPref.getString("custom_admin_pin_hash", null)
    }

    fun verifyAdminPin(inputPin: String): Boolean {
        val clean = inputPin.trim()
        if (clean.isBlank()) return false
        val cleanHash = SecurityUtils.hashPin(clean)
        val doubleHash = SecurityUtils.hashPin(cleanHash)

        val savedHash = getSavedAdminPinHash()

        // 1. Check against custom saved PIN hash in SharedPreferences
        if (savedHash != null && cleanHash == savedHash) return true

        // 2. Check against currently logged in user if admin
        val current = _loggedInUser.value
        if (current?.isAdmin == true) {
            if (current.pin == cleanHash || current.pin == doubleHash) {
                return true
            }
        }

        // 3. Check against all admin users in database
        val users = allUsers.value
        for (u in users.filter { it.isAdmin }) {
            if (u.pin == cleanHash || u.pin == doubleHash) {
                return true
            }
        }

        // 4. Fallback default "888888" if no custom PIN hash was ever set
        if (savedHash == null) {
            if (cleanHash == SecurityUtils.hashPin("888888")) {
                return true
            }
        }

        return false
    }

    fun unlockOfflineMode(inputCode: String, onResult: (Boolean, String) -> Unit) {
        val app = getApplication<Application>()
        val hwid = LicenseManager.getDeviceHWID(app)
        val clean = inputCode.trim()

        val isPinValid = verifyAdminPin(clean)
        val isCodeValid = OfflineAuthManager.verifyOfflinePasscode(hwid, clean)

        if (isPinValid || isCodeValid) {
            OfflineAuthManager.setOfflineUnlocked(app, true, hours = 24)
            _isOfflineUnlocked.value = true
            addSyncLog("Akses Offline Dibuka: Diotorisasi oleh Admin.")
            onResult(true, "Akses Offline Berhasil Dibuka!")
        } else {
            onResult(false, "PIN Admin atau Kode Otorisasi Offline tidak valid!")
        }
    }

    fun lockOfflineMode() {
        val app = getApplication<Application>()
        OfflineAuthManager.setOfflineUnlocked(app, false)
        _isOfflineUnlocked.value = false
    }

    fun refreshNetworkState() {
        networkMonitor.refreshNetworkStatus()
    }

    fun changeAdminPin(
        oldPin: String,
        newPin: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cleanOld = oldPin.trim()
                val cleanNew = newPin.trim()

                if (cleanOld.isBlank()) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "PIN Lama Admin wajib diisi!")
                    }
                    return@launch
                }

                if (cleanNew.length < 4) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "PIN Baru minimal 4 digit angka!")
                    }
                    return@launch
                }

                val users = repository.getUsersList()
                val isOldValid = verifyAdminPin(cleanOld) || users.any { it.isAdmin && (it.pin == cleanOld || it.pin == SecurityUtils.hashPin(cleanOld)) }
                if (!isOldValid) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "PIN Lama Admin salah!")
                    }
                    return@launch
                }

                val newHash = SecurityUtils.hashPin(cleanNew)

                // 1. Save hashed PIN to SharedPreferences immediately (remove any legacy raw PIN)
                val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                sharedPref.edit()
                    .remove("custom_admin_pin_raw")
                    .putString("custom_admin_pin_hash", newHash)
                    .apply()

                // 2. Persist to Room Database for ALL admin users (UPSERT using insertUser)
                val admins = users.filter { it.isAdmin }
                if (admins.isNotEmpty()) {
                    for (admin in admins) {
                        val updated = admin.copy(pin = newHash)
                        repository.updateUser(updated)
                    }
                } else {
                    val defaultAdminWithNewPin = defaultAdminUser.copy(pin = newHash)
                    repository.updateUser(defaultAdminWithNewPin)
                }

                // 3. Update loggedInUser in-memory state
                val current = _loggedInUser.value
                if (current?.isAdmin == true) {
                    _loggedInUser.value = current.copy(pin = newHash)
                }

                // 4. Record Audit Log
                recordAuditLog(
                    actionType = "PIN_CHANGE",
                    targetItem = "PIN Akses Admin",
                    description = "Admin memperbarui PIN keamanan otorisasi Admin",
                    extraNotes = "Diperbarui dari Pengaturan Keamanan"
                )

                // 5. Instantly push new Admin PIN to Cloud/Firebase Server
                val app = getApplication<Application>()
                val key = LicenseManager.getSavedLicenseKey(app)
                if (!key.isNullOrBlank()) {
                    val updatedUsers = repository.getUsersList()
                    launch(Dispatchers.IO) {
                        FirebaseSyncManager.updateRemotePin(
                            context = app,
                            licenseKey = key,
                            adminPinHash = newHash,
                            users = updatedUsers
                        )
                        val hwid = LicenseManager.getDeviceHWID(app)
                        val store = storeConfig.value.storeName
                        FirebaseSyncManager.backupAllData(app, key, repository, store, hwid)
                    }
                }

                autoSyncProductsAndCategories()
                triggerAutoBackup()

                withContext(Dispatchers.Main) {
                    onResult(true, "PIN Admin berhasil diperbarui!")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Gagal mengubah PIN: ${e.message}")
                }
            }
        }
    }

    fun changeKasirPin(
        newPin: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cleanNew = newPin.trim()
                if (cleanNew.length < 4) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "PIN Kasir minimal 4 digit angka!")
                    }
                    return@launch
                }

                val newHash = SecurityUtils.hashPin(cleanNew)
                val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                sharedPref.edit()
                    .remove("custom_kasir_pin_raw")
                    .putString("custom_kasir_pin_hash", newHash)
                    .apply()

                val users = repository.getUsersList()
                val kasirs = users.filter { !it.isAdmin }
                if (kasirs.isNotEmpty()) {
                    for (kasir in kasirs) {
                        val updated = kasir.copy(pin = newHash)
                        repository.updateUser(updated)
                    }
                } else {
                    val newKasir = defaultKasirUser.copy(pin = newHash)
                    repository.updateUser(newKasir)
                }

                if (_loggedInUser.value?.isAdmin == false) {
                    val current = _loggedInUser.value ?: defaultKasirUser
                    _loggedInUser.value = current.copy(pin = newHash)
                }

                recordAuditLog(
                    actionType = "PIN_CHANGE",
                    targetItem = "PIN Akses Kasir",
                    description = "Admin memperbarui PIN otorisasi akun Kasir",
                    extraNotes = "Diperbarui dari Pengaturan Admin"
                )

                // Instantly push new Kasir PIN to Cloud/Firebase Server
                val app = getApplication<Application>()
                val key = LicenseManager.getSavedLicenseKey(app)
                if (!key.isNullOrBlank()) {
                    val updatedUsers = repository.getUsersList()
                    launch(Dispatchers.IO) {
                        FirebaseSyncManager.updateRemotePin(
                            context = app,
                            licenseKey = key,
                            kasirPinHash = newHash,
                            users = updatedUsers
                        )
                        val hwid = LicenseManager.getDeviceHWID(app)
                        val store = storeConfig.value.storeName
                        FirebaseSyncManager.backupAllData(app, key, repository, store, hwid)
                    }
                }

                autoSyncProductsAndCategories()
                triggerAutoBackup()

                withContext(Dispatchers.Main) {
                    onResult(true, "PIN Kasir berhasil diperbarui!")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Gagal mengubah PIN Kasir: ${e.message}")
                }
            }
        }
    }

    fun resetPinWithSmsOtp(phone: String, newPin: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val user = repository.getUserByPhone(phone)
            if (user == null) {
                onResult(false, "Nomor telepon tidak terdaftar!")
                return@launch
            }
            repository.updateUser(user.copy(pin = SecurityUtils.hashPin(newPin)))
            autoSyncProductsAndCategories()
            triggerAutoBackup()
            onResult(true, "PIN berhasil diperbarui!")
        }
    }

    // Audit Log Methods

    fun recordAuditLog(
        actionType: String,
        targetItem: String,
        description: String,
        previousValue: String = "",
        newValue: String = "",
        extraNotes: String = ""
    ) {
        viewModelScope.launch {
            try {
                val user = _loggedInUser.value
                val log = CashierAuditLog(
                    timestamp = System.currentTimeMillis(),
                    actionType = actionType,
                    actorName = user?.username ?: if (user?.isAdmin == true) "Admin Toko" else "Kasir 1",
                    actorPhone = user?.phone ?: "",
                    actorRole = if (user?.isAdmin == true) "ADMIN" else "KASIR",
                    targetItem = targetItem,
                    description = description,
                    previousValue = previousValue,
                    newValue = newValue,
                    extraNotes = extraNotes
                )
                withContext(Dispatchers.IO) {
                    repository.insertAuditLog(log)
                }
                autoSyncAuditLogs()
            } catch (e: Exception) {
                android.util.Log.e("CashierVM", "Error recording audit log", e)
            }
        }
    }

    fun clearAllAuditLogs(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.clearAllAuditLogs()
                }
                recordAuditLog(
                    actionType = "AUDIT_CLEARED",
                    targetItem = "Riwayat Log Audit",
                    description = "Admin membersihkan seluruh riwayat catatan audit log kasir",
                    extraNotes = "Dihapus secara manual oleh Admin"
                )
                autoSyncAuditLogs()
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun getItemsForIncomingRequest(requestId: Long): Flow<List<IncomingStockItem>> =
        repository.getItemsForIncomingRequest(requestId)

    data class IncomingDraftItem(
        val product: Product,
        val incomingQuantity: Int
    )

    fun submitIncomingStock(
        items: List<IncomingDraftItem>,
        notes: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (items.isEmpty()) {
            onResult(false, "Pilih minimal 1 produk barang masuk!")
            return
        }
        viewModelScope.launch {
            try {
                val user = _loggedInUser.value
                val senderPhone = user?.phone ?: "081234567890"
                val senderName = user?.username ?: "Kasir 1"
                val sdf = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault())
                val batchNo = "BM-${sdf.format(Date())}"

                val totalUnits = items.sumOf { it.incomingQuantity }
                val request = IncomingStockRequest(
                    batchNumber = batchNo,
                    submittedByPhone = senderPhone,
                    submittedByName = senderName,
                    submittedAt = System.currentTimeMillis(),
                    notes = notes.trim(),
                    totalItemsCount = items.size,
                    totalQuantity = totalUnits,
                    status = "PENDING"
                )

                val stockItems = items.map { draft ->
                    IncomingStockItem(
                        requestId = 0L,
                        productId = draft.product.id,
                        productName = draft.product.name,
                        productSku = draft.product.sku,
                        currentStockBefore = draft.product.stockQuantity,
                        incomingQuantity = draft.incomingQuantity,
                        finalStockAfter = null
                    )
                }

                repository.submitIncomingStock(request, stockItems)

                // Audit Log Pencatatan Tindakan Kasir Input Stok Baru
                val productNamesSummary = items.joinToString { "${it.product.name} (+${it.incomingQuantity})" }
                recordAuditLog(
                    actionType = "STOCK_REQUEST",
                    targetItem = "$batchNo (${items.size} Macam Produk)",
                    description = "Kasir $senderName mengajukan penambahan stok masuk $totalUnits unit: $productNamesSummary",
                    previousValue = items.joinToString { "${it.product.name}: ${it.product.stockQuantity}" },
                    newValue = "+$totalUnits unit (Batch $batchNo)",
                    extraNotes = if (notes.isNotBlank()) "Catatan Kasir: $notes" else "Batch $batchNo"
                )

                autoSyncIncomingStock()
                triggerAutoBackup()

                onResult(true, "Berhasil mengajukan $totalUnits unit barang baru masuk ke akun Admin!")
            } catch (e: Exception) {
                onResult(false, "Gagal mengajukan stok masuk: ${e.message}")
            }
        }
    }

    fun submitProductStockAdjustment(
        product: Product,
        targetStock: Int,
        adjustmentType: String,
        reasonNotes: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val diff = targetStock - product.stockQuantity
        if (diff == 0) {
            onResult(false, "Stok baru sama dengan stok saat ini (${product.stockQuantity} unit). Tidak ada perubahan.")
            return
        }
        if (reasonNotes.isBlank()) {
            onResult(false, "Mohon cantumkan alasan atau keterangan penyesuaian stok!")
            return
        }

        viewModelScope.launch {
            try {
                val user = _loggedInUser.value
                val senderPhone = user?.phone ?: "081234567890"
                val senderName = user?.username ?: "Kasir"
                val sdf = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault())
                val batchNo = "ADJ-${sdf.format(Date())}"

                val diffSign = if (diff > 0) "+$diff" else "$diff"
                val fullNotes = "[KOREKSI STOK - $adjustmentType] ${reasonNotes.trim()} | ${product.name}: ${product.stockQuantity} -> $targetStock ($diffSign unit)"

                val request = IncomingStockRequest(
                    batchNumber = batchNo,
                    submittedByPhone = senderPhone,
                    submittedByName = senderName,
                    submittedAt = System.currentTimeMillis(),
                    notes = fullNotes,
                    totalItemsCount = 1,
                    totalQuantity = diff,
                    status = "PENDING"
                )

                val stockItem = IncomingStockItem(
                    requestId = 0L,
                    productId = product.id,
                    productName = product.name,
                    productSku = product.sku,
                    currentStockBefore = product.stockQuantity,
                    incomingQuantity = diff,
                    finalStockAfter = targetStock
                )

                repository.submitIncomingStock(request, listOf(stockItem))

                recordAuditLog(
                    actionType = "STOCK_EDIT_REQUEST",
                    targetItem = "${product.name} (SKU: ${product.sku})",
                    description = "Kasir $senderName mengajukan koreksi stok [$adjustmentType] dari ${product.stockQuantity} menjadi $targetStock unit ($diffSign unit). Catatan: ${reasonNotes.trim()}",
                    previousValue = "${product.stockQuantity} unit",
                    newValue = "$targetStock unit (Menunggu Verifikasi Admin)",
                    extraNotes = "Batch: $batchNo • $adjustmentType"
                )

                autoSyncIncomingStock()
                triggerAutoBackup()

                onResult(true, "Berhasil mengajukan koreksi stok untuk ${product.name} ($diffSign unit) ke Admin!")
            } catch (e: Exception) {
                onResult(false, "Gagal mengajukan koreksi stok: ${e.message}")
            }
        }
    }

    fun approveIncomingStock(
        requestId: Long,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val adminName = _loggedInUser.value?.username ?: "Admin Toko"
                val incomingReq = withContext(Dispatchers.IO) {
                    repository.allIncomingRequests
                }
                val success = withContext(Dispatchers.IO) {
                    repository.approveIncomingStock(requestId, adminName)
                }
                if (success) {
                    // Audit Log Verifikasi Stok Disetujui
                    recordAuditLog(
                        actionType = "STOCK_APPROVE",
                        targetItem = "Batch Pengajuan #$requestId",
                        description = "Admin $adminName menyetujui penambahan stok barang masuk & mengalokasikan stok ke produk aktif",
                        newValue = "Status: APPROVED (Disetujui)",
                        extraNotes = "Diverifikasi oleh $adminName"
                    )

                    autoSyncIncomingStock()
                    autoSyncProductsAndCategories()
                    triggerAutoBackup()
                    onResult(true, "Stok barang baru berhasil disetujui & diakumulasikan ke stok produk!")
                } else {
                    onResult(false, "Pengajuan tidak ditemukan atau sudah diverifikasi.")
                }
            } catch (e: Exception) {
                android.util.Log.e("CashierVM", "Gagal menyetujui stok", e)
                onResult(false, "Gagal menyetujui stok: ${e.message}")
            }
        }
    }

    fun rejectIncomingStock(
        requestId: Long,
        reason: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val adminName = _loggedInUser.value?.username ?: "Admin Toko"
                val success = withContext(Dispatchers.IO) {
                    repository.rejectIncomingStock(requestId, adminName, reason.ifBlank { "Ditolak Admin" })
                }
                if (success) {
                    // Audit Log Penolakan Stok
                    recordAuditLog(
                        actionType = "STOCK_REJECT",
                        targetItem = "Batch Pengajuan #$requestId",
                        description = "Admin $adminName menolak pengajuan penambahan stok masuk",
                        newValue = "Status: REJECTED",
                        extraNotes = "Alasan Penolakan: ${reason.ifBlank { "Ditolak Admin" }}"
                    )

                    autoSyncIncomingStock()
                    triggerAutoBackup()
                    onResult(true, "Pengajuan stok masuk telah ditolak.")
                } else {
                    onResult(false, "Pengajuan tidak ditemukan atau sudah diproses.")
                }
            } catch (e: Exception) {
                android.util.Log.e("CashierVM", "Gagal menolak pengajuan", e)
                onResult(false, "Gagal menolak pengajuan: ${e.message}")
            }
        }
    }

    fun switchToKasir() {
        viewModelScope.launch {
            val users = repository.getUsersList()
            val kasir = users.find { !it.isAdmin } ?: defaultKasirUser
            _loggedInUser.value = kasir
        }
    }

    fun switchToAdmin(pin: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val cleanPin = pin.trim()
            if (verifyAdminPin(cleanPin)) {
                val users = repository.getUsersList()
                val admin = users.find { it.isAdmin } ?: defaultAdminUser.copy(pin = getSavedAdminPinHash() ?: SecurityUtils.hashPin("888888"))
                _loggedInUser.value = admin
                onResult(true, null)
            } else {
                onResult(false, "PIN Admin salah!")
            }
        }
    }

    // Cart Helper Methods
    private fun syncLegacyCart() {
        val map = mutableMapOf<Product, Int>()
        for (item in _orderCart.value) {
            map[item.product] = (map[item.product] ?: 0) + item.quantity
        }
        _cart.value = map
    }

    fun setItemDiscount(productId: Int, discount: Double) {
        val current = _cartItemDiscounts.value.toMutableMap()
        if (discount > 0.0) {
            current[productId] = discount
        } else {
            current.remove(productId)
        }
        _cartItemDiscounts.value = current
    }

    fun setManualCustomerName(name: String) {
        _manualCustomerName.value = name
    }

    fun cleanupDuplicateProducts(onComplete: ((Int) -> Unit)? = null) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val allProds = repository.getAllProductsList()
            if (allProds.isEmpty()) {
                onComplete?.invoke(0)
                return@launch
            }

            // Group by normalized name
            val grouped = allProds.groupBy {
                it.name.trim().lowercase(Locale.ROOT)
            }

            val toDelete = mutableListOf<Product>()
            for ((_, group) in grouped) {
                if (group.size > 1) {
                    // Keep the product with highest ID / most updated, remove duplicates
                    val sorted = group.sortedByDescending { it.id }
                    val duplicates = sorted.drop(1)
                    toDelete.addAll(duplicates)
                }
            }

            if (toDelete.isNotEmpty()) {
                repository.deleteProducts(toDelete)
                val count = toDelete.size
                android.util.Log.d("CashierViewModel", "Deduplicated products: removed $count duplicate rows.")
                triggerAutoBackup()
                onComplete?.invoke(count)
            } else {
                onComplete?.invoke(0)
            }
        }
    }

    private data class ProductSeedData(val name: String, val price: Double, val sku: String)

    fun seedWarkopediaMenu(force: Boolean = false) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val existingProducts = repository.getAllProductsList()
            if (existingProducts.isNotEmpty() && !force) {
                return@launch
            }
            val existingCategories = repository.getAllCategoriesList()

            val config = repository.getStoreConfig() ?: StoreConfig()
            repository.saveStoreConfig(config.copy(storeName = "WarkoPedia", storeAddress = "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang"))

            val menuData = mapOf(
                "Indomie" to listOf(
                    ProductSeedData("Indomie Goreng Single", 10000.0, "IND-01"),
                    ProductSeedData("Indomie Goreng Double", 15000.0, "IND-02"),
                    ProductSeedData("Indomie Rebus Single (kari ayam, ayam bawang, soto)", 10000.0, "IND-03"),
                    ProductSeedData("Indomie + Telor", 13000.0, "IND-04"),
                    ProductSeedData("Indomie Double + Telor", 18000.0, "IND-05"),
                    ProductSeedData("Indomie Kornet", 15000.0, "IND-06"),
                    ProductSeedData("Indomie Telor Kornet", 20000.0, "IND-07")
                ),
                "Nasi" to listOf(
                    ProductSeedData("Nasi Telor Kecap", 13000.0, "NAS-01"),
                    ProductSeedData("Nasi Orak Arik Sosis", 13000.0, "NAS-02"),
                    ProductSeedData("Nasi Orak Arik Kornet", 15000.0, "NAS-03"),
                    ProductSeedData("Nasi Telor Sosis", 15000.0, "NAS-04"),
                    ProductSeedData("Nasi Telor Kornet", 18000.0, "NAS-05"),
                    ProductSeedData("Nasi Goreng Gila", 18000.0, "NAS-06")
                ),
                "Bubur Kacang" to listOf(
                    ProductSeedData("Bubur Kacang Hijau", 10000.0, "BBK-01"),
                    ProductSeedData("Bubur Ketan Hitam", 10000.0, "BBK-02"),
                    ProductSeedData("Bubur Kacang Hijau + Ketan Hitam", 12000.0, "BBK-03")
                ),
                "Snack" to listOf(
                    ProductSeedData("Kentang goreng", 15000.0, "SNK-01"),
                    ProductSeedData("Singkong goreng", 15000.0, "SNK-02"),
                    ProductSeedData("Dimsum", 12000.0, "SNK-03"),
                    ProductSeedData("Snack platter (kentang, sosis, otak otak)", 18000.0, "SNK-04")
                ),
                "Roti Bakar" to listOf(
                    ProductSeedData("Roti bakar cokelat", 10000.0, "RTB-01"),
                    ProductSeedData("Roti bakar keju", 10000.0, "RTB-02"),
                    ProductSeedData("Roti bakar coklat keju", 15000.0, "RTB-03"),
                    ProductSeedData("Roti bakar choco crunchy", 18000.0, "RTB-04")
                ),
                "Pisang Bakar" to listOf(
                    ProductSeedData("Pisang bakar cokelat", 15000.0, "PSB-01"),
                    ProductSeedData("Pisang bakar keju", 15000.0, "PSB-02"),
                    ProductSeedData("Pisang bakar cokelat keju", 18000.0, "PSB-03"),
                    ProductSeedData("Pisang bakar choco crunchy", 20000.0, "PSB-04")
                ),
                "Pancong" to listOf(
                    ProductSeedData("Pancong susu", 8000.0, "PNC-01"),
                    ProductSeedData("Pancong cokelat", 12000.0, "PNC-02"),
                    ProductSeedData("Pancong keju", 12000.0, "PNC-03"),
                    ProductSeedData("Pancong cokelat keju", 15000.0, "PNC-04")
                ),
                "Minuman" to listOf(
                    ProductSeedData("Air mineral", 5000.0, "MIN-01"),
                    ProductSeedData("Es teh manis", 5000.0, "MIN-02"),
                    ProductSeedData("Es teh tawar", 3000.0, "MIN-03"),
                    ProductSeedData("Es teh manis jumbo", 7000.0, "MIN-04"),
                    ProductSeedData("Kopi tubruk", 6000.0, "MIN-05"),
                    ProductSeedData("Kopi susu sachet", 6000.0, "MIN-06"),
                    ProductSeedData("Kopi skm", 7000.0, "MIN-07"),
                    ProductSeedData("Max tea tarik", 8000.0, "MIN-08"),
                    ProductSeedData("Good day cappucino", 8000.0, "MIN-09"),
                    ProductSeedData("Good day freeze", 8000.0, "MIN-10"),
                    ProductSeedData("Milo", 8000.0, "MIN-11"),
                    ProductSeedData("Ovaltine", 10000.0, "MIN-12"),
                    ProductSeedData("Chocolatos matcha", 10000.0, "MIN-13"),
                    ProductSeedData("Chocolatos coklat", 10000.0, "MIN-14"),
                    ProductSeedData("Nutrisari all variant", 5000.0, "MIN-15"),
                    ProductSeedData("Extra joss", 7000.0, "MIN-16"),
                    ProductSeedData("Extra joss susu", 10000.0, "MIN-17"),
                    ProductSeedData("Kukubima anggur", 7000.0, "MIN-18"),
                    ProductSeedData("Kukubima anggur susu", 10000.0, "MIN-19"),
                    ProductSeedData("Fanta", 10000.0, "MIN-20"),
                    ProductSeedData("Sprite", 10000.0, "MIN-21"),
                    ProductSeedData("Coca Cola", 10000.0, "MIN-22")
                )
            )

            var currentCategoryList = repository.categories.first().toMutableList()

            for ((categoryName, seeds) in menuData) {
                var cat = currentCategoryList.find { it.name.equals(categoryName, ignoreCase = true) }
                val catId = if (cat != null) {
                    cat.id
                } else {
                    val insertedId = repository.insertCategory(Category(name = categoryName)).toInt()
                    val newCat = Category(id = insertedId, name = categoryName)
                    currentCategoryList.add(newCat)
                    insertedId
                }

                for (p in seeds) {
                    val exists = existingProducts.any { it.sku == p.sku || it.name.equals(p.name, ignoreCase = true) }
                    if (!exists || force) {
                        repository.insertProduct(
                            Product(
                                name = p.name,
                                price = p.price,
                                stockQuantity = 100,
                                categoryId = catId,
                                sku = p.sku
                            )
                        )
                    }
                }
            }
            triggerAutoBackup()
        }
    }

    fun clearAllData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val db = AppDatabase.getDatabase(getApplication())
            db.clearAllTables()
            repository.saveStoreConfig(StoreConfig())
            triggerAutoBackup()
        }
    }

    // CRUD Helper Methods

    // Categories
    fun addCategory(name: String) {
        viewModelScope.launch {
            repository.insertCategory(Category(name = name))
            triggerAutoBackup()
        }
    }
    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
            triggerAutoBackup()
        }
    }
    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            triggerAutoBackup()
        }
    }

    // Products
    fun addProduct(name: String, price: Double, stock: Int, categoryId: Int, sku: String) {
        viewModelScope.launch {
            repository.insertProduct(Product(name = name, price = price, stockQuantity = stock, categoryId = categoryId, sku = sku))
            recordAuditLog(
                actionType = "PRODUCT_ADD",
                targetItem = name,
                description = "Menambahkan produk baru '$name' ke etalase",
                previousValue = "Belum ada",
                newValue = "Stok: $stock unit | Harga: Rp ${String.format(Locale.GERMANY, "%,.0f", price)}",
                extraNotes = "SKU: ${sku.ifBlank { "-" }}"
            )
            triggerAutoBackup()
        }
    }
    fun updateProduct(product: Product) {
        viewModelScope.launch {
            val oldProd = withContext(Dispatchers.IO) { repository.getProductById(product.id) }
            repository.updateProduct(product)
            val prevInfo = if (oldProd != null) "Stok: ${oldProd.stockQuantity} | Rp ${String.format(Locale.GERMANY, "%,.0f", oldProd.price)}" else ""
            val newInfo = "Stok: ${product.stockQuantity} | Rp ${String.format(Locale.GERMANY, "%,.0f", product.price)}"
            val isStockChange = oldProd != null && oldProd.stockQuantity != product.stockQuantity
            recordAuditLog(
                actionType = if (isStockChange) "STOCK_EDIT" else "PRODUCT_EDIT",
                targetItem = product.name,
                description = if (isStockChange) "Penyesuaian stok produk '${product.name}' (${oldProd?.stockQuantity} -> ${product.stockQuantity} unit)" else "Pembaruan informasi produk '${product.name}'",
                previousValue = prevInfo,
                newValue = newInfo,
                extraNotes = "SKU: ${product.sku.ifBlank { "-" }}"
            )
            triggerAutoBackup()
        }
    }
    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            recordAuditLog(
                actionType = "PRODUCT_DELETE",
                targetItem = product.name,
                description = "Menghapus produk '${product.name}' dari sistem",
                previousValue = "Stok: ${product.stockQuantity} unit",
                newValue = "Dihapus",
                extraNotes = "SKU: ${product.sku.ifBlank { "-" }}"
            )
            triggerAutoBackup()
            refreshProductSalesStats()
        }
    }


    private fun calculateProductSalesStatsMap(
        prods: List<Product>,
        txs: List<Transaction>,
        txItems: List<TransactionItem>,
        logs: List<CashierAuditLog>,
        resetTimestamp: Long
    ): Map<Int, Int> {
        val prodsById = prods.associateBy { it.id }
        val validTxIds = if (resetTimestamp > 0L) {
            txs.asSequence().filter { it.timestamp >= resetTimestamp }.map { it.id }.toSet()
        } else {
            emptySet()
        }

        val relevantItems = if (resetTimestamp > 0L) {
            txItems.filter { validTxIds.contains(it.transactionId) }
        } else {
            txItems
        }

        val map = mutableMapOf<Int, Int>()
        val countedTxIds = mutableSetOf<String>()

        for (item in relevantItems) {
            if (item.transactionId.isNotBlank()) {
                countedTxIds.add(item.transactionId)
            }
            val resolvedProductId = when {
                item.productId > 0 && prodsById.containsKey(item.productId) &&
                    (item.productName.isBlank() || FirebaseSyncManager.doesItemNameMatchProduct(item.productName, prodsById[item.productId]?.name.orEmpty())) -> item.productId
                else -> FirebaseSyncManager.matchProductByItemName(item.productName, prods)?.id
                    ?: item.productId.takeIf { it > 0 }
            }
            if (resolvedProductId != null && resolvedProductId > 0) {
                map[resolvedProductId] = (map[resolvedProductId] ?: 0) + item.quantity
            }
        }

        // Fallback: jika ada riwayat transaksi di Audit Log yang item-nya belum masuk ke tabel transaction_items
        for (log in logs) {
            if (!log.actionType.equals("TRANSACTION", ignoreCase = true)) continue
            if (resetTimestamp > 0L && log.timestamp < resetTimestamp) continue
            val txId = log.targetItem.removePrefix("Nota #").trim()
            if (txId.isNotBlank() && countedTxIds.contains(txId)) continue

            val rawSummary = log.previousValue.removePrefix("Stok berkurang:").trim()
            val recovered = FirebaseSyncManager.parseSummaryStringToItems(txId, rawSummary, prods)
            if (recovered.isNotEmpty()) {
                if (txId.isNotBlank()) countedTxIds.add(txId)
                for (recItem in recovered) {
                    val pid = if (recItem.productId > 0) recItem.productId
                    else FirebaseSyncManager.matchProductByItemName(recItem.productName, prods)?.id ?: 0
                    if (pid > 0) {
                        map[pid] = (map[pid] ?: 0) + recItem.quantity
                    }
                }
            }
        }

        return map
    }

    fun refreshProductSalesStats() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                val resetTimestamp = sharedPref.getLong("sales_stats_reset_timestamp", 0L)
                _lastSalesResetTimestamp.value = resetTimestamp

                val prods = repository.getAllProductsList()
                val txs = repository.getAllTransactionsList()
                val allItems = repository.getAllTransactionItemsList()
                val logs = repository.getAllAuditLogsList()
                _productSalesStats.value = calculateProductSalesStatsMap(prods, txs, allItems, logs, resetTimestamp)
            } catch (_: Exception) {}
        }
    }

    fun resetTotalSoldStats(onCompleted: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val now = System.currentTimeMillis()
                val app = getApplication<Application>()
                val sharedPref = app.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                sharedPref.edit().putLong("sales_stats_reset_timestamp", now).apply()
                _lastSalesResetTimestamp.value = now
                _productSalesStats.value = emptyMap()

                recordAuditLog(
                    actionType = "RESET_TOTAL_SOLD",
                    targetItem = "Total Terjual Produk",
                    description = "Mereset total akumulasi produk terjual menjadi 0",
                    previousValue = "Akumulasi sebelumnya",
                    newValue = "0 unit",
                    extraNotes = "Direset oleh Admin di menu Pengaturan Aplikasi"
                )

                val key = LicenseManager.getSavedLicenseKey(app)
                if (!key.isNullOrBlank()) {
                    FirebaseSyncManager.syncSalesResetTimestamp(app, key, now)
                }
                triggerAutoBackup()

                withContext(Dispatchers.Main) {
                    onCompleted?.invoke(true, "Total akumulasi produk terjual berhasil di-reset menjadi 0!")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onCompleted?.invoke(false, "Gagal mereset total terjual: ${e.message}")
                }
            }
        }
    }

    fun adjustStockOpname(
        product: Product,
        actualPhysicalStock: Int,
        reasonNotes: String,
        onCompleted: ((Boolean, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val oldStock = product.stockQuantity
                val delta = actualPhysicalStock - oldStock
                val updated = product.copy(stockQuantity = actualPhysicalStock)
                repository.updateProduct(updated)

                val deltaText = if (delta > 0) "+$delta unit (Selisih Lebih)" else if (delta < 0) "$delta unit (Selisih Kurang)" else "0 unit (Stok Cocok)"
                recordAuditLog(
                    actionType = "STOCK_OPNAME",
                    targetItem = product.name,
                    description = "Stok Opname Produk '${product.name}'. Fisik: $actualPhysicalStock, Sistem: $oldStock ($deltaText)",
                    previousValue = "Stok Sistem: $oldStock unit",
                    newValue = "Stok Fisik: $actualPhysicalStock unit ($deltaText)",
                    extraNotes = "Alasan: ${reasonNotes.ifBlank { "Audit Fisik Berkala" }} | SKU: ${product.sku.ifBlank { "-" }}"
                )
                triggerAutoBackup()
                refreshProductSalesStats()
                onCompleted?.invoke(true, "Stok '${product.name}' berhasil disesuaikan menjadi $actualPhysicalStock unit.")
            } catch (e: Exception) {
                onCompleted?.invoke(false, "Gagal opname stok: ${e.localizedMessage}")
            }
        }
    }

    // Customers
    fun addCustomer(name: String, phone: String, address: String) {
        viewModelScope.launch {
            repository.insertCustomer(Customer(name = name, phone = phone, address = address))
            autoSyncCustomers()
            triggerAutoBackup()
        }
    }
    fun updateCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
            autoSyncCustomers()
            triggerAutoBackup()
        }
    }
    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            autoSyncCustomers()
            triggerAutoBackup()
        }
    }

    // Expenses
    fun addExpense(description: String, amount: Double) {
        viewModelScope.launch {
            repository.insertExpense(Expense(description = description, amount = amount))
            recordAuditLog(
                actionType = "EXPENSE",
                targetItem = description,
                description = "Mencatat pengeluaran operasional Rp ${String.format(Locale.GERMANY, "%,.0f", amount)}",
                newValue = "Rp ${String.format(Locale.GERMANY, "%,.0f", amount)}",
                extraNotes = "Pengeluaran Toko"
            )
            autoSyncExpenses()
            triggerAutoBackup()
        }
    }
    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            repository.updateExpense(expense)
            autoSyncExpenses()
            triggerAutoBackup()
        }
    }
    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            recordAuditLog(
                actionType = "EXPENSE_DELETE",
                targetItem = expense.description,
                description = "Menghapus catatan pengeluaran: ${expense.description} (Rp ${String.format(Locale.GERMANY, "%,.0f", expense.amount)})",
                previousValue = "Rp ${String.format(Locale.GERMANY, "%,.0f", expense.amount)}"
            )
            autoSyncExpenses()
            triggerAutoBackup()
        }
    }

    // Promos
    fun addPromo(
        name: String,
        type: String,
        value: Double,
        minTx: Double = 0.0,
        discountPercent: Double = 0.0,
        applyScope: String = "ALL",
        applicableProductIds: String = ""
    ) {
        viewModelScope.launch {
            repository.insertPromo(
                Promo(
                    name = name,
                    type = type,
                    value = value,
                    minTransaction = minTx,
                    discountPercent = discountPercent,
                    applyScope = applyScope,
                    applicableProductIds = applicableProductIds,
                    isActive = true
                )
            )
            autoSyncPromos()
            triggerAutoBackup()
        }
    }
    fun updatePromo(promo: Promo) {
        viewModelScope.launch {
            repository.updatePromo(promo)
            autoSyncPromos()
            triggerAutoBackup()
        }
    }
    fun deletePromo(promo: Promo) {
        viewModelScope.launch {
            if (_selectedPromo.value?.id == promo.id) {
                _selectedPromo.value = null
            }
            repository.deletePromo(promo)
            autoSyncPromos()
            triggerAutoBackup()
        }
    }
    fun togglePromoStatus(promo: Promo) {
        viewModelScope.launch {
            val updated = promo.copy(isActive = !promo.isActive)
            if (!updated.isActive && _selectedPromo.value?.id == promo.id) {
                _selectedPromo.value = null
            }
            repository.updatePromo(updated)
            autoSyncPromos()
            triggerAutoBackup()
        }
    }

    // Store Config & Shift Actions
    fun updateStoreInfo(
        name: String,
        address: String,
        owner: String = storeConfig.value.ownerName,
        footer: String = storeConfig.value.receiptFooter
    ) {
        viewModelScope.launch {
            val current = storeConfig.value
            val updated = current.copy(
                storeName = name,
                storeAddress = address,
                ownerName = owner,
                receiptFooter = footer
            )
            repository.saveStoreConfig(updated)

            // Direct upload StoreConfig to Firebase Realtime Database
            val app = getApplication<Application>()
            val key = LicenseManager.getSavedLicenseKey(app)
            if (!key.isNullOrBlank()) {
                val hwid = LicenseManager.getDeviceHWID(app)
                launch(Dispatchers.IO) {
                    FirebaseSyncManager.uploadStoreConfig(app, key, updated)
                    FirebaseSyncManager.backupAllData(app, key, repository, updated.storeName, hwid)
                }
            }
            autoSyncStoreConfig()
            triggerAutoBackup()
        }
    }

    fun setBarcodeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = storeConfig.value
            val updated = current.copy(isBarcodeEnabled = enabled)
            repository.saveStoreConfig(updated)
            autoSyncStoreConfig()
            triggerAutoBackup()
        }
    }

    fun toggleShift() {
        val state = evaluateShiftState(storeConfig.value)
        if (state == ShiftState.OVERDUE_NEED_CLOSE) {
            requestCloseDay(isOverdue = true)
        } else if (state == ShiftState.CLOSED_NEED_OPEN) {
            requestOpenDay()
        } else {
            requestCloseDay(isOverdue = false)
        }
    }

    fun requestOpenDay() {
        val state = evaluateShiftState(storeConfig.value)
        if (state == ShiftState.OVERDUE_NEED_CLOSE) {
            requestCloseDay(isOverdue = true)
            return
        }
        showOpenDayDialog.value = true
    }

    fun requestCloseDay(isOverdue: Boolean = false) {
        viewModelScope.launch {
            val summary = calculateShiftSummary(storeConfig.value)
            currentShiftSummary.value = summary
            isOverdueClosePrompt.value = isOverdue
            showCloseDayDialog.value = true
        }
    }

    suspend fun calculateShiftSummary(config: StoreConfig): ShiftSummaryData = withContext(Dispatchers.IO) {
        val shiftStart = if (config.shiftStartTime > 0L) config.shiftStartTime else System.currentTimeMillis()
        val allTxs = repository.transactions.firstOrNull() ?: emptyList()
        val allExps = repository.expenses.firstOrNull() ?: emptyList()

        val shiftStartDateStr = if (config.shiftStartDate.isNotBlank()) {
            config.shiftStartDate
        } else {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(shiftStart))
        }

        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val shiftTxs = allTxs.filter { tx ->
            tx.timestamp >= shiftStart || sdfDate.format(Date(tx.timestamp)) == shiftStartDateStr
        }

        val shiftExps = allExps.filter { exp ->
            exp.timestamp >= shiftStart || sdfDate.format(Date(exp.timestamp)) == shiftStartDateStr
        }

        val validTxs = shiftTxs.filter { it.paymentStatus == "LUNAS" || it.paymentStatus == "DP" }
        val totalSales = validTxs.sumOf { it.totalAmount }
        val totalTransactions = validTxs.size

        var totalItems = 0
        val productMap = mutableMapOf<String, ShiftSoldProductItem>()
        for (tx in validTxs) {
            val items = repository.getItemsForTransaction(tx.id).firstOrNull() ?: emptyList()
            totalItems += items.sumOf { it.quantity }
            for (item in items) {
                val key = "${item.productName}|${item.variantName}|${item.price}"
                val current = productMap[key]
                if (current != null) {
                    productMap[key] = current.copy(
                        quantity = current.quantity + item.quantity,
                        totalAmount = current.totalAmount + (item.quantity * item.price)
                    )
                } else {
                    productMap[key] = ShiftSoldProductItem(
                        productName = item.productName,
                        variantName = item.variantName,
                        price = item.price,
                        quantity = item.quantity,
                        totalAmount = item.quantity * item.price
                    )
                }
            }
        }
        val soldProducts = productMap.values.sortedByDescending { it.quantity }.toList()

        val cashSales = shiftTxs
            .filter { (it.paymentMethod.equals("CASH", ignoreCase = true) || it.paymentMethod.equals("TUNAI", ignoreCase = true)) && it.paymentStatus != "PIUTANG" }
            .sumOf { it.paidAmount.coerceAtMost(it.totalAmount) }

        val qrisSales = shiftTxs
            .filter { it.paymentMethod.equals("QRIS", ignoreCase = true) }
            .sumOf { it.totalAmount }

        val transferSales = shiftTxs
            .filter { it.paymentMethod.equals("TRANSFER", ignoreCase = true) }
            .sumOf { it.totalAmount }

        val debtSales = shiftTxs
            .filter { it.paymentMethod.equals("PIUTANG", ignoreCase = true) }
            .sumOf { it.totalAmount }

        val totalExpenses = shiftExps.sumOf { it.amount }
        val startingCash = config.shiftStartingCash
        val expectedCash = (startingCash + cashSales - totalExpenses).coerceAtLeast(0.0)

        ShiftSummaryData(
            shiftDate = shiftStartDateStr,
            openTime = shiftStart,
            closeTime = System.currentTimeMillis(),
            openedBy = config.shiftOpenedBy.ifBlank { config.ownerName },
            startingCash = startingCash,
            totalSales = totalSales,
            totalTransactions = totalTransactions,
            totalItemsSold = totalItems,
            cashSales = cashSales,
            qrisSales = qrisSales,
            transferSales = transferSales,
            debtSales = debtSales,
            totalExpenses = totalExpenses,
            expectedCash = expectedCash,
            soldProducts = soldProducts
        )
    }

    suspend fun getSoldItemsForShift(shift: DailyShift): List<ShiftSoldProductItem> = withContext(Dispatchers.IO) {
        val allTxs = repository.transactions.firstOrNull() ?: emptyList()
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val shiftTxs = allTxs.filter { tx ->
            val isTimeInRange = if (shift.closeTime != null && shift.closeTime > shift.openTime) {
                tx.timestamp in shift.openTime..shift.closeTime
            } else {
                tx.timestamp >= shift.openTime
            }
            val isDateMatch = sdfDate.format(Date(tx.timestamp)) == shift.shiftDate
            (isTimeInRange || isDateMatch) && (tx.paymentStatus == "LUNAS" || tx.paymentStatus == "DP")
        }

        val productMap = mutableMapOf<String, ShiftSoldProductItem>()
        for (tx in shiftTxs) {
            val items = repository.getItemsForTransaction(tx.id).firstOrNull() ?: emptyList()
            for (item in items) {
                val key = "${item.productName}|${item.variantName}|${item.price}"
                val current = productMap[key]
                if (current != null) {
                    productMap[key] = current.copy(
                        quantity = current.quantity + item.quantity,
                        totalAmount = current.totalAmount + (item.quantity * item.price)
                    )
                } else {
                    productMap[key] = ShiftSoldProductItem(
                        productName = item.productName,
                        variantName = item.variantName,
                        price = item.price,
                        quantity = item.quantity,
                        totalAmount = item.quantity * item.price
                    )
                }
            }
        }
        productMap.values.sortedByDescending { it.quantity }.toList()
    }

    fun openDay(startingCash: Double, openedBy: String, notes: String, context: Context?) {
        viewModelScope.launch {
            val currentCfg = storeConfig.value
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val now = System.currentTimeMillis()
            val effectiveOpenedBy = openedBy.ifBlank { _loggedInUser.value?.username ?: currentCfg.ownerName }

            val updatedConfig = currentCfg.copy(
                isShiftOpen = true,
                shiftStartTime = now,
                shiftStartDate = todayStr,
                shiftStartingCash = startingCash,
                shiftOpenedBy = effectiveOpenedBy
            )
            repository.saveStoreConfig(updatedConfig)

            val initialShift = DailyShift(
                shiftDate = todayStr,
                openTime = now,
                closeTime = null,
                openedBy = effectiveOpenedBy,
                startingCash = startingCash,
                notes = notes,
                isClosed = false
            )
            repository.insertShift(initialShift)

            val app = getApplication<Application>()
            val key = LicenseManager.getSavedLicenseKey(app)
            if (!key.isNullOrBlank()) {
                val hwid = LicenseManager.getDeviceHWID(app)
                launch(Dispatchers.IO) {
                    FirebaseSyncManager.uploadStoreConfig(app, key, updatedConfig)
                    FirebaseSyncManager.backupAllData(app, key, repository, updatedConfig.storeName, hwid)
                }
            }
            autoSyncStoreConfig()
            triggerAutoBackup()

            recordAuditLog(
                actionType = "SHIFT_OPEN",
                targetItem = "Buka Hari ($todayStr)",
                description = "Buka Hari oleh $effectiveOpenedBy dengan modal awal kas Rp ${formatLocalRupiah(startingCash)}",
                newValue = "Shift Aktif: $todayStr",
                extraNotes = notes
            )

            if (context != null && _connectedPrinterName.value != null) {
                printShiftOpenReceipt(updatedConfig, context)
            }

            showOpenDayDialog.value = false
            withContext(Dispatchers.Main) {
                val ctx = context ?: getApplication()
                Toast.makeText(ctx, "✅ Buka Hari berhasil! Kasir siap melayani transaksi.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun closeDay(actualCash: Double, closedBy: String, notes: String, context: Context?) {
        viewModelScope.launch {
            val currentCfg = storeConfig.value
            val summary = calculateShiftSummary(currentCfg)
            val diff = actualCash - summary.expectedCash
            val effectiveCloseTime = System.currentTimeMillis()
            val effectiveClosedBy = closedBy.ifBlank { _loggedInUser.value?.username ?: currentCfg.ownerName }

            val dailyShift = DailyShift(
                shiftDate = summary.shiftDate,
                openTime = summary.openTime,
                closeTime = effectiveCloseTime,
                openedBy = summary.openedBy,
                closedBy = effectiveClosedBy,
                startingCash = summary.startingCash,
                cashSales = summary.cashSales,
                qrisSales = summary.qrisSales,
                transferSales = summary.transferSales,
                debtSales = summary.debtSales,
                totalSales = summary.totalSales,
                totalTransactions = summary.totalTransactions,
                totalItemsSold = summary.totalItemsSold,
                totalExpenses = summary.totalExpenses,
                expectedCash = summary.expectedCash,
                actualCash = actualCash,
                cashDifference = diff,
                notes = notes,
                isClosed = true
            )

            val insertedId = repository.insertShift(dailyShift)
            val savedDailyShift = dailyShift.copy(id = insertedId)

            val updatedConfig = currentCfg.copy(
                isShiftOpen = false,
                shiftStartTime = 0L,
                shiftStartDate = "",
                shiftStartingCash = 0.0,
                shiftOpenedBy = ""
            )
            repository.saveStoreConfig(updatedConfig)

            val app = getApplication<Application>()
            val key = LicenseManager.getSavedLicenseKey(app)
            if (!key.isNullOrBlank()) {
                val hwid = LicenseManager.getDeviceHWID(app)
                launch(Dispatchers.IO) {
                    FirebaseSyncManager.uploadStoreConfig(app, key, updatedConfig)
                    FirebaseSyncManager.backupAllData(app, key, repository, updatedConfig.storeName, hwid)
                }
            }
            autoSyncStoreConfig()
            triggerAutoBackup()

            val diffDesc = when {
                diff == 0.0 -> "Pas (Rp 0)"
                diff > 0.0 -> "Lebih (+Rp ${formatLocalRupiah(diff)})"
                else -> "Kurang (-Rp ${formatLocalRupiah(-diff)})"
            }
            recordAuditLog(
                actionType = "SHIFT_CLOSE",
                targetItem = "Tutup Hari (${summary.shiftDate})",
                description = "Tutup Hari kasir oleh $effectiveClosedBy. Omzet: Rp ${formatLocalRupiah(summary.totalSales)}, Kas Dihitung: Rp ${formatLocalRupiah(actualCash)}, Selisih: $diffDesc",
                previousValue = "Shift dibuka: ${summary.openedBy}",
                newValue = "Shift ditutup: $effectiveClosedBy",
                extraNotes = notes
            )

            if (context != null) {
                printShiftCloseReceipt(savedDailyShift, context)
            }

            currentViewingShift.value = savedDailyShift
            showCloseDayDialog.value = false
            isOverdueClosePrompt.value = false
            showShiftReceiptDialog.value = true

            withContext(Dispatchers.Main) {
                val ctx = context ?: getApplication()
                Toast.makeText(ctx, "✅ Tutup Hari & Settlement berhasil! Struk transaksi keluar.", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Cart Management (Supports Product Variants and Toppings)
    fun addOrderToCart(
        product: Product,
        variant: ProductVariant? = null,
        toppings: List<ProductTopping> = emptyList(),
        notes: String = "",
        quantity: Int = 1
    ) {
        val current = _orderCart.value.toMutableList()
        val sortedToppings = toppings.sortedBy { it.id }
        val cleanNotes = notes.trim()
        val existingIndex = current.indexOfFirst {
            it.product.id == product.id &&
            it.variant?.id == variant?.id &&
            it.toppings.map { t -> t.id }.sorted() == sortedToppings.map { t -> t.id }.sorted() &&
            it.notes.equals(cleanNotes, ignoreCase = true)
        }

        val maxStock = variant?.stockQuantity ?: product.stockQuantity
        if (existingIndex >= 0) {
            val existing = current[existingIndex]
            val newQty = (existing.quantity + quantity).coerceAtMost(maxStock)
            current[existingIndex] = existing.copy(quantity = newQty)
        } else {
            val validQty = quantity.coerceAtMost(maxStock).coerceAtLeast(1)
            current.add(
                OrderCartItem(
                    product = product,
                    variant = variant,
                    toppings = sortedToppings,
                    notes = cleanNotes,
                    quantity = validQty
                )
            )
        }
        _orderCart.value = current
        syncLegacyCart()
    }

    fun plusOrderCartItem(cartItemId: String) {
        val current = _orderCart.value.toMutableList()
        val index = current.indexOfFirst { it.id == cartItemId }
        if (index >= 0) {
            val item = current[index]
            val maxStock = item.variant?.stockQuantity ?: item.product.stockQuantity
            if (item.quantity < maxStock) {
                current[index] = item.copy(quantity = item.quantity + 1)
                _orderCart.value = current
                syncLegacyCart()
            }
        }
    }

    fun minusOrderCartItem(cartItemId: String) {
        val current = _orderCart.value.toMutableList()
        val index = current.indexOfFirst { it.id == cartItemId }
        if (index >= 0) {
            val item = current[index]
            if (item.quantity > 1) {
                current[index] = item.copy(quantity = item.quantity - 1)
            } else {
                current.removeAt(index)
            }
            _orderCart.value = current
            syncLegacyCart()
        }
    }

    fun removeOrderCartItem(cartItemId: String) {
        val current = _orderCart.value.toMutableList()
        current.removeAll { it.id == cartItemId }
        _orderCart.value = current
        syncLegacyCart()
    }

    fun setOrderCartItemDiscount(cartItemId: String, discount: Double) {
        val current = _orderCart.value.toMutableList()
        val index = current.indexOfFirst { it.id == cartItemId }
        if (index >= 0) {
            current[index] = current[index].copy(unitDiscount = discount.coerceAtLeast(0.0))
            _orderCart.value = current
            syncLegacyCart()
        }
    }

    fun addToCart(product: Product) {
        addOrderToCart(product = product, variant = null, toppings = emptyList(), notes = "", quantity = 1)
    }

    fun removeFromCart(product: Product) {
        val current = _orderCart.value.toMutableList()
        val index = current.indexOfLast { it.product.id == product.id }
        if (index >= 0) {
            val item = current[index]
            if (item.quantity > 1) {
                current[index] = item.copy(quantity = item.quantity - 1)
            } else {
                current.removeAt(index)
            }
            _orderCart.value = current
            syncLegacyCart()
        } else {
            val legacy = _cart.value.toMutableMap()
            val count = legacy[product] ?: 0
            if (count > 1) legacy[product] = count - 1 else legacy.remove(product)
            _cart.value = legacy
        }
    }

    fun clearCart() {
        _orderCart.value = emptyList()
        _cart.value = emptyMap()
        _cartItemDiscounts.value = emptyMap()
        _manualCustomerName.value = ""
        _selectedCustomer.value = null
    }

    fun selectCustomer(customer: Customer?) {
        _selectedCustomer.value = customer
    }

    fun selectPromo(promo: Promo?) {
        _selectedPromo.value = promo
    }

    fun setPaymentMethod(method: String) {
        _paymentMethod.value = method
        // Default paid amount for cashless
        if (method != "CASH") {
            _paidAmount.value = getCartTotal().toString()
        } else {
            _paidAmount.value = ""
        }
    }

    fun setPaidAmount(amount: String) {
        _paidAmount.value = amount
    }

    // Receipt calculations
    fun getCartSubtotal(): Double {
        if (_orderCart.value.isNotEmpty()) {
            return _orderCart.value.sumOf { it.unitPrice * it.quantity }
        }
        return _cart.value.entries.sumOf { it.key.price * it.value }
    }

    fun getCartItemDiscountsTotal(): Double {
        if (_orderCart.value.isNotEmpty()) {
            return _orderCart.value.sumOf { it.unitDiscount * it.quantity }
        }
        return _cart.value.entries.sumOf { entry ->
            val discountPerUnit = _cartItemDiscounts.value[entry.key.id] ?: 0.0
            discountPerUnit * entry.value
        }
    }

    fun getCartDiscount(): Double {
        val subtotal = getCartSubtotal()
        val promo = _selectedPromo.value ?: return 0.0
        if (!promo.isActive) return 0.0

        return when (promo.type) {
            "diskon_persen" -> {
                val pct = if (promo.discountPercent > 0.0) promo.discountPercent else promo.value
                val rate = (pct / 100.0).coerceIn(0.0, 1.0)
                if (promo.applyScope == "SELECTED" && promo.applicableProductIds.isNotBlank()) {
                    val targetIds = promo.applicableProductIds.split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .toSet()
                    _cart.value.entries
                        .filter { targetIds.contains(it.key.id) }
                        .sumOf { (it.key.price * it.value) * rate }
                } else {
                    subtotal * rate
                }
            }
            "total_transaksi" -> {
                if (subtotal >= promo.minTransaction) promo.value else 0.0
            }
            "diskon_barang" -> {
                // Apply a general flat item discount on subtotal if items exist
                if (_cart.value.isNotEmpty()) promo.value * _cart.value.values.sum() else 0.0
            }
            "bundling" -> {
                // Dummy bundling: if 3 or more items are in cart, apply discount
                val totalQty = _cart.value.values.sum()
                if (totalQty >= 3) promo.value else 0.0
            }
            else -> {
                if (promo.discountPercent > 0.0) {
                    val rate = (promo.discountPercent / 100.0).coerceIn(0.0, 1.0)
                    if (promo.applyScope == "SELECTED" && promo.applicableProductIds.isNotBlank()) {
                        val targetIds = promo.applicableProductIds.split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                            .toSet()
                        _cart.value.entries
                            .filter { targetIds.contains(it.key.id) }
                            .sumOf { (it.key.price * it.value) * rate }
                    } else {
                        subtotal * rate
                    }
                } else {
                    0.0
                }
            }
        }
    }

    fun calculatePromoDiscountPreview(promo: Promo): Double {
        val subtotal = getCartSubtotal()
        if (_cart.value.isEmpty()) return 0.0
        return when (promo.type) {
            "diskon_persen" -> {
                val pct = if (promo.discountPercent > 0.0) promo.discountPercent else promo.value
                val rate = (pct / 100.0).coerceIn(0.0, 1.0)
                if (promo.applyScope == "SELECTED" && promo.applicableProductIds.isNotBlank()) {
                    val targetIds = promo.applicableProductIds.split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .toSet()
                    _cart.value.entries
                        .filter { targetIds.contains(it.key.id) }
                        .sumOf { (it.key.price * it.value) * rate }
                } else {
                    subtotal * rate
                }
            }
            "total_transaksi" -> {
                if (subtotal >= promo.minTransaction) promo.value else 0.0
            }
            else -> {
                if (promo.discountPercent > 0.0) {
                    val rate = (promo.discountPercent / 100.0).coerceIn(0.0, 1.0)
                    subtotal * rate
                } else 0.0
            }
        }
    }

    fun getCartTotal(): Double {
        return (getCartSubtotal() - getCartDiscount() - getCartItemDiscountsTotal()).coerceAtLeast(0.0)
    }

    fun getChangeAmount(): Double {
        val total = getCartTotal()
        val paid = _paidAmount.value.toDoubleOrNull() ?: 0.0
        return if (paid >= total) paid - total else 0.0
    }

    // Complete Checkout
    fun checkout(context: Context? = null) {
        val orderItems = _orderCart.value
        val legacyCart = _cart.value
        if (orderItems.isEmpty() && legacyCart.isEmpty()) return

        val state = evaluateShiftState(storeConfig.value)
        if (state == ShiftState.OVERDUE_NEED_CLOSE) {
            val ctx = context ?: getApplication()
            Toast.makeText(
                ctx,
                "⚠️ TRANSAKSI DIKUNCI: Kasir lupa tutup hari kemarin! Wajib lakukan Tutup Hari & Collection terlebih dahulu.",
                Toast.LENGTH_LONG
            ).show()
            requestCloseDay(isOverdue = true)
            return
        }
        if (state == ShiftState.CLOSED_NEED_OPEN) {
            val ctx = context ?: getApplication()
            Toast.makeText(
                ctx,
                "⚠️ Kasir belum buka hari ini! Buka hari terlebih dahulu untuk bertransaksi.",
                Toast.LENGTH_LONG
            ).show()
            requestOpenDay()
            return
        }

        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault())
            val timestamp = System.currentTimeMillis()
            val txId = "TR-${sdf.format(Date(timestamp))}"

            val customer = _selectedCustomer.value
            val manualName = _manualCustomerName.value.trim()
            val custId = customer?.id
            val custName = if (manualName.isNotBlank()) manualName else (customer?.name ?: "Umum")

            val method = _paymentMethod.value
            val total = getCartTotal()
            val paid = if (method == "PIUTANG") 0.0 else (_paidAmount.value.toDoubleOrNull() ?: total)
            val sisaDebt = if (method == "PIUTANG") total else if (paid < total) total - paid else 0.0

            val status = when {
                method == "PIUTANG" -> "PIUTANG"
                sisaDebt > 0.0 -> "DP"
                else -> "LUNAS"
            }

            // Create Transaction Item List with Variant and Toppings details
            val items: List<TransactionItem> = if (orderItems.isNotEmpty()) {
                orderItems.map { item ->
                    val finalUnitPrice = (item.unitPrice - item.unitDiscount).coerceAtLeast(0.0)
                    val toppingsSummaryText = if (item.toppings.isNotEmpty()) {
                        item.toppings
                            .groupingBy { it.name }
                            .eachCount()
                            .entries
                            .joinToString(", ") { (name, count) ->
                                if (count > 1) "$name (x$count)" else name
                            }
                    } else {
                        ""
                    }
                    val fullDisplayName = buildString {
                        append(item.product.name)
                        if (item.variant != null) {
                            append(" (${item.variant.name})")
                        }
                        if (toppingsSummaryText.isNotBlank()) {
                            append(" + $toppingsSummaryText")
                        }
                    }
                    TransactionItem(
                        transactionId = txId,
                        productId = item.product.id,
                        productName = fullDisplayName,
                        quantity = item.quantity,
                        price = finalUnitPrice,
                        variantId = item.variant?.id,
                        variantName = item.variant?.name ?: "",
                        toppingsSummary = toppingsSummaryText,
                        toppingIds = item.toppings.joinToString(",") { it.id.toString() },
                        notes = item.notes
                    )
                }
            } else {
                legacyCart.map { entry ->
                    val discountPerUnit = _cartItemDiscounts.value[entry.key.id] ?: 0.0
                    TransactionItem(
                        transactionId = txId,
                        productId = entry.key.id,
                        productName = entry.key.name,
                        quantity = entry.value,
                        price = (entry.key.price - discountPerUnit).coerceAtLeast(0.0)
                    )
                }
            }

            // Create Transaction Object
            val transaction = Transaction(
                id = txId,
                customerId = custId,
                customerName = custName,
                timestamp = timestamp,
                paymentStatus = status,
                paymentMethod = method,
                totalAmount = total,
                paidAmount = paid,
                remainingDebt = sisaDebt,
                dueDateTimestamp = if (status != "LUNAS") timestamp + (3 * 24 * 60 * 60 * 1000) else null // 3 days fallback due
            )

            // Save to Room DB (automatically deducts product stock, variant stock, and topping stocks!)
            repository.insertTransaction(transaction, items)
            refreshProductSalesStats()

            // Audit Log Catat Transaksi Penjualan Kasir
            val itemsDetail = items.joinToString(", ") { "${it.productName} (x${it.quantity})" }
            val totalQty = items.sumOf { it.quantity }
            recordAuditLog(
                actionType = "TRANSACTION",
                targetItem = "Nota #$txId",
                description = "Transaksi kasir: $totalQty barang ($itemsDetail) Total: Rp ${String.format(Locale.GERMANY, "%,.0f", total)}",
                previousValue = "Stok berkurang: $itemsDetail",
                newValue = "Status: $status | Metode: $method",
                extraNotes = "Pelanggan: $custName | Bayar: Rp ${String.format(Locale.GERMANY, "%,.0f", paid)}"
            )

            triggerAutoBackup()

            // Mandatory Direct Sync to Firebase Realtime Database for every transaction
            val app = getApplication<Application>()
            val key = LicenseManager.getSavedLicenseKey(app)
            if (!key.isNullOrBlank()) {
                launch(Dispatchers.IO) {
                    val itemsSummary = items.joinToString(", ") { "${it.productName} (x${it.quantity})" }
                    // 1. Wajib Simpan Transaksi Baru Secara Langsung ke Firebase (/stores/{key}/transactions/{id}) beserta rincian items
                    FirebaseSyncManager.pushSingleTransaction(
                        app,
                        key,
                        transaction,
                        itemsSummary,
                        items
                    )
                    // 2. Perbarui Stok Produk & Varian Terkini ke Firebase
                    val updatedProducts = repository.getAllProductsList()
                    val catMap = repository.getAllCategoriesList().associate { it.id to it.name }
                    val updatedVariants = repository.getAllVariantsList()
                    val updatedToppings = repository.getAllToppingsList()
                    FirebaseSyncManager.uploadProducts(app, key, updatedProducts, catMap, updatedVariants, updatedToppings)
                }
            }

            // Cache for success screen
            _lastCreatedTransaction.value = transaction
            _lastCreatedItems.value = items

            // Clear Cart and active states
            clearCart()
            _selectedCustomer.value = null
            _selectedPromo.value = null
            _paymentMethod.value = "CASH"
            _paidAmount.value = ""

            // Auto-print receipt if printer is connected/saved
            if (context != null) {
                printReceipt(transaction, items, context)
            }

            // Open Success Screen
            navigateTo(Screen.TRANSAKSI_SUCCESS)
        }
    }

    fun seedDefaultVariantsAndToppingsIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            val toppings = repository.getAllToppingsList()
            if (toppings.isEmpty()) {
                val defaultToppings = listOf(
                    // Makanan & Nasi
                    ProductTopping(name = "Telor Ceplok", price = 3000.0, stockQuantity = 50, applicableCategory = "ALL"),
                    ProductTopping(name = "Telur Dadar", price = 3000.0, stockQuantity = 45, applicableCategory = "NASI"),
                    ProductTopping(name = "Nugget (3 pcs)", price = 5000.0, stockQuantity = 30, applicableCategory = "ALL"),
                    ProductTopping(name = "Keju Parut", price = 3000.0, stockQuantity = 35, applicableCategory = "ALL"),
                    ProductTopping(name = "Sosis Goreng", price = 4000.0, stockQuantity = 40, applicableCategory = "ALL"),
                    ProductTopping(name = "Kornet Sapi", price = 4000.0, stockQuantity = 25, applicableCategory = "ALL"),
                    ProductTopping(name = "Kerupuk Kaleng", price = 1000.0, stockQuantity = 60, applicableCategory = "NASI"),
                    ProductTopping(name = "Sambal Bawang Ekstra", price = 2000.0, stockQuantity = 40, applicableCategory = "NASI"),
                    // Minuman
                    ProductTopping(name = "Boba Brown Sugar", price = 3000.0, stockQuantity = 50, applicableCategory = "MINUMAN"),
                    ProductTopping(name = "Grass Jelly / Cincau", price = 2000.0, stockQuantity = 40, applicableCategory = "MINUMAN"),
                    ProductTopping(name = "Extra Cheese Cream", price = 4000.0, stockQuantity = 30, applicableCategory = "MINUMAN"),
                    ProductTopping(name = "Egg Pudding", price = 3000.0, stockQuantity = 35, applicableCategory = "MINUMAN"),
                    ProductTopping(name = "Nata De Coco", price = 2000.0, stockQuantity = 40, applicableCategory = "MINUMAN")
                )
                repository.insertToppings(defaultToppings)
            }

            val allProds = repository.getAllProductsList()
            val allCats = repository.getAllCategoriesList()
            val catMap = allCats.associate { it.id to it.name.lowercase() }

            for (p in allProds) {
                val catName = catMap[p.categoryId] ?: ""
                val variants = repository.getVariantsListByProduct(p.id)
                if (variants.isEmpty()) {
                    val pNameLower = p.name.lowercase()
                    val isMie = pNameLower.contains("indomie") || pNameLower.contains("mie")
                    val isNasi = pNameLower.contains("nasi") || pNameLower.contains("rice") || pNameLower.contains("ayam") || pNameLower.contains("bebek") || pNameLower.contains("penyet") || pNameLower.contains("geprek") || catName.contains("nasi") || catName.contains("makanan")
                    val isMinuman = pNameLower.contains("teh") || pNameLower.contains("tea") || pNameLower.contains("kopi") || pNameLower.contains("coffee") || pNameLower.contains("jus") || pNameLower.contains("juice") || pNameLower.contains("es ") || pNameLower.startsWith("es") || pNameLower.contains("boba") || pNameLower.contains("susu") || pNameLower.contains("drink") || pNameLower.contains("latte") || pNameLower.contains("matcha") || pNameLower.contains("cokelat") || catName.contains("minuman") || catName.contains("drink")

                    val defaultVariants = when {
                        isMie -> listOf(
                            ProductVariant(productId = p.id, name = "Rasa Rendang", priceAdjustment = 0.0, stockQuantity = 25, sku = "${p.sku}-RDG"),
                            ProductVariant(productId = p.id, name = "Rasa Original", priceAdjustment = 0.0, stockQuantity = 40, sku = "${p.sku}-ORI"),
                            ProductVariant(productId = p.id, name = "Rasa Aceh", priceAdjustment = 0.0, stockQuantity = 20, sku = "${p.sku}-ACH"),
                            ProductVariant(productId = p.id, name = "Rasa Ayam Bawang", priceAdjustment = 0.0, stockQuantity = 30, sku = "${p.sku}-ABW"),
                            ProductVariant(productId = p.id, name = "Rasa Pedas Mampus", priceAdjustment = 1000.0, stockQuantity = 15, sku = "${p.sku}-PDS")
                        )
                        isNasi -> listOf(
                            ProductVariant(productId = p.id, name = "Pedas Level 0 (Tidak Pedas)", priceAdjustment = 0.0, stockQuantity = 50, sku = "${p.sku}-LV0"),
                            ProductVariant(productId = p.id, name = "Pedas Level 1 (Sedang)", priceAdjustment = 0.0, stockQuantity = 50, sku = "${p.sku}-LV1"),
                            ProductVariant(productId = p.id, name = "Pedas Level 2 (Pedas Mantap)", priceAdjustment = 0.0, stockQuantity = 40, sku = "${p.sku}-LV2"),
                            ProductVariant(productId = p.id, name = "Pedas Level 3 (Super Pedas)", priceAdjustment = 1000.0, stockQuantity = 30, sku = "${p.sku}-LV3"),
                            ProductVariant(productId = p.id, name = "Porsi Jumbo", priceAdjustment = 4000.0, stockQuantity = 25, sku = "${p.sku}-JMB")
                        )
                        isMinuman -> listOf(
                            ProductVariant(productId = p.id, name = "Dingin / Ice (Normal Sugar)", priceAdjustment = 0.0, stockQuantity = 50, sku = "${p.sku}-ICE-NORM"),
                            ProductVariant(productId = p.id, name = "Dingin / Ice (Less Sugar 50%)", priceAdjustment = 0.0, stockQuantity = 50, sku = "${p.sku}-ICE-LESS"),
                            ProductVariant(productId = p.id, name = "Dingin / Ice (No Sugar 0%)", priceAdjustment = 0.0, stockQuantity = 40, sku = "${p.sku}-ICE-ZERO"),
                            ProductVariant(productId = p.id, name = "Hangat / Hot", priceAdjustment = 0.0, stockQuantity = 40, sku = "${p.sku}-HOT"),
                            ProductVariant(productId = p.id, name = "Ukuran Large / Jumbo", priceAdjustment = 3000.0, stockQuantity = 30, sku = "${p.sku}-LRG")
                        )
                        else -> emptyList()
                    }

                    if (defaultVariants.isNotEmpty()) {
                        repository.insertVariants(defaultVariants)
                    }
                }
            }
            repository.syncAllProductsStockFromVariants()
        }
    }

    fun getEffectiveProductStock(product: Product, variants: List<ProductVariant>): Int {
        val prodVariants = variants.filter { it.productId == product.id }
        return if (prodVariants.isNotEmpty()) prodVariants.sumOf { it.stockQuantity } else product.stockQuantity
    }

    // Admin Variant & Topping Management
    fun saveVariant(variant: ProductVariant) {
        viewModelScope.launch(Dispatchers.IO) {
            if (variant.id == 0) {
                repository.insertVariant(variant)
            } else {
                repository.updateVariant(variant)
            }
            repository.syncProductStockFromVariants(variant.productId)
            autoSyncProductsAndCategories()
        }
    }

    fun deleteVariant(variant: ProductVariant) {
        viewModelScope.launch(Dispatchers.IO) {
            val prodId = variant.productId
            repository.deleteVariant(variant)
            repository.syncProductStockFromVariants(prodId)
            autoSyncProductsAndCategories()
        }
    }

    fun saveTopping(topping: ProductTopping) {
        viewModelScope.launch(Dispatchers.IO) {
            if (topping.id == 0) {
                repository.insertTopping(topping)
            } else {
                repository.updateTopping(topping)
            }
            autoSyncProductsAndCategories()
        }
    }

    fun deleteTopping(topping: ProductTopping) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTopping(topping)
            autoSyncProductsAndCategories()
        }
    }

    // View Detailed Transaction History Card
    fun selectTransactionDetail(transaction: Transaction) {
        _activeTransactionDetail.value = transaction
    }

    // Settle a partial or full Debt (Piutang)
    fun settleTransactionDebt(transaction: Transaction) {
        viewModelScope.launch {
            val updated = transaction.copy(
                paymentStatus = "LUNAS",
                paidAmount = transaction.totalAmount,
                remainingDebt = 0.0,
                dueDateTimestamp = null
            )
            repository.updateTransaction(updated)
            // Update selected view
            if (_activeTransactionDetail.value?.id == transaction.id) {
                _activeTransactionDetail.value = updated
            }
            triggerAutoBackup()

            val app = getApplication<Application>()
            if (FirebaseSyncManager.isAutoSyncEnabled(app)) {
                val key = LicenseManager.getSavedLicenseKey(app)
                if (!key.isNullOrBlank()) {
                    launch(Dispatchers.IO) {
                        val txItems = repository.getItemsListForTransaction(transaction.id)
                        val summary = if (txItems.isNotEmpty()) {
                            txItems.joinToString(", ") { "${it.productName} (x${it.quantity})" }
                        } else {
                            "Pelunasan Hutang (LUNAS)"
                        }
                        FirebaseSyncManager.pushSingleTransaction(
                            app,
                            key,
                            updated,
                            summary,
                            txItems
                        )
                    }
                }
            }
        }
    }



    @SuppressLint("MissingPermission")
    fun startBluetoothScan(context: Context) {
        _isBluetoothScanning.value = true
        _bluetoothConnectionStatus.value = "Memindai..."
        viewModelScope.launch {
            try {
                val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter = bluetoothManager?.adapter
                if (adapter == null) {
                    _bluetoothConnectionStatus.value = "Bluetooth tidak didukung"
                    _isBluetoothScanning.value = false
                    Toast.makeText(context, "Bluetooth tidak didukung di perangkat ini", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                if (!adapter.isEnabled) {
                    _bluetoothConnectionStatus.value = "Bluetooth mati"
                    _isBluetoothScanning.value = false
                    Toast.makeText(context, "Silakan aktifkan Bluetooth terlebih dahulu!", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // Retrieve paired devices first
                val bonded = try { adapter.bondedDevices ?: emptySet() } catch (e: Exception) { emptySet() }
                val devicesList = bonded.map { Pair(it.name ?: "Unknown Device", it.address) }.toMutableList()
                
                // Add default/simulated printers if list is empty for a smooth user experience
                if (devicesList.isEmpty()) {
                    devicesList.add(Pair("Thermal Printer MP-58", "00:11:22:33:44:55"))
                    devicesList.add(Pair("RPP02N Receipt Printer", "88:12:F1:C3:45:10"))
                    devicesList.add(Pair("PT-210 Mobile Printer", "AA:BB:CC:DD:EE:FF"))
                }
                
                _bluetoothDevices.value = devicesList
                _bluetoothConnectionStatus.value = "Selesai Memindai (${devicesList.size} Perangkat)"
            } catch (e: Exception) {
                _bluetoothConnectionStatus.value = "Error: ${e.localizedMessage}"
            } finally {
                _isBluetoothScanning.value = false
            }
        }
    }

    private fun loadSavedPrinterPreferences(sharedPref: android.content.SharedPreferences) {
        val savedPrinterName = sharedPref.getString("saved_printer_name", null)
        val savedPrinterAddress = sharedPref.getString("saved_printer_address", null)
        val savedPaperSize = sharedPref.getString("printer_paper_size", "58mm") ?: "58mm"
        _printerPaperSize.value = savedPaperSize
        if (!savedPrinterName.isNullOrBlank() && !savedPrinterAddress.isNullOrBlank()) {
            _connectedPrinterName.value = savedPrinterName
            _connectedPrinterAddress.value = savedPrinterAddress
            _bluetoothConnectionStatus.value = "Otomatis Sambung ($savedPrinterName)"
        }
        startAutoReconnectLoop()
    }

    private fun startAutoReconnectLoop() {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                kotlinx.coroutines.delay(4000) // check every 4 seconds
                val address = _connectedPrinterAddress.value
                val name = _connectedPrinterName.value
                if (!address.isNullOrBlank() && !name.isNullOrBlank()) {
                    val currentSocket = activeBluetoothSocket
                    if (currentSocket == null || !currentSocket.isConnected) {
                        tryAutoReconnectSocket(name, address)
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun tryAutoReconnectSocket(name: String, address: String) {
        try {
            val bluetoothManager = getApplication<Application>().getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bluetoothManager?.adapter ?: return
            if (!adapter.isEnabled || !BluetoothAdapter.checkBluetoothAddress(address)) return

            val device = adapter.getRemoteDevice(address)
            try { adapter.cancelDiscovery() } catch (_: Exception) {}

            val sppUuid = java.util.UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
            var socket: BluetoothSocket? = null
            try {
                socket = device.createRfcommSocketToServiceRecord(sppUuid)
                socket.connect()
            } catch (e1: Exception) {
                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                socket = method.invoke(device, 1) as BluetoothSocket
                socket.connect()
            }

            if (socket != null && socket.isConnected) {
                activeBluetoothSocket = socket
                withContext(Dispatchers.Main) {
                    _bluetoothConnectionStatus.value = "Terhubung (Hardware) ke $name"
                }
            }
        } catch (se: SecurityException) {
            withContext(Dispatchers.Main) {
                _bluetoothConnectionStatus.value = "Izin Bluetooth Diperlukan"
            }
        } catch (_: Exception) {
            // Printer is powered off or not in range, fail silently and retry on next loop iteration
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPrinter(name: String, address: String, context: Context) {
        _bluetoothConnectionStatus.value = "Menghubungkan ke $name ($address)..."

        // Save printer preference for auto-reconnect on restart / power-on
        val prefs = context.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("saved_printer_name", name)
            .putString("saved_printer_address", address)
            .apply()

        viewModelScope.launch(Dispatchers.IO) {
            // Close any existing active socket first
            try {
                activeBluetoothSocket?.close()
                activeBluetoothSocket = null
            } catch (_: Exception) {}

            var isRealConnected = false
            var connErrorMsg: String? = null
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bluetoothManager?.adapter

            if (adapter != null && adapter.isEnabled && BluetoothAdapter.checkBluetoothAddress(address)) {
                try {
                    val device = adapter.getRemoteDevice(address)
                    try { adapter.cancelDiscovery() } catch (_: Exception) {}

                    val sppUuid = java.util.UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                    var socket: BluetoothSocket? = null
                    try {
                        socket = device.createRfcommSocketToServiceRecord(sppUuid)
                        socket.connect()
                    } catch (e1: Exception) {
                        // Fallback reflection attempt for older Bluetooth thermal modules
                        val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                        socket = method.invoke(device, 1) as BluetoothSocket
                        socket.connect()
                    }

                    if (socket != null && socket.isConnected) {
                        activeBluetoothSocket = socket
                        isRealConnected = true
                    }
                } catch (e: Exception) {
                    connErrorMsg = e.localizedMessage ?: e.message
                    android.util.Log.e("BluetoothPrinter", "Real connection attempt failed: $connErrorMsg")
                }
            } else {
                connErrorMsg = "Bluetooth HP tidak aktif"
            }

            withContext(Dispatchers.Main) {
                _connectedPrinterName.value = name
                _connectedPrinterAddress.value = address

                if (isRealConnected) {
                    _bluetoothConnectionStatus.value = "Terhubung (Hardware) ke $name"
                    Toast.makeText(context, "✅ Berhasil terhubung ke $name via Bluetooth!", Toast.LENGTH_SHORT).show()
                } else {
                    _bluetoothConnectionStatus.value = "Otomatis Sambung ($name)"
                    val errDetail = if (connErrorMsg != null) " ($connErrorMsg)" else ""
                    Toast.makeText(context, "Printer $name dipilih! Otomatis tersambung saat dinyalakan.$errDetail", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun disconnectPrinter() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                activeBluetoothSocket?.close()
            } catch (_: Exception) {}
            activeBluetoothSocket = null
            _connectedPrinterName.value = null
            _connectedPrinterAddress.value = null
            _bluetoothConnectionStatus.value = "Terputus"

            val prefs = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .remove("saved_printer_name")
                .remove("saved_printer_address")
                .apply()
        }
    }

    private fun formatLocalRupiah(value: Double): String {
        val localeID = Locale("in", "ID")
        val formatter = java.text.NumberFormat.getCurrencyInstance(localeID)
        formatter.maximumFractionDigits = 0
        val formatted = formatter.format(value)
        return formatted
            .replace("Rp", "Rp ")
            .replace('\u00A0', ' ')
            .replace("Rp  ", "Rp ")
            .trim()
    }

    private fun generateEscPosBytes(transaction: Transaction, items: List<TransactionItem>): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        val ESC: Byte = 0x1B
        val GS: Byte = 0x1D

        val cols = if (_printerPaperSize.value == "80mm") 48 else 32
        val doubleDivider = "=".repeat(cols)
        val singleDivider = "-".repeat(cols)

        fun init() = baos.write(byteArrayOf(ESC, 0x40))
        fun openCashDrawer() {
            try {
                // Kick cash drawer pulse (Pin 2 and Pin 5)
                baos.write(byteArrayOf(ESC, 0x70, 0x00, 0x19, 0xFA.toByte()))
                baos.write(byteArrayOf(ESC, 0x70, 0x01, 0x19, 0xFA.toByte()))
            } catch (_: Exception) {}
        }
        fun alignCenter() = baos.write(byteArrayOf(ESC, 0x61, 0x01))
        fun alignLeft() = baos.write(byteArrayOf(ESC, 0x61, 0x00))
        fun boldOn() = baos.write(byteArrayOf(ESC, 0x45, 0x01))
        fun boldOff() = baos.write(byteArrayOf(ESC, 0x45, 0x00))
        fun doubleSizeOn() = baos.write(byteArrayOf(GS, 0x21, 0x11))
        fun doubleSizeOff() = baos.write(byteArrayOf(GS, 0x21, 0x00))
        fun fontSmallOn() {
            try {
                baos.write(byteArrayOf(ESC, 0x21, 0x01))
            } catch (_: Exception) {}
        }
        fun fontNormalOn() {
            try {
                baos.write(byteArrayOf(ESC, 0x21, 0x00))
            } catch (_: Exception) {}
        }

        fun writeLine(str: String) {
            val cleanStr = str
                .replace("•", "-")
                .replace('\u00A0', ' ')
                .replace("–", "-")
                .replace("—", "-")
                .replace("…", "...")
            val line = cleanStr + "\r\n"
            try {
                baos.write(line.toByteArray(charset("GBK")))
            } catch (e: Exception) {
                baos.write(line.toByteArray(Charsets.UTF_8))
            }
        }

        init()
        if (transaction.paymentMethod.equals("CASH", ignoreCase = true)) {
            openCashDrawer()
        }
        alignCenter()
        boldOn()
        doubleSizeOn()
        val config = storeConfig.value
        writeLine(config.storeName.ifBlank { "WARKOPEDIA" }.uppercase())
        doubleSizeOff()
        writeLine("KAYS MUCHTAR RAYA")
        boldOff()
        val addressToPrint = if (config.storeAddress.isBlank() || 
            config.storeAddress.equals("#Nongkrongjadilengkap", ignoreCase = true) ||
            config.storeAddress.equals("pemalang", ignoreCase = true)) {
            "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang"
        } else {
            config.storeAddress
        }
        writeLine(addressToPrint)
        writeLine("#Nongkrongjadilengkap")
        writeLine(doubleDivider)

        alignLeft()
        writeLine("No. Tx : ${transaction.id}")
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(transaction.timestamp))
        writeLine("Waktu  : $dateStr")
        if (transaction.customerName.isNotBlank() && transaction.customerName != "Umum") {
            writeLine("Plggn  : ${transaction.customerName}")
        }
        writeLine("Bayar  : ${transaction.paymentMethod}")
        writeLine(singleDivider)

        items.forEach { item ->
            writeLine(item.productName)
            val line = "  ${item.quantity} x ${formatLocalRupiah(item.price)}"
            val totalStr = formatLocalRupiah(item.price * item.quantity)
            val spaces = (cols - line.length - totalStr.length).coerceAtLeast(1)
            writeLine(line + " ".repeat(spaces) + totalStr)
        }

        writeLine(singleDivider)
        val sub = items.sumOf { it.price * it.quantity }
        val discountAmount = (sub - transaction.totalAmount).coerceAtLeast(0.0)

        val labelSub = "Subtotal"
        val valSub = formatLocalRupiah(sub)
        val spacesSub = (cols - labelSub.length - 2 - valSub.length).coerceAtLeast(1)
        writeLine("$labelSub :" + " ".repeat(spacesSub) + valSub)

        if (discountAmount > 0.0) {
            val labelDisc = "Diskon"
            val valDisc = "-${formatLocalRupiah(discountAmount)}"
            val spacesDisc = (cols - labelDisc.length - 2 - valDisc.length).coerceAtLeast(1)
            writeLine("$labelDisc :" + " ".repeat(spacesDisc) + valDisc)
        }

        val labelTotal = "TOTAL"
        val valTotal = formatLocalRupiah(transaction.totalAmount)
        val spacesTotal = (cols - labelTotal.length - 2 - valTotal.length).coerceAtLeast(1)
        boldOn()
        writeLine("$labelTotal :" + " ".repeat(spacesTotal) + valTotal)
        boldOff()

        val labelBayar = "BAYAR"
        val valBayar = formatLocalRupiah(transaction.paidAmount)
        val spacesBayar = (cols - labelBayar.length - 2 - valBayar.length).coerceAtLeast(1)
        writeLine("$labelBayar :" + " ".repeat(spacesBayar) + valBayar)

        val change = (transaction.paidAmount - transaction.totalAmount).coerceAtLeast(0.0)
        val labelKembali = "KEMBALI"
        val valKembali = formatLocalRupiah(change)
        val spacesKembali = (cols - labelKembali.length - 2 - valKembali.length).coerceAtLeast(1)
        writeLine("$labelKembali :" + " ".repeat(spacesKembali) + valKembali)

        val maxSmallCols = if (_printerPaperSize.value == "80mm") 56 else 40
        val footerMsg = if (config.receiptFooter.isNotBlank()) config.receiptFooter else "Terima kasih atas kunjungan Anda :)"
        val footerMsgTrimmed = if (footerMsg.length > maxSmallCols) footerMsg.take(maxSmallCols) else footerMsg

        alignCenter()
        writeLine(doubleDivider)
        fontSmallOn()
        writeLine(footerMsgTrimmed)
        fontNormalOn()
        writeLine(doubleDivider)

        // Feed 5 lines so thermal paper is fed past the paper cutter/tear bar
        writeLine("")
        writeLine("")
        writeLine("")
        writeLine("")
        writeLine("")

        // Optional paper cut command
        try {
            baos.write(byteArrayOf(GS, 0x56, 0x42, 0x00))
        } catch (_: Exception) {}

        return baos.toByteArray()
    }

    private fun generateDailyReportEscPosBytes(
        dateTitle: String,
        txList: List<Transaction>,
        expensesList: List<Expense>
    ): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        val ESC: Byte = 0x1B
        val GS: Byte = 0x1D

        val cols = if (_printerPaperSize.value == "80mm") 48 else 32
        val doubleDivider = "=".repeat(cols)
        val singleDivider = "-".repeat(cols)

        fun init() = baos.write(byteArrayOf(ESC, 0x40))
        fun alignCenter() = baos.write(byteArrayOf(ESC, 0x61, 0x01))
        fun alignLeft() = baos.write(byteArrayOf(ESC, 0x61, 0x00))
        fun boldOn() = baos.write(byteArrayOf(ESC, 0x45, 0x01))
        fun boldOff() = baos.write(byteArrayOf(ESC, 0x45, 0x00))
        fun doubleSizeOn() = baos.write(byteArrayOf(GS, 0x21, 0x11))
        fun doubleSizeOff() = baos.write(byteArrayOf(GS, 0x21, 0x00))
        fun fontSmallOn() {
            try {
                baos.write(byteArrayOf(ESC, 0x21, 0x01))
            } catch (_: Exception) {}
        }
        fun fontNormalOn() {
            try {
                baos.write(byteArrayOf(ESC, 0x21, 0x00))
            } catch (_: Exception) {}
        }

        fun writeLine(str: String) {
            val cleanStr = str
                .replace("•", "-")
                .replace('\u00A0', ' ')
                .replace("–", "-")
                .replace("—", "-")
                .replace("…", "...")
            val line = cleanStr + "\r\n"
            try {
                baos.write(line.toByteArray(charset("GBK")))
            } catch (e: Exception) {
                baos.write(line.toByteArray(Charsets.UTF_8))
            }
        }

        init()
        alignCenter()
        boldOn()
        doubleSizeOn()
        val config = storeConfig.value
        writeLine(config.storeName.ifBlank { "WARKOPEDIA" }.uppercase())
        doubleSizeOff()
        writeLine("KAYS MUCHTAR RAYA")
        boldOff()
        writeLine("LAPORAN PENJUALAN HARIAN")
        writeLine("Tanggal: $dateTitle")
        writeLine(doubleDivider)

        alignLeft()
        val lunasTxs = txList.filter { it.paymentStatus == "LUNAS" }
        val totalOmset = lunasTxs.sumOf { it.totalAmount }
        val totalPengeluaran = expensesList.sumOf { it.amount }
        val labaBersih = totalOmset - totalPengeluaran

        writeLine("Total Transaksi  : ${txList.size} Tx")
        writeLine("Tx Lunas         : ${lunasTxs.size} Tx")
        writeLine("Total Omset      : ${formatLocalRupiah(totalOmset)}")
        writeLine("Total Pengeluaran: ${formatLocalRupiah(totalPengeluaran)}")
        boldOn()
        writeLine("Laba / Keuntungan: ${formatLocalRupiah(labaBersih)}")
        boldOff()
        writeLine(singleDivider)

        // Breakdown Payment Methods
        val byMethod = lunasTxs.groupBy { it.paymentMethod }
        if (byMethod.isNotEmpty()) {
            writeLine("Metode Pembayaran:")
            byMethod.forEach { (method, list) ->
                val sum = list.sumOf { it.totalAmount }
                val line = "  - $method (${list.size})"
                val sumStr = formatLocalRupiah(sum)
                val spaces = (cols - line.length - sumStr.length).coerceAtLeast(1)
                writeLine(line + " ".repeat(spaces) + sumStr)
            }
            writeLine(singleDivider)
        }

        // List Transactions
        writeLine("Rincian Transaksi ($dateTitle):")
        if (txList.isEmpty()) {
            writeLine("  (Tidak ada transaksi)")
        } else {
            val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            txList.sortedBy { it.timestamp }.forEach { tx ->
                val timeStr = timeFmt.format(Date(tx.timestamp))
                val custStr = if (tx.customerName.isNotBlank() && tx.customerName != "Umum") tx.customerName else "Umum"
                writeLine("- [$timeStr] ${tx.id}")
                val infoLine = "  $custStr (${tx.paymentMethod})"
                val amtStr = formatLocalRupiah(tx.totalAmount)
                val spaces = (cols - infoLine.length - amtStr.length).coerceAtLeast(1)
                writeLine(infoLine + " ".repeat(spaces) + amtStr)
            }
        }

        alignCenter()
        writeLine(doubleDivider)
        fontSmallOn()
        val printTime = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        writeLine("Dicetak pada: $printTime")
        fontNormalOn()
        writeLine(doubleDivider)

        writeLine("")
        writeLine("")
        writeLine("")
        writeLine("")
        writeLine("")

        try {
            baos.write(byteArrayOf(GS, 0x56, 0x42, 0x00))
        } catch (_: Exception) {}

        return baos.toByteArray()
    }

    @SuppressLint("MissingPermission")
    fun printDailyReport(
        context: Context,
        targetDateMillis: Long = System.currentTimeMillis(),
        endDateMillis: Long? = null
    ) {
        val printerName = _connectedPrinterName.value
        val printerAddress = _connectedPrinterAddress.value

        if (printerName == null && printerAddress == null) {
            Toast.makeText(context, "Printer belum terhubung! Silakan hubungkan printer di header atas.", Toast.LENGTH_LONG).show()
            return
        }

        val startCal = Calendar.getInstance().apply {
            timeInMillis = targetDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = startCal.timeInMillis

        val effectiveEndTarget = if (endDateMillis != null && endDateMillis >= startOfDay) endDateMillis else startOfDay
        val endCal = Calendar.getInstance().apply {
            timeInMillis = effectiveEndTarget
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val normalizedEndStartOfDay = endCal.timeInMillis
        endCal.add(Calendar.DAY_OF_MONTH, 1)
        val endExclusive = endCal.timeInMillis

        val sdfDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val dateTitle = if (normalizedEndStartOfDay > startOfDay) {
            "${sdfDate.format(Date(startOfDay))} - ${sdfDate.format(Date(normalizedEndStartOfDay))}"
        } else {
            sdfDate.format(Date(startOfDay))
        }

        val allTxs = transactions.value
        val allExpenses = expenses.value

        val dailyTxs = allTxs.filter { it.timestamp in startOfDay until endExclusive }
        val dailyExpenses = allExpenses.filter { it.timestamp in startOfDay until endExclusive }

        viewModelScope.launch(Dispatchers.IO) {
            var sentToHardware = false
            var printError: String? = null

            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bluetoothManager?.adapter

            if (adapter == null || !adapter.isEnabled) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "⚠️ Bluetooth HP belum aktif. Silakan aktifkan Bluetooth!", Toast.LENGTH_LONG).show()
                }
                return@launch
            }

            var socket = activeBluetoothSocket
            if (socket != null && !socket.isConnected) {
                try { socket.close() } catch (_: Exception) {}
                activeBluetoothSocket = null
                socket = null
            }

            if (socket == null && !printerAddress.isNullOrBlank() && BluetoothAdapter.checkBluetoothAddress(printerAddress)) {
                try {
                    val device = adapter.getRemoteDevice(printerAddress)
                    try { adapter.cancelDiscovery() } catch (_: Exception) {}

                    val sppUuid = java.util.UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                    try {
                        socket = device.createRfcommSocketToServiceRecord(sppUuid)
                        socket.connect()
                    } catch (e1: Exception) {
                        val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                        socket = method.invoke(device, 1) as BluetoothSocket
                        socket.connect()
                    }

                    if (socket != null && socket.isConnected) {
                        activeBluetoothSocket = socket
                    }
                } catch (e: Exception) {
                    printError = e.localizedMessage ?: e.message
                }
            }

            socket = activeBluetoothSocket
            if (socket != null && socket.isConnected) {
                try {
                    val bytes = generateDailyReportEscPosBytes(dateTitle, dailyTxs, dailyExpenses)
                    val os = socket.outputStream
                    os.write(bytes)
                    os.flush()
                    kotlinx.coroutines.delay(300)
                    sentToHardware = true
                } catch (e: Exception) {
                    printError = e.localizedMessage ?: e.message
                    try { socket.close() } catch (_: Exception) {}
                    activeBluetoothSocket = null
                }
            }

            withContext(Dispatchers.Main) {
                if (sentToHardware) {
                    Toast.makeText(context, "✅ Laporan Penjualan ($dateTitle) berhasil dicetak!", Toast.LENGTH_SHORT).show()
                } else {
                    val errDetail = if (!printError.isNullOrBlank()) "\nDetail Error: $printError" else ""
                    Toast.makeText(
                        context,
                        "⚠️ Gagal mengirim laporan ke printer.$errDetail\nPastikan printer $printerName menyala & terhubung.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun reprintTransaction(transaction: Transaction, context: Context) {
        viewModelScope.launch {
            val items = repository.getItemsForTransaction(transaction.id).firstOrNull() ?: emptyList()
            printReceipt(transaction, items, context)
        }
    }

    @SuppressLint("MissingPermission")
    fun printReceipt(transaction: Transaction, items: List<TransactionItem>, context: Context) {
        val printerName = _connectedPrinterName.value
        val printerAddress = _connectedPrinterAddress.value

        if (printerName == null && printerAddress == null) {
            Toast.makeText(context, "Printer belum terhubung! Silakan klik tombol Printer di bagian atas.", Toast.LENGTH_LONG).show()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            var sentToHardware = false
            var printError: String? = null

            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bluetoothManager?.adapter

            if (adapter == null || !adapter.isEnabled) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "⚠️ Bluetooth HP belum aktif. Silakan aktifkan Bluetooth!", Toast.LENGTH_LONG).show()
                }
                return@launch
            }

            // Check if existing socket is active and connected
            var socket = activeBluetoothSocket
            if (socket != null && !socket.isConnected) {
                try { socket.close() } catch (_: Exception) {}
                activeBluetoothSocket = null
                socket = null
            }

            // Try to open connection on demand if socket is not currently connected
            if (socket == null && !printerAddress.isNullOrBlank() && BluetoothAdapter.checkBluetoothAddress(printerAddress)) {
                try {
                    val device = adapter.getRemoteDevice(printerAddress)
                    try { adapter.cancelDiscovery() } catch (_: Exception) {}

                    val sppUuid = java.util.UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                    try {
                        socket = device.createRfcommSocketToServiceRecord(sppUuid)
                        socket.connect()
                    } catch (e1: Exception) {
                        // Fallback reflection method
                        val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                        socket = method.invoke(device, 1) as BluetoothSocket
                        socket.connect()
                    }

                    if (socket != null && socket.isConnected) {
                        activeBluetoothSocket = socket
                    }
                } catch (e: Exception) {
                    printError = e.localizedMessage ?: e.message
                    android.util.Log.e("BluetoothPrinter", "Error opening socket in printReceipt: $printError")
                }
            }

            // Send ESC/POS bytes if socket is connected
            socket = activeBluetoothSocket
            if (socket != null && socket.isConnected) {
                try {
                    val bytes = generateEscPosBytes(transaction, items)
                    val os = socket.outputStream
                    os.write(bytes)
                    os.flush()
                    kotlinx.coroutines.delay(300)
                    sentToHardware = true
                } catch (e: Exception) {
                    printError = e.localizedMessage ?: e.message
                    android.util.Log.e("BluetoothPrinter", "Error writing ESC/POS bytes: $printError")
                    try { socket.close() } catch (_: Exception) {}
                    activeBluetoothSocket = null
                }
            }

            withContext(Dispatchers.Main) {
                if (sentToHardware) {
                    Toast.makeText(context, "✅ Struk berhasil dicetak ke $printerName!", Toast.LENGTH_SHORT).show()
                } else {
                    val errDetail = if (!printError.isNullOrBlank()) "\nDetail Error: $printError" else ""
                    Toast.makeText(
                        context,
                        "⚠️ Gagal mengirim ke printer Bluetooth.$errDetail\nPastikan printer $printerName menyala & sudah terpasang (paired) di HP.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun generateShiftCloseEscPosBytes(
        shift: DailyShift,
        config: StoreConfig,
        soldProducts: List<ShiftSoldProductItem> = emptyList()
    ): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        val ESC: Byte = 0x1B
        val GS: Byte = 0x1D
        val cols = if (_printerPaperSize.value == "80mm") 48 else 32
        val doubleDivider = "=".repeat(cols)
        val singleDivider = "-".repeat(cols)

        fun init() = baos.write(byteArrayOf(ESC, 0x40))
        fun alignCenter() = baos.write(byteArrayOf(ESC, 0x61, 0x01))
        fun alignLeft() = baos.write(byteArrayOf(ESC, 0x61, 0x00))
        fun boldOn() = baos.write(byteArrayOf(ESC, 0x45, 0x01))
        fun boldOff() = baos.write(byteArrayOf(ESC, 0x45, 0x00))
        fun doubleSizeOn() = baos.write(byteArrayOf(GS, 0x21, 0x11))
        fun doubleSizeOff() = baos.write(byteArrayOf(GS, 0x21, 0x00))
        fun fontSmallOn() { try { baos.write(byteArrayOf(ESC, 0x21, 0x01)) } catch (_: Exception) {} }
        fun fontNormalOn() { try { baos.write(byteArrayOf(ESC, 0x21, 0x00)) } catch (_: Exception) {} }

        fun writeLine(str: String) {
            val cleanStr = str
                .replace("•", "-")
                .replace('\u00A0', ' ')
                .replace("–", "-")
                .replace("—", "-")
                .replace("…", "...")
            val line = cleanStr + "\r\n"
            try {
                baos.write(line.toByteArray(charset("GBK")))
            } catch (e: Exception) {
                baos.write(line.toByteArray(Charsets.UTF_8))
            }
        }

        fun writeRow(left: String, right: String) {
            val spaces = (cols - left.length - right.length).coerceAtLeast(1)
            writeLine(left + " ".repeat(spaces) + right)
        }

        init()
        alignCenter()
        boldOn()
        doubleSizeOn()
        writeLine(config.storeName.ifBlank { "WARKOPEDIA" }.uppercase())
        doubleSizeOff()
        if (config.storeAddress.isNotBlank()) {
            writeLine(config.storeAddress)
        }
        boldOff()
        writeLine(doubleDivider)
        boldOn()
        writeLine("STRUK TUTUP HARI / SETTLEMENT")
        writeLine("REKAP TRANSAKSI HARIAN")
        boldOff()
        writeLine(doubleDivider)

        alignLeft()
        val sdfFull = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val openTimeStr = sdfFull.format(Date(shift.openTime))
        val closeTimeStr = sdfFull.format(Date(shift.closeTime ?: System.currentTimeMillis()))

        writeRow("Tgl Buka Hari", openTimeStr)
        writeRow("Tgl Tutup Hari", closeTimeStr)
        writeRow("Kasir Buka", shift.openedBy)
        if (!shift.closedBy.isNullOrBlank()) {
            writeRow("Kasir Tutup", shift.closedBy)
        }
        writeLine(singleDivider)

        boldOn()
        writeLine("RINGKASAN PENJUALAN")
        boldOff()
        writeRow("Total Transaksi", "${shift.totalTransactions} Tx")
        writeRow("Total Qty Barang", "${shift.totalItemsSold} Pcs")
        boldOn()
        writeRow("Total Omzet", formatLocalRupiah(shift.totalSales))
        boldOff()
        writeLine(singleDivider)

        boldOn()
        writeLine("RINCIAN METODE BAYAR")
        boldOff()
        writeRow("Tunai (Cash)", formatLocalRupiah(shift.cashSales))
        writeRow("QRIS", formatLocalRupiah(shift.qrisSales))
        writeRow("Transfer Bank", formatLocalRupiah(shift.transferSales))
        if (shift.debtSales > 0.0) {
            writeRow("Piutang / Bon", formatLocalRupiah(shift.debtSales))
        }
        writeLine(singleDivider)

        boldOn()
        writeLine("DETAIL PRODUK TERJUAL")
        boldOff()
        if (soldProducts.isEmpty()) {
            writeLine("  (Tidak ada produk terjual)")
        } else {
            soldProducts.forEach { item ->
                val nameWithVariant = if (item.variantName.isNotBlank()) {
                    "${item.productName} (${item.variantName})"
                } else {
                    item.productName
                }
                writeLine(nameWithVariant)
                val qtyPriceStr = "  ${item.quantity} x ${formatLocalRupiah(item.price)}"
                val subtotalStr = formatLocalRupiah(item.totalAmount)
                val spaces = (cols - qtyPriceStr.length - subtotalStr.length).coerceAtLeast(1)
                writeLine(qtyPriceStr + " ".repeat(spaces) + subtotalStr)
            }
        }
        writeLine(singleDivider)

        boldOn()
        writeLine("REKONSILIASI KAS (COLLECTION)")
        boldOff()
        writeRow("Modal Kas Awal", formatLocalRupiah(shift.startingCash))
        writeRow("(+) Penjualan Tunai", formatLocalRupiah(shift.cashSales))
        if (shift.totalExpenses > 0.0) {
            writeRow("(-) Pengeluaran Kas", "-${formatLocalRupiah(shift.totalExpenses)}")
        }
        writeLine("-".repeat(cols / 2).padStart(cols))
        writeRow("Kas Seharusnya", formatLocalRupiah(shift.expectedCash))
        boldOn()
        writeRow("Kas Fisik Aktual", formatLocalRupiah(shift.actualCash))
        val diffLabel = when {
            shift.cashDifference == 0.0 -> "PAS (Rp 0)"
            shift.cashDifference > 0.0 -> "LEBIH (+${formatLocalRupiah(shift.cashDifference)})"
            else -> "KURANG (-${formatLocalRupiah(-shift.cashDifference)})"
        }
        writeRow("Selisih Kas", diffLabel)
        boldOff()

        if (shift.notes.isNotBlank()) {
            writeLine(singleDivider)
            writeLine("Catatan: ${shift.notes}")
        }

        alignCenter()
        writeLine(doubleDivider)
        fontSmallOn()
        val printTime = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        writeLine("Dicetak pada: $printTime")
        writeLine("STATUS: TUTUP HARI & SETTLEMENT SELESAI")
        fontNormalOn()
        writeLine(doubleDivider)

        writeLine("")
        writeLine("")
        writeLine("")
        writeLine("")
        try {
            baos.write(byteArrayOf(GS, 0x56, 0x42, 0x00))
        } catch (_: Exception) {}

        return baos.toByteArray()
    }

    fun generateShiftOpenEscPosBytes(config: StoreConfig, startingCash: Double, openedBy: String): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        val ESC: Byte = 0x1B
        val GS: Byte = 0x1D
        val cols = if (_printerPaperSize.value == "80mm") 48 else 32
        val doubleDivider = "=".repeat(cols)
        val singleDivider = "-".repeat(cols)

        fun init() = baos.write(byteArrayOf(ESC, 0x40))
        fun alignCenter() = baos.write(byteArrayOf(ESC, 0x61, 0x01))
        fun alignLeft() = baos.write(byteArrayOf(ESC, 0x61, 0x00))
        fun boldOn() = baos.write(byteArrayOf(ESC, 0x45, 0x01))
        fun boldOff() = baos.write(byteArrayOf(ESC, 0x45, 0x00))
        fun doubleSizeOn() = baos.write(byteArrayOf(GS, 0x21, 0x11))
        fun doubleSizeOff() = baos.write(byteArrayOf(GS, 0x21, 0x00))
        fun fontSmallOn() { try { baos.write(byteArrayOf(ESC, 0x21, 0x01)) } catch (_: Exception) {} }
        fun fontNormalOn() { try { baos.write(byteArrayOf(ESC, 0x21, 0x00)) } catch (_: Exception) {} }

        fun writeLine(str: String) {
            val cleanStr = str.replace("•", "-").replace('\u00A0', ' ')
            val line = cleanStr + "\r\n"
            try {
                baos.write(line.toByteArray(charset("GBK")))
            } catch (e: Exception) {
                baos.write(line.toByteArray(Charsets.UTF_8))
            }
        }

        fun writeRow(left: String, right: String) {
            val spaces = (cols - left.length - right.length).coerceAtLeast(1)
            writeLine(left + " ".repeat(spaces) + right)
        }

        init()
        alignCenter()
        boldOn()
        doubleSizeOn()
        writeLine(config.storeName.ifBlank { "WARKOPEDIA" }.uppercase())
        doubleSizeOff()
        if (config.storeAddress.isNotBlank()) writeLine(config.storeAddress)
        boldOff()
        writeLine(doubleDivider)
        boldOn()
        writeLine("STRUK BUKA HARI / START SHIFT")
        boldOff()
        writeLine(doubleDivider)

        alignLeft()
        val sdfFull = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        writeRow("Waktu Buka", sdfFull.format(Date()))
        writeRow("Petugas Kasir", openedBy)
        writeLine(singleDivider)
        boldOn()
        writeRow("MODAL KAS AWAL", formatLocalRupiah(startingCash))
        boldOff()
        writeLine(singleDivider)

        alignCenter()
        fontSmallOn()
        writeLine("Selamat bertugas & semoga berkah!")
        fontNormalOn()
        writeLine(doubleDivider)
        writeLine("")
        writeLine("")
        writeLine("")
        try {
            baos.write(byteArrayOf(GS, 0x56, 0x42, 0x00))
        } catch (_: Exception) {}

        return baos.toByteArray()
    }

    @SuppressLint("MissingPermission")
    fun printShiftCloseReceipt(shift: DailyShift, context: Context) {
        val printerName = _connectedPrinterName.value
        val printerAddress = _connectedPrinterAddress.value

        if (printerName == null && printerAddress == null) {
            Toast.makeText(context, "Printer belum terhubung! Silakan hubungkan printer di header atas.", Toast.LENGTH_LONG).show()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val soldItems = getSoldItemsForShift(shift)
            val bytes = generateShiftCloseEscPosBytes(shift, storeConfig.value, soldItems)
            sendBytesToThermalSocket(bytes, context, "Struk Tutup Hari ($printerName)")
        }
    }

    @SuppressLint("MissingPermission")
    fun printShiftOpenReceipt(config: StoreConfig, context: Context) {
        val printerName = _connectedPrinterName.value
        val printerAddress = _connectedPrinterAddress.value

        if (printerName == null && printerAddress == null) {
            Toast.makeText(context, "Printer belum terhubung!", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val bytes = generateShiftOpenEscPosBytes(config, config.shiftStartingCash, config.shiftOpenedBy)
            sendBytesToThermalSocket(bytes, context, "Struk Buka Hari ($printerName)")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendBytesToThermalSocket(bytes: ByteArray, context: Context, title: String) {
        val printerName = _connectedPrinterName.value
        val printerAddress = _connectedPrinterAddress.value
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter

        if (adapter == null || !adapter.isEnabled) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "⚠️ Bluetooth HP belum aktif. Silakan aktifkan Bluetooth!", Toast.LENGTH_LONG).show()
            }
            return
        }

        var socket = activeBluetoothSocket
        if (socket != null && !socket.isConnected) {
            try { socket.close() } catch (_: Exception) {}
            activeBluetoothSocket = null
            socket = null
        }

        var printError: String? = null
        if (socket == null && !printerAddress.isNullOrBlank() && BluetoothAdapter.checkBluetoothAddress(printerAddress)) {
            try {
                val device = adapter.getRemoteDevice(printerAddress)
                try { adapter.cancelDiscovery() } catch (_: Exception) {}
                val sppUuid = java.util.UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                try {
                    socket = device.createRfcommSocketToServiceRecord(sppUuid)
                    socket.connect()
                } catch (e1: Exception) {
                    val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    socket = method.invoke(device, 1) as BluetoothSocket
                    socket.connect()
                }
                if (socket != null && socket.isConnected) {
                    activeBluetoothSocket = socket
                }
            } catch (e: Exception) {
                printError = e.localizedMessage ?: e.message
            }
        }

        socket = activeBluetoothSocket
        var sent = false
        if (socket != null && socket.isConnected) {
            try {
                val os = socket.outputStream
                os.write(bytes)
                os.flush()
                kotlinx.coroutines.delay(300)
                sent = true
            } catch (e: Exception) {
                printError = e.localizedMessage ?: e.message
                try { socket.close() } catch (_: Exception) {}
                activeBluetoothSocket = null
            }
        }

        withContext(Dispatchers.Main) {
            if (sent) {
                Toast.makeText(context, "✅ $title berhasil dicetak!", Toast.LENGTH_SHORT).show()
            } else {
                val errDetail = if (!printError.isNullOrBlank()) "\nDetail: $printError" else ""
                Toast.makeText(context, "⚠️ Gagal mencetak $title.$errDetail", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun printTestReceipt(context: Context) {
        val printer = _connectedPrinterName.value
        if (printer == null) {
            Toast.makeText(context, "Hubungkan printer terlebih dahulu!", Toast.LENGTH_SHORT).show()
            return
        }

        val testTxId = "TR-TEST-${System.currentTimeMillis()}"
        val testTx = Transaction(
            id = testTxId,
            totalAmount = 15000.0,
            paidAmount = 20000.0,
            paymentStatus = "LUNAS",
            paymentMethod = "TUNAI",
            customerName = "Tes Printer Bluetooth",
            timestamp = System.currentTimeMillis()
        )
        val testItems = listOf(
            TransactionItem(
                id = 1,
                transactionId = testTxId,
                productId = 1,
                productName = "Tes Kopi Susu",
                quantity = 1,
                price = 15000.0
            )
        )

        printReceipt(testTx, testItems, context)
    }

    // --- Voice Recognition helper ---
    fun addProductToCartByVoice(query: String, context: Context) {
        viewModelScope.launch {
            val productList = products.value
            val matched = productList.find { it.name.contains(query, ignoreCase = true) }
            if (matched != null) {
                if (matched.stockQuantity > 0) {
                    addToCart(matched)
                    Toast.makeText(context, "Input Suara: Menambahkan ${matched.name} ke keranjang", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Stok ${matched.name} habis!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Tidak ada produk yang cocok dengan suara: '$query'", Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- Loading Skeleton & Shimmer Helpers ---

    fun triggerProductsLoading() {
        viewModelScope.launch {
            _isLoadingProducts.value = true
            kotlinx.coroutines.delay(450)
            _isLoadingProducts.value = false
        }
    }

    fun triggerReportsLoading() {
        viewModelScope.launch {
            _isLoadingReports.value = true
            kotlinx.coroutines.delay(500)
            _isLoadingReports.value = false
        }
    }

    // --- Database JSON Backup & Restore ---
    fun exportBackup(context: Context, onResult: (Boolean, String, java.io.File?) -> Unit) {
        viewModelScope.launch {
            try {
                val jsonString = DatabaseBackupManager.exportToJsonString(repository)
                val file = DatabaseBackupManager.saveBackupToFile(context, jsonString)
                onResult(true, jsonString, file)
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Gagal membuat backup", null)
            }
        }
    }

    fun triggerAutoBackup() {
        viewModelScope.launch {
            try {
                val jsonString = DatabaseBackupManager.exportToJsonString(repository)
                DatabaseBackupManager.saveBackupToFile(getApplication(), jsonString, isAuto = true)
                android.util.Log.d("AutoBackup", "Backup otomatis berhasil disimpan")
            } catch (e: Exception) {
                android.util.Log.e("AutoBackup", "Gagal melakukan backup otomatis", e)
            }
            // Auto sync products & categories to Google Spreadsheet if enabled
            autoSyncProductsAndCategories()
        }
    }

    /**
     * Otomatis sinkronisasi data produk dan kategori ke Firebase Realtime Database
     */
    fun autoSyncProductsAndCategories() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val prods = repository.getAllProductsList()
                val categories = repository.getAllCategoriesList()
                val catMap = categories.associate { it.id to it.name }
                val variants = repository.getAllVariantsList()
                val toppings = repository.getAllToppingsList()
                val res = FirebaseSyncManager.uploadProducts(app, key, prods, catMap, variants, toppings)
                if (res.isSuccess) {
                    _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
                    android.util.Log.d("FirebaseSync", "Auto sync produk & kategori sukses: ${res.getOrNull()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync produk & kategori error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    fun restoreBackup(jsonString: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val summary = DatabaseBackupManager.restoreFromJsonString(jsonString, repository)
                onResult(true, summary)
            } catch (e: Exception) {
                onResult(false, "Gagal memulihkan data: ${e.localizedMessage}")
            }
        }
    }

    // --- Cloud Sync Real-time Methods ---
    fun setAutoSyncEnabled(enabled: Boolean) {
        _isAutoSyncEnabled.value = enabled
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        sharedPref.edit().putBoolean("is_auto_sync", enabled).apply()
        addSyncLog(if (enabled) "Sinkronisasi otomatis diaktifkan" else "Sinkronisasi otomatis dinonaktifkan")
        if (enabled) {
            triggerCloudSync()
        }
    }

    fun setCloudProjectId(id: String) {
        _cloudProjectId.value = id
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        sharedPref.edit().putString("cloud_project_id", id).apply()
        addSyncLog("Project ID diperbarui: $id")
    }

    fun setCloudSyncUrl(url: String) {
        _cloudSyncUrl.value = url
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        sharedPref.edit().putString("cloud_sync_url", url).apply()
        addSyncLog("URL Sinkronisasi diperbarui: $url")
    }

    fun addSyncLog(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val current = _cloudSyncLogs.value.toMutableList()
        current.add(0, "[$time] $msg")
        _cloudSyncLogs.value = current.take(50) // keep last 50 logs
    }

    fun triggerCloudSync() {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        _cloudSyncStatus.value = "Database Lokal ($time)"
        addSyncLog("Database lokal aktif. Semua transaksi tersimpan di penyimpanan internal device.")
    }

    // --- Firebase Cloud Realtime Database Sync & Backup Actions ---
    fun setFirebaseDbUrl(url: String) {
        val app = getApplication<Application>()
        _firebaseDbUrl.value = url.trim()
        FirebaseSyncManager.setFirebaseBaseUrl(app, url)
        addSyncLog("URL Firebase RTDB diperbarui")
    }

    fun setFirebaseAutoSync(enabled: Boolean) {
        val app = getApplication<Application>()
        _isFirebaseAutoSync.value = enabled
        FirebaseSyncManager.setAutoSyncEnabled(app, enabled)
        addSyncLog(if (enabled) "Auto-Sync Firebase diaktifkan" else "Auto-Sync Firebase dinonaktifkan")
    }

    fun syncLicenseToFirebase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) {
            onResult?.invoke(false, "Kunci lisensi belum tersimpan atau tidak valid!")
            return
        }
        val hwid = LicenseManager.getDeviceHWID(app)
        val store = storeConfig.value.storeName

        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val res = FirebaseSyncManager.registerOrCheckLicense(app, key, store, hwid)
            if (res.isSuccess) {
                val (isNew, msg) = res.getOrThrow()
                addSyncLog(if (isNew) "Firebase: Lisensi baru terdaftar" else "Firebase: Lisensi diverifikasi (Data aman)")
                
                // Jika bukan lisensi baru (misal setelah instal ulang), otomatis pulihkan semua produk & transaksi
                if (!isNew) {
                    val restoreRes = FirebaseSyncManager.restoreAllData(app, key, repository)
                    if (restoreRes.isSuccess) {
                        addSyncLog(restoreRes.getOrThrow())
                    }
                }
                
                _isFirebaseSyncing.value = false
                _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
                onResult?.invoke(true, msg)
            } else {
                _isFirebaseSyncing.value = false
                _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal sinkron lisensi ke Firebase"
                addSyncLog("Firebase Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    fun backupAllDataToFirebase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) {
            onResult?.invoke(false, "Kunci lisensi belum aktif!")
            return
        }
        val hwid = LicenseManager.getDeviceHWID(app)
        val store = storeConfig.value.storeName

        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val res = FirebaseSyncManager.backupAllData(app, key, repository, store, hwid)
            _isFirebaseSyncing.value = false
            _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
            if (res.isSuccess) {
                val msg = res.getOrThrow()
                addSyncLog("Cloud: $msg")
                onResult?.invoke(true, msg)
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal backup data ke Cloud"
                addSyncLog("Cloud Backup Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    fun restoreAllDataFromFirebase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) {
            onResult?.invoke(false, "Kunci lisensi belum aktif!")
            return
        }
        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val res = FirebaseSyncManager.restoreAllData(app, key, repository)
            _isFirebaseSyncing.value = false
            _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
            if (res.isSuccess) {
                try {
                    repository.syncAllProductsStockFromVariants()
                } catch (_: Exception) {}
                refreshProductSalesStats()
                val msg = res.getOrThrow()
                addSyncLog("Cloud: $msg")
                onResult?.invoke(true, msg)
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal pulihkan data dari Cloud"
                addSyncLog("Cloud Restore Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    fun cleanupAndRestructureFirebaseDatabase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app) ?: ""
        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val res = FirebaseSyncManager.cleanupAndRestructureFirebaseDatabase(app, key, repository)
            _isFirebaseSyncing.value = false
            _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
            if (res.isSuccess) {
                val msg = res.getOrThrow()
                addSyncLog("Cloud Cleanup: $msg")
                onResult?.invoke(true, msg)
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal merapikan database Cloud"
                addSyncLog("Cloud Cleanup Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    fun uploadProductsToFirebase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) {
            onResult?.invoke(false, "Kunci lisensi belum aktif!")
            return
        }
        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val prods = repository.getAllProductsList()
            val categories = repository.getAllCategoriesList()
            val catMap = categories.associate { it.id to it.name }
            val variants = repository.getAllVariantsList()
            val toppings = repository.getAllToppingsList()
            val res = FirebaseSyncManager.uploadProducts(app, key, prods, catMap, variants, toppings)
            _isFirebaseSyncing.value = false
            _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
            if (res.isSuccess) {
                val msg = res.getOrThrow()
                addSyncLog("Cloud: $msg")
                onResult?.invoke(true, msg)
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal upload produk ke Cloud"
                addSyncLog("Cloud Upload Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    fun autoSyncPromos() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val promosList = repository.getAllPromosList()
                FirebaseSyncManager.uploadPromos(app, key, promosList)
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync promos error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    fun autoSyncIncomingStock() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val reqs = repository.getAllIncomingRequestsList()
                val itemsMap = mutableMapOf<Long, List<IncomingStockItem>>()
                for (r in reqs) {
                    itemsMap[r.id] = repository.getIncomingItemsForRequest(r.id)
                }
                FirebaseSyncManager.uploadIncomingStockRequests(app, key, reqs, itemsMap)
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync incoming stock error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    fun autoSyncAuditLogs() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val logs = repository.getAllAuditLogsList()
                FirebaseSyncManager.uploadAuditLogs(app, key, logs)
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync audit logs error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    fun autoSyncStoreConfig() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val config = storeConfig.value
                FirebaseSyncManager.uploadStoreConfig(app, key, config)
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync store config error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    fun autoSyncExpenses() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val expensesList = repository.getAllExpensesList()
                FirebaseSyncManager.uploadExpenses(app, key, expensesList)
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync expenses error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    fun autoSyncCustomers() {
        val app = getApplication<Application>()
        if (!FirebaseSyncManager.isAutoSyncEnabled(app)) return
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFirebaseSyncing.value = true
                val customersList = repository.getAllCustomersList()
                FirebaseSyncManager.uploadCustomers(app, key, customersList)
            } catch (e: Exception) {
                android.util.Log.e("FirebaseSync", "Auto sync customers error", e)
            } finally {
                _isFirebaseSyncing.value = false
            }
        }
    }

    /**
     * Polling Sinkronisasi Otomatis Real-time Lintas Jaringan Internet (Cellular / Beda WiFi)
     * Mengunduh seluruh perubahan data fitur utama (Produk, Stok, Varian, Topping, Kategori, Promo, Config, Pengajuan Stok, Transaksi, Audit Log, Pengeluaran, Pelanggan) secara berkala
     */
    fun startRealTimeCloudSyncLoop() {
        realTimeSyncJob?.cancel()
        realTimeSyncJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(6000)
                val app = getApplication<Application>()
                val key = LicenseManager.getSavedLicenseKey(app)
                if (!key.isNullOrBlank() && FirebaseSyncManager.isAutoSyncEnabled(app)) {
                    try {
                        // 1. Sync Categories & Products
                        val existingCats = repository.getAllCategoriesList()
                        val catMap = existingCats.associate { it.name.lowercase(Locale.ROOT) to it.id }.toMutableMap()
                        val res = FirebaseSyncManager.downloadProducts(app, key, catMap)
                        if (res.isSuccess) {
                            val (list, newCatNames) = res.getOrThrow()
                            for (catName in newCatNames) {
                                val keyLower = catName.lowercase(Locale.ROOT)
                                if (!catMap.containsKey(keyLower)) {
                                    val newId = repository.insertCategory(Category(name = catName)).toInt()
                                    catMap[keyLower] = newId
                                }
                            }
                            if (list.isNotEmpty()) {
                                val existingProds = repository.getAllProductsList()
                                val existingBySku = existingProds.filter { it.sku.isNotBlank() }.associateBy { it.sku.trim().lowercase(Locale.ROOT) }
                                val existingByName = existingProds.associateBy { it.name.trim().lowercase(Locale.ROOT) }

                                for (p in list) {
                                    val skuKey = p.sku.trim().lowercase(Locale.ROOT)
                                    val nameKey = p.name.trim().lowercase(Locale.ROOT)
                                    val matched = (if (skuKey.isNotBlank()) existingBySku[skuKey] else null) ?: existingByName[nameKey]

                                    if (matched != null) {
                                        repository.updateProduct(
                                            matched.copy(
                                                name = p.name,
                                                price = p.price,
                                                stockQuantity = p.stockQuantity,
                                                categoryId = p.categoryId,
                                                sku = p.sku,
                                                isSynced = true
                                            )
                                        )
                                    } else {
                                        repository.insertProduct(p)
                                    }
                                }
                            }
                        }

                        // 2. Sync variants & toppings from Cloud
                        val varRes = FirebaseSyncManager.downloadVariants(app, key)
                        if (varRes.isSuccess) {
                            val cloudVariants = varRes.getOrDefault(emptyList())
                            val existingVariants = repository.getAllVariantsList()
                            val cloudIds = cloudVariants.map { it.id }.toSet()
                            for (ev in existingVariants) {
                                if (!cloudIds.contains(ev.id) && ev.id > 0) {
                                    repository.deleteVariant(ev)
                                }
                            }
                            for (v in cloudVariants) {
                                val matched = existingVariants.find { it.id == v.id }
                                if (matched != null) {
                                    repository.updateVariant(v)
                                } else {
                                    repository.insertVariant(v)
                                }
                            }
                        }

                        val topRes = FirebaseSyncManager.downloadToppings(app, key)
                        if (topRes.isSuccess) {
                            val cloudToppings = topRes.getOrDefault(emptyList())
                            val existingToppings = repository.getAllToppingsList()
                            val cloudIds = cloudToppings.map { it.id }.toSet()
                            for (et in existingToppings) {
                                if (!cloudIds.contains(et.id) && et.id > 0) {
                                    repository.deleteTopping(et)
                                }
                            }
                            for (t in cloudToppings) {
                                val matched = existingToppings.find { it.id == t.id }
                                if (matched != null) {
                                    repository.updateTopping(t)
                                } else {
                                    repository.insertTopping(t)
                                }
                            }
                        }

                        // 3. Sync Store Info & Branding from Cloud
                        val cfgRes = FirebaseSyncManager.downloadStoreConfig(app, key)
                        if (cfgRes.isSuccess) {
                            val remoteCfg = cfgRes.getOrNull()
                            if (remoteCfg != null) {
                                val localCfg = storeConfig.value
                                if (remoteCfg.storeName != localCfg.storeName ||
                                    remoteCfg.storeAddress != localCfg.storeAddress ||
                                    remoteCfg.ownerName != localCfg.ownerName ||
                                    remoteCfg.receiptFooter != localCfg.receiptFooter ||
                                    remoteCfg.isBarcodeEnabled != localCfg.isBarcodeEnabled ||
                                    remoteCfg.isShiftOpen != localCfg.isShiftOpen
                                ) {
                                    repository.saveStoreConfig(remoteCfg)
                                }
                            }
                        }

                        // 4. Sync Promos from Cloud
                        val promoRes = FirebaseSyncManager.downloadPromos(app, key)
                        if (promoRes.isSuccess) {
                            val cloudPromos = promoRes.getOrDefault(emptyList())
                            if (cloudPromos.isNotEmpty()) {
                                val localPromos = repository.getAllPromosList().associateBy { it.id }
                                for (pr in cloudPromos) {
                                    if (localPromos.containsKey(pr.id)) {
                                        repository.updatePromo(pr)
                                    } else {
                                        repository.insertPromo(pr)
                                    }
                                }
                            }
                        }

                        // 5. Sync Incoming Stock Requests from Cloud
                        val incRes = FirebaseSyncManager.downloadIncomingStockRequests(app, key)
                        if (incRes.isSuccess) {
                            val cloudIncList = incRes.getOrDefault(emptyList())
                            if (cloudIncList.isNotEmpty()) {
                                val localIncMap = repository.getAllIncomingRequestsList().associateBy { it.id }
                                for ((reqObj, itemsList) in cloudIncList) {
                                    if (!localIncMap.containsKey(reqObj.id)) {
                                        repository.submitIncomingStock(reqObj, itemsList)
                                    }
                                }
                            }
                        }

                        // 6. Sync Sales Reset Timestamp & Transactions from Cloud (without double stock deduction)
                        val resetTsRes = FirebaseSyncManager.downloadSalesResetTimestamp(app, key)
                        if (resetTsRes.isSuccess) {
                            val cloudResetTs = resetTsRes.getOrDefault(0L)
                            val sp = app.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
                            val localResetTs = sp.getLong("sales_stats_reset_timestamp", 0L)
                            if (cloudResetTs > localResetTs) {
                                sp.edit().putLong("sales_stats_reset_timestamp", cloudResetTs).apply()
                                _lastSalesResetTimestamp.value = cloudResetTs
                            }
                        }

                        val currentProductsSnapshot = repository.getAllProductsList()
                        val txRes = FirebaseSyncManager.downloadTransactions(app, key, currentProductsSnapshot)
                        if (txRes.isSuccess) {
                            val cloudTxList = txRes.getOrDefault(emptyList())
                            if (cloudTxList.isNotEmpty()) {
                                val localTxMap = repository.getAllTransactionsList().associateBy { it.id }
                                for ((tx, itms) in cloudTxList) {
                                    if (!localTxMap.containsKey(tx.id)) {
                                        repository.insertSyncedTransactionOnly(tx, itms)
                                    } else {
                                        val existingTx = localTxMap[tx.id]
                                        if (existingTx != null && (existingTx.paymentStatus != tx.paymentStatus || existingTx.paidAmount != tx.paidAmount || existingTx.remainingDebt != tx.remainingDebt)) {
                                            repository.updateTransaction(tx)
                                        }
                                        if (itms.isNotEmpty()) {
                                            repository.insertSyncedTransactionOnly(existingTx ?: tx, itms)
                                        }
                                    }
                                }
                            }
                        }

                        // 7. Sync Audit Logs from Cloud & backfill any missing transaction items from historical TRANSACTION logs
                        val auditRes = FirebaseSyncManager.downloadAuditLogs(app, key)
                        if (auditRes.isSuccess) {
                            val cloudLogs = auditRes.getOrDefault(emptyList())
                            if (cloudLogs.isNotEmpty()) {
                                val localLogs = repository.getAllAuditLogsList().associateBy { it.id }
                                for (l in cloudLogs) {
                                    if (!localLogs.containsKey(l.id)) {
                                        repository.insertAuditLog(l)
                                    }
                                }
                            }
                        }
                        val allLocalLogs = repository.getAllAuditLogsList()
                        val localTxIds = repository.getAllTransactionsList().map { it.id }.toMutableSet()
                        val txIdsWithLocalItems = repository.getAllTransactionItemsList().map { it.transactionId }.toMutableSet()
                        for (log in allLocalLogs) {
                            if (log.actionType.equals("TRANSACTION", ignoreCase = true)) {
                                val txId = log.targetItem.removePrefix("Nota #").trim()
                                if (txId.isNotBlank() && !txIdsWithLocalItems.contains(txId)) {
                                    val rawSummary = log.previousValue.removePrefix("Stok berkurang:").trim()
                                    val recItems = FirebaseSyncManager.parseSummaryStringToItems(txId, rawSummary, currentProductsSnapshot)
                                    if (recItems.isNotEmpty()) {
                                        val estTotal = recItems.sumOf { it.price * it.quantity }
                                        val txToSave = if (localTxIds.contains(txId)) {
                                            repository.getAllTransactionsList().first { it.id == txId }
                                        } else {
                                            Transaction(
                                                id = txId,
                                                customerName = "Pelanggan",
                                                timestamp = log.timestamp,
                                                paymentStatus = "LUNAS",
                                                paymentMethod = "CASH",
                                                totalAmount = estTotal,
                                                paidAmount = estTotal,
                                                remainingDebt = 0.0
                                            )
                                        }
                                        repository.insertSyncedTransactionOnly(txToSave, recItems)
                                        localTxIds.add(txId)
                                        txIdsWithLocalItems.add(txId)
                                    }
                                }
                            }
                        }

                        // 8. Sync Expenses from Cloud
                        val expRes = FirebaseSyncManager.downloadExpenses(app, key)
                        if (expRes.isSuccess) {
                            val cloudExpenses = expRes.getOrDefault(emptyList())
                            if (cloudExpenses.isNotEmpty()) {
                                val localExpenses = repository.getAllExpensesList().associateBy { it.id }
                                for (exp in cloudExpenses) {
                                    if (localExpenses.containsKey(exp.id)) {
                                        repository.updateExpense(exp)
                                    } else {
                                        repository.insertExpense(exp)
                                    }
                                }
                            }
                        }

                        // 9. Sync Customers from Cloud
                        val custRes = FirebaseSyncManager.downloadCustomers(app, key)
                        if (custRes.isSuccess) {
                            val cloudCustomers = custRes.getOrDefault(emptyList())
                            if (cloudCustomers.isNotEmpty()) {
                                val localCustomers = repository.getAllCustomersList().associateBy { it.id }
                                for (c in cloudCustomers) {
                                    if (localCustomers.containsKey(c.id)) {
                                        repository.updateCustomer(c)
                                    } else {
                                        repository.insertCustomer(c)
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fun downloadProductsFromFirebase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) {
            onResult?.invoke(false, "Kunci lisensi belum aktif!")
            return
        }
        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val existingCats = repository.getAllCategoriesList()
            val catMap = existingCats.associate { it.name.lowercase(Locale.ROOT) to it.id }.toMutableMap()

            val res = FirebaseSyncManager.downloadProducts(app, key, catMap)
            _isFirebaseSyncing.value = false
            _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
            if (res.isSuccess) {
                val (list, newCatNames) = res.getOrThrow()
                for (catName in newCatNames) {
                    val keyLower = catName.lowercase(Locale.ROOT)
                    if (!catMap.containsKey(keyLower)) {
                        val newId = repository.insertCategory(Category(name = catName)).toInt()
                        catMap[keyLower] = newId
                    }
                }
                if (list.isNotEmpty()) {
                    val existingProds = repository.getAllProductsList()
                    val existingBySku = existingProds.filter { it.sku.isNotBlank() }.associateBy { it.sku.trim().lowercase(Locale.ROOT) }
                    val existingByName = existingProds.associateBy { it.name.trim().lowercase(Locale.ROOT) }

                    val toInsert = mutableListOf<Product>()
                    for (p in list) {
                        val skuKey = p.sku.trim().lowercase(Locale.ROOT)
                        val nameKey = p.name.trim().lowercase(Locale.ROOT)
                        val matched = (if (skuKey.isNotBlank()) existingBySku[skuKey] else null) ?: existingByName[nameKey]

                        if (matched != null) {
                            repository.updateProduct(
                                matched.copy(
                                    name = p.name,
                                    price = p.price,
                                    stockQuantity = p.stockQuantity,
                                    categoryId = p.categoryId,
                                    sku = p.sku,
                                    isSynced = true
                                )
                            )
                        } else {
                            toInsert.add(p)
                        }
                    }
                    if (toInsert.isNotEmpty()) {
                        repository.insertProducts(toInsert)
                    }
                }

                // Download Variants & Toppings
                val varRes = FirebaseSyncManager.downloadVariants(app, key)
                val cloudVariants = varRes.getOrDefault(emptyList())
                if (cloudVariants.isNotEmpty()) {
                    val existingVariants = repository.getAllVariantsList().associateBy { it.id }
                    for (v in cloudVariants) {
                        if (existingVariants.containsKey(v.id)) {
                            repository.updateVariant(v)
                        } else {
                            repository.insertVariant(v)
                        }
                    }
                }

                val topRes = FirebaseSyncManager.downloadToppings(app, key)
                val cloudToppings = topRes.getOrDefault(emptyList())
                if (cloudToppings.isNotEmpty()) {
                    val existingToppings = repository.getAllToppingsList().associateBy { it.id }
                    for (t in cloudToppings) {
                        if (existingToppings.containsKey(t.id)) {
                            repository.updateTopping(t)
                        } else {
                            repository.insertTopping(t)
                        }
                    }
                }

                val msg = "${list.size} Produk berhasil disinkronkan dari Cloud Server!"
                addSyncLog("Cloud: $msg")
                onResult?.invoke(true, msg)
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal unduh produk dari Cloud"
                addSyncLog("Cloud Download Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    fun syncAllTransactionsToFirebase(onResult: ((Boolean, String) -> Unit)? = null) {
        val app = getApplication<Application>()
        val key = LicenseManager.getSavedLicenseKey(app)
        if (key.isNullOrBlank()) {
            onResult?.invoke(false, "Kunci lisensi belum aktif!")
            return
        }
        viewModelScope.launch {
            _isFirebaseSyncing.value = true
            val txList = repository.getAllTransactionsList()
            val allItems = repository.getAllTransactionItemsList()
            val itemsGrouped = allItems.groupBy { it.transactionId }
            val itemsMap = itemsGrouped.mapValues { entry ->
                entry.value.joinToString(", ") { "${it.productName} (x${it.quantity})" }
            }

            val res = FirebaseSyncManager.syncTransactions(app, key, txList, itemsMap, itemsGrouped)
            _isFirebaseSyncing.value = false
            _firebaseSyncStatus.value = FirebaseSyncManager.getLastSyncStatus(app)
            if (res.isSuccess) {
                val count = res.getOrThrow()
                val msg = "$count transaksi berhasil direkap ke Cloud Server!"
                addSyncLog("Cloud: $msg")
                onResult?.invoke(true, msg)
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Gagal sinkron transaksi ke Cloud"
                addSyncLog("Cloud Error: $errMsg")
                onResult?.invoke(false, errMsg)
            }
        }
    }

    // --- Legacy Aliases for seamless UI Compatibility ---
    fun setGoogleSheetWebhookUrl(url: String) = setFirebaseDbUrl(url)
    fun setGoogleSheetAutoSync(enabled: Boolean) = setFirebaseAutoSync(enabled)
    fun syncLicenseToGoogleSheet(onResult: ((Boolean, String) -> Unit)? = null) = syncLicenseToFirebase(onResult)
    fun restoreAllDataFromGoogleSheet(onResult: ((Boolean, String) -> Unit)? = null) = restoreAllDataFromFirebase(onResult)
    fun uploadProductsToGoogleSheet(onResult: ((Boolean, String) -> Unit)? = null) = uploadProductsToFirebase(onResult)
    fun downloadProductsFromGoogleSheet(onResult: ((Boolean, String) -> Unit)? = null) = downloadProductsFromFirebase(onResult)
    fun syncAllTransactionsToGoogleSheet(onResult: ((Boolean, String) -> Unit)? = null) = syncAllTransactionsToFirebase(onResult)

    // --- In-App Auto Update Methods ---
    fun setUpdateEndpointUrl(url: String) {
        _updateEndpointUrl.value = url
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        sharedPref.edit().putString("update_endpoint_url", url).apply()
        addSyncLog("URL Endpoint Pembaruan diubah: $url")
    }

    fun setAutoCheckUpdate(enabled: Boolean) {
        _isAutoCheckUpdate.value = enabled
        val sharedPref = getApplication<Application>().getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        sharedPref.edit().putBoolean("is_auto_check_update", enabled).apply()
        addSyncLog(if (enabled) "Pengecekan update otomatis diaktifkan" else "Pengecekan update otomatis dinonaktifkan")
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun openUpdateDialog() {
        if (_updateCheckResult.value is UpdateCheckResult.UpdateAvailable) {
            _showUpdateDialog.value = true
        }
    }

    fun checkForUpdates(manual: Boolean = false, onComplete: ((UpdateCheckResult) -> Unit)? = null) {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            val result = appUpdateManager.checkForUpdates(_updateEndpointUrl.value)
            _updateCheckResult.value = result
            _isCheckingUpdate.value = false

            if (result is UpdateCheckResult.UpdateAvailable) {
                _showUpdateDialog.value = true
                addSyncLog("Pembaruan ditemukan: v${result.info.versionName} (Build ${result.info.versionCode})")
            } else if (result is UpdateCheckResult.NoUpdateAvailable) {
                if (manual) {
                    addSyncLog("Aplikasi sudah versi terbaru (v${result.currentVersion})")
                }
            } else if (result is UpdateCheckResult.Error) {
                if (manual) {
                    addSyncLog("Cek pembaruan gagal: ${result.message}")
                }
            }
            onComplete?.invoke(result)
        }
    }

    fun startDownloadUpdate(info: AppUpdateInfo) {
        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            val fileName = "KasirApp_${info.versionName.replace(" ", "_")}.apk"
            appUpdateManager.downloadApk(info.apkUrl, fileName).collect { progress ->
                _downloadProgress.value = progress
                if (progress.status == DownloadStatus.COMPLETED && progress.downloadedFile != null) {
                    addSyncLog("Download APK selesai: ${progress.downloadedFile.name}")
                    // Trigger installer automatically
                    appUpdateManager.installApk(progress.downloadedFile)
                } else if (progress.status == DownloadStatus.FAILED) {
                    addSyncLog("Download APK gagal: ${progress.errorMessage}")
                }
            }
        }
    }

    fun installDownloadedApk(file: File) {
        appUpdateManager.installApk(file)
    }

    override fun onCleared() {
        super.onCleared()
        licenseExpiryTimerJob?.cancel()
        activeDownloadJob?.cancel()
        LicenseExpiryManager.removeExpiryListener(expiryListener)
    }
}
