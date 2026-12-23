package com.nayarabastida.juntoslauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nayarabastida.juntoslauncher.TextScaleOption

/**
 * Tokens dinámicos de color y grosor de bordes para alternar entre modo estándar y alto contraste.
 */
@Immutable
data class JuntosColors(
    val background: Color,
    val surface: Color,
    val cardBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val accentPrimary: Color,
    val borderWidth: Dp,
    val tileBorderWidth: Dp,
    val isHighContrast: Boolean
)

private val StandardJuntosColors = JuntosColors(
    background = WarmBackground,
    surface = CardSurface,
    cardBorder = CardBorder,
    inkPrimary = InkPrimary,
    inkSecondary = InkSecondary,
    accentPrimary = AccentBlue,
    borderWidth = 1.5.dp,
    tileBorderWidth = 2.dp,
    isHighContrast = false
)

private val HighContrastJuntosColors = JuntosColors(
    background = HcBackground,
    surface = HcSurface,
    cardBorder = HcBorder,
    inkPrimary = HcInkPrimary,
    inkSecondary = HcInkSecondary,
    accentPrimary = HcAccentBlue,
    borderWidth = 2.5.dp,
    tileBorderWidth = 3.5.dp,
    isHighContrast = true
)

val LocalJuntosColors = staticCompositionLocalOf { StandardJuntosColors }
val LocalTextScaleOption = staticCompositionLocalOf { TextScaleOption.NORMAL }

object JuntosTheme {
    val colors: JuntosColors
        @Composable get() = LocalJuntosColors.current

    val textScale: TextScaleOption
        @Composable get() = LocalTextScaleOption.current
}

private fun buildColorScheme(colors: JuntosColors) = lightColorScheme(
    primary = colors.accentPrimary,
    onPrimary = Color.White,
    primaryContainer = AccentBlueContainer,
    onPrimaryContainer = colors.inkPrimary,
    background = colors.background,
    onBackground = colors.inkPrimary,
    surface = colors.surface,
    onSurface = colors.inkPrimary,
    surfaceVariant = PeriodBg,
    onSurfaceVariant = colors.inkSecondary,
    error = DangerRed,
    onError = Color.White,
    outline = colors.cardBorder
)

@Composable
fun JuntosLauncherTheme(
    textScaleOption: TextScaleOption = TextScaleOption.NORMAL,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val dynamicColors = if (highContrast) HighContrastJuntosColors else StandardJuntosColors
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * textScaleOption.scaleFactor
    )

    CompositionLocalProvider(
        LocalJuntosColors provides dynamicColors,
        LocalTextScaleOption provides textScaleOption,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = buildColorScheme(dynamicColors),
            typography = JuntosTypography,
            content = content
        )
    }
}