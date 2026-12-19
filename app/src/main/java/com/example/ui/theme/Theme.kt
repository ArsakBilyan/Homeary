package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DiaryPalette(
    val coverBackdrop: Color,
    val paper: Color,
    val paperElevated: Color,
    val paperTint: Color,
    val ink: Color,
    val inkMuted: Color,
    val ruleLine: Color,
    val ruleLight: Color,
    val penBlue: Color,
    val gradeGood: Color,
    val gradeGoodBg: Color,
    val gradeMid: Color,
    val gradeMidBg: Color,
    val gradeLow: Color,
    val gradeLowBg: Color,
    val bookmark: Color,
    val bookmarkSoft: Color,
    val signedGreen: Color,
    val signedGreenBg: Color,
    val isDark: Boolean
)

val LightDiaryPalette = DiaryPalette(
    coverBackdrop = SlateDoodleBg,
    paper = ParchmentPaper,
    paperElevated = ParchmentLight,
    paperTint = ParchmentTint,
    ink = DiaryInk,
    inkMuted = DiaryInkMuted,
    ruleLine = DiaryRuleLine,
    ruleLight = DiaryRuleLight,
    penBlue = NavyPen,
    gradeGood = SageCheck,
    gradeGoodBg = SageSoft,
    gradeMid = MustardPencil,
    gradeMidBg = MustardSoft,
    gradeLow = CrimsonGrade,
    gradeLowBg = CrimsonSoft,
    bookmark = TerracottaBookmark,
    bookmarkSoft = TerracottaSoft,
    signedGreen = SageCheck,
    signedGreenBg = SageSoft,
    isDark = false
)

val DarkDiaryPalette = DiaryPalette(
    coverBackdrop = DarkDeskBg,
    paper = DarkPaper,
    paperElevated = DarkPaperElevated,
    paperTint = Color(0xFF212430),
    ink = DarkInk,
    inkMuted = DarkInkMuted,
    ruleLine = DarkRule,
    ruleLight = Color(0xFF393E4F),
    penBlue = Color(0xFFA2C2F0),
    gradeGood = Color(0xFF81C99B),
    gradeGoodBg = Color(0xFF243A2D),
    gradeMid = Color(0xFFE9BE6B),
    gradeMidBg = Color(0xFF3E331F),
    gradeLow = Color(0xFFE88787),
    gradeLowBg = Color(0xFF432626),
    bookmark = Color(0xFFE07B6D),
    bookmarkSoft = Color(0xFF442824),
    signedGreen = Color(0xFF81C99B),
    signedGreenBg = Color(0xFF243A2D),
    isDark = true
)

val LocalDiaryPalette = staticCompositionLocalOf { LightDiaryPalette }

private val LightColorScheme = lightColorScheme(
    primary = SlatePeriwinkleDark,
    onPrimary = Color.White,
    primaryContainer = ParchmentTint,
    onPrimaryContainer = DiaryInk,
    secondary = TerracottaBookmark,
    onSecondary = Color.White,
    secondaryContainer = TerracottaSoft,
    onSecondaryContainer = DiaryInk,
    tertiary = SageCheck,
    onTertiary = Color.White,
    background = SlateDoodleBg,
    onBackground = DiaryInk,
    surface = ParchmentPaper,
    onSurface = DiaryInk,
    surfaceVariant = ParchmentTint,
    onSurfaceVariant = DiaryInkMuted,
    outline = DiaryInk,
    outlineVariant = DiaryRuleLine,
    error = CrimsonGrade,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SlatePeriwinkleSoft,
    onPrimary = DarkDeskBg,
    primaryContainer = DarkPaperElevated,
    onPrimaryContainer = DarkInk,
    secondary = Color(0xFFE07B6D),
    onSecondary = DarkDeskBg,
    secondaryContainer = Color(0xFF442824),
    onSecondaryContainer = DarkInk,
    tertiary = Color(0xFF81C99B),
    onTertiary = DarkDeskBg,
    background = DarkDeskBg,
    onBackground = DarkInk,
    surface = DarkPaper,
    onSurface = DarkInk,
    surfaceVariant = DarkPaperElevated,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkInkMuted,
    outlineVariant = DarkRule,
    error = Color(0xFFE88787),
    onError = DarkDeskBg
)

val SchoolDiaryShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SchoolDiaryTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Keep the authentic parchment-and-slate diary aesthetic consistent by default!
    val palette = if (darkTheme) DarkDiaryPalette else LightDiaryPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalDiaryPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SchoolDiaryTypography,
            shapes = SchoolDiaryShapes,
            content = content
        )
    }
}
