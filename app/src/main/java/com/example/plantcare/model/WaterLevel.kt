package com.example.plantcare.model

/**
 * How much water a plant gets each time it is watered: Low, Medium or Heavy. The app only knows the
 * level. The exact valve open time of each level is set in the ESP32 sketch (LOW_SECONDS,
 * MEDIUM_SECONDS and HEAVY_SECONDS), because it depends on the valve and tubing. [code] is what is
 * stored in the database and sent to the sensor, so do not change the numbers.
 */
enum class WaterLevel(val code: Int, val label: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HEAVY(2, "Heavy");

    companion object {
        /** The level used for a new plant. */
        val Default = MEDIUM

        /** The level with this [code], or [Default] if the code is not known. */
        fun fromCode(code: Int): WaterLevel = entries.firstOrNull { it.code == code } ?: Default
    }
}