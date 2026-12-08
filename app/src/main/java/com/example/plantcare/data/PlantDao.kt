package com.example.plantcare.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * The list of database operations for plants. Room generates the actual SQL code for these at build
 * time.
 */
@Dao
interface PlantDao {
    /**
     * A live list of all plants, oldest first. It emits a new list whenever anything in the table
     * changes, which is what keeps the screen up to date.
     */
    @Query("SELECT * FROM plants ORDER BY id")
    fun observeAll(): Flow<List<PlantEntity>>

    /** Adds a new plant and returns the id the database assigned to it. */
    @Insert
    suspend fun insert(plant: PlantEntity): Long

    /** Removes the plant with this id. */
    @Query("DELETE FROM plants WHERE id = :id")
    suspend fun delete(id: Int)

    /** Sets the preferred water amount, in millilitres, for one plant. */
    @Query("UPDATE plants SET waterMl = :ml WHERE id = :id")
    suspend fun updateWater(id: Int, ml: Int)

    /** Changes the name of one plant. */
    @Query("UPDATE plants SET name = :name WHERE id = :id")
    suspend fun updateName(id: Int, name: String)

    /** Looks up the photo file name for a plant, or null if it has no photo. */
    @Query("SELECT photoFileName FROM plants WHERE id = :id")
    suspend fun getPhotoFileName(id: Int): String?

    /** Points a plant at a new photo file, or at null to clear it. */
    @Query("UPDATE plants SET photoFileName = :fileName WHERE id = :id")
    suspend fun updatePhotoFileName(id: Int, fileName: String?)
}