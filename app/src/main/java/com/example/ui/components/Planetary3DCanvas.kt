package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.astro.PlanetaryAstronomyEngine
import com.example.model.PlanetaryBodyState
import java.time.Instant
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
    gyroYawDeg: Float,
    gyroPitchDeg: Float,
    gyroRollDeg: Float,
    gravityX: Float,
    gravityY: Float,
    focusEarthMoon: Boolean,
    zoomScale: Float,
    timeScaleDaysPerSec: Double = 3.5,
    isPaused: Boolean = false,
    onSimulatedTimeUpdate: ((Instant) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var userYawDeg by remember { mutableFloatStateOf(0f) }
    var userPitchDeg by remember { mutableFloatStateOf(0f) }
    var animSec by remember { mutableFloatStateOf(0f) }
    var accumulatedWarpDays by remember { mutableDoubleStateOf(0.0) }
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(timeScaleDaysPerSec) {
        if (timeScaleDaysPerSec == 0.0) {
            accumulatedWarpDays = 0.0
        }
    }

    LaunchedEffect(isPaused, timeScaleDaysPerSec) {
        if (isPaused) return@LaunchedEffect
        var prevNs = System.nanoTime()
        val startNs = prevNs
        var lastCallbackMs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                val dtSec = ((frameNs - prevNs) / 1_000_000_000.0).coerceIn(0.0, 0.1)
                prevNs = frameNs
                animSec = (frameNs - startNs) / 1_000_000_000f
                if (timeScaleDaysPerSec > 0.0) {
                    accumulatedWarpDays += dtSec * timeScaleDaysPerSec
                }
                val nowMs = System.currentTimeMillis()
                if (onSimulatedTimeUpdate != null && nowMs - lastCallbackMs > 120L) {
                    lastCallbackMs = nowMs
                    val simInstant = Instant.ofEpochMilli(
                        nowMs + (accumulatedWarpDays * 86_400_000.0).toLong()
                    )
                    onSimulatedTimeUpdate(simInstant)
                }
            }
        }
    }

    // Real-time 60 FPS planetary & lunar ephemeris anchored to exact J2000 UTC + Keplerian time flow
    val liveInstant = remember(animSec, accumulatedWarpDays) {
        Instant.ofEpochMilli(
            System.currentTimeMillis() + (accumulatedWarpDays * 86_400_000.0).toLong()
        )
    }
    val livePlanets = remember(liveInstant) {
        PlanetaryAstronomyEngine.computeSolarSystem(liveInstant)
    }
    val liveEarthRotDeg = remember(liveInstant) {
        PlanetaryAstronomyEngine.earthRotationAngleDeg(liveInstant)
    }
    val liveLunarAge = remember(liveInstant) {
        PlanetaryAstronomyEngine.computeLunarMetrics(liveInstant).first
    }

    // Combine real-time Gyroscope 3-axis orientation + Gravity tilt + touch drag
    val effectivePitchDeg = (gyroPitchDeg + userPitchDeg + (gravityY - 9.81f) * 1.1f).coerceIn(6f, 82f)
    val effectiveYawDeg = gyroYawDeg + userYawDeg
    val effectiveRollDeg = (gyroRollDeg * 0.55f + gravityX * 1.4f).coerceIn(-35f, 35f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    userYawDeg = (userYawDeg + dragAmount.x * 0.35f) % 360f
                    userPitchDeg = (userPitchDeg + dragAmount.y * 0.30f).coerceIn(-35f, 45f)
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

        // Gyroscope-reactive parallax starfield
        for (i in 0 until 55) {
            val layer = ((i % 3) + 1) * 0.75f
            val sx = ((((i * 89 + 17) % 100) / 100f) * w - effectiveYawDeg * layer * 0.6f).let {
                ((it % w) + w) % w
            }
            val sy = ((((i * 61 + 29) % 100) / 100f) * h + effectivePitchDeg * layer * 0.5f).let {
                ((it % h) + h) % h
            }
            val alpha = 0.25f + 0.55f * ((sin(animSec * 1.8f + i) + 1f) * 0.5f)
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = alpha),
                radius = 1.0f + (i % 3) * 0.55f,
                center = Offset(sx, sy)
            )
        }

        val pitchRad = Math.toRadians(effectivePitchDeg.toDouble())
        val yawRad = Math.toRadians(effectiveYawDeg.toDouble())
        val rollRad = Math.toRadians(effectiveRollDeg.toDouble())
        val sinPitch = sin(pitchRad).toFloat()
        val cosPitch = cos(pitchRad).toFloat()
        val cosRoll = cos(rollRad).toFloat()
        val sinRoll = sin(rollRad).toFloat()

        fun rotate2dRoll(dx: Float, dy: Float): Offset {
            return Offset(
                cx + dx * cosRoll - dy * sinRoll,
                cy + dx * sinRoll + dy * cosRoll
            )
        }

        if (focusEarthMoon) {
            // --- EARTH-MOON REAL-TIME 3D VIEW COUPLED TO GYROSCOPE ---
            val earthR = maxRadius * 0.40f
            val moonOrbitR = maxRadius * 0.85f
            val moonAngle = (liveLunarAge / 29.530588) * 2.0 * PI + yawRad

            val mx3d = (cos(moonAngle) * moonOrbitR).toFloat()
            val mz3d = (sin(moonAngle) * moonOrbitR).toFloat()
            val moonScreen = rotate2dRoll(mx3d, mz3d * sinPitch)
            val mDepth = mz3d * cosPitch

            rotate(degrees = effectiveRollDeg, pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color(0xFF38BDF8).copy(alpha = 0.26f),
                    topLeft = Offset(cx - moonOrbitR, cy - moonOrbitR * sinPitch),
                    size = Size(moonOrbitR * 2f, moonOrbitR * 2f * sinPitch),
                    style = Stroke(width = 1.6f)
                )
            }

            // Moon orbital motion trail arc
            val trailPath = Path()
            val trailSteps = 16
            for (s in 0..trailSteps) {
                val a = moonAngle - (s / trailSteps.toDouble()) * 0.85
                val pt = rotate2dRoll((cos(a) * moonOrbitR).toFloat(), (sin(a) * moonOrbitR).toFloat() * sinPitch)
                if (s == 0) trailPath.moveTo(pt.x, pt.y) else trailPath.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = trailPath,
                color = Color(0xFFE2E8F0).copy(alpha = 0.42f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )

            val drawEarth: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = earthR * 1.32f
                    ),
                    radius = earthR * 1.32f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF0A1633)),
                        center = Offset(cx - earthR * 0.32f, cy - earthR * 0.28f),
                        radius = earthR * 1.35f
                    ),
                    radius = earthR,
                    center = Offset(cx, cy)
                )
                val rotOffset = ((liveEarthRotDeg + effectiveYawDeg) % 360.0)
                for (m in 0 until 4) {
                    val ang = Math.toRadians((rotOffset + m * 45.0) % 180.0)
                    val rx = (cos(ang) * earthR).toFloat().coerceAtLeast(2f)
                    drawOval(
                        color = Color(0xFF34D399).copy(alpha = 0.35f),
                        topLeft = Offset(cx - kotlin.math.abs(rx), cy - earthR * 0.96f),
                        size = Size(kotlin.math.abs(rx) * 2f, earthR * 1.92f),
                        style = Stroke(width = 1.4f)
                    )
                }
                rotate(degrees = 23.4f + effectiveRollDeg * 0.5f, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = Color(0xFFFBBF24).copy(alpha = 0.55f),
                        start = Offset(cx, cy - earthR * 1.25f),
                        end = Offset(cx, cy + earthR * 1.25f),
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
                        center = Offset(moonScreen.x - mr * 0.3f, moonScreen.y - mr * 0.3f),
                        radius = mr * 1.35f
                    ),
                    radius = mr,
                    center = moonScreen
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

        // --- HELIOCENTRIC REAL-TIME 3D SOLAR SYSTEM WITH TRUE KEPLERIAN MOVEMENT & TRAILS ---
        val renderQueue = mutableListOf<ProjectedRenderItem>()

        rotate(degrees = effectiveRollDeg, pivot = Offset(cx, cy)) {
            livePlanets.forEach { planet ->
                val r = (planet.orbitAu.toFloat() / 3.9f) * maxRadius
                drawOval(
                    color = Color(planet.colorHex).copy(alpha = 0.20f),
                    topLeft = Offset(cx - r, cy - r * sinPitch),
                    size = Size(r * 2f, r * 2f * sinPitch),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        // Animated glowing Sun corona
        val sunRadius = (maxRadius * 0.088f).coerceAtLeast(14f)
        renderQueue += ProjectedRenderItem(depthZ = 0f) {
            val coronaPulse = 1f + 0.08f * sin(animSec * 2.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE047).copy(alpha = 0.58f),
                        Color(0xFFF97316).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = sunRadius * 2.7f * coronaPulse
                ),
                radius = sunRadius * 2.7f * coronaPulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFEA580C)),
                    center = Offset(cx - sunRadius * 0.28f, cy - sunRadius * 0.28f),
                    radius = sunRadius * 1.2f
                ),
                radius = sunRadius,
                center = Offset(cx, cy)
            )
        }

        livePlanets.forEach { planet ->
            val rOrbit = (planet.orbitAu.toFloat() / 3.9f) * maxRadius
            // Exact J2000 angle (live Instant updated at 60 FPS) + gyro/user yaw
            val theta = planet.angleRad + yawRad
            val x3d = (cos(theta) * rOrbit).toFloat()
            val z3d = (sin(theta) * rOrbit).toFloat()
            val depth = z3d * cosPitch
            val persp = (1f + (depth / (maxRadius * 3.8f))).coerceIn(0.72f, 1.35f)

            val screenPos = rotate2dRoll(x3d, z3d * sinPitch)
            val px = screenPos.x
            val py = screenPos.y
            val pr = (5.5f + planet.radiusPxScale * 6.5f) * persp * zoomScale.coerceIn(0.8f, 1.35f)
            val baseColor = Color(planet.colorHex)

            renderQueue += ProjectedRenderItem(depthZ = depth) {
                // Glowing Keplerian orbital motion trail behind planet
                val trailArcRad = (0.35 + (0.65 * (365.25 / planet.orbitalPeriodDays)).coerceIn(0.15, 0.85))
                val trailPath = Path()
                val segments = 12
                for (s in 0..segments) {
                    val backTheta = theta - (s / segments.toDouble()) * trailArcRad
                    val pt = rotate2dRoll(
                        (cos(backTheta) * rOrbit).toFloat(),
                        (sin(backTheta) * rOrbit).toFloat() * sinPitch
                    )
                    if (s == 0) trailPath.moveTo(pt.x, pt.y) else trailPath.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = trailPath,
                    color = baseColor.copy(alpha = 0.55f),
                    style = Stroke(width = (pr * 0.34f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                )

                if (planet.hasRing) {
                    rotate(degrees = -18f + effectiveRollDeg, pivot = Offset(px, py)) {
                        drawOval(
                            color = Color(0xFFFDE68A).copy(alpha = 0.55f),
                            topLeft = Offset(px - pr * 1.9f, py - pr * 0.52f),
                            size = Size(pr * 3.8f, pr * 1.04f),
                            style = Stroke(width = (pr * 0.26f).coerceAtLeast(1.8f))
                        )
                    }
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.9f), baseColor, Color(0xFF090D16)),
                        center = Offset(px - pr * 0.34f, py - pr * 0.34f),
                        radius = pr * 1.35f
                    ),
                    radius = pr,
                    center = Offset(px, py)
                )

                if (planet.name == "Earth") {
                    val mAngle = (liveLunarAge / 29.530588) * 2.0 * PI + yawRad
                    val mx = px + (cos(mAngle) * pr * 2.15f).toFloat()
                    val my = py + (sin(mAngle) * pr * 1.15f).toFloat()
                    drawCircle(color = Color(0xFFE2E8F0), radius = (pr * 0.34f).coerceAtLeast(2.2f), center = Offset(mx, my))
                }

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

        renderQueue.sortedBy { it.depthZ }.forEach { item ->
            item.drawAction(this)
        }
    }
}
