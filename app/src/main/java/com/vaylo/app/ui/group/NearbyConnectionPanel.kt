package com.vaylo.app.ui.group

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vaylo.app.R
import com.vaylo.app.ui.PrimaryAction
import com.vaylo.app.ui.SecondaryAction
import com.vaylo.app.communication.NearbyState
import com.vaylo.app.communication.NearbyStatus
import com.vaylo.app.communication.WifiDirectSession

@Composable
internal fun NearbyConnectionPanel(state: NearbyState, session: WifiDirectSession) {
    val context = LocalContext.current.applicationContext
    val permission = Manifest.permission.NEARBY_WIFI_DEVICES
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) session.discover() else session.permissionDenied()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.nearby_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(state.status.message),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )

            if (!state.status.active) {
                PrimaryAction(onClick = {
                    if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
                        session.discover()
                    } else {
                        requestPermission.launch(permission)
                    }
                }) {
                    Text(stringResource(R.string.nearby_discover))
                }
            }

            if (state.status == NearbyStatus.Discovering) {
                state.peers.forEach { peer ->
                    val name = peer.name.ifBlank { stringResource(R.string.nearby_unknown_peer) }
                    SecondaryAction(
                        onClick = { session.connect(peer) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.nearby_connect, name))
                    }
                }
            }

            if (state.status == NearbyStatus.Connected) {
                MessageControls(state, session::send)
            }

            if (state.status.active && state.status != NearbyStatus.Closing) {
                SecondaryAction(onClick = session::stop) {
                    Text(stringResource(
                        if (state.status == NearbyStatus.Connected) R.string.nearby_disconnect
                        else R.string.nearby_cancel,
                    ))
                }
            }
        }
    }
}

@Composable
private fun MessageControls(state: NearbyState, send: (String) -> Unit) {
    val example = stringResource(R.string.nearby_example)
    var message by remember { mutableStateOf(example) }
    OutlinedTextField(
        value = message,
        onValueChange = { if (it.length <= 120) message = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.nearby_message_label)) },
        singleLine = true,
    )
    PrimaryAction(onClick = { send(message.trim()) }, enabled = message.isNotBlank() && !state.sending) {
        Text(stringResource(R.string.nearby_send))
    }
    if (state.sent) {
        Text(
            text = stringResource(R.string.nearby_sent),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall,
        )
    }
    state.received?.let { received ->
        Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(stringResource(R.string.nearby_received), style = MaterialTheme.typography.labelLarge)
            Text(received, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private val NearbyStatus.message: Int
    get() = when (this) {
        NearbyStatus.Idle -> R.string.nearby_idle
        NearbyStatus.Starting -> R.string.nearby_starting
        NearbyStatus.Discovering -> R.string.nearby_searching
        NearbyStatus.Pairing -> R.string.nearby_pairing
        NearbyStatus.Opening -> R.string.nearby_opening
        NearbyStatus.Connected -> R.string.nearby_connected
        NearbyStatus.Closing -> R.string.nearby_closing
        NearbyStatus.PermissionDenied -> R.string.nearby_permission_denied
        NearbyStatus.Unsupported -> R.string.nearby_unsupported
        NearbyStatus.WifiOff -> R.string.nearby_wifi_off
        NearbyStatus.LocationOff -> R.string.nearby_location_off
        NearbyStatus.ExistingGroup -> R.string.nearby_existing_group
        NearbyStatus.Busy -> R.string.nearby_busy
        NearbyStatus.DiscoveryFailed -> R.string.nearby_discovery_failed
        NearbyStatus.SearchFinished -> R.string.nearby_search_finished
        NearbyStatus.ConnectionFailed -> R.string.nearby_connection_failed
        NearbyStatus.Cancelled -> R.string.nearby_cancelled
        NearbyStatus.Disconnected -> R.string.nearby_disconnected
        NearbyStatus.LinkLost -> R.string.nearby_link_lost
    }
