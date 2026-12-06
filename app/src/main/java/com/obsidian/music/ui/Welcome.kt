package com.obsidian.music.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.obsidian.music.R

/** First launch: say what we ask for and why, then ask. */
@Composable
fun WelcomeScreen(blocked: Boolean, onAllow: () -> Unit) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.45f))
        val animate = LocalRiseIn.current
        val pop = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (animate) 0.6f else 1f) }
        androidx.compose.runtime.LaunchedEffect(Unit) { pop.animateTo(1f, MotionSpecs.playful()) }
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "Obsidian Music logo",
            modifier = Modifier.size(128.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(RoundedCornerShape(34.dp)),
        )
        Spacer(Modifier.height(28.dp))
        Text("Let's find your music", style = ObsidianType.Welcome, color = Obsidian.TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.riseIn(1, 18.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            "Obsidian plays the songs already on your phone. Nothing is uploaded and nothing leaves the device.",
            style = ObsidianType.Body, color = Obsidian.TextSecondary, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp).riseIn(2, 18.dp),
        )
        Spacer(Modifier.height(30.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.riseIn(3, 18.dp)) { AskRow(Icons.Rounded.MusicNote, "Audio files", "To find the songs on your phone") }
            Box(Modifier.riseIn(4, 18.dp)) { AskRow(Icons.Rounded.Notifications, "Notifications", "For controls on your lock screen") }
        }
        Spacer(Modifier.weight(0.55f))
        BlockButton(if (blocked) "Open Settings" else "Allow access", null, Modifier.fillMaxWidth().riseIn(5, 18.dp), onClick = onAllow)
        Spacer(Modifier.height(14.dp))
        Text(
            if (blocked) "Android needs you to switch audio access on in Settings." else "You can change this any time in Settings.",
            style = ObsidianType.Caption, color = Obsidian.TextTertiary, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun AskRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        Modifier.fillMaxWidth().skinBlock(RoundedCornerShape(26.dp)) { container }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).skinBlock(RoundedCornerShape(16.dp)) { accent }, contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = LocalSkin.current.onAccent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary)
            Text(subtitle, style = ObsidianType.Caption, color = Obsidian.TextSecondary)
        }
    }
}
