package online.dhiva404.dayora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

@Composable
fun PatternLock(onPatternChanged: (List<Int>) -> Unit) {
    var selected by remember { mutableStateOf(listOf<Int>()) }
    var currentPoint by remember { mutableStateOf<Offset?>(null) }

    fun nodeOffset(index: Int, size: Float): Offset {
        val col = index % 3
        val row = index / 3
        val gap = size / 4f
        return Offset(gap * (col + 1), gap * (row + 1))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        selected = emptyList()
                        currentPoint = offset
                        val size = size.width.toFloat()
                        for (i in 0 until 9) {
                            val center = nodeOffset(i, size)
                            if (hypot(offset.x - center.x, offset.y - center.y) < size / 10f) {
                                if (i !in selected) selected = selected + i
                                break
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        currentPoint = change.position
                        val size = size.width.toFloat()
                        for (i in 0 until 9) {
                            val center = nodeOffset(i, size)
                            if (hypot(change.position.x - center.x, change.position.y - center.y) < size / 10f) {
                                if (i !in selected) selected = selected + i
                                break
                            }
                        }
                    },
                    onDragEnd = {
                        currentPoint = null
                        onPatternChanged(selected)
                    }
                )
            }
    ) {
        val size = this.size.width
        for (i in 0 until 9) {
            val center = nodeOffset(i, size)
            val isSelected = i in selected
            drawCircle(
                color = if (isSelected) Color(0xFFD4A853) else Color(0xFFBDBDBD),
                radius = size / 18f,
                center = center
            )
            if (isSelected) {
                drawCircle(
                    color = Color(0xFF14213D),
                    radius = size / 32f,
                    center = center
                )
            }
        }
        for (i in 0 until selected.size - 1) {
            drawLine(
                color = Color(0xFF14213D),
                start = nodeOffset(selected[i], size),
                end = nodeOffset(selected[i + 1], size),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}