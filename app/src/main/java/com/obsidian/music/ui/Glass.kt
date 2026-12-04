package com.obsidian.music.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Edge light: brightest along the top, settling to a soft hairline around the rest. */
private fun edgeBrush(strength: Float): Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = strength),
    0.45f to Color.White.copy(alpha = strength * 0.55f),
    1f to Color.White.copy(alpha = strength * 0.45f),
)

/**
 * See-through glass for small controls that sit on empty background (view pill,
 * shuffle, close). Never use it over list content: text would show through.
 */
fun Modifier.glass(
    shape: Shape,
    tint: Color = Color.Transparent,
    edge: Float = 0.42f,
): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.05f),
            ),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    )
    .background(tint)
    .border(width = 1.dp, brush = edgeBrush(edge), shape = shape)

/**
 * Glass for panels that float above scrolling content (mini player, dropdown menu, cards).
 *
 * A see-through fill lets list text show through and collide with the panel's own text,
 * so this sits on an opaque dark base and only *looks* like glass: an accent tint,
 * a soft top-left sheen and a bright top edge.
 */
fun Modifier.glassPanel(
    shape: Shape,
    tint: Color,
    tintAlpha: Float = 0.16f,
    sheen: Float = 0.11f,
    edge: Float = 0.32f,
): Modifier = this
    .clip(shape)
    .background(Obsidian.Surface)
    .background(tint.copy(alpha = tintAlpha))
    .background(
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = sheen),
                Color.White.copy(alpha = 0.02f),
            ),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    )
    .border(width = 1.dp, brush = edgeBrush(edge), shape = shape)

/** Which set of glass shards sits behind the screen. */
enum class AmbientScene { Home, Player, Welcome }

/**
 * Deep obsidian base with two soft glows tinted by the current song's artwork and a few
 * faint glass shards. Colours animate with a short tween when the song changes; nothing
 * animates forever, so an idle screen costs no battery.
 */
@Composable
fun AmbientBackground(
    accent: Color,
    modifier: Modifier = Modifier,
    backdrop: AmbientScene = AmbientScene.Home,
    cover: android.graphics.Bitmap? = null,
    drifting: Boolean = false,
) {
    val glowA by animateColorAsState(accent, tween(900), label = "glowA")
    val glowB by animateColorAsState(
        lerp(Obsidian.Glacier, accent, 0.45f),
        tween(1200),
        label = "glowB",
    )
    val glowC by animateColorAsState(iris(accent), tween(1400), label = "glowC")
    Box(
        modifier
            .fillMaxSize()
            .background(Obsidian.Base)
            .drawBehind {
                val big = size.maxDimension
                val (ax, ay, ar) = when (backdrop) {
                    AmbientScene.Home -> Triple(0.12f, 0.06f, 0.80f)
                    AmbientScene.Player -> Triple(0.50f, 0.30f, 0.72f)
                    AmbientScene.Welcome -> Triple(0.50f, 0.20f, 0.70f)
                }
                val (bx, by, br) = when (backdrop) {
                    AmbientScene.Home -> Triple(0.96f, 0.90f, 0.72f)
                    AmbientScene.Player -> Triple(1.00f, 1.00f, 0.80f)
                    AmbientScene.Welcome -> Triple(0.96f, 0.92f, 0.72f)
                }
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glowA.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(size.width * ax, size.height * ay),
                        radius = big * ar,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glowB.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(size.width * bx, size.height * by),
                        radius = big * br,
                    )
                )

                val (cx, cy, cr) = when (backdrop) {
                    AmbientScene.Home -> Triple(0.98f, 0.30f, 0.55f)
                    AmbientScene.Player -> Triple(0.00f, 0.82f, 0.62f)
                    AmbientScene.Welcome -> Triple(0.05f, 0.75f, 0.55f)
                }
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glowC.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * cx, size.height * cy),
                        radius = big * cr,
                    )
                )
            }
    )
    if (backdrop == AmbientScene.Home && cover != null) {
        val vivid = androidx.compose.runtime.remember {
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1.7f) })
        }
        val t = if (drifting) androidx.compose.animation.core.rememberInfiniteTransition(label = "drift") else null
        val dx = t?.animateFloat(-1f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(22000, easing = androidx.compose.animation.core.LinearOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "dx")
        androidx.compose.runtime.key(cover) {
            val image = androidx.compose.runtime.remember(cover) { cover.asImageBitmap() }
            androidx.compose.foundation.Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 0.58f
                        scaleX = 1.45f; scaleY = 1.45f
                        translationX = (dx?.value ?: 0f) * size.width * 0.07f
                        translationY = -size.height * 0.12f
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Black, 0.55f to Color.Black.copy(alpha = 0.55f), 1f to Color.Transparent), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                    }
            ) {
                drawImage(image, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()), colorFilter = vivid)
            }
        }
    }
}

