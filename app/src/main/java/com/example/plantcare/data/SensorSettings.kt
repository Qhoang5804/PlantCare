package com.example.plantcare.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Settings that belong to the shared sensor and valve, not to one plant, kept in the device's
 * simple key-value storage so they survive restarts. For now that is the moisture target: the soil
 * moisture (in percent) the ESP32 should water towards, and which plant the valve is connected to
 * (its water level becomes the amount the sensor gives each time). The app also remembers which
 * target and level the sensor last confirmed receiving, so the screen can say whether the sensor is
 * up to date.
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

    private val _valvePlantId = MutableStateFlow(
        if (prefs.contains(KEY_VALVE_PLANT)) prefs.getInt(KEY_VALVE_PLANT, -1) else null
    )

    /** The id of the plant the valve waters, or null if none has been chosen yet. */
    val valvePlantId: StateFlow<Int?> = _valvePlantId.asStateFlow()

    private val _deliveredLevel = MutableStateFlow(
        if (prefs.contains(KEY_DELIVERED_LEVEL)) prefs.getInt(KEY_DELIVERED_LEVEL, 0) else null
    )

    /** The water level (a WaterLevel code) the sensor last confirmed receiving, or null if it never has. */
    val deliveredLevel: StateFlow<Int?> = _deliveredLevel.asStateFlow()

    /** Chooses the plant the valve waters, or none (null). */
    fun setValvePlantId(id: Int?) {
        prefs.edit().apply { if (id == null) remove(KEY_VALVE_PLANT) else putInt(KEY_VALVE_PLANT, id) }.apply()
        _valvePlantId.value = id
    }

    /** Records that the sensor has received and stored [level] (a WaterLevel code) as its water level. */
    fun markLevelDelivered(level: Int) {
        prefs.edit().putInt(KEY_DELIVERED_LEVEL, level).apply()
        _deliveredLevel.value = level
    }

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
        private const val KEY_VALVE_PLANT = "valve_plant_id"
        private const val KEY_DELIVERED_LEVEL = "level_delivered"

        /** The target used until the user chooses one. */
        const val DEFAULT_TARGET_PERCENT = 40

        /** The lowest and highest target the slider allows. */
        const val MIN_TARGET_PERCENT = 10
        const val MAX_TARGET_PERCENT = 90
    }
}