package com.nonlinear.timer

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val PREFS = "prefs"
const val KEY_SOUND = "sound"
const val KEY_VIBE = "vibe"
const val KEY_THEME = "theme"
const val KEY_LAST = "last"
const val KEY_PREMIUM = "premium"
const val KEY_DEBUG_PREMIUM = "debug_premium"

class TimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var tone: ToneGenerator? = null
    private var player: MediaPlayer? = null
    private var fired = false
    private var endWall = 0L

    companion object {
        const val ACTION_START = "com.nonlinear.timer.START"
        const val ACTION_FIRE = "com.nonlinear.timer.FIRE"
        const val EXTRA_END = "end"
        private const val CH_RUN = "timer_running"
        private const val CH_DONE = "timer_done_silent"
        private const val NOTIF_ID = 1
        var ringing by mutableStateOf(false)
        private const val ALARM_MS = 60_000L

        private var startElapsed = 0L
        private var startSeconds = 0
        private var fallenBase = 0
        var endWallMs = 0L
            private set

        private fun elapsedMs() = SystemClock.elapsedRealtime() - startElapsed

        fun remaining(): Int = (startSeconds - (elapsedMs() / 1000).toInt()).coerceAtLeast(0)

        fun fallen(): Int = fallenBase + startSeconds - remaining()

        fun msToNextTick(): Long = 1000L - elapsedMs() % 1000L

        fun start(ctx: Context, seconds: Int, fallen: Int) {
            startElapsed = SystemClock.elapsedRealtime()
            startSeconds = seconds
            fallenBase = fallen
            val end = System.currentTimeMillis() + seconds * 1000L
            endWallMs = end
            ctx.startForegroundService(
                Intent(ctx, TimerService::class.java).setAction(ACTION_START).putExtra(EXTRA_END, end)
            )
        }

        fun stop(ctx: Context) {
            startSeconds = 0
            ctx.stopService(Intent(ctx, TimerService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_RUN, "Timer", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(
            NotificationChannel(CH_DONE, "Timer finished", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null); enableVibration(false)
            }
        )
    }

    private fun firePending(): PendingIntent = PendingIntent.getForegroundService(
        this, 1, Intent(this, TimerService::class.java).setAction(ACTION_FIRE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun openPending(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun notification(done: Boolean): Notification {
        val b = Notification.Builder(this, if (done) CH_DONE else CH_RUN)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(R.string.app_name))
            .setContentIntent(openPending())
            .setOngoing(!done)
            .setAutoCancel(done)
        if (done) b.setContentText("00:00")
        else b.setUsesChronometer(true).setChronometerCountDown(true).setWhen(endWall).setContentText("")
        return b.build()
    }

    private fun goForeground(done: Boolean) {
        val n = notification(done)
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIF_ID, n)
    }

    private fun holdWakeLock(ms: Long) {
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mindialtimer:timer")
            .also { it.acquire(ms) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                endWall = intent.getLongExtra(EXTRA_END, System.currentTimeMillis())
                fired = false
                goForeground(false)
                val ms = (endWall - System.currentTimeMillis()).coerceAtLeast(0L)
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ fire() }, ms)
                val scheduled = runCatching {
                    getSystemService(AlarmManager::class.java)
                        .setAlarmClock(AlarmManager.AlarmClockInfo(endWall, openPending()), firePending())
                }.isSuccess
                if (!scheduled) holdWakeLock(ms + ALARM_MS + 10_000L)
            }
            ACTION_FIRE -> {
                goForeground(true)
                fire()
            }
        }
        return START_NOT_STICKY
    }

    private fun fire() {
        if (fired) return
        fired = true
        ringing = true
        holdWakeLock(ALARM_MS + 10_000L)
        handler.removeCallbacksAndMessages(null)
        getSystemService(AlarmManager::class.java).cancel(firePending())
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(true))
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SOUND, true) && !startRingtone()) startFallbackBeep()
        if (prefs.getBoolean(KEY_VIBE, true)) getSystemService(Vibrator::class.java).vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 500, 300, 500, 300, 500, 1000), 0),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
        )
        handler.postDelayed({ ringing = false; stopForeground(STOP_FOREGROUND_DETACH); stopSelf() }, ALARM_MS)
    }

    private fun startRingtone(): Boolean = runCatching {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            )
            setDataSource(this@TimerService, uri)
            isLooping = true
            prepare()
            start()
        }
        true
    }.getOrDefault(false)

    private fun startFallbackBeep() {
        val t = ToneGenerator(AudioManager.STREAM_ALARM, 100).also { tone = it }
        val ringEnd = SystemClock.elapsedRealtime() + ALARM_MS
        val beep = object : Runnable {
            override fun run() {
                if (SystemClock.elapsedRealtime() >= ringEnd) return
                t.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 1500)
                handler.postDelayed(this, 2000)
            }
        }
        beep.run()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        startSeconds = 0
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        if (ringing) getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
        ringing = false
        handler.removeCallbacksAndMessages(null)
        getSystemService(AlarmManager::class.java).cancel(firePending())
        wakeLock?.takeIf { it.isHeld }?.release()
        tone?.release()
        player?.runCatching { stop(); release() }
        getSystemService(Vibrator::class.java).cancel()
        super.onDestroy()
    }
}
