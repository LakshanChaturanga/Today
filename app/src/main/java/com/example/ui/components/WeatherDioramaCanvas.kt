package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class RainParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speedScale: Float,
    val depth: Float
)

private data class CloudSpec(
    val xBase: Float,
    val yFrac: Float,
    val scale: Float,
    val speed: Float,
    val depth: Float
)

@Composable
fun WeatherDioramaCanvas(
    weatherType: WeatherType,
    windSpeedKmh: Double,
    cloudCoverPercent: Int,
    isDaylight: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNs = System.nanoTime()
        while (true) {
            withFrameNanos { frameNs ->
                timeSec = ((frameNs - startNs) / 1_000_000_000f)
            }
        }
    }

    val rainParticles = remember {
        List(52) { idx ->
            val seed = (idx * 73 + 19) % 100
            RainParticle(
                xFrac = ((idx * 37) % 100) / 100f,
                yOffset = seed / 100f,
                speedScale = 0.75f + (seed % 50) / 100f,
                depth = 0.5f + ((idx % 4) * 0.2f)
            )
        }
    }

    val clouds = remember {
        listOf(
            CloudSpec(0.15f, 0.22f, 0.9f, 0.018f, 0.65f),
            CloudSpec(0.55f, 0.16f, 1.15f, 0.025f, 0.85f),
            CloudSpec(0.82f, 0.30f, 0.78f, 0.032f, 1.0f),
            CloudSpec(0.35f, 0.28f, 1.05f, 0.021f, 0.75f)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val windFactor = (windSpeedKmh / 25.0).toFloat().coerceIn(0.25f, 2.6f)

        // 1. Atmospheric 3D Sky Gradient
        val skyColors = when {
            weatherType == WeatherType.THUNDERSTORM -> listOf(
                Color(0xFF0A0F1F), Color(0xFF1A243B), Color(0xFF28324C)
            )
            weatherType == WeatherType.HEAVY_RAIN || weatherType == WeatherType.RAIN -> listOf(
                if (isDarkTheme) Color(0xFF0B1626) else Color(0xFF476382),
                if (isDarkTheme) Color(0xFF162942) else Color(0xFF6B89A8),
                if (isDarkTheme) Color(0xFF1E3755) else Color(0xFF93ADC6)
            )
            !isDaylight || weatherType == WeatherType.CLEAR_NIGHT -> listOf(
                Color(0xFF050814), Color(0xFF0C1530), Color(0xFF162447)
            )
            isDarkTheme -> listOf(
                Color(0xFF0A192F), Color(0xFF132D4E), Color(0xFF1D4673)
            )
            else -> listOf(
                Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFBAE6FD)
            )
        }

        drawRect(
            brush = Brush.verticalGradient(colors = skyColors),
            size = size
        )

        // Subtle lightning flash during thunderstorm
        if (weatherType == WeatherType.THUNDERSTORM) {
            val flashCycle = (timeSec * 0.75f) % 4.5f
            val flashAlpha = if (flashCycle < 0.12f) 0.45f else if (flashCycle in 0.18f..0.28f) 0.30f else 0f
            if (flashAlpha > 0f) {
                drawRect(color = Color(0xFFE0F2FE).copy(alpha = flashAlpha), size = size)
            }
        }

        // 2. Celestial Body: 3D Volumetric Sun or Moon + Twinkling Stars
        if (!isDaylight || weatherType == WeatherType.CLEAR_NIGHT) {
            // Stars
            for (i in 0 until 24) {
                val sx = (((i * 97 + 13) % 100) / 100f) * w
                val sy = (((i * 53 + 7) % 62) / 100f) * h
                val twinkle = 0.35f + 0.65f * ((sin(timeSec * 2.2f + i) + 1f) * 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = twinkle * 0.7f),
                    radius = (1.2f + (i % 3) * 0.6f),
                    center = Offset(sx, sy)
                )
            }
            // Glowing 3D Moon
            val moonCenter = Offset(w * 0.78f, h * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE2E8F0).copy(alpha = 0.32f), Color.Transparent),
                    center = moonCenter,
                    radius = h * 0.26f
                ),
                radius = h * 0.26f,
                center = moonCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF64748B)),
                    center = Offset(moonCenter.x - h * 0.03f, moonCenter.y - h * 0.03f),
                    radius = h * 0.14f
                ),
                radius = h * 0.09f,
                center = moonCenter
            )
        } else if (weatherType != WeatherType.THUNDERSTORM && weatherType != WeatherType.HEAVY_RAIN) {
            // Volumetric 3D Sun with rotating rays
            val sunCenter = Offset(w * 0.78f, h * 0.24f)
            val sunAlpha = if (weatherType == WeatherType.RAIN || weatherType == WeatherType.CLOUDY) 0.45f else 1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE047).copy(alpha = 0.45f * sunAlpha),
                        Color(0xFFF59E0B).copy(alpha = 0.12f * sunAlpha),
                        Color.Transparent
                    ),
                    center = sunCenter,
                    radius = h * 0.34f
                ),
                radius = h * 0.34f,
                center = sunCenter
            )

            rotate(degrees = timeSec * 14f, pivot = sunCenter) {
                for (r in 0 until 10) {
                    val angle = (r * 36.0) * (PI / 180.0)
                    val startR = h * 0.11f
                    val endR = h * (0.16f + 0.02f * sin(timeSec * 2f + r))
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.5f * sunAlpha),
                        start = Offset(
                            sunCenter.x + (cos(angle) * startR).toFloat(),
                            sunCenter.y + (sin(angle) * startR).toFloat()
                        ),
                        end = Offset(
                            sunCenter.x + (cos(angle) * endR).toFloat(),
                            sunCenter.y + (sin(angle) * endR).toFloat()
                        ),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706)),
                    center = Offset(sunCenter.x - h * 0.025f, sunCenter.y - h * 0.025f),
                    radius = h * 0.12f
                ),
                radius = h * 0.088f,
                center = sunCenter
            )
        }

        // 3. Multi-Layered 3D Shaded Clouds
        val cloudVisibility = when (weatherType) {
            WeatherType.CLEAR_SUNNY, WeatherType.CLEAR_NIGHT -> (cloudCoverPercent / 100f).coerceAtLeast(0.15f)
            else -> 1f
        }
        val activeCloudCount = when {
            cloudCoverPercent < 20 && weatherType == WeatherType.CLEAR_SUNNY -> 1
            cloudCoverPercent < 50 -> 2
            else -> clouds.size
        }

        clouds.take(activeCloudCount).forEach { cloud ->
            val driftX = ((cloud.xBase + timeSec * cloud.speed * windFactor) % 1.35f) - 0.18f
            val cx = driftX * w
            val cy = cloud.yFrac * h + sin(timeSec * 0.9f + cloud.xBase * 8f) * 4f
            val baseR = h * 0.068f * cloud.scale
            val cloudTint = when (weatherType) {
                WeatherType.THUNDERSTORM, WeatherType.HEAVY_RAIN -> Color(0xFF475569)
                WeatherType.RAIN, WeatherType.CLOUDY -> Color(0xFF94A3B8)
                else -> if (isDaylight) Color.White else Color(0xFFCBD5E1)
            }
            val shadowTint = when (weatherType) {
                WeatherType.THUNDERSTORM, WeatherType.HEAVY_RAIN -> Color(0xFF1E293B)
                else -> Color(0xFF64748B).copy(alpha = 0.35f)
            }

            // Soft 3D under-shadow
            drawRoundRect(
                color = shadowTint.copy(alpha = 0.45f * cloudVisibility),
                topLeft = Offset(cx - baseR * 1.35f, cy + baseR * 0.15f),
                size = Size(baseR * 2.7f, baseR * 0.72f),
                cornerRadius = CornerRadius(baseR * 0.4f, baseR * 0.4f)
            )
            val puffAlpha = (0.72f + cloud.depth * 0.2f) * cloudVisibility
            drawCircle(cloudTint.copy(alpha = puffAlpha), baseR * 0.72f, Offset(cx - baseR * 0.72f, cy + baseR * 0.1f))
            drawCircle(cloudTint.copy(alpha = puffAlpha), baseR * 0.95f, Offset(cx, cy - baseR * 0.18f))
            drawCircle(cloudTint.copy(alpha = puffAlpha), baseR * 0.76f, Offset(cx + baseR * 0.78f, cy + baseR * 0.08f))
            drawRoundRect(
                color = cloudTint.copy(alpha = puffAlpha),
                topLeft = Offset(cx - baseR * 1.25f, cy - baseR * 0.05f),
                size = Size(baseR * 2.5f, baseR * 0.78f),
                cornerRadius = CornerRadius(baseR * 0.4f, baseR * 0.4f)
            )
        }

        // 4. Procedural Lightning Bolt for Thunderstorms
        if (weatherType == WeatherType.THUNDERSTORM) {
            val boltPhase = (timeSec * 0.75f) % 4.5f
            if (boltPhase < 0.28f) {
                val bx = w * (0.48f + 0.12f * sin(timeSec * 12f))
                val boltPath = Path().apply {
                    moveTo(bx, h * 0.24f)
                    lineTo(bx - 18f, h * 0.42f)
                    lineTo(bx + 10f, h * 0.46f)
                    lineTo(bx - 14f, h * 0.72f)
                }
                drawPath(
                    path = boltPath,
                    color = Color(0xFFBAE6FD),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }
        }

        // 5. Aerodynamic Wind Streamlines & Drifting Leaves
        if (windSpeedKmh >= 10.0 || weatherType == WeatherType.WINDY || weatherType == WeatherType.THUNDERSTORM) {
            val streakCount = if (windSpeedKmh >= 25.0) 5 else 3
            for (i in 0 until streakCount) {
                val prog = ((timeSec * 0.35f * windFactor + i * 0.28f) % 1.3f) - 0.15f
                val wy = h * (0.36f + i * 0.11f)
                val sx = prog * w
                val wave = sin(timeSec * 3f + i) * 7f
                val path = Path().apply {
                    moveTo(sx, wy)
                    cubicTo(
                        sx + w * 0.08f, wy - 10f + wave,
                        sx + w * 0.16f, wy + 10f - wave,
                        sx + w * 0.24f, wy
                    )
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.26f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
            }
        }

        // 6. Rolling 3D Horizon Hills & Wind-Swaying Minimalist Trees
        val hillBack = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.79f)
            cubicTo(w * 0.32f, h * 0.69f, w * 0.65f, h * 0.85f, w, h * 0.74f)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = hillBack,
            color = if (isDarkTheme || !isDaylight) Color(0xFF0F2426) else Color(0xFF1E5F5B).copy(alpha = 0.55f)
        )

        val hillFront = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.85f)
            cubicTo(w * 0.35f, h * 0.90f, w * 0.65f, h * 0.78f, w, h * 0.86f)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = hillFront,
            color = if (isDarkTheme || !isDaylight) Color(0xFF0B1C1E) else Color(0xFF144B48).copy(alpha = 0.75f)
        )

        // Swaying Layered Pine/Cypress Trees reacting to real wind speed
        val treePositions = listOf(0.12f to 0.86f, 0.20f to 0.84f, 0.84f to 0.83f, 0.92f to 0.87f)
        treePositions.forEachIndexed { idx, (txFrac, tyFrac) ->
            val baseX = txFrac * w
            val baseY = tyFrac * h
            val treeH = h * (0.13f + (idx % 2) * 0.03f)
            val sway = sin(timeSec * (1.8f + windFactor) + idx * 1.1f) * (3.5f * windFactor) + (windFactor * 3.2f)

            // Trunk
            drawLine(
                color = Color(0xFF3E2723),
                start = Offset(baseX, baseY + 6f),
                end = Offset(baseX + sway * 0.25f, baseY - treeH * 0.4f),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )

            // 2 layered 3D-shaded canopy tiers
            val canopyColor = if (isDarkTheme || !isDaylight) Color(0xFF134E4A) else Color(0xFF0F766E)
            val canopyHighlight = if (isDarkTheme || !isDaylight) Color(0xFF1E6B65) else Color(0xFF14B8A6)
            for (tier in 0..1) {
                val tierY = baseY - treeH * (0.28f + tier * 0.34f)
                val tierW = treeH * (0.44f - tier * 0.12f)
                val tierTopY = tierY - treeH * (0.52f - tier * 0.08f)
                val tipX = baseX + sway * (0.6f + tier * 0.4f)
                val canopy = Path().apply {
                    moveTo(tipX, tierTopY)
                    lineTo(baseX - tierW, tierY)
                    lineTo(baseX + tierW, tierY)
                    close()
                }
                drawPath(path = canopy, color = if (tier == 0) canopyColor else canopyHighlight)
            }
        }

        // 7. 3D Depth-Sorted Rain Streaks & Ground Ripples
        if (weatherType == WeatherType.RAIN || weatherType == WeatherType.HEAVY_RAIN || weatherType == WeatherType.THUNDERSTORM) {
            val dropCount = if (weatherType == WeatherType.HEAVY_RAIN || weatherType == WeatherType.THUNDERSTORM) 52 else 28
            val slant = 6f + windFactor * 9f
            for (i in 0 until dropCount) {
                val p = rainParticles[i]
                val yNorm = (p.yOffset + timeSec * 1.35f * p.speedScale) % 1.0f
                val rx = ((p.xFrac * w + yNorm * slant * 3f) % w)
                val ry = yNorm * h * 0.92f
                val len = (12f + p.depth * 14f)
                drawLine(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.35f + p.depth * 0.35f),
                    start = Offset(rx, ry),
                    end = Offset(rx - slant * 0.45f, ry + len),
                    strokeWidth = 1.4f + p.depth * 0.9f,
                    cap = StrokeCap.Round
                )
                if (yNorm > 0.88f) {
                    val rippleR = (yNorm - 0.88f) * 80f
                    drawOval(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.35f * (1f - (yNorm - 0.88f) * 8f)),
                        topLeft = Offset(rx - rippleR, h * 0.90f - rippleR * 0.25f),
                        size = Size(rippleR * 2f, rippleR * 0.5f),
                        style = Stroke(width = 1.5f)
                    )
                }
            }
        }
    }
}
