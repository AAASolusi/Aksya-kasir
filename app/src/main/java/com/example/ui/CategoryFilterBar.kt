package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val totalCount = products.count { it.stockQuantity > 0 }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        // "Semua" Category Chip
        item {
            CategoryChipItem(
                label = "Semua",
                icon = Icons.Default.GridView,
                count = totalCount,
                isSelected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) }
            )
        }

        items(categories, key = { it.id }) { cat ->
            val catProductCount = products.count { it.categoryId == cat.id && it.stockQuantity > 0 }
            val catIcon = getCategoryIcon(cat.name)

            CategoryChipItem(
                label = cat.name,
                icon = catIcon,
                count = catProductCount,
                isSelected = selectedCategoryId == cat.id,
                onClick = { onSelectCategory(cat.id) }
            )
        }
    }
}

@Composable
fun CategoryChipItem(
    label: String,
    icon: ImageVector,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF007A7E) else Color(0xFFEAF5F5),
        animationSpec = tween(durationMillis = 200),
        label = "bgColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF111D1D),
        animationSpec = tween(durationMillis = 200),
        label = "contentColor"
    )

    val badgeBgColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF004D40) else Color(0xFFD2ECEC),
        animationSpec = tween(durationMillis = 200),
        label = "badgeBgColor"
    )

    val badgeTextColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF004D40),
        animationSpec = tween(durationMillis = 200),
        label = "badgeTextColor"
    )

    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color(0xFF004D40) else Color(0xFF79747E).copy(alpha = 0.2f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )

            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (count >= 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBgColor)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor
                    )
                }
            }
        }
    }
}

fun getCategoryIcon(categoryName: String): ImageVector {
    val nameLower = categoryName.lowercase()
    return when {
        nameLower.contains("kopi") || nameLower.contains("coffee") || nameLower.contains("minum") -> Icons.Default.Coffee
        nameLower.contains("makan") || nameLower.contains("nasi") || nameLower.contains("mie") -> Icons.Default.Restaurant
        nameLower.contains("snack") || nameLower.contains("camil") || nameLower.contains("roti") -> Icons.Default.BakeryDining
        nameLower.contains("promo") || nameLower.contains("paket") -> Icons.Default.LocalOffer
        else -> Icons.Default.Category
    }
}
