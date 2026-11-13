package com.kawaai.app.domain.repository

import com.kawaai.app.domain.model.FarmProfile
import com.kawaai.app.domain.model.ScanResult
import com.kawaai.app.domain.model.Treatment
import com.kawaai.app.domain.model.User
import com.kawaai.app.domain.model.WeatherBundle
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(identifier: String, secret: String): Result<User>
    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        phone: String,
        district: String,
        farmSizeAcres: Float,
        coffeeVariety: String,
    ): Result<User>
    suspend fun logout()
    fun currentUser(): Flow<User?>
    fun isLoggedIn(): Flow<Boolean>
    fun hasAccount(): Flow<Boolean>
}

interface ScanRepository {
    suspend fun submitScan(
        imageUri: String,
        symptoms: List<String>,
        cropStage: String?,
    ): Result<ScanResult>

    fun getHistory(): Flow<List<ScanResult>>
    suspend fun getScan(id: String): ScanResult?
    suspend fun deleteScan(id: String)
}

interface TreatmentRepository {
    suspend fun getTreatments(diseaseCode: String): Result<List<Treatment>>
    fun getCachedTreatments(diseaseCode: String): Flow<List<Treatment>>
    suspend fun getAll(): List<Treatment>
}

interface FarmRepository {
    fun getFarmProfile(): Flow<FarmProfile?>
    suspend fun saveFarmProfile(profile: FarmProfile): Result<Unit>
    suspend fun setCropStage(stage: String)
    suspend fun setAlertsEnabled(enabled: Boolean)
}

interface WeatherRepository {
    fun getWeather(district: String): Flow<WeatherBundle?>
    suspend fun refreshWeather(district: String): Result<WeatherBundle>
}
