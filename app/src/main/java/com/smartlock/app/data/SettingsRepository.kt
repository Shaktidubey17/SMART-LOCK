package com.smartlock.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.smartlock.app.security.ThrottlePolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { DARK, LIGHT }

enum class AuthMethod(val key: String) {
    PIN("pin"),
    PATTERN("pattern"),
    SIGNATURE("signature"),
    FINGERPRINT("fingerprint"),
    VOICE("voice");

    companion object {
        fun fromKey(key: String?): AuthMethod = entries.firstOrNull { it.key == key } ?: PIN
    }
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val vibration: Boolean = true,
    val sound: Boolean = false,
    val freeAttempts: Int = ThrottlePolicy.DEFAULT_FREE_ATTEMPTS,
    val defaultAuth: AuthMethod = AuthMethod.PIN,
    val fingerprintEnabled: Boolean = true,
    val patternEnabled: Boolean = true,
    val signatureEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val signatureTolerance: Float = 0.5f,
    val appLockAuth: AuthMethod = AuthMethod.PIN
)

/** Failed-attempt state shared by every authentication method. */
data class FailureState(val failures: Int = 0, val lockoutUntilMillis: Long = 0L)

/**
 * Non-secret preferences stored in DataStore. Secrets never live here; see [SecureVault].
 */
class SettingsRepository(private val store: DataStore<Preferences>) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SOUND = booleanPreferencesKey("sound")
        val FREE_ATTEMPTS = intPreferencesKey("free_attempts")
        val DEFAULT_AUTH = stringPreferencesKey("default_auth")
        val FINGERPRINT_ENABLED = booleanPreferencesKey("fingerprint_enabled")
        val PATTERN_ENABLED = booleanPreferencesKey("pattern_enabled")
        val SIGNATURE_ENABLED = booleanPreferencesKey("signature_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val SIGNATURE_TOLERANCE = floatPreferencesKey("signature_tolerance")
        val APP_LOCK_AUTH = stringPreferencesKey("app_lock_auth")
        val FAILURES = intPreferencesKey("failures")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until")
    }

    val settings: Flow<AppSettings> = store.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            AppSettings(
                theme = if (p[Keys.THEME] == ThemeMode.LIGHT.name) ThemeMode.LIGHT else ThemeMode.DARK,
                vibration = p[Keys.VIBRATION] ?: true,
                sound = p[Keys.SOUND] ?: false,
                freeAttempts = ThrottlePolicy.clampFreeAttempts(p[Keys.FREE_ATTEMPTS] ?: ThrottlePolicy.DEFAULT_FREE_ATTEMPTS),
                defaultAuth = AuthMethod.fromKey(p[Keys.DEFAULT_AUTH]),
                fingerprintEnabled = p[Keys.FINGERPRINT_ENABLED] ?: true,
                patternEnabled = p[Keys.PATTERN_ENABLED] ?: true,
                signatureEnabled = p[Keys.SIGNATURE_ENABLED] ?: true,
                voiceEnabled = p[Keys.VOICE_ENABLED] ?: true,
                signatureTolerance = (p[Keys.SIGNATURE_TOLERANCE] ?: 0.5f).coerceIn(0f, 1f),
                appLockAuth = AuthMethod.fromKey(p[Keys.APP_LOCK_AUTH])
            )
        }

    val failureState: Flow<FailureState> = store.data
        .catch { emit(emptyPreferences()) }
        .map { p -> FailureState(p[Keys.FAILURES] ?: 0, p[Keys.LOCKOUT_UNTIL] ?: 0L) }

    suspend fun currentSettings(): AppSettings = settings.first()
    suspend fun currentFailureState(): FailureState = failureState.first()

    suspend fun setTheme(mode: ThemeMode) = store.edit { it[Keys.THEME] = mode.name }
    suspend fun setVibration(enabled: Boolean) = store.edit { it[Keys.VIBRATION] = enabled }
    suspend fun setSound(enabled: Boolean) = store.edit { it[Keys.SOUND] = enabled }
    suspend fun setFreeAttempts(value: Int) =
        store.edit { it[Keys.FREE_ATTEMPTS] = ThrottlePolicy.clampFreeAttempts(value) }
    suspend fun setDefaultAuth(method: AuthMethod) = store.edit { it[Keys.DEFAULT_AUTH] = method.key }
    suspend fun setFingerprintEnabled(enabled: Boolean) = store.edit { it[Keys.FINGERPRINT_ENABLED] = enabled }
    suspend fun setPatternEnabled(enabled: Boolean) = store.edit { it[Keys.PATTERN_ENABLED] = enabled }
    suspend fun setSignatureEnabled(enabled: Boolean) = store.edit { it[Keys.SIGNATURE_ENABLED] = enabled }
    suspend fun setVoiceEnabled(enabled: Boolean) = store.edit { it[Keys.VOICE_ENABLED] = enabled }
    suspend fun setSignatureTolerance(value: Float) =
        store.edit { it[Keys.SIGNATURE_TOLERANCE] = value.coerceIn(0f, 1f) }
    suspend fun setAppLockAuth(method: AuthMethod) = store.edit { it[Keys.APP_LOCK_AUTH] = method.key }

    suspend fun recordFailure(failures: Int, lockoutUntilMillis: Long) = store.edit {
        it[Keys.FAILURES] = failures
        it[Keys.LOCKOUT_UNTIL] = lockoutUntilMillis
    }

    suspend fun clearFailures() = store.edit {
        it.remove(Keys.FAILURES)
        it.remove(Keys.LOCKOUT_UNTIL)
    }
}
