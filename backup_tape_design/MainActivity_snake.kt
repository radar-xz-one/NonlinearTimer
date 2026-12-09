package com.example.mindialtimer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import kotlinx.coroutines.flow.drop
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.core.view.WindowCompat
import com.google.android.gms.ads.MobileAds
import kotlin.math.atan2

class TimerTheme(
    val bg: Color,
    val face: Brush,
    val faceBorder: Color,
    val accent: Color,
    val tick: Color,
    val text: Color,
    val style: DialStyle,
    val bgBrush: Brush,
    val font: FontFamily,
    val weight: FontWeight,
    val spacing: TextUnit = 0.sp,
    val textShadow: Shadow? = null,
)

enum class DialStyle { Plain, Retro, Garage, Cyber, Hourglass }

val Themes = listOf(
    TimerTheme(
        Color(0xFFF5F1E8),
        Brush.verticalGradient(listOf(Color.White, Color(0xFFE9E9EE))),
        Color(0xFFB0B0B8), Color(0xFFFF5A3C), Color(0xFF444444), Color(0xFF222222),
        DialStyle.Plain, SolidColor(Color(0xFFF5F1E8)), FontFamily.Monospace, FontWeight.Light,
    ),
    TimerTheme(
        Color(0xFFF3EBD8),
        SolidColor(Color.Unspecified), Color.Unspecified, Color(0xFF6E9150), Color(0xFF4A5B3A), Color(0xFF3B4A2E),
        DialStyle.Retro, Brush.verticalGradient(listOf(Color(0xFFF7F0DE), Color(0xFFE9DFC4))),
        FontFamily(RoundedBold), FontWeight.Black,
        0.sp, Shadow(Color.White, Offset(0f, 4f), 0f),
    ),
    TimerTheme(
        Color.Black,
        SolidColor(Color.Unspecified), Color.Unspecified, Color(0xFF00F0FF), Color(0xFF2E9BFF), Color(0xFF00F0FF),
        DialStyle.Cyber, SolidColor(Color(0xFF000000)), FontFamily.Monospace, FontWeight.Thin,
        4.sp, Shadow(Color(0xFF00F0FF), Offset.Zero, 28f),
    ),
    TimerTheme(
        Color(0xFF14171D),
        SolidColor(Color.Unspecified), Color.Unspecified, Color(0xFFE8A33D), Color(0xFF4E5866), Color(0xFFE8A33D),
        DialStyle.Garage,
        Brush.verticalGradient(listOf(Color(0xFF1B2029), Color(0xFF0F1218))),
        FontFamily.Monospace, FontWeight.Bold,
        0.sp, Shadow(Color(0xFFE8A33D).copy(alpha = 0.85f), Offset.Zero, 22f),
    ),
    TimerTheme(
        Color(0xFF2A1C12),
        SolidColor(Color.Unspecified), Color.Unspecified, Color(0xFFE0B25A), Color(0xFFE0B25A), Color(0xFFF1DDA8),
        DialStyle.Hourglass, Brush.verticalGradient(listOf(Color(0xFF3A2818), Color(0xFF1F140C))),
        FontFamily.Serif, FontWeight.Medium,
        2.sp, Shadow(Color.Black, Offset(0f, 4f), 8f),
    ),
)


class Feedback(context: Context) {
    private val clickData = ShortArray(480) { i ->
        val env = 1.0 - i / 480.0
        ((if (i % 2 == 0) 1 else -1) * 9000 * env * env).toInt().toShort()
    }
    private val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        )
        .setAudioFormat(
            AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(24000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(clickData.size * 2)
        .build().also { it.write(clickData, 0, clickData.size) }

    fun click(zone: Int = 1) {
        track.stop(); track.reloadStaticData()
        track.playbackRate = intArrayOf(34000, 24000, 17000)[zone]
        track.play()
    }

    private val vib = context.getSystemService(android.os.Vibrator::class.java)
    private val vibAttrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()

    fun tick(strong: Boolean = false) {
        vib.vibrate(
            android.os.VibrationEffect.createOneShot(if (strong) 60L else 18L, if (strong) 255 else 160),
            vibAttrs,
        )
    }

    fun release() {
        track.release()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 0)
        if (!getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_PREMIUM, false)) Thread { MobileAds.initialize(this) {} }.start()
        setContent { MaterialTheme { App() } }
    }
}

fun fmt(sec: Int) = if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, sec / 60 % 60, sec % 60) else "%02d:%02d".format(sec / 60, sec % 60)

