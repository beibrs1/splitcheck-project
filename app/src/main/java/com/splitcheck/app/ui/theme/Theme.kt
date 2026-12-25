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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

data class SplitColors(
    val positive: Color,
    val negative: Color,
    val badgeBackground: Color,
    val badgeContent: Color,
    val strong: Color,
)

val LocalSplitColors = staticCompositionLocalOf {
    SplitColors(
        positive = Color(0xFF0D8A6A),
        negative = Color(0xFFD13453),
        badgeBackground = Color(0xFFEDE8FF),
        badgeContent = Color(0xFF17142B),
        strong = Color(0xFF16122B),
    )
}

val LightSplitColors = SplitColors(
    positive = Color(0xFF0D8A6A),
    negative = Color(0xFFD13453),
    badgeBackground = Color(0xFFEDE8FF),
    badgeContent = Color(0xFF17142B),
    strong = Color(0xFF16122B),
)

val DarkSplitColors = SplitColors(
    positive = Color(0xFF3EE0B1),
    negative = Color(0xFFFF7A90),
    badgeBackground = Color(0xFF2B2547),
    badgeContent = Color(0xFFEDEAF7),
    strong = Color(0xFF2F2856),
)

private val CanvasLight = Color(0xFFF4F2FA)
private val InkLight = Color(0xFF17142B)
private val InkSoftLight = Color(0xFF77738F)
private val LineLight = Color(0xFFE6E2F0)
val Night = Color(0xFF16122B)
val NightSoft = Color(0xFF2A2447)
val Violet = Color(0xFF7B5CFF)
val Orchid = Color(0xFFD06BFF)
val Lime = Color(0xFFD5FF4A)
val Mint = Color(0xFF14C79A)
val Coral = Color(0xFFFF5C7A)
val Amber = Color(0xFFFFB547)
val Sky = Color(0xFF45B6FF)
val White = Color(0xFFFFFFFF)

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
val Strong: Color
    @Composable @ReadOnlyComposable get() = LocalSplitColors.current.strong

val AvatarColors = listOf(Violet, Orchid, Mint, Coral, Amber, Sky)

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = White,
    primaryContainer = Lime,
    onPrimaryContainer = Night,
    secondary = Lime,
    onSecondary = Night,
    secondaryContainer = Color(0xFFEDE8FF),
    onSecondaryContainer = Night,
    background = CanvasLight,
    onBackground = InkLight,
    surface = White,
    onSurface = InkLight,
    surfaceVariant = Color(0xFFF0EDF8),
    onSurfaceVariant = InkSoftLight,
    surfaceContainer = White,
    surfaceContainerLow = White,
    surfaceContainerHigh = White,
    outline = LineLight,
    outlineVariant = LineLight,
    error = Coral,
    onError = White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9C86FF),
    onPrimary = Color(0xFF141028),
    primaryContainer = Color(0xFF322A57),
    onPrimaryContainer = Color(0xFFEDEAF7),
    secondary = Color(0xFFCBEB38),
    onSecondary = Color(0xFF141028),
    secondaryContainer = Color(0xFF2B2547),
    onSecondaryContainer = Color(0xFFEDEAF7),
    background = Color(0xFF12101F),
    onBackground = Color(0xFFEDEAF7),
    surface = Color(0xFF1C192C),
    onSurface = Color(0xFFEDEAF7),
    surfaceVariant = Color(0xFF26223A),
    onSurfaceVariant = Color(0xFFB3ADC8),
    surfaceContainer = Color(0xFF1C192C),
    surfaceContainerLow = Color(0xFF1C192C),
    surfaceContainerHigh = Color(0xFF26223A),
    outline = Color(0xFF342E4F),
    outlineVariant = Color(0xFF2E2947),
    error = Color(0xFFFF7A90),
    onError = Color(0xFF2A0810),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val Base = Typography()

private val AppTypography = Typography(
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

object AmountStyles {
    private val digits = TextStyle(fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum")
    val Hero = digits.copy(fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, letterSpacing = (-1).sp)
    val Large = digits.copy(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, letterSpacing = (-0.5).sp)
    val Row = digits.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
    val Small = digits.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val Input = digits.copy(fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, letterSpacing = (-1).sp)
}

val SectionLabel: TextStyle
    @Composable
    get() = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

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
                isAppearanceLightStatusBars = !darkTheme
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
