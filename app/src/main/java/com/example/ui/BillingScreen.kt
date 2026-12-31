package com.example.ui

import android.app.Activity
import android.content.res.Configuration
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BarcodeScannerDialog
import com.example.CartItemRow
import com.example.CashierViewModel
import com.example.OrderCartItemRow
import com.example.ProductCatalogSection
import com.example.PromoSelectionDialog
import com.example.data.ShiftState
import com.example.data.Product
import com.example.formatRupiah
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassDangerBg
import com.example.ui.theme.GlassDangerBorder
import com.example.ui.theme.GlassDangerContent
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.GlassPillSurface
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.GlassWarningBg
import com.example.ui.theme.GlassWarningBorder
import com.example.ui.theme.GlassWarningContent
import com.example.ui.theme.NavBarActiveContent
import com.example.ui.theme.NavBarBorderBottom
import com.example.ui.theme.NavBarBorderTop
import com.example.ui.theme.NavBarPillBorder
import com.example.ui.theme.NavBarPillEnd
import com.example.ui.theme.NavBarPillStart
import com.example.ui.theme.NavBarShadow
import com.example.ui.theme.NavBarSurface
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealTertiary
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

    val isCartNotEmpty = orderCart.isNotEmpty() || cart.isNotEmpty()
    val totalItemCount = if (orderCart.isNotEmpty()) orderCart.sumOf { it.quantity } else cart.values.sum()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            FrostedGlassTopBar(
                title = "Kasir Baru",
                subtitle = if (isCartNotEmpty) "$totalItemCount item di keranjang" else "Pilih produk untuk mulai transaksi",
                onBack = { viewModel.navigateBack() },
                actions = {
                    if (isCartNotEmpty) {
                        IconButton(
                            onClick = { viewModel.clearCart() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassDangerBg)
                                .testTag("clear_cart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Kosongkan Keranjang",
                                tint = GlassDangerContent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (!isLandscape) {
                AnimatedVisibility(
                    visible = isCartNotEmpty,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 16.dp,
                                    shape = CircleShape,
                                    ambientColor = NavBarShadow.copy(alpha = 0.22f),
                                    spotColor = TealPrimary.copy(alpha = 0.28f),
                                    clip = false
                                )
                                .clip(CircleShape)
                                .background(NavBarSurface)
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(listOf(NavBarBorderTop, NavBarBorderBottom)),
                                    shape = CircleShape
                                )
                                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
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
                                    Text(
                                        text = "Total ($itemCount Item)",
                                        fontSize = 11.sp,
                                        color = GlassTextSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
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
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = TealTertiary
                                    )
                                }
                            }
                            Button(
                                onClick = { showCheckoutSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("bayar_cart_button")
                            ) {
                                Text("Bayar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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

        val allVariantsState by viewModel.allVariants.collectAsStateWithLifecycle()
        val filteredProds = products.filter { prod ->
            val pVars = allVariantsState.filter { it.productId == prod.id }
            val effectiveStock = if (pVars.isNotEmpty()) pVars.sumOf { it.stockQuantity } else prod.stockQuantity
            (selectedCatId == null || prod.categoryId == selectedCatId) &&
                (prod.name.contains(searchQuery, ignoreCase = true) || prod.sku.contains(searchQuery, ignoreCase = true)) &&
                effectiveStock > 0
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (shiftState != ShiftState.OPEN_TODAY) {
                val isOverdue = shiftState == ShiftState.OVERDUE_NEED_CLOSE
                FrostedGlassCard(
                    backgroundColor = if (isOverdue) GlassDangerBg else GlassWarningBg,
                    borderColorEnd = if (isOverdue) GlassDangerBorder else GlassWarningBorder,
                    shape = RoundedCornerShape(18.dp),
                    elevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FrostedIconBadge(
                            icon = if (isOverdue) Icons.Default.Warning else Icons.Default.Schedule,
                            tint = if (isOverdue) GlassDangerContent else GlassWarningContent,
                            containerColor = Color.White.copy(alpha = 0.85f),
                            borderColor = if (isOverdue) GlassDangerBorder else GlassWarningBorder,
                            shape = CircleShape,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOverdue) "TRANSAKSI DIKUNCI (LUPA TUTUP HARI)" else "KASIR BELUM BUKA HARI INI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = if (isOverdue) GlassDangerContent else GlassWarningContent
                            )
                            Text(
                                text = if (isOverdue) {
                                    "Wajib lakukan Tutup Hari & collection tanggal sebelumnya."
                                } else {
                                    "Wajib Buka Hari terlebih dahulu untuk transaksi."
                                },
                                fontSize = 10.5.sp,
                                color = GlassTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (isOverdue) viewModel.requestCloseDay(isOverdue = true) else viewModel.requestOpenDay()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = if (isOverdue) "Tutup" else "Buka Hari",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(4.2f)
                            .fillMaxHeight()
                    ) {
                        FrostedSectionHeader(
                            title = "Keranjang Belanja",
                            subtitle = "$totalItemCount item dipilih",
                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                        )
                        FrostedGlassCard(
                            tinted = true,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            ) {
                                if (!isCartNotEmpty) {
                                    item {
                                        Box(
                                            modifier = Modifier.fillParentMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                FrostedIconBadge(
                                                    icon = Icons.Default.ShoppingCart,
                                                    tint = NavBarActiveContent.copy(alpha = 0.45f),
                                                    containerColor = Color.White,
                                                    size = 56.dp,
                                                    iconSize = 26.dp,
                                                    shape = CircleShape
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text("Keranjang Kosong", color = GlassTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
                        }

                        if (isCartNotEmpty) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        ambientColor = NavBarShadow.copy(alpha = 0.16f),
                                        spotColor = TealPrimary.copy(alpha = 0.24f),
                                        clip = false
                                    )
                                    .clip(CircleShape)
                                    .background(NavBarSurface)
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(listOf(NavBarBorderTop, NavBarBorderBottom)),
                                        shape = CircleShape
                                    )
                                    .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = "Total ($totalItemCount Item)", fontSize = 10.5.sp, color = GlassTextSecondary)
                                    Text(
                                        text = formatRupiah(viewModel.getCartTotal()),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp,
                                        color = TealTertiary
                                    )
                                }
                                Button(
                                    onClick = { showCheckoutSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("bayar_cart_button_landscape")
                                ) {
                                    Text("Bayar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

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
                AnimatedVisibility(
                    visible = isCartNotEmpty,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        FrostedSectionHeader(
                            title = "Keranjang Belanja",
                            subtitle = "$totalItemCount item dipilih",
                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                        )
                        FrostedGlassCard(
                            tinted = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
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
                }

                Spacer(modifier = Modifier.height(10.dp))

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
        val variantsForProd = allVariants.filter { it.productId == custProd.id }
        ProductCustomizerDialog(
            product = custProd,
            variants = variantsForProd,
            toppings = allToppings,
            onDismiss = { customizingProduct = null },
            onConfirm = { variant, selectedToppings, notes, qty ->
                viewModel.addOrderToCart(
                    product = custProd,
                    variant = variant,
                    toppings = selectedToppings,
                    notes = notes,
                    quantity = qty
                )
                customizingProduct = null
            }
        )
    }

    if (showCheckoutSheet) {
        Dialog(onDismissRequest = { showCheckoutSheet = false }) {
            FrostedGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(26.dp),
                backgroundColor = Color(0xFAFFFFFF),
                elevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FrostedSectionHeader(
                        title = "Selesaikan Transaksi",
                        subtitle = "$totalItemCount item siap dibayar"
                    )

                    Text("Nama Pelanggan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassTextSecondary)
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
                            shape = RoundedCornerShape(14.dp)
                        )

                        var customerExpanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { customerExpanded = true },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, GlassBorderSubtle),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(selectedCustomer?.name ?: "Daftar", fontSize = 12.sp, color = NavBarActiveContent)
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

                    Text("Metode Pembayaran", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassTextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("CASH", "QRIS", "PIUTANG").forEach { method ->
                            val isSelected = paymentMethod == method
                            val bgBrush = if (isSelected) {
                                Brush.horizontalGradient(listOf(NavBarPillStart, NavBarPillEnd))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFFF6FAFA), Color(0xFFF6FAFA)))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .background(bgBrush)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) TealPrimary else GlassBorderSubtle,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.setPaymentMethod(method) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = method,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) NavBarActiveContent else GlassTextSecondary
                                )
                            }
                        }
                    }

                    if (paymentMethod == "CASH") {
                        OutlinedTextField(
                            value = paidAmount,
                            onValueChange = { viewModel.setPaidAmount(it.filter { ch -> ch.isDigit() }) },
                            label = { Text("Jumlah Bayar") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Text("Masukkan nominal bayar...") },
                            trailingIcon = {
                                if (paidAmount.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setPaidAmount("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Kosongkan nominal", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        )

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
                                FrostedCapsuleChip(
                                    label = label,
                                    selected = paidAmount.toIntOrNull() == cash,
                                    onClick = { viewModel.setPaidAmount(cash.toString()) }
                                )
                            }
                        }
                    }

                    Text("Promo / Diskon Transaksi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassTextSecondary)
                    val activePromos = promos.filter { it.isActive }
                    val selPromo = selectedPromo
                    if (selPromo != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlassPillSurface,
                            border = BorderStroke(1.dp, NavBarPillBorder),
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
                                        tint = TealPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = selPromo.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = TealTertiary
                                        )
                                        val discText = if (selPromo.discountPercent > 0.0) {
                                            "Diskon ${selPromo.discountPercent.toInt()}% (${if (selPromo.applyScope == "SELECTED") "Produk Pilihan" else "Semua Produk"})"
                                        } else {
                                            "Potongan ${formatRupiah(selPromo.value)}"
                                        }
                                        Text(text = discText, fontSize = 11.sp, color = TealPrimary)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { showPromoSelectionDialog = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Ganti", fontSize = 11.sp, color = TealPrimary, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { viewModel.selectPromo(null) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Hapus promo", tint = GlassDangerContent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showPromoSelectionDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, GlassBorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NavBarActiveContent)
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
                                        FrostedCapsuleChip(
                                            label = label,
                                            selected = false,
                                            icon = Icons.Default.Percent,
                                            onClick = { viewModel.selectPromo(p) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GlassDivider)

                    val subTotal = viewModel.getCartSubtotal()
                    val diskon = viewModel.getCartDiscount()
                    val diskonItem = viewModel.getCartItemDiscountsTotal()
                    val totalAkhir = viewModel.getCartTotal()

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", fontSize = 12.sp, color = GlassTextSecondary)
                            Text(formatRupiah(subTotal), fontSize = 12.sp, color = GlassTextPrimary)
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
                            Text("Total Akhir", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
                            Text(formatRupiah(totalAkhir), fontSize = 15.sp, fontWeight = FontWeight.Black, color = TealPrimary)
                        }
                        if (paymentMethod == "CASH" && paidAmount.isNotBlank()) {
                            val paidVal = paidAmount.toDoubleOrNull() ?: 0.0
                            val shortfall = totalAkhir - paidVal
                            if (shortfall > 0.0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Kurang Bayar", fontSize = 12.sp, color = GlassDangerContent, fontWeight = FontWeight.SemiBold)
                                    Text(formatRupiah(shortfall), fontSize = 12.sp, color = GlassDangerContent, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Kembalian", fontSize = 12.sp, color = GlassTextSecondary)
                                    Text(formatRupiah(viewModel.getChangeAmount()), fontSize = 12.sp, color = TealPrimary, fontWeight = FontWeight.Bold)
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
                                    delay(250)
                                    viewModel.checkout(context)
                                    isProcessingCheckout = false
                                    showCheckoutSheet = false
                                }
                            }
                        },
                        enabled = !isProcessingCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("submit_checkout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = CircleShape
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
                            Text("Selesaikan Transaksi", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
