package com.smartlock.app.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SectionHeading
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.AppStateViewModel

@Composable
fun ScreenLockScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val container = appContainer()
    val vm: AppStateViewModel = viewModel(factory = AppStateViewModel.factory(container))
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val s = snapshot.settings
    val e = snapshot.enrollment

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
        Text(stringResource(R.string.card_screen_lock), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))

        GlassCard {
            Text(
                "SMART LOCK protects its own screens and the apps you choose in App Lock. Android does not let a normal app replace the system lock screen, so SMART LOCK does not claim to.",
                color = SlTextSecondary,
                fontSize = 13.sp
            )
        }

        SectionHeading(stringResource(R.string.card_dynamic_pin))
        MethodRow(
            name = stringResource(R.string.method_pin),
            isSet = e.pin,
            enabled = true,
            onToggle = null,
            primaryLabel = if (e.pin) stringResource(R.string.common_save) else stringResource(R.string.common_set),
            onPrimary = { onNavigate(if (e.pin) Routes.PIN_CHANGE else Routes.PIN_SETUP) }
        )

        SectionHeading(stringResource(R.string.card_pattern))
        MethodRow(
            name = stringResource(R.string.method_pattern),
            isSet = e.pattern,
            enabled = s.patternEnabled,
            onToggle = { vm.setPatternEnabled(it) },
            primaryLabel = if (e.pattern) stringResource(R.string.common_save) else stringResource(R.string.common_set),
            onPrimary = { onNavigate(if (e.pattern) Routes.PATTERN_VERIFY + "?next=create" else Routes.PATTERN_CREATE) }
        )

        SectionHeading(stringResource(R.string.card_voice))
        MethodRow(
            name = stringResource(R.string.method_voice),
            isSet = e.voice,
            enabled = s.voiceEnabled,
            onToggle = { vm.setVoiceEnabled(it) },
            primaryLabel = if (e.voice) stringResource(R.string.voice_replace) else stringResource(R.string.common_set),
            onPrimary = { onNavigate(if (e.voice) Routes.VOICE_VERIFY + "?next=enroll" else Routes.VOICE_ENROLL) }
        )

        SectionHeading(stringResource(R.string.card_signature))
        MethodRow(
            name = stringResource(R.string.method_signature),
            isSet = e.signature,
            enabled = s.signatureEnabled,
            onToggle = { vm.setSignatureEnabled(it) },
            primaryLabel = if (e.signature) stringResource(R.string.common_save) else stringResource(R.string.common_set),
            onPrimary = { onNavigate(if (e.signature) Routes.SIGNATURE_VERIFY + "?next=enroll" else Routes.SIGNATURE_ENROLL) }
        )

        SectionHeading(stringResource(R.string.card_fingerprint))
        MethodRow(
            name = stringResource(R.string.method_fingerprint),
            isSet = s.fingerprintEnabled,
            enabled = s.fingerprintEnabled,
            onToggle = { vm.setFingerprintEnabled(it) },
            primaryLabel = stringResource(R.string.unlock_use_fingerprint),
            onPrimary = { onNavigate(Routes.FINGERPRINT) }
        )

        SectionHeading(stringResource(R.string.settings_default_auth))
        GlassCard {
            Column {
                Text(stringResource(R.string.settings_default_auth), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(AuthMethod.PIN, AuthMethod.PATTERN, AuthMethod.FINGERPRINT).forEach { method ->
                        val selected = s.defaultAuth == method
                        Text(
                            text = when (method) {
                                AuthMethod.PIN -> stringResource(R.string.method_pin)
                                AuthMethod.PATTERN -> stringResource(R.string.method_pattern)
                                else -> stringResource(R.string.method_fingerprint)
                            },
                            color = if (selected) SlNeonBlue else SlTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, if (selected) SlNeonBlue else SlTextSecondary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .clickable { vm.setDefaultAuth(method) }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }
        }

        SectionHeading(stringResource(R.string.recovery_title))
        GlassCard(onClick = { onNavigate(Routes.RECOVERY) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.card_recovery), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                StatusPill(
                    text = if (e.recoveryPin) stringResource(R.string.recovery_pin_set) else stringResource(R.string.recovery_pin_not_set),
                    positive = e.recoveryPin
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MethodRow(
    name: String,
    isSet: Boolean,
    enabled: Boolean,
    onToggle: ((Boolean) -> Unit)?,
    primaryLabel: String,
    onPrimary: () -> Unit
) {
    GlassCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(name, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                StatusPill(
                    text = if (isSet) stringResource(R.string.common_set) else stringResource(R.string.common_not_set),
                    positive = isSet
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                NeonOutlinedButton(text = primaryLabel, onClick = onPrimary, enabled = enabled)
                if (onToggle != null) {
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = SlNeonBlue, checkedTrackColor = SlNeonBlue.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}
