package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.example.model.WidgetThemeStyle
import com.example.widget.WeatherBackdropEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modern, realistic 60/120fps procedural atmospheric weather backdrop.
 * Uses multi-lobe radial-gradient clouds (zero hard outlines), swaying Tyndall crepuscular
 * sunbeams, tapered motion-blurred rain sheets with splash ripples, intra-cloud sheet lightning
 * with jagged forked bolts, soft radial fog banks, and prime-phase twinkling stars.
 *
 * Every conveyor phase loops on exact [0f..1f) integer multiples to guarantee zero teleporting.
 */
@Composable
fun AtmosphericWeatherBackdrop(
    effect: WeatherBackdropEffect,
    solarTheme: WidgetThemeStyle,
    isFullScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "realistic_weather_fx")

    // Independent cloud parallax conveyors (all loop seamlessly on [0f..1f) with k = 1f)
    val cloudFarPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 38000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_far"
    )
    val cloudMidPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 27000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_mid"
    )
    val cloudNearPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_near"
    )

    // Independent rain depth conveyors (exact [0f..1f) wrap with k = 1f)
    val rainFarPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1120, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_far"
    )
    val rainMidPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_mid"
    )
    val rainNearPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 580, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_near"
    )

    // Organic breathing & gentle sway cycles
    val breathePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val beamSwayPhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_sway"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle"
    )
    val lightningPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning"
    )
    val meteorPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meteor"
    )

    val scratchPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        when (effect) {
            WeatherBackdropEffect.SUNNY_CLEAR -> {
                drawRealisticSunlight(
                    w = w,
                    h = h,
                    solarTheme = solarTheme,
                    intensity = if (isFullScreen) 0.92f else 1.0f,
                    breathePhase = breathePhase,
                    beamSwayPhase = beamSwayPhase,
                    moteDriftPhase = cloudNearPhase,
                    isFullScreen = isFullScreen,
                    drawMotes = true,
                    path = scratchPath
                )
            }

            WeatherBackdropEffect.PARTLY_CLOUDY_DAY -> {
                drawRealisticSunlight(
                    w = w,
                    h = h,
                    solarTheme = solarTheme,
                    intensity = if (isFullScreen) 0.72f else 0.78f,
                    breathePhase = breathePhase,
                    beamSwayPhase = beamSwayPhase,
                    moteDriftPhase = cloudNearPhase,
                    isFullScreen = isFullScreen,
                    drawMotes = false,
                    path = scratchPath
                )
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.SUNLIT,
                    density = if (isFullScreen) 0.85f else 0.78f,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.OVERCAST_CLOUDY -> {
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.OVERCAST,
                    density = if (isFullScreen) 1.0f else 1.05f,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.FOG_MIST -> {
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.MISTY,
                    density = 0.55f,
                    isFullScreen = isFullScreen
                )
                drawRealisticFogBanks(
                    w = w,
                    h = h,
                    driftA = cloudFarPhase,
                    driftB = cloudMidPhase,
                    breathePhase = breathePhase,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.DRIZZLE_LIGHT_RAIN -> {
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.RAIN,
                    density = 0.78f,
                    isFullScreen = isFullScreen
                )
                drawRealisticRain(
                    w = w,
                    h = h,
                    heavy = false,
                    farPhase = rainFarPhase,
                    midPhase = rainMidPhase,
                    nearPhase = rainNearPhase,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.HEAVY_RAIN -> {
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.STORM,
                    density = 0.96f,
                    isFullScreen = isFullScreen
                )
                drawRealisticRain(
                    w = w,
                    h = h,
                    heavy = true,
                    farPhase = rainFarPhase,
                    midPhase = rainMidPhase,
                    nearPhase = rainNearPhase,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.THUNDERSTORM -> {
                val flashIntensity = computeRealisticLightningFlash(lightningPhase)
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.STORM,
                    density = 1.0f,
                    flashBoost = flashIntensity,
                    isFullScreen = isFullScreen
                )
                if (flashIntensity > 0.03f) {
                    drawRealisticLightning(
                        w = w,
                        h = h,
                        flashIntensity = flashIntensity,
                        secondaryStrike = lightningPhase > 0.52f,
                        isFullScreen = isFullScreen,
                        path = scratchPath
                    )
                }
                drawRealisticRain(
                    w = w,
                    h = h,
                    heavy = true,
                    farPhase = rainFarPhase,
                    midPhase = rainMidPhase,
                    nearPhase = rainNearPhase,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.NIGHT_CLEAR -> {
                drawRealisticNightSky(
                    w = w,
                    h = h,
                    denseStars = true,
                    moonAlpha = if (isFullScreen) 0.90f else 1.0f,
                    breathePhase = breathePhase,
                    twinklePhase = twinklePhase,
                    meteorPhase = meteorPhase,
                    showMeteor = true,
                    isFullScreen = isFullScreen
                )
            }

            WeatherBackdropEffect.NIGHT_CLOUDY -> {
                drawRealisticNightSky(
                    w = w,
                    h = h,
                    denseStars = false,
                    moonAlpha = if (isFullScreen) 0.52f else 0.62f,
                    breathePhase = breathePhase,
                    twinklePhase = twinklePhase,
                    meteorPhase = meteorPhase,
                    showMeteor = false,
                    isFullScreen = isFullScreen
                )
                drawRealisticClouds(
                    w = w,
                    h = h,
                    farPhase = cloudFarPhase,
                    midPhase = cloudMidPhase,
                    nearPhase = cloudNearPhase,
                    breathePhase = breathePhase,
                    mode = CloudMood.NIGHT,
                    density = 0.80f,
                    isFullScreen = isFullScreen
                )
            }
        }

        if (!isFullScreen) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x36040A18)),
                    startY = h * 0.55f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.55f),
                size = Size(w, h * 0.45f)
            )
        }
    }
}

