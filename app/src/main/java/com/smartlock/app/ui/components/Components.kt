package com.smartlock.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.remember
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlSurface
import com.smartlock.app.ui.theme.SlTextSecondary
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlSuccess

/** Glass-style card with a soft neon outline. Clickable cards show a press animation. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "cardScale")
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(SlSurface.copy(alpha = 0.92f), SlSurface.copy(alpha = 0.70f))
                )
            )
            .border(BorderStroke(1.dp, SlNeonBlue.copy(alpha = if (pressed) 0.9f else 0.35f)), shape)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                ) else Modifier
            )
            .padding(18.dp)
    ) {
        content()
    }
}

/** Outlined button with an animated press response and a clear disabled state. */
@Composable
fun NeonOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.96f else 1f, label = "btnScale")
    val borderColor = when {
        !enabled -> SlTextSecondary.copy(alpha = 0.3f)
        pressed -> SlNeonBlue
        else -> SlNeonBlue.copy(alpha = 0.7f)
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .border(BorderStroke(1.5.dp, borderColor), shape)
            .background(if (pressed && enabled) SlNeonBlue.copy(alpha = 0.12f) else Color.Transparent)
            .semantics { contentDescription = text }
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            text = if (loading) "…" else text,
            color = if (enabled) MaterialTheme.colorScheme.onBackground else SlTextSecondary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}

/** Animated shield used on the dashboard and lock screens. Pulses gently; no heavy animation. */
@Composable
fun SecurityShield(
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "shield")
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = if (active) 0.85f else 0.3f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val ringColor = if (active) SlNeonBlue else SlError

    Canvas(
        modifier = modifier
            .size(120.dp)
            .semantics { contentDescription = "Security shield" }
    ) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.20f)
            lineTo(w * 0.88f, h * 0.50f)
            cubicTo(w * 0.88f, h * 0.74f, w * 0.70f, h * 0.90f, w * 0.5f, h * 0.96f)
            cubicTo(w * 0.30f, h * 0.90f, w * 0.12f, h * 0.74f, w * 0.12f, h * 0.50f)
            lineTo(w * 0.12f, h * 0.20f)
            close()
        }
        // Soft outer glow.
        drawCircle(color = ringColor.copy(alpha = glow * 0.25f), radius = w * 0.56f, center = Offset(w / 2, h / 2))
        drawPath(path = shield, color = ringColor.copy(alpha = 0.12f))
        drawPath(path = shield, color = ringColor.copy(alpha = glow), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

        // Keyhole.
        drawCircle(color = ringColor.copy(alpha = glow), radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.44f))
        drawRect(
            color = ringColor.copy(alpha = glow),
            topLeft = Offset(w * 0.465f, h * 0.48f),
            size = androidx.compose.ui.geometry.Size(w * 0.07f, h * 0.18f)
        )
    }
}

/** Small status pill: green when protected, amber/red otherwise. */
@Composable
fun StatusPill(text: String, positive: Boolean, modifier: Modifier = Modifier) {
    val color = if (positive) SlSuccess else SlError
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** Four PIN boxes; filled boxes show a dot instead of the digit so the PIN is never displayed. */
@Composable
fun PinBoxes(entered: Int, total: Int, error: Boolean, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth()
    ) {
        repeat(total) { index ->
            val filled = index < entered
            val borderColor = when {
                error -> SlError
                filled -> SlNeonBlue
                else -> SlTextSecondary.copy(alpha = 0.5f)
            }
            val scale by animateFloatAsState(if (filled) 1.08f else 1f, label = "pinBox")
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(14.dp))
                    .border(BorderStroke(2.dp, borderColor), RoundedCornerShape(14.dp))
                    .background(SlSurface.copy(alpha = 0.6f))
            ) {
                if (filled) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (error) SlError else SlNeonBlue)
                    )
                }
            }
        }
    }
}

/** Renders a 3×4 keypad of digit cells. Cell values come from the layout; positions are fixed visually. */
@Composable
fun DynamicKeypadGrid(
    layout: List<Int>,
    enabled: Boolean,
    onCell: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Crossfade keyed on the layout gives the visible shuffle after every accepted digit.
    Crossfade(targetState = layout, animationSpec = tween(durationMillis = 260), modifier = modifier) { current ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (row in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (col in 0 until 3) {
                        val cell = row * 3 + col
                        val digit = current.getOrNull(cell)
                        KeyCell(
                            label = digit?.toString() ?: "",
                            enabled = enabled && digit != null,
                            onClick = { onCell(cell) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCell(label: String, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.92f else 1f, label = "keyScale")
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, label = "keyAlpha")
    val shape = RoundedCornerShape(16.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(78.dp)
            .scale(scale)
            .alpha(alpha)
            .clip(shape)
            .border(BorderStroke(1.5.dp, SlNeonBlue.copy(alpha = if (pressed) 1f else 0.45f)), shape)
            .background(if (pressed) SlNeonBlue.copy(alpha = 0.15f) else SlSurface.copy(alpha = 0.7f))
            .semantics { contentDescription = "Digit $label" }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Text(text = label, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** Slim section heading used across screens. */
@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = SlNeonBlue,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(vertical = 6.dp)
    )
}

/** Reveals a short, pulsing neon outline while [active] is true. Used for listening states. */
@Composable
fun PulseRing(active: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (active) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseScale"
    )
    Box(modifier = modifier.scale(scale), contentAlignment = Alignment.Center) {
        content()
    }
}
