package com.example.plantcare.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The app's local database, managed by Room. It holds the plants table and the sensor readings
 * history table.
 *
 * Version 2 removed the temperature and light columns, which now come from the shared sensor.
 * Version 3 added the readings table; [MIGRATION_2_3] adds it without touching the saved plants.
 * fallbackToDestructiveMigration (used when building) still wipes the data for any other version
 * change. That is fine while developing, but before real users have data it must be replaced with
 * proper Migrations.
 */
@Database(entities = [PlantEntity::class, ReadingEntity::class], version = 3, exportSchema = false)
abstract class PlantDatabase : RoomDatabase() {
    /** Gives access to the plant queries in [PlantDao]. */
    abstract fun plantDao(): PlantDao

    /** Gives access to the sensor history queries in [ReadingDao]. */
    abstract fun readingDao(): ReadingDao

    companion object {
        @Volatile private var instance: PlantDatabase? = null

        /** Upgrades version 2 to 3 by creating the readings table. Saved plants are kept. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `readings` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`timestampMillis` INTEGER NOT NULL, " +
                            "`moistureRaw` INTEGER, " +
                            "`lightLux` INTEGER, " +
                            "`temperatureC` REAL)"
                )
            }
        }

        /**
         * Returns the one shared database, creating it the first time it is needed. Safe to call
         * from anywhere, because it only ever builds a single instance.
         */
        fun get(context: Context): PlantDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlantDatabase::class.java,
                    "plantcare.db",
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}