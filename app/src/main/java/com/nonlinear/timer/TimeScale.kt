package com.nonlinear.timer

import kotlin.math.roundToInt

const val MAX_ANGLE = 340f
const val MAX_MINUTES = 180
const val ZONE1_SEC = 600
const val ZONE2_SEC = 1800

private val KnotMinutes = floatArrayOf(0f, ZONE1_SEC / 60f, ZONE2_SEC / 60f, MAX_MINUTES.toFloat())
private val KnotAngles = floatArrayOf(0f, 180f, 260f, MAX_ANGLE)

private fun interp(x: Float, xs: FloatArray, ys: FloatArray): Float {
    for (i in 1 until xs.size) if (x <= xs[i]) {
        val t = (x - xs[i - 1]) / (xs[i] - xs[i - 1])
        return ys[i - 1] + t * (ys[i] - ys[i - 1])
    }
    return ys.last()
}

fun angleToSeconds(angle: Float): Float = interp(angle.coerceIn(0f, MAX_ANGLE), KnotAngles, KnotMinutes) * 60f

fun secondsToAngle(seconds: Float): Float =
    interp((seconds / 60f).coerceIn(0f, MAX_MINUTES.toFloat()), KnotMinutes, KnotAngles)

fun minutesToAngle(minutes: Int): Float = secondsToAngle(minutes * 60f)

fun snapSeconds(seconds: Float): Int {
    val step = when {
        seconds <= ZONE1_SEC -> 10
        seconds <= ZONE2_SEC -> 30
        seconds <= 3600f -> 60
        else -> 300
    }
    return ((seconds / step).roundToInt() * step).coerceIn(0, MAX_MINUTES * 60)
}

val MajorLabelMinutes = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 15, 20, 25, 30, 60, 90, 120, 150, 180)

fun zoneOf(seconds: Int): Int = if (seconds <= ZONE1_SEC) 0 else if (seconds <= ZONE2_SEC) 1 else 2

fun forEachTick(block: (angle: Float, major: Boolean, zone: Int) -> Unit) {
    for (s in 0 until ZONE1_SEC step 10) block(secondsToAngle(s.toFloat()), s % 60 == 0, 0)
    for (m in ZONE1_SEC / 60 until ZONE2_SEC / 60) block(minutesToAngle(m), m % 5 == 0, 1)
    for (m in ZONE2_SEC / 60 until MAX_MINUTES step 5) block(minutesToAngle(m), m % 30 == 0, 2)
}
