package com.example.plantcare.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.plantcare.ui.theme.Border
import com.example.plantcare.ui.theme.Danger
import com.example.plantcare.ui.theme.DangerBorder
import com.example.plantcare.ui.theme.OutlineButtonText
import com.example.plantcare.ui.theme.PlantText
import com.example.plantcare.ui.theme.Primary

private val ButtonShape = RoundedCornerShape(12.dp)

/**
 * The solid green button used for main actions such as Add plant and Save plant. Greyed out when
 * [enabled] is false.
 */
@Composable
fun FilledPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Primary,
            contentColor = Color.White,
            disabledContainerColor = Border,
            disabledContentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = PlantText.Button)
    }
}

/**
 * The white button with a light border, used for secondary actions such as AI plant ID, Take photo
 * and Cancel. It is greyed out and ignores taps while [enabled] is false.
 */
@Composable
fun OutlinedPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = ButtonShape,
        border = BorderStroke(1.dp, Border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = OutlineButtonText),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = PlantText.Button)
    }
}

/**
 * Same shape as the outlined button but in warning red, used for destructive actions such as Delete
 * plant.
 */
@Composable
fun DangerPillButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = ButtonShape,
        border = BorderStroke(1.dp, DangerBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Danger),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = PlantText.Button)
    }
}