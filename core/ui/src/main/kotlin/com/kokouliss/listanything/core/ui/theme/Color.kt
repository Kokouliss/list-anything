package com.kokouliss.listanything.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.kokouliss.listanything.core.ui.PaperTone
import com.kokouliss.listanything.core.domain.model.chatFill
import com.kokouliss.listanything.core.domain.model.readsDarkOn
import com.kokouliss.listanything.core.ui.R

// A paper notepad in strong ink: manila paper under white cards, near-black ink, ballpoint blue for
// actions, pad yellow for highlights, the red of a margin line (tertiary) and the blue of ruled lines
// (outlineVariant). Chosen by hand. ColorContrastTest keeps every text pair at 4.5:1 or more.
// Public, like DarkColors, for the home-screen widget: its Glance theme is built from the two schemes.
val LightColors = lightColorScheme(
    primary = Color(0xFF173B9C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFCB2E),
    onPrimaryContainer = Color(0xFF231B00),
    secondary = Color(0xFF5B4E2E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9D9A9),
    onSecondaryContainer = Color(0xFF221A05),
    tertiary = Color(0xFFC23420),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD2C7),
    onTertiaryContainer = Color(0xFF3F0900),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF7F0DD),
    onBackground = Color(0xFF12151C),
    surface = Color(0xFFF7F0DD),
    onSurface = Color(0xFF12151C),
    surfaceVariant = Color(0xFFE6DCC0),
    onSurfaceVariant = Color(0xFF3A372F),
    outline = Color(0xFF5F5A4E),
    outlineVariant = Color(0xFF8FA8CE),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2B2D33),
    inverseOnSurface = Color(0xFFF5F0E4),
    inversePrimary = Color(0xFFAFC6FF),
    surfaceDim = Color(0xFFD9CFB4),
    surfaceBright = Color(0xFFFFFBEF),
    // Cards and sheets are white, so they stand out from the paper under them.
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEFE6CE),
    surfaceContainerHigh = Color(0xFFE9DFC4),
    surfaceContainerHighest = Color(0xFFE2D7B9),
    primaryFixed = Color(0xFFFFCB2E),
    primaryFixedDim = Color(0xFFE0AF14),
    onPrimaryFixed = Color(0xFF231B00),
    onPrimaryFixedVariant = Color(0xFF5A4700),
    secondaryFixed = Color(0xFFE9D9A9),
    secondaryFixedDim = Color(0xFFD9CBA4),
    onSecondaryFixed = Color(0xFF221A05),
    onSecondaryFixedVariant = Color(0xFF4A4027),
    tertiaryFixed = Color(0xFFFFD2C7),
    tertiaryFixedDim = Color(0xFFFF9A85),
    onTertiaryFixed = Color(0xFF3F0900),
    onTertiaryFixedVariant = Color(0xFF7A1F12),
)

// The other papers a person can pick for the day: the paper itself and the shades cut from it change,
// the ink and the pen stay. The night keeps its one paper.
private val Papers = mapOf(
    PaperTone.WHITE to Color(0xFFFAFAF7),
    PaperTone.SKY to Color(0xFFE8EFF6),
    PaperTone.ROSE to Color(0xFFF6E9E6),
    PaperTone.MINT to Color(0xFFE7F1E8),
)

/** [LightColors] on the paper of [tone]. ColorContrastTest checks every tone like the first one. */
fun lightColors(tone: PaperTone): ColorScheme {
    val paper = Papers[tone] ?: return LightColors
    // Each shade is the paper with a little of the ink in it, as the manila shades are.
    fun shade(ink: Float) = lerp(paper, LightColors.onSurface, ink)
    return LightColors.copy(
        background = paper,
        surface = paper,
        surfaceVariant = shade(0.10f),
        surfaceDim = shade(0.14f),
        surfaceBright = lerp(paper, Color.White, 0.5f),
        surfaceContainer = shade(0.04f),
        surfaceContainerHigh = shade(0.07f),
        surfaceContainerHighest = shade(0.10f),
    )
}

// The same notepad at night: the ink of the AnyKind logos as paper, bright writing, and the pad
// yellow kept at full strength.
val DarkColors = darkColorScheme(
    primary = Color(0xFFAFC6FF),
    onPrimary = Color(0xFF06245F),
    primaryContainer = Color(0xFFFFD24A),
    onPrimaryContainer = Color(0xFF241C00),
    secondary = Color(0xFFD9CBA4),
    onSecondary = Color(0xFF3A2F12),
    secondaryContainer = Color(0xFF4A4027),
    onSecondaryContainer = Color(0xFFF4E6BF),
    tertiary = Color(0xFFFF9A85),
    onTertiary = Color(0xFF5C1206),
    tertiaryContainer = Color(0xFF7A1F12),
    onTertiaryContainer = Color(0xFFFFDAD2),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1014),
    onBackground = Color(0xFFF5F0E4),
    surface = Color(0xFF0E1014),
    onSurface = Color(0xFFF5F0E4),
    surfaceVariant = Color(0xFF3A3F4A),
    onSurfaceVariant = Color(0xFFCDC7B8),
    outline = Color(0xFFA19B8E),
    outlineVariant = Color(0xFF46577A),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFF5F0E4),
    inverseOnSurface = Color(0xFF2B2D33),
    inversePrimary = Color(0xFF173B9C),
    surfaceDim = Color(0xFF0E1014),
    surfaceBright = Color(0xFF383D48),
    surfaceContainerLowest = Color(0xFF090A0D),
    surfaceContainerLow = Color(0xFF1B1E25),
    surfaceContainer = Color(0xFF20242C),
    surfaceContainerHigh = Color(0xFF2A2F38),
    surfaceContainerHighest = Color(0xFF343A45),
    primaryFixed = Color(0xFFFFCB2E),
    primaryFixedDim = Color(0xFFE0AF14),
    onPrimaryFixed = Color(0xFF231B00),
    onPrimaryFixedVariant = Color(0xFF5A4700),
    secondaryFixed = Color(0xFFE9D9A9),
    secondaryFixedDim = Color(0xFFD9CBA4),
    onSecondaryFixed = Color(0xFF221A05),
    onSecondaryFixedVariant = Color(0xFF4A4027),
    tertiaryFixed = Color(0xFFFFD2C7),
    tertiaryFixedDim = Color(0xFFFF9A85),
    onTertiaryFixed = Color(0xFF3F0900),
    onTertiaryFixedVariant = Color(0xFF7A1F12),
)

