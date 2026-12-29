package com.example.qablalfajr

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.*
import android.provider.Settings as SystemSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(darkColorScheme()) { Surface(Modifier.fillMaxSize()) { Home() } }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Scheduler.schedule(this)
    }
}

private val clock = DateTimeFormatter.ofPattern("EEEE h:mm a", Locale("ar", "EG"))
private fun show(t: Instant) = clock.format(t.atZone(PrayerTimes.zone))
private fun left(now: Instant, t: Instant): String {
    val s = Duration.between(now, t).seconds
    return "باقي %d:%02d:%02d".format(Locale("ar", "EG"), s / 3600, s / 60 % 60, s % 60)
}

@SuppressLint("BatteryLife")
@Composable
fun Home() {
    val c = LocalContext.current
    var s by remember { mutableStateOf(Store.load(c)) }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { now = Instant.now(); delay(1000) } }

    fun update(new: Settings) {
        s = new
        Store.save(c, new)
        Scheduler.schedule(c)
    }

    val today = now.atZone(PrayerTimes.zone).toLocalDate()
    val fajr = PrayerTimes.forDate(today)[0]
    val nextFajr = if (fajr > now) fajr else PrayerTimes.forDate(today.plusDays(1))[0]
    val alarm = Scheduler.nextAlarm(s, now)

    val askNotifications =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun open(action: String) = c.startActivity(Intent(action, Uri.parse("package:${c.packageName}")))

    val nm = c.getSystemService(NotificationManager::class.java)
    val notificationsOk = nm.areNotificationsEnabled()
    val exactOk = Scheduler.canExact(c)
    val batteryOk = c.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(c.packageName)
    val fullScreenOk = Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent()

    Column(
        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        Arrangement.spacedBy(12.dp)
    ) {
        Text("قبل الفجر · الإسكندرية", style = MaterialTheme.typography.headlineMedium)

        Info("فجر النهاردة", show(fajr),
            if (fajr > now) left(now, fajr) else "فجر بكرة ${left(now, nextFajr)}")
        Info("المنبه الجاي", show(alarm), left(now, alarm))

        Text("عدد الدقايق: ${s.minutes}")
        Slider(
            value = s.minutes.toFloat(),
            onValueChange = { s = s.copy(minutes = it.toInt()) },
            onValueChangeFinished = { update(s) },
            valueRange = 5f..120f
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            FilterChip(s.before, { update(s.copy(before = true)) }, { Text("قبل") })
            FilterChip(!s.before, { update(s.copy(before = false)) }, { Text("بعد") })
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            PrayerTimes.names.forEachIndexed { i, name ->
                FilterChip(s.prayer == i, { update(s.copy(prayer = i)) }, { Text(name) })
            }
        }

        if (!notificationsOk) Permission("الإشعارات", "عشان المنبه يظهر ومعاه زرار الإيقاف.") {
            if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            else open(SystemSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }
        if (!exactOk) Permission("المنبهات الدقيقة", "من غيرها أندرويد ممكن يأخر المنبه.") {
            if (Build.VERSION.SDK_INT >= 31) open(SystemSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        }
        if (!batteryOk) Permission("تجاهل تحسين البطارية", "عشان النظام ما يقفلش التطبيق وإنت نايم.") {
            open(SystemSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        }
        if (!fullScreenOk) Permission("الشاشة الكاملة", "عشان شاشة المنبه تفتح فوق شاشة القفل.") {
            if (Build.VERSION.SDK_INT >= 34) open(SystemSettings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
        }

        OutlinedButton({ Scheduler.test(c) }) { Text("جرّب المنبه بعد دقيقة") }
    }
}

@Composable
private fun Info(title: String, time: String, rest: String) =
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title)
            Text(time, style = MaterialTheme.typography.headlineSmall)
            Text(rest)
        }
    }

@Composable
private fun Permission(title: String, why: String, onClick: () -> Unit) =
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(why)
            Button(onClick) { Text("اسمح") }
        }
    }
