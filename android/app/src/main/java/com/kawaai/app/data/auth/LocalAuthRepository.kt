package com.kawaai.app.data.auth

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.core.datastore.StoredAccount
import com.kawaai.app.core.net.AppSync
import com.kawaai.app.domain.model.User
import com.kawaai.app.domain.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first credentials. The farmer's account and salted credential hash
 * live on the device, so registration and login work with no network.
 * When online mode is configured, auth/profile events are synced to the backend (Supabase DB).
 */
@Singleton
class LocalAuthRepository @Inject constructor(
    private val preferences: KawaPreferences,
    private val appSync: AppSync,
    @ApplicationContext private val context: Context,
) : AuthRepository {

    override suspend fun login(identifier: String, secret: String): Result<User> =
        withContext(Dispatchers.Default) {
            val phone = normalisePhone(identifier)
            val account = preferences.accountOnce()
            if (account == null || account.phone != phone) {
                // Not on this phone (new phone or app reinstalled): check the server account.
                return@withContext loginFromServer(phone, secret, hasLocalAccount = account != null)
            }
            val credentials = preferences.credentialsOnce()
                ?: return@withContext Result.failure(
                    IllegalStateException("This account has no saved PIN or password.")
                )
            if (!PasswordHasher.verify(secret, credentials)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Incorrect PIN or password.")
                )
            }

            preferences.startSession(UUID.randomUUID().toString())
            syncOnline {
                appSync.upsertUser(account.id, account.phone, account.fullName, account.district, account.farmSizeAcres, account.coffeeVariety, preferences.farmPreferencesOnce().language, credentials)
                appSync.event(account.id, "login", mapOf("phone" to account.phone))
            }
            Result.success(account.toUser())
        }

    /** Checks the phone and PIN/password on the server, then restores the account on this phone. */
    private suspend fun loginFromServer(phone: String, secret: String, hasLocalAccount: Boolean): Result<User> {
        val outcome = withContext(Dispatchers.IO) { appSync.login(phone, secret) }
        return when (outcome) {
            is AppSync.LoginOutcome.Found -> {
                val kind = if (secret.length == 4 && secret.all(Char::isDigit)) "pin" else "password"
                val account = StoredAccount(
                    id = outcome.userId,
                    fullName = outcome.fullName,
                    phone = phone,
                    district = outcome.district,
                    farmSizeAcres = outcome.farmSizeAcres,
                    coffeeVariety = outcome.coffeeVariety,
                )
                preferences.saveAccount(account, PasswordHasher.create(secret, kind), startSession = true)
                Result.success(account.toUser())
            }
            AppSync.LoginOutcome.Invalid -> Result.failure(
                IllegalArgumentException(
                    if (hasLocalAccount) "Incorrect PIN or password."
                    else "No account found for this number, or the PIN or password is wrong. New here? Register first."
                )
            )
            AppSync.LoginOutcome.Unreachable -> Result.failure(
                IllegalStateException("Could not reach KawaAI to check your account. Connect to the internet and try again.")
            )
        }
    }

    override suspend fun register(
        email: String,
        password: String,
        fullName: String,
        phone: String,
        district: String,
        farmSizeAcres: Float,
        coffeeVariety: String,
    ): Result<User> = withContext(Dispatchers.Default) {
        if (preferences.accountOnce() != null) {
            return@withContext Result.failure(
                IllegalStateException("An account already exists on this device. Please log in instead.")
            )
        }
        val normalizedPhone = normalisePhone(phone)
        if (normalizedPhone.length !in 9..10) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid Ugandan phone number.")
            )
        }
        if (fullName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter your full name."))
        }
        if (district.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Choose your district."))
        }
        val kind = if (password.length == 4 && password.all(Char::isDigit)) "pin" else "password"
        val credentials = PasswordHasher.create(password, kind)
        val account = StoredAccount(
            id = UUID.randomUUID().toString(),
            fullName = fullName.trim(),
            phone = normalizedPhone,
            district = district.trim(),
            farmSizeAcres = farmSizeAcres,
            coffeeVariety = coffeeVariety,
        )
        preferences.saveAccount(account, credentials, startSession = true)
        syncOnline {
            appSync.upsertUser(account.id, account.phone, account.fullName, account.district, account.farmSizeAcres, account.coffeeVariety, preferences.farmPreferencesOnce().language, credentials)
            appSync.event(account.id, "register", mapOf("phone" to account.phone, "district" to account.district))
        }
        Result.success(account.toUser())
    }

    override suspend fun logout() {
        val id = preferences.accountOnce()?.id
        preferences.clearSession()
        syncOnline { appSync.event(id, "logout") }
    }

    override fun currentUser(): Flow<User?> = preferences.currentUser

    override fun isLoggedIn(): Flow<Boolean> = preferences.isLoggedIn

    override fun hasAccount(): Flow<Boolean> = preferences.account.map { it != null }

    private fun normalisePhone(raw: String): String {
        val digits = raw.filter(Char::isDigit)
        return when {
            digits.startsWith("256") && digits.length >= 12 -> digits.takeLast(9)
            digits.startsWith("0") && digits.length >= 10 -> digits.takeLast(9)
            else -> digits
        }
    }

    private fun StoredAccount.toUser() = User(
        id = id,
        email = phone,
        fullName = fullName,
        phone = phone,
        district = district,
        farmSizeAcres = farmSizeAcres,
        coffeeVariety = coffeeVariety,
    )

    private suspend fun syncOnline(block: suspend () -> Unit) = withContext(Dispatchers.IO) {
        if (!appSync.isConfigured() || !isOnline()) return@withContext
        runCatching { block() }
    }

    private fun isOnline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