private enum class CloudMood {
    SUNLIT,
    OVERCAST,
    MISTY,
    RAIN,
    STORM,
    NIGHT
}

private fun DrawScope.drawRealisticSunlight(
    w: Float,
    h: Float,
    solarTheme: WidgetThemeStyle,
    intensity: Float,
    breathePhase: Float,
    beamSwayPhase: Float,
    moteDriftPhase: Float,
    isFullScreen: Boolean,
    drawMotes: Boolean,
    path: Path
) {
    val sunCenter = Offset(w * 0.85f, h * (if (isFullScreen) 0.12f else 0.20f))
    val baseDim = if (isFullScreen) minOf(w, h) * 0.82f else h * 1.05f
    val warmGold = when (solarTheme) {
        WidgetThemeStyle.SUNSET_AMBER -> Color(0xFFFFB464)
        WidgetThemeStyle.DAWN_MIST -> Color(0xFFFFCA82)
        else -> Color(0xFFFFEA9B)
    }
    val coreWhite = Color(0xFFFFFDF0)

    // Wide atmospheric Mie scattering sky bloom
    val outerGlowR = baseDim * (0.95f + 0.08f * breathePhase)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreWhite.copy(alpha = (0.36f + 0.06f * breathePhase) * intensity),
                warmGold.copy(alpha = 0.24f * intensity),
                warmGold.copy(alpha = 0.08f * intensity),
                Color.Transparent
            ),
            center = sunCenter,
            radius = outerGlowR
        ),
        radius = outerGlowR,
        center = sunCenter
    )

    // Natural diagonal Tyndall crepuscular rays gently swaying through upper sky (195°..252°)
    val shaftCount = if (isFullScreen) 7 else 5
    val shaftLen = if (isFullScreen) maxOf(w, h) * 0.88f else w * 0.92f
    for (i in 0 until shaftCount) {
        val baseAngleDeg = 196f + i * (52f / (shaftCount - 1).coerceAtLeast(1))
        val swayOffset = beamSwayPhase * (2.4f + (i % 3) * 0.9f) * (if (i % 2 == 0) 1f else -0.8f)
        val angleDeg = baseAngleDeg + swayOffset
        val spreadDeg = 3.2f + (i % 3) * 1.4f
        val rad1 = Math.toRadians((angleDeg - spreadDeg).toDouble())
        val rad2 = Math.toRadians((angleDeg + spreadDeg).toDouble())
        val radMid = Math.toRadians(angleDeg.toDouble())
        val rayOpacity = (0.048f + 0.032f * (0.5f + 0.5f * sin(breathePhase * PI + i * 1.1).toFloat())) * intensity

        path.reset()
        path.moveTo(sunCenter.x, sunCenter.y)
        path.lineTo(
            sunCenter.x + (cos(rad1) * shaftLen).toFloat(),
            sunCenter.y - (sin(rad1) * shaftLen).toFloat()
        )
        path.lineTo(
            sunCenter.x + (cos(rad2) * shaftLen).toFloat(),
            sunCenter.y - (sin(rad2) * shaftLen).toFloat()
        )
        path.close()

        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    coreWhite.copy(alpha = rayOpacity * 1.4f),
                    warmGold.copy(alpha = rayOpacity * 0.55f),
                    Color.Transparent
                ),
                start = sunCenter,
                end = Offset(
                    sunCenter.x + (cos(radMid) * shaftLen).toFloat(),
                    sunCenter.y - (sin(radMid) * shaftLen).toFloat()
                )
            )
        )
    }

    // Soft solar disc + subtle anamorphic flare ring
    val discR = baseDim * (0.14f + 0.014f * breathePhase)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreWhite.copy(alpha = 0.74f * intensity),
                warmGold.copy(alpha = 0.34f * intensity),
                Color.Transparent
            ),
            center = sunCenter,
            radius = discR * 1.45f
        ),
        radius = discR * 1.45f,
        center = sunCenter
    )

    // Subtle atmospheric bokeh dust motes (integer loop k = 1f -> zero teleport)
    if (drawMotes) {
        val moteCount = if (isFullScreen) 14 else 7
        for (i in 0 until moteCount) {
            val seedX = ((i * 23 + 9) % 100) / 100f
            val pX = (seedX + moteDriftPhase) % 1f
            val bx = w * (-0.06f + pX * 1.12f)
            val baseY = if (isFullScreen) 0.08f + (i % 6) * 0.12f else 0.16f + (i % 4) * 0.19f
            val by = h * (baseY + sin(moteDriftPhase * 2.0 * PI + i * 1.3).toFloat() * 0.032f)
            val shimmer = 0.45f + 0.55f * sin(moteDriftPhase * 4.0 * PI + i * 0.8).toFloat()
            val moteR = baseDim * (0.011f + (i % 3) * 0.006f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreWhite.copy(alpha = 0.22f * shimmer * intensity),
                        warmGold.copy(alpha = 0.08f * shimmer * intensity),
                        Color.Transparent
                    ),
                    center = Offset(bx, by),
                    radius = moteR * 2.2f
                ),
                radius = moteR * 2.2f,
                center = Offset(bx, by)
            )
        }
    }
}

