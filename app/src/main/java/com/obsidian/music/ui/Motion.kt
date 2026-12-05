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

/** Springy press feedback: shrinks slightly while held, settles back with a soft overshoot. */
fun Modifier.bouncyClick(pressedScale: Float = 0.96f, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.32f, stiffness = 380f),
        label = "press",
    )
    this
        .graphicsLayer {
            // Jelly: height changes more than width, so the release wobbles tall-then-wide.
            scaleX = scale
            scaleY = 1f + (scale - 1f) * 1.7f
        }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** Springs a block up into place with a soft overshoot, staggered by [index]. Runs once when it first appears. */
/** Tests switch entrance animations off so screenshots show the settled layout. */
val LocalRiseIn = androidx.compose.runtime.staticCompositionLocalOf { true }

fun Modifier.riseIn(index: Int = 0, distance: androidx.compose.ui.unit.Dp = 44.dp): Modifier = composed {
    if (!LocalRiseIn.current) return@composed Modifier
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L + index * 70L)
        p.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
    }
    graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * distance.toPx()
    }
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
