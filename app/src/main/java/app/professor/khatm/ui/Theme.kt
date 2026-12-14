package app.professor.khatm.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import app.professor.khatm.R
import app.professor.khatm.data.Prefs

val Vazir = FontFamily(
    Font(R.font.vazir_regular, FontWeight.Normal),
    Font(R.font.vazir_medium, FontWeight.Medium),
    Font(R.font.vazir_bold, FontWeight.Bold),
    Font(R.font.vazir_bold, FontWeight.SemiBold),
)
val QuranFont = FontFamily(Font(R.font.amiri_quran))

object K {
    val Emerald = Color(0xFF0F5C46)
    val EmeraldDeep = Color(0xFF0A3B2E)
    val EmeraldNight = Color(0xFF061A15)
    val Mint = Color(0xFF4FC59A)
    val Gold = Color(0xFFD9B45A)
    val GoldDeep = Color(0xFFB8892E)
    val Cream = Color(0xFFFBF6EA)
    val Ink = Color(0xFF1B2420)
}

class Extra(val gold: Color, val headerTop: Color, val headerBottom: Color, val card: Color, val soft: Color, val dark: Boolean)
val LocalExtra = staticCompositionLocalOf { Extra(K.GoldDeep, K.Emerald, K.EmeraldDeep, Color.White, Color(0xFFEFE8D6), false) }

private val LightColors = lightColorScheme(
    primary = K.Emerald, onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EEE3), onPrimaryContainer = K.EmeraldDeep,
    secondary = K.GoldDeep, onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5E7C2), onSecondaryContainer = Color(0xFF4A3608),
    background = K.Cream, onBackground = K.Ink,
    surface = Color.White, onSurface = K.Ink,
    surfaceVariant = Color(0xFFF1EBDC), onSurfaceVariant = Color(0xFF5D655F),
    outline = Color(0xFFD8CFB8),
    surfaceContainer = Color(0xFFF7F1E3), surfaceContainerHigh = Color.White, surfaceContainerLow = Color(0xFFFBF7EE),
)

private val DarkColors = darkColorScheme(
    primary = K.Mint, onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF0F4A3A), onPrimaryContainer = Color(0xFFBFF0DC),
    secondary = K.Gold, onSecondary = Color(0xFF3E2C00),
    secondaryContainer = Color(0xFF4A3A14), onSecondaryContainer = Color(0xFFF7E3B0),
    background = Color(0xFF07130F), onBackground = Color(0xFFECE5D3),
    surface = Color(0xFF0E1F19), onSurface = Color(0xFFECE5D3),
    surfaceVariant = Color(0xFF15291F), onSurfaceVariant = Color(0xFFB6BDB2),
    outline = Color(0xFF2E4A3E),
    surfaceContainer = Color(0xFF102119), surfaceContainerHigh = Color(0xFF14281F), surfaceContainerLow = Color(0xFF0B1A14),
)

private fun typo(): Typography {
    val b = Typography()
    fun TextStyle.v() = this.copy(fontFamily = Vazir)
    return Typography(
        displayLarge = b.displayLarge.v(), displayMedium = b.displayMedium.v(), displaySmall = b.displaySmall.v(),
        headlineLarge = b.headlineLarge.v(), headlineMedium = b.headlineMedium.v(), headlineSmall = b.headlineSmall.v(),
        titleLarge = b.titleLarge.v().copy(fontWeight = FontWeight.Bold), titleMedium = b.titleMedium.v().copy(fontWeight = FontWeight.Bold),
        titleSmall = b.titleSmall.v(), bodyLarge = b.bodyLarge.v(), bodyMedium = b.bodyMedium.v(), bodySmall = b.bodySmall.v(),
        labelLarge = b.labelLarge.v(), labelMedium = b.labelMedium.v(), labelSmall = b.labelSmall.v(),
    )
}

@Composable
fun KhatmTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    val dark = forceDark || when (Prefs.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val extra = if (dark) Extra(K.Gold, Color(0xFF0F4A3A), Color(0xFF07130F), Color(0xFF0E1F19), Color(0xFF15291F), true)
    else Extra(K.GoldDeep, Color(0xFF137257), K.EmeraldDeep, Color.White, Color(0xFFF1EADA), false)
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = typo()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalExtra provides extra) {
            content()
        }
    }
}