private fun DrawScope.drawRealisticClouds(
    w: Float,
    h: Float,
    farPhase: Float,
    midPhase: Float,
    nearPhase: Float,
    breathePhase: Float,
    mode: CloudMood,
    density: Float,
    flashBoost: Float = 0f,
    isFullScreen: Boolean
) {
    data class CloudBank(
        val seedX: Float,
        val yFrac: Float,
        val scale: Float,
        val depth: Int, // 0=far, 1=mid, 2=near
        val alpha: Float
    )

    val banks = if (isFullScreen) {
        listOf(
            CloudBank(0.14f, 0.07f, 1.35f, 0, 0.24f),
            CloudBank(0.68f, 0.12f, 1.45f, 0, 0.26f),
            CloudBank(0.38f, 0.16f, 1.25f, 1, 0.30f),
            CloudBank(0.86f, 0.22f, 1.38f, 1, 0.28f),
            CloudBank(0.18f, 0.27f, 1.15f, 2, 0.32f),
            CloudBank(0.62f, 0.33f, 1.22f, 2, 0.26f),
            CloudBank(0.45f, 0.40f, 1.10f, 1, 0.18f)
        )
    } else {
        listOf(
            CloudBank(0.18f, 0.14f, 1.05f, 0, 0.24f),
            CloudBank(0.72f, 0.20f, 1.22f, 1, 0.32f),
            CloudBank(0.42f, 0.32f, 1.12f, 2, 0.30f),
            CloudBank(0.88f, 0.42f, 1.00f, 1, 0.22f),
            CloudBank(0.10f, 0.48f, 0.96f, 2, 0.20f)
        )
    }

    val (litTop, bodyColor, baseShadow) = when (mode) {
        CloudMood.SUNLIT -> Triple(Color(0xFFFFFFFF), Color(0xFFF2F7FF), Color(0xFF9DBFE6))
        CloudMood.OVERCAST -> Triple(Color(0xFFF0F6FF), Color(0xFFD8E6F7), Color(0xFF7B98BD))
        CloudMood.MISTY -> Triple(Color(0xFFF2F7FF), Color(0xFFE0ECF8), Color(0xFF9AB2CC))
        CloudMood.RAIN -> Triple(Color(0xFFD4E3F5), Color(0xFF9CB4D4), Color(0xFF4F698D))
        CloudMood.STORM -> Triple(
            Color(0xFFC2D4ED),
            Color(0xFF7A91B5),
            Color(0xFF324361)
        )
        CloudMood.NIGHT -> Triple(Color(0xFFC8DCFA), Color(0xFF728EB8), Color(0xFF283D61))
    }

    val unitH = if (isFullScreen) h * 0.25f else h * 0.92f
    val activeBanks = ((banks.size * density).toInt().coerceIn(2, banks.size))

    banks.take(activeBanks).forEachIndexed { idx, bank ->
        val phase = when (bank.depth) {
            0 -> farPhase
            1 -> midPhase
            else -> nearPhase
        }
        // Seamless [0..1) -> [-0.36..1.36] conveyor with zero jump
        val p = (bank.seedX + phase) % 1f
        val cx = w * (-0.36f + p * 1.72f)
        val cy = h * (bank.yFrac + sin(phase * 2.0 * PI + idx * 1.4).toFloat() * 0.010f)
        val r = unitH * 0.24f * bank.scale * (0.98f + 0.03f * breathePhase)
        val a = (bank.alpha + flashBoost * 0.20f).coerceIn(0.08f, 0.56f)

        // Draw multi-lobe volumetric cloud puff using pure soft radial gradients (no hard circles!)
        drawSoftCloudPuff(cx, cy, r, litTop, bodyColor, baseShadow, a)
    }
}

