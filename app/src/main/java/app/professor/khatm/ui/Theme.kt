package app.professor.khatm.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

/** A colour palette ("ڕووکار"). */
class Palette(
    val name: String,
    val primary: Color,     // main brand colour (headers, buttons in light mode)
    val deep: Color,        // darker shade for gradients
    val night: Color,       // near-black shade for dark mode & lock card
    val light: Color,       // bright accent used as primary in dark mode
    val gold: Color,        // ornament colour
    val goldDeep: Color,    // ornament colour on light backgrounds
    val paper: Color,       // light background
)

object Palettes {
    val ALL = listOf(
        Palette("زمرودی", Color(0xFF0F5C46), Color(0xFF0A3B2E), Color(0xFF061A15), Color(0xFF4FC59A), Color(0xFFD9B45A), Color(0xFFB8892E), Color(0xFFFBF6EA)),
        Palette("شەوی شین", Color(0xFF1E3A6E), Color(0xFF13254A), Color(0xFF0A1428), Color(0xFF8FB2F2), Color(0xFFE0B85C), Color(0xFFB88A2E), Color(0xFFF4F6FB)),
        Palette("موسحەف", Color(0xFF6B4E2E), Color(0xFF4A3520), Color(0xFF1E150C), Color(0xFFD9B27A), Color(0xFFD4A552), Color(0xFF9C7430), Color(0xFFF8EFDC)),
        Palette("مۆر", Color(0xFF4B2C6F), Color(0xFF321C4C), Color(0xFF160C22), Color(0xFFC0A6E8), Color(0xFFE2BE6A), Color(0xFFB08A35), Color(0xFFF8F4FB)),
        Palette("فیرۆزەیی", Color(0xFF0E6B73), Color(0xFF08474D), Color(0xFF041E21), Color(0xFF66D5DA), Color(0xFFE6C068), Color(0xFFB8902F), Color(0xFFF1F8F8)),
        Palette("ڕەشی زێڕین", Color(0xFF262626), Color(0xFF141414), Color(0xFF000000), Color(0xFFE3BF63), Color(0xFFE3BF63), Color(0xFFB8892E), Color(0xFFF7F3EA)),
        Palette("گوڵی", Color(0xFF8A3B55), Color(0xFF5E2438), Color(0xFF220C15), Color(0xFFF2A8C0), Color(0xFFE5BE6E), Color(0xFFB88A3A), Color(0xFFFCF3F5)),
        Palette("سەوزی زەیتوونی", Color(0xFF4F6B2A), Color(0xFF34481B), Color(0xFF141C0A), Color(0xFFB4D67E), Color(0xFFE2C46A), Color(0xFFA88A2E), Color(0xFFF7F7EC)),
        Palette("قاوەیی", Color(0xFF7A3E1D), Color(0xFF552912), Color(0xFF1F0F06), Color(0xFFF0A878), Color(0xFFE8BE6A), Color(0xFFB58331), Color(0xFFFBF3EC)),
    )
    val cur: Palette get() = ALL.getOrElse(Prefs.palette) { ALL[0] }
}

/** Current palette colours (read from Prefs so Compose recomposes when the palette changes). */
object K {
    val Emerald: Color get() = Palettes.cur.primary
    val EmeraldDeep: Color get() = Palettes.cur.deep
    val EmeraldNight: Color get() = Palettes.cur.night
    val Mint: Color get() = Palettes.cur.light
    val Gold: Color get() = Palettes.cur.gold
    val GoldDeep: Color get() = Palettes.cur.goldDeep
    val Cream: Color get() = Palettes.cur.paper
    val Ink = Color(0xFF1B2420)
}

class Extra(val gold: Color, val headerTop: Color, val headerBottom: Color, val card: Color, val soft: Color, val dark: Boolean)
val LocalExtra = staticCompositionLocalOf { Extra(Color(0xFFB8892E), Color(0xFF0F5C46), Color(0xFF0A3B2E), Color.White, Color(0xFFEFE8D6), false) }

private fun lightScheme(p: Palette) = lightColorScheme(
    primary = p.primary, onPrimary = Color.White,
    primaryContainer = lerp(p.primary, Color.White, 0.84f), onPrimaryContainer = p.deep,
    secondary = p.goldDeep, onSecondary = Color.White,
    secondaryContainer = lerp(p.gold, Color.White, 0.72f), onSecondaryContainer = Color(0xFF4A3608),
    background = p.paper, onBackground = K.Ink,
    surface = Color.White, onSurface = K.Ink,
    surfaceVariant = lerp(p.paper, p.primary, 0.06f), onSurfaceVariant = Color(0xFF5D655F),
    outline = lerp(p.paper, p.goldDeep, 0.35f),
    surfaceContainer = lerp(p.paper, Color.White, 0.4f), surfaceContainerHigh = Color.White, surfaceContainerLow = p.paper,
    surfaceContainerHighest = Color.White,
)

private fun darkScheme(p: Palette) = darkColorScheme(
    primary = p.light, onPrimary = p.night,
    primaryContainer = lerp(p.night, p.primary, 0.75f), onPrimaryContainer = lerp(p.light, Color.White, 0.6f),
    secondary = p.gold, onSecondary = Color(0xFF3E2C00),
    secondaryContainer = lerp(p.night, p.gold, 0.28f), onSecondaryContainer = Color(0xFFF7E3B0),
    background = lerp(p.night, Color.Black, 0.25f), onBackground = Color(0xFFEDE7D7),
    surface = lerp(p.night, p.primary, 0.22f), onSurface = Color(0xFFEDE7D7),
    surfaceVariant = lerp(p.night, p.primary, 0.32f), onSurfaceVariant = Color(0xFFBFC4BA),
    outline = lerp(p.night, p.primary, 0.55f),
    surfaceContainer = lerp(p.night, p.primary, 0.2f), surfaceContainerHigh = lerp(p.night, p.primary, 0.28f),
    surfaceContainerLow = lerp(p.night, p.primary, 0.12f), surfaceContainerHighest = lerp(p.night, p.primary, 0.34f),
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
    val p = Palettes.cur
    val scheme = if (dark) darkScheme(p) else lightScheme(p)
    val extra = if (dark) Extra(p.gold, lerp(p.primary, p.night, 0.25f), scheme.background, scheme.surface, scheme.surfaceVariant, true)
    else Extra(p.goldDeep, lerp(p.primary, Color.White, 0.08f), p.deep, Color.White, lerp(p.paper, p.primary, 0.07f), false)
    MaterialTheme(colorScheme = scheme, typography = typo()) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalExtra provides extra,
            // Default text colour – without this, plain Text() is black on dark backgrounds
            LocalContentColor provides scheme.onBackground,
        ) {
            content()
        }
    }
}
