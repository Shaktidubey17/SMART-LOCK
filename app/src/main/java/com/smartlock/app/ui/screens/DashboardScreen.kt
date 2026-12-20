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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.SecurityShield
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.AppStateViewModel

/** Destinations reachable from the dashboard. Routes are defined in the navigation host. */
object Routes {
    const val PIN_VERIFY = "pin/verify"
    const val PIN_SETUP = "pin/create"
    const val PATTERN_VERIFY = "pattern/verify"
    const val PATTERN_CREATE = "pattern/create"
    const val VOICE_VERIFY = "voice/verify"
    const val VOICE_ENROLL = "voice/enroll"
    const val SIGNATURE_VERIFY = "signature/verify"
    const val SIGNATURE_ENROLL = "signature/enroll"
    const val FINGERPRINT = "fingerprint"
    const val APP_LOCK = "applock"
    const val SCREEN_LOCK = "screenlock"
    const val SECURITY = "security"
    const val RECOVERY = "recovery"
    const val PERMISSIONS = "permissions"
    const val SETTINGS = "settings"
    const val PIN_CHANGE = "pin/change"
    const val RESET_GATE = "pin/recovery_verify"
    const val RESET_CONFIRM = "reset"
    const val RECOVERY_SETUP = "pin/recovery_setup"
    const val DYNAMIC_PIN_VERIFY = PIN_VERIFY
}

@Composable
fun DashboardScreen(onNavigate: (String) -> Unit) {
    val container = appContainer()
    val vm: AppStateViewModel = viewModel(factory = AppStateViewModel.factory(container))
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()

    val isProtected = snapshot.enrollment.pin
    val statusText = when {
        isProtected && snapshot.enrollment.recoveryPin -> stringResource(R.string.status_protected)
        isProtected -> stringResource(R.string.status_partial)
        else -> stringResource(R.string.status_unprotected)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            stringResource(R.string.dashboard_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            color = SlNeonBlue
        )
        SecurityShield(active = isProtected)
        Spacer(Modifier.height(6.dp))
        StatusPill(text = statusText, positive = isProtected)
        Spacer(Modifier.height(16.dp))

        Section(stringResource(R.string.card_screen_lock)) {
            DashCard(R.string.card_screen_lock, R.string.card_screen_lock_desc) { onNavigate(Routes.SCREEN_LOCK) }
        }
        Section(stringResource(R.string.card_app_lock)) {
            DashCard(R.string.card_app_lock, R.string.card_app_lock_desc) { onNavigate(Routes.APP_LOCK) }
        }

        Section("Methods") {
            Grid2(
                listOf(
                    Triple(R.string.card_dynamic_pin, R.string.card_dynamic_pin_desc) { onNavigate(if (snapshot.enrollment.pin) Routes.PIN_VERIFY else Routes.PIN_SETUP) },
                    Triple(R.string.card_pattern, R.string.card_pattern_desc) { onNavigate(if (snapshot.enrollment.pattern) Routes.PATTERN_VERIFY else Routes.PATTERN_CREATE) },
                    Triple(R.string.card_voice, R.string.card_voice_desc) { onNavigate(if (snapshot.enrollment.voice) Routes.VOICE_VERIFY else Routes.VOICE_ENROLL) },
                    Triple(R.string.card_signature, R.string.card_signature_desc) { onNavigate(if (snapshot.enrollment.signature) Routes.SIGNATURE_VERIFY else Routes.SIGNATURE_ENROLL) },
                    Triple(R.string.card_fingerprint, R.string.card_fingerprint_desc) { onNavigate(Routes.FINGERPRINT) }
                )
            )
        }

        Section("Security") {
            DashCard(R.string.card_security, R.string.card_security_desc) { onNavigate(Routes.SECURITY) }
            Spacer(Modifier.height(10.dp))
            DashCard(R.string.card_recovery, R.string.card_recovery_desc) { onNavigate(Routes.RECOVERY) }
            Spacer(Modifier.height(10.dp))
            DashCard(R.string.card_permissions, R.string.card_permissions_desc) { onNavigate(Routes.PERMISSIONS) }
            Spacer(Modifier.height(10.dp))
            DashCard(R.string.card_settings, R.string.card_settings_desc) { onNavigate(Routes.SETTINGS) }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            title.uppercase(),
            color = SlNeonBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
        )
        content()
    }
}

@Composable
private fun DashCard(titleRes: Int, descRes: Int, onClick: () -> Unit) {
    GlassCard(onClick = onClick) {
        Column {
            Text(stringResource(titleRes), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(descRes), color = SlTextSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Grid2(items: List<Triple<Int, Int, () -> Unit>>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (title, desc, action) ->
                    Column(modifier = Modifier.weight(1f)) {
                        DashCard(title, desc, action)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.width(0.dp).weight(1f))
            }
        }
    }
}
