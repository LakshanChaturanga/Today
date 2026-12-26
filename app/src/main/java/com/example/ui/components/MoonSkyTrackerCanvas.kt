package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.model.MoonSkyPosition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MoonSkyTrackerCanvas(
    moonPos: MoonSkyPosition,
    deviceAzimuthDeg: Float,
    devicePitchDeg: Float,
    deviceRollDeg: Float,
    gyroX: Float,
    gyroY: Float,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val skyR = minOf(w, h) * 0.43f

        // Deep night sky dome backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E1D3B), Color(0xFF060B17), Color(0xFF020409)),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.72f
            ),
            size = size
        )

        // Subtle altitude rings (Horizon 0°, 30°, 60°, Zenith 90°)
        listOf(1f, 0.66f, 0.33f).forEach { scale ->
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = if (scale == 1f) 0.42f else 0.16f),
                radius = skyR * scale,
                center = Offset(cx, cy),
                style = Stroke(width = if (scale == 1f) 2f else 1f)
            )
        }

        // Crosshair axes rotating smoothly with device Compass + Gyroscope
        val compassRad = Math.toRadians(-deviceAzimuthDeg.toDouble())
        val rollRad = Math.toRadians(deviceRollDeg.toDouble())

        // Draw Cardinal labels (N, E, S, W) rotated around the sky dome by current phone azimuth
        val cardinals = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
        cardinals.forEach { (label, bearing) ->
            val relAngleRad = Math.toRadians(bearing - deviceAzimuthDeg) - PI / 2.0
            val lx = cx + (cos(relAngleRad) * (skyR + 16f)).toFloat()
            val ly = cy + (sin(relAngleRad) * (skyR + 16f)).toFloat()
            val textColor = if (label == "N") Color(0xFFFBBF24) else Color(0xFF94A3B8)
            val measured = textMeasurer.measure(
                text = label,
                style = TextStyle(color = textColor, fontSize = 11.sp)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(lx - measured.size.width / 2f, ly - measured.size.height / 2f)
            )
        }

        // Horizon tilt line driven by gyroscope + device pitch/roll
        val tiltShiftY = (devicePitchDeg / 90f).coerceIn(-0.6f, 0.6f) * skyR * 0.45f
        val hCos = cos(rollRad).toFloat()
        val hSin = sin(rollRad).toFloat()
        drawLine(
            color = Color(0xFF34D399).copy(alpha = 0.35f),
            start = Offset(cx - hCos * skyR, cy + tiltShiftY + hSin * skyR),
            end = Offset(cx + hCos * skyR, cy + tiltShiftY - hSin * skyR),
            strokeWidth = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )

        // Real-time Moon Position in the Sky Dome (GPS + UTC Azimuth & Altitude relative to phone!)
        val relMoonAzRad = Math.toRadians(moonPos.azimuthDeg - deviceAzimuthDeg) - PI / 2.0
        val altFrac = ((90.0 - moonPos.altitudeDeg.coerceIn(-30.0, 90.0)) / 90.0).toFloat()
        val moonDistR = (altFrac * skyR).coerceIn(0f, skyR * 1.18f)

        // Subtle live gyro micro-offset so continuous gyro movement feels ultra-responsive
        val gyroShiftX = (-gyroY * 6f).coerceIn(-18f, 18f)
        val gyroShiftY = (gyroX * 6f).coerceIn(-18f, 18f)

        val mx = cx + (cos(relMoonAzRad) * moonDistR).toFloat() + gyroShiftX
        val my = cy + (sin(relMoonAzRad) * moonDistR).toFloat() + tiltShiftY * 0.35f + gyroShiftY

        // Alignment ray from phone zenith/reticle to real-time Moon
        drawLine(
            color = if (moonPos.isAboveHorizon) Color(0xFFFDE68A).copy(alpha = 0.55f) else Color(0xFF64748B).copy(alpha = 0.4f),
            start = Offset(cx, cy),
            end = Offset(mx, my),
            strokeWidth = 2f,
            pathEffect = if (moonPos.isAboveHorizon) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )

        // Moon glow & rendered phase sphere
        val moonR = 17f
        if (moonPos.isAboveHorizon) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(mx, my),
                    radius = moonR * 2.4f
                ),
                radius = moonR * 2.4f,
                center = Offset(mx, my)
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (moonPos.isAboveHorizon) {
                    listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFF64748B))
                } else {
                    listOf(Color(0xFF94A3B8), Color(0xFF475569), Color(0xFF1E293B))
                },
                center = Offset(mx - 5f, my - 5f),
                radius = moonR * 1.4f
            ),
            radius = moonR,
            center = Offset(mx, my)
        )

        // Lock indicator when user points phone close to Moon bearing
        val deltaAz = abs(((moonPos.azimuthDeg - deviceAzimuthDeg + 540.0) % 360.0) - 180.0)
        val aligned = moonPos.isAboveHorizon && deltaAz < 18.0
        drawCircle(
            color = if (aligned) Color(0xFF34D399) else Color(0xFF38BDF8),
            radius = 12f,
            center = Offset(cx, cy),
            style = Stroke(width = if (aligned) 3f else 1.8f)
        )
        drawCircle(
            color = if (aligned) Color(0xFF34D399) else Color.White,
            radius = 3f,
            center = Offset(cx, cy)
        )
    }
}
