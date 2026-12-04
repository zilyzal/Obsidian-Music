package com.obsidian.music.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.launch

/** The layer every floating glass element on the current screen refracts. */
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Phone tilt in -1..1 on both axes. When set, the catch-light on glass slides as the phone moves. */
val LocalGlassTilt = compositionLocalOf<(() -> Offset)?> { null }

/** Optical presets. Thicker glass bends more light at its rim; heavier frost keeps text readable. */
enum class GlassStyle(
    val blur: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val surface: Float,
    val aberration: Boolean,
) {
    /** Small pills and round buttons that float over the list. */
    Pill(blur = 2.dp, refractionHeight = 18.dp, refractionAmount = 40.dp, surface = 0.16f, aberration = true),

    /** Mini player and menus: frosted enough that nothing behind competes with their text. */
    Panel(blur = 9.dp, refractionHeight = 22.dp, refractionAmount = 46.dp, surface = 0.36f, aberration = true),

    /** Thick lens for the big play button and the player deck. */
    Lens(blur = 1.5.dp, refractionHeight = 28.dp, refractionAmount = 58.dp, surface = 0.07f, aberration = true),

    /** Bottom sheets over the player: heavy frost, gentle rim. */
    Sheet(blur = 16.dp, refractionHeight = 24.dp, refractionAmount = 38.dp, surface = 0.52f, aberration = true),

    /** Seek thumb: clear glass that magnifies the bar beneath it. */
    Thumb(blur = 0.5.dp, refractionHeight = 8.dp, refractionAmount = 18.dp, surface = 0f, aberration = true),
}

/**
 * Specular rim: a bright top-left catch-light that fades around the edge, with a faint lower
 * glint. [tilt] slides the light across the glass as the phone moves, like a real lens.
 */
internal fun Modifier.specularRim(shape: Shape, strength: Float, accent: Color, tilt: (() -> Offset)?): Modifier =
    drawWithContent {
        drawContent()
        val t = tilt?.invoke() ?: Offset.Zero
        val dx = size.width * 0.55f * t.x
        val dy = size.height * 0.55f * t.y
        val brush = Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.55f * strength),
            0.32f to Color.White.copy(alpha = 0.10f * strength),
            0.68f to accent.copy(alpha = 0.16f * strength),
            1f to Color.White.copy(alpha = 0.30f * strength),
            start = Offset(dx, dy),
            end = Offset(size.width + dx, size.height + dy),
        )
        val outline = shape.createOutline(size, layoutDirection, this)
        // Glass thickness: a soft inner band, a bright crisp rim, and light pooling along the bottom edge.
        drawOutline(outline, Color.White.copy(alpha = 0.07f * strength), style = Stroke(5.dp.toPx()))
        drawOutline(outline, brush, style = Stroke(1.3.dp.toPx()))
        drawOutline(
            outline,
            Brush.verticalGradient(0.55f to Color.Transparent, 1f to accent.copy(alpha = 0.34f * strength)),
            style = Stroke(2.dp.toPx()),
        )
    }

private val sheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.10f),
    0.45f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.10f),
)

/**
 * Liquid glass: the content behind is sampled, bent at the rim like a thick lens, lightly
 * blurred, saturated and tinted, then lit with a specular rim.
 *
 * [press] (0..1) swells the glass while it is held, the way a drop of liquid bulges under a
 * finger; only the glass layer scales, so the refracted image stays put.
 */
fun Modifier.liquidGlass(
    shape: Shape,
    style: GlassStyle = GlassStyle.Pill,
    tint: Color = Color.Transparent,
    tintAlpha: Float = 0f,
    rim: Float = 1f,
    press: () -> Float = { 0f },
    backdrop: Backdrop? = null,
): Modifier = composed {
    val source = backdrop ?: LocalGlassBackdrop.current ?: return@composed this
    val tilt = LocalGlassTilt.current
    val accent = if (tint == Color.Transparent) Color.White else tint
    this
        .drawBackdrop(
            backdrop = source,
            shape = { shape },
            effects = {
                vibrancy()
                blur(style.blur.toPx())
                lens(
                    refractionHeight = style.refractionHeight.toPx(),
                    refractionAmount = style.refractionAmount.toPx(),
                    chromaticAberration = style.aberration,
                )
            },
            layerBlock = {
                val p = press()
                // A drop bulges a little wider than it grows tall.
                scaleX = 1f + 0.10f * p
                scaleY = 1f + 0.045f * p
            },
            onDrawSurface = {
                drawRect(Obsidian.Ink.copy(alpha = style.surface))
                if (tintAlpha > 0f) drawRect(tint.copy(alpha = tintAlpha))
                drawRect(sheen)
            },
        )
        .specularRim(shape, rim, accent, tilt)
}

/**
 * Tap handling for liquid glass: tracks finger-down as a springy 0..1 value for [liquidGlass]'s
 * press, gives a light haptic tick and fires [onClick] on release.
 */
class LiquidPress internal constructor(internal val anim: Animatable<Float, AnimationVector1D>) {
    val value: Float get() = anim.value
}

@Composable
fun rememberLiquidPress(): LiquidPress = remember { LiquidPress(Animatable(0f)) }

fun Modifier.liquidClickable(
    press: LiquidPress,
    enabled: Boolean = true,
    haptic: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    if (!enabled) return@composed this
    val anim = press.anim
    val latest = rememberUpdatedState(onClick)
    this.pointerInput(press) {
        val down = spring<Float>(dampingRatio = 0.5f, stiffness = 420f)
        // Underdamped on release: the drop wobbles like a jelly before it settles.
        val up = spring<Float>(dampingRatio = 0.2f, stiffness = 240f)
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            scope.launch { anim.animateTo(1f, down) }
            val release = waitForUpOrCancellation()
            scope.launch { anim.animateTo(0f, up) }
            if (release != null) {
                release.consume()
                if (haptic) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                latest.value()
            }
        }
    }
}

/** Frosted look for lists drawn inside a glass sheet (nested refraction isn't possible). */
fun Modifier.frostRow(shape: Shape, selected: Boolean, accent: Color): Modifier = this
    .clip(shape)
    .background(
        if (selected) Brush.linearGradient(listOf(accent.copy(alpha = 0.62f), iris(accent).copy(alpha = 0.50f)))
        else Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.08f)))
    )
    .border(
        0.8.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = if (selected) 0.40f else 0.14f), Color.White.copy(alpha = 0.02f))),
        shape,
    )

/**
 * Frosted glass for things that sit inside the scrolling content (where real refraction cannot
 * sample itself): a milky gradient, a tint, and the same specular rim the true glass wears.
 */
fun Modifier.frostGlass(shape: Shape, tint: Color, rim: Float = 1f): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))))
    .background(tint)
    .specularRim(shape, rim, if (tint.alpha > 0f) tint.copy(alpha = 1f) else Color.White, null)
