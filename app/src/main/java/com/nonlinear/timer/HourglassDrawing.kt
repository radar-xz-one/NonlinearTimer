package com.nonlinear.timer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

internal fun DrawScope.woodCap(x: Float, y: Float, w: Float, h: Float) {
    val cr = CornerRadius(h * 0.35f)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFA06F40), Color(0xFF7A4B28), Color(0xFF4E2D17)), startY = y, endY = y + h),
        Offset(x, y), Size(w, h), cr,
    )
    val rnd = Random(11)
    repeat(12) {
        val gy = y + h * (0.12f + 0.76f * rnd.nextFloat())
        drawLine(
            Color.Black.copy(alpha = 0.08f + 0.12f * rnd.nextFloat()),
            Offset(x + h * 0.3f, gy), Offset(x + w - h * 0.3f, gy + (rnd.nextFloat() - 0.5f) * h * 0.12f), 1.5f,
        )
    }
    drawLine(Color.White.copy(alpha = 0.3f), Offset(x + h * 0.35f, y + h * 0.12f), Offset(x + w - h * 0.35f, y + h * 0.12f), 2f)
    drawRoundRect(Color.Black.copy(alpha = 0.4f), Offset(x, y), Size(w, h), cr, style = Stroke(1.5f))
}

private fun DrawScope.woodPost(cx: Float, y0: Float, y1: Float, pw: Float) {
    val h = y1 - y0
    drawRect(
        Brush.horizontalGradient(listOf(Color(0xFF35200F), Color(0xFFA6743F), Color(0xFF5E3A1D), Color(0xFF2E1B0C)), cx - pw / 2, cx + pw / 2),
        Offset(cx - pw / 2, y0), Size(pw, h),
    )
    for (k in listOf(0.18f, 0.5f, 0.82f)) {
        val by = y0 + h * k
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF35200F), Color(0xFFB07C45), Color(0xFF2E1B0C)), cx - pw * 0.7f, cx + pw * 0.7f),
            Offset(cx - pw * 0.7f, by - h * 0.012f), Size(pw * 1.4f, h * 0.024f), CornerRadius(pw * 0.3f),
        )
    }
}

private class HourglassGeom(val w: Float, val h: Float) {
    val cx = w / 2f
    val gTop = h * 0.075f
    val gBot = h * 0.925f
    val mid = (gTop + gBot) / 2f
    val mw = w * 0.33f
    private val nw = w * 0.012f
    val n = 240
    val dy = (gBot - gTop) / n
    val ys = FloatArray(n + 1) { gTop + dy * it }
    val hws = FloatArray(n + 1) { hw(ys[it]) }
    val glass = Path().apply {
        moveTo(cx - hws[0], ys[0])
        for (i in 1..n) lineTo(cx - hws[i], ys[i])
        for (i in n downTo 0) lineTo(cx + hws[i], ys[i])
        close()
    }
    val bulbArea = (0 until n / 2).fold(0f) { a, i -> a + 2f * hws[i] * dy }
    val streaks = buildList {
        for (side in listOf(-1f, 1f)) for (bulb in 0..1) {
            val a = if (bulb == 0) gTop + h * 0.04f else mid + h * 0.06f
            val b = if (bulb == 0) mid - h * 0.06f else gBot - h * 0.04f
            val k = if (side < 0) 0.8f else 0.86f
            val streak = Path()
            var first = true
            for (i in 0..n) {
                val y = ys[i]
                if (y < a || y > b) continue
                val x = cx + side * hws[i] * k
                if (first) { streak.moveTo(x, y); first = false } else streak.lineTo(x, y)
            }
            add(streak)
        }
    }
    val dotX = FloatArray(900)
    val dotY = FloatArray(900)
    val dotC = FloatArray(900)

    init {
        val rnd = Random(3)
        for (i in 0 until 900) {
            dotX[i] = cx - mw + 2f * mw * rnd.nextFloat()
            dotY[i] = gTop + (gBot - gTop) * rnd.nextFloat()
            dotC[i] = rnd.nextFloat()
        }
    }

    private fun hw(y: Float): Float {
        val u = (abs(y - mid) / (mid - gTop)).coerceIn(0f, 1f)
        return when {
            u > 0.82f -> mw * (0.86f + 0.14f * sin(((1f - u) / 0.18f) * (PI / 2)).toFloat())
            u > 0.1f -> {
                val t = (u - 0.1f) / 0.72f
                nw + (mw - nw) * sin(t * PI / 2).pow(1.15).toFloat()
            }
            else -> nw
        }
    }
}

private var geomCache: HourglassGeom? = null

private fun geomFor(w: Float, h: Float): HourglassGeom =
    geomCache?.takeIf { it.w == w && it.h == h } ?: HourglassGeom(w, h).also { geomCache = it }

