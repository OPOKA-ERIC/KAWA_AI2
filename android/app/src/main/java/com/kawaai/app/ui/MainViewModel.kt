package com.kawaai.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kawaai.app.core.FarmContext
import com.kawaai.app.core.DiagnosisSummary
import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.core.connectivity.ConnectivityObserver
import com.kawaai.app.core.datastore.FarmPreferences
import com.kawaai.app.core.util.ImageStore
import com.kawaai.app.data.treatment.TreatmentCatalog
import com.kawaai.app.domain.model.DiseaseCatalog
import com.kawaai.app.domain.model.FarmProfile
import com.kawaai.app.domain.model.ScanResult
import com.kawaai.app.domain.model.Treatment
import com.kawaai.app.domain.model.User
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.domain.repository.AuthRepository
import com.kawaai.app.domain.repository.FarmRepository
import com.kawaai.app.domain.repository.ScanRepository
import com.kawaai.app.domain.repository.TreatmentRepository
import com.kawaai.app.domain.repository.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.net.Uri
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlin.math.max

data class AuthUiState(
    val busy: Boolean = false,
    val error: String? = null,
)

data class ScanUiState(
    val running: Boolean = false,
    val error: String? = null,
    val completedScanId: String? = null,
)

data class MainUiState(
    val ready: Boolean = false,
    val language: String = "English",
    val languageChosen: Boolean = true,
    val user: User? = null,
    val accountExists: Boolean = false,
    val farm: FarmContext = FarmContext(),
    val latestScan: ScanResult? = null,
    val scans: List<ScanResult> = emptyList(),
    val weather: WeatherBundle? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null,
    val scan: ScanUiState = ScanUiState(),
    val auth: AuthUiState = AuthUiState(),
) {
    val isLoggedIn: Boolean get() = user != null
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferences: KawaPreferences,
    private val authRepository: AuthRepository,
    private val farmRepository: FarmRepository,
    private val scanRepository: ScanRepository,
    private val treatmentRepository: TreatmentRepository,
    private val weatherRepository: WeatherRepository,
    private val imageStore: ImageStore,
    private val appSync: com.kawaai.app.core.net.AppSync,
    @ApplicationContext private val appContext: Context,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    /** null while loading; false = the farmer has not answered the online question yet. */
    private val _onlineConsentAsked = MutableStateFlow<Boolean?>(null)
    val onlineConsentAsked: StateFlow<Boolean?> = _onlineConsentAsked.asStateFlow()

    init {
        viewModelScope.launch { _onlineConsentAsked.value = preferences.onlineConsentAskedOnce() }
    }

    fun answerOnlineConsent(granted: Boolean) {
        viewModelScope.launch {
            preferences.setOnlineConsent(granted)
            _onlineConsentAsked.value = true
            val uid = user?.id ?: preferences.accountOnce()?.id
            syncOnline { appSync.event(uid, "online_consent", mapOf("granted" to granted)) }
        }
    }

    private var prefs = FarmPreferences(
        cropStage = "Flowering",
        alertsEnabled = true,
        language = "English",
        languageChosen = false,
        sessionToken = null,
        darkMode = false,
    )
    private var user: User? = null
    private var latestScan: ScanResult? = null
    private var scans: List<ScanResult> = emptyList()
    private var weather: WeatherBundle? = null
    private var online = true
    private var accountExists = false
    private var prefsLoaded = false
    private var sessionLoaded = false

    private var weatherJob: Job? = null
    private var weatherDistrict: String? = null

    init {
        viewModelScope.launch {
            prefs = preferences.farmPreferencesOnce()
            accountExists = preferences.accountOnce() != null
            prefsLoaded = true
            recompute()
        }

        viewModelScope.launch {
            preferences.farmPreferences.collect { stored ->
                prefs = stored
                _state.update {
                    it.copy(language = stored.language, languageChosen = stored.languageChosen)
                }
                recompute()
            }
        }

        viewModelScope.launch {
            authRepository.currentUser().collect { current ->
                user = current
                accountExists = preferences.accountOnce() != null
                sessionLoaded = true
                recompute()
                observeWeather(current?.district)
            }
        }

        viewModelScope.launch {
            scanRepository.getHistory().collect { history ->
                scans = history
                latestScan = history.firstOrNull()
                recompute()
            }
        }

        viewModelScope.launch {
            connectivityObserver.isOnline.collect {
                online = it
                recompute()
            }
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferences.saveLanguage(language)
            _state.update { it.copy(language = language, languageChosen = true) }
        }
    }

    fun setCropStage(stage: String) {
        viewModelScope.launch {
            farmRepository.setCropStage(stage)
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            farmRepository.setAlertsEnabled(enabled)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDarkMode(enabled)
        }
    }

    fun saveFarmProfile(profile: FarmProfile) {
        viewModelScope.launch {
            farmRepository.saveFarmProfile(profile)
        }
    }

    fun login(identifier: String, secret: String, onSuccess: () -> Unit) {
        if (_state.value.auth.busy) return
        _state.update { it.copy(auth = AuthUiState(busy = true)) }
        viewModelScope.launch {
            val result = authRepository.login(identifier, secret)
            result.onSuccess {
                onSuccess()
            }
            _state.update {
                it.copy(auth = AuthUiState(error = result.exceptionOrNull()?.message))
            }
        }
    }

    fun register(
        fullName: String,
        phone: String,
        district: String,
        farmSizeAcres: Float,
        coffeeVariety: String,
        secret: String,
        onSuccess: () -> Unit,
    ) {
        if (_state.value.auth.busy) return
        _state.update { it.copy(auth = AuthUiState(busy = true)) }
        viewModelScope.launch {
            val result = authRepository.register(
                email = phone,
                password = secret,
                fullName = fullName,
                phone = phone,
                district = district,
                farmSizeAcres = farmSizeAcres,
                coffeeVariety = coffeeVariety,
            )
            result.onSuccess { onSuccess() }
            _state.update {
                it.copy(auth = AuthUiState(error = result.exceptionOrNull()?.message))
            }
        }
    }

    fun clearAuthError() {
        if (_state.value.auth.error != null) {
            _state.update { it.copy(auth = it.auth.copy(error = null)) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            weatherJob?.cancel()
            weatherDistrict = null
            weather = null
            recompute()
        }
    }

    fun createCaptureFile(): File = imageStore.newCaptureFile()

    val captureAuthority: String get() = imageStore.authority

    fun analyzeCapturedFile(path: String) {
        if (_state.value.scan.running) return
        _state.update { it.copy(scan = ScanUiState(running = true)) }
        viewModelScope.launch {
            val normalised = runCatching {
                imageStore.normaliseCapturedFile(File(path))
            }
            normalised.onFailure { error ->
                _state.update {
                    it.copy(scan = ScanUiState(error = error.message ?: "The camera did not return a photo."))
                }
            }
            normalised.onSuccess { submitScanInternal(path) }
        }
    }

    fun importFromGallery(uri: Uri) {
        if (_state.value.scan.running) return
        _state.update { it.copy(scan = ScanUiState(running = true)) }
        viewModelScope.launch {
            val imported = runCatching { imageStore.importFromUri(uri) }
            imported.onFailure { error ->
                _state.update {
                    it.copy(scan = ScanUiState(error = error.message ?: "Could not read the selected image."))
                }
            }
            imported.onSuccess { submitScanInternal(it.absolutePath) }
        }
    }

    private suspend fun submitScanInternal(imagePath: String) {
        val result = scanRepository.submitScan(
            imageUri = imagePath,
            symptoms = emptyList(),
            cropStage = _state.value.farm.cropStage,
        )
        result.onSuccess { scan ->
            _state.update { it.copy(scan = ScanUiState(completedScanId = scan.id)) }
        }.onFailure { error ->
            _state.update {
                it.copy(scan = ScanUiState(error = error.message ?: "Could not analyse the photo."))
            }
        }
    }

    fun consumeScanNavigation() {
        _state.update { it.copy(scan = it.scan.copy(completedScanId = null)) }
    }

    fun clearScanError() {
        if (_state.value.scan.error != null) {
            _state.update { it.copy(scan = it.scan.copy(error = null)) }
        }
    }

    fun deleteScan(id: String) {
        viewModelScope.launch { scanRepository.deleteScan(id) }
    }

    fun clearAllScans() {
        viewModelScope.launch {
            scans.forEach { scanRepository.deleteScan(it.id) }
        }
    }

    fun scanById(id: String): ScanResult? = scans.firstOrNull { it.id == id }

    suspend fun treatmentsFor(diseaseCode: String): List<Treatment> {
        val bundled = TreatmentCatalog.forDisease(diseaseCode)
        if (bundled.isNotEmpty()) return bundled
        return treatmentRepository.getTreatments(diseaseCode).getOrDefault(emptyList())
    }

    fun refreshWeather() {
        if (_state.value.weatherLoading) return
        val district = weatherDistrict ?: user?.district ?: return
        _state.update { it.copy(weatherLoading = true, weatherError = null) }
        viewModelScope.launch {
            val result = weatherRepository.refreshWeather(district)
            result.onSuccess {
                weather = it
                recompute()
            }.onFailure { error ->
                _state.update {
                    it.copy(weatherError = error.message ?: "Could not refresh weather.")
                }
            }
            _state.update { it.copy(weatherLoading = false) }
        }
    }

    private fun observeWeather(district: String?) {
        if (district.isNullOrBlank()) {
            weatherJob?.cancel()
            weatherJob = null
            weatherDistrict = null
            weather = null
            recompute()
            return
        }
        if (district == weatherDistrict && weatherJob?.isActive == true) return

        weatherDistrict = district
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            weatherRepository.getWeather(district).collect { bundle ->
                weather = bundle
                recompute()
            }
        }
        refreshWeather()
    }

    private fun recompute() {
        val diagnosis = latestScan?.let { scan ->
            val daysAgo = max(0, ((System.currentTimeMillis() - scan.createdAt) / 86_400_000L).toInt())
            if (scan.predictedClass == "healthy") {
                DiagnosisSummary(
                    id = scan.id,
                    diseaseName = scan.displayName,
                    confidence = (scan.confidence * 100).toInt(),
                    daysAgo = daysAgo,
                    status = "Healthy",
                )
            } else {
                DiagnosisSummary(
                    id = scan.id,
                    diseaseName = scan.displayName,
                    confidence = (scan.confidence * 100).toInt(),
                    daysAgo = daysAgo,
                    status = "Treating",
                    nextTreatmentStep = scan.predictedClass
                        .let { DiseaseCatalog.forClassName(it)?.diseaseCode }
                        ?.let { TreatmentCatalog.forDisease(it).firstOrNull()?.name }
                        .orEmpty(),
                )
            }
        }

        val farm = FarmContext(
            farmerName = user?.fullName.orEmpty(),
            district = user?.district.orEmpty(),
            variety = user?.coffeeVariety.orEmpty(),
            cropStage = prefs.cropStage,
            language = prefs.language,
            isOffline = !online,
            alertsEnabled = prefs.alertsEnabled,
            darkMode = prefs.darkMode,
            latestDiagnosis = diagnosis,
            forecast = weather?.forecast.orEmpty(),
        )

        _state.update {
            it.copy(
                ready = prefsLoaded && sessionLoaded,
                language = prefs.language,
                languageChosen = prefs.languageChosen,
                user = user,
                accountExists = accountExists,
                farm = farm,
                latestScan = latestScan,
                scans = scans,
                weather = weather,
            )
        }
    }

    private suspend fun syncOnline(block: () -> Unit) {
        if (!appSync.isConfigured() || !isOnline()) return
        runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() } }
    }

    private fun isOnline(): Boolean {
        val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
