package com.metrolist.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuriBrandWave(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "auriBrandWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(tween(1309, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase",
    )
    Canvas(modifier.size(52.dp, 20.dp).clearAndSetSemantics {}) {
        val barWidth = 3.2.dp.toPx()
        val gap = 2.4.dp.toPx()
        val staticHeights = floatArrayOf(4f, 7f, 11f, 14f, 16f, 14f, 11f, 7f, 4f)
        repeat(9) { index ->
            val offset = index * 0.45f
            val height =
                if (isPlaying) {
                    4f + 13f * (
                        abs(sin(phase + offset)) * 0.7f +
                            abs(cos(phase * 2.2f / 4.8f + offset * 1.5f)) * 0.3f
                    )
                } else {
                    staticHeights[index]
                }
            val heightPx = height.dp.toPx()
            drawRoundRect(
                color = color.copy(alpha = 0.65f + 0.35f * index / 9f),
                topLeft = Offset(index * (barWidth + gap), (size.height - heightPx) / 2f),
                size = Size(barWidth, heightPx),
                cornerRadius = CornerRadius(1.2.dp.toPx()),
            )
        }
    }
}
