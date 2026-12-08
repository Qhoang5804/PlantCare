package com.example.plantcare.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.plantcare.model.IdentifyState
import com.example.plantcare.model.PlantSuggestion
import com.example.plantcare.ui.theme.CardWhite
import com.example.plantcare.ui.theme.Danger
import com.example.plantcare.ui.theme.OutlineButtonText
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.Primary
import com.example.plantcare.ui.theme.Shell
import com.example.plantcare.ui.theme.StatusWarn
import kotlin.math.roundToInt

/**
 * The pop-up for plant identification. It shows nothing while the state is idle, a spinner while
 * the photo is being sent, an error message if something went wrong, or the best matches with a
 * "Use name" button for each.
 * @param state what to show
 * @param onUseName called with the match the user picked
 * @param onDismiss called when the user closes the pop-up (this also cancels a request in progress)
 */
@Composable
fun IdentifyDialog(
    state: IdentifyState,
    onUseName: (PlantSuggestion) -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is IdentifyState.Idle) return

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.width(620.dp),
        title = {
            Text(
                when (state) {
                    is IdentifyState.Loading -> "Identifying…"
                    is IdentifyState.Error -> "Could not identify"
                    else -> "What plant is this?"
                }
            )
        },
        text = {
            when (state) {
                is IdentifyState.Loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Primary, strokeWidth = 3.dp)
                    Text("Sending the photo to Plant.id…", style = PlantText.Subtitle)
                }
                is IdentifyState.Error -> Text(state.message, style = PlantText.Subtitle, color = Danger)
                is IdentifyState.Results -> Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.isPlant == false) {
                        Text(
                            "This photo may not show a plant. Try a closer, well-lit picture of the leaves.",
                            style = PlantText.Subtitle,
                        )
                    }
                    if (state.suggestions.isEmpty()) Text("No match found.", style = PlantText.Subtitle)
                    if (state.suggestions.any { it.bestWatering != null || it.bestLight != null }) TipsNotSavedNotice()
                    state.suggestions.forEach { SuggestionCard(it, onUseName) }
                }
                is IdentifyState.Idle -> {}
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = OutlineButtonText) }
        },
    )
}

/**
 * A warning label above the matches: the watering and light tips are only shown here and are not
 * stored anywhere, so they are gone once the pop-up is closed.
 */
@Composable
private fun TipsNotSavedNotice() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = StatusWarn, modifier = Modifier.size(20.dp))
        Text(
            "Care tips are not saved. They disappear when you close this window or tap Use name.",
            style = PlantText.Note,
        )
    }
}

/**
 * One possible match: its name, how sure the service is, the short watering and light tips if there
 * are any, and the button that gives the plant this name.
 */
@Composable
private fun SuggestionCard(suggestion: PlantSuggestion, onUseName: (PlantSuggestion) -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Shell) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(suggestion.displayName, style = PlantText.PreferenceTitle)
                val match = "${(suggestion.probability * 100).roundToInt()}% match"
                val subtitle = if (suggestion.commonName != null) "${suggestion.scientificName}  ·  $match" else match
                Text(subtitle, style = PlantText.CardLocation)
                suggestion.bestWatering?.let {
                    Text("Watering: $it", style = PlantText.PreferenceDesc, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
                suggestion.bestLight?.let {
                    Text("Light: $it", style = PlantText.PreferenceDesc, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            FilledPillButton(text = "Use name", icon = Icons.Outlined.Check, onClick = { onUseName(suggestion) })
        }
    }
}