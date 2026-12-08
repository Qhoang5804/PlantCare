package com.example.plantcare.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.plantcare.model.Plant
import com.example.plantcare.model.SensorConnection
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.model.WaterLevel
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.Danger
import com.example.plantcare.ui.theme.DetailIconBg
import com.example.plantcare.ui.theme.DetailIconFg
import com.example.plantcare.ui.theme.OutlineButtonText
import com.example.plantcare.ui.theme.PlantText

/**
 * The right pane for an existing plant: photo, name and location, the four reading tiles, the water
 * level selector and a Delete plant button.
 * @param onWaterChange called with the new water level when the user taps Low, Medium or Heavy
 * @param onPhotoTaken called with the photo from the camera
 * @param onIdentify called when Identify plant is tapped (the button works only if the plant has a photo)
 * @param sensorConnection the Bluetooth link, used to enable the Water now button and show progress
 * @param onWaterNow called with this plant's water level when Water now is tapped
 * @param onStopWatering called when Stop is tapped during a watering
 * @param moistureTargetPercent the soil moisture to keep, shared by all plants because there is one sensor
 * @param moistureTargetSynced whether the sensor has confirmed holding that target
 * @param onMoistureTargetChange called with the final value when the user lets go of the target slider
 * @param isValvePlant whether the valve waters this plant
 * @param onValvePlantChange called when the user switches this plant on or off for the valve
 * @param onDelete called after the user confirms in the dialog
 */
@Composable
fun PlantDetailPane(
    plant: Plant,
    readings: SensorReadings,
    onWaterChange: (WaterLevel) -> Unit,
    onPhotoTaken: (Bitmap) -> Unit,
    onIdentify: () -> Unit,
    sensorConnection: SensorConnection,
    onWaterNow: (WaterLevel) -> Unit,
    onStopWatering: () -> Unit,
    moistureTargetPercent: Int,
    moistureTargetSynced: Boolean,
    onMoistureTargetChange: (Int) -> Unit,
    isValvePlant: Boolean,
    onValvePlantChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Opens the system camera app and returns a full-resolution photo, shrunk to a sensible size
    val takePhoto = rememberPlantCamera { bitmap -> onPhotoTaken(bitmap) }

    // Local copy of the level, so the buttons react instantly while the database write finishes
    var level by remember(plant.id, plant.waterLevel) { mutableStateOf(plant.waterLevel) }
    var confirmDelete by remember(plant.id) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 38.dp, vertical = 40.dp),
    ) {
        // Heading
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            PlantThumbnail(
                photo = plant.photo,
                size = 86.dp,
                cornerRadius = 24.dp,
                background = DetailIconBg,
                foreground = DetailIconFg,
                iconSize = 34.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(plant.location.uppercase().ifBlank { "NO LOCATION" }, style = PlantText.Eyebrow)
                Spacer(Modifier.height(8.dp))
                Text(plant.name, style = PlantText.PageTitle)
                Spacer(Modifier.height(5.dp))
                Text("Plant health and care preferences", style = PlantText.Subtitle)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedPillButton(
                    text = if (plant.photo == null) "Take photo" else "Retake photo",
                    icon = Icons.Outlined.PhotoCamera,
                    onClick = takePhoto,
                )
                OutlinedPillButton(
                    text = "Identify plant",
                    icon = Icons.Outlined.Search,
                    onClick = onIdentify,
                    enabled = plant.photo != null,
                )
            }
        }

        ReadingsRow(waterLevel = level, readings = readings, modifier = Modifier.padding(top = 34.dp))

        WaterPreferenceCard(
            level = level,
            onLevelChange = { level = it; onWaterChange(it) },
            note = "Preference updates automatically",
            modifier = Modifier.padding(top = 22.dp),
        )

        MoistureTargetCard(
            targetPercent = moistureTargetPercent,
            synced = moistureTargetSynced,
            onTargetChange = onMoistureTargetChange,
            isValvePlant = isValvePlant,
            waterLevel = level,
            onValvePlantChange = onValvePlantChange,
            modifier = Modifier.padding(top = 22.dp),
        )

        WateringControls(
            waterLevel = level,
            connection = sensorConnection,
            onWaterNow = onWaterNow,
            onStop = onStopWatering,
            modifier = Modifier.padding(top = 22.dp),
        )

        DangerPillButton(
            text = "Delete plant",
            icon = Icons.Outlined.DeleteOutline,
            onClick = { confirmDelete = true },
            modifier = Modifier.padding(top = 28.dp),
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = CardWhite,
            title = { Text("Delete ${plant.name}?") },
            text = { Text("This removes the profile and its photo. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = OutlineButtonText)
                }
            },
        )
    }
}