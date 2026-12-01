package com.aurvyon.os.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AurvyonColors = darkColorScheme(
    primary = SignalOrange,
    onPrimary = Carbon,
    secondary = ElectricBlue,
    onSecondary = Porcelain,
    tertiary = Lime,
    onTertiary = Carbon,
    background = Carbon,
    onBackground = Porcelain,
    surface = Panel,
    onSurface = Porcelain,
    surfaceVariant = PanelSoft,
    onSurfaceVariant = PorcelainMuted,
    outline = Steel
)

@Composable
fun AurvyonTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AurvyonColors, content = content)
}
