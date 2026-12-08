package com.example.plantcare.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * The list of database operations for sensor readings. Room generates the actual SQL code for these
 * at build time.
 */
@Dao
interface ReadingDao {
    /** Saves a batch of readings in one go. */
    @Insert
    suspend fun insertAll(rows: List<ReadingEntity>)

    /** The newest reading ever saved, or null if there are none yet. Used to fill the screen at app start. */
    @Query("SELECT * FROM readings ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatest(): ReadingEntity?

    /**
     * A live list of the readings taken at or after [sinceMillis], oldest first. It emits a new list
     * whenever the table changes.
     */
    @Query("SELECT * FROM readings WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis")
    fun observeSince(sinceMillis: Long): Flow<List<ReadingEntity>>

    /** Deletes readings older than [cutoffMillis], so the history does not grow forever. */
    @Query("DELETE FROM readings WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)
}