package com.example.plantcare.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row of the readings table: a single reading from the shared sensor and when it was taken. A
 * value is null if that sensor failed at the time. The history is what the daily light and
 * temperature summary will be calculated from.
 */
@Entity(tableName = "readings")
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val moistureRaw: Int?,
    val lightLux: Int?,
    val temperatureC: Float?,
)