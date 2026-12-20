package com.smartlock.app.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlock.app.R
import com.smartlock.app.ui.components.GlassCard
import com.smartlock.app.ui.components.NeonOutlinedButton
import com.smartlock.app.ui.components.SignaturePad
import com.smartlock.app.ui.components.rememberSignaturePadState
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlSuccess
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.viewmodel.SignatureMessage
import com.smartlock.app.ui.viewmodel.SignatureMode
import com.smartlock.app.ui.viewmodel.SignatureViewModel

@Composable
fun SignatureScreen(mode: SignatureMode, onDone: () -> Unit, onBack: () -> Unit) {
    val container = appContainer()
    val vm: SignatureViewModel = viewModel(factory = SignatureViewModel.factory(container, mode))
    val state by vm.state.collectAsStateWithLifecycle()
    val pad = rememberSignaturePadState()

    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    val message = when (state.message) {
        SignatureMessage.DRAW -> stringResource(R.string.signature_draw_prompt)
        SignatureMessage.TOO_SHORT -> stringResource(R.string.signature_too_short)
        SignatureMessage.SAVED -> stringResource(R.string.signature_saved)
        SignatureMessage.MATCH -> stringResource(R.string.signature_match)
        SignatureMessage.MISMATCH -> stringResource(R.string.signature_mismatch)
        SignatureMessage.NOT_SET -> stringResource(R.string.common_not_set)
        SignatureMessage.COOLDOWN -> stringResource(R.string.pin_cooldown, formatSeconds(state.cooldownSeconds))
        SignatureMessage.CONFIRM_AGAIN -> stringResource(R.string.pattern_draw_confirm)
    }
    val color = when (state.message) {
        SignatureMessage.TOO_SHORT, SignatureMessage.MISMATCH, SignatureMessage.COOLDOWN, SignatureMessage.NOT_SET -> SlError
        SignatureMessage.SAVED, SignatureMessage.MATCH -> SlSuccess
        else -> SlTextSecondary
    }
    val title = stringResource(R.string.signature_title)
    val canDraw = state.message != SignatureMessage.NOT_SET && !state.finished && state.cooldownSeconds == 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            NeonOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
            NeonOutlinedButton(
                text = stringResource(R.string.signature_clear),
                onClick = { pad.clear() },
                enabled = canDraw && pad.strokes.isNotEmpty()
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(message, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))

        // Full-screen drawing area. Touch strokes are kept as data and only matched, never saved as images.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, SlNeonBlue.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .background(Color(0x22111827), RoundedCornerShape(20.dp))
        ) {
            SignaturePad(state = pad, enabled = canDraw, modifier = Modifier.fillMaxSize())
        }

        Spacer(Modifier.height(12.dp))
        SignatureToleranceControl(
            value = state.toleranceSlider,
            onChange = { vm.onToleranceChanged(it) },
            onSaved = { vm.onToleranceSaved() }
        )
        Spacer(Modifier.height(10.dp))
        NeonOutlinedButton(
            text = if (mode == SignatureMode.ENROLL && state.message != SignatureMessage.CONFIRM_AGAIN) stringResource(R.string.common_save) else stringResource(R.string.common_continue),
            onClick = {
                vm.onSignatureDrawn(pad.toMatcherStrokes())
                pad.clear()
            },
            enabled = canDraw && pad.strokes.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.signature_note),
            color = SlTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SignatureToleranceControl(value: Float, onChange: (Float) -> Unit, onSaved: () -> Unit) {
    GlassCard {
        Column {
            Text(stringResource(R.string.signature_tolerance), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
            Text(
                if (value < 0.34f) "Strict" else if (value < 0.67f) "Balanced" else "Lenient",
                color = SlTextSecondary,
                fontSize = 12.sp
            )
            Slider(
                value = value,
                onValueChange = onChange,
                onValueChangeFinished = onSaved,
                colors = SliderDefaults.colors(thumbColor = SlNeonBlue, activeTrackColor = SlNeonBlue)
            )
        }
    }
}
