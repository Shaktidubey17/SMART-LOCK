package com.smartlock.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlock.app.R
import com.smartlock.app.auth.BiometricHelper
import com.smartlock.app.data.AppSettings
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SecurityShield
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.PinPurpose
import com.smartlock.app.ui.viewmodel.PatternMode
import com.smartlock.app.ui.viewmodel.SignatureMode
import com.smartlock.app.ui.viewmodel.VoiceMode
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

/**
 * Shared unlock chooser used by the app-level gate and by the per-app gate.
 *
 * [allowed] lists the methods the caller will accept, in priority order. Only methods that are
 * both enrolled and enabled in Settings are shown. The dynamic PIN is always offered as a fallback
 * when it is set up, so the user is never stuck if a biometric or voice check fails.
 */
@Composable
fun UnlockFlow(
    title: String,
    allowed: List<AuthMethod>,
    onUnlocked: () -> Unit,
    onNothingAvailable: () -> Unit
) {
    val container = appContainer()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    var available by remember { mutableStateOf<List<AuthMethod>?>(null) }
    var chosen by remember { mutableStateOf<AuthMethod?>(null) }

    LaunchedEffect(allowed, settings) {
        val list = allowed.filter { method -> isUsable(container, settings, method) }.distinct().toMutableList()
        if (list.isEmpty() && container.auth.hasPin()) list.add(AuthMethod.PIN)
        available = list
        if (list.isEmpty()) onNothingAvailable()
        else if (chosen == null && list.size == 1) chosen = list.first()
    }

    val list = available
    when {
        list == null -> Spacer(Modifier.fillMaxSize())
        list.isEmpty() -> Unit
        chosen != null -> UnlockMethodScreen(
            method = chosen!!,
            onUnlocked = onUnlocked,
            onBack = { chosen = null },
            onUsePin = { chosen = AuthMethod.PIN }
        )
        else -> UnlockChooser(title = title, methods = list, onPick = { chosen = it })
    }
}

private suspend fun isUsable(
    container: com.smartlock.app.AppContainer,
    settings: AppSettings,
    method: AuthMethod
): Boolean = when (method) {
    AuthMethod.PIN -> container.auth.hasPin()
    AuthMethod.PATTERN -> settings.patternEnabled && container.auth.hasPattern()
    AuthMethod.SIGNATURE -> settings.signatureEnabled && container.auth.hasSignature()
    AuthMethod.VOICE -> settings.voiceEnabled && container.auth.hasVoice()
    AuthMethod.FINGERPRINT -> settings.fingerprintEnabled
}

@Composable
private fun UnlockChooser(title: String, methods: List<AuthMethod>, onPick: (AuthMethod) -> Unit) {
    val container = appContainer()
    val vibration by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        SecurityShield()
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.unlock_choose), color = SlTextSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        methods.forEach { method ->
            NeonOutlinedButton(
                text = labelFor(method),
                onClick = { onPick(method) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun UnlockMethodScreen(
    method: AuthMethod,
    onUnlocked: () -> Unit,
    onBack: () -> Unit,
    onUsePin: () -> Unit
) {
    when (method) {
        AuthMethod.PIN -> PinScreen(
            purpose = PinPurpose.VERIFY,
            vibrationEnabled = true,
            onDone = onUnlocked,
            onBack = onBack
        )
        AuthMethod.PATTERN -> PatternScreen(mode = PatternMode.VERIFY, onDone = onUnlocked, onBack = onBack)
        AuthMethod.SIGNATURE -> SignatureScreen(mode = SignatureMode.VERIFY, onDone = onUnlocked, onBack = onBack)
        AuthMethod.VOICE -> VoiceScreen(mode = VoiceMode.VERIFY, onDone = onUnlocked, onBack = onBack, onUsePin = onUsePin)
        AuthMethod.FINGERPRINT -> FingerprintUnlock(onUnlocked = onUnlocked, onBack = onBack, onUsePin = onUsePin)
    }
}

/** Fingerprint unlock. The system sheet opens straight away; the PIN fallback is always visible. */
@Composable
private fun FingerprintUnlock(onUnlocked: () -> Unit, onBack: () -> Unit, onUsePin: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var message by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }

    fun startPrompt() {
        val host = activity ?: run {
            message = context.getString(R.string.fingerprint_unsupported)
            failed = true
            return
        }
        BiometricHelper.prompt(
            activity = host,
            title = context.getString(R.string.fingerprint_prompt_title),
            subtitle = context.getString(R.string.fingerprint_prompt_subtitle),
            negativeText = context.getString(R.string.unlock_use_pin),
            onSuccess = onUnlocked,
            onFailure = { failure ->
                failed = true
                message = when (failure) {
                    BiometricHelper.Failure.LOCKOUT -> context.getString(R.string.fingerprint_lockout)
                    BiometricHelper.Failure.CANCELLED -> context.getString(R.string.unlock_choose)
                    else -> context.getString(R.string.fingerprint_failed)
                }
            }
        )
    }

    LaunchedEffect(Unit) { startPrompt() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        SecurityShield()
        Text(stringResource(R.string.unlock_use_fingerprint), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))
        message?.let { Text(it, color = if (failed) SlError else SlTextSecondary, textAlign = TextAlign.Center) }
        Spacer(Modifier.height(18.dp))
        NeonOutlinedButton(text = stringResource(R.string.unlock_use_fingerprint), onClick = { startPrompt() }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        NeonOutlinedButton(text = stringResource(R.string.unlock_use_pin), onClick = onUsePin, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun labelFor(method: AuthMethod): String = when (method) {
    AuthMethod.PIN -> stringResource(R.string.unlock_use_pin)
    AuthMethod.PATTERN -> stringResource(R.string.unlock_use_pattern)
    AuthMethod.SIGNATURE -> stringResource(R.string.unlock_use_signature)
    AuthMethod.VOICE -> stringResource(R.string.unlock_use_voice)
    AuthMethod.FINGERPRINT -> stringResource(R.string.unlock_use_fingerprint)
}
