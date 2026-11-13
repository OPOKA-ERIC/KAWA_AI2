package com.kawaai.app.data.auth

import com.kawaai.app.core.datastore.KawaPreferences
import com.kawaai.app.core.datastore.StoredAccount
import com.kawaai.app.domain.model.User
import com.kawaai.app.domain.repository.AuthRepository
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
 */
@Singleton
class LocalAuthRepository @Inject constructor(
    private val preferences: KawaPreferences,
) : AuthRepository {

    override suspend fun login(identifier: String, secret: String): Result<User> =
        withContext(Dispatchers.Default) {
            val account = preferences.accountOnce()
                ?: return@withContext Result.failure(
                    IllegalStateException("No account found on this device. Please register first.")
                )
            val phone = normalisePhone(identifier)
            if (account.phone != phone) {
                return@withContext Result.failure(
                    IllegalArgumentException("That phone number does not match the saved account.")
                )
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
            Result.success(account.toUser())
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
        Result.success(account.toUser())
    }

    override suspend fun logout() {
        preferences.clearSession()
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
}
