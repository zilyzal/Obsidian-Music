package com.obsidian.music.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.Track

/**
 * Three pages: previous, current, next. Swiping to a neighbour skips to it; when the new current
 * song arrives the pager re-centres in the same frame, so the page the finger landed on simply
 * becomes the middle page and nothing flickers. [content] gets the song (null past the ends of
 * the queue) and its offset from the middle (-1, 0 or 1).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackPager(
    previous: Track?,
    current: Track,
    next: Track?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    pageSpacing: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    parallax: Boolean = false,
    content: @Composable (track: Track?, offset: Int) -> Unit,
) {
    val state = rememberPagerState(initialPage = 1) { 3 }
    val hasPrev by rememberUpdatedState(previous != null)
    val hasNext by rememberUpdatedState(next != null)
    val skipPrev by rememberUpdatedState(onPrevious)
    val skipNext by rememberUpdatedState(onNext)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    // Re-centre in the same frame the queue moves on.
    val lastId = remember { longArrayOf(current.id) }
    SideEffect {
        if (lastId[0] != current.id) {
            lastId[0] = current.id
            if (state.currentPage != 1) state.requestScrollToPage(1)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.settledPage }.collect { page ->
            when {
                page == 0 && hasPrev -> { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick); skipPrev() }
                page == 2 && hasNext -> { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick); skipNext() }
            }
            if (page != 1) {
                // If the queue did not move (restart instead of skip, or the end of it), glide back.
                kotlinx.coroutines.delay(600)
                if (state.currentPage != 1) state.animateScrollToPage(1)
            }
        }
    }

    HorizontalPager(
        state = state,
        modifier = modifier,
        pageSpacing = pageSpacing,
        contentPadding = contentPadding,
        key = { it },
        beyondViewportPageCount = 1,
    ) { page ->
        val pageModifier = if (!parallax) Modifier else Modifier.graphicsLayer {
            // Neighbours shrink and dim as they move away from the middle.
            val d = kotlin.math.abs(((state.currentPage - page) + state.currentPageOffsetFraction)).coerceIn(0f, 1f)
            val s = 1f - 0.08f * d
            scaleX = s; scaleY = s
            alpha = 1f - 0.5f * d
        }
        Box(pageModifier) {
            when (page) {
                0 -> content(previous, -1)
                1 -> content(current, 0)
                else -> content(next, 1)
            }
        }
    }
}
