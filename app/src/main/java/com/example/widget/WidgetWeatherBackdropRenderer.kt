package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.model.WidgetThemeStyle
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WeatherBackdropEffect {
    SUNNY_CLEAR,
    PARTLY_CLOUDY_DAY,
    OVERCAST_CLOUDY,
    FOG_MIST,
    DRIZZLE_LIGHT_RAIN,
    HEAVY_RAIN,
    THUNDERSTORM,
    NIGHT_CLEAR,
    NIGHT_CLOUDY;

    val labelVi: String
        get() = when (this) {
            SUNNY_CLEAR -> "Nắng rực rỡ & tia nắng dịu"
            PARTLY_CLOUDY_DAY -> "Nắng nhẹ & mây trôi"
            OVERCAST_CLOUDY -> "Mây dày chuyển động"
            FOG_MIST -> "Sương mù bồng bềnh"
            DRIZZLE_LIGHT_RAIN -> "Mưa rơi nhẹ"
            HEAVY_RAIN -> "Mưa rào dày hạt"
            THUNDERSTORM -> "Mưa dông & chớp sét"
            NIGHT_CLEAR -> "Đêm trăng & sao lấp lánh"
            NIGHT_CLOUDY -> "Đêm mây trôi & ánh trăng"
        }
}

object WidgetWeatherBackdropRenderer {

    fun resolveEffect(weatherCode: Int, isDay: Boolean): WeatherBackdropEffect = when {
        weatherCode in listOf(95, 96, 99) -> WeatherBackdropEffect.THUNDERSTORM
        weatherCode in listOf(63, 65, 67, 81, 82, 86) -> WeatherBackdropEffect.HEAVY_RAIN
        weatherCode in listOf(51, 53, 55, 56, 57, 61, 66, 71, 73, 75, 77, 80, 85) ->
            WeatherBackdropEffect.DRIZZLE_LIGHT_RAIN
        weatherCode in listOf(45, 48) -> WeatherBackdropEffect.FOG_MIST
        !isDay && weatherCode in listOf(0, 1) -> WeatherBackdropEffect.NIGHT_CLEAR
        !isDay -> WeatherBackdropEffect.NIGHT_CLOUDY
        weatherCode in listOf(0, 1) -> WeatherBackdropEffect.SUNNY_CLEAR
        weatherCode == 2 -> WeatherBackdropEffect.PARTLY_CLOUDY_DAY
        else -> WeatherBackdropEffect.OVERCAST_CLOUDY
    }

    fun resolveBackgroundDrawableRes(
        solarTheme: WidgetThemeStyle,
        effect: WeatherBackdropEffect
    ): Int = when (effect) {
        WeatherBackdropEffect.THUNDERSTORM -> R.drawable.bg_widget_storm
        WeatherBackdropEffect.HEAVY_RAIN,
        WeatherBackdropEffect.DRIZZLE_LIGHT_RAIN -> R.drawable.bg_widget_rain
        WeatherBackdropEffect.FOG_MIST -> R.drawable.bg_widget_fog
        WeatherBackdropEffect.OVERCAST_CLOUDY -> R.drawable.bg_widget_cloudy
        WeatherBackdropEffect.NIGHT_CLEAR -> R.drawable.bg_weather_widget
        WeatherBackdropEffect.NIGHT_CLOUDY -> R.drawable.bg_widget_night_cloudy
        WeatherBackdropEffect.SUNNY_CLEAR,
        WeatherBackdropEffect.PARTLY_CLOUDY_DAY -> when (solarTheme) {
            WidgetThemeStyle.DAWN_MIST -> R.drawable.bg_widget_dawn
            WidgetThemeStyle.SKY_BRIGHT -> R.drawable.bg_widget_sky
            WidgetThemeStyle.SUNSET_AMBER -> R.drawable.bg_widget_sunset
            WidgetThemeStyle.OCEAN_NIGHT -> R.drawable.bg_weather_widget
        }
    }

