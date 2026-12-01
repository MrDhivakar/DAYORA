package online.dhiva404.dayora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import online.dhiva404.dayora.ui.theme.Gold
import kotlin.math.hypot

/**
 * 3x3 pattern pad.
 *
 * @param onPatternComplete called when the finger is lifted with the visited node indexes (0..8).
 * @param isError draws the pattern in the error colour (e.g. after a wrong attempt).
 * @param resetKey change this value to clear the drawn pattern.
 */
@Composable
fun PatternLock(
    onPatternComplete: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    resetKey: Any? = null
) {
    var selected by remember { mutableStateOf(listOf<Int>()) }
    var finger by remember { mutableStateOf<Offset?>(null) }
    val latestCallback by rememberUpdatedState(onPatternComplete)

    LaunchedEffect(resetKey) {
        selected = emptyList()
        finger = null
    }

    val lineColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = if (isError) MaterialTheme.colorScheme.error else Gold
    val coreColor = if (isError) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.primary

    fun nodeCenter(index: Int, side: Float): Offset {
        val gap = side / 4f
        return Offset(gap * ((index % 3) + 1), gap * ((index / 3) + 1))
    }

    fun hitNode(point: Offset, side: Float): Int? {
        for (i in 0 until 9) {
            val c = nodeCenter(i, side)
            if (hypot(point.x - c.x, point.y - c.y) < side / 9f) return i
        }
        return null
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val side = size.width.toFloat()
                        selected = emptyList()
                        finger = start
                        hitNode(start, side)?.let { selected = listOf(it) }
                    },
                    onDrag = { change, _ ->
                        val side = size.width.toFloat()
                        finger = change.position
                        hitNode(change.position, side)?.let { node ->
                            if (node !in selected) selected = selected + node
                        }
                    },
                    onDragEnd = {
                        finger = null
                        if (selected.isNotEmpty()) latestCallback(selected)
                    },
                    onDragCancel = {
                        finger = null
                        selected = emptyList()
                    }
                )
            }
    ) {
        val side = size.width
        val stroke = 5.dp.toPx()

        // connecting lines
        for (i in 0 until selected.size - 1) {
            drawLine(
                color = lineColor.copy(alpha = 0.55f),
                start = nodeCenter(selected[i], side),
                end = nodeCenter(selected[i + 1], side),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        // rubber band to the finger
        val tip = finger
        if (tip != null && selected.isNotEmpty()) {
            drawLine(
                color = lineColor.copy(alpha = 0.3f),
                start = nodeCenter(selected.last(), side),
                end = tip,
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        // nodes
        for (i in 0 until 9) {
            val c = nodeCenter(i, side)
            if (i in selected) {
                drawCircle(color = activeColor.copy(alpha = 0.28f), radius = side / 13f, center = c)
                drawCircle(color = activeColor, radius = side / 22f, center = c)
                drawCircle(color = coreColor, radius = side / 48f, center = c)
            } else {
                drawCircle(color = idleColor, radius = side / 22f, center = c)
            }
        }
    }
}