// Fill and text colour of the space bubbles: the blue of the app and the teal, red, ochre and mauve
// of the AnyKind logo. Strong on paper, lighter with dark text at night.
internal val LightBubbles = listOf(
    Color(0xFF173B9C) to Color.White,
    Color(0xFF1F6F82) to Color.White,
    Color(0xFFB4472E) to Color.White,
    Color(0xFFAD7D22) to Color(0xFF12151C),
    Color(0xFF7A4B77) to Color.White,
)
private val NightInk = Color(0xFF0E1014)
internal val DarkBubbles = listOf(0xFF9DB8FF, 0xFF6FC4D6, 0xFFF08F78, 0xFFE6B559, 0xFFCFA0CC)
    .map { Color(it) to NightInk }

/**
 * The colours a chat can take besides the app's own ink blue, as the ARGB a space stores: the
 * teal, red, ochre and mauve of the AnyKind logo, then a green and a graphite.
 */
val ChatColors: List<Int> = listOf(0xFF1F6F82, 0xFFB4472E, 0xFFAD7D22, 0xFF7A4B77, 0xFF2F7D4F, 0xFF3A4150).map { it.toInt() }

/** The name of each colour in [ChatColors], in the same order, for a screen reader and a picker. */
val ColorNames: List<Int> = listOf(
    R.string.core_ui_color_teal,
    R.string.core_ui_color_red,
    R.string.core_ui_color_ochre,
    R.string.core_ui_color_mauve,
    R.string.core_ui_color_green,
    R.string.core_ui_color_graphite,
)

/**
 * The fill and the text colour of one's own chat bubbles and the send button: the colour the space
 * chose ([color], ARGB), or without one the app's ink blue.
 */
@Composable
fun chatColors(color: Int?): Pair<Color, Color> {
    if (color == null) return MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
    val fill = chatFill(color)
    return Color(fill) to if (readsDarkOn(fill)) NightInk else Color.White
}

/** The margin red of a list at night, drawn faint like the day's so it does not glare. */
internal val NightMarginRed = Color(0xFFFF5A45)

private val ColorScheme.isNight: Boolean get() = background.luminance() < 0.5f

@Composable
private fun isNight() = MaterialTheme.colorScheme.isNight

// How much of a list's colour goes into its paper, how thick the paper over its picture is, and how
// yellow its oldest open item turns. As strong as they can be while every word on the page keeps
// 4.5 to 1 over any colour of the palette and any picture: ColorContrastTest holds them to it.
internal const val TINT_DAY = 0.12f
internal const val TINT_NIGHT = 0.35f
internal const val VEIL_DAY = 0.9f
internal const val VEIL_NIGHT = 0.8f
internal const val OLDEST_WASH = 0.1f

/** [top] laid over [bottom] at [amount], channel by channel, as an opaque colour. */
internal fun mix(top: Color, bottom: Color, amount: Float) = Color(
    red = bottom.red + (top.red - bottom.red) * amount,
    green = bottom.green + (top.green - bottom.green) * amount,
    blue = bottom.blue + (top.blue - bottom.blue) * amount,
)

/** The paper of a list that chose the colour [color] (ARGB, one of [ChatColors]), or the plain paper without one. */
internal fun ColorScheme.listPaper(color: Int?): Color =
    if (color == null) surface else mix(Color(color), surface, if (isNight) TINT_NIGHT else TINT_DAY)

@Composable
fun listPaper(color: Int?): Color = MaterialTheme.colorScheme.listPaper(color)

/** The sheet of paper over the picture of a list, which keeps the writing on it readable. */
internal fun ColorScheme.pictureVeil(): Color = surface.copy(alpha = if (isNight) VEIL_NIGHT else VEIL_DAY)

@Composable
fun pictureVeil(): Color = MaterialTheme.colorScheme.pictureVeil()

/**
 * The yellow an open item takes as it waits, at [wear] from 0 (new) to 1 (as old as it gets). At
 * night it is the pad's own yellow: the pale day colour turned the ink page grey, not yellow.
 */
fun ColorScheme.agedWash(wear: Float): Color = (if (isNight) primaryFixed else secondary).copy(alpha = OLDEST_WASH * wear)

/** The fill and the text colour of a bubble. The same [seed] always gives the same pair. */
@Composable
fun bubbleColors(seed: Int): Pair<Color, Color> {
    val bubbles = if (isNight()) DarkBubbles else LightBubbles
    return bubbles[seed.mod(bubbles.size)]
}

/**
 * The margin line of a list: a faint red on paper. At night a brighter red at the same strength,
 * which stands as far from the ink page as the day's line does from the paper (about 1.8 to 1).
 */
@Composable
fun marginLineColor(): Color = (if (isNight()) NightMarginRed else MaterialTheme.colorScheme.tertiary).copy(alpha = 0.4f)
