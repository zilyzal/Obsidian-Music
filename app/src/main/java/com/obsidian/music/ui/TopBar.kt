package com.obsidian.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.LibraryView

/** The top row: the view picker (or the search field), shuffle and search. */
@Composable
fun TopBar(
    view: LibraryView,
    query: String,
    searchOpen: Boolean,
    canShuffle: Boolean,
    onOpenViews: () -> Unit,
    onSearchOpenChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedContent(
            targetState = searchOpen,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                (fadeIn(tween(180, delayMillis = 60)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 500f), initialScale = 0.85f)) togetherWith
                    (fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 0.9f))
            },
            label = "topLeft",
        ) { searching ->
            if (searching) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                Row(
                    Modifier.fillMaxWidth().height(46.dp).skinBlock(RoundedCornerShape(23.dp)) { containerHigh }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = Obsidian.TextSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Songs, artists, albums", style = ObsidianType.Body, color = Obsidian.TextTertiary)
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = ObsidianType.Body.copy(color = Obsidian.TextPrimary),
                            cursorBrush = SolidColor(LocalSkin.current.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                }
            } else {
                Row(
                    Modifier
                        .height(46.dp)
                        .bouncyClick(0.94f, onOpenViews)
                        .skinBlock(RoundedCornerShape(23.dp)) { containerHigh }
                        .padding(start = 18.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(view.label, style = ObsidianType.Pill, color = Obsidian.TextPrimary)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ExpandMore, "Change view", tint = Obsidian.TextSecondary, modifier = Modifier.size(22.dp))
                }
            }
        }
        if (!searchOpen && canShuffle) RoundButton(Icons.Rounded.Shuffle, "Shuffle all", onClick = onShuffle)
        RoundButton(
            if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
            if (searchOpen) "Close search" else "Search",
            bright = searchOpen,
            onClick = { onSearchOpenChange(!searchOpen) },
        )
    }
}

/** Songs / Albums / Artists. A bright block slides under the labels and stretches toward the target. */
@Composable
fun TabStrip(tab: HomeTab, onSelect: (HomeTab) -> Unit, modifier: Modifier = Modifier) {
    val skin = LocalSkin.current
    val tabs = HomeTab.values()
    val pos by animateFloatAsState(tab.ordinal.toFloat(), spring(dampingRatio = 0.62f, stiffness = 420f), label = "tabPos")
    BoxWithConstraints(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(48.dp)
            .skinBlock(RoundedCornerShape(24.dp)) { container }
            .drawBehind {
                val w = size.width / tabs.size
                // Stretch: the block is widest halfway between two tabs.
                val frac = pos - kotlin.math.floor(pos)
                val stretch = kotlin.math.sin(frac * Math.PI.toFloat()) * w * 0.35f
                val inset = 4.dp.toPx()
                drawRoundRect(
                    skin.accent,
                    topLeft = Offset(pos * w + inset - stretch / 2f, inset),
                    size = Size(w - inset * 2 + stretch, size.height - inset * 2),
                    cornerRadius = CornerRadius(size.height, size.height),
                )
            },
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp)) {
            tabs.forEach { t ->
                val selected = t == tab
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bouncyClick(0.94f) { onSelect(t) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t.label, style = ObsidianType.Button, color = if (selected) skin.onAccent else Obsidian.TextSecondary)
                }
            }
        }
    }
}