@Composable
fun App() {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val feedback = remember { Feedback(context) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }

    val pagerState = rememberPagerState(initialPage = prefs.getInt(KEY_THEME, 0).coerceIn(0, Themes.lastIndex)) { Themes.size }
    var wakeLock by remember { mutableStateOf(true) }
    var soundOn by remember { mutableStateOf(prefs.getBoolean(KEY_SOUND, true)) }
    var vibeOn by remember { mutableStateOf(prefs.getBoolean(KEY_VIBE, true)) }
    var seconds by remember { mutableIntStateOf(TimerService.remaining()) }
    var running by remember { mutableStateOf(seconds > 0) }
    var fallen by remember { mutableIntStateOf(TimerService.fallen()) }
    var lastSec by remember { mutableIntStateOf(prefs.getInt(KEY_LAST, 0)) }
    val billing = remember { Billing(context) }
    DisposableEffect(Unit) { billing.connect(); onDispose { billing.end() } }
    val bannerSize = rememberBannerSize()
    val slotH = bannerSize.height.dp
    val timeFmt = remember { android.text.format.DateFormat.getTimeFormat(context) }
    val endTime = if (running) timeFmt.format(java.util.Date(TimerService.endWallMs)) else null
    val activity = view.context as ComponentActivity
    var showPremiumDialog by remember { mutableStateOf(false) }

    fun saveLast(s: Int) {
        lastSec = s
        prefs.edit().putInt(KEY_LAST, s).apply()
    }

    fun startTimer(s: Int) {
        if (s <= 0) return
        seconds = s
        fallen = 0
        TimerService.start(context, s, 0)
        running = true
        saveLast(s)
        if (soundOn) feedback.click(1)
        if (vibeOn) feedback.tick(true)
    }

    DisposableEffect(wakeLock) {
        val window = activity.window
        if (wakeLock) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(running) {
        while (running) {
            seconds = TimerService.remaining()
            fallen = TimerService.fallen()
            if (seconds == 0) {
                running = false
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            } else delay(TimerService.msToNextTick())
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { prefs.edit().putInt(KEY_THEME, it).apply() }
    }
    val currentTheme = Themes[pagerState.currentPage]
    LaunchedEffect(currentTheme) {
        WindowCompat.getInsetsController(activity.window, view).isAppearanceLightStatusBars = currentTheme.bg.luminance() > 0.5f
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.drop(1).collect { if (vibeOn) feedback.tick(true) }
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
    if (!billing.premium) Box(
        Modifier.fillMaxWidth().background(currentTheme.bg).statusBarsPadding().height(slotH),
        contentAlignment = Alignment.Center,
    ) { BannerAd(bannerSize) }
    HorizontalPager(pagerState, Modifier.fillMaxWidth().weight(1f)) { page ->
        val theme = Themes[page]
        Box(
            Modifier.fillMaxSize().background(theme.bgBrush).drawBehind {
                if (theme.style == DialStyle.Garage) {
                    var y = 0f
                    var k = 0
                    while (y < size.height) {
                        drawLine(
                            (if (k % 3 == 0) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.07f)),
                            Offset(0f, y), Offset(size.width, y), 1f,
                        )
                        y += 3f; k++
                    }
                }
                if (theme.style == DialStyle.Cyber) {
                    val step = size.width / 14f
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(theme.accent.copy(alpha = 0.030f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                        gx += step
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(theme.accent.copy(alpha = 0.030f), Offset(0f, gy), Offset(size.width, gy), 1f)
                        gy += step
                    }
                }
            }.navigationBarsPadding()
        ) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (billing.premium) InfoBar(theme, slotH, endTime, lastSec, ::startTimer, Modifier.statusBarsPadding())
                Box(
                    Modifier.fillMaxWidth().padding(top = 8.dp).height(18.dp).pointerInput(Unit) {
                        if (BuildConfig.DEBUG) detectTapGestures(onLongPress = { billing.toggleDebugPremium() })
                    },
                ) {
                    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Themes.indices.forEach { i ->
                            Box(
                                Modifier.size(if (i == page) 10.dp else 8.dp).clip(CircleShape)
                                    .background(theme.text.copy(alpha = if (i == page) 1f else 0.3f)),
                            )
                        }
                    }
                    if (!billing.premium && (billing.price != null || BuildConfig.DEBUG)) Text(
                        billing.price?.let { stringResource(R.string.remove_ads_price, it) } ?: stringResource(R.string.remove_ads),
                        color = theme.text.copy(alpha = 0.6f), fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).clickable { showPremiumDialog = true },
                    )
                }

                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Dial(
                        theme = theme, seconds = seconds,
                        fallen = fallen, running = running,
                        modifier = Modifier.padding(24.dp).fillMaxWidth().aspectRatio(if (theme.style == DialStyle.Hourglass) 0.75f else 1f),
                        onDragStart = { running = false; TimerService.stop(context); true },
                        onChange = { new ->
                            val crossed = zoneOf(seconds) != zoneOf(new)
                            seconds = new
                            if (soundOn) feedback.click(zoneOf(new))
                            if (vibeOn) feedback.tick(crossed)
                        },
                        onDragEnd = { if (seconds > 0) { TimerService.start(context, seconds, fallen); running = true; saveLast(seconds) } },
                        onReset = { running = false; TimerService.stop(context); seconds = 0; fallen = 0 },
                    )
                    Text(
                        fmt(seconds), color = theme.text, fontSize = 64.sp,
                        fontWeight = theme.weight, fontFamily = theme.font, letterSpacing = theme.spacing,
                        style = TextStyle(shadow = theme.textShadow),
                    )
                }

                Row(
                    Modifier.padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    @Composable
                    fun RoundToggle(on: Boolean, label: String, onClick: () -> Unit) = Box(
                        Modifier.size(56.dp).clip(CircleShape)
                            .background(if (on) theme.accent else Color.Transparent)
                            .border(2.dp, theme.accent, CircleShape)
                            .clickable(onClick = onClick),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, fontSize = 24.sp, color = if (on) theme.bg else theme.accent) }
                    RoundToggle(soundOn, if (soundOn) "🔊" else "🔇") {
                        soundOn = !soundOn; prefs.edit().putBoolean(KEY_SOUND, soundOn).apply()
                    }
                    Box(
                        Modifier.height(56.dp).clip(RoundedCornerShape(28.dp))
                            .background(if (wakeLock) theme.accent else Color.Transparent)
                            .border(2.dp, theme.accent, RoundedCornerShape(28.dp))
                            .clickable { wakeLock = !wakeLock }
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(if (wakeLock) R.string.sleep_off else R.string.sleep_on),
                            color = if (wakeLock) theme.bg else theme.accent,
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    RoundToggle(vibeOn, if (vibeOn) "📳" else "📴") {
                        vibeOn = !vibeOn; prefs.edit().putBoolean(KEY_VIBE, vibeOn).apply()
                    }
                }
            }
        }
    }
    }
    if (showPremiumDialog) PremiumDialog(
        currentTheme, billing.price,
        onBuy = { billing.buy(activity); showPremiumDialog = false },
        onDismiss = { showPremiumDialog = false },
    )
    if (TimerService.ringing) {
    val flash by rememberInfiniteTransition().animateFloat(
        0f, 1f, infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    )
    Box(
        Modifier.fillMaxSize().background(Color(0xFFFF3D00).copy(alpha = 0.18f + 0.42f * flash)).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                TimerService.stop(context)
                waitForUpOrCancellation()?.consume()
            }
        },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            stringResource(R.string.touch_to_stop), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.padding(bottom = 120.dp),
            style = TextStyle(shadow = Shadow(Color.Black, Offset.Zero, 12f)),
        )
    }
    }
    }
}

