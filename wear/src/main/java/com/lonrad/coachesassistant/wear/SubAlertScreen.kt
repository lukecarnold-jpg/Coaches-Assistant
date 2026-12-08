package com.lonrad.coachesassistant.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/**
 * The watch's one screen: the substitution the phone suggests, or that none is due, and how the
 * last Sub now went (see SubNowStatus).
 */
@Composable
fun SubAlertScreen(alert: WatchSubAlert?, status: SubNowStatus, onSubNow: (SubNowRequest) -> Unit) {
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
                    // A made sub clears the alert, so its outcome takes the alert's place.
                    val outcome = statusMessage(status)
                    Text(text = outcome ?: stringResource(R.string.no_sub_due), textAlign = TextAlign.Center)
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
                    val sending = status is SubNowStatus.Sending
                    Button(
                        onClick = { onSubNow(SubNowRequest(alert.gameId, alert.playerOnId, alert.playerOffId)) },
                        enabled = !sending,
                    ) {
                        Text(text = stringResource(if (sending) R.string.sub_sending else R.string.sub_now))
                    }
                    statusMessage(status)?.let { Text(text = it, textAlign = TextAlign.Center) }
                }
            }
        }
    }
}

/** What to say about the last Sub now, or null when there's nothing to say. */
@Composable
private fun statusMessage(status: SubNowStatus): String? = when (status) {
    SubNowStatus.Idle, is SubNowStatus.Sending -> null
    SubNowStatus.NotReachable -> stringResource(R.string.phone_not_reachable)
    is SubNowStatus.NoAnswer -> stringResource(R.string.phone_no_answer)
    SubNowStatus.Made -> stringResource(R.string.sub_made)
    SubNowStatus.NotMade -> stringResource(R.string.sub_not_made)
}

/** Minutes and seconds, as the phone shows playing time (00:00). */
fun formatMinutesSeconds(millis: Long): String {
    val totalSeconds = millis / 1000
    return String.format(java.util.Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}
