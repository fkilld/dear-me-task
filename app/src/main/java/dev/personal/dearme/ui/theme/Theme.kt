package dev.personal.dearme.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.dearme.data.ThemeMode

/** Habit card colours (index stored on each habit). */
val HabitColors = listOf(
    Color(0xFFF2545B), // red
    Color(0xFFFF8A3D), // orange
    Color(0xFFF5B700), // yellow
    Color(0xFF3DBE6B), // green
    Color(0xFF2BA4E8), // blue
    Color(0xFFF06BA8), // pink
    Color(0xFFA06CF0), // purple
    Color(0xFF14B8A6), // teal
)

fun habitColor(index: Int) = HabitColors[((index % HabitColors.size) + HabitColors.size) % HabitColors.size]

val Ink = Color(0xFF2B2530)
val Cream = Color(0xFFFFFBF5)
val Coral = Color(0xFFFF6F61)
val Sunny = Color(0xFFFFC94A)
val Success = Color(0xFF2FB463)

private val Light = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE1DC),
    onPrimaryContainer = Color(0xFF5A1A12),
    secondary = Color(0xFF7C5CE0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE5FF),
    onSecondaryContainer = Color(0xFF2B1A66),
    tertiary = Color(0xFF14B8A6),
    tertiaryContainer = Color(0xFFD5F5EE),
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF5EFE8),
    onSurfaceVariant = Color(0xFF6B6375),
    surfaceContainer = Color(0xFFFBF5EE),
    surfaceContainerHigh = Color(0xFFF5EFE8),
    outline = Color(0xFFD9D0C7),
    outlineVariant = Color(0xFFEAE2DA),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF8A7E),
    onPrimary = Color(0xFF3B0B05),
    primaryContainer = Color(0xFF5E2A23),
    onPrimaryContainer = Color(0xFFFFDAD4),
    secondary = Color(0xFFB9A3FF),
    secondaryContainer = Color(0xFF3B2D73),
    tertiary = Color(0xFF5EE0CC),
    tertiaryContainer = Color(0xFF0E4A42),
    background = Color(0xFF17141B),
    onBackground = Color(0xFFF1ECF4),
    surface = Color(0xFF221E27),
    onSurface = Color(0xFFF1ECF4),
    surfaceVariant = Color(0xFF2E2934),
    onSurfaceVariant = Color(0xFFC4BBCB),
    surfaceContainer = Color(0xFF221E27),
    surfaceContainerHigh = Color(0xFF2E2934),
    outline = Color(0xFF4F4757),
    outlineVariant = Color(0xFF3A3441),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
)

@Composable
fun DearMeTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, shapes = AppShapes, content = content)
}
