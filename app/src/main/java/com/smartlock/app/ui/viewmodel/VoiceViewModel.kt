package com.smartlock.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartlock.app.AppContainer
import com.smartlock.app.security.VoiceMatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class VoiceMode { ENROLL, VERIFY }

enum class VoicePhase { IDLE, LISTENING, PROCESSING, SUCCESS, FAILURE, UNAVAILABLE }

enum class VoiceMessage {
    READY, SAMPLE_SAVED, MISMATCH, TOO_SHORT, SAVED, NOT_HEARD, NO_MATCH, NOT_SET, COOLDOWN, UNAVAILABLE
}

data class VoiceUiState(
    val mode: VoiceMode = VoiceMode.VERIFY,
    val phase: VoicePhase = VoicePhase.IDLE,
    val message: VoiceMessage = VoiceMessage.READY,
    val samples: List<String> = emptyList(),
    val cooldownSeconds: Long = 0L,
    val finished: Boolean = false,
    val hasPassphrase: Boolean = false
)

/**
 * Voice Lock logic. Speech recognition itself is handled by [com.smartlock.app.auth.VoiceRecognizerController];
 * this view model receives the recognised text and applies enrolment and verification rules.
 *
 * Voice verification compares recognised words only. It is not speaker identification.
 */
class VoiceViewModel(
    private val container: AppContainer,
    private val mode: VoiceMode
) : ViewModel() {

    private var cooldownJob: Job? = null

    private val _state = MutableStateFlow(VoiceUiState(mode = mode))
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val has = container.auth.hasVoice()
            _state.value = _state.value.copy(
                hasPassphrase = has,
                message = if (mode == VoiceMode.VERIFY && !has) VoiceMessage.NOT_SET else VoiceMessage.READY
            )
            refreshCooldown()
        }
    }

    /** Called when the recogniser starts listening (user has pressed the record button). */
    fun onListeningStarted() {
        val current = _state.value
        if (current.finished || current.cooldownSeconds > 0) return
        _state.value = current.copy(phase = VoicePhase.LISTENING)
    }

    fun onRecogniserUnavailable() {
        _state.value = _state.value.copy(phase = VoicePhase.UNAVAILABLE, message = VoiceMessage.UNAVAILABLE)
    }

    fun onRecognitionFailed() {
        _state.value = _state.value.copy(phase = VoicePhase.FAILURE, message = VoiceMessage.NOT_HEARD)
    }

    /** Called with the best recognised transcript for one utterance. */
    fun onRecognised(transcript: String) {
        val current = _state.value
        if (current.finished) return
        _state.value = current.copy(phase = VoicePhase.PROCESSING)

        viewModelScope.launch {
            when (mode) {
                VoiceMode.ENROLL -> enrollSample(transcript)
                VoiceMode.VERIFY -> verify(transcript)
            }
        }
    }

    private fun enrollSample(transcript: String) {
        val normalised = VoiceMatcher.normalise(transcript)
        if (!VoiceMatcher.isAcceptablePassphrase(normalised)) {
            _state.value = _state.value.copy(phase = VoicePhase.FAILURE, message = VoiceMessage.TOO_SHORT)
            return
        }
        val samples = _state.value.samples + normalised
        if (samples.size < VoiceMatcher.ENROLLMENT_SAMPLES) {
            _state.value = _state.value.copy(
                phase = VoicePhase.SUCCESS,
                message = VoiceMessage.SAMPLE_SAVED,
                samples = samples
            )
            return
        }
        viewModelScope.launch {
            if (VoiceMatcher.samplesAgree(samples) && container.auth.setVoicePassphrase(samples)) {
                _state.value = _state.value.copy(
                    phase = VoicePhase.SUCCESS,
                    message = VoiceMessage.SAVED,
                    samples = emptyList(),
                    finished = true,
                    hasPassphrase = true
                )
            } else {
                _state.value = _state.value.copy(
                    phase = VoicePhase.FAILURE,
                    message = VoiceMessage.MISMATCH,
                    samples = emptyList()
                )
            }
        }
    }

    private suspend fun verify(transcript: String) {
        val remaining = container.auth.cooldownRemainingMillis()
        if (remaining > 0) {
            _state.value = _state.value.copy(phase = VoicePhase.FAILURE, message = VoiceMessage.COOLDOWN)
            refreshCooldown()
            return
        }
        if (container.auth.verifyVoice(transcript)) {
            container.auth.recordSuccess()
            _state.value = _state.value.copy(phase = VoicePhase.SUCCESS, message = VoiceMessage.READY, finished = true)
        } else {
            val cooldown = container.auth.recordFailure()
            _state.value = _state.value.copy(
                phase = VoicePhase.FAILURE,
                message = if (cooldown > 0) VoiceMessage.COOLDOWN else VoiceMessage.NO_MATCH
            )
            refreshCooldown()
        }
    }

    /** Discards any partial enrolment samples. */
    fun resetEnrollment() {
        _state.value = _state.value.copy(samples = emptyList(), phase = VoicePhase.IDLE, message = VoiceMessage.READY)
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
            if (_state.value.message == VoiceMessage.COOLDOWN) {
                _state.value = _state.value.copy(message = VoiceMessage.READY, phase = VoicePhase.IDLE)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, mode: VoiceMode) = viewModelFactory {
            initializer { VoiceViewModel(container, mode) }
        }
    }
}
