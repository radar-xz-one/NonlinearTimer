package com.nonlinear.timer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.min

fun DrawScope.drawPlate(t: TimerTheme) {
    val dp1 = 1.dp.toPx()
    val x = 10 * dp1
    val y = 6 * dp1
    val w = size.width - 2 * x
    val h = size.height - 2 * y
    val tl = Offset(x, y)
    val sz = Size(w, h)
    when (t.style) {
        DialStyle.Plain -> {
            val cr = CornerRadius(min(h * 0.3f, 18 * dp1))
            drawRoundRect(Color.Black.copy(alpha = 0.06f), tl + Offset(0f, 3 * dp1), sz, cr)
            drawRoundRect(t.face, tl, sz, cr)
            drawRoundRect(t.faceBorder.copy(alpha = 0.6f), tl, sz, cr, style = Stroke(dp1))
        }

        DialStyle.Retro -> {
            val cr = min(h * 0.3f, 22 * dp1)
            for (i in 1..5) drawRoundRect(Color(0xFF3A2E1A).copy(alpha = 0.05f), tl + Offset(i * 0.8f * dp1, i * dp1), sz, CornerRadius(cr))
            drawRoundRect(t.accent, tl, sz, CornerRadius(cr))
            val rim = 5 * dp1
            drawLine(Color.White.copy(alpha = 0.45f), Offset(x + cr, y + rim * 0.45f), Offset(x + w - cr, y + rim * 0.45f), rim * 0.35f, StrokeCap.Round)
            val itl = tl + Offset(rim, rim)
            val isz = Size(w - 2 * rim, h - 2 * rim)
            val icr = CornerRadius(cr - rim)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFFFF8), Color(0xFFF1E8CF)), y, y + h), itl, isz, icr)
            drawRoundRect(Color(0xFF3F5A2C).copy(alpha = 0.6f), itl, isz, icr, style = Stroke(dp1))
        }

        DialStyle.Cyber -> {
            val cr = CornerRadius(6 * dp1)
            drawRoundRect(t.accent.copy(alpha = 0.06f), tl, sz, cr)
            var yy = y + 3 * dp1
            while (yy < y + h - 2 * dp1) {
                drawLine(t.accent.copy(alpha = 0.035f), Offset(x + 2 * dp1, yy), Offset(x + w - 2 * dp1, yy), dp1)
                yy += 4 * dp1
            }
            for (i in 4 downTo 1) drawRoundRect(t.tick.copy(alpha = 0.05f * (5 - i)), tl, sz, cr, style = Stroke(dp1 * (1 + i * 1.6f)))
            drawRoundRect(t.tick.copy(alpha = 0.7f), tl, sz, cr, style = Stroke(dp1))
            val l = min(h * 0.3f, 18 * dp1)
            val bw = 2.5f * dp1
            for ((cx, sx) in listOf(x to 1f, x + w to -1f)) for ((cy, sy) in listOf(y to 1f, y + h to -1f)) {
                val c = Offset(cx, cy)
                glowLine(t.accent, c, c + Offset(sx * l, 0f), bw)
                glowLine(t.accent, c, c + Offset(0f, sy * l), bw)
            }
        }

        DialStyle.Garage -> {
            val cr = CornerRadius(4 * dp1)
            drawRoundRect(Color.Black.copy(alpha = 0.5f), tl + Offset(0f, 3 * dp1), sz, cr)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF5A5E62), Color(0xFF3B3E41), Color(0xFF2E3033)), y, y + h), tl, sz, cr)
            var yy = y + 2f
            var k = 0
            while (yy < y + h - 2f) {
                drawLine(if (k % 2 == 0) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.07f), Offset(x + 2f, yy), Offset(x + w - 2f, yy), 1f)
                yy += 2f; k++
            }
            drawLine(Color.White.copy(alpha = 0.25f), Offset(x + cr.x, y + dp1), Offset(x + w - cr.x, y + dp1), 1.5f * dp1)
            drawLine(Color.Black.copy(alpha = 0.6f), Offset(x + cr.x, y + h - dp1), Offset(x + w - cr.x, y + h - dp1), 1.5f * dp1)
            drawRoundRect(Color(0xFF151617), tl, sz, cr, style = Stroke(1.5f * dp1))
            val r = min(h * 0.08f, 5 * dp1)
            val d = r * 2.4f
            listOf(Offset(x + d, y + d) to 20f, Offset(x + w - d, y + d) to 75f, Offset(x + d, y + h - d) to 130f, Offset(x + w - d, y + h - d) to 160f)
                .forEach { (p, a) -> screw(p, r, a) }
        }

        DialStyle.Hourglass -> {
            val cr = CornerRadius(h * 0.35f)
            drawRoundRect(Color.Black.copy(alpha = 0.35f), tl + Offset(0f, 3 * dp1), sz, cr)
            woodCap(x, y, w, h)
            val inset = 5 * dp1
            drawRoundRect(
                t.accent.copy(alpha = 0.55f), tl + Offset(inset, inset), Size(w - 2 * inset, h - 2 * inset),
                CornerRadius(h * 0.35f - inset), style = Stroke(dp1),
            )
            val sr = 3.5f * dp1
            val si = inset + sr + 4 * dp1
            for (p in listOf(Offset(x + si, y + h / 2), Offset(x + w - si, y + h / 2))) drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFE9A8), Color(0xFFC79A3A), Color(0xFF7A5718)), p - Offset(sr * 0.3f, sr * 0.3f), sr * 1.5f),
                sr, p,
            )
        }
    }
}
