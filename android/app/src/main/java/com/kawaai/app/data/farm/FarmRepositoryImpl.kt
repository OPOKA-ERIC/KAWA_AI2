package com.kawaai.app.data.farm

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.core.net.AppSync
import com.kawaai.app.domain.model.FarmProfile
import com.kawaai.app.domain.repository.FarmRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FarmRepositoryImpl @Inject constructor(
    private val preferences: KawaPreferences,
    private val appSync: AppSync,
    @ApplicationContext private val context: Context,
) : FarmRepository {

    override fun getFarmProfile(): Flow<FarmProfile?> = preferences.farmProfile

    override suspend fun saveFarmProfile(profile: FarmProfile): Result<Unit> = runCatching {
        preferences.updateFarmProfile(profile)
        syncIfOnline(profile.userId)
    }

    override suspend fun setCropStage(stage: String) {
        preferences.setCropStage(stage)
        preferences.accountOnce()?.id?.let { syncIfOnline(it) }
    }

    override suspend fun setAlertsEnabled(enabled: Boolean) {
        preferences.setAlertsEnabled(enabled)
        preferences.accountOnce()?.id?.let { syncIfOnline(it) }
    }

    private suspend fun syncIfOnline(userId: String) = withContext(Dispatchers.IO) {
        if (!appSync.isConfigured() || !isOnline()) return@withContext
        val p = preferences.farmProfile.first()
        val fp = preferences.farmPreferencesOnce()
        if (p != null) {
            appSync.upsertProfile(p.userId, p.fullName, p.phone, p.district, p.farmSizeAcres, p.coffeeVariety, fp.cropStage, fp.alertsEnabled)
        }
    }

    private fun isOnline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}