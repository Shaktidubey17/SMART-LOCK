package com.smartlock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.smartlock.app.security.SignatureMatcher
import com.smartlock.app.ui.theme.SlNeonBlue

/** Holds the strokes drawn on a [SignaturePad]. Each stroke is the ordered list of touch points. */
@Stable
class SignaturePadState {
    val strokes = mutableStateListOf<List<Offset>>()

    fun clear() = strokes.clear()

    /** Converts the touch data into matcher points, in drawing order. */
    fun toMatcherStrokes(): List<List<SignatureMatcher.Point>> =
        strokes.map { stroke -> stroke.map { SignatureMatcher.Point(it.x, it.y) } }
}

@Composable
fun rememberSignaturePadState(): SignaturePadState = remember { SignaturePadState() }

/**
 * Full-area drawing surface. Captures finger movement as stroke data (ordered points per stroke).
 * Nothing is rendered to an image for comparison; the matcher works on the recorded points.
 */
@Composable
fun SignaturePad(
    state: SignaturePadState,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (enabled) Modifier.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            currentStroke = listOf(start)
                        },
                        onDrag = { change, _ ->
                            currentStroke = currentStroke + change.position
                            change.consume()
                        },
                        onDragEnd = {
                            if (currentStroke.isNotEmpty()) state.strokes.add(currentStroke)
                            currentStroke = emptyList()
                        },
                        onDragCancel = {
                            currentStroke = emptyList()
                        }
                    )
                } else Modifier
            )
    ) {
        val ink = SlNeonBlue
        val strokeStyle = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (stroke in state.strokes + listOf(currentStroke)) {
            if (stroke.size < 2) continue
            val path = Path().apply {
                moveTo(stroke.first().x, stroke.first().y)
                for (p in stroke.drop(1)) lineTo(p.x, p.y)
            }
            drawPath(path = path, color = ink, style = strokeStyle)
        }
    }
}
