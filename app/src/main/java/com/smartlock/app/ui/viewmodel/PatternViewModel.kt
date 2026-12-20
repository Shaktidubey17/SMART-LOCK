package com.smartlock.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartlock.app.AppContainer
import com.smartlock.app.security.PatternLogic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PatternMode { CREATE, VERIFY }

enum class PatternMessage { DRAW_NEW, DRAW_CONFIRM, TOO_SHORT, MISMATCH, SAVED, VERIFY, WRONG, CORRECT, NOT_SET, COOLDOWN }

data class PatternUiState(
    val step: Int = 0,
    val message: PatternMessage = PatternMessage.DRAW_NEW,
    val cooldownSeconds: Long = 0L,
    val wrongCount: Int = 0,
    val finished: Boolean = false,
    val notSet: Boolean = false
)

class PatternViewModel(
    private val container: AppContainer,
    private val mode: PatternMode
) : ViewModel() {

    private var pending: List<Int>? = null
    private var cooldownJob: Job? = null

    private val _state = MutableStateFlow(
        PatternUiState(
            message = if (mode == PatternMode.CREATE) PatternMessage.DRAW_NEW else PatternMessage.VERIFY
        )
    )
    val state: StateFlow<PatternUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            if (mode == PatternMode.VERIFY && !container.auth.hasPattern()) {
                _state.value = _state.value.copy(notSet = true, message = PatternMessage.NOT_SET)
            }
            refreshCooldown()
        }
    }

    /** Called when the user lifts their finger after drawing. [sequence] holds dot indices 0..8. */
    fun onPatternDrawn(sequence: List<Int>) {
        val current = _state.value
        if (current.finished || current.notSet || current.cooldownSeconds > 0) return

        if (!PatternLogic.isValid(sequence)) {
            _state.value = current.copy(message = PatternMessage.TOO_SHORT)
            return
        }

        viewModelScope.launch {
            when (mode) {
                PatternMode.CREATE -> handleCreate(sequence)
                PatternMode.VERIFY -> handleVerify(sequence)
            }
        }
    }

    private suspend fun handleCreate(sequence: List<Int>) {
        val first = pending
        if (first == null) {
            pending = sequence
            _state.value = _state.value.copy(step = 1, message = PatternMessage.DRAW_CONFIRM)
        } else if (first == sequence) {
            container.auth.setPattern(sequence)
            pending = null
            container.auth.recordSuccess()
            _state.value = _state.value.copy(finished = true, message = PatternMessage.SAVED)
        } else {
            pending = null
            _state.value = _state.value.copy(step = 0, message = PatternMessage.MISMATCH)
        }
    }

    private suspend fun handleVerify(sequence: List<Int>) {
        val remaining = container.auth.cooldownRemainingMillis()
        if (remaining > 0) {
            _state.value = _state.value.copy(message = PatternMessage.COOLDOWN)
            refreshCooldown()
            return
        }
        if (container.auth.verifyPattern(sequence)) {
            container.auth.recordSuccess()
            _state.value = _state.value.copy(finished = true, message = PatternMessage.CORRECT)
        } else {
            val cooldown = container.auth.recordFailure()
            _state.value = _state.value.copy(
                message = if (cooldown > 0) PatternMessage.COOLDOWN else PatternMessage.WRONG,
                wrongCount = _state.value.wrongCount + 1
            )
            refreshCooldown()
        }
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
            if (_state.value.message == PatternMessage.COOLDOWN) {
                _state.value = _state.value.copy(message = PatternMessage.VERIFY)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, mode: PatternMode) = viewModelFactory {
            initializer { PatternViewModel(container, mode) }
        }
    }
}
