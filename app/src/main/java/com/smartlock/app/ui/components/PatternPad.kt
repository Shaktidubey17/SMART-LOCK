package com.smartlock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.smartlock.app.security.PatternLogic
import com.smartlock.app.ui.theme.SlError
import com.smartlock.app.ui.theme.SlNeonBlue
import com.smartlock.app.ui.theme.SlTextSecondary

/**
 * Real 3×3 pattern input. Dots are hit-tested from touch positions, lines follow the finger,
 * and a dot is "jumped over" when the path passes straight through an unvisited dot
 * (the same behaviour as Android's own pattern lock).
 *
 * [onComplete] is called once per gesture with the visited dot indices (0..8). The pad clears
 * itself after the callback, so the caller decides whether the pattern is accepted.
 */
@Composable
fun PatternPad(
    enabled: Boolean,
    onComplete: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    wrong: Boolean = false
) {
    val density = LocalDensity.current
    val selected = remember { mutableStateListOf<Int>() }
    var finger by remember { mutableStateOf<Offset?>(null) }
    val currentOnComplete by rememberUpdatedState(onComplete)

    val padSize = 300.dp
    val padPx = with(density) { padSize.toPx() }

    fun dotCenter(index: Int): Offset {
        val cellW = padPx / 3f
        val cellH = padPx / 3f
        return Offset((index % 3 + 0.5f) * cellW, (index / 3 + 0.5f) * cellH)
    }

    fun hitDot(position: Offset): Int? {
        val radius = padPx / 3f * 0.42f
        for (i in 0 until PatternLogic.DOTS) {
            if ((dotCenter(i) - position).getDistance() <= radius) return i
        }
        return null
    }

    fun addDot(index: Int) {
        if (selected.contains(index)) return
        val last = selected.lastOrNull()
        if (last != null) {
            val between = PatternLogic.intermediateDot(last, index)
            if (between != null && !selected.contains(between)) selected.add(between)
        }
        selected.add(index)
    }

    fun finish() {
        val sequence = selected.toList()
        selected.clear()
        finger = null
        currentOnComplete(sequence)
    }

    Canvas(
        modifier = modifier
            .size(padSize)
            .then(
                if (enabled) Modifier.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { position ->
                            selected.clear()
                            finger = position
                            hitDot(position)?.let { addDot(it) }
                        },
                        onDrag = { change, _ ->
                            finger = change.position
                            hitDot(change.position)?.let { addDot(it) }
                            change.consume()
                        },
                        onDragEnd = { finish() },
                        onDragCancel = { finish() }
                    )
                } else Modifier
            )
    ) {
        val lineColor = if (wrong) SlError else SlNeonBlue
        val gridColor = SlTextSecondary.copy(alpha = if (enabled) 0.6f else 0.3f)

        // Connecting lines between selected dots.
        for (i in 1 until selected.size) {
            drawLine(
                color = lineColor.copy(alpha = 0.9f),
                start = dotCenter(selected[i - 1]),
                end = dotCenter(selected[i]),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Line from the last dot to the finger.
        val last = selected.lastOrNull()
        val pointer = finger
        if (last != null && pointer != null && enabled) {
            drawLine(
                color = lineColor.copy(alpha = 0.5f),
                start = dotCenter(last),
                end = pointer,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Dots.
        for (i in 0 until PatternLogic.DOTS) {
            val active = selected.contains(i)
            val center = dotCenter(i)
            drawCircle(
                color = if (active) lineColor else gridColor,
                radius = if (active) 14.dp.toPx() else 9.dp.toPx(),
                center = center
            )
            drawCircle(
                color = if (active) lineColor.copy(alpha = 0.25f) else Color.Transparent,
                radius = 26.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
