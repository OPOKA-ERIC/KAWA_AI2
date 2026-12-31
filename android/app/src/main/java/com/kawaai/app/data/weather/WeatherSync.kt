package com.kawaai.app.data.weather

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kawaai.app.R
import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.core.net.OutbreakApi
import com.kawaai.app.core.notify.AlertNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.kawaai.app.domain.repository.WeatherRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pulls the signed-in farmer's district forecast into the Room cache so the
 * advisor always has fresh data, even when the app is not open.
 */
@HiltWorker
class WeatherSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val preferences: KawaPreferences,
    private val weatherRepository: WeatherRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!preferences.isLoggedInOnce()) return Result.success()
        val district = preferences.accountOnce()?.district?.takeIf { it.isNotBlank() }
            ?: return Result.success()
        val result = weatherRepository.refreshWeather(district)
        if (result.isFailure) return Result.retry()

        val alertsOn = preferences.farmPreferencesOnce().alertsEnabled
        if (alertsOn) checkAlerts(district, result.getOrNull())
        return Result.success()
    }

    /** Sends each alert at most once per day, so the 15-minute sync does not spam the farmer. */
    private suspend fun checkAlerts(district: String, bundle: com.kawaai.app.domain.model.WeatherBundle?) {
        val prefs = applicationContext.getSharedPreferences("farm_alerts", Context.MODE_PRIVATE)
        val today = java.time.LocalDate.now(weatherZone).toString()

        val tomorrow = bundle?.forecast?.getOrNull(1)
        if (tomorrow != null && tomorrow.rainPct >= 60) {
            val key = "rain-$today"
            if (!prefs.getBoolean(key, false)) {
                AlertNotifier.show(
                    applicationContext,
                    id = 1001,
                    title = applicationContext.getString(R.string.alert_rain_title, tomorrow.day),
                    text = applicationContext.getString(R.string.alert_rain_body, tomorrow.rainPct),
                )
                prefs.edit().putBoolean(key, true).apply()
            }
        }

        val outbreakKey = "outbreak-$today"
        if (!prefs.getBoolean(outbreakKey, false)) {
            val outbreak = withContext(Dispatchers.IO) { OutbreakApi.fetch(district) }
            if (outbreak != null) {
                AlertNotifier.show(
                    applicationContext,
                    id = 1002,
                    title = applicationContext.getString(R.string.alert_outbreak_title),
                    text = applicationContext.getString(
                        R.string.alert_outbreak_body, outbreak.farms, district, outbreak.condition,
                    ),
                )
            }
            prefs.edit().putBoolean(outbreakKey, true).apply()
        }
    }
}

@Singleton
class WeatherSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        private const val PERIODIC_WORK = "weather_sync_periodic"
        private const val IMMEDIATE_WORK = "weather_sync_now"
        private const val INTERVAL_MINUTES = 15L
    }

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(
            INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(networkConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun syncNow() {
        val request = OneTimeWorkRequestBuilder<WeatherSyncWorker>()
            .setConstraints(networkConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).apply {
            cancelUniqueWork(PERIODIC_WORK)
            cancelUniqueWork(IMMEDIATE_WORK)
        }
    }
}
