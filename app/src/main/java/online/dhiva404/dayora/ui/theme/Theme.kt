package online.dhiva404.dayora.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * DAYORA design language: "Ink & Gold".
 * Warm paper surfaces, deep navy ink, a single gold accent and serif headlines,
 * so the app feels like a private leather-bound journal rather than a utility.
 */
val InkNavy = Color(0xFF14213D)
val InkNavyDeep = Color(0xFF0B1426)
val Gold = Color(0xFFD4A853)
val GoldSoft = Color(0xFFE8C98A)

private val HeroStart = Color(0xFF22386B)
private val HeroEnd = Color(0xFF0E1830)

/** Gradient used for hero cards, logo and onboarding. Identical in light and dark mode. */
val HeroBrush: Brush = Brush.linearGradient(listOf(HeroStart, HeroEnd))

private val LightColors = lightColorScheme(
    primary = InkNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E8F4),
    onPrimaryContainer = InkNavyDeep,
    secondary = Color(0xFFC79A3B),
    onSecondary = Color(0xFF1A1405),
    secondaryContainer = Color(0xFFF6E7C4),
    onSecondaryContainer = Color(0xFF3A2A05),
    tertiary = Color(0xFF3F6B5E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E8E0),
    onTertiaryContainer = Color(0xFF0E2B22),
    background = Color(0xFFFAF6EE),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFF1EAE0),
    onSurfaceVariant = Color(0xFF5B5550),
    outline = Color(0xFF8C857C),
    outlineVariant = Color(0xFFE6DDCF),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF8F1),
    surfaceContainer = Color(0xFFF6F0E6),
    surfaceContainerHigh = Color(0xFFF1EADF),
    surfaceContainerHighest = Color(0xFFEBE3D6)
)

private val DarkColors = darkColorScheme(
    primary = GoldSoft,
    onPrimary = InkNavyDeep,
    primaryContainer = Color(0xFF27375C),
    onPrimaryContainer = Color(0xFFDDE5FA),
    secondary = Gold,
    onSecondary = Color(0xFF1A1405),
    secondaryContainer = Color(0xFF4A3A14),
    onSecondaryContainer = Color(0xFFF6E7C4),
    tertiary = Color(0xFF9CCBBA),
    onTertiary = Color(0xFF0E2B22),
    tertiaryContainer = Color(0xFF24473C),
    onTertiaryContainer = Color(0xFFD6E8E0),
    background = InkNavyDeep,
    onBackground = Color(0xFFF1EAE0),
    surface = Color(0xFF111C33),
    onSurface = Color(0xFFF1EAE0),
    surfaceVariant = Color(0xFF1E2A42),
    onSurfaceVariant = Color(0xFFC9C1B7),
    outline = Color(0xFF8F98AD),
    outlineVariant = Color(0xFF2A3753),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    surfaceContainerLowest = Color(0xFF08101F),
    surfaceContainerLow = Color(0xFF0F192E),
    surfaceContainer = Color(0xFF141F37),
    surfaceContainerHigh = Color(0xFF1A2640),
    surfaceContainerHighest = Color(0xFF22304D)
)

private val Serif = FontFamily.Serif
private val Sans = FontFamily.SansSerif

val DayoraTypography = Typography(
    displayLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = 1.sp),
    displayMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 42.sp),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.8.sp)
)

/** Italic serif style for quotes and writing prompts. */
val QuoteStyle = TextStyle(
    fontFamily = Serif,
    fontStyle = FontStyle.Italic,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

val DayoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DayoraTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DayoraTypography,
        shapes = DayoraShapes,
        content = content
    )
}
