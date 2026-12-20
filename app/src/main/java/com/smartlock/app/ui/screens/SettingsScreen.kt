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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.BuildConfig
import com.smartlock.app.R
import com.smartlock.app.data.ThemeMode
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SectionHeading
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.AppStateViewModel
import com.smartlock.app.permissions.PermissionChecker

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val context = LocalContext.current
    val container = appContainer()
    val vm: AppStateViewModel = viewModel(factory = AppStateViewModel.factory(container))
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val s = snapshot.settings
    var showPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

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
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)

        SectionHeading(stringResource(R.string.settings_theme))
        ToggleRow(
            label = stringResource(R.string.settings_theme_dark),
            checked = s.theme == ThemeMode.DARK,
            onChange = { if (it) vm.setTheme(ThemeMode.DARK) }
        )
        ToggleRow(
            label = stringResource(R.string.settings_theme_light),
            checked = s.theme == ThemeMode.LIGHT,
            onChange = { if (it) vm.setTheme(ThemeMode.LIGHT) }
        )

        SectionHeading("Feedback")
        ToggleRow(stringResource(R.string.settings_vibration), s.vibration) { vm.setVibration(it) }
        ToggleRow(stringResource(R.string.settings_sound), s.sound) { vm.setSound(it) }

        SectionHeading("Permissions")
        GlassCard(onClick = onOpenPermissions) {
            Text(stringResource(R.string.card_permissions), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.card_permissions_desc), color = SlTextSecondary, fontSize = 12.sp)
        }

        SectionHeading("Information")
        GlassCard(onClick = { showPrivacy = true }) {
            Text(stringResource(R.string.settings_privacy), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        GlassCard(onClick = { showAbout = true }) {
            Text(stringResource(R.string.settings_about), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                color = SlTextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showPrivacy) {
        InfoDialog(
            title = stringResource(R.string.settings_privacy),
            body = stringResource(R.string.privacy_body),
            onDismiss = { showPrivacy = false }
        )
    }
    if (showAbout) {
        InfoDialog(
            title = stringResource(R.string.settings_about),
            body = stringResource(R.string.settings_about_body) + "\n\n" +
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            onDismiss = { showAbout = false }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium)
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedThumbColor = SlNeonBlue, checkedTrackColor = SlNeonBlue.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body, fontSize = 14.sp) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
