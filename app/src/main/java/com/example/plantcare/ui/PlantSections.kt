package com.example.plantcare.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.model.WaterLevel
import com.example.plantcare.ui.theme.Border
import com.example.plantcare.ui.theme.OutlineButtonText
import com.example.plantcare.ui.theme.Primary
import com.example.plantcare.ui.theme.BlueBg
import com.example.plantcare.ui.theme.BlueFg
import com.example.plantcare.ui.theme.BorderSoft
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.SavedDot

/**
 * The row of four tiles: this plant's water level plus the shared sensor readings (moisture,
 * temperature, light).
 */
@Composable
fun ReadingsRow(waterLevel: WaterLevel, readings: SensorReadings, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ReadingTile("Water level", waterLevel.label, Modifier.weight(1f))
        ReadingTile("Soil moisture", readings.moistureText, Modifier.weight(1f))
        ReadingTile("Temperature", readings.temperatureText, Modifier.weight(1f))
        ReadingTile("Light intensity", readings.lightText, Modifier.weight(1f))
    }
}

/** One white tile with a small label above a large value. */
@Composable
private fun ReadingTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = CardWhite) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = PlantText.ReadingLabel, maxLines = 1)
            Text(value, style = PlantText.ReadingValue, maxLines = 1)
        }
    }
}

/**
 * The card for choosing how much water a plant gets each time: three buttons, Low, Medium and
 * Heavy. Each level is a set valve open time, which is configured on the sensor itself. Shared by
 * the detail pane and the Add plant form.
 * @param level the selected level
 * @param onLevelChange called when the user taps a level
 * @param note the small line at the bottom, for example how the value gets saved
 */
@Composable
fun WaterPreferenceCard(
    level: WaterLevel,
    onLevelChange: (WaterLevel) -> Unit,
    note: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.padding(28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(BlueBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = BlueFg, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Water level", style = PlantText.PreferenceTitle)
                    Spacer(Modifier.height(4.dp))
                    Text("Choose how much water to give this plant each time.", style = PlantText.PreferenceDesc)
                }
                Text(level.label, style = PlantText.PreferenceValue)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WaterLevel.entries.forEach { option ->
                    LevelButton(
                        level = option,
                        selected = option == level,
                        onClick = { onLevelChange(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                "Each level opens the valve for a set time. The times are set on the sensor.",
                style = PlantText.RangeLabel,
                modifier = Modifier.padding(top = 10.dp),
            )

            HorizontalDivider(modifier = Modifier.padding(top = 24.dp), color = BorderSoft)
            Row(
                modifier = Modifier.padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(SavedDot))
                Text(note, style = PlantText.Note)
            }
        }
    }
}

/**
 * One of the three level buttons. The selected one is filled green with white text, the others are
 * white with a light border.
 */
@Composable
private fun LevelButton(level: WaterLevel, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier.clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = if (selected) Primary else CardWhite,
        border = BorderStroke(1.dp, if (selected) Primary else Border),
    ) {
        Box(modifier = Modifier.padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            Text(level.label, style = PlantText.Button, color = if (selected) Color.White else OutlineButtonText)
        }
    }
}