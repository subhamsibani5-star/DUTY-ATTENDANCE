package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DutyExtendedColors(
    val isDark: Boolean,
    val gold: Color,
    val goldBright: Color,
    val goldContainer: Color,
    val electricBlue: Color,
    val dutyOn: Color,
    val dutyOnContainer: Color,
    val dutyOff: Color,
    val dutyOffContainer: Color,
    val warning: Color,
    val holiday: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val subtleCard: Color,
    val weekendBg: Color,
    val heroStart: Color,
    val heroEnd: Color,
)

private val DarkExtendedColors = DutyExtendedColors(
    isDark = true,
    gold = ChampagneGold,
    goldBright = BrightGold,
    goldContainer = SoftGoldContainer,
    electricBlue = ElectricBlue,
    dutyOn = DutyOnEmerald,
    dutyOnContainer = DutyOnContainerDark,
    dutyOff = DutyOffCrimson,
    dutyOffContainer = DutyOffContainerDark,
    warning = WarningAmber,
    holiday = HolidayViolet,
    glassSurface = Color(0xCC111C34),
    glassBorder = Color(0x38D4AF37),
    subtleCard = DeepSlateNavy,
    weekendBg = Color(0xFF141D33),
    heroStart = Color(0xFF0A1428),
    heroEnd = Color(0xFF04070F),
)

private val LightExtendedColors = DutyExtendedColors(
    isDark = false,
    gold = LightGoldAccent,
    goldBright = ChampagneGold,
    goldContainer = LightGoldContainer,
    electricBlue = DeepRoyalBlue,
    dutyOn = DutyOnEmeraldLight,
    dutyOnContainer = DutyOnContainerLight,
    dutyOff = DutyOffCrimsonLight,
    dutyOffContainer = DutyOffContainerLight,
    warning = Color(0xFFD97706),
    holiday = Color(0xFF7C3AED),
    glassSurface = Color(0xEBFFFFFF),
    glassBorder = Color(0x401D4ED8),
    subtleCard = LightSurfaceVariant,
    weekendBg = Color(0xFFEEF2F8),
    heroStart = Color(0xFF0E1D3B),
    heroEnd = Color(0xFF1B3464),
)

private val DarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianBlack,
    primaryContainer = SoftGoldContainer,
    onPrimaryContainer = BrightGold,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = BlueContainerDark,
    onSecondaryContainer = VividBlue,
    tertiary = DutyOnEmerald,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextOnDarkPrimary,
    surface = MidnightNavy,
    onSurface = TextOnDarkPrimary,
    surfaceVariant = DeepSlateNavy,
    onSurfaceVariant = TextOnDarkSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = NavyCardSurface,
    surfaceContainerHigh = NavyElevatedSurface,
    surfaceContainerHighest = Color(0xFF21345B),
    outline = Color(0xFF2B3D62),
    outlineVariant = Color(0xFF1E2D4C),
    error = DutyOffCrimson,
    onError = Color.White,
    errorContainer = DutyOffContainerDark,
    onErrorContainer = Color(0xFFFCA5A5),
)

private val LightColorScheme = lightColorScheme(
    primary = DeepRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = LightBlueContainer,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightGoldAccent,
    onSecondary = Color.White,
    secondaryContainer = LightGoldContainer,
    onSecondaryContainer = Color(0xFF5A4204),
    tertiary = DutyOnEmeraldLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDFE6F2),
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F2),
    error = DutyOffCrimsonLight,
    onError = Color.White,
    errorContainer = DutyOffContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

val DutyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val LocalDutyExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

object DutyTheme {
    val colors: DutyExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDutyExtendedColors.current
}

@Composable
fun DutyAttendanceTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalDutyExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DutyTypography,
            shapes = DutyShapes,
            content = content
        )
    }
}
