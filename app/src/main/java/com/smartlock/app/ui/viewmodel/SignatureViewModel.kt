package com.smartlock.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartlock.app.AppContainer
import com.smartlock.app.security.SignatureMatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SignatureMode { ENROLL, VERIFY }

enum class SignatureMessage { DRAW, TOO_SHORT, SAVED, MATCH, MISMATCH, NOT_SET, COOLDOWN, CONFIRM_AGAIN }

data class SignatureUiState(
    val message: SignatureMessage = SignatureMessage.DRAW,
    val tolerance: Float = SignatureMatcher.toleranceFromSlider(0.5f),
    val toleranceSlider: Float = 0.5f,
    val cooldownSeconds: Long = 0L,
    val finished: Boolean = false,
    val hasTemplate: Boolean = false,
    val lastDistance: Float? = null
)

/**
 * Signature enrolment (draw twice, then save) and verification.
 * Strokes are passed in from the canvas as touch-drawn point lists; no images are involved.
 */
class SignatureViewModel(
    private val container: AppContainer,
    private val mode: SignatureMode
) : ViewModel() {

    private var firstAttempt: SignatureMatcher.Template? = null
    private var cooldownJob: Job? = null

    private val _state = MutableStateFlow(SignatureUiState())
    val state: StateFlow<SignatureUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = container.settings.currentSettings()
            val has = container.auth.hasSignature()
            _state.value = _state.value.copy(
                toleranceSlider = settings.signatureTolerance,
                tolerance = SignatureMatcher.toleranceFromSlider(settings.signatureTolerance),
                hasTemplate = has,
                message = if (mode == SignatureMode.VERIFY && !has) SignatureMessage.NOT_SET else SignatureMessage.DRAW
            )
            refreshCooldown()
        }
    }

    fun onToleranceChanged(slider: Float) {
        val clamped = slider.coerceIn(0f, 1f)
        _state.value = _state.value.copy(
            toleranceSlider = clamped,
            tolerance = SignatureMatcher.toleranceFromSlider(clamped)
        )
    }

    fun onToleranceSaved() {
        viewModelScope.launch { container.settings.setSignatureTolerance(_state.value.toleranceSlider) }
    }

    /** Called with the strokes drawn on the canvas. Each stroke is a list of (x, y) pixels. */
    fun onSignatureDrawn(rawStrokes: List<List<SignatureMatcher.Point>>) {
        val current = _state.value
        if (current.finished || current.message == SignatureMessage.NOT_SET || current.cooldownSeconds > 0) return

        val template = SignatureMatcher.buildTemplate(rawStrokes)
        if (template == null) {
            _state.value = current.copy(message = SignatureMessage.TOO_SHORT)
            return
        }

        viewModelScope.launch {
            when (mode) {
                SignatureMode.ENROLL -> enroll(template)
                SignatureMode.VERIFY -> verify(template)
            }
        }
    }

    private suspend fun enroll(template: SignatureMatcher.Template) {
        val first = firstAttempt
        if (first == null) {
            firstAttempt = template
            _state.value = _state.value.copy(message = SignatureMessage.CONFIRM_AGAIN)
            return
        }
        val result = SignatureMatcher.compare(first, template, _state.value.tolerance)
        firstAttempt = null
        if (result.accepted) {
            container.auth.saveSignature(first)
            _state.value = _state.value.copy(message = SignatureMessage.SAVED, finished = true, hasTemplate = true)
        } else {
            _state.value = _state.value.copy(message = SignatureMessage.MISMATCH, lastDistance = result.distance)
        }
    }

    private suspend fun verify(template: SignatureMatcher.Template) {
        val remaining = container.auth.cooldownRemainingMillis()
        if (remaining > 0) {
            _state.value = _state.value.copy(message = SignatureMessage.COOLDOWN)
            refreshCooldown()
            return
        }
        val stored = container.auth.loadSignature()
        if (stored == null) {
            _state.value = _state.value.copy(message = SignatureMessage.NOT_SET, hasTemplate = false)
            return
        }
        val result = SignatureMatcher.compare(stored, template, _state.value.tolerance)
        if (result.accepted) {
            container.auth.recordSuccess()
            _state.value = _state.value.copy(message = SignatureMessage.MATCH, finished = true, lastDistance = result.distance)
        } else {
            val cooldown = container.auth.recordFailure()
            _state.value = _state.value.copy(
                message = if (cooldown > 0) SignatureMessage.COOLDOWN else SignatureMessage.MISMATCH,
                lastDistance = result.distance
            )
            refreshCooldown()
        }
    }

    /** Clears the in-progress first attempt so the user can start the enrolment over. */
    fun restartEnrollment() {
        firstAttempt = null
        _state.value = _state.value.copy(message = SignatureMessage.DRAW)
    }

    private fun refreshCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            while (true) {
                val seconds = (container.auth.cooldownRemainingMillis() + 999) / 1000
                _state.value = _state.value.copy(cooldownSeconds = seconds)
                if (seconds <= 0) break
                delay(1000)
            }
            if (_state.value.message == SignatureMessage.COOLDOWN) {
                _state.value = _state.value.copy(message = SignatureMessage.DRAW)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, mode: SignatureMode) = viewModelFactory {
            initializer { SignatureViewModel(container, mode) }
        }
    }
}
