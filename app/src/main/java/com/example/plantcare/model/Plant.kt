package com.example.plantcare.model

import java.io.File

/**
 * One plant profile as the UI sees it. Temperature, light and moisture are not stored here, because
 * they come from the single shared sensor ([SensorReadings]).
 */
data class Plant(
    val id: Int,
    val name: String,
    val location: String,
    val waterLevel: WaterLevel, // how much water to give each time: low, medium or heavy
    val photo: File? = null,   // user-taken photo on disk; null shows a placeholder icon
    val needsAttention: Boolean = false,
)