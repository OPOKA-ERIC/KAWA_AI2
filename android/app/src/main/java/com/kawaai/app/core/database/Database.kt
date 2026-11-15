package com.kawaai.app.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ── Entities ──────────────────────────────────────────────────────────────────

@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey val id: String,
    val imageUri: String,
    val predictedClass: String,
    val displayName: String,
    val confidence: Float,
    val confidenceBand: String,
    val explanation: String,
    val topKJson: String,
    val symptomsJson: String,
    val cropStage: String?,
    val modelVersion: String,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "treatments")
data class TreatmentEntity(
    @PrimaryKey val id: String,
    val diseaseCode: String,
    val name: String,
    val type: String,
    val activeIngredient: String,
    val effectiveness: Int,
    val costUgxMin: Int,
    val costUgxMax: Int,
    val environmentalImpact: String,
    val applicationMethod: String,
    val dosage: String,
    val withdrawalDays: Int,
    val precautions: String,
    val instructions: String,
    val sourceCitation: String,
    val tradeoff: String,
    val rank: Int
)

@Entity(tableName = "farm_profile")
data class FarmProfileEntity(
    @PrimaryKey val userId: String,
    val fullName: String,
    val phone: String,
    val district: String,
    val farmSizeAcres: Float,
    val coffeeVariety: String
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val district: String,
    val condition: String,
    val temperatureC: Float,
    val humidity: Int,
    val windKmh: Float,
    val adviceJson: String,
    val forecastJson: String,
    val sourcesJson: String,
    val fetchedAt: Long
)

// ── DAOs ──────────────────────────────────────────────────────────────────────

@Dao
interface ScanDao {
    @Query("SELECT * FROM scans ORDER BY createdAt DESC")
    fun getAll(): Flow<List<ScanEntity>>

    @Query("SELECT * FROM scans WHERE id = :id")
    suspend fun getById(id: String): ScanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: ScanEntity)

    @Query("DELETE FROM scans WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface TreatmentDao {
    @Query("SELECT * FROM treatments WHERE diseaseCode = :diseaseCode ORDER BY rank ASC")
    fun getByDiseaseCode(diseaseCode: String): Flow<List<TreatmentEntity>>

    @Query("SELECT * FROM treatments ORDER BY diseaseCode ASC, rank ASC")
    suspend fun getAll(): List<TreatmentEntity>

    @Query("SELECT COUNT(*) FROM treatments")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(treatments: List<TreatmentEntity>)
}

@Dao
interface FarmProfileDao {
    @Query("SELECT * FROM farm_profile LIMIT 1")
    fun get(): Flow<FarmProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: FarmProfileEntity)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE district = :district")
    fun get(district: String): Flow<WeatherCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeatherCacheEntity)
}
