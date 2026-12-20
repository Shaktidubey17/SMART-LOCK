package com.smartlock.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartlock.app.AppContainer
import com.smartlock.app.security.DynamicKeypad
import com.smartlock.app.security.PinEntryMachine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PinPurpose { CREATE, VERIFY, CHANGE, RECOVERY_SETUP, RECOVERY_VERIFY }

enum class PinStage { CURRENT, NEW, CONFIRM }

/** Messages are symbolic; the screen maps them to localised strings. */
enum class PinMessage { HINT, WRONG, MISMATCH, SAVED, VERIFIED, NOT_SET, COOLDOWN, RECOVERY_NOT_SET }

data class PinUiState(
    val stage: PinStage = PinStage.NEW,
    val layout: List<Int> = DynamicKeypad.generate(),
    val entered: List<Int> = emptyList(),
    val busy: Boolean = false,
    val cooldownSeconds: Long = 0L,
    val message: PinMessage = PinMessage.HINT,
    val wrongCount: Int = 0,
    val acceptedCount: Int = 0,
    val finished: Boolean = false,
    val notSet: Boolean = false
)

/**
 * Drives the Dynamic PIN flows. The keypad state machine lives in [PinEntryMachine]; this class
 * handles storage, throttling and the multi-stage setup.
 */
class PinViewModel(
    private val container: AppContainer,
    private val purpose: PinPurpose
) : ViewModel() {

    private val stages: List<PinStage> = when (purpose) {
        PinPurpose.CREATE -> listOf(PinStage.NEW, PinStage.CONFIRM)
        PinPurpose.VERIFY -> listOf(PinStage.CURRENT)
        PinPurpose.CHANGE -> listOf(PinStage.CURRENT, PinStage.NEW, PinStage.CONFIRM)
        PinPurpose.RECOVERY_SETUP -> listOf(PinStage.NEW, PinStage.CONFIRM)
        PinPurpose.RECOVERY_VERIFY -> listOf(PinStage.CURRENT)
    }

    private val machine = PinEntryMachine()
    private var stageIndex = 0
    private var pendingPin: String? = null
    private var cooldownJob: Job? = null

    private val _state = MutableStateFlow(
        PinUiState(stage = stages.first(), layout = machine.layout)
    )
    val state: StateFlow<PinUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existsForCurrent = when (purpose) {
                PinPurpose.VERIFY, PinPurpose.CHANGE -> container.auth.hasPin()
                PinPurpose.RECOVERY_VERIFY -> container.auth.hasRecoveryPin()
                else -> true
            }
            if (!existsForCurrent) {
                _state.value = _state.value.copy(
                    notSet = true,
                    message = if (purpose == PinPurpose.RECOVERY_VERIFY) PinMessage.RECOVERY_NOT_SET else PinMessage.NOT_SET
                )
            }
            refreshCooldown()
        }
    }

    /** A tap on a visible keypad cell. Taps are ignored during cooldown, verification or after finish. */
    fun onCellTapped(cellIndex: Int) {
        val current = _state.value
        if (current.busy || current.finished || current.cooldownSeconds > 0 || current.notSet) return

        when (val result = machine.tap(cellIndex)) {
            is PinEntryMachine.Attempt.Accepted -> {
                _state.value = snapshot(acceptedBump = true)
            }
            is PinEntryMachine.Attempt.Complete -> {
                _state.value = snapshot(busy = true)
                handleComplete(result.pin)
            }
            PinEntryMachine.Attempt.Ignored -> Unit
        }
    }

    fun onDelete() {
        if (machine.delete()) _state.value = snapshot()
    }

    fun onClear() {
        machine.clear()
        _state.value = snapshot()
    }

    private fun handleComplete(pin: String) {
        viewModelScope.launch {
            val remaining = container.auth.cooldownRemainingMillis()
            if (remaining > 0) {
                machine.reset()
                _state.value = snapshot(message = PinMessage.COOLDOWN)
                refreshCooldown()
                return@launch
            }

            when (stages[stageIndex]) {
                PinStage.CURRENT -> verifyCurrent(pin)
                PinStage.NEW -> {
                    pendingPin = pin
                    advanceStage()
                }
                PinStage.CONFIRM -> confirmNew(pin)
            }
        }
    }

    private suspend fun verifyCurrent(pin: String) {
        val ok = when (purpose) {
            PinPurpose.RECOVERY_VERIFY -> container.auth.verifyRecoveryPin(pin)
            else -> container.auth.verifyPin(pin)
        }
        if (ok) {
            container.auth.recordSuccess()
            if (stageIndex == stages.lastIndex) {
                finish(PinMessage.VERIFIED)
            } else {
                advanceStage()
            }
        } else {
            val cooldown = container.auth.recordFailure()
            machine.reset()
            _state.value = snapshot(
                message = if (cooldown > 0) PinMessage.COOLDOWN else PinMessage.WRONG,
                wrongBump = true
            )
            refreshCooldown()
        }
    }

    private suspend fun confirmNew(pin: String) {
        if (pin == pendingPin) {
            when (purpose) {
                PinPurpose.RECOVERY_SETUP -> container.auth.setRecoveryPin(pin)
                else -> container.auth.setPin(pin)
            }
            pendingPin = null
            container.auth.recordSuccess()
            finish(PinMessage.SAVED)
        } else {
            pendingPin = null
            stageIndex = stages.indexOf(PinStage.NEW)
            machine.reset()
            _state.value = snapshot(message = PinMessage.MISMATCH, wrongBump = true)
        }
    }

    private fun advanceStage() {
        stageIndex++
        machine.reset()
        _state.value = snapshot()
    }

    private fun finish(message: PinMessage) {
        machine.reset()
        _state.value = snapshot(message = message, finished = true)
    }

    /** Ticks the cooldown countdown once per second until attempts are allowed again. */
    private fun refreshCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            while (true) {
                val remainingMs = container.auth.cooldownRemainingMillis()
                val seconds = (remainingMs + 999) / 1000
                _state.value = _state.value.copy(cooldownSeconds = seconds)
                if (seconds <= 0) break
                delay(1000)
            }
            if (_state.value.message == PinMessage.COOLDOWN) {
                _state.value = _state.value.copy(message = PinMessage.HINT)
            }
        }
    }

    /** Builds a new UI snapshot from the machine. Cooldown seconds are preserved. */
    private fun snapshot(
        message: PinMessage? = null,
        busy: Boolean? = null,
        acceptedBump: Boolean = false,
        wrongBump: Boolean = false,
        finished: Boolean? = null
    ): PinUiState {
        val prev = _state.value
        return prev.copy(
            stage = stages[stageIndex],
            layout = machine.layout,
            entered = machine.enteredDigits,
            busy = busy ?: machine.busy,
            message = message ?: if (acceptedBump) PinMessage.HINT else prev.message,
            acceptedCount = if (acceptedBump) prev.acceptedCount + 1 else prev.acceptedCount,
            wrongCount = if (wrongBump) prev.wrongCount + 1 else prev.wrongCount,
            finished = finished ?: prev.finished
        )
    }

    companion object {
        fun factory(container: AppContainer, purpose: PinPurpose) = viewModelFactory {
            initializer { PinViewModel(container, purpose) }
        }
    }
}
