package com.zuri.ai.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ZuriOrbCanvas(
    isListening: Boolean,
    isThinking: Boolean,
    size: Dp = 220.dp
) {
    val transition = rememberInfiniteTransition(label = "zuriOrb")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 2200 else 6500, easing = LinearEasing)
        ),
        label = "angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isListening) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 650 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = Modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.28f * pulse

        // Outer electric blue + violet aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x6638BDF8),
                    Color(0x338B5CF6),
                    Color.Transparent
                ),
                center = center,
                radius = this.size.minDimension * 0.48f
            ),
            radius = this.size.minDimension * 0.48f,
            center = center
        )

        // Luminous core sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF8B5CF6), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Orbiting ring
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFFA855F7), Color(0xFF38BDF8)),
                center = center
            ),
            radius = radius * 1.18f,
            center = center,
            style = Stroke(width = 4f)
        )

        if (isThinking) {
            val rad = Math.toRadians(angle.toDouble())
            val orbitPos = Offset(
                center.x + (cos(rad) * radius * 1.18f).toFloat(),
                center.y + (sin(rad) * radius * 1.18f).toFloat()
            )
            drawCircle(color = Color(0xFF38BDF8), radius = 7f, center = orbitPos)
        }
    }
}
