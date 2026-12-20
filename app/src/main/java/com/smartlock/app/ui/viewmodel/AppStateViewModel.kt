package com.smartlock.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartlock.app.AppContainer
import com.smartlock.app.data.AppSettings
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.data.ThemeMode
import com.smartlock.app.data.FailureState
import com.smartlock.app.security.ThrottlePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Which secrets are enrolled. Refreshed from the vault; the values themselves are never exposed. */
data class Enrollment(
    val pin: Boolean = false,
    val pattern: Boolean = false,
    val voice: Boolean = false,
    val signature: Boolean = false,
    val recoveryPin: Boolean = false
) {
    val count: Int get() = listOf(pin, pattern, voice, signature).count { it }
}

data class SecuritySnapshot(
    val settings: AppSettings = AppSettings(),
    val enrollment: Enrollment = Enrollment(),
    val failures: Int = 0,
    val cooldownSeconds: Long = 0L
) {
    /** 0..100. Rewards a PIN, a recovery PIN and a second method; penalises an active cooldown. */
    val healthScore: Int
        get() {
            var score = 0
            if (enrollment.pin) score += 40
            if (enrollment.recoveryPin) score += 25
            if (enrollment.count >= 2) score += 20
            if (settings.fingerprintEnabled) score += 5
            if (failures == 0) score += 10
            if (cooldownSeconds > 0) score -= 20
            return score.coerceIn(0, 100)
        }
}

/**
 * Shared state for dashboard, Screen Lock, Security Center, Recovery, Permissions and Settings.
 * Holds no secrets; it reads only enrolment flags and non-secret preferences.
 */
class AppStateViewModel(private val container: AppContainer) : ViewModel() {

    private val _enrollment = MutableStateFlow(Enrollment())

    private val ticker: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }

    val snapshot: StateFlow<SecuritySnapshot> = combine(
        container.settings.settings,
        container.settings.failureState,
        _enrollment,
        ticker
    ) { settings: AppSettings, failure: FailureState, enrollment: Enrollment, now: Long ->
        SecuritySnapshot(
            settings = settings,
            enrollment = enrollment,
            failures = failure.failures,
            cooldownSeconds = ((failure.lockoutUntilMillis - now).coerceAtLeast(0L) + 999) / 1000
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SecuritySnapshot())

    init {
        refreshEnrollment()
    }

    fun refreshEnrollment() {
        viewModelScope.launch(Dispatchers.Default) {
            _enrollment.value = Enrollment(
                pin = container.auth.hasPin(),
                pattern = container.auth.hasPattern(),
                voice = container.auth.hasVoice(),
                signature = container.auth.hasSignature(),
                recoveryPin = container.auth.hasRecoveryPin()
            )
        }
    }

    fun setTheme(mode: ThemeMode) = launch { container.settings.setTheme(mode) }
    fun setVibration(enabled: Boolean) = launch { container.settings.setVibration(enabled) }
    fun setSound(enabled: Boolean) = launch { container.settings.setSound(enabled) }
    fun setFreeAttempts(value: Int) = launch { container.settings.setFreeAttempts(value) }
    fun setDefaultAuth(method: AuthMethod) = launch { container.settings.setDefaultAuth(method) }
    fun setFingerprintEnabled(enabled: Boolean) = launch { container.settings.setFingerprintEnabled(enabled) }
    fun setPatternEnabled(enabled: Boolean) = launch { container.settings.setPatternEnabled(enabled) }
    fun setSignatureEnabled(enabled: Boolean) = launch { container.settings.setSignatureEnabled(enabled) }
    fun setVoiceEnabled(enabled: Boolean) = launch { container.settings.setVoiceEnabled(enabled) }

    /**
     * Removes every stored secret. Only callable after the recovery PIN was verified on the
     * recovery screen; there is no other path into this function.
     */
    fun performAuthenticatedReset(onDone: () -> Unit) {
        viewModelScope.launch {
            container.auth.wipeAllSecrets()
            refreshEnrollment()
            onDone()
        }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AppStateViewModel(container) }
        }

        val MAX_FREE_ATTEMPTS = ThrottlePolicy.MAX_FREE_ATTEMPTS
        val MIN_FREE_ATTEMPTS = ThrottlePolicy.MIN_FREE_ATTEMPTS
    }
}
