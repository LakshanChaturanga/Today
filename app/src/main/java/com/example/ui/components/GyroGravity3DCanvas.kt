package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GyroGravity3DCanvas(
    gravityX: Float,
    gravityY: Float,
    gravityZ: Float,
    gyroX: Float,
    gyroY: Float,
    gyroZ: Float,
    accentColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) * 0.42f

        // Outer gimbal rings
        drawCircle(
            color = accentColor.copy(alpha = 0.18f),
            radius = r * 1.15f,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.20f), surfaceColor, Color(0xFF06080E)),
                center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                radius = r * 1.3f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Roll & pitch from gravity vector
        val rollRad = atan2(gravityX.toDouble(), gravityY.toDouble()).toFloat()
        val pitchOffset = (gravityZ / 9.81f).coerceIn(-1f, 1f) * r * 0.55f

        val cosR = cos(rollRad)
        val sinR = sin(rollRad)
        val hLen = r * 0.84f
        val horizonCenter = Offset(cx, cy + pitchOffset)

        // Horizon line rotated by gravity roll
        drawLine(
            color = accentColor,
            start = Offset(horizonCenter.x - cosR * hLen, horizonCenter.y + sinR * hLen),
            end = Offset(horizonCenter.x + cosR * hLen, horizonCenter.y - sinR * hLen),
            strokeWidth = 3.5f
        )

        // 3D Gravity Vector indicator dot
        val gxNorm = (-gravityX / 9.81f).coerceIn(-0.9f, 0.9f)
        val gyNorm = (gravityZ / 9.81f).coerceIn(-0.9f, 0.9f)
        val dotPos = Offset(cx + gxNorm * r * 0.72f, cy + gyNorm * r * 0.72f)
        drawCircle(
            color = Color(0xFFFBBF24).copy(alpha = 0.35f),
            radius = 16f,
            center = dotPos
        )
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = 7f,
            center = dotPos
        )

        // Gyroscope angular velocity arc indicator
        val gyroRate = (kotlin.math.abs(gyroX) + kotlin.math.abs(gyroY) + kotlin.math.abs(gyroZ))
            .coerceIn(0f, 6f)
        if (gyroRate > 0.05f) {
            val sweep = (gyroRate / 6f) * 260f
            drawArc(
                color = Color(0xFF34D399),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - r * 1.15f, cy - r * 1.15f),
                size = androidx.compose.ui.geometry.Size(r * 2.3f, r * 2.3f),
                style = Stroke(width = 4f)
            )
        }

        // Crosshair center
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = 4f,
            center = Offset(cx, cy)
        )
    }
}