private fun DrawScope.shard(points: List<Offset>, color: Color, alpha: Float, opacity: Float) {
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        close()
    }
    val minX = points.minOf { it.x }
    val minY = points.minOf { it.y }
    val maxX = points.maxOf { it.x }
    val maxY = points.maxOf { it.y }
    drawPath(
        path,
        Brush.linearGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            start = Offset(minX, minY),
            end = Offset(maxX, maxY),
        ),
        alpha = opacity,
    )
}

/** The third colour of the sheen triad: the accent's hue turned 52 degrees, so glass shows a spectrum. */
internal fun iris(accent: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
    hsv[0] = (hsv[0] + 52f) % 360f
    hsv[1] = hsv[1].coerceIn(0.45f, 0.9f)
    hsv[2] = hsv[2].coerceIn(0.75f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** True-black canvas with a faint dot matrix, the only decoration on the home page. */
@Composable
fun DotGridBackground(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind {
                val step = 22.dp.toPx()
                val r = 1.1.dp.toPx()
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(Color.White.copy(alpha = 0.07f), r, Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
    )
}

/**
 * Tonal background: a deep shade of the current cover's colour, lighter at the top and falling
 * to near-black, so the whole app takes on the song's mood. Colours glide when the song changes.
 */
@Composable
fun TonalBackground(accent: Color, modifier: Modifier = Modifier, drifting: Boolean = true) {
    val drift = if (drifting) androidx.compose.animation.core.rememberInfiniteTransition(label = "tonalDrift").animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(tween(16000, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "tonalDriftP",
    ) else null
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
    val topTone = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], (hsv[1] * 0.9f).coerceIn(0.5f, 0.85f), 0.44f)))
    val midTone = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], (hsv[1] * 0.85f).coerceIn(0.45f, 0.8f), 0.18f)))
    val top by animateColorAsState(topTone, tween(900), label = "toneTop")
    val mid by animateColorAsState(midTone, tween(900), label = "toneMid")
    val glowA by animateColorAsState(accent, tween(900), label = "toneA")
    val glowB by animateColorAsState(iris(accent), tween(1200), label = "toneB")
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(0f to top, 0.45f to mid, 1f to Color(0xFF050507)))
                val big = size.maxDimension
                drawRect(Brush.radialGradient(listOf(glowA.copy(alpha = 0.40f), Color.Transparent), Offset(size.width * (0.05f + 0.35f * (drift?.value ?: 0f)), size.height * (0.10f + 0.08f * (drift?.value ?: 0f))), big * 0.65f))
                drawRect(Brush.radialGradient(listOf(glowB.copy(alpha = 0.34f), Color.Transparent), Offset(size.width * (1.0f - 0.4f * (drift?.value ?: 0f)), size.height * (0.55f - 0.2f * (drift?.value ?: 0f))), big * 0.6f))
                drawRect(Brush.radialGradient(listOf(glowA.copy(alpha = 0.22f), Color.Transparent), Offset(size.width * 0.2f, size.height * 1.0f), big * 0.55f))
            }
    )
}
