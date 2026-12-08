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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.plantcare.data.SensorRepository
import com.example.plantcare.data.SensorSettings
import com.example.plantcare.model.WaterLevel
import com.example.plantcare.ui.theme.BlueBg
import com.example.plantcare.ui.theme.BlueFg
import com.example.plantcare.ui.theme.BorderSoft
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.SavedDot
import com.example.plantcare.ui.theme.SliderGreen
import com.example.plantcare.ui.theme.SliderTrack
import com.example.plantcare.ui.theme.StatusWarn
import kotlin.math.roundToInt

private const val TARGET_STEP = 5

/**
 * The card for the soil moisture the plant should be kept at. The sensor waters when the soil reads
 * drier than this. Because there is one sensor and one valve, the target is shared by all plant
 * profiles. The slider position moves smoothly while dragging and is saved and queued for the sensor
 * only when the user lets go. The note at the bottom says whether the sensor already holds this
 * value or is still waiting to receive it at its next wake-up.
 * It also holds the switch that connects this plant to the valve: the plant that is switched on gets
 * watered with its own water level ([waterLevel]) each time the soil is below the target.
 * @param targetPercent the saved target on the 0-100% scale
 * @param synced true once the sensor has confirmed it holds the current target and water level
 * @param onTargetChange called with the final value when the user lets go of the slider
 * @param isValvePlant true if the valve waters this plant
 * @param waterLevel this plant's water level, which the sensor uses if [isValvePlant]
 * @param onValvePlantChange called with true when the user connects this plant to the valve, false when they disconnect it
 */
@Composable
fun MoistureTargetCard(
    targetPercent: Int,
    synced: Boolean,
    onTargetChange: (Int) -> Unit,
    isValvePlant: Boolean,
    waterLevel: WaterLevel,
    onValvePlantChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Local position keeps dragging smooth; it is saved only when the drag ends
    var target by remember(targetPercent) { mutableIntStateOf(targetPercent) }
    val min = SensorSettings.MIN_TARGET_PERCENT
    val max = SensorSettings.MAX_TARGET_PERCENT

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
                    Text("Soil moisture target", style = PlantText.PreferenceTitle)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "The sensor waters when the soil gets drier than this. Shared by all plants, because there is one sensor.",
                        style = PlantText.PreferenceDesc,
                    )
                }
                Text("$target%", style = PlantText.PreferenceValue)
            }

            Slider(
                value = target.toFloat(),
                onValueChange = { target = ((it / TARGET_STEP).roundToInt() * TARGET_STEP).coerceIn(min, max) },
                onValueChangeFinished = { onTargetChange(target) },
                valueRange = min.toFloat()..max.toFloat(),
                steps = (max - min) / TARGET_STEP - 1,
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
                Text("Drier ($min%)", style = PlantText.RangeLabel)
                Text("Wetter ($max%)", style = PlantText.RangeLabel)
            }

            HorizontalDivider(modifier = Modifier.padding(top = 24.dp), color = BorderSoft)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("The valve waters this plant", style = PlantText.CardName)
                    Text(
                        if (isValvePlant) "Each time the soil is below the target, it waters with the ${waterLevel.label.lowercase()} level."
                        else "Switch on to let the sensor water this plant automatically with its water level.",
                        style = PlantText.CardLocation,
                    )
                }
                Switch(
                    checked = isValvePlant,
                    onCheckedChange = onValvePlantChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = SliderGreen),
                )
            }

            HorizontalDivider(modifier = Modifier.padding(top = 18.dp), color = BorderSoft)
            Row(
                modifier = Modifier.padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (synced) SavedDot else StatusWarn))
                Text(
                    if (synced) {
                        "Saved on the sensor (target reading ${SensorRepository.percentToRaw(targetPercent)})"
                    } else {
                        "Waiting to send. The sensor picks it up at its next wake-up, which can take a few hours."
                    },
                    style = PlantText.Note,
                )
            }
        }
    }
}