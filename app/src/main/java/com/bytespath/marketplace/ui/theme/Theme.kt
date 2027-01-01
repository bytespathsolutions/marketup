
package com.bytespath.marketplace.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun MarketplaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    brandColor: Color = DefaultBrandOrange,
    content: @Composable () -> Unit
) {
    val darkColorScheme = darkColorScheme(
        primary = brandColor,
        onPrimary = BrandWhite,
        secondary = Grey700,
        onSecondary = BrandWhite,

        background = Color(0xFF090A0C),
        onBackground = Color(0xFFF4F4F5),

        surface = Color(0xFF121418),
        onSurface = Color(0xFFF4F4F5),

        surfaceVariant = Color(0xFF1A1D23),
        onSurfaceVariant = Color(0xFF9297A1),

        surfaceContainerLowest = Color(0xFF070809),
        surfaceContainerLow = Color(0xFF0D0F12),
        surfaceContainer = Color(0xFF121418),
        surfaceContainerHigh = Color(0xFF1A1D23),
        surfaceContainerHighest = Color(0xFF20242B),

        primaryContainer = brandColor.copy(alpha = 0.14f),
        onPrimaryContainer = brandColor,

        outline = Color(0xFF292D35),
        outlineVariant = Color(0xFF22252C),

        error = Error,
        errorContainer = ErrorDark,
        onError = BrandWhite
    )

    val lightColorScheme = lightColorScheme(
        primary = brandColor,
        onPrimary = BrandWhite,
        secondary = Grey700,
        onSecondary = BrandWhite,
        surface = BrandWhite,
        onSurface = OnSurface,
        background = Grey50,
        onBackground = OnSurface,
        primaryContainer = brandColor.copy(alpha = 0.14f),
        onPrimaryContainer = brandColor,
        surfaceVariant = Grey100,
        onSurfaceVariant = Grey600,
        outline = Grey300,
        outlineVariant = Color.Transparent,
        error = Error,
        errorContainer = ErrorLight,
        surfaceContainer = Grey200
    )

    val colorScheme = if (darkTheme) darkColorScheme else lightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view)
            .isAppearanceLightStatusBars = !darkTheme
    }

    CompositionLocalProvider(
        LocalBrandColor provides brandColor
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
