package com.example.mindialtimer

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

val RoundedBold: Typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)

private val LabelScale = floatArrayOf(1.08f, 0.92f, 0.74f)
private val LabelAlpha = floatArrayOf(1f, 0.88f, 0.62f)

private fun pt(c: Offset, radius: Float, deg: Float): Offset {
    val a = deg * PI / 180.0
    return Offset(c.x + (radius * sin(a)).toFloat(), c.y - (radius * cos(a)).toFloat())
}

internal fun DrawScope.glowLine(color: Color, a: Offset, b: Offset, w: Float) {
    for (i in 4 downTo 1) drawLine(color.copy(alpha = 0.06f * (5 - i)), a, b, w * (1 + i * 0.9f), StrokeCap.Round)
    drawLine(color, a, b, w, StrokeCap.Round)
}

private fun DrawScope.glowCircle(color: Color, c: Offset, radius: Float, w: Float) {
    for (i in 4 downTo 1) drawCircle(color.copy(alpha = 0.06f * (5 - i)), radius, c, style = Stroke(w * (1 + i * 1.8f)))
    drawCircle(color, radius, c, style = Stroke(w))
}

private fun DrawScope.glowArc(color: Color, c: Offset, radius: Float, sweep: Float, w: Float) {
    val tl = Offset(c.x - radius, c.y - radius)
    val sz = Size(radius * 2, radius * 2)
    for (i in 4 downTo 1) drawArc(color.copy(alpha = 0.06f * (5 - i)), -90f, sweep, false, tl, sz, style = Stroke(w * (1 + i * 1.8f), cap = StrokeCap.Round))
    drawArc(color, -90f, sweep, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
}

private fun zoneColor(t: TimerTheme, base: Color, zone: Int): Color {
    val z0 = if (t.accent != base) t.accent else lerp(base, Color.White, 0.55f)
    return when (zone) {
        0 -> z0
        1 -> base
        else -> base.copy(alpha = base.alpha * 0.5f)
    }
}

private fun zoneLen(zone: Int) = when (zone) { 0 -> 1.25f; 1 -> 1f; else -> 0.75f }

private fun zoneW(zone: Int) = when (zone) { 0 -> 1.3f; 1 -> 1f; else -> 0.8f }

private fun DrawScope.zoneBand(t: TimerTheme, base: Color, c: Offset, radius: Float, w: Float, markIn: Float, markOut: Float) {
    val tl = Offset(c.x - radius, c.y - radius)
    val sz = Size(radius * 2, radius * 2)
    val bounds = listOf(0f, secondsToAngle(ZONE1_SEC.toFloat()), secondsToAngle(ZONE2_SEC.toFloat()), MAX_ANGLE)
    for (z in 0..2) drawArc(
        zoneColor(t, base, z), -90f + bounds[z], bounds[z + 1] - bounds[z], false, tl, sz,
        style = Stroke(w * if (z == 0) 1f else if (z == 1) 0.6f else 0.3f),
    )
    for (b in 1..2) drawLine(zoneColor(t, base, 0), pt(c, markIn, bounds[b]), pt(c, markOut, bounds[b]), w * 0.8f, StrokeCap.Round)
}

private fun DrawScope.drawLabels(center: Offset, radius: Float, base: Float, color: Color, face: Typeface, glow: Float = 0f) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = face }
    for (m in MajorLabelMinutes) {
        val z = zoneOf(m * 60)
        val size = base * LabelScale[z]
        val argb = color.copy(alpha = color.alpha * LabelAlpha[z]).toArgb()
        paint.color = argb
        paint.textSize = size
        if (glow > 0f) paint.setShadowLayer(glow, 0f, 0f, argb)
        val p = pt(center, radius, minutesToAngle(m))
        drawIntoCanvas { it.nativeCanvas.drawText("$m", p.x, p.y + size * 0.35f, paint) }
    }
}

