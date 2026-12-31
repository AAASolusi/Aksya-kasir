package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Category
import com.example.data.Product

@Composable
fun CategoryFilterBar(
    categories: List<Category>,
    products: List<Product>,
    selectedCategoryId: Int?,
    onSelectCategory: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val selectedCategoryName = if (selectedCategoryId == null) {
        "Semua Kategori"
    } else {
        categories.find { it.id == selectedCategoryId }?.name ?: "Kategori"
    }

    val selectedCount = if (selectedCategoryId == null) {
        products.count { it.stockQuantity > 0 }
    } else {
        products.count { it.categoryId == selectedCategoryId && it.stockQuantity > 0 }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0xFFEAF5F5),
                contentColor = Color(0xFF004D40)
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF007A7E))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filter Kategori",
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFF007A7E)
                    )
                    Text(
                        text = "Kategori: $selectedCategoryName",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF111D1D)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF007A7E)
                    ) {
                        Text(
                            text = "$selectedCount Produk",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = Color(0xFF007A7E)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(Color.White)
        ) {
            val totalAllCount = products.count { it.stockQuantity > 0 }
            DropdownMenuItem(
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = null,
                                tint = if (selectedCategoryId == null) Color(0xFF007A7E) else Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Semua Kategori",
                                fontWeight = if (selectedCategoryId == null) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedCategoryId == null) Color(0xFF007A7E) else Color(0xFF1D1B20)
                            )
                        }
                        Text(
                            text = "($totalAllCount)",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                onClick = {
                    onSelectCategory(null)
                    expanded = false
                }
            )

            HorizontalDivider()

            categories.forEach { cat ->
                val catCount = products.count { it.categoryId == cat.id && it.stockQuantity > 0 }
                val isSelected = selectedCategoryId == cat.id

                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color(0xFF007A7E) else Color(0xFF1D1B20)
                            )
                            Text(
                                text = "($catCount)",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    },
                    onClick = {
                        onSelectCategory(cat.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
