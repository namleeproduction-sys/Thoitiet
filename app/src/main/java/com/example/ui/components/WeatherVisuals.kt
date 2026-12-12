package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SpatialGlassCausticTop
import com.example.ui.theme.SpatialGlassInnerLip
import com.example.ui.theme.SpatialGlassShadow
import com.example.ui.theme.SpatialGlassSpecBottom
import com.example.ui.theme.SpatialGlassSpecMid
import com.example.ui.theme.SpatialGlassSpecTop
import com.example.ui.theme.SpatialGlassTintDark
import com.example.ui.theme.SpatialGlassTintElevated
import com.example.ui.theme.SpatialGlassTintRecessed
import com.example.ui.theme.StormIndigo
import com.example.ui.theme.TextSecondary

/**
 * Single-line text that automatically scales down its font size until it fits
 * inside the available width cleanly without wrapping onto a second line.
 */
@Composable
fun AutoFitSingleLineText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 9.sp,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val baseSize = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    var scaledFontSize by remember(text, baseSize) { mutableStateOf(baseSize) }
    var readyToDraw by remember(text, baseSize) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        style = style.copy(fontSize = scaledFontSize),
        maxLines = 1,
        softWrap = false,
        overflow = overflow,
        textAlign = textAlign,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        onTextLayout = { result ->
            if (result.hasVisualOverflow && scaledFontSize.value > minFontSize.value + 0.1f) {
                val nextSize = (scaledFontSize.value * 0.9f).coerceAtLeast(minFontSize.value)
                if (nextSize < scaledFontSize.value - 0.1f) {
                    scaledFontSize = nextSize.sp
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
    )
}

/**
 * 3D Spatial Glass floating surface modifier.
 * Simulates physical thick frosted glass suspended in space:
 * 1. Deep soft ambient spatial shadow (Z-depth elevation).
 * 2. Translucent refractive tinted glass core + diagonal frost gradient.
 * 3. Optional upper-left radial accent light scatter.
 * 4. Top-edge caustic glass sheen + bottom inner depth bevel.
 * 5. Razor-sharp 3D chamfered diagonal specular rim (top-left light catch + bottom-right edge exit).
 */
fun Modifier.spatialGlassSurface(
    cornerRadius: Dp = 26.dp,
    highlightAccent: Color? = null,
    elevation: Dp = 14.dp,
    elevated: Boolean = false
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = SpatialGlassShadow,
            spotColor = highlightAccent?.copy(alpha = 0.28f) ?: SpatialGlassShadow
        )
        .clip(shape)
        .drawBehind {
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val corner = CornerRadius(radiusPx, radiusPx)

            // 1. Base translucent optical glass body (cool smoked frost)
            val baseTop = if (elevated) SpatialGlassTintElevated else SpatialGlassTintDark
            val baseBot = if (elevated) Color(0x660B1D36) else Color(0x54071529)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(baseTop, baseBot),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                cornerRadius = corner
            )

            // 2. Frosted milky glass luminosity gradient (top-left brighter, bottom-right cooler)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (elevated) 0.20f else 0.14f),
                        Color(0xFFD9EEFF).copy(alpha = if (elevated) 0.08f else 0.05f),
                        Color(0xFFB3D9FF).copy(alpha = if (elevated) 0.11f else 0.08f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.85f, size.height)
                ),
                cornerRadius = corner
            )

            // 3. Ambient radial accent light scatter (simulating colored light refracting inside glass)
            if (highlightAccent != null) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            highlightAccent.copy(alpha = if (elevated) 0.24f else 0.16f),
                            highlightAccent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.08f),
                        radius = size.maxDimension * 0.85f
                    ),
                    cornerRadius = corner
                )
            }

            // 4. Upper volumetric caustic sheen (curved glass reflection band near top edge)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SpatialGlassCausticTop,
                        Color.White.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * 0.36f).coerceAtMost(96.dp.toPx())
                ),
                cornerRadius = corner
            )

            // 5. Lower subtle internal thickness shadow (adds physical 3D glass thickness)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x2E020814)
                    ),
                    startY = size.height * 0.72f,
                    endY = size.height
                ),
                cornerRadius = corner
            )
        }
        .drawWithContent {
            drawContent()
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val strokePx = 1.2.dp.toPx()
            val halfStroke = strokePx / 2f

            // Inner chamfered top highlight bevel (1.5dp inset from outer edge)
            val insetPx = 1.5.dp.toPx()
            val innerCorner = CornerRadius(
                (radiusPx - insetPx).coerceAtLeast(0f),
                (radiusPx - insetPx).coerceAtLeast(0f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SpatialGlassInnerLip,
                        Color.Transparent,
                        Color(0x16FFFFFF)
                    ),
                    startY = 0f,
                    endY = size.height
                ),
                topLeft = Offset(insetPx, insetPx),
                size = Size(
                    (size.width - insetPx * 2f).coerceAtLeast(0f),
                    (size.height - insetPx * 2f).coerceAtLeast(0f)
                ),
                cornerRadius = innerCorner,
                style = Stroke(width = 0.75.dp.toPx())
            )

            // Outer 3D diagonal specular rim (top-left bright catch light -> bottom-right refractive edge)
            val rimColors = if (highlightAccent != null) {
                listOf(
                    Color.White.copy(alpha = 0.56f),
                    highlightAccent.copy(alpha = 0.42f),
                    SpatialGlassSpecMid,
                    highlightAccent.copy(alpha = 0.24f),
                    SpatialGlassSpecBottom
                )
            } else {
                listOf(
                    SpatialGlassSpecTop,
                    Color.White.copy(alpha = 0.28f),
                    SpatialGlassSpecMid,
                    Color.White.copy(alpha = 0.10f),
                    SpatialGlassSpecBottom
                )
            }
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = rimColors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(
                    (size.width - strokePx).coerceAtLeast(0f),
                    (size.height - strokePx).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(
                    (radiusPx - halfStroke).coerceAtLeast(0f),
                    (radiusPx - halfStroke).coerceAtLeast(0f)
                ),
                style = Stroke(width = strokePx)
            )
        }
}

