package com.kawaai.app.data.scan

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.kawaai.app.core.database.ScanDao
import com.kawaai.app.core.database.ScanEntity
import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.core.ml.DiseaseClassifier
import com.kawaai.app.core.ml.ModelAgreement
import com.kawaai.app.core.net.AppAnalyzer
import com.kawaai.app.core.net.AppSync
import com.kawaai.app.core.util.ImageStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import com.kawaai.app.domain.model.ConfidenceBand
import com.kawaai.app.domain.model.DiseaseCatalog
import com.kawaai.app.domain.model.ScanResult
import com.kawaai.app.domain.model.ScanStatus
import com.kawaai.app.domain.model.TopKPrediction
import com.kawaai.app.domain.model.confidenceBandFor
import com.kawaai.app.domain.repository.ScanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanRepositoryImpl @Inject constructor(
    private val scanDao: ScanDao,
    private val classifier: DiseaseClassifier,
    private val imageStore: ImageStore,
    private val appAnalyzer: AppAnalyzer,
    private val preferences: KawaPreferences,
    private val appSync: AppSync,
    @ApplicationContext private val context: Context,
) : ScanRepository {

    override suspend fun submitScan(
        imageUri: String,
        symptoms: List<String>,
        cropStage: String?,
    ): Result<ScanResult> = withContext(Dispatchers.Default) {
        runCatching {
            val bitmap = imageStore.loadBitmap(imageUri)
                ?: error("The photo could not be opened. Take another one and try again.")

            val classification = try {
                classifier.classify(bitmap)
            } finally {
                bitmap.recycle()
            }

            val phoneTop = classification.top

            // Second opinion from the server model, only when online and the farmer agreed.
            val remote = if (appAnalyzer.isConfigured() && preferences.onlineConsentOnce() && isOnline()) {
                runCatching { appAnalyzer.analyze(File(imageUri).readBytes()) }.getOrNull()
            } else {
                null
            }
            val decision = remote?.let {
                ModelAgreement.decide(phoneTop.className, phoneTop.probability, it.predictedClass, it.confidence)
            }

            val chosenClass = decision?.displayClass ?: phoneTop.className
            val chosenConfidence = decision?.confidence ?: phoneTop.probability
            val disease = DiseaseCatalog.forClassName(chosenClass)
                ?: error("The model returned an unknown class: $chosenClass")

            val band = if (decision?.inconclusive == true) ConfidenceBand.INCONCLUSIVE
            else confidenceBandFor(chosenConfidence)
            val versionLabel = if (remote != null) {
                "${classification.modelVersion} + ${remote.modelVersion}"
            } else {
                classification.modelVersion
            }

            val result = ScanResult(
                id = UUID.randomUUID().toString(),
                imageUri = imageUri,
                predictedClass = chosenClass,
                displayName = disease.displayName,
                confidence = chosenConfidence,
                confidenceBand = band,
                explanation = disease.description,
                topK = classification.predictions.map { TopKPrediction(it.className, it.probability) },
                symptoms = symptoms,
                cropStage = cropStage,
                modelVersion = versionLabel,
                status = ScanStatus.COMPLETED,
            )
            scanDao.insert(result.toEntity())

            // Online-mode tracking: sync scan to Supabase-backed backend (best effort).
            if (appSync.isConfigured() && isOnline()) {
                val userId = preferences.accountOnce()?.id
                if (userId != null) {
                    appSync.recordScan(
                        id = result.id,
                        userId = userId,
                        imageRef = result.imageUri,
                        predictedClass = result.predictedClass,
                        displayName = result.displayName,
                        confidence = result.confidence,
                        confidenceBand = result.confidenceBand.name,
                        explanation = result.explanation,
                        topK = result.topK.map { it.className to it.probability },
                        symptoms = result.symptoms,
                        cropStage = result.cropStage,
                        modelVersion = result.modelVersion,
                        status = result.status.name,
                        source = if (remote != null) "online_second_opinion" else "device",
                        createdAtMs = result.createdAt,
                    )
                }
            }
            result
        }
    }

    private fun isOnline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun getHistory(): Flow<List<ScanResult>> =
        scanDao.getAll().map { scans -> scans.map { it.toDomain() } }

    override suspend fun getScan(id: String): ScanResult? = scanDao.getById(id)?.toDomain()

    override suspend fun deleteScan(id: String) {
        val scan = scanDao.getById(id)
        scanDao.delete(id)
        if (scan != null) imageStore.delete(scan.imageUri)
    }

    private fun ScanResult.toEntity() = ScanEntity(
        id = id,
        imageUri = imageUri,
        predictedClass = predictedClass,
        displayName = displayName,
        confidence = confidence,
        confidenceBand = confidenceBand.name,
        explanation = explanation,
        topKJson = JSONArray(topK.map { mapOf("className" to it.className, "probability" to it.probability) }).toString(),
        symptomsJson = JSONArray(symptoms).toString(),
        cropStage = cropStage,
        modelVersion = modelVersion,
        status = status.name,
        createdAt = createdAt,
    )

    private fun ScanEntity.toDomain(): ScanResult {
        val topK = runCatching {
            val array = JSONArray(topKJson)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                TopKPrediction(item.getString("className"), item.getDouble("probability").toFloat())
            }
        }.getOrDefault(emptyList())
        val symptoms = runCatching {
            val array = JSONArray(symptomsJson)
            (0 until array.length()).map { array.getString(it) }
        }.getOrDefault(emptyList())

        return ScanResult(
            id = id,
            imageUri = imageUri,
            predictedClass = predictedClass,
            displayName = displayName,
            confidence = confidence,
            confidenceBand = runCatching { ConfidenceBand.valueOf(confidenceBand) }
                .getOrDefault(ConfidenceBand.INCONCLUSIVE),
            explanation = explanation,
            topK = topK,
            symptoms = symptoms,
            cropStage = cropStage,
            modelVersion = modelVersion,
            status = runCatching { ScanStatus.valueOf(status) }.getOrDefault(ScanStatus.COMPLETED),
            createdAt = createdAt,
        )
    }
}