fun DrawScope.resetGlyph(c: Offset, rad: Float, color: Color, w: Float) {
    val tl = Offset(c.x - rad, c.y - rad)
    drawArc(color, 30f, 280f, false, tl, Size(rad * 2, rad * 2), style = Stroke(w, cap = StrokeCap.Round))
    val e = 310.0 * PI / 180.0
    val n = Offset(cos(e).toFloat(), sin(e).toFloat())
    val tg = Offset(-n.y, n.x)
    val p = c + n * rad
    val path = Path().apply {
        moveTo((p + tg * (rad * 0.6f)).x, (p + tg * (rad * 0.6f)).y)
        lineTo((p + n * (rad * 0.5f)).x, (p + n * (rad * 0.5f)).y)
        lineTo((p - n * (rad * 0.5f)).x, (p - n * (rad * 0.5f)).y)
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.screw(p: Offset, rad: Float, angle: Float) {
    drawCircle(Color.Black.copy(alpha = 0.5f), rad * 1.25f, p + Offset(0f, rad * 0.15f))
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFF2F4F5), Color(0xFF9EA3A7), Color(0xFF5D6165)), p - Offset(rad * .3f, rad * .3f), rad * 1.4f),
        rad, p,
    )
    rotate(angle, p) {
        drawLine(Color(0xFF202224), p - Offset(rad * .75f, 0f), p + Offset(rad * .75f, 0f), rad * 0.28f)
    }
}

