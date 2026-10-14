package com.lonrad.coachesassistant.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchSubAlert

/** The watch's one screen: the substitution the phone suggests, or that none is due. */
@Composable
fun SubAlertScreen(alert: WatchSubAlert?, onSubNow: (SubNowRequest, (Boolean) -> Unit) -> Unit) {
    var notReachable by remember { mutableStateOf(false) }
    AppScaffold {
        ScreenScaffold { contentPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (alert == null) {
                    Text(text = stringResource(R.string.no_sub_due), textAlign = TextAlign.Center)
                } else {
                    Text(
                        text = stringResource(R.string.sub_title),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(
                            R.string.sub_off_line,
                            alert.playerOffName,
                            formatMinutesSeconds(alert.offAheadMillis),
                        ),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(
                            R.string.sub_on_line,
                            alert.playerOnName,
                            formatMinutesSeconds(alert.onBehindMillis),
                        ),
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = {
                        onSubNow(SubNowRequest(alert.gameId, alert.playerOnId, alert.playerOffId)) { sent ->
                            notReachable = !sent
                        }
                    }) {
                        Text(text = stringResource(R.string.sub_now))
                    }
                    if (notReachable) {
                        Text(text = stringResource(R.string.phone_not_reachable), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Minutes and seconds, as the phone shows playing time (00:00). */
fun formatMinutesSeconds(millis: Long): String {
    val totalSeconds = millis / 1000
    return String.format(java.util.Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}
