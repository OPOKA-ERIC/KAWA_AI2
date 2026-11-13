package com.kawaai.app.data.scan

import com.kawaai.app.core.database.ScanDao
import com.kawaai.app.core.database.ScanEntity
import com.kawaai.app.core.ml.DiseaseClassifier
import com.kawaai.app.core.util.ImageStore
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

            val top = classification.top
            val disease = DiseaseCatalog.forClassName(top.className)
                ?: error("The model returned an unknown class: ${top.className}")

            val band = confidenceBandFor(top.probability)

            val result = ScanResult(
                id = UUID.randomUUID().toString(),
                imageUri = imageUri,
                predictedClass = top.className,
                displayName = disease.displayName,
                confidence = top.probability,
                confidenceBand = band,
                explanation = disease.description,
                topK = classification.predictions.map { TopKPrediction(it.className, it.probability) },
                symptoms = symptoms,
                cropStage = cropStage,
                modelVersion = classification.modelVersion,
                status = ScanStatus.COMPLETED,
            )
            scanDao.insert(result.toEntity())
            result
        }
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