    val allAnimationProgressBarIds: List<Int> = listOf(
        R.id.widget_fx_sunny,
        R.id.widget_fx_partly_cloudy,
        R.id.widget_fx_cloudy,
        R.id.widget_fx_fog,
        R.id.widget_fx_rain,
        R.id.widget_fx_heavy_rain,
        R.id.widget_fx_storm,
        R.id.widget_fx_night_clear,
        R.id.widget_fx_night_cloudy
    )

    fun resolveAnimationProgressBarId(effect: WeatherBackdropEffect): Int = when (effect) {
        WeatherBackdropEffect.SUNNY_CLEAR -> R.id.widget_fx_sunny
        WeatherBackdropEffect.PARTLY_CLOUDY_DAY -> R.id.widget_fx_partly_cloudy
        WeatherBackdropEffect.OVERCAST_CLOUDY -> R.id.widget_fx_cloudy
        WeatherBackdropEffect.FOG_MIST -> R.id.widget_fx_fog
        WeatherBackdropEffect.DRIZZLE_LIGHT_RAIN -> R.id.widget_fx_rain
        WeatherBackdropEffect.HEAVY_RAIN -> R.id.widget_fx_heavy_rain
        WeatherBackdropEffect.THUNDERSTORM -> R.id.widget_fx_storm
        WeatherBackdropEffect.NIGHT_CLEAR -> R.id.widget_fx_night_clear
        WeatherBackdropEffect.NIGHT_CLOUDY -> R.id.widget_fx_night_cloudy
    }

    fun resolveGradientColorInts(
        solarTheme: WidgetThemeStyle,
        effect: WeatherBackdropEffect
    ): IntArray {
        val base = when (solarTheme) {
            WidgetThemeStyle.DAWN_MIST -> intArrayOf(
                Color.parseColor("#294D88"),
                Color.parseColor("#5478BC"),
                Color.parseColor("#DA916A")
            )
            WidgetThemeStyle.SKY_BRIGHT -> intArrayOf(
                Color.parseColor("#1D5BC4"),
                Color.parseColor("#357AD9"),
                Color.parseColor("#589CE8")
            )
            WidgetThemeStyle.SUNSET_AMBER -> intArrayOf(
                Color.parseColor("#1B1F42"),
                Color.parseColor("#512F52"),
                Color.parseColor("#AE533B")
            )
            WidgetThemeStyle.OCEAN_NIGHT -> intArrayOf(
                Color.parseColor("#081730"),
                Color.parseColor("#112F59"),
                Color.parseColor("#1A477A")
            )
        }

        val weatherTint = when (effect) {
            WeatherBackdropEffect.THUNDERSTORM -> intArrayOf(
                Color.parseColor("#121730"),
                Color.parseColor("#1F2A4D"),
                Color.parseColor("#2D3D6B")
            ) to 0.72f
            WeatherBackdropEffect.HEAVY_RAIN -> intArrayOf(
                Color.parseColor("#1B2E4E"),
                Color.parseColor("#2A4670"),
                Color.parseColor("#3E6291")
            ) to 0.65f
            WeatherBackdropEffect.DRIZZLE_LIGHT_RAIN -> intArrayOf(
                Color.parseColor("#223F6B"),
                Color.parseColor("#385F91"),
                Color.parseColor("#517EB0")
            ) to 0.52f
            WeatherBackdropEffect.FOG_MIST -> intArrayOf(
                Color.parseColor("#3D5575"),
                Color.parseColor("#5A7596"),
                Color.parseColor("#7D97B5")
            ) to 0.58f
            WeatherBackdropEffect.OVERCAST_CLOUDY -> intArrayOf(
                Color.parseColor("#2E4F80"),
                Color.parseColor("#476D9E"),
                Color.parseColor("#658CB8")
            ) to 0.48f
            WeatherBackdropEffect.NIGHT_CLEAR -> intArrayOf(
                Color.parseColor("#07132B"),
                Color.parseColor("#0E254D"),
                Color.parseColor("#183B73")
            ) to 0.80f
            WeatherBackdropEffect.NIGHT_CLOUDY -> intArrayOf(
                Color.parseColor("#0D1B36"),
                Color.parseColor("#182E54"),
                Color.parseColor("#254370")
            ) to 0.75f
            else -> null
        }

        if (weatherTint == null) return base
        val (target, ratio) = weatherTint
        return intArrayOf(
            ColorUtils.blendARGB(base[0], target[0], ratio),
            ColorUtils.blendARGB(base[1], target[1], ratio),
            ColorUtils.blendARGB(base[2], target[2], ratio)
        )
    }

