package com.obsidian.music.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.hypot

/** Plain colour values of one palette. */
class SkinColors(
    val bg: Color,
    val container: Color,
    val containerHigh: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
)

private fun hsv(h: Float, s: Float, v: Float) =
    Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))))

fun skinFor(source: Color, midnight: Boolean = false): SkinColors {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(source.toArgb(), hsv)
    val h = hsv[0]
    val s = hsv[1].coerceIn(0.5f, 1f)
    // Warm hues (red through yellow) look darker and muddier than blues at the same value, so
    // they get less saturation and more brightness.
    val d = kotlin.math.abs(h - 40f).let { minOf(it, 360f - it) }
    val warm = (1f - d / 55f).coerceIn(0f, 1f)
    val ws = 1f - 0.28f * warm
    val wv = 0.09f * warm
    if (midnight) {
        // True black with a faint tint of the cover, for OLED screens.
        return SkinColors(
            bg = hsv(h, s * 0.30f, 0.05f),
            container = hsv(h, s * 0.38f, 0.13f),
            containerHigh = hsv(h, s * 0.38f, 0.20f),
            accent = hsv(h, s * 0.55f, 1f),
            accent2 = hsv((h + 24f) % 360f, 0.40f, 1f),
            onAccent = hsv(h, s, 0.16f),
        )
    }
    return SkinColors(
        bg = hsv(h, s * 0.92f * ws, 0.33f + wv),
        container = hsv(h, s * 0.82f * ws, 0.45f + wv),
        containerHigh = hsv(h, s * 0.74f * ws, 0.56f + wv),
        accent = hsv(h, s * 0.55f, 1f),
        // A softer neighbouring tint for small marks (favourite star, active chips).
        accent2 = hsv((h + 24f) % 360f, 0.40f, 1f),
        onAccent = hsv(h, s, 0.16f),
    )
}

/**
 * The colour system: flat, solid colour blocks derived from the current song's cover. [bg] is the
 * page, [container] and [containerHigh] raised surfaces, [accent] the bright block (play button,
 * playing song) and [onAccent] the ink on it.
 *
 * The object itself never changes; its colours are snapshot state. A composable that reads one
 * in composition updates when the song changes, and one that reads it while drawing only redraws,
 * so a song change does not recompose the screen.
 */
@Stable
class Skin(initial: SkinColors) {
    private var colors by mutableStateOf(initial)
    val bg: Color get() = colors.bg
    val container: Color get() = colors.container
    val containerHigh: Color get() = colors.containerHigh
    val accent: Color get() = colors.accent
    val accent2: Color get() = colors.accent2
    val onAccent: Color get() = colors.onAccent

    internal fun update(next: SkinColors) {
        colors = next
    }
}

val LocalSkin = staticCompositionLocalOf { Skin(skinFor(Obsidian.Accent)) }

/** Provides the [Skin] for [accent]. */
@Composable
fun ProvideSkin(accent: Color, midnight: Boolean = false, content: @Composable () -> Unit) {
    val skin = remember { Skin(skinFor(accent, midnight)) }
    SideEffect { skin.update(skinFor(accent, midnight)) }
    CompositionLocalProvider(LocalSkin provides skin, content = content)
}

/**
 * Flat page colour. When the song changes the new colour spreads as a circle from ([cx], [cy])
 * (fractions of the screen), like ink dropped on paper. Two quiet circles of a lighter tone
 * give the flat colour some structure.
 */
@Composable
fun SolidBackground(accent: Color, cx: Float, cy: Float, modifier: Modifier = Modifier, midnight: Boolean = false) {
    val target = skinFor(accent, midnight).bg
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target != to) {
            from = to
            to = target
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(from)
                val r = reveal.value
                drawCircle(to, radius = hypot(size.width, size.height) * r, center = Offset(size.width * cx, size.height * cy))
                val soft = lerp(to, Color.White, 0.07f)
            }
    )
}

