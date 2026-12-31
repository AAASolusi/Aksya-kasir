package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Cashier Teal Theme Colors (matching app logo & clean white background)
val TealPrimary = Color(0xFF007A7E)
val TealSecondary = Color(0xFFE0F2F1)
val TealTertiary = Color(0xFF004D40)
val TealBackground = Color(0xFFFFFFFF) // Pure clean white background
val TealOnBackground = Color(0xFF0F172A) // Clean slate dark text
val TealSurface = Color.White
val TealContainer = Color(0xFFF0FDFA) // Soft airy mint-white container
val TealActive = Color(0xFFCCFBF1)

val TealDark80 = Color(0xFF80CBC4)
val TealGrey80 = Color(0xFFB2DFDB)
val Mint80 = Color(0xFFA7FFEB)

// Floating Capsule Bottom Navigation Bar Palette
val NavBarSurface = Color(0xEBF7FCFC)        // Frosted mint-white (~92% opacity)
val NavBarBorderTop = Color(0xF5FFFFFF)      // Subtle specular highlight edge
val NavBarBorderBottom = Color(0x26007A7E)   // Soft teal bottom hairline
val NavBarPillStart = Color(0xFFCCFBF1)      // Soft Aqua-Mint sliding pill start
val NavBarPillEnd = Color(0xFFD7F3F2)        // Cool Lagoon-Ice sliding pill end
val NavBarPillBorder = Color(0x2B007A7E)     // Crisp subtle rim around active pill
val NavBarActiveContent = Color(0xFF005F63)  // Deep brand teal (>6.5:1 contrast on pill)
val NavBarInactiveContent = Color(0xFF64748B)// Refined cool slate for inactive items
val NavBarScrimTop = Color(0x00F3FAFA)       // Transparent fade start behind bar
val NavBarScrimMid = Color(0xB8F3FAFA)       // Soft translucent mid scrim
val NavBarScrimBottom = Color(0xF0F3FAFA)    // Gentle merge behind gesture bar
val NavBarShadow = Color(0xFF004D40)         // Deep emerald-tinted shadow
val NavBarBadge = Color(0xFFE65100)          // Warm amber-orange pending alert dot

// Frosted Capsule Teal System Tokens (shared across Dashboard, Billing, and Laporan)
val GlassCanvasBg = Color(0xFFF3FAFA)         // Seamless airy mint-white background
val GlassCardSurface = Color(0xEEFFFFFF)      // Crisp frosted white card surface (~93%)
val GlassCardSurfaceTinted = Color(0xE0F0FDFA)// Subtle mint-tinted hero card surface
val GlassBorderHighlight = Color(0xF8FFFFFF)  // Specular top edge highlight
val GlassBorderSubtle = Color(0x22007A7E)     // Soft teal hairline border
val GlassPillSurface = Color(0xFFE8F6F5)      // Unselected/info cool ice pill surface
val GlassDivider = Color(0x1A007A7E)          // Subtle teal-tinted divider line
val GlassTextPrimary = Color(0xFF0F172A)      // High-contrast slate heading/value text
val GlassTextSecondary = Color(0xFF64748B)    // Refined cool slate caption/label text
val GlassDangerBg = Color(0xFFFFF1F2)         // Soft rose tint for errors/deficits
val GlassDangerBorder = Color(0x33E11D48)     // Subtle rose hairline
val GlassDangerContent = Color(0xFFBE123C)    // Crisp accessible crimson
val GlassWarningBg = Color(0xFFFFF7ED)        // Soft amber tint for warnings/pending
val GlassWarningBorder = Color(0x33EA580C)    // Subtle amber hairline
val GlassWarningContent = Color(0xFFC2410C)   // Crisp accessible amber-orange
val GlassSuccessBg = Color(0xFFECFDF5)        // Soft emerald tint for positive states
val GlassSuccessBorder = Color(0x33059669)    // Subtle emerald hairline
val GlassSuccessContent = Color(0xFF047857)   // Crisp accessible emerald

// Backward compatibility aliases
val PurplePrimary = TealPrimary
val PurpleSecondary = TealSecondary
val PurpleTertiary = TealTertiary
val PurpleBackground = TealBackground
val PurpleOnBackground = TealOnBackground
val PurpleSurface = TealSurface
val PurpleContainer = TealContainer
val PurpleActive = TealActive
val PurpleDark80 = TealDark80
val PurpleGrey80 = TealGrey80
val Pink80 = Mint80
