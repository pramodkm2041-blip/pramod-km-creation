package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SpinDao {
    @Query("SELECT * FROM spin_records ORDER BY id ASC")
    fun observeAllChronological(): Flow<List<SpinRecordEntity>>

    @Query("SELECT * FROM spin_records ORDER BY id ASC")
    suspend fun getAllChronologicalSync(): List<SpinRecordEntity>

    @Query("SELECT * FROM spin_records ORDER BY id DESC LIMIT 1")
    suspend fun getLatestSpin(): SpinRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpin(spin: SpinRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(spins: List<SpinRecordEntity>)

    @Update
    suspend fun updateSpin(spin: SpinRecordEntity)

    @Query("DELETE FROM spin_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM spin_records")
    suspend fun deleteAll()
}

@Dao
interface DatasetMetadataDao {
    @Query("SELECT * FROM dataset_metadata WHERE id = 1")
    fun observeMetadata(): Flow<DatasetMetadataEntity?>

    @Query("SELECT * FROM dataset_metadata WHERE id = 1")
    suspend fun getMetadataSync(): DatasetMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: DatasetMetadataEntity)
}

@Dao
interface AnalysisConfigDao {
    @Query("SELECT * FROM analysis_config WHERE id = 1")
    fun observeConfig(): Flow<AnalysisConfigEntity?>

    @Query("SELECT * FROM analysis_config WHERE id = 1")
    suspend fun getConfigSync(): AnalysisConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: AnalysisConfigEntity)
}

@Dao
interface AccuracyTestDao {
    @Query("SELECT * FROM accuracy_tests ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<AccuracyTestEntity>>

    @Query("SELECT * FROM accuracy_tests ORDER BY createdAt ASC, id ASC")
    suspend fun getAllSync(): List<AccuracyTestEntity>

    @Query("SELECT * FROM accuracy_tests WHERE testSignature = :signature LIMIT 1")
    suspend fun findBySignature(signature: String): AccuracyTestEntity?

    @Query("SELECT * FROM accuracy_tests WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AccuracyTestEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(test: AccuracyTestEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(tests: List<AccuracyTestEntity>)

    @Update
    suspend fun update(test: AccuracyTestEntity)

    @Query("DELETE FROM accuracy_tests WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM accuracy_tests")
    suspend fun deleteAll()
}

@Dao
interface SimulationDao {
    @Query("SELECT * FROM simulation_records ORDER BY createdAt DESC LIMIT 1")
    fun observeLatest(): Flow<SimulationRecordEntity?>

    @Query("SELECT * FROM simulation_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SimulationRecordEntity>>

    @Query("SELECT * FROM simulation_records ORDER BY createdAt DESC")
    suspend fun getAllSync(): List<SimulationRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sim: SimulationRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sims: List<SimulationRecordEntity>)

    @Query("DELETE FROM simulation_records")
    suspend fun deleteAll()
}
