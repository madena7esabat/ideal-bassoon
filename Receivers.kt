package com.example.qablalfajr

import android.content.*
import java.time.Instant

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        Scheduler.schedule(c, Instant.now().plusSeconds(60)) // منبه بكرة
        c.startForegroundService(Intent(c, AlarmService::class.java))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        Scheduler.schedule(c)
    }
}
