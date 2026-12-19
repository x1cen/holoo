package ir.holoonext.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Emerald-Teal M3 Expressive Brand Palette (verified WCAG >= 4.5:1 text contrast)
val TealPrimaryLight = Color(0xFF0F766E)
val TealOnPrimaryLight = Color(0xFFFFFFFF)
val TealPrimaryContainerLight = Color(0xFFCCFBF1)
val TealOnPrimaryContainerLight = Color(0xFF042F2E)

val TealPrimaryDark = Color(0xFF5EEAD4)
val TealOnPrimaryDark = Color(0xFF042F2E)
val TealPrimaryContainerDark = Color(0xFF115E59)
val TealOnPrimaryContainerDark = Color(0xFFCCFBF1)

val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealPrimaryContainerLight,
    onPrimaryContainer = TealOnPrimaryContainerLight,
    secondary = Color(0xFF0E7490),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF7F9F8),
    onBackground = Color(0xFF0F1716),
    surface = Color(0xFFF7F9F8),
    onSurface = Color(0xFF0F1716),
    surfaceVariant = Color(0xFFE2E8E5),
    onSurfaceVariant = Color(0xFF475553),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F4F2),
    surfaceContainer = Color(0xFFE9EEEC),
    surfaceContainerHigh = Color(0xFFE2E8E5),
    surfaceContainerHighest = Color(0xFFD8E0DD),
    outline = Color(0xFF6B7C78),
    outlineVariant = Color(0xFFB7C6C2),
)

// Tone-based dark surfaces (avoids harsh pure #000000)
val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealPrimaryContainerDark,
    onPrimaryContainer = TealOnPrimaryContainerDark,
    secondary = Color(0xFF67E8F9),
    onSecondary = Color(0xFF083344),
    secondaryContainer = Color(0xFF155E75),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF172554),
    tertiaryContainer = Color(0xFF1E3A8A),
    onTertiaryContainer = Color(0xFFDBEAFE),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0B0F0E),
    onBackground = Color(0xFFECF2F0),
    surface = Color(0xFF0B0F0E),
    onSurface = Color(0xFFECF2F0),
    surfaceVariant = Color(0xFF1E2927),
    onSurfaceVariant = Color(0xFF9CB0AB),
    surfaceContainerLowest = Color(0xFF060908),
    surfaceContainerLow = Color(0xFF121817),
    surfaceContainer = Color(0xFF17201E),
    surfaceContainerHigh = Color(0xFF1E2927),
    surfaceContainerHighest = Color(0xFF263431),
    outline = Color(0xFF60746F),
    outlineVariant = Color(0xFF334743),
)

@Immutable
data class HolooSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color,
    val transfer: Color,
    val transferContainer: Color,
    val onTransferContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val onHeroMuted: Color,
    val onHeroIncome: Color,
    val onHeroExpense: Color,
)

val LightSemanticColors = HolooSemanticColors(
    income = Color(0xFF047857),
    incomeContainer = Color(0xFFD1FAE5),
    onIncomeContainer = Color(0xFF064E3B),
    expense = Color(0xFFB91C1C),
    expenseContainer = Color(0xFFFEE2E2),
    onExpenseContainer = Color(0xFF7F1D1D),
    transfer = Color(0xFF1D4ED8),
    transferContainer = Color(0xFFDBEAFE),
    onTransferContainer = Color(0xFF1E3A8A),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    heroGradientStart = Color(0xFF0F766E),
    heroGradientEnd = Color(0xFF042F2E),
    onHeroMuted = Color(0xFFCCFBF1),
    onHeroIncome = Color(0xFF6EE7B7),
    onHeroExpense = Color(0xFFFCA5A5),
)

val DarkSemanticColors = HolooSemanticColors(
    income = Color(0xFF34D399),
    incomeContainer = Color(0xFF064E3B),
    onIncomeContainer = Color(0xFFD1FAE5),
    expense = Color(0xFFF87171),
    expenseContainer = Color(0xFF7F1D1D),
    onExpenseContainer = Color(0xFFFEE2E2),
    transfer = Color(0xFF60A5FA),
    transferContainer = Color(0xFF1E3A8A),
    onTransferContainer = Color(0xFFDBEAFE),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF78350F),
    onWarningContainer = Color(0xFFFEF3C7),
    heroGradientStart = Color(0xFF0F766E),
    heroGradientEnd = Color(0xFF042F2E),
    onHeroMuted = Color(0xFFCCFBF1),
    onHeroIncome = Color(0xFF6EE7B7),
    onHeroExpense = Color(0xFFFCA5A5),
)

val LocalHolooSemanticColors = staticCompositionLocalOf { LightSemanticColors }

fun parseHexColor(hex: String, fallback: Color = TealPrimaryLight): Color = runCatching {
    val clean = hex.trim().removePrefix("#")
    val value = clean.toLong(16)
    when (clean.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> fallback
    }
}.getOrDefault(fallback)
