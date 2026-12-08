package com.lonrad.coachesassistant.wear

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchSubAlert
import com.lonrad.coachesassistant.data.formatDuration

/**
 * The watch's one screen: the substitution the phone suggests, or that none is due, and how the
 * last Sub now went (see SubNowStatus). The alert scrolls, since long names and a status message
 * don't fit a small round screen, with Sub now as the edge button along the bottom.
 */
@Composable
fun SubAlertScreen(alert: WatchSubAlert?, status: SubNowStatus, onSubNow: (SubNowRequest) -> Unit) {
    AppScaffold {
        if (alert == null) {
            ScreenScaffold { contentPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // A made sub clears the alert, so its outcome takes the alert's place.
                    Text(
                        text = stringResource(statusMessage(status) ?: R.string.no_sub_due),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            AlertList(alert, status, onSubNow)
        }
    }
}

@Composable
private fun AlertList(alert: WatchSubAlert, status: SubNowStatus, onSubNow: (SubNowRequest) -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val sending = status is SubNowStatus.Sending
    val message = statusMessage(status)
    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = { onSubNow(SubNowRequest(alert.gameId, alert.playerOnId, alert.playerOffId)) },
                enabled = !sending,
            ) {
                Text(text = stringResource(if (sending) R.string.sub_sending else R.string.sub_now))
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = stringResource(R.string.sub_title))
                }
            }
            item {
                AlertLine(
                    stringResource(R.string.sub_off_line, alert.playerOffName, formatDuration(alert.offAheadMillis)),
                    transformationSpec,
                )
            }
            item {
                AlertLine(
                    stringResource(R.string.sub_on_line, alert.playerOnName, formatDuration(alert.onBehindMillis)),
                    transformationSpec,
                )
            }
            if (message != null) {
                item { AlertLine(stringResource(message), transformationSpec) }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.AlertLine(text: String, transformationSpec: TransformationSpec) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** What to say about the last Sub now, or null when there's nothing to say. */
@StringRes
private fun statusMessage(status: SubNowStatus): Int? = when (status) {
    SubNowStatus.Idle, is SubNowStatus.Sending -> null
    SubNowStatus.NotReachable -> R.string.phone_not_reachable
    is SubNowStatus.NoAnswer -> R.string.phone_no_answer
    SubNowStatus.Made -> R.string.sub_made
    SubNowStatus.NotMade -> R.string.sub_not_made
}

private val previewAlert = WatchSubAlert(
    gameId = 1L,
    playerOffId = 4L,
    playerOnId = 7L,
    playerOffName = "#14 Alexandra Montgomery-Smith",
    playerOnName = "#7 Christopher Fitzgerald",
    offAheadMillis = 150_000L,
    onBehindMillis = 130_000L,
    publishedAtMillis = 0L,
)

// The smallest round watch with long names and a status message: the case that needs scrolling.
@Preview(device = "id:wearos_small_round", showSystemUi = true, name = "Small round, not made")
@Composable
private fun SubAlertScreenSmallPreview() {
    SubAlertScreen(previewAlert, SubNowStatus.NotMade, onSubNow = {})
}

// French has the longest wording ("C’est le moment de faire un changement").
@Preview(device = "id:wearos_small_round", showSystemUi = true, locale = "fr", name = "Small round, French")
@Composable
private fun SubAlertScreenFrenchPreview() {
    SubAlertScreen(previewAlert, SubNowStatus.NotMade, onSubNow = {})
}

@Preview(device = "id:wearos_large_round", showSystemUi = true, name = "Large round, sending")
@Composable
private fun SubAlertScreenSendingPreview() {
    SubAlertScreen(previewAlert, SubNowStatus.Sending(SubNowRequest(1L, 7L, 4L)), onSubNow = {})
}

@Preview(device = "id:wearos_small_round", showSystemUi = true, name = "No sub due")
@Composable
private fun SubAlertScreenEmptyPreview() {
    SubAlertScreen(alert = null, SubNowStatus.Idle, onSubNow = {})
}
