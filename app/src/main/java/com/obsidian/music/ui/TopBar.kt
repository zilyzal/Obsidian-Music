package com.obsidian.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.bringIntoViewRequester

/**
 * The only thing above the list: the three sections as big type, and search. The chosen section
 * is bright with an accent underline that grows in; the others are dim.
 */
@Composable
fun TopBar(
    tab: HomeTab,
    onTab: (HomeTab) -> Unit,
    query: String,
    searchOpen: Boolean,
    onSearchOpenChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    AnimatedContent(
        targetState = searchOpen,
        modifier = modifier.fillMaxWidth().height(60.dp),
        transitionSpec = { fadeIn(tween(180, delayMillis = 40)) togetherWith fadeOut(tween(100)) },
        label = "topBar",
    ) { searching ->
        if (searching) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).height(46.dp).skinBlock(RoundedCornerShape(14.dp)) { container }.padding(horizontal = 14.dp),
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
                IconAction(Icons.Rounded.Close, "Close search") { onSearchOpenChange(false) }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    HomeTab.values().forEach { t -> TabLabel(t, t == tab) { onTab(t) } }
                }
                IconAction(Icons.Rounded.Search, "Search") { onSearchOpenChange(true) }
            }
        }
    }
}

@Composable
internal fun TabLabel(tab: HomeTab, selected: Boolean, onClick: () -> Unit) {
    val skin = LocalSkin.current
    val on by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "tabOn")
    val bring = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    androidx.compose.runtime.LaunchedEffect(selected) { if (selected) bring.bringIntoView() }
    Box(Modifier.bringIntoViewRequester(bring).bouncyClick(0.92f, onClick).padding(vertical = 8.dp)) {
        Text(
            tab.label,
            style = ObsidianType.Tab.copy(fontSize = 22.sp, lineHeight = 26.sp),
            color = lerp(Obsidian.TextPrimary.copy(alpha = 0.42f), Obsidian.TextPrimary, on),
            modifier = Modifier.drawBehind {
                val w = size.width * on
                val h = 4.dp.toPx()
                drawRoundRect(
                    skin.accent,
                    topLeft = Offset((size.width - w) / 2f, size.height + 1.dp.toPx()),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
            },
        )
    }
}
