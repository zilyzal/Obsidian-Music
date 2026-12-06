package com.obsidian.music.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * The motion vocabulary. Every animation in the app picks one of these, so the feel can be
 * tuned in one place. Durations stay under 500 ms; springs bounce only where it is playful.
 */
object MotionSpecs {
    /** Strong ease-out: quick start, long soft landing. */
    val EaseOut = androidx.compose.animation.core.CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    fun <T> press() = androidx.compose.animation.core.tween<T>(90, easing = EaseOut)
    fun <T> release() = spring<T>(dampingRatio = 0.6f, stiffness = 600f)
    fun <T> settle() = spring<T>(dampingRatio = 0.8f, stiffness = 400f)
    fun <T> playful() = spring<T>(dampingRatio = 0.55f, stiffness = 300f)
    fun <T> fade() = androidx.compose.animation.core.tween<T>(160, easing = EaseOut)
    fun <T> enter() = androidx.compose.animation.core.tween<T>(240, easing = EaseOut)
    fun <T> exit() = androidx.compose.animation.core.tween<T>(160, easing = EaseOut)

    /** Gap between items of an entrance, in ms. */
    const val StaggerMs = 45L
}

/** Press feedback: shrinks quickly while held, springs back with a small overshoot. */
fun Modifier.bouncyClick(pressedScale: Float = 0.96f, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) MotionSpecs.press() else MotionSpecs.release(),
        label = "press",
    )
    this
        .graphicsLayer {
            // Height changes a little more than width, so the release has a soft jelly feel.
            scaleX = scale
            scaleY = 1f + (scale - 1f) * 1.4f
        }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** Tests switch entrance animations off so screenshots show the settled layout. */
val LocalRiseIn = androidx.compose.runtime.staticCompositionLocalOf { true }

/** Slides a block up into place and fades it in, staggered by [index]. Runs once when it first appears. */
fun Modifier.riseIn(index: Int = 0, distance: androidx.compose.ui.unit.Dp = 44.dp): Modifier = composed {
    if (!LocalRiseIn.current) return@composed Modifier
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(30L + index.coerceAtMost(8) * MotionSpecs.StaggerMs)
        p.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 380f))
    }
    graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * distance.toPx()
    }
}

/** Shared-element plumbing: the layout scope from the app root and the scope of the page showing the element. */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
val LocalSharedScope = androidx.compose.runtime.compositionLocalOf<androidx.compose.animation.SharedTransitionScope?> { null }
val LocalPageScope = androidx.compose.runtime.compositionLocalOf<androidx.compose.animation.AnimatedVisibilityScope?> { null }

/** Makes this element fly between pages that use the same [key]. Does nothing where no scope is provided (tests). Place it first in the chain. */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@androidx.compose.runtime.Composable
fun Modifier.sharedCover(key: String): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val page = LocalPageScope.current ?: return this
    return with(shared) {
        this@sharedCover.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = page,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.85f, stiffness = 380f) },
        )
    }
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
