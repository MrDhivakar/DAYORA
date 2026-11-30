package online.dhiva404.dayora.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SecurityPreferences(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PATTERN_HASH = stringPreferencesKey("pattern_hash")
        val PATTERN_SALT = stringPreferencesKey("pattern_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_MILLIS = longPreferencesKey("auto_lock_millis")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val THEME = stringPreferencesKey("theme")
    }

    val onboardingComplete: Flow<Boolean> = dataStore.data.map { it[Keys.ONBOARDING_COMPLETE] ?: false }
    val passwordHash: Flow<String?> = dataStore.data.map { it[Keys.PASSWORD_HASH] }
    val passwordSalt: Flow<String?> = dataStore.data.map { it[Keys.PASSWORD_SALT] }
    val pinHash: Flow<String?> = dataStore.data.map { it[Keys.PIN_HASH] }
    val pinSalt: Flow<String?> = dataStore.data.map { it[Keys.PIN_SALT] }
    val patternHash: Flow<String?> = dataStore.data.map { it[Keys.PATTERN_HASH] }
    val patternSalt: Flow<String?> = dataStore.data.map { it[Keys.PATTERN_SALT] }
    val biometricEnabled: Flow<Boolean> = dataStore.data.map { it[Keys.BIOMETRIC_ENABLED] ?: false }
    val autoLockMillis: Flow<Long> = dataStore.data.map { it[Keys.AUTO_LOCK_MILLIS] ?: 0L }
    val displayName: Flow<String> = dataStore.data.map { it[Keys.DISPLAY_NAME] ?: "" }
    val theme: Flow<String> = dataStore.data.map { it[Keys.THEME] ?: "system" }

    suspend fun completeOnboarding() { dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = true } }
    suspend fun savePassword(hash: String, salt: String) {
        dataStore.edit { it[Keys.PASSWORD_HASH] = hash; it[Keys.PASSWORD_SALT] = salt }
    }
    suspend fun savePin(hash: String, salt: String) {
        dataStore.edit { it[Keys.PIN_HASH] = hash; it[Keys.PIN_SALT] = salt }
    }
    suspend fun savePattern(hash: String, salt: String) {
        dataStore.edit { it[Keys.PATTERN_HASH] = hash; it[Keys.PATTERN_SALT] = salt }
    }
    suspend fun setBiometricEnabled(enabled: Boolean) { dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled } }
    suspend fun setAutoLockMillis(millis: Long) { dataStore.edit { it[Keys.AUTO_LOCK_MILLIS] = millis } }
    suspend fun setDisplayName(name: String) { dataStore.edit { it[Keys.DISPLAY_NAME] = name } }
    suspend fun setTheme(theme: String) { dataStore.edit { it[Keys.THEME] = theme } }
}