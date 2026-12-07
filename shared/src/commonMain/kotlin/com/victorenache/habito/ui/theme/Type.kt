package com.victorenache.habito.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.bricolage_grotesque_medium
import habito.shared.generated.resources.bricolage_grotesque_regular
import habito.shared.generated.resources.instrument_sans_medium
import habito.shared.generated.resources.instrument_sans_regular
import org.jetbrains.compose.resources.Font

/** Display face: big titles and progress numbers. */
@Composable
fun bricolageGrotesque(): FontFamily = FontFamily(
    Font(Res.font.bricolage_grotesque_regular, FontWeight.Normal),
    Font(Res.font.bricolage_grotesque_medium, FontWeight.Medium)
)

/** Text face: everything else. */
@Composable
fun instrumentSans(): FontFamily = FontFamily(
    Font(Res.font.instrument_sans_regular, FontWeight.Normal),
    Font(Res.font.instrument_sans_medium, FontWeight.Medium)
)

/**
 * Two weights only (400 and 500) and a tight scale.
 * Heavier weights read as shouty against a dark canvas.
 *
 * displaySmall and titleLarge use Bricolage Grotesque Medium with slightly
 * negative tracking; every other style uses Instrument Sans.
 */
@Composable
fun habitoTypography(): Typography {
    val display = bricolageGrotesque()
    val text = instrumentSans()
    return remember(display, text) {
        // Material's defaults already use 400/500 only; they just get our text face.
        val defaults = Typography()
        fun TextStyle.inText() = copy(fontFamily = text)

        Typography(
            displayLarge = defaults.displayLarge.inText(),
            displayMedium = defaults.displayMedium.inText(),
            displaySmall = TextStyle(
                fontFamily = display,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.5).sp
            ),
            headlineLarge = defaults.headlineLarge.inText(),
            headlineMedium = defaults.headlineMedium.inText(),
            headlineSmall = defaults.headlineSmall.inText(),
            titleLarge = TextStyle(
                fontFamily = display,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp
            ),
            titleMedium = TextStyle(
                fontFamily = text,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            ),
            titleSmall = defaults.titleSmall.inText(),
            bodyLarge = defaults.bodyLarge.inText(),
            bodyMedium = TextStyle(
                fontFamily = text,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal
            ),
            bodySmall = TextStyle(
                fontFamily = text,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal
            ),
            labelLarge = defaults.labelLarge.inText(),
            labelMedium = defaults.labelMedium.inText(),
            labelSmall = TextStyle(
                fontFamily = text,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.4.sp
            )
        )
    }
}

/**
 * Numbers that show progress (header count, streaks, stats): Bricolage
 * Grotesque Medium with tabular figures, so digits don't shift as they change.
 * Carries no size: merge it into a scale style with [asNumbers].
 */
@Composable
fun habitoNumberStyle(): TextStyle {
    val display = bricolageGrotesque()
    return remember(display) {
        TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        )
    }
}

internal val LocalHabitoNumberStyle = staticCompositionLocalOf { TextStyle(fontFeatureSettings = "tnum") }

/** This style, set as a progress number: e.g. `typography.titleLarge.asNumbers()`. */
@Composable
fun TextStyle.asNumbers(): TextStyle = merge(LocalHabitoNumberStyle.current)
