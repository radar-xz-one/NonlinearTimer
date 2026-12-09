package com.nonlinear.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PresetsWide = listOf(3, 5, 10, 30)
private val PresetsNarrow = listOf(3, 5, 10)

@Composable
fun InfoBar(
    theme: TimerTheme,
    height: Dp,
    endTime: String?,
    lastSec: Int,
    onStart: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.fillMaxWidth().height(height).drawBehind { drawPlate(theme) }
            .padding(horizontal = 32.dp, vertical = 10.dp),
    ) {
        if (height >= 96.dp) Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EndTime(theme, endTime, 12.sp, 26.sp)
                Spacer(Modifier.weight(1f))
                Chip(theme, "↻ " + (if (lastSec > 0) fmt(lastSec) else "--:--"), 34.dp, lastSec > 0) { onStart(lastSec) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetsWide.forEach { m ->
                    Chip(theme, stringResource(R.string.preset_min, m), 34.dp, true, Modifier.weight(1f)) { onStart(m * 60) }
                }
            }
        } else Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndTime(theme, endTime, 10.sp, 18.sp)
            Spacer(Modifier.weight(1f))
            PresetsNarrow.forEach { m -> Chip(theme, stringResource(R.string.preset_min, m), 30.dp, true) { onStart(m * 60) } }
            Spacer(Modifier.width(2.dp))
            Chip(theme, "↻ " + (if (lastSec > 0) fmt(lastSec) else "--:--"), 30.dp, lastSec > 0) { onStart(lastSec) }
        }
    }
}

@Composable
private fun EndTime(theme: TimerTheme, endTime: String?, labelSize: TextUnit, timeSize: TextUnit) {
    Column {
        Text(
            stringResource(R.string.end_time), color = theme.text.copy(alpha = 0.7f), fontSize = labelSize,
            fontFamily = theme.font, fontWeight = FontWeight.Bold, lineHeight = labelSize,
        )
        Text(
            endTime ?: "--:--", color = theme.text.copy(alpha = if (endTime != null) 1f else 0.45f), fontSize = timeSize,
            fontFamily = theme.font, fontWeight = FontWeight.Bold, lineHeight = timeSize,
            style = TextStyle(shadow = theme.textShadow),
        )
    }
}

@Composable
private fun Chip(theme: TimerTheme, label: String, h: Dp, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(h / 2)
    Box(
        modifier.height(h).alpha(if (enabled) 1f else 0.35f).clip(shape)
            .background(theme.accent.copy(alpha = 0.14f))
            .border(1.5.dp, theme.accent.copy(alpha = 0.8f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = theme.text, fontSize = 14.sp, fontFamily = theme.font, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