/**
 * Recessed 3D frosted glass well for nested tiles, chips, and input troughs.
 * Creates crisp physical relief (sunken dark top bevel + soft illuminated bottom lip).
 */
fun Modifier.spatialGlassRecessedWell(
    cornerRadius: Dp = 16.dp,
    accentGlow: Color? = null,
    selected: Boolean = false
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .drawBehind {
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val corner = CornerRadius(radiusPx, radiusPx)

            if (selected && accentGlow != null) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentGlow.copy(alpha = 0.30f),
                            accentGlow.copy(alpha = 0.14f),
                            Color(0x380B2240)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = corner
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.45f
                    ),
                    cornerRadius = corner
                )
            } else {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            SpatialGlassTintRecessed,
                            Color(0x280D223D),
                            Color(0x16FFFFFF)
                        )
                    ),
                    cornerRadius = corner
                )
            }
        }
        .drawWithContent {
            drawContent()
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val strokePx = if (selected) 1.2.dp.toPx() else 0.9.dp.toPx()
            val half = strokePx / 2f

            val borderBrush = if (selected && accentGlow != null) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        accentGlow.copy(alpha = 0.72f),
                        accentGlow.copy(alpha = 0.30f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0x36020814),
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.28f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            }
            drawRoundRect(
                brush = borderBrush,
                topLeft = Offset(half, half),
                size = Size(
                    (size.width - strokePx).coerceAtLeast(0f),
                    (size.height - strokePx).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(
                    (radiusPx - half).coerceAtLeast(0f),
                    (radiusPx - half).coerceAtLeast(0f)
                ),
                style = Stroke(width = strokePx)
            )
        }
}

@Composable
fun GlassWeatherCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    highlightAccent: Color? = null,
    contentPadding: Dp = 18.dp,
    elevated: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.spatialGlassSurface(
            cornerRadius = cornerRadius,
            highlightAccent = highlightAccent,
            elevation = if (elevated) 18.dp else 12.dp,
            elevated = elevated
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * 3D Convex Spatial Glass circular orb button (meets 48.dp accessibility touch target).
 */
@Composable
fun SpatialGlassIconOrb(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentGlow: Color? = null,
    visualSize: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = SpatialGlassShadow,
                    spotColor = accentGlow?.copy(alpha = 0.35f) ?: SpatialGlassShadow
                )
                .clip(CircleShape)
                .drawBehind {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    // Translucent spherical glass body
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (accentGlow ?: Color(0xFFBFE6FF)).copy(alpha = 0.24f),
                                Color(0x780A1D38),
                                Color(0x98061224)
                            ),
                            center = Offset(size.width * 0.35f, size.height * 0.28f),
                            radius = radius * 1.35f
                        ),
                        radius = radius,
                        center = center
                    )
                    // Top convex specular meniscus highlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.36f, size.height * 0.22f),
                            radius = radius * 0.65f
                        ),
                        radius = radius * 0.85f,
                        center = center
                    )
                }
                .drawWithContent {
                    drawContent()
                    val strokePx = 1.15.dp.toPx()
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.62f),
                                (accentGlow ?: Color.White).copy(alpha = 0.22f),
                                Color(0x40BEE6FF)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        radius = size.minDimension / 2f - strokePx / 2f,
                        style = Stroke(width = strokePx)
                    )
                },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Non-interactive 3D frosted circular glass badge for section or header icons.
 */
