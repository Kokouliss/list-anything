package com.kokouliss.listanything.core.ui.theme

import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.kokouliss.listanything.core.ui.devicePrefs
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kokouliss.listanything.core.ui.R
import ds.tokens.DsSpace

/** How much of Commissioner's flare the body text takes, from 0 (a plain sans) to 100. */
private const val WritingFlare = 60f

/** One cut of a variable font file per weight the app writes in. [axes] are the file's other dials, by their tags. */
private fun family(@FontRes font: Int, vararg axes: Pair<String, Float>) = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        val settings = listOf(FontVariation.weight(weight.weight)) + axes.map { (tag, value) -> FontVariation.Setting(tag, value) }
        Font(font, weight, variationSettings = FontVariation.Settings(*settings.toTypedArray()))
    },
)

// Both faces travel with the app, so a heading looks the same on every phone, and both have Greek.
// Literata is a book face: the printed head of a notepad. Its large cut ("opsz") is drawn for headings.
private val Headings = family(R.font.core_ui_literata, "opsz" to 28f)
private val SmallHeadings = family(R.font.core_ui_literata)

// Commissioner is by a Greek designer, so its Greek is drawn and not added. A little of its flare
// ("FLAR") widens the ends of the strokes like a pen pressed down, which is the notepad's own hand.
private val Writing = family(R.font.core_ui_commissioner, "FLAR" to WritingFlare)

// Commissioner is drawn with its own room between letters; Material's extra spacing is for Roboto.
private fun TextStyle.written() = copy(fontFamily = Writing, letterSpacing = 0.sp)

private val AppTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = Headings),
        displayMedium = displayMedium.copy(fontFamily = Headings),
        displaySmall = displaySmall.copy(fontFamily = Headings),
        headlineLarge = headlineLarge.copy(fontFamily = Headings),
        headlineMedium = headlineMedium.copy(fontFamily = Headings),
        headlineSmall = headlineSmall.copy(fontFamily = Headings),
        titleLarge = titleLarge.copy(fontFamily = Headings),
        titleMedium = titleMedium.copy(fontFamily = SmallHeadings),
        titleSmall = titleSmall.copy(fontFamily = SmallHeadings),
        bodyLarge = bodyLarge.written(),
        bodyMedium = bodyMedium.written(),
        bodySmall = bodySmall.written(),
        labelLarge = labelLarge.written(),
        labelMedium = labelMedium.written(),
        labelSmall = labelSmall.written(),
    )
}

// Corners a little tighter than the Material default, closer to cut paper.
private val AppShapes = Shapes(
    small = RoundedCornerShape(DsSpace.radius6),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(DsSpace.radius20),
)

/**
 * The notepad look, with what the person chose for this phone: the paper by day, the size of the
 * text, and, only when they ask for it, the wallpaper colours of Android 12 in place of the paper.
 */
@Composable
fun ListAnythingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val prefs = devicePrefs()
    val context = LocalContext.current
    val colors = when {
        prefs.wallpaperColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> lightColors(prefs.paperTone)
    }
    MaterialTheme(
        colorScheme = colors,
        // Material's own parts (buttons, switches, sheets) move on springs with a little give.
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography,
        shapes = AppShapes,
    ) {
        // On top of the phone's own font size, so someone who set that large keeps it.
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * prefs.textScale),
            content = content,
        )
    }
}

/** Figures of one width, for prices and totals that change while you look: the digits stay in place. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
