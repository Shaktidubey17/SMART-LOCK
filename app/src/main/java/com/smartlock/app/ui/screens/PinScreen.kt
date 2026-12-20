package com.smartlock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.ui.components.DynamicKeypadGrid
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.PinBoxes
import com.smartlock.app.ui.components.SecurityShield
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlSuccess
import com.smartlock.app.ui.viewmodel.PinMessage
import com.smartlock.app.ui.viewmodel.PinPurpose
import com.smartlock.app.ui.viewmodel.PinStage
import com.smartlock.app.ui.viewmodel.PinViewModel
import com.smartlock.app.ui.viewmodel.PinUiState

/**
 * Dynamic PIN screen. Used for creating, verifying and changing the PIN, for the recovery PIN,
 * and as the fallback inside App Lock. The layout reshuffles after every accepted digit.
 */
@Composable
fun PinScreen(
    purpose: PinPurpose,
    vibrationEnabled: Boolean,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val container = appContainer()
    val vm: PinViewModel = viewModel(factory = PinViewModel.factory(container, purpose))
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    PinContent(
        title = pinTitle(purpose, state.stage),
        state = state,
        vibrationEnabled = vibrationEnabled,
        onCell = vm::onCellTapped,
        onDelete = vm::onDelete,
        onClear = vm::onClear,
        onBack = onBack
    )
}

/** Stateless content so it can be shared with the App Lock gate and previewed. */
@Composable
fun PinContent(
    title: String,
    state: PinUiState,
    vibrationEnabled: Boolean,
    onCell: (Int) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(state.acceptedCount) {
        if (state.acceptedCount > 0 && vibrationEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    LaunchedEffect(state.wrongCount) {
        if (state.wrongCount > 0 && vibrationEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val inputLocked = state.busy || state.cooldownSeconds > 0L || state.notSet || state.finished
    val messageText = messageText(state.message, state.cooldownSeconds)
    val messageColor = when (state.message) {
        PinMessage.WRONG, PinMessage.MISMATCH, PinMessage.COOLDOWN, PinMessage.NOT_SET, PinMessage.RECOVERY_NOT_SET -> SlError
        PinMessage.SAVED, PinMessage.VERIFIED -> SlSuccess
        else -> SlTextSecondary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        }
        Spacer(Modifier.height(12.dp))
        SecurityShield(active = !state.notSet, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = messageText,
            color = messageColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        PinBoxes(
            entered = state.entered.size,
            total = 4,
            error = messageColor == SlError
        )
        Spacer(Modifier.height(24.dp))

        if (!state.notSet) {
            DynamicKeypadGrid(
                layout = state.layout,
                enabled = !inputLocked,
                onCell = onCell
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NeonOutlinedButton(
                    text = stringResource(R.string.common_clear),
                    onClick = onClear,
                    enabled = !inputLocked && state.entered.isNotEmpty()
                )
                NeonOutlinedButton(
                    text = stringResource(R.string.common_delete),
                    onClick = onDelete,
                    enabled = !inputLocked && state.entered.isNotEmpty()
                )
            }
        }
    }
}

@Composable
private fun pinTitle(purpose: PinPurpose, stage: PinStage): String = when (purpose) {
    PinPurpose.CREATE -> if (stage == PinStage.CONFIRM) stringResource(R.string.pin_setup_confirm) else stringResource(R.string.pin_setup_enter)
    PinPurpose.VERIFY -> stringResource(R.string.pin_title)
    PinPurpose.CHANGE -> when (stage) {
        PinStage.CURRENT -> stringResource(R.string.pin_current_prompt)
        PinStage.NEW -> stringResource(R.string.pin_setup_enter)
        PinStage.CONFIRM -> stringResource(R.string.pin_setup_confirm)
    }
    PinPurpose.RECOVERY_SETUP -> if (stage == PinStage.CONFIRM) stringResource(R.string.pin_setup_confirm) else stringResource(R.string.recovery_pin_label)
    PinPurpose.RECOVERY_VERIFY -> stringResource(R.string.recovery_title)
}

@Composable
private fun messageText(message: PinMessage, cooldownSeconds: Long): String = when (message) {
    PinMessage.HINT -> stringResource(R.string.pin_verify_prompt)
    PinMessage.WRONG -> stringResource(R.string.pin_wrong)
    PinMessage.MISMATCH -> stringResource(R.string.pin_setup_mismatch)
    PinMessage.SAVED -> stringResource(R.string.pin_setup_done)
    PinMessage.VERIFIED -> stringResource(R.string.pin_unlocked)
    PinMessage.NOT_SET -> stringResource(R.string.pin_not_set)
    PinMessage.RECOVERY_NOT_SET -> stringResource(R.string.recovery_pin_not_set)
    PinMessage.COOLDOWN -> stringResource(R.string.pin_cooldown, formatSeconds(cooldownSeconds))
}

fun formatSeconds(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    return if (s >= 60) "${s / 60}m ${s % 60}s" else "${s}s"
}

/** Resolves the app container from the Application so screens and activities share one set of repositories. */
@Composable
fun appContainer(): com.smartlock.app.AppContainer =
    (LocalContext.current.applicationContext as com.smartlock.app.SmartLockApp).container