fun DrawScope.drawHourglass(seconds: Int, fallen: Int, running: Boolean, ga: Float) {
    val w = size.width
    val h = size.height
    val g = geomFor(w, h)
    val cx = g.cx
    val gTop = g.gTop
    val gBot = g.gBot
    val mid = g.mid
    val mw = g.mw
    val n = g.n
    val glass = g.glass
    val bulbArea = g.bulbArea

    val ft = secondsToAngle(seconds.toFloat()) / MAX_ANGLE
    val fb = secondsToAngle(fallen.toFloat()) / MAX_ANGLE
    var yS = mid
    if (ft > 0f) {
        var acc = 0f
        yS = gTop
        for (i in n / 2 - 1 downTo 0) {
            acc += 2f * g.hws[i] * g.dy
            if (acc >= ft * bulbArea) { yS = g.ys[i]; break }
        }
    }
    val m = h * 0.03f
    var yB = gBot
    if (fb > 0f) {
        var acc = 0f
        yB = mid
        for (i in n downTo n / 2 + 1) {
            acc += 2f * g.hws[i] * g.dy
            if (acc >= fb * bulbArea) { yB = g.ys[i]; break }
        }
    }
    val peak = yB - m * 0.5f

    for (i in 1..8) drawOval(
        Color.Black.copy(alpha = 0.06f),
        Offset(cx - w * 0.46f - i * w * 0.004f, h * 0.955f), Size(w * 0.92f + i * w * 0.008f, h * 0.04f + i * h * 0.002f),
    )
    woodPost(cx - w * 0.405f, h * 0.07f, h * 0.93f, w * 0.05f)
    woodPost(cx + w * 0.405f, h * 0.07f, h * 0.93f, w * 0.05f)

    drawPath(glass, Color(0xFFBFD8E6).copy(alpha = 0.1f))
    val sand = Brush.horizontalGradient(
        listOf(Color(0xFFB07F2F), Color(0xFFEFD38E), Color(0xFFD3A24B), Color(0xFFA9792C)), cx - mw, cx + mw,
    )
    clipPath(glass) {
        if (ft > 0f) {
            val dip = if (running) h * 0.02f else h * 0.004f
            drawPath(
                Path().apply {
                    moveTo(0f, yS); quadraticTo(cx, yS + dip * 2f, w, yS)
                    lineTo(w, mid + 4f); lineTo(0f, mid + 4f); close()
                },
                sand,
            )
        }
        if (fb > 0f) {
            drawPath(
                Path().apply {
                    moveTo(0f, yB + m); quadraticTo(cx, yB - m * 2f, w, yB + m)
                    lineTo(w, gBot); lineTo(0f, gBot); close()
                },
                sand,
            )
        }
        if (running && ft > 0f) {
            val ye = if (fb > 0f) peak else gBot - h * 0.02f
            drawLine(Color(0xFFE2BC6C), Offset(cx, mid - h * 0.03f), Offset(cx, ye), w * 0.007f)
            drawLine(Color(0xFFFFEFB8).copy(alpha = 0.6f), Offset(cx - w * 0.001f, mid - h * 0.03f), Offset(cx - w * 0.001f, ye), w * 0.0025f)
        }
        for (i in 0 until 900) {
            val x = g.dotX[i]
            val y = g.dotY[i]
            val c = g.dotC[i]
            val inTop = ft > 0f && y >= yS && y < mid
            val inBot = fb > 0f && y > peak && y > mid
            if (inTop || inBot) drawCircle(
                (if (c < 0.5f) Color.White else Color(0xFF5A3A10)).copy(alpha = 0.18f + 0.15f * c),
                w * 0.0022f + w * 0.0018f * c, Offset(x, y),
            )
        }
        if (fb > 0f) drawPath(
            Path().apply { moveTo(0f, yB + m); quadraticTo(cx, yB - m * 2f, w, yB + m) },
            Color.White.copy(alpha = 0.18f), style = Stroke(2f),
        )
    }
    drawPath(
        glass,
        Brush.horizontalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f), Color.Transparent, Color.White.copy(alpha = 0.14f)),
            cx - mw, cx + mw,
        ),
    )
    drawPath(glass, Color.White.copy(alpha = 0.55f), style = Stroke(w * 0.006f))
    g.streaks.forEachIndexed { idx, streak ->
        val left = idx < 2
        drawPath(
            streak, Color.White.copy(alpha = if (left) 0.4f else 0.16f),
            style = Stroke(if (left) w * 0.013f else w * 0.007f, cap = StrokeCap.Round),
        )
    }
    woodCap(cx - w * 0.47f, h * 0.01f, w * 0.94f, h * 0.065f)
    woodCap(cx - w * 0.47f, h * 0.925f, w * 0.94f, h * 0.065f)
    val mc = Offset(cx, h * 0.0425f)
    val mr = h * 0.024f
    drawCircle(Color.Black.copy(alpha = 0.35f), mr * 1.1f, mc + Offset(0f, mr * 0.15f))
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFE9A8), Color(0xFFC79A3A), Color(0xFF7A5718)), mc - Offset(mr * 0.3f, mr * 0.3f), mr * 1.5f),
        mr, mc,
    )
    drawCircle(Color(0xFF5B3F10), mr, mc, style = Stroke(mr * 0.1f))
    resetGlyph(mc, mr * 0.5f, Color(0xFF3B2708).copy(alpha = ga), mr * 0.16f)
}
