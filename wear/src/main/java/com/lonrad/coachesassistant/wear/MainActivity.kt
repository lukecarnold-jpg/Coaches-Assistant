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
import androidx.core.content.ContextCompat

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
            val alert by SubAlertState.alert.collectAsState()
            SubAlertScreen(alert = alert, onSubNow = { request, onDone -> SubNow.send(this, request, onDone) })
        }
    }
}
