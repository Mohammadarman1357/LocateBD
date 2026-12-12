package com.example.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemeMode

private val LocateBdDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF04131D),
    primaryContainer = Color(0xFF0F2B44),
    onPrimaryContainer = DarkPrimary,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF041C0D),
    secondaryContainer = Color(0xFF0C2B1E),
    onSecondaryContainer = DarkSecondary,
    tertiary = DarkAccent,
    onTertiary = Color(0xFF140B29),
    tertiaryContainer = Color(0xFF231942),
    onTertiaryContainer = DarkAccent,
    background = DarkBackground,
    onBackground = DarkMainText,
    surface = DarkSurface,
    onSurface = DarkMainText,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1B2638),
    error = RiskHighRed,
    onError = Color.White,
    errorContainer = Color(0xFF3A1218),
    onErrorContainer = Color(0xFFFCA5A5)
)

private val LocateBdLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEFB),
    onPrimaryContainer = Color(0xFF023E60),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F2ED),
    onSecondaryContainer = Color(0xFF064742),
    tertiary = LightAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = LightBackground,
    onBackground = LightMainText,
    surface = LightSurface,
    onSurface = LightMainText,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Immutable
data class LocateBdExtendedColors(
    val secondarySurface: Color,
    val border: Color,
    val safeGreen: Color,
    val warningAmber: Color,
    val dangerRed: Color,
    val reviewViolet: Color,
    val isDark: Boolean
)

val LocalLocateBdColors = staticCompositionLocalOf {
    LocateBdExtendedColors(
        secondarySurface = DarkSecondarySurface,
        border = DarkBorder,
        safeGreen = RiskSafeGreen,
        warningAmber = RiskModerateAmber,
        dangerRed = RiskHighRed,
        reviewViolet = RiskReviewViolet,
        isDark = true
    )
}

val LocateBdShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LocateBDTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    isBangla: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) LocateBdDarkColorScheme else LocateBdLightColorScheme
    val extendedColors = if (darkTheme) {
        LocateBdExtendedColors(
            secondarySurface = DarkSecondarySurface,
            border = DarkBorder,
            safeGreen = RiskSafeGreen,
            warningAmber = RiskModerateAmber,
            dangerRed = RiskHighRed,
            reviewViolet = RiskReviewViolet,
            isDark = true
        )
    } else {
        LocateBdExtendedColors(
            secondarySurface = LightSecondarySurface,
            border = LightBorder,
            safeGreen = LightSecondary,
            warningAmber = Color(0xFFD97706),
            dangerRed = Color(0xFFDC2626),
            reviewViolet = LightAccent,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalLocateBdColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = locateBdTypography(isBangla = isBangla),
            shapes = LocateBdShapes,
            content = content
        )
    }
}
