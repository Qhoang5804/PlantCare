package com.example.plantcare.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.plantcare.model.ConnectionStatus
import com.example.plantcare.model.SensorConnection
import com.example.plantcare.model.WaterLevel
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.PlantText

/**
 * The manual watering card: a Water now button that waters once with [waterLevel] through the valve, a status
 * line, and a Stop button while watering is in progress. Water now is disabled until the sensor is
 * connected, because the valve is controlled through the ESP32.
 */
@Composable
fun WateringControls(
    waterLevel: WaterLevel,
    connection: SensorConnection,
    onWaterNow: (WaterLevel) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val connected = connection.status == ConnectionStatus.Connected
    val watering = connection.wateringStatus?.startsWith("WATERING") == true

    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = CardWhite) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Manual watering", style = PlantText.CardName)
                Text(describeWateringStatus(connected, connection.wateringStatus), style = PlantText.CardLocation)
            }

            if (watering) {
                OutlinedPillButton("Stop", Icons.Outlined.Stop, onStop,)
            } else {
                FilledPillButton(
                    text = "Water now · ${waterLevel.label}",
                    icon = Icons.Outlined.WaterDrop,
                    onClick = { onWaterNow(waterLevel) },
                    enabled = connected,
                )
            }
        }
    }
}

/**
 * Turns the ESP32's short status code (for example "DONE" or "ERROR BUSY") into a sentence
 * for the user.
 */
private fun describeWateringStatus(connected: Boolean, raw: String?): String {
    if (!connected) return "Connect the sensor to water this plant."
    if (raw == null) return "Ready."

    val parts = raw.split(" ", limit = 2)
    val value = parts.getOrNull(1) ?: ""
    return when (parts[0]) {
        "WATERING" -> "Watering…"
        "DONE" -> "Done."
        "STOPPED" -> "Stopped."
        "ERROR" -> when (value) {
            "BUSY" -> "Already watering."
            "AMOUNT" -> "That water level is not allowed."
            "DAILY_LIMIT" -> "Daily water limit reached."
            "NOT_CONNECTED" -> "Not connected to the sensor."
            "NO_WATERING_SUPPORT" -> "This sensor's firmware has no watering control."
            "SEND_FAILED" -> "The command could not be sent. Try again."
            else -> "Something went wrong ($value)."
        }
        else -> raw
    }
}