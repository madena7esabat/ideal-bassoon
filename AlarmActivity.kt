package com.example.qablalfajr

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*

class AlarmActivity : ComponentActivity() {
    private fun send(action: String) {
        startService(Intent(this, AlarmService::class.java).setAction(action))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().padding(32.dp),
                        Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
                        Alignment.CenterHorizontally
                    ) {
                        Text("قبل الفجر", fontSize = 40.sp)
                        Text("المنبه بيرن", fontSize = 22.sp)
                        Button({ send(AlarmService.STOP) }, Modifier.fillMaxWidth().height(80.dp)) {
                            Text("إيقاف", fontSize = 28.sp)
                        }
                        OutlinedButton({ send(AlarmService.SNOOZE) }, Modifier.fillMaxWidth().height(64.dp)) {
                            Text("غفوة ٥ دقايق", fontSize = 20.sp)
                        }
                    }
                }
            }
        }
    }
}
