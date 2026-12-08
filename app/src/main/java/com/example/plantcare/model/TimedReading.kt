package com.example.plantcare.model

/**
 * One reading from the ESP32 together with the time it was taken. The sensor has no clock, so it
 * reports how old each reading is, and the app works out the real time as "when the batch arrived
 * minus the age".
 */
data class TimedReading(
    val timestampMillis: Long,   // when the reading was taken (milliseconds since 1970)
    val readings: SensorReadings,
)