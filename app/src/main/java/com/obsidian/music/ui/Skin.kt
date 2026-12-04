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
    val onAccent: Color,
)

private fun hsv(h: Float, s: Float, v: Float) =
    Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))))

fun skinFor(source: Color): SkinColors {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(source.toArgb(), hsv)
    val h = hsv[0]
    val s = hsv[1].coerceIn(0.5f, 1f)
    return SkinColors(
        bg = hsv(h, s * 0.85f, 0.17f),
        container = hsv(h, s * 0.72f, 0.27f),
        containerHigh = hsv(h, s * 0.66f, 0.36f),
        accent = hsv(h, s * 0.55f, 1f),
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
    val onAccent: Color get() = colors.onAccent

    internal fun update(next: SkinColors) {
        colors = next
    }
}

val LocalSkin = staticCompositionLocalOf { Skin(skinFor(Obsidian.Accent)) }

/** Provides the [Skin] for [accent]. */
@Composable
fun ProvideSkin(accent: Color, content: @Composable () -> Unit) {
    val skin = remember { Skin(skinFor(accent)) }
    SideEffect { skin.update(skinFor(accent)) }
    CompositionLocalProvider(LocalSkin provides skin, content = content)
}

/**
 * Flat page colour. When the song changes the new colour spreads as a circle from ([cx], [cy])
 * (fractions of the screen), like ink dropped on paper. Two quiet circles of a lighter tone
 * give the flat colour some structure.
 */
@Composable
fun SolidBackground(accent: Color, cx: Float, cy: Float, modifier: Modifier = Modifier) {
    val target = skinFor(accent).bg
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
                val soft = lerp(to, Color.White, 0.05f)
                drawCircle(soft, radius = size.width * 0.62f, center = Offset(size.width * 1.0f, size.height * 0.04f))
                drawCircle(soft, radius = size.width * 0.42f, center = Offset(size.width * -0.05f, size.height * 0.78f))
            }
    )
}

/** Stand-ins for the old backdrop layers: the flat design has nothing to sample. */
object FlatLayer

fun rememberLayerBackdrop(): FlatLayer = FlatLayer

@Suppress("UNUSED_PARAMETER")
fun Modifier.layerBackdrop(layer: Any?): Modifier = this