    fun renderBackdropBitmap(
        widthDp: Float,
        heightDp: Float,
        solarTheme: WidgetThemeStyle,
        weatherCode: Int,
        isDay: Boolean,
        sizeBucketCount: Int = 1
    ): Bitmap {
        val safeBuckets = sizeBucketCount.coerceIn(1, 6)
        val aspect = (widthDp / heightDp.coerceAtLeast(1f)).coerceIn(1.15f, 3.8f)
        // Stay comfortably below Android's 1MB RemoteViews Binder parcel ceiling across all size buckets
        val maxPixelsPerBitmap = 140_000f / safeBuckets
        val targetWidth = kotlin.math.sqrt(maxPixelsPerBitmap * aspect)
            .roundToInt()
            .coerceIn(180, 380)
        val targetHeight = (targetWidth / aspect)
            .roundToInt()
            .coerceIn(84, 240)

        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = targetWidth.toFloat()
        val h = targetHeight.toFloat()
        val scale = w / widthDp.coerceAtLeast(160f)
        val cornerRadius = (24f * scale).coerceIn(12f, h * 0.42f)

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w, h), cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val effect = resolveEffect(weatherCode, isDay)
        val gradColors = resolveGradientColorInts(solarTheme, effect)

        // 1. Base opaque sky gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w * 0.25f, h,
                gradColors,
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Real-time atmospheric weather effects
        when (effect) {
            WeatherBackdropEffect.SUNNY_CLEAR -> drawSunnyEffect(canvas, w, h, solarTheme)
            WeatherBackdropEffect.PARTLY_CLOUDY_DAY -> {
                drawSunnyEffect(canvas, w, h, solarTheme, sunIntensity = 0.72f)
                drawClouds(canvas, w, h, count = 3, isDark = false, alphaBoost = 1.0f)
            }
            WeatherBackdropEffect.OVERCAST_CLOUDY -> {
                drawClouds(canvas, w, h, count = 5, isDark = false, alphaBoost = 1.15f)
            }
            WeatherBackdropEffect.FOG_MIST -> {
                drawClouds(canvas, w, h, count = 2, isDark = false, alphaBoost = 0.7f)
                drawFogBands(canvas, w, h)
            }
            WeatherBackdropEffect.DRIZZLE_LIGHT_RAIN -> {
                drawClouds(canvas, w, h, count = 4, isDark = true, alphaBoost = 0.9f)
                drawRainStreaks(canvas, w, h, heavy = false)
            }
            WeatherBackdropEffect.HEAVY_RAIN -> {
                drawClouds(canvas, w, h, count = 5, isDark = true, alphaBoost = 1.15f)
                drawRainStreaks(canvas, w, h, heavy = true)
            }
            WeatherBackdropEffect.THUNDERSTORM -> {
                drawClouds(canvas, w, h, count = 5, isDark = true, alphaBoost = 1.25f)
                drawLightningBolts(canvas, w, h)
                drawRainStreaks(canvas, w, h, heavy = true)
            }
            WeatherBackdropEffect.NIGHT_CLEAR -> {
                drawStars(canvas, w, h, dense = true)
                drawMoon(canvas, w, h, haloAlpha = 1.0f)
            }
            WeatherBackdropEffect.NIGHT_CLOUDY -> {
                drawStars(canvas, w, h, dense = false)
                drawMoon(canvas, w, h, haloAlpha = 0.55f)
                drawClouds(canvas, w, h, count = 4, isDark = true, alphaBoost = 0.95f)
            }
        }

