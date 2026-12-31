package com.kawaai.app.core.net

import com.kawaai.app.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Asks the server whether several farms in a district recently reported disease. */
object OutbreakApi {

    data class Outbreak(val condition: String, val farms: Int, val cases: Int)

    /** Returns null when there is no warning, or when the server cannot be reached. */
    fun fetch(district: String): Outbreak? {
        if (BuildConfig.ANALYZE_URL.isBlank() || BuildConfig.APP_TOKEN.isBlank()) return null
        val base = BuildConfig.ANALYZE_URL.replace("/v1/app/analyze", "/v1/app/outbreaks")
        val url = URL("$base?district=${URLEncoder.encode(district.trim(), "UTF-8")}")
        return runCatching {
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("X-App-Token", BuildConfig.APP_TOKEN)
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching null
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if (!json.optBoolean("warning", false)) return@runCatching null
                Outbreak(
                    condition = json.optString("condition", "a leaf disease"),
                    farms = json.optInt("farms", 0),
                    cases = json.optInt("cases", 0),
                )
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
