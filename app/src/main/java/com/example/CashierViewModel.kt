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
    PENGATURAN // App Settings screen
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

    // Default Local Active User
    private val defaultLocalUser = AppUser(
        phone = "085888098639",
        pin = "888888",
        activeUntil = Long.MAX_VALUE,
        deviceId = null,
        isAdmin = true,
        username = "Kasir Utama",
        storeName = "Toko Saya",
        storeAddress = "Alamat Toko"
    )

    // User Session states
    private val _loggedInUser = MutableStateFlow<AppUser?>(defaultLocalUser)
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
        application.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
            .getString("update_endpoint_url", AppUpdateManager.DEFAULT_UPDATE_URL) ?: AppUpdateManager.DEFAULT_UPDATE_URL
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

    // Custom navigation stack for back navigation support
    private val _navigationStack = MutableStateFlow<List<Screen>>(
        if (LicenseManager.isLicensed(application)) listOf(Screen.DASHBOARD) else listOf(Screen.LOGIN)
    )
    val currentScreen: StateFlow<Screen> = _navigationStack
        .map { it.lastOrNull() ?: if (LicenseManager.isLicensed(application)) Screen.DASHBOARD else Screen.LOGIN }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), if (LicenseManager.isLicensed(application)) Screen.DASHBOARD else Screen.LOGIN)

    // License Info StateFlow for UI badges and status monitoring
    private val _licenseInfo = MutableStateFlow(LicenseManager.getLicenseStatusInfo(application))
    val licenseInfo: StateFlow<LicenseInfo> = _licenseInfo.asStateFlow()

    private var licenseExpiryTimerJob: Job? = null
    private val expiryListener: (String) -> Unit = { _ ->
        viewModelScope.launch(Dispatchers.Main) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            _navigationStack.value = listOf(Screen.LOGIN)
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

                if (!isValid) {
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
        if (!isValid) {
            _navigationStack.value = listOf(Screen.LOGIN)
        }
        return isValid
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
                    // Update latest expiry date from Firebase
                    LicenseManager.saveLicense(app, savedKey, hwid, res.expiry)
                    _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                }
                is LicenseValidationResult.Revoked -> {
                    val expDate = res.message.substringAfter("kedaluwarsa pada ", "").trim().removeSuffix(".")
                    LicenseManager.markAsExpired(app, expDate)
                    _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                    _navigationStack.value = listOf(Screen.LOGIN)
                }
                is LicenseValidationResult.UsedOnOtherDevice -> {
                    LicenseManager.markAsRevoked(app, res.message)
                    _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                    _navigationStack.value = listOf(Screen.LOGIN)
                }
                is LicenseValidationResult.NotFound -> {
                    LicenseManager.markAsRevoked(app, res.message)
                    _licenseInfo.value = LicenseManager.getLicenseStatusInfo(app)
                    _navigationStack.value = listOf(Screen.LOGIN)
                }
                is LicenseValidationResult.Error -> {
                    // Offline or temporary network glitch: fallback to local expiration check
                    checkLicenseValidity()
                }
            }
        }
    }

    fun navigateTo(screen: Screen) {
        if (screen != Screen.LOGIN && !LicenseManager.isLicensed(getApplication<Application>())) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            _navigationStack.value = listOf(Screen.LOGIN)
            return
        }
        _navigationStack.value = _navigationStack.value + screen
    }

    fun navigateBack() {
        if (!LicenseManager.isLicensed(getApplication<Application>())) {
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
        if (!LicenseManager.isLicensed(getApplication<Application>())) {
            _licenseInfo.value = LicenseManager.getLicenseStatusInfo(getApplication<Application>())
            _navigationStack.value = listOf(Screen.LOGIN)
            return
        }
        _navigationStack.value = listOf(Screen.DASHBOARD)
    }

    init {
        // Enforce license verification on startup (local & Firebase)
        checkLicenseValidity()
        syncLicenseWithFirebase()

        // Register global background expiry listener and start 24h background timer
        LicenseExpiryManager.addExpiryListener(expiryListener)
        startLicenseExpiryChecker()

        // Generate or retrieve unique Device ID
        val sharedPref = application.getSharedPreferences("aksya_kasir_prefs", Context.MODE_PRIVATE)
        var devId = sharedPref.getString("device_id", null)
        if (devId == null) {
            devId = UUID.randomUUID().toString()
            sharedPref.edit().putString("device_id", devId).apply()
        }
        _currentDeviceId.value = devId

        addSyncLog("Database Lokal (SQLite/Room) aktif secara penuh.")

        // Seed default Admin in Room DB if empty
        viewModelScope.launch {
            val users = repository.getUsersList()
            
            val existingAdmin = users.find { it.phone == "085888098639" }
            if (existingAdmin == null) {
                repository.insertUser(defaultLocalUser)
            } else {
                _loggedInUser.value = existingAdmin
            }

            // Auto delete any "kripik pisang" / "keripik pisang" or "yyyyyyy" products
            val allProds = repository.products.first()
            allProds.filter { 
                it.name.contains("kripik pisang", ignoreCase = true) || 
                it.name.contains("keripik pisang", ignoreCase = true) ||
                it.name.contains("yyyyyyy", ignoreCase = true)
            }.forEach { prod ->
                repository.deleteProduct(prod)
            }
        }

        // Load saved printer and start auto-reconnect
        loadSavedPrinterPreferences(sharedPref)

        // Background check for App Updates if enabled
        if (_isAutoCheckUpdate.value) {
            viewModelScope.launch {
                delay(2500) // slight delay to allow UI to settle
                checkForUpdates(manual = false)
            }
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

            val hashedInputPin = SecurityUtils.hashPin(pin)
            val doubleHashedInputPin = SecurityUtils.hashPin(hashedInputPin)
            
            if (user.pin != hashedInputPin && user.pin != pin && user.pin != doubleHashedInputPin) {
                onResult("PIN salah!")
                return@launch
            }
            
            // Auto repair pin if it was stored double-hashed or unhashed
            if (user.pin != hashedInputPin) {
                val repairedUser = user.copy(pin = hashedInputPin)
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
        _loggedInUser.value = defaultLocalUser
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
            onResult(true, "PIN berhasil diperbarui!")
        }
    }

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

    // Cart and Active Transaction states
    private val _cart = MutableStateFlow<Map<Product, Int>>(emptyMap())
    val cart: StateFlow<Map<Product, Int>> = _cart.asStateFlow()

    private val _cartItemDiscounts = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val cartItemDiscounts: StateFlow<Map<Int, Double>> = _cartItemDiscounts.asStateFlow()

    fun setItemDiscount(productId: Int, discount: Double) {
        val current = _cartItemDiscounts.value.toMutableMap()
        if (discount > 0.0) {
            current[productId] = discount
        } else {
            current.remove(productId)
        }
        _cartItemDiscounts.value = current
    }

    fun getCartItemDiscountsTotal(): Double {
        return _cart.value.entries.sumOf { entry ->
            val discountPerUnit = _cartItemDiscounts.value[entry.key.id] ?: 0.0
            discountPerUnit * entry.value
        }
    }

    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    val selectedCustomer: StateFlow<Customer?> = _selectedCustomer.asStateFlow()

    private val _manualCustomerName = MutableStateFlow<String>("")
    val manualCustomerName: StateFlow<String> = _manualCustomerName.asStateFlow()

    fun setManualCustomerName(name: String) {
        _manualCustomerName.value = name
    }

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

    init {
        viewModelScope.launch {
            // Check and save store config
            val config = repository.getStoreConfig()
            if (config == null) {
                repository.saveStoreConfig(StoreConfig(storeName = "WarkoPedia", storeAddress = "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang"))
            } else if (config.storeName == "LICERIA" || config.storeName.isBlank() || config.storeAddress == "#Nongkrongjadilengkap") {
                repository.saveStoreConfig(config.copy(storeName = "WarkoPedia", storeAddress = "Jl. H. Muchtar Raya No. 11A Kreo, Larangan, Tangerang"))
            }
            // Auto seed Warkopedia menu if empty or needed
            seedWarkopediaMenu(force = false)
        }
    }

    private data class ProductSeedData(val name: String, val price: Double, val sku: String)

    fun seedWarkopediaMenu(force: Boolean = false) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val existingCategories = repository.categories.first()
            val existingProducts = repository.products.first()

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
        }
    }

    fun clearAllData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val db = AppDatabase.getDatabase(getApplication())
            db.clearAllTables()
            repository.saveStoreConfig(StoreConfig())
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
            triggerAutoBackup()
        }
    }
    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
            triggerAutoBackup()
        }
    }
    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            triggerAutoBackup()
        }
    }

    // Customers
    fun addCustomer(name: String, phone: String, address: String) {
        viewModelScope.launch {
            repository.insertCustomer(Customer(name = name, phone = phone, address = address))
            triggerAutoBackup()
        }
    }
    fun updateCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
            triggerAutoBackup()
        }
    }
    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            triggerAutoBackup()
        }
    }

    // Expenses
    fun addExpense(description: String, amount: Double) {
        viewModelScope.launch {
            repository.insertExpense(Expense(description = description, amount = amount))
        }
    }
    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            repository.updateExpense(expense)
        }
    }
    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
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
        }
    }
    fun updatePromo(promo: Promo) {
        viewModelScope.launch {
            repository.updatePromo(promo)
        }
    }
    fun deletePromo(promo: Promo) {
        viewModelScope.launch {
            if (_selectedPromo.value?.id == promo.id) {
                _selectedPromo.value = null
            }
            repository.deletePromo(promo)
        }
    }
    fun togglePromoStatus(promo: Promo) {
        viewModelScope.launch {
            val updated = promo.copy(isActive = !promo.isActive)
            if (!updated.isActive && _selectedPromo.value?.id == promo.id) {
                _selectedPromo.value = null
            }
            repository.updatePromo(updated)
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
            repository.saveStoreConfig(current.copy(
                storeName = name,
                storeAddress = address,
                ownerName = owner,
                receiptFooter = footer
            ))
        }
    }

    fun setBarcodeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = storeConfig.value
            repository.saveStoreConfig(current.copy(isBarcodeEnabled = enabled))
        }
    }

    fun toggleShift() {
        viewModelScope.launch {
            val current = storeConfig.value
            val isOpening = !current.isShiftOpen
            val startTime = if (isOpening) System.currentTimeMillis() else current.shiftStartTime
            repository.saveStoreConfig(current.copy(isShiftOpen = isOpening, shiftStartTime = startTime))
        }
    }

    // Cart Management
    fun addToCart(product: Product) {
        val current = _cart.value.toMutableMap()
        val count = current[product] ?: 0
        if (count < product.stockQuantity) {
            current[product] = count + 1
            _cart.value = current
        }
    }

    fun removeFromCart(product: Product) {
        val current = _cart.value.toMutableMap()
        val count = current[product] ?: 0
        if (count > 1) {
            current[product] = count - 1
        } else {
            current.remove(product)
        }
        _cart.value = current
    }

    fun clearCart() {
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
        return _cart.value.entries.sumOf { it.key.price * it.value }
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
        val cartItems = _cart.value
        if (cartItems.isEmpty()) return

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

            // Create Transaction Item List
            val items = cartItems.map { entry ->
                val discountPerUnit = _cartItemDiscounts.value[entry.key.id] ?: 0.0
                TransactionItem(
                    transactionId = txId,
                    productId = entry.key.id,
                    productName = entry.key.name,
                    quantity = entry.value,
                    price = (entry.key.price - discountPerUnit).coerceAtLeast(0.0)
                )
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

            // Save to Room DB
            repository.insertTransaction(transaction, items)
            triggerAutoBackup()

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
        val labelSub = "Subtotal"
        val valSub = formatLocalRupiah(sub)
        val spacesSub = (cols - labelSub.length - 2 - valSub.length).coerceAtLeast(1)
        writeLine("$labelSub :" + " ".repeat(spacesSub) + valSub)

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
    fun printDailyReport(context: Context, targetDateMillis: Long = System.currentTimeMillis()) {
        val printerName = _connectedPrinterName.value
        val printerAddress = _connectedPrinterAddress.value

        if (printerName == null && printerAddress == null) {
            Toast.makeText(context, "Printer belum terhubung! Silakan hubungkan printer di header atas.", Toast.LENGTH_LONG).show()
            return
        }

        val cal = Calendar.getInstance().apply {
            timeInMillis = targetDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val endOfDay = cal.timeInMillis

        val dateTitle = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(targetDateMillis))

        val allTxs = transactions.value
        val allExpenses = expenses.value

        val dailyTxs = allTxs.filter { it.timestamp in startOfDay until endOfDay }
        val dailyExpenses = allExpenses.filter { it.timestamp in startOfDay until endOfDay }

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
                    Toast.makeText(context, "✅ Laporan Penjualan Harian ($dateTitle) berhasil dicetak!", Toast.LENGTH_SHORT).show()
                } else {
                    val errDetail = if (!printError.isNullOrBlank()) "\nDetail Error: $printError" else ""
                    Toast.makeText(
                        context,
                        "⚠️ Gagal mengirim laporan harian ke printer.$errDetail\nPastikan printer $printerName menyala & terhubung.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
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

    // --- Loading Skeleton & Shimmer States ---
    private val _isLoadingProducts = MutableStateFlow<Boolean>(false)
    val isLoadingProducts: StateFlow<Boolean> = _isLoadingProducts.asStateFlow()

    private val _isLoadingReports = MutableStateFlow<Boolean>(false)
    val isLoadingReports: StateFlow<Boolean> = _isLoadingReports.asStateFlow()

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