private fun DrawScope.drawSoftCloudPuff(
    cx: Float,
    cy: Float,
    r: Float,
    litTop: Color,
    bodyColor: Color,
    baseShadow: Color,
    alpha: Float
) {
    // Wide ambient atmospheric mist around cloud
    scale(scaleX = 2.05f, scaleY = 0.95f, pivot = Offset(cx, cy + r * 0.1f)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    bodyColor.copy(alpha = alpha * 0.42f),
                    bodyColor.copy(alpha = alpha * 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy + r * 0.1f),
                radius = r * 1.25f
            ),
            radius = r * 1.25f,
            center = Offset(cx, cy + r * 0.1f)
        )
    }

    // Soft shaded lower cloud deck
    val shadowOff = Offset(cx, cy + r * 0.34f)
    scale(scaleX = 1.95f, scaleY = 0.68f, pivot = shadowOff) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseShadow.copy(alpha = alpha * 0.58f),
                    baseShadow.copy(alpha = alpha * 0.22f),
                    Color.Transparent
                ),
                center = shadowOff,
                radius = r * 0.95f
            ),
            radius = r * 0.95f,
            center = shadowOff
        )
    }

    // Sculpted cumulus lobes (5 soft radial lobes forming natural asymmetric silhouette)
    val lobes = listOf(
        Triple(-0.96f, 0.18f, 0.78f),
        Triple(-0.42f, -0.14f, 1.02f),
        Triple(0.18f, -0.26f, 1.12f),
        Triple(0.76f, -0.02f, 0.86f),
        Triple(1.14f, 0.22f, 0.68f)
    )
    lobes.forEach { (ox, oy, radScale) ->
        val center = Offset(cx + r * ox, cy + r * oy)
        val rad = r * radScale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    bodyColor.copy(alpha = alpha * 0.85f),
                    bodyColor.copy(alpha = alpha * 0.48f),
                    bodyColor.copy(alpha = alpha * 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = rad
            ),
            radius = rad,
            center = center
        )
    }

    // Crisp luminous upper sunlit/moonlit crown
    val crownCenter = Offset(cx + r * 0.08f, cy - r * 0.36f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                litTop.copy(alpha = alpha * 0.90f),
                litTop.copy(alpha = alpha * 0.35f),
                Color.Transparent
            ),
            center = crownCenter,
            radius = r * 0.82f
        ),
        radius = r * 0.82f,
        center = crownCenter
    )
}

