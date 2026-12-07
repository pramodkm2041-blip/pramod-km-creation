package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SpinRecordEntity::class,
        DatasetMetadataEntity::class,
        AnalysisConfigEntity::class,
        AccuracyTestEntity::class,
        SimulationRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ResearchDatabase : RoomDatabase() {
    abstract fun spinDao(): SpinDao
    abstract fun datasetMetadataDao(): DatasetMetadataDao
    abstract fun analysisConfigDao(): AnalysisConfigDao
    abstract fun accuracyTestDao(): AccuracyTestDao
    abstract fun simulationDao(): SimulationDao

    companion object {
        @Volatile
        private var INSTANCE: ResearchDatabase? = null

        fun getInstance(context: Context): ResearchDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ResearchDatabase::class.java,
                    "research_flash_ai.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
