package com.splitcheck.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.splitcheck.app.R

data class SplitColors(
    val positive: Color,
    val negative: Color,
    val hero: Color,
)

val LightSplitColors = SplitColors(positive = Color(0xFF1A7F4B), negative = Color(0xFFBF3127), hero = Color(0xFF4338CA))
val DarkSplitColors = SplitColors(positive = Color(0xFF4CC38A), negative = Color(0xFFFF8A7A), hero = Color(0xFF372FA6))

val LocalSplitColors = staticCompositionLocalOf { LightSplitColors }

val White = Color(0xFFFFFFFF)
private val DeepIndigo = Color(0xFF1E1B4B)

// Текст на цветной шапке.
val OnHero = White
val OnHeroSoft = Color(0xFFDDDBFF)
val OnHeroError = Color(0xFFFFD0CA)

// Индиго — цвет шапки и действий; остальные цвета различают категории и людей.
val Red = Color(0xFFE5484D)
val Orange = Color(0xFFD9660B)
val Blue = Color(0xFF2F7DE1)
val Green = Color(0xFF1F9468)
val Violet = Color(0xFF8B5CF6)
val Pink = Color(0xFFD6409F)
val Teal = Color(0xFF0C8CA3)
val Gray = Color(0xFF7C7C85)

val AvatarColors = listOf(Blue, Violet, Orange, Green, Pink, Teal)

val Canvas: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background
val Ink: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
val InkSoft: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
val Line: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline
val CardSurface: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface
val Accent: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary
val OnAccent: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onPrimary
val HeroColor: Color
    @Composable @ReadOnlyComposable get() = LocalSplitColors.current.hero
val Positive: Color
    @Composable @ReadOnlyComposable get() = LocalSplitColors.current.positive
val Negative: Color
    @Composable @ReadOnlyComposable get() = LocalSplitColors.current.negative

private val LightColors = lightColorScheme(
    primary = Color(0xFF4338CA),
    onPrimary = White,
    primaryContainer = Color(0xFFE5E4FC),
    onPrimaryContainer = DeepIndigo,
    secondary = Color(0xFF4338CA),
    onSecondary = White,
    secondaryContainer = Color(0xFFE5E4FC),
    onSecondaryContainer = DeepIndigo,
    background = Color(0xFFF4F4FD),
    onBackground = DeepIndigo,
    surface = White,
    onSurface = DeepIndigo,
    surfaceVariant = Color(0xFFEFEEFC),
    onSurfaceVariant = Color(0xFF5F5C82),
    surfaceContainer = White,
    surfaceContainerLow = White,
    surfaceContainerHigh = White,
    outline = Color(0xFFDCDAF2),
    outlineVariant = Color(0xFFE8E7F7),
    error = Color(0xFFBF3127),
    onError = White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB4AEFF),
    onPrimary = DeepIndigo,
    primaryContainer = Color(0xFF35317A),
    onPrimaryContainer = Color(0xFFF1F0FF),
    secondary = Color(0xFFB4AEFF),
    onSecondary = DeepIndigo,
    secondaryContainer = Color(0xFF35317A),
    onSecondaryContainer = Color(0xFFF1F0FF),
    background = Color(0xFF100F1F),
    onBackground = Color(0xFFF1F0FF),
    surface = Color(0xFF1B1A30),
    onSurface = Color(0xFFF1F0FF),
    surfaceVariant = Color(0xFF282643),
    onSurfaceVariant = Color(0xFFABA8CC),
    surfaceContainer = Color(0xFF1B1A30),
    surfaceContainerLow = Color(0xFF1B1A30),
    surfaceContainerHigh = Color(0xFF282643),
    outline = Color(0xFF3C3A5E),
    outlineVariant = Color(0xFF302E4E),
    error = Color(0xFFFF8A7A),
    onError = DeepIndigo,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

// Golos Text (лицензия SIL OFL 1.1) — единственное место, где выбирается шрифт приложения.
// Файл вариативный: все начертания берутся из него по оси wght.
@OptIn(ExperimentalTextApi::class)
private fun golos(weight: FontWeight) = Font(
    resId = R.font.golos_text,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val AppFont = FontFamily(
    golos(FontWeight.Normal),
    golos(FontWeight.Medium),
    golos(FontWeight.SemiBold),
    golos(FontWeight.Bold),
    golos(FontWeight.ExtraBold),
)

private val Base = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontFamily = AppFont),
        headlineMedium = headlineMedium.copy(fontFamily = AppFont),
        headlineSmall = headlineSmall.copy(fontFamily = AppFont),
        titleLarge = titleLarge.copy(fontFamily = AppFont),
        titleMedium = titleMedium.copy(fontFamily = AppFont),
        titleSmall = titleSmall.copy(fontFamily = AppFont),
        bodyLarge = bodyLarge.copy(fontFamily = AppFont),
        bodyMedium = bodyMedium.copy(fontFamily = AppFont),
        bodySmall = bodySmall.copy(fontFamily = AppFont),
        labelLarge = labelLarge.copy(fontFamily = AppFont),
        labelMedium = labelMedium.copy(fontFamily = AppFont),
        labelSmall = labelSmall.copy(fontFamily = AppFont),
    )
}

private val AppTypography = Base.copy(
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

object AmountStyles {
    private val digits = TextStyle(fontFamily = AppFont, fontFeatureSettings = "tnum")
    val Hero = digits.copy(fontWeight = FontWeight.SemiBold, fontSize = 46.sp, letterSpacing = (-1).sp)
    val Large = digits.copy(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, letterSpacing = (-0.5).sp)
    val Row = digits.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    val Small = digits.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val Input = digits.copy(fontWeight = FontWeight.SemiBold, fontSize = 44.sp, letterSpacing = (-1).sp)
}

val SectionLabel: TextStyle
    @Composable
    get() = TextStyle(fontFamily = AppFont, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun SplitCheckTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val splitColors = if (darkTheme) DarkSplitColors else LightSplitColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.decorView.setBackgroundColor(colorScheme.background.toArgb())
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false // шапка тёмная в обеих темах
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalSplitColors provides splitColors) {
        MaterialTheme(colorScheme = colorScheme, typography = AppTypography, shapes = AppShapes) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground, content = content)
        }
    }
}
