package com.example.plantcare.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.plantcare.model.Plant
import com.example.plantcare.model.SensorConnection
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.ui.theme.BorderSelected
import com.example.plantcare.ui.theme.BorderSoft
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.LeafBg
import com.example.plantcare.ui.theme.LeafFg
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.PrimaryDark
import com.example.plantcare.ui.theme.StatusOk
import com.example.plantcare.ui.theme.StatusWarn
import com.example.plantcare.ui.theme.TipBg
import com.example.plantcare.ui.theme.TipBorder
import com.example.plantcare.ui.theme.TipIconBg
import com.example.plantcare.ui.theme.WarmBg
import com.example.plantcare.ui.theme.WarmFg

/**
 * The left pane: greeting header, sensor status card, the Your plants heading with the AI plant ID
 * and Add plant buttons, the optional AI tip, and one card per plant. Scrolls when there are many
 * plants.
 * @param selectedPlantId the plant to highlight, or null to highlight none (used while the Add plant
 *    form is open)
 * @param onPlantClick called with the plant's id when a card is tapped
 * @param valvePlantId the plant the valve waters (the one whose Select button is greyed out), or null
 * @param onUseForWatering called with the plant's id when its Select button is tapped
 * @param onAddPlant called when the Add plant button is tapped
 */
@Composable
fun PlantListPane(
    plants: List<Plant>,
    readings: SensorReadings,
    sensorConnection: SensorConnection,
    onConnectSensor: () -> Unit,
    onDisconnectSensor: () -> Unit,
    selectedPlantId: Int?,
    showIdentifierTip: Boolean,
    onPlantClick: (Int) -> Unit,
    valvePlantId: Int?,
    onUseForWatering: (Int) -> Unit,
    onToggleIdentifierTip: () -> Unit,
    onAddPlant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Header() }

        item {
            SensorStatusCard(
                connection = sensorConnection,
                onConnect = onConnectSensor,
                onDisconnect = onDisconnectSensor,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Your plants", style = PlantText.SectionTitle)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedPillButton("AI plant ID", Icons.Outlined.AutoAwesome, onToggleIdentifierTip)
                    FilledPillButton("Add plant", Icons.Outlined.Add, onAddPlant)
                }
            }
        }

        if (showIdentifierTip) {
            item { IdentifierTip() }
        }

        items(plants, key = { it.id }) { plant ->
            PlantCard(
                plant = plant,
                readings = readings,
                selected = plant.id == selectedPlantId,
                usedForWatering = plant.id == valvePlantId,
                onUseForWatering = { onUseForWatering(plant.id) },
                onClick = { onPlantClick(plant.id) },
            )
        }
    }
}

/**
 * The greeting block at the top: small caption, 'Good morning, Jamie' and a subtitle. The name is
 * hardcoded for now.
 */
@Composable
private fun Header() {
    Column(modifier = Modifier.padding(bottom = 22.dp)) {
        Text("MY GARDEN", style = PlantText.Eyebrow)
        Spacer(Modifier.height(8.dp))
        Text("Good morning, Jamie", style = PlantText.PageTitle)
        Spacer(Modifier.height(5.dp))
        Text("Your plants are looking healthy today.", style = PlantText.Subtitle)
    }
}

/**
 * The tip that appears under the heading when AI plant ID is tapped. Informational only for now.
 */
@Composable
private fun IdentifierTip() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(TipBg)
            .border(1.dp, TipBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(TipIconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(22.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Not sure what plant you have?", style = PlantText.TipTitle)
            Text("Use AI plant ID to scan a leaf and identify the plant.", style = PlantText.TipBody)
        }
    }
}

/**
 * One tappable row for a plant: photo or leaf icon, name and location, three stats and a status dot
 * (green, or orange when the plant needs attention). When [selected] is true it gets a highlight
 * border and shadow. Under the name is the Select button: tapping it makes the valve use
 * this plant's water level. It is greyed out and reads Selected while [usedForWatering] is true.
 */
@Composable
private fun PlantCard(
    plant: Plant,
    readings: SensorReadings,
    selected: Boolean,
    usedForWatering: Boolean,
    onUseForWatering: () -> Unit,
    onClick: () -> Unit,
) {
    val warm = plant.needsAttention
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, if (selected) BorderSelected else Color.Transparent),
        shadowElevation = if (selected) 3.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            PlantThumbnail(
                photo = plant.photo,
                size = 52.dp,
                cornerRadius = 13.dp,
                background = if (warm) WarmBg else LeafBg,
                foreground = if (warm) WarmFg else LeafFg,
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(plant.name, style = PlantText.CardName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(plant.location, style = PlantText.CardLocation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                if (usedForWatering) {
                    FilledPillButton("Selected", Icons.Outlined.Check, onClick = {}, enabled = false)
                } else {
                    OutlinedPillButton("Select", Icons.Outlined.WaterDrop, onUseForWatering)
                }
            }

            // Stats, separated from the name by a thin left border
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                VerticalDivider(color = BorderSoft)
                Spacer(Modifier.width(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("Water level", plant.waterLevel.label)
                    Stat("Temperature", readings.temperatureText)
                    Stat("Light", readings.lightText)
                }
            }

            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (warm) StatusWarn else StatusOk)
            )
        }
    }
}

/** A small label-over-value pair, used for the stats on a plant card. */
@Composable
private fun Stat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = PlantText.StatLabel, maxLines = 1)
        Text(value, style = PlantText.StatValue, maxLines = 1)
    }
}