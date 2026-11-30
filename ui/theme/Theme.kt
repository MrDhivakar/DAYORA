package online.dhiva404.dayora.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Cream = Color(0xFFFBF7F0)
private val WarmWhite = Color(0xFFFFFDF9)
private val Navy = Color(0xFF14213D)
private val DeepNavy = Color(0xFF0B1426)
private val Gold = Color(0xFFD4A853)
private val SoftGold = Color(0xFFE8C98A)
private val Ink = Color(0xFF1C1B1F)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = SoftGold,
    onPrimaryContainer = DeepNavy,
    secondary = Gold,
    onSecondary = DeepNavy,
    background = Cream,
    onBackground = Ink,
    surface = WarmWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1EAE0),
    onSurfaceVariant = Color(0xFF5B5550),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = SoftGold,
    onPrimary = DeepNavy,
    primaryContainer = Color(0xFF2A3A5C),
    onPrimaryContainer = SoftGold,
    secondary = Gold,
    onSecondary = DeepNavy,
    background = DeepNavy,
    onBackground = Color(0xFFF1EAE0),
    surface = Color(0xFF101B30),
    onSurface = Color(0xFFF1EAE0),
    surfaceVariant = Color(0xFF1E2A42),
    onSurfaceVariant = Color(0xFFC9C1B7),
    error = Color(0xFFF2B8B5)
)

val DayoraTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 40.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp)
)

@Composable
fun DayoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DayoraTypography,
        content = content
    )
}