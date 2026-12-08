package com.example.plantcare.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.plantcare.data.BleSensorClient
import com.example.plantcare.model.ConnectionStatus
import com.example.plantcare.model.SensorConnection
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.Danger
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.PrimaryDark
import com.example.plantcare.ui.theme.StatusOk
import com.example.plantcare.ui.theme.StatusWarn
import com.example.plantcare.ui.theme.TextMuted
import com.example.plantcare.ui.theme.TipIconBg

/**
 * A card showing the Bluetooth link to the ESP32: a coloured status dot, a status line, when the
 * last reading arrived (with the raw message, for debugging) and a Connect or Stop button. The
 * sensor sleeps for hours between readings, so after Connect the card shows "waiting" until the
 * sensor wakes up. Tapping Connect asks for the Bluetooth permissions first if they have not been
 * granted, and only then calls [onConnect].
 */
@Composable
fun SensorStatusCard(
    connection: SensorConnection,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionDenied = !results.values.all { it }
        if (!permissionDenied) onConnect()
    }

    val status = connection.status
    val statusText = when (status) {
        ConnectionStatus.Disconnected ->
            if (permissionDenied) "Bluetooth permission is needed to find the sensor."
            else connection.error ?: "Not connected"
        ConnectionStatus.Scanning -> "Waiting for the sensor to wake up…"
        ConnectionStatus.Connecting -> "Connecting…"
        ConnectionStatus.Connected -> "Connected, receiving the reading…"
    }
    val dotColor = when (status) {
        ConnectionStatus.Connected -> StatusOk
        ConnectionStatus.Disconnected -> if (connection.error != null || permissionDenied) Danger else TextMuted
        else -> StatusWarn
    }

    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = CardWhite) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(TipIconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Bluetooth, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(22.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("ESP32 sensor", style = PlantText.CardName)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                    Text(statusText, style = PlantText.CardLocation)
                }
                connection.lastSyncMillis?.let { time ->
                    val clock = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(time))
                    Text("Last sync: $clock  (${connection.lastMessage})", style = PlantText.StatValue)
                }
            }

            if (status == ConnectionStatus.Disconnected) {
                FilledPillButton(
                    text = "Connect",
                    icon = Icons.Outlined.Bluetooth,
                    onClick = {
                        permissionDenied = false
                        if (BleSensorClient.hasPermissions(context)) {
                            onConnect()
                        } else {
                            permissionLauncher.launch(BleSensorClient.requiredPermissions())
                        }
                    },
                )
            } else {
                OutlinedPillButton(
                    text = "Stop",
                    icon = Icons.Outlined.Close,
                    onClick = onDisconnect,
                )
            }
        }
    }
}