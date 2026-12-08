package com.example.plantcare.data

import com.example.plantcare.model.SensorReadings
import com.example.plantcare.model.TimedReading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Holds the latest readings from the single ESP32 sensor that every plant profile shares, and keeps
 * the history of all readings in the database. [BleSensorClient] hands over each batch of readings
 * through [addBatch], so every screen updates automatically. The latest values are also restored
 * from the database when the app starts, through [loadLatest].
 */
class SensorRepository(private val dao: ReadingDao) {
    private val _readings = MutableStateFlow(SensorReadings())

    /** The current readings. Screens observe this and redraw whenever it changes. */
    val readings: StateFlow<SensorReadings> = _readings.asStateFlow()

    /**
     * Fills in the latest saved reading, so the screens are not empty after the app restarts while
     * the sensor is asleep. Call once at start-up.
     */
    suspend fun loadLatest() {
        dao.getLatest()?.let {
            _readings.value = withPercent(
                SensorReadings(temperatureC = it.temperatureC, lightLux = it.lightLux, moistureRaw = it.moistureRaw)
            )
        }
    }

    /**
     * Saves a batch of readings received from the ESP32 in the history, shows the newest one on
     * screen, and deletes history older than [KEEP_DAYS] days. Readings where every sensor failed are
     * skipped, because they carry no information.
     */
    suspend fun addBatch(batch: List<TimedReading>) {
        val useful = batch.filter { it.readings.hasAnyValue }
        if (useful.isNotEmpty()) {
            dao.insertAll(useful.map {
                ReadingEntity(
                    timestampMillis = it.timestampMillis,
                    moistureRaw = it.readings.moistureRaw,
                    lightLux = it.readings.lightLux,
                    temperatureC = it.readings.temperatureC,
                )
            })
            _readings.value = withPercent(useful.maxByOrNull { it.timestampMillis }!!.readings)
        }
        dao.deleteOlderThan(System.currentTimeMillis() - KEEP_DAYS * DAY_MILLIS)
    }

    /** A live list of the history since [sinceMillis], oldest first, for the daily summary. */
    fun history(sinceMillis: Long): Flow<List<ReadingEntity>> = dao.observeSince(sinceMillis)

    /** Works out the soil moisture percentage from the raw number. */
    private fun withPercent(newReadings: SensorReadings): SensorReadings =
        newReadings.copy(moisturePercent = newReadings.moistureRaw?.let { rawToPercent(it) })

    /** Converts the soil sensor's raw number to 0-100% by scaling between the dry and wet calibration values. */
    private fun rawToPercent(raw: Int): Int {
        val percent = (raw - MOISTURE_DRY_RAW) * 100f / (MOISTURE_WET_RAW - MOISTURE_DRY_RAW)
        return percent.coerceIn(0f, 100f).roundToInt()
    }

    companion object {
        /**
         * Soil sensor scale. 0% is the raw number measured on this sensor in the air (about 400).
         * 100% is a raw number of 1000, which is wet soil: the sensor reads up to about 2000 in a
         * glass of water, but soil rarely gets near that, so the scale stops lower. Anything above
         * 1000 shows as 100%. Adjust these two numbers if the scale feels wrong.
         */
        const val MOISTURE_DRY_RAW = 400
        const val MOISTURE_WET_RAW = 1000

        /**
         * Converts a moisture percentage on the app's 0-100% scale back to the raw soil sensor number
         * that the ESP32 understands. Used to turn the target the user chose into a number to send.
         */
        fun percentToRaw(percent: Int): Int =
            (MOISTURE_DRY_RAW + percent.coerceIn(0, 100) / 100f * (MOISTURE_WET_RAW - MOISTURE_DRY_RAW)).roundToInt()

        private const val KEEP_DAYS = 60L
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}