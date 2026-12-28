package com.kawaai.app.core.net

import com.kawaai.app.BuildConfig
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Calls the server model through the app route (/v1/app/analyze).
 * Uses HttpURLConnection, so no extra library is needed.
 */
@Singleton
class AppAnalyzer @Inject constructor() {

    data class Remote(
        val predictedClass: String,
        val confidence: Float,
        val modelVersion: String,
    )

    fun isConfigured(): Boolean =
        BuildConfig.ANALYZE_URL.isNotBlank() && BuildConfig.APP_TOKEN.isNotBlank()

    @Throws(IOException::class)
    fun analyze(jpeg: ByteArray): Remote {
        val boundary = "kawa${System.nanoTime()}"
        val connection = (URL(BuildConfig.ANALYZE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("X-App-Token", BuildConfig.APP_TOKEN)
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        try {
            connection.outputStream.use { out ->
                out.write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"leaf.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
                out.write(jpeg)
                out.write("\r\n--$boundary--\r\n".toByteArray())
            }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("Online analysis failed with HTTP $code")
            val json = JSONObject(body)
            return Remote(
                predictedClass = json.getString("predicted_class"),
                confidence = json.getDouble("confidence").toFloat(),
                modelVersion = json.optString("model_version", ""),
            )
        } finally {
            connection.disconnect()
        }
    }
}