private fun DrawScope.drawRealisticFogBanks(
    w: Float,
    h: Float,
    driftA: Float,
    driftB: Float,
    breathePhase: Float,
    isFullScreen: Boolean
) {
    val fogSpecs = if (isFullScreen) {
        listOf(
            Triple(0.10f, 0.20f, 0.22f),
            Triple(0.62f, 0.34f, 0.24f),
            Triple(0.28f, 0.50f, 0.26f),
            Triple(0.76f, 0.66f, 0.24f),
            Triple(0.40f, 0.84f, 0.22f)
        )
    } else {
        listOf(
            Triple(0.22f, 0.28f, 0.26f),
            Triple(0.70f, 0.54f, 0.28f),
            Triple(0.38f, 0.80f, 0.25f)
        )
    }

    val mistColor = Color(0xFFEAF3FF)
    fogSpecs.forEachIndexed { idx, (seedX, yFrac, baseAlpha) ->
        val phase = if (idx % 2 == 0) driftA else driftB
        val p = (seedX + phase) % 1f
        val cx = w * (-0.35f + p * 1.70f)
        val cy = h * (yFrac + cos(breathePhase * PI + idx).toFloat() * 0.015f)
        val r = if (isFullScreen) h * 0.20f else h * 0.32f
        val alpha = baseAlpha * (0.85f + 0.15f * breathePhase)

        scale(scaleX = 2.6f, scaleY = 0.62f, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mistColor.copy(alpha = alpha),
                        mistColor.copy(alpha = alpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawRealisticRain(
    w: Float,
    h: Float,
    heavy: Boolean,
    farPhase: Float,
    midPhase: Float,
    nearPhase: Float,
    isFullScreen: Boolean
) {
    val layers = listOf(
        Triple(0, farPhase, 0.22f),
        Triple(1, midPhase, 0.38f),
        Triple(2, nearPhase, 0.62f)
    )

    for ((layerIdx, phase, maxAlpha) in layers) {
        if (!heavy && layerIdx == 2) continue // Lighter, softer layers for drizzle
        val count = when {
            isFullScreen && heavy -> 26 + layerIdx * 10
            isFullScreen -> 22 + layerIdx * 10
            heavy -> 14 + layerIdx * 6
            else -> 12 + layerIdx * 5
        }
        val dx = -w * (if (heavy) 0.044f else 0.026f) * (0.72f + layerIdx * 0.22f)
        val dy = (if (isFullScreen) h * 0.045f else h * 0.14f) * (0.74f + layerIdx * 0.28f)
        val stroke = (if (layerIdx == 2) w * 0.0044f else w * 0.0028f).coerceIn(1.2f, 3.4f)
        val slantRatio = if (heavy) 0.22f else 0.13f

        for (i in 0 until count) {
            val seedX = ((i * 43 + layerIdx * 29 + 11) % 116) / 100f
            val seedY = ((i * 61 + layerIdx * 37 + 7) % 100) / 100f
            // Exact [0f..1f) wrap -> zero teleport
            val pY = (seedY + phase) % 1f
            val progress = -0.14f + pY * 1.28f
            val x = w * (((seedX - progress * slantRatio) % 1.16f + 1.16f) % 1.16f - 0.08f)
            val y = h * progress
            val lenFactor = 0.72f + (i % 4) * 0.16f
            val tail = Offset(x, y)
            val tip = Offset(x + dx * lenFactor, y + dy * lenFactor)
            val dropAlpha = (maxAlpha * (if (isFullScreen) 0.76f else 1.0f) * (0.75f + (i % 4) * 0.08f))
                .coerceIn(0.10f, 0.72f)

            // Linear gradient along each drop: invisible motion-blurred tail -> crisp specular droplet tip
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFCDE9FF).copy(alpha = dropAlpha * 0.48f),
                        Color(0xFFF0F8FF).copy(alpha = dropAlpha)
                    ),
                    start = tail,
                    end = tip
                ),
                start = tail,
                end = tip,
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )

            // Subtle raindrop splash ripple near bottom horizon for foreground drops
            if (layerIdx >= 1 && pY > 0.86f && i % 3 == 0) {
                val splashProgress = ((pY - 0.86f) / 0.14f).coerceIn(0f, 1f)
                val rx = tip.x
                val ry = h * (0.91f + (i % 4) * 0.018f)
                val rippleR = (w * 0.014f + splashProgress * w * 0.018f).coerceAtMost(24f)
                val rippleAlpha = (1f - splashProgress) * dropAlpha * 0.55f
                drawOval(
                    color = Color(0xFFE0F2FF).copy(alpha = rippleAlpha),
                    topLeft = Offset(rx - rippleR, ry - rippleR * 0.25f),
                    size = Size(rippleR * 2f, rippleR * 0.5f),
                    style = Stroke(width = 1.1f)
                )
            }
        }
    }

    // Soft atmospheric ground rain mist
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF9ACFFF).copy(alpha = if (heavy) 0.16f else 0.09f)
            ),
            startY = h * 0.82f,
            endY = h
        ),
        topLeft = Offset(0f, h * 0.82f),
        size = Size(w, h * 0.18f)
    )
}