@Composable
fun SpatialGlassIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 28.dp,
    iconSize: Dp = 15.dp
) {
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .drawBehind {
                val radius = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.32f),
                            tint.copy(alpha = 0.12f),
                            Color(0x54081930)
                        ),
                        center = Offset(size.width * 0.35f, size.height * 0.3f),
                        radius = radius * 1.25f
                    )
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            tint.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.16f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = radius - 0.6.dp.toPx(),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun CardSectionHeader(
    icon: ImageVector,
    title: String,
    iconTint: Color = SkyCyan,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpatialGlassIconBadge(
            icon = icon,
            tint = iconTint,
            badgeSize = 26.dp,
            iconSize = 14.dp
        )
        Spacer(modifier = Modifier.width(9.dp))
        AutoFitSingleLineText(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            minFontSize = 9.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailing.invoke()
        }
    }
}

@Composable
fun WeatherConditionIcon(
    weatherCode: Int,
    isDay: Boolean,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val drawableRes = weatherDrawableRes(weatherCode, isDay)
    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = stringResource(R.string.cd_weather_icon),
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

fun weatherDrawableRes(weatherCode: Int, isDay: Boolean): Int {
    return when {
        weatherCode in listOf(95, 96, 99) -> R.drawable.ic_widget_storm
        weatherCode in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82) -> R.drawable.ic_widget_rain
        !isDay && weatherCode in listOf(0, 1) -> R.drawable.ic_widget_night
        !isDay -> R.drawable.ic_widget_night_cloudy
        weatherCode == 0 -> R.drawable.ic_widget_sun
        weatherCode in listOf(1, 2) -> R.drawable.ic_widget_partly_cloudy
        weatherCode in listOf(3, 45, 48) -> R.drawable.ic_widget_cloud
        else -> R.drawable.ic_widget_partly_cloudy
    }
}

fun weatherIconAndTint(weatherCode: Int, isDay: Boolean): Pair<ImageVector, Color> {
    return when (weatherCode) {
        0 -> if (isDay) Icons.Rounded.WbSunny to SolarAmber else Icons.Rounded.NightsStay to Color(0xFFD6E4FF)
        1 -> if (isDay) Icons.Rounded.WbSunny to SolarGold else Icons.Rounded.NightsStay to Color(0xFFC2D7FF)
        2 -> Icons.Rounded.FilterDrama to if (isDay) Color(0xFFFFE082) else Color(0xFFBACBE8)
        3 -> Icons.Rounded.WbCloudy to Color(0xFFC8D8EB)
        45, 48 -> Icons.Rounded.BlurOn to Color(0xFFB8CADB)
        51, 53, 55, 56, 57 -> Icons.Rounded.Grain to SkyCyan
        61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.WaterDrop to Color(0xFF38BDF8)
        71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit to Color(0xFFE0F2FE)
        95, 96, 99 -> Icons.Rounded.Thunderstorm to StormIndigo
        else -> Icons.Rounded.Cloud to Color(0xFFD0DEEE)
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(50),
                clip = false,
                ambientColor = SpatialGlassShadow,
                spotColor = accentColor.copy(alpha = 0.30f)
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.26f),
                        Color(0x6E091A33)
                    )
                )
            )
            .drawWithContent {
                drawContent()
                val strokePx = 1.dp.toPx()
                val r = size.height / 2f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.52f),
                            accentColor.copy(alpha = 0.62f),
                            accentColor.copy(alpha = 0.25f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokePx)
                )
            }
    ) {
        AutoFitSingleLineText(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            minFontSize = 9.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}