fun DrawScope.drawDial(t: TimerTheme, seconds: Int, fallen: Int = 0, running: Boolean = false) {
    val ga = if (seconds > 0 || fallen > 0) 1f else 0.5f
    if (t.style == DialStyle.Hourglass) {
        drawHourglass(seconds, fallen, running, ga)
        return
    }
    val r = min(size.width, size.height) / 2f
    val c = center
    val sweep = secondsToAngle(seconds.toFloat())
    when (t.style) {
        DialStyle.Plain -> {
            drawCircle(t.face, r)
            drawCircle(t.faceBorder, r, style = Stroke(r * 0.04f))
            val inner = r * 0.58f
            if (sweep > 0f) drawArc(t.accent.copy(alpha = 0.85f), -90f, sweep, true, Offset(c.x - inner, c.y - inner), Size(inner * 2, inner * 2))
            forEachTick { ang, major, z ->
                val len = r * (if (major) 0.10f else 0.05f) * zoneLen(z)
                drawLine(zoneColor(t, t.tick, z), pt(c, r * 0.93f, ang), pt(c, r * 0.93f - len, ang), strokeWidth = (if (major) r * 0.02f else r * 0.01f) * zoneW(z))
            }
            zoneBand(t, t.tick, c, r * 0.955f, r * 0.02f, r * 0.86f, r * 0.965f)
            drawLabels(c, r * 0.7f, r * 0.085f, t.text, Typeface.DEFAULT_BOLD)
            rotate(sweep, c) { drawLine(t.text, c, Offset(c.x, c.y - inner), strokeWidth = r * 0.025f, cap = StrokeCap.Round) }
            drawCircle(t.text, r * 0.13f, c)
            resetGlyph(c, r * 0.065f, t.bg.copy(alpha = ga), r * 0.022f)
        }

        DialStyle.Retro -> {
            val R = r * 0.9f
            val cc = Offset(c.x, c.y - r * 0.02f)
            for (i in 1..9) drawCircle(Color(0xFF3A2E1A).copy(alpha = 0.05f), R, Offset(cc.x + R * 0.01f * i, cc.y + R * 0.011f * i))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFFFF8), Color(0xFFF1E8CF), Color(0xFFBFB08A)), Offset(cc.x - R * .35f, cc.y - R * .4f), R * 1.6f),
                R, cc,
            )
            val rimR = R * 0.93f
            val rimTl = Offset(cc.x - rimR, cc.y - rimR)
            val rimSz = Size(rimR * 2, rimR * 2)
            drawCircle(t.accent, rimR, cc, style = Stroke(R * 0.1f))
            drawArc(Color.White.copy(alpha = 0.55f), 190f, 80f, false, rimTl, rimSz, style = Stroke(R * 0.035f, cap = StrokeCap.Round))
            drawArc(Color.Black.copy(alpha = 0.25f), 10f, 80f, false, rimTl, rimSz, style = Stroke(R * 0.035f, cap = StrokeCap.Round))
            drawCircle(Color(0xFF3F5A2C), R * 0.99f, cc, style = Stroke(R * 0.012f))
            val face = R * 0.83f
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFE3D8BA), Color(0xFFFFFBEF)), Offset(cc.x + R * .3f, cc.y + R * .35f), R * 1.4f),
                face, cc,
            )
            drawCircle(Color.Black.copy(alpha = 0.18f), face, cc, style = Stroke(R * 0.012f))
            val wr = R * 0.5f
            if (sweep > 0f) drawArc(t.accent, -90f, sweep, true, Offset(cc.x - wr, cc.y - wr), Size(wr * 2, wr * 2))
            val retroBase = t.tick
            forEachTick { ang, major, z ->
                val len = R * (if (major) 0.09f else 0.05f) * zoneLen(z)
                drawLine(zoneColor(t, retroBase, z), pt(cc, R * 0.8f, ang), pt(cc, R * 0.8f - len, ang), strokeWidth = (if (major) R * 0.022f else R * 0.011f) * zoneW(z), cap = StrokeCap.Round)
            }
            zoneBand(t, retroBase, cc, R * 0.815f, R * 0.014f, R * 0.68f, R * 0.82f)
            drawLabels(cc, R * 0.6f, R * 0.115f, t.text, RoundedBold)
            rotate(sweep, cc) { drawLine(t.text, cc, Offset(cc.x, cc.y - R * 0.5f), R * 0.03f, StrokeCap.Round) }
            val cap = R * 0.14f
            drawCircle(Color.Black.copy(alpha = 0.3f), cap * 1.1f, cc + Offset(0f, cap * 0.18f))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFC6CACD), Color(0xFF6F7478)), cc - Offset(cap * .35f, cap * .35f), cap * 1.4f),
                cap, cc,
            )
            drawCircle(Color(0xFF55595C), cap, cc, style = Stroke(cap * 0.08f))
            resetGlyph(cc, cap * 0.5f, Color(0xFF4A4E51).copy(alpha = ga), cap * 0.14f)
        }

        DialStyle.Garage -> {
            val R = r * 0.98f
            val gold = t.accent
            drawCircle(Color.Black.copy(alpha = 0.6f), R, c + Offset(0f, R * 0.03f))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF3A4149), Color(0xFF20252C), Color(0xFF121519)), Offset(c.x - R * .3f, c.y - R * .35f), R * 1.5f),
                R, c,
            )
            drawCircle(Color.Black.copy(alpha = 0.55f), R * 0.995f, c, style = Stroke(R * 0.008f))
            drawCircle(Color.White.copy(alpha = 0.08f), R * 0.982f, c, style = Stroke(R * 0.005f))
            drawCircle(Color.Black.copy(alpha = 0.45f), R * 0.970f, c, style = Stroke(R * 0.007f))
            val band = R * 0.958f
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF2A303B), Color(0xFF1B2029)), Offset(c.x - band * .25f, c.y - band * .3f), band * 1.6f),
                band, c,
            )
            drawCircle(Color(0xFF0C0E12), band, c, style = Stroke(R * 0.008f))
            val inner = R * 0.58f
            drawCircle(Brush.radialGradient(listOf(Color(0xFF0E1218), Color(0xFF080B0F)), c, inner * 1.1f), inner, c)
            for (k in 3 downTo 1) drawCircle(Color.Black.copy(alpha = 0.16f * (4 - k)), inner + R * 0.008f * k, c, style = Stroke(R * 0.014f))
            drawArc(Color.White.copy(alpha = 0.09f), 30f, 120f, false, Offset(c.x - inner, c.y - inner), Size(inner * 2, inner * 2), style = Stroke(R * 0.010f))
            if (sweep > 0f) {
                val wr = inner * 0.94f
                drawArc(gold.copy(alpha = 0.22f), -90f, sweep, true, Offset(c.x - wr, c.y - wr), Size(wr * 2, wr * 2))
                glowArc(gold, c, wr, sweep, R * 0.020f)
            }
            forEachTick { ang, major, z ->
                val col = zoneColor(t, t.tick, z)
                val a = pt(c, R * 0.885f, ang)
                val b = pt(c, R * 0.885f - R * (if (major) 0.085f else 0.042f) * zoneLen(z), ang)
                if (major) glowLine(col, a, b, R * 0.018f * zoneW(z)) else drawLine(col.copy(alpha = col.alpha * 0.95f), a, b, R * 0.009f * zoneW(z), cap = StrokeCap.Round)
            }
            zoneBand(t, t.tick, c, R * 0.92f, R * 0.010f, R * 0.80f, R * 0.925f)
            drawLabels(c, R * 0.715f, R * 0.075f, gold, RoundedBold, R * 0.028f)
            rotate(sweep, c) {
                for (k in 4 downTo 1) drawLine(gold.copy(alpha = 0.05f * (5 - k)), c, Offset(c.x, c.y - R * 0.78f), R * (0.045f + k * 0.028f), StrokeCap.Round)
                val needle = Path().apply {
                    moveTo(c.x - R * 0.030f, c.y + R * 0.02f)
                    lineTo(c.x - R * 0.010f, c.y - R * 0.76f)
                    lineTo(c.x + R * 0.010f, c.y - R * 0.76f)
                    lineTo(c.x + R * 0.030f, c.y + R * 0.02f)
                    close()
                }
                drawPath(needle, Brush.verticalGradient(listOf(Color(0xFFFFD88A), gold, Color(0xFFB26A1E)), c.y - R * 0.78f, c.y + R * 0.02f))
                drawCircle(Color(0xFFFFD88A), R * 0.012f, Offset(c.x, c.y - R * 0.755f))
            }
            val cap = R * 0.10f
            drawCircle(Color.Black.copy(alpha = 0.4f), cap * 1.08f, c + Offset(0f, cap * 0.15f))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF3A414B), Color(0xFF171B21)), c - Offset(cap * .3f, cap * .3f), cap * 1.5f),
                cap, c,
            )
            drawCircle(gold.copy(alpha = 0.5f), cap, c, style = Stroke(R * 0.008f))
            resetGlyph(c, cap * 0.55f, gold.copy(alpha = ga), cap * 0.16f)
        }

        DialStyle.Hourglass -> {}

        DialStyle.Cyber -> {
            val acc = t.accent
            val dim = t.tick
            val w2 = size.width
            val h2 = size.height
            val rows = 6
            val colsN = 10
            val total = rows * colsN
            val mX = w2 * 0.09f
            val uw = w2 - 2 * mX
            val cellW = uw / colsN
            val bw = cellW * 0.82f
            val bh = h2 * 0.062f
            val rowTop = h2 * 0.16f
            val rowBot = h2 * 0.74f
            fun rowY(row: Int) = rowBot - (rowBot - rowTop) * row / (rows - 1f)
            fun segCenter(idx: Float): Offset {
                val row = (idx / colsN).toInt()
                val posF = idx - row * colsN
                val x = if (row % 2 == 0) mX + cellW * (posF + 0.5f) else mX + cellW * (colsN - posF - 0.5f)
                return Offset(x, rowY(row))
            }
            for (row in 0 until rows - 1) {
                val right = row % 2 == 0
                val xEnd = if (right) mX + uw - cellW * 0.5f + bw * 0.35f else mX + cellW * 0.5f - bw * 0.35f
                val xEnd2 = if (right) xEnd + cellW * 0.13f else xEnd - cellW * 0.13f
                val y1 = rowY(row)
                val y2 = rowY(row + 1)
                val ym = (y1 + y2) / 2f
                drawLine(dim.copy(alpha = 0.35f), Offset(xEnd, y1), Offset(xEnd2, ym), r * 0.005f)
                drawLine(dim.copy(alpha = 0.35f), Offset(xEnd2, ym), Offset(xEnd, y2), r * 0.005f)
            }
            val cr = CornerRadius(bh * 0.3f, bh * 0.3f)
            for (k in 0 until total) {
                val cp = segCenter(k.toFloat())
                val lit = sweep > 0f && k.toFloat() / total * MAX_ANGLE < sweep
                val tl = Offset(cp.x - bw / 2f, cp.y - bh / 2f)
                val sz = Size(bw, bh)
                if (lit) {
                    for (g in 2 downTo 1) drawRoundRect(acc.copy(alpha = 0.06f * (3 - g)), Offset(tl.x - bw * 0.15f * g, tl.y - bh * 0.3f * g), Size(bw * (1 + 0.3f * g), bh * (1 + 0.6f * g)), cr)
                    drawRoundRect(acc, tl, sz, cr)
                    drawRoundRect(Color.White.copy(alpha = 0.45f), Offset(tl.x + bw * 0.1f, tl.y + bh * 0.18f), Size(bw * 0.8f, bh * 0.25f), CornerRadius(bh * 0.12f, bh * 0.12f))
                } else {
                    drawRoundRect(dim.copy(alpha = 0.30f), tl, sz, cr, style = Stroke(r * 0.004f))
                    drawRoundRect(dim.copy(alpha = 0.08f), tl, sz, cr)
                }
            }
            if (sweep > 0f) {
                val headIdx = sweep / MAX_ANGLE * total - 0.5f
                if (headIdx >= 0f) {
                    val hp = segCenter(headIdx.coerceIn(0f, total - 1f))
                    for (g in 4 downTo 1) drawCircle(acc.copy(alpha = 0.05f * (5 - g)), r * 0.02f * (1 + g * 0.8f), hp)
                    drawCircle(Color.White, r * 0.009f, hp)
                }
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE }
            for (m in listOf(5, 10, 30, 60, 120, 180)) {
                val idx = minutesToAngle(m) / MAX_ANGLE * total - 0.5f
                if (idx < 0f) continue
                val cp = segCenter(idx.coerceIn(0f, total - 1f))
                val z = zoneOf(m * 60)
                val ts = r * 0.045f * LabelScale[z]
                val argb = acc.copy(alpha = acc.alpha * LabelAlpha[z]).toArgb()
                paint.color = argb
                paint.textSize = ts
                paint.setShadowLayer(r * 0.015f, 0f, 0f, argb)
                drawIntoCanvas { it.nativeCanvas.drawText("$m", cp.x, cp.y - bh * 0.9f, paint) }
            }
            val bk = r * 0.075f
            val mX2 = w2 * 0.05f
            val mY = h2 * 0.03f
            for ((bx, by, sx, sy) in listOf(
                listOf(mX2, mY, 1f, 1f), listOf(w2 - mX2, mY, -1f, 1f),
                listOf(mX2, h2 - mY, 1f, -1f), listOf(w2 - mX2, h2 - mY, -1f, -1f),
            )) {
                val corner = Offset(bx, by)
                glowLine(acc.copy(alpha = 0.4f), corner, corner + Offset(sx * bk, 0f), r * 0.006f)
                glowLine(acc.copy(alpha = 0.4f), corner, corner + Offset(0f, sy * bk), r * 0.006f)
            }
            val bc = Offset(w2 / 2f, h2 * 0.925f)
            glowCircle(dim.copy(alpha = 0.8f), bc, r * 0.052f, r * 0.006f)
            resetGlyph(bc, r * 0.026f, acc.copy(alpha = ga), r * 0.009f)
        }
    }
}
