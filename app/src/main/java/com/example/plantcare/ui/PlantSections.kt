package com.example.plantcare.ui

import androidx.compose.foundation.background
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.ui.theme.BlueBg
import com.example.plantcare.ui.theme.BlueFg
import com.example.plantcare.ui.theme.BorderSoft
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.SavedDot
import com.example.plantcare.ui.theme.SliderGreen
import com.example.plantcare.ui.theme.SliderTrack
import kotlin.math.roundToInt

private const val MIN_WATER = 50
private const val MAX_WATER = 1000
private const val WATER_STEP = 25

/**
 * The row of four tiles: this plant's water amount plus the shared sensor readings (moisture,
 * temperature, light).
 */
@Composable
fun ReadingsRow(waterMl: Int, readings: SensorReadings, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ReadingTile("Water amount", "$waterMl ml", Modifier.weight(1f))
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
 * The card with the preferred-water slider (50 to 1,000 ml in steps of 25), shared by the detail
 * pane and the Add plant form.
 * @param onWaterChange called continuously while the slider moves
 * @param onWaterChangeFinished called once when the user lets go
 * @param note the small line at the bottom, for example how the value gets saved
 */
@Composable
fun WaterPreferenceCard(
    waterMl: Int,
    onWaterChange: (Int) -> Unit,
    note: String,
    modifier: Modifier = Modifier,
    onWaterChangeFinished: () -> Unit = {},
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
                    Text("Preferred water amount", style = PlantText.PreferenceTitle)
                    Spacer(Modifier.height(4.dp))
                    Text("Choose how much water to give this plant each time.", style = PlantText.PreferenceDesc)
                }
                Text("$waterMl ml", style = PlantText.PreferenceValue)
            }

            Slider(
                value = waterMl.toFloat(),
                onValueChange = { onWaterChange(it.roundToInt()) },
                onValueChangeFinished = onWaterChangeFinished,
                valueRange = MIN_WATER.toFloat()..MAX_WATER.toFloat(),
                steps = (MAX_WATER - MIN_WATER) / WATER_STEP - 1,
                colors = SliderDefaults.colors(
                    thumbColor = SliderGreen,
                    activeTrackColor = SliderGreen,
                    inactiveTrackColor = SliderTrack,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$MIN_WATER ml", style = PlantText.RangeLabel)
                Text("1,000 ml", style = PlantText.RangeLabel)
            }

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