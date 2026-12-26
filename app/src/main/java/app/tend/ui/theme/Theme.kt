package app.tend.ui.theme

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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tend.R

/**
 * Warm paper ramp: surfaces stay near-neutral, sage is the only accent. [line] is a faint edge for cards and
 * dividers; [outline] marks what people tap or type in, so it has to be easy to see. ContrastTest checks them.
 */
@Immutable
data class TendColors(
    val cream: Color,
    val paper: Color,
    val raised: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val sage: Color,
    val sageSoft: Color,
    val clay: Color,
    val claySoft: Color,
    val line: Color,
    val outline: Color,
)

internal val Light = TendColors(
    cream = Color(0xFFF7F4EE), paper = Color(0xFFFDFBF7), raised = Color(0xFFEFE9DF),
    ink = Color(0xFF1F1B16), inkSoft = Color(0xFF5E554A), muted = Color(0xFF6E6558),
    sage = Color(0xFF356857), sageSoft = Color(0xFFE4EDE7),
    clay = Color(0xFFA84B29), claySoft = Color(0xFFF6E7DD), line = Color(0x141F1B16),
    outline = Color(0xFF857C6D),
)

// "paper" stays the colour of text on a sage fill, so in dark it is the dark card tone.
internal val Dark = TendColors(
    cream = Color(0xFF161513), paper = Color(0xFF1C1A18), raised = Color(0xFF262421),
    ink = Color(0xFFEFE9DE), inkSoft = Color(0xFFAAA398), muted = Color(0xFF9A9388),
    sage = Color(0xFF8CC2AD), sageSoft = Color(0xFF243530),
    clay = Color(0xFFE59672), claySoft = Color(0xFF3A2820), line = Color(0x14EFE9DE),
    outline = Color(0xFF7A746A),
)

private val LocalTendColors = staticCompositionLocalOf { Light }

/** Read-only view of the active colours, so call sites stay `Palette.Sage`. */
object Palette {
    val Cream: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.cream
    val Paper: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.paper
    val Raised: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.raised
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.ink
    val InkSoft: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.inkSoft
    val Muted: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.muted
    val Sage: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.sage
    val SageSoft: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.sageSoft
    val Clay: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.clay
    val ClaySoft: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.claySoft
    val Line: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.line
    val Outline: Color @Composable @ReadOnlyComposable get() = LocalTendColors.current.outline
}

private fun scheme(c: TendColors, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = c.sage,
    onPrimary = c.paper,
    primaryContainer = c.sageSoft,
    onPrimaryContainer = c.ink,
    secondaryContainer = c.sageSoft,
    onSecondaryContainer = c.ink,
    background = c.cream,
    onBackground = c.ink,
    surface = c.paper,
    onSurface = c.ink,
    surfaceVariant = c.raised,
    onSurfaceVariant = c.inkSoft,
    surfaceContainerLowest = c.paper,
    surfaceContainerLow = c.paper,
    surfaceContainer = c.paper,
    surfaceContainerHigh = c.paper,
    surfaceContainerHighest = c.raised,
    outline = c.outline,
    outlineVariant = c.outline, // outlined buttons and chips use this one
    error = c.clay,
    errorContainer = c.claySoft,
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun figtree(weight: FontWeight) =
    Font(R.font.figtree, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

private val Figtree = FontFamily(figtree(FontWeight.Normal), figtree(FontWeight.Medium), figtree(FontWeight.SemiBold))

// Sizes 28 / 20 / 16 / 14 / 12; weights 400 and 500, 600 only for the page title.
private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Figtree, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val Type = Typography(
    headlineMedium = style(28, 34, FontWeight.SemiBold).copy(letterSpacing = (-0.3).sp),
    titleLarge = style(20, 28, FontWeight.Medium),
    titleMedium = style(16, 22, FontWeight.Medium),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 16),
    labelLarge = style(16, 22, FontWeight.Medium),
    labelMedium = style(14, 20, FontWeight.Medium),
    labelSmall = style(12, 16, FontWeight.Medium),
)

private val Shape = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun TendTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) Dark else Light
    CompositionLocalProvider(LocalTendColors provides colors) {
        MaterialTheme(colorScheme = scheme(colors, dark), typography = Type, shapes = Shape, content = content)
    }
}
