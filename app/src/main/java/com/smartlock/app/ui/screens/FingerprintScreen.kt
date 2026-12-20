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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlock.app.R
import com.smartlock.app.auth.BiometricHelper
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SecurityShield
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlSuccess
import com.smartlock.app.ui.theme.SlTextSecondary
import kotlinx.coroutines.launch

@Composable
fun FingerprintScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = com.smartlock.app.data.AppSettings())

    val status = remember { BiometricHelper.status(context) }
    var result by remember { mutableStateOf<String?>(null) }
    var resultOk by remember { mutableStateOf(false) }

    val statusText = when (status) {
        BiometricHelper.Status.AVAILABLE -> stringResource(R.string.fingerprint_ready)
        BiometricHelper.Status.NO_HARDWARE, BiometricHelper.Status.HARDWARE_UNAVAILABLE -> stringResource(R.string.fingerprint_unavailable_hw)
        BiometricHelper.Status.NONE_ENROLLED -> stringResource(R.string.fingerprint_none_enrolled)
        BiometricHelper.Status.UNSUPPORTED, BiometricHelper.Status.UNKNOWN -> stringResource(R.string.fingerprint_unsupported)
    }
    val available = status == BiometricHelper.Status.AVAILABLE

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack, modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(12.dp))
        SecurityShield(active = available)
        Text(stringResource(R.string.fingerprint_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(statusText, color = if (available) SlSuccess else SlError, textAlign = TextAlign.Center, fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.fingerprint_enable), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = settings.fingerprintEnabled,
                    onCheckedChange = { enabled -> scope.launch { container.settings.setFingerprintEnabled(enabled) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = SlNeonBlue, checkedTrackColor = SlNeonBlue.copy(alpha = 0.4f))
                )
            }
            Spacer(Modifier.height(10.dp))
            StatusPill(
                text = if (settings.fingerprintEnabled) "On" else "Off",
                positive = settings.fingerprintEnabled
            )
        }

        Spacer(Modifier.height(18.dp))
        NeonOutlinedButton(
            text = stringResource(R.string.unlock_use_fingerprint),
            enabled = available && activity != null,
            onClick = {
                val host = activity ?: return@NeonOutlinedButton
                BiometricHelper.prompt(
                    activity = host,
                    title = context.getString(R.string.fingerprint_prompt_title),
                    subtitle = context.getString(R.string.fingerprint_prompt_subtitle),
                    negativeText = context.getString(R.string.unlock_use_pin),
                    onSuccess = {
                        resultOk = true
                        result = context.getString(R.string.fingerprint_success)
                    },
                    onFailure = { failure ->
                        resultOk = false
                        result = when (failure) {
                            BiometricHelper.Failure.LOCKOUT -> context.getString(R.string.fingerprint_lockout)
                            BiometricHelper.Failure.CANCELLED -> null
                            else -> context.getString(R.string.fingerprint_failed)
                        }
                    }
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        result?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = if (resultOk) SlSuccess else SlError, fontSize = 14.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "SMART LOCK never reads or stores fingerprint data. The device's own biometric service performs the match.",
            color = SlTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}
