package com.example.plantcare.model

import android.graphics.Bitmap

/**
 * The Add plant form while it is being filled in. Nothing reaches the database until the user taps
 * Save plant, and Cancel throws this away. It lives in the ViewModel so it survives screen rotation.
 */
data class NewPlantDraft(
    val name: String = "",
    val location: String = "",
    val waterLevel: WaterLevel = WaterLevel.Default,
    val photo: Bitmap? = null,
)