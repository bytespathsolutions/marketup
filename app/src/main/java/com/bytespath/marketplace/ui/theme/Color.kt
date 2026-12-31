
package com.bytespath.marketplace.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================
// BRAND PALETTE & ACCENT COLOR SYSTEM
// ============================================================

val DefaultBrandOrange = Color(0xFFF0793D)
val DefaultBrandOrangeLight = Color(0xFFFDF3EC)
val BrandBlack = Color(0xFF000000)
val BrandWhite = Color(0xFFFFFFFF)

// Composition local for active UI Brand / Accent color
val LocalBrandColor = staticCompositionLocalOf { DefaultBrandOrange }

// Dynamic Accent Color (user-customizable theme primary)
val AccentColor: Color
    @Composable
    get() = LocalBrandColor.current

val AccentColorLight: Color
    @Composable
    get() = LocalBrandColor.current.copy(alpha = 0.12f)

val AccentColorDark: Color
    @Composable
    get() = LocalBrandColor.current.copy(alpha = 0.24f)

// BrandOrange alias pointing to dynamic AccentColor for full backward-compatibility
val BrandOrange: Color
    @Composable
    get() = AccentColor

val BrandOrangeLight: Color
    @Composable
    get() = AccentColorLight

val BrandOrangeDark: Color
    @Composable
    get() = AccentColorDark

// Brand Color Options for UI customization
@Suppress("MISSING_DEPENDENCY_SUPERCLASS_IN_TYPE_ARGUMENT")
data class BrandColorOption(
    val name: String,
    val color: Color,
    val hexString: String
)

val BrandColorOptions = listOf(
    BrandColorOption("Sunset Orange", Color(0xFFF0793D), "0xFFF0793D"),
    BrandColorOption("Electric Violet", Color(0xFF7C3AED), "0xFF7C3AED"),
    BrandColorOption("Ocean Blue", Color(0xFF2563EB), "0xFF2563EB"),
    BrandColorOption("Emerald Green", Color(0xFF10B981), "0xFF10B981"),
    BrandColorOption("Crimson Rose", Color(0xFFE11D48), "0xFFE11D48"),
    BrandColorOption("Golden Amber", Color(0xFFF59E0B), "0xFFF59E0B"),
    BrandColorOption("Teal Cyan", Color(0xFF06B6D4), "0xFF06B6D4"),
    BrandColorOption("Hot Pink", Color(0xFFEC4899), "0xFFEC4899")
)

fun parseHexColor(hex: String, defaultColor: Color = DefaultBrandOrange): Color {
    return try {
        val cleanHex = hex.trim().removePrefix("0x").removePrefix("#")
        require(cleanHex.length == 6 || cleanHex.length == 8)
        val colorInt = cleanHex.toLong(16).let {
            if (cleanHex.length == 6) 0xFF000000L or it else it
        }
        Color(colorInt)
    } catch (_: Exception) {
        defaultColor
    }
}

// ============================================================
// NEUTRALS — CLEAN GRAY SCALE
// ============================================================

// Light-theme neutrals
val Grey50 = Color(0xFFF9F9FB)
val Grey100 = Color(0xFFF2F2F7)
val Grey200 = Color(0xFFE5E5EA)
val Grey300 = Color(0xFFD1D1D6)
val Grey400 = Color(0xFFC7C7CC)
val Grey500 = Color(0xFFAEAEB2)
val Grey600 = Color(0xFF8E8E93)
val Grey700 = Color(0xFF636366)
val Grey800 = Color(0xFF48484A)
val Grey900 = Color(0xFF2C2C2E)

// Text colors (light theme)
val OnSurface = Color(0xFF1C1C1E)
val OnSurfaceVariant = Color(0xFF636366)
val OnSurfaceInverse = Color(0xFFFFFFFF)

// ============================================================
// DARK THEME — LAYERED CHARCOAL SURFACES
// ============================================================

// Main screen background
val DarkSurface = Color(0xFF101114)

// Standard cards and containers
val DarkSurfaceVariant = Color(0xFF1B1D22)

// Elevated cards, sheets and nested surfaces
val DarkSurfaceElevated = Color(0xFF24272E)

// Subtle separators and outlines
val DarkOutline = Color(0xFF30343C)

// Dark theme text
val DarkOnSurface = Color(0xFFF4F4F5)
val DarkOnSurfaceVariant = Color(0xFFA1A1AA)

// ============================================================
// SEMANTIC COLORS — CONSISTENT ACROSS THEMES
// ============================================================

val Success = Color(0xFF16834A)
val SuccessLight = Color(0xFFE8F7EE)
val SuccessDark = Color(0xFF1B382B)

val Warning = Color(0xFFF0793D)
val WarningLight = Color(0xFFFFF4E5)
val WarningDark = Color(0xFF3D2E14)

val Error = Color(0xFFFF3B30)
val ErrorLight = Color(0xFFFFEBEE)
val ErrorDark = Color(0xFF3C1F1F)

val Info = Color(0xFF007AFF)
val InfoLight = Color(0xFFEDE9FE)
val InfoDark = Color(0xFF2A2143)

// ============================================================
// LEGACY COMPATIBILITY — KEEP EXISTING NAMES WORKING
// ============================================================

val PrimaryAccent: Color
    @Composable
    get() = LocalBrandColor.current

val PitchBlack = BrandBlack
val PearlWhite = BrandWhite
val PearlSurface = Grey100
val PearlSecondary = Grey200
val CardDark = DarkSurfaceVariant

// ============================================================
// GLASSMORPHISM
// ============================================================

val GlassLight = Color(0xCCFFFFFF)
val GlassDark = Color(0xCC24272E)
val GlassBorderLight = Color(0x33000000)
val GlassBorderDark = Color(0x33FFFFFF)
