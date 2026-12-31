package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.Screen
import com.example.ui.theme.NavBarActiveContent
import com.example.ui.theme.NavBarBadge
import com.example.ui.theme.NavBarBorderBottom
import com.example.ui.theme.NavBarBorderTop
import com.example.ui.theme.NavBarInactiveContent
import com.example.ui.theme.NavBarPillBorder
import com.example.ui.theme.NavBarPillEnd
import com.example.ui.theme.NavBarPillStart
import com.example.ui.theme.NavBarScrimBottom
import com.example.ui.theme.NavBarScrimMid
import com.example.ui.theme.NavBarScrimTop
import com.example.ui.theme.NavBarShadow
import com.example.ui.theme.NavBarSurface
import com.example.ui.theme.TealPrimary

data class FloatingNavItem(
    val id: String,
    val label: String,
    val screen: Screen,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Primary top-level destinations displayed inside the floating capsule navigation bar.
 * Role-aware so cashiers see 4 spacious tabs while admins also have direct access to Settings.
 */
fun buildPrimaryFloatingNavItems(
    isAdmin: Boolean,
    pendingStockCount: Int
): List<FloatingNavItem> = buildList {
    add(
        FloatingNavItem(
            id = "beranda",
            label = "Beranda",
            screen = Screen.DASHBOARD,
            activeIcon = Icons.Rounded.Home,
            inactiveIcon = Icons.Outlined.Home
        )
    )
    add(
        FloatingNavItem(
            id = "stok",
            label = "Stok",
            screen = Screen.STOK,
            activeIcon = Icons.Rounded.Inventory2,
            inactiveIcon = Icons.Outlined.Inventory2,
            badgeCount = if (isAdmin) pendingStockCount else 0
        )
    )
    add(
        FloatingNavItem(
            id = "riwayat",
            label = "Riwayat",
            screen = Screen.TRANSAKSI_HISTORY,
            activeIcon = Icons.Rounded.ReceiptLong,
            inactiveIcon = Icons.Outlined.ReceiptLong
        )
    )
    add(
        FloatingNavItem(
            id = "laporan",
            label = "Laporan",
            screen = Screen.LAPORAN,
            activeIcon = Icons.Rounded.Assessment,
            inactiveIcon = Icons.Outlined.Assessment
        )
    )
    if (isAdmin) {
        add(
            FloatingNavItem(
                id = "atur",
                label = "Atur",
                screen = Screen.PENGATURAN,
                activeIcon = Icons.Rounded.Settings,
                inactiveIcon = Icons.Outlined.Settings
            )
        )
    }
}

/**
 * Screens where the floating capsule navigation bar is visible.
 * Checkout, receipt, login, and modal-style management screens hide it to avoid bar collisions.
 */
fun shouldShowFloatingNavBar(screen: Screen): Boolean = when (screen) {
    Screen.DASHBOARD,
    Screen.ADMIN,
    Screen.STOK,
    Screen.TRANSAKSI_HISTORY,
    Screen.LAPORAN,
    Screen.PENGATURAN -> true
    else -> false
}

/**
 * Floating full-capsule navigation bar with:
 * 1. Full rounded capsule shape & soft teal-tinted floating elevation.
 * 2. Smooth spring-animated sliding pill indicator.
 * 3. Filled/Rounded active icons vs Outlined inactive icons with crisp single-line labels.
 * 4. Soft non-blocking bottom gradient scrim so scrolling content dissolves cleanly behind it.
 */
@Composable
fun FloatingCapsuleNavBar(
    items: List<FloatingNavItem>,
    currentScreen: Screen,
    onSelect: (FloatingNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val normalizedScreen = if (currentScreen == Screen.ADMIN) Screen.DASHBOARD else currentScreen
    val selectedIndex = items.indexOfFirst { it.screen == normalizedScreen }
    val navInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Non-blocking soft bottom scrim so scrolled content blends naturally behind the bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp + navInsetBottom)
                .background(
                    Brush.verticalGradient(
                        0.0f to NavBarScrimTop,
                        0.45f to NavBarScrimMid,
                        1.0f to NavBarScrimBottom
                    )
                )
        )

        // Floating frosted capsule container
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(64.dp)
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
                    brush = Brush.verticalGradient(
                        colors = listOf(NavBarBorderTop, NavBarBorderBottom)
                    ),
                    shape = CircleShape
                )
                .padding(5.dp)
                .testTag("floating_capsule_nav_bar")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / items.size
                val pillOffset by animateDpAsState(
                    targetValue = if (selectedIndex >= 0) tabWidth * selectedIndex else 0.dp,
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "floating_nav_pill_offset"
                )
                val pillAlpha by animateFloatAsState(
                    targetValue = if (selectedIndex >= 0) 1f else 0f,
                    animationSpec = tween(durationMillis = 180),
                    label = "floating_nav_pill_alpha"
                )

                // Sliding active pill indicator
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .graphicsLayer { alpha = pillAlpha }
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(NavBarPillStart, NavBarPillEnd)
                            )
                        )
                        .border(
                            width = 0.5.dp,
                            color = NavBarPillBorder,
                            shape = CircleShape
                        )
                )

                // Navigation items row overlaid directly on top of the sliding pill
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val contentTint by animateColorAsState(
                            targetValue = if (isSelected) NavBarActiveContent else NavBarInactiveContent,
                            animationSpec = tween(durationMillis = 200),
                            label = "floating_nav_tint_${item.id}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "floating_nav_scale_${item.id}"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .semantics {
                                    selected = isSelected
                                    contentDescription = if (item.badgeCount > 0) {
                                        "${item.label}, ${item.badgeCount} perlu verifikasi"
                                    } else {
                                        item.label
                                    }
                                }
                                .clickable(role = Role.Tab) { onSelect(item) }
                                .testTag("nav_tab_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = if (isSelected) item.activeIcon else item.inactiveIcon,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    if (item.badgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 3.dp, y = (-2).dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(NavBarBadge)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    color = contentTint,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 0.1.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
