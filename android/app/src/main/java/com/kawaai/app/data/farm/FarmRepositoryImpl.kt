package com.kawaai.app.data.farm

import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.domain.model.FarmProfile
import com.kawaai.app.domain.repository.FarmRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FarmRepositoryImpl @Inject constructor(
    private val preferences: KawaPreferences,
) : FarmRepository {

    override fun getFarmProfile(): Flow<FarmProfile?> = preferences.farmProfile

    override suspend fun saveFarmProfile(profile: FarmProfile): Result<Unit> = runCatching {
        preferences.updateFarmProfile(profile)
    }

    override suspend fun setCropStage(stage: String) {
        preferences.setCropStage(stage)
    }

    override suspend fun setAlertsEnabled(enabled: Boolean) {
        preferences.setAlertsEnabled(enabled)
    }
}
