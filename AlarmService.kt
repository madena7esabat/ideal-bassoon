package com.example.qablalfajr

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.*
import android.os.*
import android.provider.Settings as SystemSettings

class AlarmService : Service() {
    companion object {
        const val STOP = "stop"
        const val SNOOZE = "snooze"
    }

    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            STOP -> stopSelf()
            SNOOZE -> { Scheduler.snooze(this); stopSelf() }
            else -> ring()
        }
        return START_NOT_STICKY
    }

    private fun action(name: String, code: Int) = PendingIntent.getService(
        this, code, Intent(this, AlarmService::class.java).setAction(name),
        PendingIntent.FLAG_IMMUTABLE
    )

    private fun ring() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("alarm", "المنبه", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) }
        )
        val screen = PendingIntent.getActivity(
            this, 0, Intent(this, AlarmActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, "alarm")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("قبل الفجر")
            .setContentText("المنبه بيرن")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(Notification.Action.Builder(null, "إيقاف", action(STOP, 1)).build())
            .addAction(Notification.Action.Builder(null, "غفوة ٥ دقايق", action(SNOOZE, 2)).build())
            .build()
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(1, notification)

        player?.release()
        player = runCatching {
            MediaPlayer().apply {
                // USAGE_ALARM: بيرن حتى لو التليفون على الصامت
                setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                )
                setWakeMode(this@AlarmService, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(this@AlarmService, SystemSettings.System.DEFAULT_ALARM_ALERT_URI)
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull()

        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java).vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 800, 800), 0),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        )
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stopSelf() }, 10 * 60_000L) // يقف لوحده بعد ١٠ دقايق
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        getSystemService(Vibrator::class.java).cancel()
    }
}