@Composable
fun Dial(
    theme: TimerTheme,
    seconds: Int,
    fallen: Int,
    running: Boolean,
    modifier: Modifier = Modifier,
    onDragStart: () -> Boolean,
    onChange: (Int) -> Unit,
    onDragEnd: () -> Unit,
    onReset: () -> Unit,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val currentSeconds by rememberUpdatedState(seconds)
    val linear = theme.style == DialStyle.Hourglass || theme.style == DialStyle.Cyber
    Canvas(
        modifier.onSizeChanged { size = it }.pointerInput(theme.style) {
            detectTapGestures { p ->
                when (theme.style) {
                    DialStyle.Hourglass -> {
                        if (kotlin.math.abs(p.x - size.width / 2f) < size.width * 0.14f && p.y < size.height * 0.1f) onReset()
                    }
                    DialStyle.Cyber -> {
                        if (kotlin.math.abs(p.x - size.width / 2f) < size.width * 0.16f && p.y > size.height * 0.86f) onReset()
                    }
                    else -> {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        if ((p - c).getDistance() < size.width / 2f * 0.17f) onReset()
                    }
                }
            }
        }.pointerInput(theme.style) {
            var active = false
            var lastAngle = 0f
            var acc = 0f
            fun angleOf(p: Offset): Float {
                val c = Offset(size.width / 2f, size.height / 2f)
                val a = Math.toDegrees(atan2((p.x - c.x).toDouble(), (c.y - p.y).toDouble())).toFloat()
                return (a + 360f) % 360f
            }
            detectDragGestures(
                onDragStart = { p ->
                    active = onDragStart()
                    lastAngle = angleOf(p)
                    acc = secondsToAngle(currentSeconds.toFloat())
                },
                onDragEnd = { if (active) onDragEnd(); active = false },
                onDragCancel = { if (active) onDragEnd(); active = false },
            ) { change, drag ->
                if (!active) return@detectDragGestures
                val new: Int
                if (theme.style == DialStyle.Cyber) {
                    acc = (acc + drag.x / (size.width * 0.9f) * MAX_ANGLE).coerceIn(0f, MAX_ANGLE)
                    new = snapSeconds(angleToSeconds(acc))
                } else if (linear) {
                    acc = (acc - drag.y / (size.height * 0.7f) * MAX_ANGLE).coerceIn(0f, MAX_ANGLE)
                    new = snapSeconds(angleToSeconds(acc))
                } else {
                    val a = angleOf(change.position)
                    var d = a - lastAngle
                    if (d > 180f) d -= 360f
                    if (d < -180f) d += 360f
                    lastAngle = a
                    acc = (acc + d).coerceIn(0f, MAX_ANGLE)
                    new = snapSeconds(angleToSeconds(acc))
                }
                if (new != currentSeconds) onChange(new)
            }
        }
    ) {
        drawDial(theme, seconds, fallen = fallen, running = running)
    }
}
