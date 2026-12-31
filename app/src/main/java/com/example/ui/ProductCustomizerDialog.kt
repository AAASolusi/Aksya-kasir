package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Product
import com.example.data.ProductTopping
import com.example.data.ProductVariant
import com.example.formatRupiah

@Composable
fun ProductCustomizerDialog(
    product: Product,
    variants: List<ProductVariant>,
    toppings: List<ProductTopping>,
    onDismiss: () -> Unit,
    onConfirm: (variant: ProductVariant?, selectedToppings: List<ProductTopping>, notes: String, quantity: Int) -> Unit
) {
    // Default variant is the first available one with stock > 0, or first
    var selectedVariant by remember {
        mutableStateOf(variants.firstOrNull { it.stockQuantity > 0 } ?: variants.firstOrNull())
    }
    val toppingQuantities = remember { mutableStateMapOf<Int, Int>() }
    var notes by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(1) }

    val effectiveBasePrice = product.price + (selectedVariant?.priceAdjustment ?: 0.0)
    val toppingsTotalPrice = toppingQuantities.entries.sumOf { (topId, qty) ->
        val price = toppings.find { it.id == topId }?.price ?: 0.0
        price * qty
    }
    val unitPrice = effectiveBasePrice + toppingsTotalPrice
    val grandTotal = unitPrice * quantity

    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: Product Title & Base Price
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1D1B20)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Harga Dasar: ${formatRupiah(product.price)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF007A7E)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFF0F0F0), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color.DarkGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFEEEEEE))

                // SECTION 1: Pilih Rasa / Varian (Wajib Pilih 1)
                if (variants.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "1. Pilih Rasa / Varian",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D1B20)
                            )
                            Surface(
                                color = Color(0xFFFFEBEE),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Wajib",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            variants.forEach { v ->
                                val isSelected = selectedVariant?.id == v.id
                                val isOutOfStock = v.stockQuantity <= 0

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isOutOfStock) {
                                            selectedVariant = v
                                        },
                                    color = if (isSelected) Color(0xFFE0F2F1) else if (isOutOfStock) Color(0xFFFAFAFA) else Color(0xFFF9F9F9),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) Color(0xFF007A7E) else Color(0xFFE0E0E0)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { if (!isOutOfStock) selectedVariant = v },
                                                enabled = !isOutOfStock,
                                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF007A7E))
                                            )
                                            Column {
                                                Text(
                                                    text = v.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isOutOfStock) Color.Gray else Color(0xFF1D1B20)
                                                )
                                                if (v.priceAdjustment > 0.0) {
                                                    Text(
                                                        text = "+${formatRupiah(v.priceAdjustment)}",
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF007A7E),
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }

                                        // Stock indicator badge
                                        Surface(
                                            color = if (isOutOfStock) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isOutOfStock) "Stok Habis" else "Stok: ${v.stockQuantity}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isOutOfStock) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFEEEEEE))
                }

                // SECTION 2: Pilih Topping Tambahan (Opsional)
                if (toppings.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (variants.isNotEmpty()) "2. Tambah Topping" else "Pilih Topping",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D1B20)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            toppings.forEach { top ->
                                val currentQty = toppingQuantities[top.id] ?: 0
                                val isSelected = currentQty > 0
                                val isOutOfStock = top.stockQuantity <= 0

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp)),
                                    color = if (isSelected) Color(0xFFE0F2F1) else if (isOutOfStock) Color(0xFFFAFAFA) else Color(0xFFF9F9F9),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) Color(0xFF007A7E) else Color(0xFFE0E0E0)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = top.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isOutOfStock) Color.Gray else Color(0xFF1D1B20)
                                                )
                                                // Topping Stock Badge
                                                Surface(
                                                    color = if (isOutOfStock) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (isOutOfStock) "Habis" else "Stok: ${top.stockQuantity}",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isOutOfStock) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(2.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "+${formatRupiah(top.price)}/porsi",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF007A7E)
                                                )
                                                if (currentQty > 1) {
                                                    Surface(
                                                        color = Color(0xFF007A7E).copy(alpha = 0.12f),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Total: ${formatRupiah(top.price * currentQty)}",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF004D40),
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (isOutOfStock) {
                                            Text(
                                                text = "Habis",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.Gray,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                        } else if (currentQty == 0) {
                                            IconButton(
                                                onClick = {
                                                    if (top.stockQuantity > 0) {
                                                        toppingQuantities[top.id] = 1
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(Color(0xFFE0F2F1), CircleShape)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "Tambah",
                                                    tint = Color(0xFF007A7E),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            // Counter with Stepper [-] [qty] [+]
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .background(Color.White, RoundedCornerShape(20.dp))
                                                    .border(1.dp, Color(0xFF007A7E), RoundedCornerShape(20.dp))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (currentQty <= 1) {
                                                            toppingQuantities.remove(top.id)
                                                        } else {
                                                            toppingQuantities[top.id] = currentQty - 1
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .background(Color(0xFFE0F2F1), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Remove,
                                                        contentDescription = "Kurang",
                                                        tint = Color(0xFF007A7E),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }

                                                Text(
                                                    text = "$currentQty",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF007A7E),
                                                    modifier = Modifier.widthIn(min = 18.dp),
                                                    textAlign = TextAlign.Center
                                                )

                                                val canAddMore = currentQty < top.stockQuantity
                                                IconButton(
                                                    onClick = {
                                                        if (canAddMore) {
                                                            toppingQuantities[top.id] = currentQty + 1
                                                        }
                                                    },
                                                    enabled = canAddMore,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .background(if (canAddMore) Color(0xFF007A7E) else Color(0xFFE0E0E0), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "Tambah",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFEEEEEE))
                }

                // SECTION 3: Catatan Khusus / Request
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Catatan Khusus (Opsional)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D1B20)
                    )

                    // Quick Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Pedas Sedang", "Pedas Mampus", "Tidak Pedas", "Goreng Kering", "Bawang Banyak", "Es Sedikit", "Gula Sedikit").forEach { chipText ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        notes = if (notes.isBlank()) chipText else "$notes, $chipText"
                                    },
                                color = Color(0xFFF0F4F8),
                                border = BorderStroke(0.8.dp, Color(0xFFCFD8DC))
                            ) {
                                Text(
                                    text = "+ $chipText",
                                    fontSize = 11.sp,
                                    color = Color(0xFF37474F),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Contoh: Pedas sedang, sawi banyakin...", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )
                }

                HorizontalDivider(color = Color(0xFFEEEEEE))

                // SECTION 4: Quantity Counter & Total Price
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Jumlah Porsi", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = formatRupiah(grandTotal),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF007A7E)
                        )
                    }

                    // Quantity Counter
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity-- },
                            enabled = quantity > 1,
                            modifier = Modifier
                                .size(34.dp)
                                .background(if (quantity > 1) Color(0xFF007A7E) else Color(0xFFE0E0E0), CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Kurang", tint = Color.White, modifier = Modifier.size(16.dp))
                        }

                        Text(
                            text = quantity.toString(),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        val maxStock = selectedVariant?.stockQuantity ?: product.stockQuantity
                        IconButton(
                            onClick = { if (quantity < maxStock) quantity++ },
                            enabled = quantity < maxStock,
                            modifier = Modifier
                                .size(34.dp)
                                .background(if (quantity < maxStock) Color(0xFF007A7E) else Color(0xFFE0E0E0), CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Confirm Button
                Button(
                    onClick = {
                        val finalToppings = mutableListOf<ProductTopping>()
                        toppingQuantities.forEach { (topId, qty) ->
                            val topping = toppings.find { it.id == topId }
                            if (topping != null && qty > 0) {
                                repeat(qty) {
                                    finalToppings.add(topping)
                                }
                            }
                        }
                        onConfirm(selectedVariant, finalToppings, notes, quantity)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E))
                ) {
                    Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tambah ke Keranjang • ${formatRupiah(grandTotal)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