        // 3. Subtle bottom contrast vignette so bottom text stays ultra readable
        val contrastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.52f, 0f, h,
                Color.TRANSPARENT,
                Color.argb(56, 4, 10, 24),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.52f, w, h, contrastPaint)

        canvas.restore()

        // 4. Crisp subtle outer highlight border
        val borderColor = if (solarTheme == WidgetThemeStyle.SUNSET_AMBER &&
            effect in listOf(WeatherBackdropEffect.SUNNY_CLEAR, WeatherBackdropEffect.PARTLY_CLOUDY_DAY)
        ) {
            Color.argb(85, 255, 211, 153)
        } else {
            Color.argb(72, 255, 255, 255)
        }
        val strokeWidth = (1.1f * scale).coerceIn(1f, 2.5f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            this.strokeWidth = strokeWidth
        }
        val half = strokeWidth * 0.5f
        canvas.drawRoundRect(
            RectF(half, half, w - half, h - half),
            cornerRadius,
            cornerRadius,
            borderPaint
        )

        return bitmap
    }

    private fun drawSunnyEffect(
        canvas: Canvas,
        w: Float,
        h: Float,
        solarTheme: WidgetThemeStyle,
        sunIntensity: Float = 1.0f
    ) {
        val sunX = w * 0.84f
        val sunY = h * 0.22f
        val haloRadius = h * 0.72f
        val warmTint = if (solarTheme == WidgetThemeStyle.SUNSET_AMBER || solarTheme == WidgetThemeStyle.DAWN_MIST) {
            Color.rgb(255, 198, 118)
        } else {
            Color.rgb(255, 232, 148)
        }

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sunX, sunY, haloRadius,
                intArrayOf(
                    ColorUtils.setAlphaComponent(warmTint, (135 * sunIntensity).toInt()),
                    ColorUtils.setAlphaComponent(warmTint, (46 * sunIntensity).toInt()),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(sunX, sunY, haloRadius, haloPaint)

        // Soft sunbeams fanning gently down-left
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = ColorUtils.setAlphaComponent(Color.WHITE, (22 * sunIntensity).toInt())
        }
        val angles = listOf(140f, 162f, 185f, 206f)
        angles.forEach { deg ->
            val rad1 = Math.toRadians((deg - 5.5).toDouble())
            val rad2 = Math.toRadians((deg + 5.5).toDouble())
            val beamLen = w * 0.78f
            val path = Path().apply {
                moveTo(sunX, sunY)
                lineTo(sunX + (cos(rad1) * beamLen).toFloat(), sunY - (sin(rad1) * beamLen).toFloat())
                lineTo(sunX + (cos(rad2) * beamLen).toFloat(), sunY - (sin(rad2) * beamLen).toFloat())
                close()
            }
            canvas.drawPath(path, beamPaint)
        }

        // Core sun disc
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.rgb(255, 240, 178), (92 * sunIntensity).toInt())
        }
        canvas.drawCircle(sunX, sunY, h * 0.14f, corePaint)
    }

    private fun drawClouds(
        canvas: Canvas,
        w: Float,
        h: Float,
        count: Int,
        isDark: Boolean,
        alphaBoost: Float
    ) {
        data class CloudSpec(val cx: Float, val cy: Float, val scale: Float, val alpha: Int)
        val specs = listOf(
            CloudSpec(0.76f, 0.24f, 1.05f, 52),
            CloudSpec(0.32f, 0.16f, 0.86f, 38),
            CloudSpec(0.56f, 0.36f, 0.92f, 34),
            CloudSpec(0.16f, 0.30f, 0.78f, 30),
            CloudSpec(0.88f, 0.56f, 0.85f, 28)
        )

        val baseColor = if (isDark) Color.rgb(176, 198, 228) else Color.WHITE
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        specs.take(count).forEach { spec ->
            val a = (spec.alpha * alphaBoost).roundToInt().coerceIn(16, 110)
            paint.color = ColorUtils.setAlphaComponent(baseColor, a)
            val cx = w * spec.cx
            val cy = h * spec.cy
            val r = h * 0.18f * spec.scale
            canvas.drawCircle(cx - r * 0.9f, cy + r * 0.18f, r * 0.72f, paint)
            canvas.drawCircle(cx - r * 0.18f, cy - r * 0.24f, r * 0.95f, paint)
            canvas.drawCircle(cx + r * 0.65f, cy + r * 0.04f, r * 0.78f, paint)
            canvas.drawRoundRect(
                RectF(cx - r * 1.55f, cy - r * 0.05f, cx + r * 1.4f, cy + r * 0.92f),
                r * 0.45f,
                r * 0.45f,
                paint
            )
        }
    }

    private fun drawFogBands(canvas: Canvas, w: Float, h: Float) {
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val bands = listOf(
            Triple(0.34f, 0.14f, 44),
            Triple(0.54f, 0.18f, 56),
            Triple(0.76f, 0.20f, 48)
        )
        bands.forEach { (yFrac, hFrac, alpha) ->
            val top = h * yFrac
            val bandH = h * hFrac
            bandPaint.shader = LinearGradient(
                0f, top, 0f, top + bandH,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(alpha, 232, 242, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, top, w, top + bandH, bandPaint)
        }
    }

    private fun drawRainStreaks(canvas: Canvas, w: Float, h: Float, heavy: Boolean) {
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeWidth = (if (heavy) w * 0.0052f else w * 0.0038f).coerceIn(1.1f, 2.6f)
        }
        val count = if (heavy) 34 else 20
        val dx = -w * (if (heavy) 0.055f else 0.036f)
        val dy = h * (if (heavy) 0.18f else 0.12f)

        for (i in 0 until count) {
            val x = w * (((i * 37 + 13) % 100) / 100f)
            val y = h * (((i * 53 + 7) % 92) / 100f)
            val lenFactor = 0.72f + ((i % 4) * 0.15f)
            val alpha = if (heavy) 72 + (i % 4) * 18 else 52 + (i % 4) * 14
            streakPaint.color = Color.argb(alpha.coerceIn(36, 130), 210, 235, 255)
            canvas.drawLine(x, y, x + dx * lenFactor, y + dy * lenFactor, streakPaint)
        }

        // Subtle splash mist near the bottom edge
        val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.78f, 0f, h,
                Color.TRANSPARENT,
                Color.argb(if (heavy) 48 else 28, 175, 214, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.78f, w, h, mistPaint)
    }

    private fun drawLightningBolts(canvas: Canvas, w: Float, h: Float) {
        val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.78f, h * 0.25f, h * 0.55f,
                intArrayOf(
                    Color.argb(95, 165, 212, 255),
                    Color.argb(28, 198, 176, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.78f, h * 0.25f, h * 0.55f, flashPaint)

        val boltPath = Path().apply {
            moveTo(w * 0.77f, h * 0.16f)
            lineTo(w * 0.73f, h * 0.38f)
            lineTo(w * 0.78f, h * 0.39f)
            lineTo(w * 0.72f, h * 0.68f)
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (w * 0.014f).coerceIn(2.6f, 5.5f)
            color = Color.argb(92, 168, 224, 255)
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (w * 0.0055f).coerceIn(1.2f, 2.4f)
            color = Color.argb(215, 255, 246, 198)
        }
        canvas.drawPath(boltPath, glowPaint)
        canvas.drawPath(boltPath, corePaint)
    }

    private fun drawMoon(canvas: Canvas, w: Float, h: Float, haloAlpha: Float) {
        val mx = w * 0.85f
        val my = h * 0.24f
        val haloR = h * 0.45f

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                mx, my, haloR,
                intArrayOf(
                    Color.argb((110 * haloAlpha).toInt(), 216, 232, 255),
                    Color.argb((36 * haloAlpha).toInt(), 160, 198, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(mx, my, haloR, haloPaint)

        val moonR = h * 0.115f
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((185 * haloAlpha).toInt(), 242, 247, 255)
        }
        canvas.drawCircle(mx, my, moonR, moonPaint)
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, dense: Boolean) {
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val count = if (dense) 26 else 12
        for (i in 0 until count) {
            val sx = w * (((i * 43 + 19) % 94 + 3) / 100f)
            val sy = h * (((i * 29 + 11) % 66 + 4) / 100f)
            val r = (h * (if (i % 5 == 0) 0.012f else 0.007f)).coerceIn(0.9f, 2.4f)
            val alpha = if (i % 3 == 0) 175 else 105
            starPaint.color = Color.argb(alpha, 238, 246, 255)
            canvas.drawCircle(sx, sy, r, starPaint)
        }
    }
}