private fun computeRealisticLightningFlash(lightningPhase: Float): Float {
    return when {
        lightningPhase in 0.15f..0.20f -> 1.0f - abs(lightningPhase - 0.175f) / 0.025f
        lightningPhase in 0.21f..0.27f -> 0.82f * (1.0f - abs(lightningPhase - 0.24f) / 0.03f)
        lightningPhase in 0.64f..0.71f -> 0.92f * (1.0f - abs(lightningPhase - 0.675f) / 0.035f)
        else -> 0f
    }.coerceIn(0f, 1f)
}

private fun DrawScope.drawRealisticLightning(
    w: Float,
    h: Float,
    flashIntensity: Float,
    secondaryStrike: Boolean,
    isFullScreen: Boolean,
    path: Path
) {
    val originX = if (secondaryStrike) w * 0.28f else w * 0.75f
    val originY = h * (if (isFullScreen) 0.11f else 0.15f)
    val spanY = if (isFullScreen) h * 0.38f else h * 0.58f

    // Intra-cloud radial sheet glow + whole-sky illumination
    drawRect(
        color = Color(0xFFBBDFFF).copy(alpha = (if (isFullScreen) 0.10f else 0.16f) * flashIntensity),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFD9EEFF).copy(alpha = 0.62f * flashIntensity),
                Color(0xFFB4B6FF).copy(alpha = 0.22f * flashIntensity),
                Color.Transparent
            ),
            center = Offset(originX, originY + spanY * 0.10f),
            radius = if (isFullScreen) w * 0.60f else h * 0.82f
        ),
        radius = if (isFullScreen) w * 0.60f else h * 0.82f,
        center = Offset(originX, originY + spanY * 0.10f)
    )

    val dir = if (secondaryStrike) 1f else -1f
    // Multi-segment organic bolt
    path.reset()
    path.moveTo(originX, originY)
    path.lineTo(originX + dir * w * 0.026f, originY + spanY * 0.18f)
    path.lineTo(originX - dir * w * 0.012f, originY + spanY * 0.30f)
    path.lineTo(originX + dir * w * 0.044f, originY + spanY * 0.48f)
    path.lineTo(originX + dir * w * 0.004f, originY + spanY * 0.56f)
    path.lineTo(originX + dir * w * 0.056f, originY + spanY * 0.80f)
    path.lineTo(originX + dir * w * 0.030f, originY + spanY * 0.96f)
    // Secondary forks
    path.moveTo(originX - dir * w * 0.012f, originY + spanY * 0.30f)
    path.lineTo(originX - dir * w * 0.052f, originY + spanY * 0.52f)
    path.lineTo(originX - dir * w * 0.068f, originY + spanY * 0.64f)
    path.moveTo(originX + dir * w * 0.044f, originY + spanY * 0.48f)
    path.lineTo(originX + dir * w * 0.078f, originY + spanY * 0.68f)

    // Wide electric blue scatter aura
    drawPath(
        path = path,
        color = Color(0xFF7EC8FF).copy(alpha = 0.34f * flashIntensity),
        style = Stroke(
            width = (w * 0.022f).coerceIn(6f, 16f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
    // Mid bright cyan halo
    drawPath(
        path = path,
        color = Color(0xFFC4E8FF).copy(alpha = 0.62f * flashIntensity),
        style = Stroke(
            width = (w * 0.009f).coerceIn(3f, 7f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
    // Razor-sharp white-gold core
    drawPath(
        path = path,
        color = Color(0xFFFFFCE6).copy(alpha = 0.96f * flashIntensity),
        style = Stroke(
            width = (w * 0.004f).coerceIn(1.5f, 3.2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun DrawScope.drawRealisticNightSky(
    w: Float,
    h: Float,
    denseStars: Boolean,
    moonAlpha: Float,
    breathePhase: Float,
    twinklePhase: Float,
    meteorPhase: Float,
    showMeteor: Boolean,
    isFullScreen: Boolean
) {
    val starCount = when {
        isFullScreen && denseStars -> 58
        isFullScreen -> 26
        denseStars -> 28
        else -> 14
    }
    val maxYFrac = if (isFullScreen) 0.58f else 0.70f
    val baseDim = if (isFullScreen) minOf(w, h) * 0.78f else h

    // Natural 2D R2 quasirandom starfield (zero column/row alignment) + integer twinkle frequencies
    for (i in 0 until starCount) {
        val baseX = ((0.37f + (i + 1) * 0.7548777f) % 1f)
        val baseY = ((0.29f + (i + 1) * 0.5698403f) % 1f)
        val jitterX = sin(i * 12.9898 + 4.1414).toFloat() * 0.022f
        val jitterY = cos(i * 78.233 + 1.6180).toFloat() * 0.022f
        val normX = (baseX + jitterX).coerceIn(0.03f, 0.97f)
        val normY = (baseY + jitterY).coerceIn(0.03f, 0.98f)

        val sx = w * normX
        val sy = h * (0.03f + normY * (maxYFrac - 0.04f))
        val horizonFade = (1f - (normY * 0.45f)).coerceIn(0.45f, 1f)
        val freq = 1 + (i % 3)
        val twinkle = 0.5f + 0.5f * sin(twinklePhase * 2.0 * PI * freq + i * 1.17).toFloat()
        val starAlpha = (if (i % 4 == 0) 0.85f else 0.52f) * (0.30f + 0.70f * twinkle) * horizonFade
        val coreR = (baseDim * (if (i % 5 == 0) 0.0080f else 0.0046f)).coerceIn(1.0f, 2.6f)
        val haloTint = when (i % 5) {
            0 -> Color(0xFFFFF4DC)
            2 -> Color(0xFFA8D0FF)
            else -> Color(0xFFC4DEFF)
        }

        // Soft star glow halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF6FAFF).copy(alpha = starAlpha * 0.72f),
                    haloTint.copy(alpha = starAlpha * 0.24f),
                    Color.Transparent
                ),
                center = Offset(sx, sy),
                radius = coreR * 2.9f
            ),
            radius = coreR * 2.9f,
            center = Offset(sx, sy)
        )
        drawCircle(
            color = Color(0xFFFFFFFF).copy(alpha = starAlpha),
            radius = coreR * (0.85f + 0.32f * twinkle),
            center = Offset(sx, sy)
        )
    }

    // Soft atmospheric moonlight corona + realistic glowing lunar orb
    val moonCenter = Offset(w * 0.84f, h * (if (isFullScreen) 0.13f else 0.22f))
    val coronaR = baseDim * 0.56f * (0.94f + 0.10f * breathePhase)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFE6F0FF).copy(alpha = (0.36f + 0.08f * breathePhase) * moonAlpha),
                Color(0xFF9EC4FF).copy(alpha = 0.14f * moonAlpha),
                Color.Transparent
            ),
            center = moonCenter,
            radius = coronaR
        ),
        radius = coronaR,
        center = moonCenter
    )
    val moonR = baseDim * 0.115f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFCFEFF).copy(alpha = 0.92f * moonAlpha),
                Color(0xFFDCEBFF).copy(alpha = 0.78f * moonAlpha),
                Color(0xFFAAC9F5).copy(alpha = 0.0f)
            ),
            center = Offset(moonCenter.x - moonR * 0.22f, moonCenter.y - moonR * 0.20f),
            radius = moonR * 1.18f
        ),
        radius = moonR * 1.15f,
        center = moonCenter
    )

    // Graceful shooting star with luminous tapered wake
    if (showMeteor && meteorPhase in 0.56f..0.76f) {
        val t = (meteorPhase - 0.56f) / 0.20f
        val fade = sin(t * PI).toFloat()
        val head = Offset(
            w * (0.74f - t * 0.36f),
            h * ((if (isFullScreen) 0.07f else 0.10f) + t * 0.16f)
        )
        val tail = Offset(head.x + w * 0.11f, head.y - h * 0.052f)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f * fade), Color.Transparent),
                start = head,
                end = tail
            ),
            start = head,
            end = tail,
            strokeWidth = (w * 0.0046f).coerceIn(1.5f, 3.0f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f * fade),
            radius = (w * 0.0055f).coerceIn(1.8f, 3.4f),
            center = head
        )
    }
}
