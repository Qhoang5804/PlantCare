package com.example.plantcare.model

/**
 * The latest values from the one ESP32 sensor. Every plant profile shows these same numbers, because
 * there is only one sensor. A value is null until the first reading arrives, and the screens show a
 * dash for it instead of a made-up number.
 */
data class SensorReadings(
    val temperatureC: Float? = null,
    val lightLux: Int? = null,
    val moistureRaw: Int? = null,       // the soil sensor's raw number, straight from the ESP32
    val moisturePercent: Int? = null,   // moistureRaw converted to 0-100 using the calibration
) {
    /** True if at least one of the sensor values is known. */
    val hasAnyValue: Boolean get() = temperatureC != null || lightLux != null || moistureRaw != null

    /** Temperature ready to show on screen, for example "24.5°C", or a dash if unknown. */
    val temperatureText: String get() = temperatureC?.let { "%.1f°C".format(it) } ?: "—"

    /** Light ready to show on screen, for example "742 lux", or a dash if unknown. */
    val lightText: String get() = lightLux?.let { "$it lux" } ?: "—"

    /** Soil moisture ready to show on screen, for example "45%", or a dash if unknown. */
    val moistureText: String get() = moisturePercent?.let { "$it%" } ?: "—"
}