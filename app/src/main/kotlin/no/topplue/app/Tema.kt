package no.topplue.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// secondaryContainer brukes til hint, tertiaryContainer til riktige svar og errorContainer til gale.

private val Lys = lightColorScheme(
    primary = Color(0xFF0B5D66),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE9EC),
    onPrimaryContainer = Color(0xFF06363C),
    secondary = Color(0xFFDB9A2E),
    onSecondary = Color(0xFF2E1F00),
    secondaryContainer = Color(0xFFFFE7B8),
    onSecondaryContainer = Color(0xFF402B00),
    tertiary = Color(0xFF22663A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3EEDA),
    onTertiaryContainer = Color(0xFF0E3A1D),
    error = Color(0xFFA83A2B),
    onError = Color.White,
    errorContainer = Color(0xFFFBE0DB),
    onErrorContainer = Color(0xFF561A11),
    background = Color(0xFFF4F8F8),
    onBackground = Color(0xFF132022),
    surface = Color.White,
    onSurface = Color(0xFF132022),
    surfaceVariant = Color(0xFFE1EAEB),
    onSurfaceVariant = Color(0xFF48595C),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFE9F0F1),
    outline = Color(0xFF6E8083),
    outlineVariant = Color(0xFFC7D3D5),
)

private val Moerk = darkColorScheme(
    primary = Color(0xFF7FD0DA),
    onPrimary = Color(0xFF00363C),
    primaryContainer = Color(0xFF0E4C54),
    onPrimaryContainer = Color(0xFFCDE9EC),
    secondary = Color(0xFFF2C465),
    onSecondary = Color(0xFF402B00),
    secondaryContainer = Color(0xFF4E3A0C),
    onSecondaryContainer = Color(0xFFFFE7B8),
    tertiary = Color(0xFF8FD3A3),
    onTertiary = Color(0xFF0E3A1D),
    tertiaryContainer = Color(0xFF1D4A2B),
    onTertiaryContainer = Color(0xFFD3EEDA),
    error = Color(0xFFF3A99D),
    onError = Color(0xFF561A11),
    errorContainer = Color(0xFF662A20),
    onErrorContainer = Color(0xFFFBE0DB),
    background = Color(0xFF0F1718),
    onBackground = Color(0xFFE2EAEB),
    surface = Color(0xFF182325),
    onSurface = Color(0xFFE2EAEB),
    surfaceVariant = Color(0xFF2A383A),
    onSurfaceVariant = Color(0xFFB3C3C5),
    surfaceContainer = Color(0xFF182325),
    surfaceContainerHigh = Color(0xFF223033),
    outline = Color(0xFF87989B),
    outlineVariant = Color(0xFF3A4A4D),
)

@Composable
fun TopplueTema(innhold: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Moerk else Lys, content = innhold)
}
