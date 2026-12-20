package com.smartlock.app.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.smartlock.app.R
import com.smartlock.app.auth.BiometricHelper
import com.smartlock.app.permissions.PermissionChecker
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlTextSecondary

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    var mic by remember { mutableStateOf(PermissionChecker.hasMicrophone(context)) }
    var notifications by remember { mutableStateOf(PermissionChecker.hasNotifications(context)) }
    var usage by remember { mutableStateOf(PermissionChecker.hasUsageAccess(context)) }
    val biometric = remember { BiometricHelper.status(context) }

    // Re-read every permission whenever the user returns from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        mic = PermissionChecker.hasMicrophone(context)
        notifications = PermissionChecker.hasNotifications(context)
        usage = PermissionChecker.hasUsageAccess(context)
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> mic = granted }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> notifications = granted }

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
        Text(stringResource(R.string.permissions_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))

        PermissionCard(
            title = stringResource(R.string.permissions_mic),
            explanation = stringResource(R.string.permissions_mic_explain),
            granted = mic,
            onRequest = { micLauncher.launch(android.Manifest.permission.RECORD_AUDIO) },
            onOpenSettings = { context.startActivity(PermissionChecker.appDetailsIntent(context)) }
        )
        Spacer(Modifier.height(10.dp))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionCard(
                title = stringResource(R.string.permissions_notifications),
                explanation = stringResource(R.string.permissions_notif_explain),
                granted = notifications,
                onRequest = { notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                onOpenSettings = { context.startActivity(PermissionChecker.notificationSettingsIntent(context)) }
            )
            Spacer(Modifier.height(10.dp))
        }

        PermissionCard(
            title = stringResource(R.string.permissions_usage),
            explanation = stringResource(R.string.permissions_usage_explain),
            granted = usage,
            onRequest = null,
            onOpenSettings = { context.startActivity(PermissionChecker.usageAccessIntent()) }
        )
        Spacer(Modifier.height(10.dp))

        GlassCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.permissions_biometric), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                    StatusPill(
                        text = if (biometric == BiometricHelper.Status.AVAILABLE) stringResource(R.string.common_granted) else stringResource(R.string.common_not_set),
                        positive = biometric == BiometricHelper.Status.AVAILABLE
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.fingerprint_ready).takeIf { biometric == BiometricHelper.Status.AVAILABLE } ?: stringResource(R.string.fingerprint_unsupported), color = SlTextSecondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "SMART LOCK does not request Accessibility access. Notifications are optional; without them protection still works, but the status notification is hidden.",
            color = SlTextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionCard(
    title: String,
    explanation: String,
    granted: Boolean,
    onRequest: (() -> Unit)?,
    onOpenSettings: () -> Unit
) {
    GlassCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(title, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                StatusPill(
                    text = if (granted) stringResource(R.string.common_granted) else stringResource(R.string.common_not_granted),
                    positive = granted
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(explanation, color = SlTextSecondary, fontSize = 12.sp)
            if (!granted) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onRequest != null) {
                        NeonOutlinedButton(text = stringResource(R.string.common_continue), onClick = onRequest, modifier = Modifier.weight(1f))
                    }
                    NeonOutlinedButton(text = stringResource(R.string.common_open_settings), onClick = onOpenSettings, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
