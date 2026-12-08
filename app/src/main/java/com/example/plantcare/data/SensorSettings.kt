package com.example.plantcare.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Settings that belong to the shared sensor and valve, not to one plant, kept in the device's
 * simple key-value storage so they survive restarts. For now that is the moisture target: the soil
 * moisture (in percent) the ESP32 should water towards. The app also remembers which target the
 * sensor last confirmed receiving, so the screen can say whether the sensor is up to date.
 */
class SensorSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sensor_settings", Context.MODE_PRIVATE)

    private val _targetPercent = MutableStateFlow(prefs.getInt(KEY_TARGET, DEFAULT_TARGET_PERCENT))

    /** The moisture target the user chose, as a percentage on the app's 0-100% scale. */
    val targetPercent: StateFlow<Int> = _targetPercent.asStateFlow()

    private val _deliveredPercent = MutableStateFlow(
        if (prefs.contains(KEY_DELIVERED)) prefs.getInt(KEY_DELIVERED, DEFAULT_TARGET_PERCENT) else null
    )

    /** The target the sensor last confirmed receiving, or null if it has never received one. */
    val deliveredPercent: StateFlow<Int?> = _deliveredPercent.asStateFlow()

    /** Saves a new moisture target. It is sent to the sensor at its next Bluetooth window. */
    fun setTargetPercent(percent: Int) {
        val value = percent.coerceIn(MIN_TARGET_PERCENT, MAX_TARGET_PERCENT)
        prefs.edit().putInt(KEY_TARGET, value).apply()
        _targetPercent.value = value
    }

    /** Records that the sensor has received and stored [percent] as its target. */
    fun markDelivered(percent: Int) {
        prefs.edit().putInt(KEY_DELIVERED, percent).apply()
        _deliveredPercent.value = percent
    }

    companion object {
        private const val KEY_TARGET = "moisture_target_percent"
        private const val KEY_DELIVERED = "moisture_target_delivered_percent"

        /** The target used until the user chooses one. */
        const val DEFAULT_TARGET_PERCENT = 40

        /** The lowest and highest target the slider allows. */
        const val MIN_TARGET_PERCENT = 10
        const val MAX_TARGET_PERCENT = 90
    }
}