package com.example.plantcare.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row of the plants table in the database. Photos are stored as files on the device and only the
 * file name is kept here. The UI never uses this directly: [PlantRepository] converts it to a
 * [Plant].
 */
@Entity(tableName = "plants")
data class PlantEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val location: String,
    val waterMl: Int,
    val photoFileName: String? = null,
    val needsAttention: Boolean = false,
)