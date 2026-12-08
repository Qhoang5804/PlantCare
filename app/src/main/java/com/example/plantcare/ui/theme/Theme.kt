package com.example.plantcare.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    background = Shell,
    onBackground = Ink,
    surface = Shell,
    onSurface = Ink,
    outline = Border,
    outlineVariant = BorderSoft,
)

/**
 * Applies the app's colors and typography to everything inside it. Light theme only, matching the
 * Figma design.
 */
@Composable
fun PlantCareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography,
        content = content,
    )
}