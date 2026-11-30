package org.example.expense_tracker.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.example.expense_tracker.domain.model.ThemeMode
import org.example.expense_tracker.domain.model.TransactionType

// ───────────── Palette ─────────────

private val Indigo = Color(0xFF5B4FE9)
private val IndigoLight = Color(0xFF9D95FF)
private val Violet = Color(0xFF9B5DE5)
private val Pink = Color(0xFFF15BB5)

private val LightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E3FF),
    onPrimaryContainer = Color(0xFF1B1464),
    secondary = Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1E6FF),
    onSecondaryContainer = Color(0xFF34105C),
    tertiary = Pink,
    background = Color(0xFFF6F5FB),
    onBackground = Color(0xFF16152B),
    surface = Color(0xFFF6F5FB),
    onSurface = Color(0xFF16152B),
    surfaceVariant = Color(0xFFECEAF6),
    onSurfaceVariant = Color(0xFF6B6985),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0EFF8),
    surfaceContainerHigh = Color(0xFFEAE8F4),
    surfaceContainerHighest = Color(0xFFE3E1EF),
    outline = Color(0xFFC9C6DB),
    outlineVariant = Color(0xFFE3E1EF),
    error = Color(0xFFE5484D),
)

private val DarkColors = darkColorScheme(
    primary = IndigoLight,
    onPrimary = Color(0xFF1B1464),
    primaryContainer = Color(0xFF3A31A8),
    onPrimaryContainer = Color(0xFFE6E3FF),
    secondary = Color(0xFFC8A6FF),
    onSecondary = Color(0xFF34105C),
    secondaryContainer = Color(0xFF4C2A7A),
    onSecondaryContainer = Color(0xFFF1E6FF),
    tertiary = Color(0xFFFF8CCB),
    background = Color(0xFF0E0D1A),
    onBackground = Color(0xFFECEAF8),
    surface = Color(0xFF0E0D1A),
    onSurface = Color(0xFFECEAF8),
    surfaceVariant = Color(0xFF24223A),
    onSurfaceVariant = Color(0xFFA9A6C4),
    surfaceContainerLowest = Color(0xFF0A0914),
    surfaceContainerLow = Color(0xFF17162A),
    surfaceContainer = Color(0xFF1C1B30),
    surfaceContainerHigh = Color(0xFF242339),
    surfaceContainerHighest = Color(0xFF2D2B44),
    outline = Color(0xFF4A4766),
    outlineVariant = Color(0xFF2D2B44),
    error = Color(0xFFFF6369),
)

/** Colors that are not part of the Material scheme. */
@Immutable
data class ExtendedColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val incomeContainer: Color,
    val expenseContainer: Color,
    val heroGradient: Brush,
    val accentGradient: Brush,
    val card: Color,
)

private val LightExtended = ExtendedColors(
    income = Color(0xFF16A34A),
    expense = Color(0xFFE5484D),
    warning = Color(0xFFF59E0B),
    incomeContainer = Color(0xFFDCFCE7),
    expenseContainer = Color(0xFFFFE4E6),
    heroGradient = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFFC026D3))),
    accentGradient = Brush.horizontalGradient(listOf(Indigo, Violet)),
    card = Color.White,
)

private val DarkExtended = ExtendedColors(
    income = Color(0xFF4ADE80),
    expense = Color(0xFFFF6B70),
    warning = Color(0xFFFBBF24),
    incomeContainer = Color(0xFF113D25),
    expenseContainer = Color(0xFF4A1A1E),
    heroGradient = Brush.linearGradient(listOf(Color(0xFF3730A3), Color(0xFF6D28D9), Color(0xFFA21CAF))),
    accentGradient = Brush.horizontalGradient(listOf(Color(0xFF6D63FF), Color(0xFFA36BF0))),
    card = Color(0xFF1A1930),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtended }

object AppTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}

@Composable
fun ExtendedColors.forType(type: TransactionType): Color =
    if (type == TransactionType.INCOME) income else expense

// ───────────── Typography & shapes ─────────────

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val AmountTextStyle = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ExpenseTrackerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalExtendedColors provides if (dark) DarkExtended else LightExtended) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/** Converts a stored 0xRRGGBB value to an opaque [Color]. */
fun categoryColor(rgb: Long): Color = Color(0xFF000000 or (rgb and 0xFFFFFF))
