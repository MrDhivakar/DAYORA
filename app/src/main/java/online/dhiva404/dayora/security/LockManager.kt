package online.dhiva404.dayora.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import online.dhiva404.dayora.data.SecurityPreferences

class LockManager(
    private val prefs: SecurityPreferences,
    private val keystore: KeystoreManager
) {
    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked

    private var lastBackgroundAt = 0L
    private var failedAttempts = 0
    private var lockoutUntil = 0L
    private var skipNextLock = false

    /** Call right before launching a system picker so returning from it does not re-lock the app. */
    fun skipNextLock() { skipNextLock = true }

    suspend fun isPasswordConfigured(): Boolean = prefs.passwordHash.first() != null
    suspend fun isPinConfigured(): Boolean = prefs.pinHash.first() != null
    suspend fun isPatternConfigured(): Boolean = prefs.patternHash.first() != null
    suspend fun isBiometricEnabled(): Boolean = prefs.biometricEnabled.first()

    fun lock() { _isLocked.value = true }
    fun unlock() {
        _isLocked.value = false
        failedAttempts = 0
        lockoutUntil = 0
    }

    suspend fun verifyPassword(password: String): Boolean {
        val salt = prefs.passwordSalt.first() ?: return false
        val hash = prefs.passwordHash.first() ?: return false
        return PasswordHasher.verify(password, salt, hash)
    }

    suspend fun verifyPin(pin: String): Boolean {
        val salt = prefs.pinSalt.first() ?: return false
        val hash = prefs.pinHash.first() ?: return false
        return PasswordHasher.verify(pin, salt, hash)
    }

    suspend fun verifyPattern(pattern: String): Boolean {
        val salt = prefs.patternSalt.first() ?: return false
        val hash = prefs.patternHash.first() ?: return false
        return PasswordHasher.verify(pattern, salt, hash)
    }

    suspend fun recordFailedAttempt(): Long {
        failedAttempts++
        if (failedAttempts >= 5) {
            val penalty = 30_000L * (failedAttempts - 4)
            lockoutUntil = System.currentTimeMillis() + penalty
        }
        return lockoutUntil
    }

    fun remainingLockoutMillis(): Long =
        (lockoutUntil - System.currentTimeMillis()).coerceAtLeast(0)

    fun onAppBackgrounded() { lastBackgroundAt = System.currentTimeMillis() }

    suspend fun shouldLockOnForeground(): Boolean {
        if (skipNextLock) {
            skipNextLock = false
            return false
        }
        val timeout = prefs.autoLockMillis.first()
        if (timeout == 0L) return true
        val elapsed = System.currentTimeMillis() - lastBackgroundAt
        return elapsed >= timeout
    }

    suspend fun savePassword(password: String) {
        val salt = PasswordHasher.generateSalt()
        prefs.savePassword(PasswordHasher.hash(password, salt), salt)
    }

    suspend fun savePin(pin: String) {
        val salt = PasswordHasher.generateSalt()
        prefs.savePin(PasswordHasher.hash(pin, salt), salt)
    }

    suspend fun savePattern(pattern: String) {
        val salt = PasswordHasher.generateSalt()
        prefs.savePattern(PasswordHasher.hash(pattern, salt), salt)
    }
}
