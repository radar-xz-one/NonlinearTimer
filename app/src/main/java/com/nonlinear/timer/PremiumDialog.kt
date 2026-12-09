package com.nonlinear.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun PremiumDialog(theme: TimerTheme, price: String?, onBuy: () -> Unit, onDismiss: () -> Unit) {
    val benefits = listOf(
        R.string.premium_benefit_ads,
        R.string.premium_benefit_endtime,
        R.string.premium_benefit_presets,
        R.string.premium_benefit_repeat,
        R.string.premium_benefit_plate,
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(theme.bgBrush)
                .border(2.dp, theme.accent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(20.dp),
        ) {
            Text(
                stringResource(R.string.premium_title), color = theme.text, fontSize = 22.sp,
                fontFamily = theme.font, fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = theme.textShadow),
            )
            Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                benefits.forEach {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(end = 10.dp)) {
                            Text("◆", color = theme.accent, fontSize = 10.sp)
                        }
                        Text(stringResource(it), color = theme.text, fontSize = 15.sp, fontFamily = theme.font)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, theme.accent.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                        .clickable(onClick = onDismiss).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.premium_cancel), color = theme.text.copy(alpha = 0.8f), fontSize = 15.sp, fontFamily = theme.font)
                }
                Box(
                    Modifier.weight(1.4f).clip(RoundedCornerShape(24.dp))
                        .background(theme.accent)
                        .clickable(onClick = onBuy).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        price?.let { stringResource(R.string.premium_buy_price, it) } ?: stringResource(R.string.premium_buy),
                        color = theme.bg, fontSize = 16.sp, fontFamily = theme.font, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
