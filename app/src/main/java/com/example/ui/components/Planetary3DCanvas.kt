package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.model.PlanetaryBodyState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ProjectedRenderItem(
    val depthZ: Float,
    val drawAction: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit
)

@Composable
fun Planetary3DCanvas(
    planets: List<PlanetaryBodyState>,
    earthRotationDeg: Double,
    lunarAgeDays: Double,
    gravityX: Float,
    gravityY: Float,
    focusEarthMoon: Boolean,
    zoomScale: Float,
    modifier: Modifier = Modifier
) {
    var userYawDeg by remember { mutableFloatStateOf(0f) }
    var userPitchDeg by remember { mutableFloatStateOf(26f) }
    var animSec by remember { mutableFloatStateOf(0f) }
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(Unit) {
        val startNs = System.nanoTime()
        while (true) {
            withFrameNanos { frameNs ->
                animSec = (frameNs - startNs) / 1_000_000_000f
            }
        }
    }

    // Subtle real-time parallax tilt from phone's Gravity / Gyroscope sensor
    val sensorTiltX = (gravityX * 1.4f).coerceIn(-12f, 12f)
    val sensorTiltY = ((gravityY - 5f) * 1.2f).coerceIn(-10f, 10f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    userYawDeg = (userYawDeg + dragAmount.x * 0.35f) % 360f
                    userPitchDeg = (userPitchDeg + dragAmount.y * 0.30f).coerceIn(8f, 78f)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val maxRadius = (minOf(w, h) * 0.44f) * zoomScale

        // Deep cosmic radial backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E1B36), Color(0xFF070A14), Color(0xFF030408)),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.72f
            ),
            size = size
        )

        // Parallax starfield
        for (i in 0 until 55) {
            val sx = (((i * 89 + 17) % 100) / 100f) * w + sensorTiltX * ((i % 3) + 1) * 0.6f
            val sy = (((i * 61 + 29) % 100) / 100f) * h + sensorTiltY * ((i % 3) + 1) * 0.6f
            val alpha = 0.25f + 0.55f * ((sin(animSec * 1.8f + i) + 1f) * 0.5f)
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = alpha),
                radius = 1.0f + (i % 3) * 0.55f,
                center = Offset(sx, sy)
            )
        }

        val pitchRad = Math.toRadians((userPitchDeg + sensorTiltY).toDouble())
        val yawRad = Math.toRadians(userYawDeg.toDouble())
        val sinPitch = sin(pitchRad).toFloat()
        val cosPitch = cos(pitchRad).toFloat()

        if (focusEarthMoon) {
            // --- EARTH-MOON REAL-TIME 3D VIEW ---
            val earthR = maxRadius * 0.40f
            val moonOrbitR = maxRadius * 0.85f
            val moonAngle = (lunarAgeDays / 29.530588) * 2.0 * PI + yawRad

            val mx3d = (cos(moonAngle) * moonOrbitR).toFloat()
            val mz3d = (sin(moonAngle) * moonOrbitR).toFloat()
            val mScreenX = cx + mx3d + sensorTiltX * 1.5f
            val mScreenY = cy + mz3d * sinPitch
            val mDepth = mz3d * cosPitch

            // Moon Orbit Ellipse
            drawOval(
                color = Color(0xFF38BDF8).copy(alpha = 0.24f),
                topLeft = Offset(cx - moonOrbitR + sensorTiltX * 1.5f, cy - moonOrbitR * sinPitch),
                size = Size(moonOrbitR * 2f, moonOrbitR * 2f * sinPitch),
                style = Stroke(width = 1.6f)
            )

            val drawEarth: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                val ex = cx + sensorTiltX * 0.8f
                val ey = cy
                // Atmosphere halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(ex, ey),
                        radius = earthR * 1.32f
                    ),
                    radius = earthR * 1.32f,
                    center = Offset(ex, ey)
                )
                // 3D Ocean Sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF0A1633)),
                        center = Offset(ex - earthR * 0.32f, ey - earthR * 0.28f),
                        radius = earthR * 1.35f
                    ),
                    radius = earthR,
                    center = Offset(ex, ey)
                )
                // Rotating longitudinal meridians showing real-time UTC rotation
                val rotOffset = ((earthRotationDeg + animSec * 6.0) % 360.0)
                for (m in 0 until 4) {
                    val ang = Math.toRadians((rotOffset + m * 45.0) % 180.0)
                    val rx = (cos(ang) * earthR).toFloat().coerceAtLeast(2f)
                    drawOval(
                        color = Color(0xFF34D399).copy(alpha = 0.35f),
                        topLeft = Offset(ex - kotlin.math.abs(rx), ey - earthR * 0.96f),
                        size = Size(kotlin.math.abs(rx) * 2f, earthR * 1.92f),
                        style = Stroke(width = 1.4f)
                    )
                }
                // Axial tilt axis line (23.4°)
                rotate(degrees = 23.4f, pivot = Offset(ex, ey)) {
                    drawLine(
                        color = Color(0xFFFBBF24).copy(alpha = 0.55f),
                        start = Offset(ex, ey - earthR * 1.25f),
                        end = Offset(ex, ey + earthR * 1.25f),
                        strokeWidth = 1.6f
                    )
                }
            }

            val drawMoon: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                val persp = (1f + (mDepth / (moonOrbitR * 3f))).coerceIn(0.75f, 1.3f)
                val mr = earthR * 0.27f * persp
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF334155)),
                        center = Offset(mScreenX - mr * 0.3f, mScreenY - mr * 0.3f),
                        radius = mr * 1.35f
                    ),
                    radius = mr,
                    center = Offset(mScreenX, mScreenY)
                )
            }

            if (mDepth < 0f) {
                drawMoon()
                drawEarth()
            } else {
                drawEarth()
                drawMoon()
            }
            return@Canvas
        }

        // --- HELIOCENTRIC REAL-TIME 3D SOLAR SYSTEM ---
        val renderQueue = mutableListOf<ProjectedRenderItem>()

        // Orbit rings
        planets.forEach { planet ->
            val r = (planet.orbitAu.toFloat() / 3.9f) * maxRadius
            drawOval(
                color = Color(planet.colorHex).copy(alpha = 0.22f),
                topLeft = Offset(cx - r + sensorTiltX * 0.8f, cy - r * sinPitch),
                size = Size(r * 2f, r * 2f * sinPitch),
                style = Stroke(width = 1.25f)
            )
        }

        // Sun at depth 0
        val sunRadius = (maxRadius * 0.088f).coerceAtLeast(14f)
        renderQueue += ProjectedRenderItem(depthZ = 0f) {
            val sx = cx + sensorTiltX * 0.8f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE047).copy(alpha = 0.55f),
                        Color(0xFFF97316).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(sx, cy),
                    radius = sunRadius * 2.6f
                ),
                radius = sunRadius * 2.6f,
                center = Offset(sx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFEA580C)),
                    center = Offset(sx - sunRadius * 0.28f, cy - sunRadius * 0.28f),
                    radius = sunRadius * 1.2f
                ),
                radius = sunRadius,
                center = Offset(sx, cy)
            )
        }

        // Planets sorted by 3D Z depth
        planets.forEach { planet ->
            val rOrbit = (planet.orbitAu.toFloat() / 3.9f) * maxRadius
            // Add subtle live continuous angular drift so motion is visibly alive while rooted in J2000 angle
            val theta = planet.angleRad + yawRad + (animSec * 0.14 / planet.orbitAu)
            val x3d = (cos(theta) * rOrbit).toFloat()
            val z3d = (sin(theta) * rOrbit).toFloat()
            val depth = z3d * cosPitch
            val persp = (1f + (depth / (maxRadius * 3.8f))).coerceIn(0.72f, 1.35f)

            val px = cx + x3d + sensorTiltX * 0.8f
            val py = cy + z3d * sinPitch
            val pr = (5.5f + planet.radiusPxScale * 6.5f) * persp * zoomScale.coerceIn(0.8f, 1.35f)
            val baseColor = Color(planet.colorHex)

            renderQueue += ProjectedRenderItem(depthZ = depth) {
                if (planet.hasRing) {
                    rotate(degrees = -18f, pivot = Offset(px, py)) {
                        drawOval(
                            color = Color(0xFFFDE68A).copy(alpha = 0.55f),
                            topLeft = Offset(px - pr * 1.9f, py - pr * 0.52f),
                            size = Size(pr * 3.8f, pr * 1.04f),
                            style = Stroke(width = (pr * 0.26f).coerceAtLeast(1.8f))
                        )
                    }
                }
                // 3D specular-shaded planet sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.9f), baseColor, Color(0xFF090D16)),
                        center = Offset(px - pr * 0.34f, py - pr * 0.34f),
                        radius = pr * 1.35f
                    ),
                    radius = pr,
                    center = Offset(px, py)
                )

                // Draw Earth's orbiting Moon
                if (planet.name == "Earth") {
                    val mAngle = (lunarAgeDays / 29.53) * 2.0 * PI + animSec * 1.2
                    val mx = px + (cos(mAngle) * pr * 2.1f).toFloat()
                    val my = py + (sin(mAngle) * pr * 1.1f).toFloat()
                    drawCircle(color = Color(0xFFE2E8F0), radius = (pr * 0.32f).coerceAtLeast(2.2f), center = Offset(mx, my))
                }

                // Crisp minimalist label
                val measured = textMeasurer.measure(
                    text = planet.name,
                    style = TextStyle(color = Color(0xFFCBD5E1), fontSize = 9.sp)
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(px - measured.size.width / 2f, py + pr + 4f)
                )
            }
        }

        // Painter's algorithm Z-sort (back to front)
        renderQueue.sortedBy { it.depthZ }.forEach { item ->
            item.drawAction(this)
        }
    }
}
