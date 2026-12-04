package ir.aboumansour.owghat

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

val Sky = Color(0xFF00BFFF)
val Navy = Color(0xFF2E2A8C)
val StarYellow = Color(0xFFFFE600)
val Taupe = Color(0xFF857870)
val HolidayRed = Color(0xFFE53935)

val Vazir = FontFamily(
    Font(R.font.vazir_regular, FontWeight.Normal),
    Font(R.font.vazir_bold, FontWeight.Bold),
)

private fun TextStyle.v() = copy(fontFamily = Vazir)

private val AppTypography: Typography = Typography().let { b ->
    Typography(
        displayLarge = b.displayLarge.v(), displayMedium = b.displayMedium.v(), displaySmall = b.displaySmall.v(),
        headlineLarge = b.headlineLarge.v(), headlineMedium = b.headlineMedium.v(), headlineSmall = b.headlineSmall.v(),
        titleLarge = b.titleLarge.v(), titleMedium = b.titleMedium.v(), titleSmall = b.titleSmall.v(),
        bodyLarge = b.bodyLarge.v(), bodyMedium = b.bodyMedium.v(), bodySmall = b.bodySmall.v(),
        labelLarge = b.labelLarge.v(), labelMedium = b.labelMedium.v(), labelSmall = b.labelSmall.v(),
    )
}

private val Light = lightColorScheme(
    primary = Navy, onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E0FF), onPrimaryContainer = Color(0xFF14105C),
    secondary = Color(0xFF0090C8), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F1FF), onSecondaryContainer = Color(0xFF003549),
    tertiary = Color(0xFF8A7A00), tertiaryContainer = Color(0xFFFFF7B0),
    background = Color(0xFFF3F6FC), onBackground = Color(0xFF15172B),
    surface = Color(0xFFF3F6FC), onSurface = Color(0xFF15172B),
    surfaceVariant = Color(0xFFE3E6F2), onSurfaceVariant = Color(0xFF5A5E73),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFBFF),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEEF1FA),
    surfaceContainerHighest = Color(0xFFE6EAF5),
    outline = Color(0xFFB9BDD0), outlineVariant = Color(0xFFDDE0EC),
    error = HolidayRed,
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB4B0FF), onPrimary = Color(0xFF1B1766),
    primaryContainer = Color(0xFF3A36A0), onPrimaryContainer = Color(0xFFE2E0FF),
    secondary = Color(0xFF5CD3FF), onSecondary = Color(0xFF00344A),
    secondaryContainer = Color(0xFF004C6A), onSecondaryContainer = Color(0xFFD3F1FF),
    tertiary = StarYellow, tertiaryContainer = Color(0xFF4A4300),
    background = Color(0xFF0D0F22), onBackground = Color(0xFFE6E7F5),
    surface = Color(0xFF0D0F22), onSurface = Color(0xFFE6E7F5),
    surfaceVariant = Color(0xFF2A2D45), onSurfaceVariant = Color(0xFFB0B3C9),
    surfaceContainerLowest = Color(0xFF0A0C1C), surfaceContainerLow = Color(0xFF14172E),
    surfaceContainer = Color(0xFF181B34), surfaceContainerHigh = Color(0xFF21243F),
    surfaceContainerHighest = Color(0xFF2A2D4A),
    outline = Color(0xFF4A4E6A), outlineVariant = Color(0xFF2E3250),
    error = Color(0xFFFF6B6B),
)

@Composable
fun OwghatTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}

@Composable
fun holidayColor(): Color = MaterialTheme.colorScheme.error

val PRAYER_COLORS = listOf(
    Color(0xFF5C6BC0), Color(0xFF7E57C2), Color(0xFFFF9800), Color(0xFFFFB300),
    Color(0xFFFF7043), Color(0xFFE53935), Color(0xFF8E24AA), Color(0xFF3949AB),
)
