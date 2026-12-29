package com.example.qablalfajr

import android.app.*
import android.content.*
import android.os.Build
import java.time.*

data class Settings(val minutes: Int = 20, val prayer: Int = 0, val before: Boolean = true)

object Store {
    // تخزين متاح حتى قبل فتح قفل التليفون بعد إعادة التشغيل
    private fun prefs(c: Context) =
        c.createDeviceProtectedStorageContext().getSharedPreferences("s", Context.MODE_PRIVATE)

    fun load(c: Context) = prefs(c).run {
        Settings(getInt("minutes", 20), getInt("prayer", 0), getBoolean("before", true))
    }

    fun save(c: Context, s: Settings) = prefs(c).edit()
        .putInt("minutes", s.minutes).putInt("prayer", s.prayer)
        .putBoolean("before", s.before).apply()
}

object Scheduler {
    private const val DAILY = 1
    private const val SNOOZE = 2

    fun nextAlarm(s: Settings, after: Instant = Instant.now()): Instant {
        val today = LocalDate.now(PrayerTimes.zone)
        val offset = (if (s.before) -s.minutes else s.minutes) * 60L
        return (-1L..2L).map { PrayerTimes.forDate(today.plusDays(it))[s.prayer].plusSeconds(offset) }
            .first { it > after }
    }

    fun canExact(c: Context) = Build.VERSION.SDK_INT < 31 ||
        c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun set(c: Context, at: Long, code: Int) {
        val manager = c.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            c, code, Intent(c, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canExact(c)) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) // ممكن يتأخر
    }

    fun schedule(c: Context, after: Instant = Instant.now()) =
        set(c, nextAlarm(Store.load(c), after).toEpochMilli(), DAILY)

    fun snooze(c: Context) = set(c, System.currentTimeMillis() + 5 * 60_000, SNOOZE)

    fun test(c: Context) = set(c, System.currentTimeMillis() + 60_000, SNOOZE)
}
