package com.aurvyon.os.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.aurvyon.os.R

private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_variable, FontWeight.W300),
    Font(R.font.space_grotesk_variable, FontWeight.W400),
    Font(R.font.space_grotesk_variable, FontWeight.W500),
    Font(R.font.space_grotesk_variable, FontWeight.W600),
    Font(R.font.space_grotesk_variable, FontWeight.W700)
)

val AurvyonMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal)
)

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
    MaterialTheme(colorScheme = AurvyonColors) {
        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(
                fontFamily = SpaceGrotesk
            )
        ) {
            content()
        }
    }
}
