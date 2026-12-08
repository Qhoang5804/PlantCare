package com.example.plantcare.data

import android.graphics.Bitmap
import com.example.plantcare.model.Plant
import com.example.plantcare.model.WaterLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The single place that knows how plants are stored: the database for the details and files on disk
 * for the photos. The rest of the app only sees [Plant] objects and never touches the database or
 * files directly.
 */
class PlantRepository(
    private val dao: PlantDao,
    private val photoDir: File,
) {
    /**
     * A live list of all plants. Converts database rows into [Plant]s and updates whenever the data
     * changes.
     */
    val plants: Flow<List<Plant>> = dao.observeAll().map { rows -> rows.map { it.toPlant() } }

    /**
     * Creates a new plant profile and returns its id. If a photo is given it is saved too. Called
     * when the user taps Save plant.
     */
    suspend fun addPlant(name: String, location: String, waterLevel: WaterLevel, photo: Bitmap?): Int {
        val id = dao.insert(PlantEntity(name = name, location = location, waterLevel = waterLevel.code)).toInt()
        if (photo != null) setPhoto(id, photo)
        return id
    }

    /**
     * Deletes a plant and removes its photo file from the device, so no orphaned images are left
     * behind.
     */
    suspend fun deletePlant(id: Int) {
        val fileName = dao.getPhotoFileName(id)
        dao.delete(id)
        if (fileName != null) withContext(Dispatchers.IO) { File(photoDir, fileName).delete() }
    }

    /** Saves how much water a plant gets each time: low, medium or heavy. */
    suspend fun setWaterLevel(id: Int, level: WaterLevel) = dao.updateWaterLevel(id, level.code)

    /** Renames a plant. */
    suspend fun setName(id: Int, name: String) = dao.updateName(id, name)

    /**
     * Saves a bitmap as a new JPEG in the photos folder, points the plant at it and deletes the old
     * photo file. Each photo gets a unique file name (plant id plus timestamp) so the image loader
     * never shows a stale cached picture. Runs on the IO thread because writing files is slow.
     */
    suspend fun setPhoto(id: Int, bitmap: Bitmap) = withContext(Dispatchers.IO) {
        photoDir.mkdirs()
        // A new name per photo, so the image loader never shows a stale cached picture
        val fileName = "plant_${id}_${System.currentTimeMillis()}.jpg"
        File(photoDir, fileName).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }

        val oldFileName = dao.getPhotoFileName(id)
        dao.updatePhotoFileName(id, fileName)
        oldFileName?.let { File(photoDir, it).delete() }
    }

    /**
     * Converts a database row into the [Plant] the UI uses, turning the stored file name into a full
     * File path.
     */
    private fun PlantEntity.toPlant() = Plant(
        id = id,
        name = name,
        location = location,
        waterLevel = WaterLevel.fromCode(waterLevel),
        photo = photoFileName?.let { File(photoDir, it) },
        needsAttention = needsAttention,
    )
}