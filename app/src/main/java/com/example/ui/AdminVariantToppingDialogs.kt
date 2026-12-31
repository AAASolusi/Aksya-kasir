package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.CashierViewModel
import com.example.data.Product
import com.example.data.ProductTopping
import com.example.data.ProductVariant
import com.example.formatRupiah

// ----------------------------------------------------
// 1. ADMIN VARIANT / RASA MANAGER DIALOG
// ----------------------------------------------------
@Composable
fun AdminVariantManagerDialog(
    product: Product,
    variants: List<ProductVariant>,
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    var editingVariant by remember { mutableStateOf<ProductVariant?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var variantToDelete by remember { mutableStateOf<ProductVariant?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Tune, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(20.dp))
                            Text(
                                text = "Atur Pilihan Rasa / Varian",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF1D1B20)
                            )
                        }
                        Text(
                            text = product.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF007A7E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(30.dp)
                            .background(Color(0xFFF0F0F0), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.DarkGray, modifier = Modifier.size(16.dp))
                    }
                }

                HorizontalDivider(color = Color(0xFFEEEEEE))

                if (variants.isNotEmpty()) {
                    val totalVariantStock = variants.sumOf { it.stockQuantity }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Layers, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (variants.size > 1) "Total Stok Terakumulasi (${variants.size} Varian):" else "Total Stok Produk (1 Varian):",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF007A7E)
                                )
                            }
                            Text(
                                text = "$totalVariantStock Unit",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF007A7E)
                            )
                        }
                    }
                }

                // List of variants
                if (variants.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada varian rasa untuk produk ini.\nKlik tombol di bawah untuk menambah.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(variants, key = { it.id }) { v ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FBFB)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFE0ECEC)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = v.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1D1B20)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (v.priceAdjustment > 0.0) "+${formatRupiah(v.priceAdjustment)}" else "Harga Normal",
                                                fontSize = 11.sp,
                                                color = Color(0xFF007A7E),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Surface(
                                                color = if (v.stockQuantity > 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = if (v.stockQuantity > 0) "Stok: ${v.stockQuantity}" else "Habis",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (v.stockQuantity > 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { editingVariant = v },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF007A7E), modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { variantToDelete = v },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFD32F2F), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Add button
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Rasa / Varian Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    // Add Variant Dialog Form
    if (showAddDialog) {
        VariantFormDialog(
            title = "Tambah Varian: ${product.name}",
            initialVariant = null,
            productId = product.id,
            onDismiss = { showAddDialog = false },
            onConfirm = { newVar ->
                viewModel.saveVariant(newVar)
                showAddDialog = false
            }
        )
    }

    // Edit Variant Dialog Form
    if (editingVariant != null) {
        VariantFormDialog(
            title = "Edit Varian: ${editingVariant!!.name}",
            initialVariant = editingVariant,
            productId = product.id,
            onDismiss = { editingVariant = null },
            onConfirm = { updatedVar ->
                viewModel.saveVariant(updatedVar)
                editingVariant = null
            }
        )
    }

    // Delete Confirmation
    if (variantToDelete != null) {
        AlertDialog(
            onDismissRequest = { variantToDelete = null },
            title = { Text("Hapus Varian Rasa?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus varian '${variantToDelete!!.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteVariant(variantToDelete!!)
                        variantToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { variantToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun VariantFormDialog(
    title: String,
    initialVariant: ProductVariant?,
    productId: Int,
    onDismiss: () -> Unit,
    onConfirm: (ProductVariant) -> Unit
) {
    var name by remember { mutableStateOf(initialVariant?.name ?: "") }
    var priceAdjStr by remember { mutableStateOf(initialVariant?.priceAdjustment?.toInt()?.toString() ?: "0") }
    var stockStr by remember { mutableStateOf(initialVariant?.stockQuantity?.toString() ?: "30") }
    var sku by remember { mutableStateOf(initialVariant?.sku ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF007A7E))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Rasa / Varian") },
                    placeholder = { Text("Contoh: Rasa Rendang, Pedas Sedang, Jeruk Peras") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priceAdjStr,
                    onValueChange = { priceAdjStr = it },
                    label = { Text("Tambahan Harga (Rp)") },
                    placeholder = { Text("0 jika sama dengan harga produk") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = stockStr,
                    onValueChange = { stockStr = it },
                    label = { Text("Stok Fisik Varian") },
                    placeholder = { Text("Contoh: 30") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val priceAdj = priceAdjStr.toDoubleOrNull() ?: 0.0
                                val stock = stockStr.toIntOrNull() ?: 0
                                onConfirm(
                                    ProductVariant(
                                        id = initialVariant?.id ?: 0,
                                        productId = productId,
                                        name = name.trim(),
                                        priceAdjustment = priceAdj,
                                        stockQuantity = stock,
                                        sku = sku.trim()
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 2. ADMIN TOPPING MANAGER DIALOG
// ----------------------------------------------------
@Composable
fun AdminToppingManagerDialog(
    toppings: List<ProductTopping>,
    viewModel: CashierViewModel,
    onDismiss: () -> Unit
) {
    var editingTopping by remember { mutableStateOf<ProductTopping?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var toppingToDelete by remember { mutableStateOf<ProductTopping?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }

    val filteredToppings = remember(toppings, selectedCategoryFilter) {
        if (selectedCategoryFilter == "ALL") toppings
        else toppings.filter { it.applicableCategory.equals(selectedCategoryFilter, ignoreCase = true) || it.applicableCategory.equals("ALL", ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(imageVector = Icons.Default.Layers, contentDescription = null, tint = Color(0xFF007A7E), modifier = Modifier.size(22.dp))
                        Text(
                            text = "Kelola Topping Toko (${toppings.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1D1B20)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(30.dp)
                            .background(Color(0xFFF0F0F0), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.DarkGray, modifier = Modifier.size(16.dp))
                    }
                }

                // Category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL" to "Semua", "NASI" to "Nasi", "MINUMAN" to "Minuman", "INDOMIE" to "Indomie / Mie").forEach { (catKey, catLabel) ->
                        val isSelected = selectedCategoryFilter == catKey
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) Color(0xFF007A7E) else Color(0xFFF0F4F4),
                            modifier = Modifier.clickable { selectedCategoryFilter = catKey }
                        ) {
                            Text(
                                text = catLabel,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF333333),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFEEEEEE))

                // List of toppings
                if (filteredToppings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada topping yang terdaftar.\nKlik tombol di bawah untuk menambah.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredToppings, key = { it.id }) { top ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FBFB)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFE0ECEC)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = top.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1D1B20)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = formatRupiah(top.price),
                                                fontSize = 11.sp,
                                                color = Color(0xFF007A7E),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = if (top.stockQuantity > 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = if (top.stockQuantity > 0) "Stok: ${top.stockQuantity}" else "Habis",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (top.stockQuantity > 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            Surface(
                                                color = Color(0xFFE0F7FA),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = top.applicableCategory,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF00838F),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { editingTopping = top },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF007A7E), modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { toppingToDelete = top },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFD32F2F), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Add button
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Topping Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    // Add Topping Dialog Form
    if (showAddDialog) {
        ToppingFormDialog(
            title = "Tambah Topping Baru",
            initialTopping = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newTop ->
                viewModel.saveTopping(newTop)
                showAddDialog = false
            }
        )
    }

    // Edit Topping Dialog Form
    if (editingTopping != null) {
        ToppingFormDialog(
            title = "Edit Topping: ${editingTopping!!.name}",
            initialTopping = editingTopping,
            onDismiss = { editingTopping = null },
            onConfirm = { updatedTop ->
                viewModel.saveTopping(updatedTop)
                editingTopping = null
            }
        )
    }

    // Delete Confirmation
    if (toppingToDelete != null) {
        AlertDialog(
            onDismissRequest = { toppingToDelete = null },
            title = { Text("Hapus Topping?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus topping '${toppingToDelete!!.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTopping(toppingToDelete!!)
                        toppingToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { toppingToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun ToppingFormDialog(
    title: String,
    initialTopping: ProductTopping?,
    onDismiss: () -> Unit,
    onConfirm: (ProductTopping) -> Unit
) {
    var name by remember { mutableStateOf(initialTopping?.name ?: "") }
    var priceStr by remember { mutableStateOf(initialTopping?.price?.toInt()?.toString() ?: "3000") }
    var stockStr by remember { mutableStateOf(initialTopping?.stockQuantity?.toString() ?: "50") }
    var applicableCategory by remember { mutableStateOf(initialTopping?.applicableCategory ?: "ALL") }
    var catDropdownExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF007A7E))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Topping") },
                    placeholder = { Text("Contoh: Telor Dadar, Boba, Cincau") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Harga Topping (Rp)") },
                    placeholder = { Text("Contoh: 3000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = stockStr,
                    onValueChange = { stockStr = it },
                    label = { Text("Stok Fisik Topping") },
                    placeholder = { Text("Contoh: 50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category target dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { catDropdownExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kategori Menu: $applicableCategory", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }

                    DropdownMenu(
                        expanded = catDropdownExpanded,
                        onDismissRequest = { catDropdownExpanded = false }
                    ) {
                        listOf("ALL" to "Semua Menu (ALL)", "NASI" to "Menu Nasi", "MINUMAN" to "Menu Minuman", "INDOMIE" to "Menu Indomie / Mie", "SNACK" to "Menu Snack").forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    applicableCategory = key
                                    catDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val price = priceStr.toDoubleOrNull() ?: 0.0
                                val stock = stockStr.toIntOrNull() ?: 0
                                onConfirm(
                                    ProductTopping(
                                        id = initialTopping?.id ?: 0,
                                        name = name.trim(),
                                        price = price,
                                        stockQuantity = stock,
                                        applicableCategory = applicableCategory
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
