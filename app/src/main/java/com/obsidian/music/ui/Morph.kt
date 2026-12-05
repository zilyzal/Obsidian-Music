package com.obsidian.music.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * One shape that can be a squircle, a circle or a scalloped cookie, and every blend between.
 * [n] is the superellipse exponent (5 = soft square, 2 = circle); [amp] is how deep the
 * [lobes] scallops are. Animate [n] and [amp] and the outline morphs smoothly.
 */
class MorphShape(private val n: Float, private val lobes: Int = 9, private val amp: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val half = min(size.width, size.height) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = half / (1f + amp)
        val steps = 144
        val path = Path()
        for (i in 0..steps) {
            val t = i * (2.0 * Math.PI / steps)
            val c = cos(t).toFloat()
            val s = sin(t).toFloat()
            val base = (abs(c).pow(n) + abs(s).pow(n)).pow(-1f / n)
            val rad = scale * base * (1f + amp * cos(lobes * t).toFloat())
            val x = cx + rad * c
            val y = cy + rad * s
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** A cover shape that is stable per song or album: cookie, squircle or soft round. */
@androidx.compose.runtime.Composable
fun rememberCoverShape(key: Long): Shape = androidx.compose.runtime.remember(key) {
    when (((key % 3) + 3) % 3) {
        0L -> MorphShape(2f, 10, 0.05f)
        1L -> MorphShape(4f)
        else -> MorphShape(2.7f)
    }
}
