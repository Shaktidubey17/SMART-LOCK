package com.smartlock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.security.ThrottlePolicy
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SectionHeading
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlSuccess
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.AppStateViewModel
import androidx.compose.runtime.LaunchedEffect

@Composable
fun SecurityCenterScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val container = appContainer()
    val vm: AppStateViewModel = viewModel(factory = AppStateViewModel.factory(container))
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val e = snapshot.enrollment
    val score = snapshot.healthScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.security_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))

        GlassCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.security_health), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                    Text("$score / 100", color = if (score >= 70) SlSuccess else SlError, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { score / 100f },
                    color = if (score >= 70) SlSuccess else SlNeonBlue,
                    trackColor = SlTextSecondary.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(text = stringResource(R.string.security_failed_count, snapshot.failures), positive = snapshot.failures == 0)
                    StatusPill(
                        text = if (snapshot.cooldownSeconds > 0) stringResource(R.string.security_cooldown_active, formatSeconds(snapshot.cooldownSeconds))
                        else stringResource(R.string.security_cooldown_none),
                        positive = snapshot.cooldownSeconds == 0L
                    )
                }
            }
        }

        SectionHeading(stringResource(R.string.card_dynamic_pin))
        ActionRow(stringResource(R.string.pin_change_title), enabled = e.pin) { onNavigate(Routes.PIN_CHANGE) }
        SectionHeading(stringResource(R.string.card_pattern))
        ActionRow(stringResource(R.string.pattern_title) + " · " + stringResource(R.string.common_save), enabled = e.pattern) {
            onNavigate(Routes.PATTERN_VERIFY + "?next=create")
        }
        SectionHeading(stringResource(R.string.card_voice))
        ActionRow(stringResource(R.string.voice_replace), enabled = e.voice) { onNavigate(Routes.VOICE_VERIFY + "?next=enroll") }
        SectionHeading(stringResource(R.string.card_signature))
        ActionRow(stringResource(R.string.common_save), enabled = e.signature) { onNavigate(Routes.SIGNATURE_VERIFY + "?next=enroll") }

        SectionHeading(stringResource(R.string.card_fingerprint))
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.security_bio_toggle), color = MaterialTheme.colorScheme.onBackground)
                Switch(
                    checked = snapshot.settings.fingerprintEnabled,
                    onCheckedChange = { vm.setFingerprintEnabled(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = SlNeonBlue, checkedTrackColor = SlNeonBlue.copy(alpha = 0.4f))
                )
            }
        }

        SectionHeading(stringResource(R.string.recovery_title))
        ActionRow(stringResource(R.string.card_recovery), enabled = true) { onNavigate(Routes.RECOVERY) }

        SectionHeading(stringResource(R.string.settings_cooldown))
        FreeAttemptsControl(
            value = snapshot.settings.freeAttempts,
            onChange = { vm.setFreeAttempts(it) }
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ActionRow(label: String, enabled: Boolean, onClick: () -> Unit) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = if (enabled) MaterialTheme.colorScheme.onBackground else SlTextSecondary, fontWeight = FontWeight.Medium)
            NeonOutlinedButton(text = if (enabled) "›" else "—", onClick = onClick, enabled = enabled)
        }
    }
}

@Composable
private fun FreeAttemptsControl(value: Int, onChange: (Int) -> Unit) {
    GlassCard {
        Column {
            Text(
                "Free attempts before cooldown: $value",
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Slider(
                value = value.toFloat(),
                onValueChange = { onChange(it.toInt()) },
                valueRange = ThrottlePolicy.MIN_FREE_ATTEMPTS.toFloat()..ThrottlePolicy.MAX_FREE_ATTEMPTS.toFloat(),
                steps = ThrottlePolicy.MAX_FREE_ATTEMPTS - ThrottlePolicy.MIN_FREE_ATTEMPTS - 1,
                colors = SliderDefaults.colors(thumbColor = SlNeonBlue, activeTrackColor = SlNeonBlue)
            )
        }
    }
}

@Composable
fun RecoveryScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val container = appContainer()
    val vm: AppStateViewModel = viewModel(factory = AppStateViewModel.factory(container))
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val hasRecovery = snapshot.enrollment.recoveryPin

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.recovery_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))
        GlassCard {
            Column {
                Text(stringResource(R.string.recovery_explain), color = SlTextSecondary, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                StatusPill(
                    text = if (hasRecovery) stringResource(R.string.recovery_pin_set) else stringResource(R.string.recovery_pin_not_set),
                    positive = hasRecovery
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        NeonOutlinedButton(
            text = if (hasRecovery) stringResource(R.string.common_save) else stringResource(R.string.common_set),
            onClick = { onNavigate(Routes.RECOVERY_SETUP) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        NeonOutlinedButton(
            text = stringResource(R.string.security_reset_title),
            onClick = { onNavigate(Routes.RESET_GATE) },
            enabled = hasRecovery,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.security_reset_explain), color = SlTextSecondary, fontSize = 12.sp)
    }
}

/**
 * Final step of the authenticated reset. Only reachable after the recovery PIN screen reports
 * success. Pressing confirm removes every stored secret and the Keystore key.
 */
@Composable
fun ResetConfirmScreen(onDone: () -> Unit, onBack: () -> Unit) {
    val container = appContainer()
    val vm: AppStateViewModel = viewModel(factory = AppStateViewModel.factory(container))
    var done by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.security_reset_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))
        GlassCard {
            Text(stringResource(R.string.security_reset_explain), color = SlTextSecondary, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        NeonOutlinedButton(
            text = stringResource(R.string.common_delete),
            enabled = !done,
            onClick = {
                done = true
                vm.performAuthenticatedReset(onDone = onDone)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
