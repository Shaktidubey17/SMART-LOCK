package com.smartlock.app.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.applock.AppLockService
import com.smartlock.app.applock.InstalledAppsProvider
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.permissions.PermissionChecker
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SectionHeading
import com.smartlock.app.ui.components.StatusPill
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.AppLockViewModel
import com.smartlock.app.ui.viewmodel.AppRow
import androidx.compose.ui.draw.clip

@Composable
fun AppLockScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    val vm: AppLockViewModel = viewModel(factory = AppLockViewModel.factory(container, context))
    val rows by vm.rows.collectAsStateWithLifecycle(initialValue = emptyList())
    val query by vm.query.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val settings by vm.appLockSettings.collectAsStateWithLifecycle()
    val serviceStatus by vm.serviceStatus.collectAsStateWithLifecycle()
    val protectedCount by vm.protectedCount.collectAsStateWithLifecycle()

    var usageGranted by remember { mutableStateOf(PermissionChecker.hasUsageAccess(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageGranted = PermissionChecker.hasUsageAccess(context)
    }

    var hasPin by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { hasPin = container.auth.hasPin() }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Protection can start even if the notification is denied; the status is shown in-app either way.
        AppLockService.start(context)
    }

    val running = serviceStatus == AppLockService.Status.RUNNING
    val canStart = usageGranted && protectedCount > 0 && (hasPin || settings.appLockAuth != AuthMethod.PIN)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.applock_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))

        // Usage access + service status.
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.permissions_usage), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                StatusPill(
                    text = if (usageGranted) stringResource(R.string.common_granted) else stringResource(R.string.common_not_granted),
                    positive = usageGranted
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.applock_usage_explain), color = SlTextSecondary, fontSize = 12.sp)
            if (!usageGranted) {
                Spacer(Modifier.height(10.dp))
                NeonOutlinedButton(
                    text = stringResource(R.string.common_open_settings),
                    onClick = { context.startActivity(PermissionChecker.usageAccessIntent()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                StatusPill(
                    text = when (serviceStatus) {
                        AppLockService.Status.RUNNING -> stringResource(R.string.applock_service_running)
                        AppLockService.Status.NO_USAGE_ACCESS -> stringResource(R.string.applock_usage_needed)
                        AppLockService.Status.STOPPED -> stringResource(R.string.applock_service_stopped)
                    },
                    positive = running
                )
            }
            Spacer(Modifier.height(10.dp))
            NeonOutlinedButton(
                text = if (running) stringResource(R.string.applock_stop) else stringResource(R.string.applock_start),
                enabled = running || canStart,
                onClick = {
                    if (running) {
                        AppLockService.stop(context)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PermissionChecker.hasNotifications(context)) {
                        notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        AppLockService.start(context)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (!running && !canStart) {
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        !usageGranted -> stringResource(R.string.applock_usage_needed)
                        protectedCount == 0 -> stringResource(R.string.applock_none_protected)
                        else -> stringResource(R.string.pin_not_set)
                    },
                    color = SlTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        SectionHeading(stringResource(R.string.applock_auth_pref))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AppLockViewModel.APP_GATE_METHODS.forEach { method ->
                val selected = settings.appLockAuth == method
                Text(
                    text = when (method) {
                        AuthMethod.PIN -> stringResource(R.string.method_pin)
                        AuthMethod.PATTERN -> stringResource(R.string.method_pattern)
                        else -> stringResource(R.string.method_fingerprint)
                    },
                    color = if (selected) SlNeonBlue else SlTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, if (selected) SlNeonBlue else SlTextSecondary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable { vm.setUnlockMethod(method) }
                        .padding(vertical = 10.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = vm::onQueryChanged,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.applock_search)) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.applock_limit_note),
            color = SlTextSecondary,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(6.dp))

        if (loading) {
            Text("…", color = SlTextSecondary)
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(rows, key = { it.app.packageName }) { row ->
                AppRowItem(row = row, onToggle = { vm.setProtected(row.app, it) })
            }
        }
    }
}

@Composable
private fun AppRowItem(row: AppRow, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    val icon = remember(row.app.packageName) {
        InstalledAppsProvider.icon(context, row.app.packageName)?.toBitmap()?.asImageBitmap()
    }
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = row.app.label,
                    modifier = Modifier.size(38.dp)
                )
            } else {
                Spacer(Modifier.size(38.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(row.app.label, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Text(row.app.packageName, color = SlTextSecondary, fontSize = 11.sp)
            }
            Switch(
                checked = row.protected,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = SlNeonBlue, checkedTrackColor = SlNeonBlue.copy(alpha = 0.4f))
            )
        }
    }
}
