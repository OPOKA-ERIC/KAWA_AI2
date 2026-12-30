package com.kawaai.app.core.net

import com.kawaai.app.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Best-effort sync of app data to the backend (Supabase-backed DB) when online mode is enabled.
 * Never throws to callers; failures are ignored so offline use keeps working.
 */
@Singleton
class AppSync @Inject constructor() {

    fun isConfigured(): Boolean =
        BuildConfig.ANALYZE_URL.isNotBlank() && BuildConfig.APP_TOKEN.isNotBlank()

    private fun baseUrl(): String {
        val u = BuildConfig.ANALYZE_URL
        return when {
            u.endsWith("/v1/app/analyze") -> u.removeSuffix("/v1/app/analyze")
            u.endsWith("/") -> u.dropLast(1)
            else -> u.substringBeforeLast("/v1/app/").ifBlank { u.substringBeforeLast("/") }
        }
    }

    fun upsertUser(userId: String, phone: String, fullName: String, district: String, farmSizeAcres: Float, coffeeVariety: String, language: String) {
        post("/v1/app/users/upsert", JSONObject().apply {
            put("user_id", userId); put("phone", phone); put("full_name", fullName)
            put("district", district); put("farm_size_acres", farmSizeAcres.toDouble())
            put("coffee_variety", coffeeVariety); put("language", language)
        })
    }

    fun upsertProfile(userId: String, fullName: String, phone: String, district: String, farmSizeAcres: Float, coffeeVariety: String, cropStage: String, alertsEnabled: Boolean) {
        post("/v1/app/profile/upsert", JSONObject().apply {
            put("user_id", userId); put("full_name", fullName); put("phone", phone)
            put("district", district); put("farm_size_acres", farmSizeAcres.toDouble())
            put("coffee_variety", coffeeVariety); put("crop_stage", cropStage); put("alerts_enabled", alertsEnabled)
        })
    }

    fun recordScan(
        id: String, userId: String, imageRef: String?, predictedClass: String, displayName: String,
        confidence: Float, confidenceBand: String, explanation: String, topK: List<Pair<String, Float>>,
        symptoms: List<String>, cropStage: String?, modelVersion: String, status: String, source: String, createdAtMs: Long,
    ) {
        post("/v1/app/scans", JSONObject().apply {
            put("id", id); put("user_id", userId); put("image_ref", imageRef)
            put("predicted_class", predictedClass); put("display_name", displayName)
            put("confidence", confidence.toDouble()); put("confidence_band", confidenceBand)
            put("explanation", explanation)
            put("top_k", JSONArray().apply { topK.forEach { (c,p) -> put(JSONObject().apply { put("className", c); put("probability", p.toDouble()) }) } })
            put("symptoms", JSONArray(symptoms)); put("crop_stage", cropStage)
            put("model_version", modelVersion); put("status", status); put("source", source)
            put("created_at", java.time.Instant.ofEpochMilli(createdAtMs).toString())
        })
    }

    fun event(userId: String?, eventType: String, payload: Map<String, Any?> = emptyMap()) {
        post("/v1/app/events", JSONObject().apply {
            if (userId != null) put("user_id", userId) else put("user_id", JSONObject.NULL)
            put("event_type", eventType)
            put("payload", JSONObject().apply { payload.forEach { (k,v) -> put(k, v ?: JSONObject.NULL) } })
        })
    }

    private fun post(path: String, body: JSONObject) {
        if (!isConfigured()) return
        runCatching {
            val conn = (URL(baseUrl() + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 10_000; readTimeout = 15_000; doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-App-Token", BuildConfig.APP_TOKEN)
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                conn.responseCode // trigger request
                (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.close()
            } finally { conn.disconnect() }
        }
    }
}
