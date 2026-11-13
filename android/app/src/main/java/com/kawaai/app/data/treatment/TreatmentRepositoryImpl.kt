package com.kawaai.app.data.treatment

import com.kawaai.app.core.database.TreatmentDao
import com.kawaai.app.core.database.TreatmentEntity
import com.kawaai.app.domain.model.Treatment
import com.kawaai.app.domain.model.TreatmentType
import com.kawaai.app.domain.repository.TreatmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TreatmentRepositoryImpl @Inject constructor(
    private val treatmentDao: TreatmentDao,
) : TreatmentRepository {

    private val seedMutex = Mutex()
    @Volatile private var seeded = false

    override suspend fun getTreatments(diseaseCode: String): Result<List<Treatment>> = runCatching {
        ensureSeeded()
        TreatmentCatalog.forDisease(diseaseCode)
    }

    override fun getCachedTreatments(diseaseCode: String): Flow<List<Treatment>> =
        treatmentDao.getByDiseaseCode(diseaseCode).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAll(): List<Treatment> {
        ensureSeeded()
        return TreatmentCatalog.all
    }

    private suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (treatmentDao.count() == 0) {
                treatmentDao.insertAll(TreatmentCatalog.all.map { it.toEntity() })
            }
            seeded = true
        }
    }

    private fun Treatment.toEntity() = TreatmentEntity(
        id = id,
        diseaseCode = diseaseCode,
        name = name,
        type = type.name,
        activeIngredient = activeIngredient,
        effectiveness = effectiveness,
        costUgxMin = costUgxMin,
        costUgxMax = costUgxMax,
        environmentalImpact = environmentalImpact,
        applicationMethod = applicationMethod,
        dosage = dosage,
        withdrawalDays = withdrawalDays,
        precautions = precautions,
        instructions = instructions,
        sourceCitation = sourceCitation,
        tradeoff = tradeoff,
        rank = rank,
    )

    private fun TreatmentEntity.toDomain() = Treatment(
        id = id,
        diseaseCode = diseaseCode,
        name = name,
        type = runCatching { TreatmentType.valueOf(type) }.getOrDefault(TreatmentType.CULTURAL),
        activeIngredient = activeIngredient,
        effectiveness = effectiveness,
        costUgxMin = costUgxMin,
        costUgxMax = costUgxMax,
        environmentalImpact = environmentalImpact,
        applicationMethod = applicationMethod,
        dosage = dosage,
        withdrawalDays = withdrawalDays,
        precautions = precautions,
        instructions = instructions,
        sourceCitation = sourceCitation,
        tradeoff = tradeoff,
        rank = rank,
    )
}
