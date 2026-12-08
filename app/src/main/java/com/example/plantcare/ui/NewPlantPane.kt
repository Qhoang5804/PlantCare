package com.example.plantcare.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.plantcare.model.NewPlantDraft
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.ui.theme.Border
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.DetailIconBg
import com.example.plantcare.ui.theme.DetailIconFg
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.Primary

/**
 * The blank Add plant form. The shared sensor readings are already filled in; the name, optional
 * location, photo and water amount are up to the user. Save plant stays disabled until a name is
 * typed.
 * @param onDraftChange called with the updated form on every change
 * @param onSave called when Save plant is tapped
 * @param onCancel called when Cancel is tapped
 */
@Composable
fun NewPlantPane(
    draft: NewPlantDraft,
    readings: SensorReadings,
    onDraftChange: (NewPlantDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap -> if (bitmap != null) onDraftChange(draft.copy(photo = bitmap)) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Primary,
        unfocusedBorderColor = Border,
        focusedContainerColor = CardWhite,
        unfocusedContainerColor = CardWhite,
        focusedLabelColor = Primary,
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 38.dp, vertical = 40.dp),
    ) {
        // Heading
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            PlantThumbnail(
                photo = draft.photo,
                size = 86.dp,
                cornerRadius = 24.dp,
                background = DetailIconBg,
                foreground = DetailIconFg,
                iconSize = 34.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("NEW PLANT", style = PlantText.Eyebrow)
                Spacer(Modifier.height(8.dp))
                Text("Add a plant", style = PlantText.PageTitle)
                Spacer(Modifier.height(5.dp))
                Text("Name it, add a photo and set how much water it needs.", style = PlantText.Subtitle)
            }
            OutlinedPillButton(
                text = if (draft.photo == null) "Take photo" else "Retake photo",
                icon = Icons.Outlined.PhotoCamera,
                onClick = { cameraLauncher.launch(null) },
            )
        }

        // Name and location
        Row(modifier = Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                label = { Text("Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = draft.location,
                onValueChange = { onDraftChange(draft.copy(location = it)) },
                label = { Text("Location (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f),
            )
        }

        ReadingsRow(waterMl = draft.waterMl, readings = readings, modifier = Modifier.padding(top = 28.dp))

        WaterPreferenceCard(
            waterMl = draft.waterMl,
            onWaterChange = { onDraftChange(draft.copy(waterMl = it)) },
            note = "Saved when you tap Save plant",
            modifier = Modifier.padding(top = 22.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        ) {
            OutlinedPillButton("Cancel", Icons.Outlined.Close, onCancel)
            FilledPillButton("Save plant", Icons.Outlined.Check, onSave, enabled = draft.name.isNotBlank())
        }
    }
}