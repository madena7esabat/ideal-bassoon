package com.example.qablalfajr

import java.time.*
import kotlin.math.*

/** حساب فلكي بطريقة الهيئة المصرية العامة للمساحة، من غير إنترنت */
object PrayerTimes {
    val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    val zone: ZoneId = ZoneId.of("Africa/Cairo") // بيراعي التوقيت الصيفي

    private const val LAT = 31.2001 // الإسكندرية
    private const val LON = 29.9187

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)

    /** المواقيت الخمسة ليوم معين بالترتيب */
    fun forDate(date: LocalDate): List<Instant> {
        val d = date.toEpochDay() + 2440587.5 - 2451545.0 + 0.5 - LON / 360
        val g = rad((357.529 + 0.98560028 * d).mod(360.0))
        val q = (280.459 + 0.98564736 * d).mod(360.0)
        val l = rad(q + 1.915 * sin(g) + 0.020 * sin(2 * g))
        val e = rad(23.439 - 0.00000036 * d)
        val ra = deg(atan2(cos(e) * sin(l), cos(l))).mod(360.0)
        val decl = asin(sin(e) * sin(l))
        val eqTime = ((q - ra + 180).mod(360.0) - 180) / 15 // بالساعات
        val noon = 12 - LON / 15 - eqTime // UTC

        // الساعات بين الظهر ووصول الشمس لارتفاع معين
        fun hours(altitude: Double): Double {
            val c = (sin(rad(altitude)) - sin(rad(LAT)) * sin(decl)) / (cos(rad(LAT)) * cos(decl))
            return deg(acos(c)) / 15
        }
        val asrAltitude = deg(atan(1 / (1 + tan(abs(rad(LAT) - decl)))))

        return listOf(
            noon - hours(-19.5),
            noon,
            noon + hours(asrAltitude),
            noon + hours(-0.833),
            noon + hours(-17.5)
        ).map { h ->
            val minutes = (h * 60).roundToLong()
            date.atStartOfDay(ZoneOffset.UTC).plusMinutes(minutes).toInstant()
        }
    }
}
