package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.VietnamCitiesCatalog
import com.example.model.VietnamLocation
import com.example.model.VietnamRegion
import com.example.model.WeatherInterpreter
import com.example.ui.WeatherUiState
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.SpatialGlassIconBadge
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.spatialGlassRecessedWell
import com.example.ui.components.spatialGlassSurface
import com.example.ui.theme.OutfitNumericFontFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpatialGlassShadow
import com.example.ui.theme.SpatialGlassSpecBottom
import com.example.ui.theme.SpatialGlassSpecTop
import com.example.ui.theme.SpatialGlassTintDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun LocationsScreen(
    uiState: WeatherUiState,
    onRequestGps: () -> Unit,
    onSelectLocation: (VietnamLocation) -> Unit,
    onSaveLocation: (VietnamLocation) -> Unit,
    onRemoveLocation: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRegionSelect: (VietnamRegion) -> Unit,
    modifier: Modifier = Modifier
) {
    val catalogCities = when (uiState.selectedRegion) {
        VietnamRegion.ALL -> VietnamCitiesCatalog.cities
        else -> VietnamCitiesCatalog.cities.filter { it.region == uiState.selectedRegion.label }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalPad = when {
            maxWidth >= 680.dp -> 24.dp
            maxWidth < 380.dp -> 12.dp
            else -> 16.dp
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "title") {
                Column {
                    AutoFitSingleLineText(
                        text = "Địa điểm Việt Nam",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                        minFontSize = 22.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Định vị GPS chuẩn xác hoặc chọn nhanh 34 tỉnh, thành phố sau sáp nhập",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Atmospheric Vietnam Hero GPS Banner Card framed in 3D Spatial Glass
            item(key = "gps_hero_card") {
                val heroShape = RoundedCornerShape(26.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = heroShape,
                            clip = false,
                            ambientColor = SpatialGlassShadow,
                            spotColor = SkyCyan.copy(alpha = 0.28f)
                        )
                        .clip(heroShape)
                        .drawWithContent {
                            drawContent()
                            val strokePx = 1.3.dp.toPx()
                            val r = 26.dp.toPx() - strokePx / 2f
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        SpatialGlassSpecTop,
                                        SkyCyan.copy(alpha = 0.45f),
                                        Color.White.copy(alpha = 0.14f),
                                        SpatialGlassSpecBottom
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
                        .testTag("gps_hero_banner")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vietnam_sky_hero_1796828953483),
                        contentDescription = stringResource(R.string.cd_vietnam_hero),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x52081933),
                                        Color(0xCC061224)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.activeLocation.isGps) {
                                    "ĐANG DÙNG GPS CHÍNH XÁC"
                                } else {
                                    "ĐỊNH VỊ VỆ TINH GPS"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = SkyCyan
                            )
                        }

                        Column {
                            AutoFitSingleLineText(
                                text = if (uiState.activeLocation.isGps) {
                                    uiState.activeLocation.name
                                } else {
                                    "Xác định vị trí hiện tại của bạn"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                minFontSize = 15.sp
                            )
                            val detail = if (uiState.activeLocation.isGps) {
                                val acc = uiState.activeLocation.accuracyMeters?.let { "Sai số ±${it.roundToInt()}m · " }.orEmpty()
                                "$acc${uiState.activeLocation.coordinatesFormatted}"
                            } else {
                                "Hỗ trợ Fused GPS & nhận diện Xã, Phường, Đặc khu · Tỉnh/TP"
                            }
                            AutoFitSingleLineText(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                minFontSize = 10.sp
                            )
                        }

                        Button(
                            onClick = onRequestGps,
                            modifier = Modifier.testTag("locations_gps_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyCyan,
                                contentColor = SkyMidnight
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (uiState.isLocatingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = SkyMidnight,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Đang định vị GPS...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Định vị vị trí hiện tại")
                            }
                        }
                    }
                }
            }

            // Search input for any district/city across Vietnam
            item(key = "search_bar") {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input"),
                    placeholder = {
                        Text(
                            text = "Tìm tỉnh, thành phố, xã, phường, đặc khu...",
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search_city),
                            tint = SkyCyan
                        )
                    },
                    trailingIcon = {
                        if (uiState.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = SkyCyan,
                                strokeWidth = 2.dp
                            )
                        } else if (uiState.searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SkyCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                        focusedContainerColor = SpatialGlassTintDark,
                        unfocusedContainerColor = Color(0x5808172E),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            // Search results section
            if (uiState.searchQuery.isNotBlank()) {
                item(key = "search_results_header") {
                    Text(
                        text = "Kết quả tìm kiếm (${uiState.searchResults.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                if (uiState.searchResults.isEmpty() && !uiState.isSearching) {
                    item(key = "search_empty") {
                        GlassWeatherCard {
                            Text(
                                text = "Không tìm thấy địa điểm khớp với \"${uiState.searchQuery}\". Hãy thử tên tỉnh hoặc thành phố (VD: Đà Lạt, Phú Quốc, Cần Thơ).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(uiState.searchResults, key = { "search_${it.id}_${it.latitude}" }) { loc ->
                        val isSaved = uiState.savedLocations.any { it.id == loc.id }
                        LocationCatalogRow(
                            location = loc,
                            isSaved = isSaved,
                            isActive = uiState.activeLocation.id == loc.id,
                            onSelect = {
                                onSaveLocation(loc)
                                onSelectLocation(loc)
                            },
                            onToggleSave = { onSaveLocation(loc) }
                        )
                    }
                }
            }

            // Saved Locations
            item(key = "saved_header") {
                Text(
                    text = "Địa điểm đã lưu",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            items(uiState.savedLocations, key = { "saved_${it.id}" }) { city ->
                val preview = uiState.cityPreviews[city.id]
                val isActive = uiState.activeLocation.id == city.id && !uiState.activeLocation.isGps
                SavedCityCard(
                    location = city,
                    preview = preview,
                    units = uiState.units,
                    isActive = isActive,
                    canRemove = uiState.savedLocations.size > 1,
                    onClick = { onSelectLocation(city) },
                    onRemove = { onRemoveLocation(city.id) }
                )
            }

            // Regional Explorer for Vietnam (Bắc - Trung - Nam)
            item(key = "regions_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "34 Tỉnh/TP & Phường, Đặc khu (sau sáp nhập)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VietnamRegion.entries) { region ->
                            val selected = uiState.selectedRegion == region
                            FilterChip(
                                selected = selected,
                                onClick = { onRegionSelect(region) },
                                label = { Text(region.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyCyan.copy(alpha = 0.24f),
                                    selectedLabelColor = TextPrimary,
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = Color.White.copy(alpha = 0.18f),
                                    selectedBorderColor = SkyCyan
                                )
                            )
                        }
                    }
                }
            }

            items(catalogCities, key = { "cat_${it.id}" }) { city ->
                val isSaved = uiState.savedLocations.any { it.id == city.id }
                val isActive = uiState.activeLocation.id == city.id
                LocationCatalogRow(
                    location = city,
                    isSaved = isSaved,
                    isActive = isActive,
                    onSelect = { onSelectLocation(city) },
                    onToggleSave = { onSaveLocation(city) }
                )
            }
        }
    }
}

@Composable
private fun SavedCityCard(
    location: VietnamLocation,
    preview: Pair<Double, Int>?,
    units: com.example.model.WeatherUnits,
    isActive: Boolean,
    canRemove: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .spatialGlassSurface(
                cornerRadius = 22.dp,
                highlightAccent = if (isActive) SkyCyan else null,
                elevation = if (isActive) 14.dp else 10.dp,
                elevated = isActive
            )
            .clickable { onClick() }
            .testTag("saved_city_${location.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AutoFitSingleLineText(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        minFontSize = 13.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SkyCyan)
                        )
                    }
                }
                AutoFitSingleLineText(
                    text = "${location.displaySubtitle} · ${location.region}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    minFontSize = 10.sp
                )
            }

            if (preview != null) {
                WeatherConditionIcon(
                    weatherCode = preview.second,
                    isDay = true,
                    size = 26.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = WeatherInterpreter.formatTemp(preview.first, units.tempUnit),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = OutfitNumericFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextPrimary
                )
            }

            if (canRemove) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_remove_city),
                        tint = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LocationCatalogRow(
    location: VietnamLocation,
    isSaved: Boolean,
    isActive: Boolean,
    onSelect: () -> Unit,
    onToggleSave: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .spatialGlassRecessedWell(
                cornerRadius = 20.dp,
                accentGlow = if (isActive) SolarAmber else null,
                selected = isActive
            )
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpatialGlassIconBadge(
                icon = Icons.Rounded.LocationOn,
                tint = if (isActive) SolarAmber else TextSecondary,
                badgeSize = 32.dp,
                iconSize = 17.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoFitSingleLineText(
                    text = location.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    minFontSize = 12.sp
                )
                AutoFitSingleLineText(
                    text = "${location.displaySubtitle} · ${location.region}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    minFontSize = 10.sp
                )
            }
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = if (isSaved) "Đã lưu" else "Lưu địa điểm",
                    tint = if (isSaved) SkyCyan else TextPrimary
                )
            }
        }
    }
}
