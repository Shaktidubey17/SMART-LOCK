package com.smartlock.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.auth.VoiceRecognizerController
import com.smartlock.app.permissions.PermissionChecker
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.PulseRing
import com.smartlock.app.ui.components.SecurityShield
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlSuccess
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.VoiceMessage
import com.smartlock.app.ui.viewmodel.VoiceMode
import com.smartlock.app.ui.viewmodel.VoicePhase
import com.smartlock.app.ui.viewmodel.VoiceViewModel
import com.smartlock.app.security.VoiceMatcher

@Composable
fun VoiceScreen(
    mode: VoiceMode,
    onDone: () -> Unit,
    onBack: () -> Unit,
    onUsePin: () -> Unit
) {
    val context = LocalContext.current
    val container = appContainer()
    val vm: VoiceViewModel = viewModel(factory = VoiceViewModel.factory(container, mode))
    val state by vm.state.collectAsStateWithLifecycle()

    var micGranted by remember { mutableStateOf(PermissionChecker.hasMicrophone(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        micGranted = PermissionChecker.hasMicrophone(context)
    }

    // The recogniser is created once and only started from a user tap.
    val controller = remember {
        VoiceRecognizerController(
            context = context,
            onListening = { vm.onListeningStarted() },
            onTranscript = { vm.onRecognised(it) },
            onFailure = { _ -> vm.onRecognitionFailed() },
            onUnavailable = { vm.onRecogniserUnavailable() }
        )
    }
    DisposableEffect(Unit) {
        onDispose { controller.stop() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        if (granted) controller.start()
    }

    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    val listening = state.phase == VoicePhase.LISTENING
    val processing = state.phase == VoicePhase.PROCESSING

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack, modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(8.dp))
        SecurityShield(active = micGranted)
        Text(
            stringResource(R.string.voice_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.voice_intro),
            color = SlTextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.permissions_mic), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                StatusPill(
                    text = if (micGranted) stringResource(R.string.common_granted) else stringResource(R.string.common_not_granted),
                    positive = micGranted
                )
            }
            if (!micGranted) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.voice_permission_needed), color = SlTextSecondary, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                NeonOutlinedButton(
                    text = stringResource(R.string.common_continue),
                    onClick = { permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                NeonOutlinedButton(
                    text = stringResource(R.string.common_open_settings),
                    onClick = { context.startActivity(PermissionChecker.appDetailsIntent(context)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Record button. It is the only way listening starts, so the microphone is never used in the background.
        PulseRing(active = listening) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .border(BorderStroke(2.dp, if (listening) SlNeonBlue else SlNeonBlue.copy(alpha = 0.5f)), CircleShape)
                    .background(if (listening) SlNeonBlue.copy(alpha = 0.15f) else Color.Transparent)
                    .clickable(
                        enabled = micGranted && !listening && !processing && !state.finished && state.cooldownSeconds == 0L && state.message != VoiceMessage.NOT_SET,
                        onClick = {
                            if (!micGranted) permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                            else controller.start()
                        }
                    )
            ) {
                Text(
                    text = when {
                        listening -> "●"
                        processing -> "…"
                        else -> "REC"
                    },
                    color = SlNeonBlue,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = voiceStatusText(state.message, state.phase, state.cooldownSeconds, mode, state.samples.size),
            color = when (state.phase) {
                VoicePhase.SUCCESS -> SlSuccess
                VoicePhase.FAILURE, VoicePhase.UNAVAILABLE -> SlError
                else -> SlTextSecondary
            },
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )

        if (mode == VoiceMode.ENROLL) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.voice_enrolled_count, state.samples.size),
                color = SlTextSecondary,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Say the same short phrase ${VoiceMatcher.ENROLLMENT_SAMPLES} times.",
                color = SlTextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(18.dp))
        if (mode == VoiceMode.VERIFY) {
            NeonOutlinedButton(text = stringResource(R.string.unlock_use_pin), onClick = onUsePin, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.voice_network_note),
            color = SlTextSecondary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun voiceStatusText(message: VoiceMessage, phase: VoicePhase, cooldown: Long, mode: VoiceMode, samples: Int): String {
    if (phase == VoicePhase.LISTENING) return "Listening… speak your passphrase"
    if (phase == VoicePhase.PROCESSING) return "Processing…"
    return when (message) {
        VoiceMessage.READY -> if (mode == VoiceMode.ENROLL) "Tap REC and say your passphrase" else "Tap REC and say your passphrase"
        VoiceMessage.SAMPLE_SAVED -> "Sample $samples saved. Record another."
        VoiceMessage.MISMATCH -> "Samples did not match. Start again."
        VoiceMessage.TOO_SHORT -> "Use ${VoiceMatcher.MIN_WORDS}–${VoiceMatcher.MAX_WORDS} words and speak clearly."
        VoiceMessage.SAVED -> "Passphrase saved."
        VoiceMessage.NOT_HEARD -> "Nothing recognised. Try again."
        VoiceMessage.NO_MATCH -> "Passphrase did not match."
        VoiceMessage.NOT_SET -> "No voice passphrase is set yet."
        VoiceMessage.COOLDOWN -> "Too many attempts. Wait ${formatSeconds(cooldown)}"
        VoiceMessage.UNAVAILABLE -> "Speech recognition is not available on this device."
    }
}
