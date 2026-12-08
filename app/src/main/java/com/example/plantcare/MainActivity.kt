package com.example.plantcare

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.plantcare.ui.PlantApp
import com.example.plantcare.ui.theme.PlantCareTheme

/**
 * The app's only activity. Android starts it at launch; it applies the theme and shows [PlantApp].
 */
class MainActivity : ComponentActivity() {
    /**
     * Runs when the activity is created. Turns on edge-to-edge drawing so content goes under the
     * status and navigation bars (with dark icons, since the app is light-only), then sets the
     * screen to [PlantApp] wrapped in [PlantCareTheme].
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Always dark system-bar icons, since the app is light-only
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        setContent {
            PlantCareTheme {
                PlantApp()
            }
        }
    }
}
