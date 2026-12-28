package com.kawaai.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kawaai.app.domain.model.FarmProfile
import com.kawaai.app.domain.model.User
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class StoredAccount(
    val id: String,
    val fullName: String,
    val phone: String,
    val district: String,
    val farmSizeAcres: Float,
    val coffeeVariety: String,
)

data class StoredCredentials(
    val kind: String,
    val saltBase64: String,
    val hashBase64: String,
)

data class FarmPreferences(
    val cropStage: String,
    val alertsEnabled: Boolean,
    val language: String,
    val languageChosen: Boolean,
    val sessionToken: String?,
    val darkMode: Boolean,
)

@Singleton
class KawaPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_PHONE = stringPreferencesKey("user_phone")
        val KEY_USER_DISTRICT = stringPreferencesKey("user_district")
        val KEY_FARM_SIZE = floatPreferencesKey("farm_size_acres")
        val KEY_VARIETY = stringPreferencesKey("coffee_variety")

        val KEY_CRED_KIND = stringPreferencesKey("credential_kind")
        val KEY_CRED_SALT = stringPreferencesKey("credential_salt")
        val KEY_CRED_HASH = stringPreferencesKey("credential_hash")

        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_LANGUAGE_CHOSEN = booleanPreferencesKey("language_chosen")
        val KEY_SESSION = stringPreferencesKey("session_token")

        val KEY_CROP_STAGE = stringPreferencesKey("crop_stage")
        val KEY_ALERTS = booleanPreferencesKey("alerts_enabled")
        val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        val KEY_ONLINE_CONSENT = booleanPreferencesKey("online_analysis_consent")
        val KEY_ONLINE_CONSENT_ASKED = booleanPreferencesKey("online_analysis_consent_asked")
    }

    private val data: Flow<Preferences> get() = context.kawaDataStore.data

    val language: Flow<String> = data.map { it[KEY_LANGUAGE] ?: "English" }
    val languageChosen: Flow<Boolean> = data.map { it[KEY_LANGUAGE_CHOSEN] == true }
    val sessionToken: Flow<String?> = data.map { it[KEY_SESSION] }
    val isLoggedIn: Flow<Boolean> = data.map { !it[KEY_SESSION].isNullOrBlank() }

    val account: Flow<StoredAccount?> = data.map { prefs -> prefs.toAccount() }
    val credentials: Flow<StoredCredentials?> = data.map { prefs ->
        val salt = prefs[KEY_CRED_SALT]
        val hash = prefs[KEY_CRED_HASH]
        if (salt.isNullOrBlank() || hash.isNullOrBlank()) null
        else StoredCredentials(prefs[KEY_CRED_KIND] ?: "password", salt, hash)
    }

    val farmProfile: Flow<FarmProfile?> = data.map { prefs ->
        val id = prefs[KEY_USER_ID] ?: return@map null
        FarmProfile(
            userId = id,
            fullName = prefs[KEY_USER_NAME].orEmpty(),
            phone = prefs[KEY_USER_PHONE].orEmpty(),
            district = prefs[KEY_USER_DISTRICT].orEmpty(),
            farmSizeAcres = prefs[KEY_FARM_SIZE] ?: 0f,
            coffeeVariety = prefs[KEY_VARIETY].orEmpty(),
        )
    }

    val currentUser: Flow<User?> = account.map { stored ->
        stored?.let {
            User(
                id = it.id,
                email = it.phone,
                fullName = it.fullName,
                phone = it.phone,
                district = it.district,
                farmSizeAcres = it.farmSizeAcres,
                coffeeVariety = it.coffeeVariety,
            )
        }
    }

    val farmPreferences: Flow<FarmPreferences> = data.map { prefs ->
        FarmPreferences(
            cropStage = prefs[KEY_CROP_STAGE] ?: "Flowering",
            alertsEnabled = prefs[KEY_ALERTS] ?: true,
            language = prefs[KEY_LANGUAGE] ?: "English",
            languageChosen = prefs[KEY_LANGUAGE_CHOSEN] == true,
            sessionToken = prefs[KEY_SESSION],
            darkMode = prefs[KEY_DARK_MODE] ?: false,
        )
    }

    suspend fun farmPreferencesOnce(): FarmPreferences = farmPreferences.first()
    suspend fun accountOnce(): StoredAccount? = account.first()
    suspend fun credentialsOnce(): StoredCredentials? = credentials.first()
    suspend fun isLoggedInOnce(): Boolean = isLoggedIn.first()

    suspend fun saveLanguage(language: String) {
        context.kawaDataStore.edit {
            it[KEY_LANGUAGE] = language
            it[KEY_LANGUAGE_CHOSEN] = true
        }
    }

    suspend fun saveAccount(
        account: StoredAccount,
        credentials: StoredCredentials,
        startSession: Boolean,
    ) {
        context.kawaDataStore.edit {
            it[KEY_USER_ID] = account.id
            it[KEY_USER_NAME] = account.fullName
            it[KEY_USER_PHONE] = account.phone
            it[KEY_USER_DISTRICT] = account.district
            it[KEY_FARM_SIZE] = account.farmSizeAcres
            it[KEY_VARIETY] = account.coffeeVariety

            it[KEY_CRED_KIND] = credentials.kind
            it[KEY_CRED_SALT] = credentials.saltBase64
            it[KEY_CRED_HASH] = credentials.hashBase64
            it[KEY_CROP_STAGE] = it[KEY_CROP_STAGE] ?: "Flowering"
            it[KEY_ALERTS] = it[KEY_ALERTS] ?: true

            if (startSession) it[KEY_SESSION] = account.id else it.remove(KEY_SESSION)
        }
    }

    suspend fun updateFarmProfile(profile: FarmProfile) {
        context.kawaDataStore.edit {
            it[KEY_USER_NAME] = profile.fullName
            it[KEY_USER_PHONE] = profile.phone
            it[KEY_USER_DISTRICT] = profile.district
            it[KEY_FARM_SIZE] = profile.farmSizeAcres
            it[KEY_VARIETY] = profile.coffeeVariety
        }
    }

    suspend fun setCropStage(stage: String) {
        context.kawaDataStore.edit { it[KEY_CROP_STAGE] = stage }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.kawaDataStore.edit { it[KEY_ALERTS] = enabled }
    }

    suspend fun onlineConsentOnce(): Boolean =
        context.kawaDataStore.data.first()[KEY_ONLINE_CONSENT] == true

    suspend fun onlineConsentAskedOnce(): Boolean =
        context.kawaDataStore.data.first()[KEY_ONLINE_CONSENT_ASKED] == true

    suspend fun setOnlineConsent(granted: Boolean) {
        context.kawaDataStore.edit {
            it[KEY_ONLINE_CONSENT] = granted
            it[KEY_ONLINE_CONSENT_ASKED] = true
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.kawaDataStore.edit { it[KEY_DARK_MODE] = enabled }
    }

    suspend fun startSession(token: String) {
        context.kawaDataStore.edit { it[KEY_SESSION] = token }
    }

    suspend fun clearSession() {
        context.kawaDataStore.edit { it.remove(KEY_SESSION) }
    }

    private fun Preferences.toAccount(): StoredAccount? {
        val id = this[KEY_USER_ID] ?: return null
        return StoredAccount(
            id = id,
            fullName = this[KEY_USER_NAME].orEmpty(),
            phone = this[KEY_USER_PHONE].orEmpty(),
            district = this[KEY_USER_DISTRICT].orEmpty(),
            farmSizeAcres = this[KEY_FARM_SIZE] ?: 0f,
            coffeeVariety = this[KEY_VARIETY].orEmpty(),
        )
    }
}
