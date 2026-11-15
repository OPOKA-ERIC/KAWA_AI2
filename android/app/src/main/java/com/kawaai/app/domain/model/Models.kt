package com.kawaai.app.domain.model

data class User(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String = "",
    val district: String = "",
    val farmSizeAcres: Float = 0f,
    val coffeeVariety: String = "robusta"
)

enum class ConfidenceBand { HIGH, MODERATE, INCONCLUSIVE }

data class TopKPrediction(val className: String, val probability: Float)

data class ScanResult(
    val id: String,
    val imageUri: String,
    val predictedClass: String,
    val displayName: String,
    val confidence: Float,
    val confidenceBand: ConfidenceBand,
    val explanation: String,
    val topK: List<TopKPrediction> = emptyList(),
    val symptoms: List<String> = emptyList(),
    val cropStage: String? = null,
    val modelVersion: String = "",
    val status: ScanStatus = ScanStatus.COMPLETED,
    val createdAt: Long = System.currentTimeMillis()
)

enum class ScanStatus { PENDING_SYNC, COMPLETED, FAILED }

data class Treatment(
    val id: String,
    val diseaseCode: String,
    val name: String,
    val type: TreatmentType,
    val activeIngredient: String,
    val effectiveness: Int,           // 1–5
    val costUgxMin: Int,
    val costUgxMax: Int,
    val environmentalImpact: String,  // low / medium / high
    val applicationMethod: String,
    val dosage: String,
    val withdrawalDays: Int,
    val precautions: String,
    val instructions: String,
    val sourceCitation: String,
    val tradeoff: String,
    val rank: Int
)

enum class TreatmentType { BIOLOGICAL, CHEMICAL, CULTURAL }

data class FarmProfile(
    val userId: String,
    val fullName: String,
    val phone: String,
    val district: String,
    val farmSizeAcres: Float,
    val coffeeVariety: String
)

data class WeatherSummary(
    val district: String,
    val condition: String,
    val temperatureC: Float,
    val humidity: Int,
    val windKmh: Float,
    val advice: List<String>,
    val fetchedAt: Long,
    val sources: List<String> = emptyList(),
)

data class DayWeather(
    val day: String,
    val rainPct: Int,
    val tempLow: Int,
    val tempHigh: Int,
    val condition: String,                 // "Rain" | "Dry"
    val date: String = "",                 // ISO yyyy-MM-dd, used for localized day labels
)

data class WeatherBundle(
    val summary: WeatherSummary,
    val forecast: List<DayWeather>,
)

data class CachedItem(
    val label: String,
    val updatedAt: Long,
    val sizeBytes: Long = 0L
)
