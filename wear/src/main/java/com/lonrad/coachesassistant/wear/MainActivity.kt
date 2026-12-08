package com.lonrad.coachesassistant.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.core.content.ContextCompat
import com.lonrad.coachesassistant.data.WatchSubAlert
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SubAlertState.refresh(this)
        setContent {
            // Android 13 and later asks before an app may post notifications, which is how alerts reach the wrist.
            val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val published by SubAlertState.alert.collectAsState()
            // Hides the alert when it reaches its age limit, if the phone hasn't deleted it by then.
            val alert by produceState<WatchSubAlert?>(null, published) {
                value = published?.takeUnless { it.isExpired(System.currentTimeMillis()) }
                val showing = value ?: return@produceState
                delay(showing.expiresAtMillis - System.currentTimeMillis())
                value = null
            }
            SubAlertScreen(alert = alert, onSubNow = { request, onDone -> SubNow.send(this, request, onDone) })
        }
    }
}
