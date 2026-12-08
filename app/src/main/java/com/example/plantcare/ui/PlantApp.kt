package com.example.plantcare.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.plantcare.PlantsViewModel
import com.example.plantcare.ui.theme.BorderSoft
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.Shell

/**
 * The root screen: a two-pane landscape layout. The left pane is the plant list. The right pane
 * shows one of three things: the Add plant form while adding, the selected plant's details, or a
 * short message when there are no plants. It collects the ViewModel's state and passes it down, and
 * the panes pass user actions back up. If no plant has been tapped yet, the first plant is shown.
 */
@Composable
fun PlantApp(vm: PlantsViewModel = viewModel()) {
    val plants by vm.plants.collectAsState()
    val readings by vm.readings.collectAsState()
    val sensorConnection by vm.sensorConnection.collectAsState()
    val moistureTarget by vm.moistureTargetPercent.collectAsState()
    val moistureTargetSynced by vm.moistureTargetSynced.collectAsState()
    val valvePlantId by vm.valvePlantId.collectAsState()
    val draft = vm.draft
    val selected = plants.firstOrNull { it.id == vm.selectedPlantId } ?: plants.firstOrNull()
    val valvePlant = plants.firstOrNull { it.id == valvePlantId }

    Surface(modifier = Modifier.fillMaxSize(), color = Shell) {
        Row(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            PlantListPane(
                plants = plants,
                readings = readings,
                sensorConnection = sensorConnection,
                onConnectSensor = vm::connectSensor,
                onDisconnectSensor = vm::disconnectSensor,
                // While the Add plant form is open, no card is highlighted
                selectedPlantId = if (draft != null) null else selected?.id,
                showIdentifierTip = vm.showIdentifierTip,
                onPlantClick = vm::selectPlant,
                valvePlantId = valvePlantId,
                onUseForWatering = vm::setValvePlant,
                onToggleIdentifierTip = vm::toggleIdentifierTip,
                onAddPlant = vm::startAddingPlant,
                modifier = Modifier.weight(0.45f).fillMaxHeight(),
            )
            VerticalDivider(color = BorderSoft)

            val rightPane = Modifier.weight(0.55f).fillMaxHeight()
            when {
                draft != null -> NewPlantPane(
                    draft = draft,
                    readings = readings,
                    onDraftChange = vm::updateDraft,
                    onIdentify = vm::identifyDraftPlant,
                    onSave = vm::savePlant,
                    onCancel = vm::cancelAddingPlant,
                    modifier = rightPane,
                )
                selected != null -> PlantDetailPane(
                    plant = selected,
                    readings = readings,
                    onWaterChange = { vm.setWaterLevel(selected.id, it) },
                    onPhotoTaken = { vm.setPhoto(selected.id, it) },
                    onIdentify = { vm.identifyPlant(selected) },
                    sensorConnection = sensorConnection,
                    onWaterNow = vm::waterNow,
                    onStopWatering = vm::stopWatering,
                    moistureTargetPercent = moistureTarget,
                    moistureTargetSynced = moistureTargetSynced,
                    onMoistureTargetChange = vm::setMoistureTarget,
                    valvePlantName = valvePlant?.name,
                    valveLevel = valvePlant?.waterLevel,
                    onDelete = { vm.deletePlant(selected.id) },
                    modifier = rightPane,
                )
                else -> EmptyPane(rightPane)
            }
        }

        IdentifyDialog(
            state = vm.identifyState,
            onUseName = vm::useIdentifiedName,
            onDismiss = vm::dismissIdentify,
        )
    }
}

/** The message shown on the right when there are no plants yet. */
@Composable
private fun EmptyPane(modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(38.dp), contentAlignment = Alignment.Center) {
        Text(
            "No plants yet.\nTap Add plant to create your first profile.",
            style = PlantText.Subtitle,
            textAlign = TextAlign.Center,
        )
    }
}