package com.smartlock.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.PatternPad
import com.smartlock.app.ui.components.SecurityShield
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlSuccess
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.PatternMessage
import com.smartlock.app.ui.viewmodel.PatternMode
import com.smartlock.app.ui.viewmodel.PatternViewModel

@Composable
fun PatternScreen(mode: PatternMode, onDone: () -> Unit, onBack: () -> Unit) {
    val container = appContainer()
    val vm: PatternViewModel = viewModel(factory = PatternViewModel.factory(container, mode))
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    val message = when (state.message) {
        PatternMessage.DRAW_NEW -> stringResource(R.string.pattern_draw_new)
        PatternMessage.DRAW_CONFIRM -> stringResource(R.string.pattern_draw_confirm)
        PatternMessage.TOO_SHORT -> stringResource(R.string.pattern_too_short)
        PatternMessage.MISMATCH -> stringResource(R.string.pattern_mismatch)
        PatternMessage.SAVED -> stringResource(R.string.pattern_saved)
        PatternMessage.VERIFY -> stringResource(R.string.pattern_verify)
        PatternMessage.WRONG -> stringResource(R.string.pattern_wrong)
        PatternMessage.CORRECT -> stringResource(R.string.pattern_correct)
        PatternMessage.NOT_SET -> stringResource(R.string.pattern_not_set)
        PatternMessage.COOLDOWN -> stringResource(R.string.pin_cooldown, formatSeconds(state.cooldownSeconds))
    }
    val color = when (state.message) {
        PatternMessage.WRONG, PatternMessage.MISMATCH, PatternMessage.TOO_SHORT, PatternMessage.COOLDOWN, PatternMessage.NOT_SET -> SlError
        PatternMessage.SAVED, PatternMessage.CORRECT -> SlSuccess
        else -> SlTextSecondary
    }
    val title = stringResource(R.string.pattern_title)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        Spacer(Modifier.height(12.dp))
        SecurityShield(active = !state.notSet)
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        PatternPad(
            enabled = !state.notSet && !state.finished && state.cooldownSeconds == 0L,
            wrong = color == SlError,
            onComplete = { vm.onPatternDrawn(it) }
        )
    }
}
