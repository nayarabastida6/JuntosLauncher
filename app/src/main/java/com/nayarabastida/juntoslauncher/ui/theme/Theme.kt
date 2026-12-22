package com.nayarabastida.juntoslauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Forzamos esquema claro de alto contraste para evitar confusiones con cambios automáticos de tema
private val JuntosColorScheme = lightColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = AccentBlueContainer,
    onPrimaryContainer = InkPrimary,
    background = WarmBackground,
    onBackground = InkPrimary,
    surface = CardSurface,
    onSurface = InkPrimary,
    surfaceVariant = PeriodBg,
    onSurfaceVariant = InkSecondary,
    error = DangerRed,
    onError = Color.White,
    outline = CardBorder
)

@Composable
fun JuntosLauncherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JuntosColorScheme,
        typography = JuntosTypography,
        content = content
    )
}