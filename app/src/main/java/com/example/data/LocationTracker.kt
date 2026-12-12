package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.api.WeatherNetworkClient
import com.example.model.VietnamLocation
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

sealed interface LocationFetchResult {
    data class Success(val location: VietnamLocation) : LocationFetchResult
    data object PermissionDenied : LocationFetchResult
    data object GpsDisabled : LocationFetchResult
    data class Error(val message: String) : LocationFetchResult
}

class LocationTracker(private val context: Context) {

    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun getAccurateCurrentLocation(): LocationFetchResult {
        if (!hasLocationPermission()) {
            return LocationFetchResult.PermissionDenied
        }
        if (!isLocationEnabled()) {
            return LocationFetchResult.GpsDisabled
        }

        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        // Strategy 1: Fresh high-accuracy fix from FusedLocationProviderClient
        var rawLocation = withTimeoutOrNull(8500L) {
            fetchFusedCurrentLocation(priority)
        }

        // Strategy 2: Balanced power current fix if GPS cold start timed out indoors
        if (rawLocation == null && priority == Priority.PRIORITY_HIGH_ACCURACY) {
            rawLocation = withTimeoutOrNull(5000L) {
                fetchFusedCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            }
        }

        // Strategy 3: Fused lastLocation if recent and valid
        if (rawLocation == null) {
            rawLocation = withTimeoutOrNull(3000L) {
                fetchFusedLastLocation()
            }
        }

        // Strategy 4: Fallback to Android LocationManager (handles devices without Play Services)
        if (rawLocation == null) {
            rawLocation = withTimeoutOrNull(6000L) {
                fetchFromLocationManager()
            }
        }

        val fixed = rawLocation
            ?: return LocationFetchResult.Error("Không thể thu tín hiệu GPS. Vui lòng thử lại ở nơi thoáng hoặc kiểm tra dịch vụ vị trí.")

        val resolved = resolveVietnamesePlaceName(
            latitude = fixed.latitude,
            longitude = fixed.longitude,
            accuracyMeters = if (fixed.hasAccuracy()) fixed.accuracy else null,
            provider = fixed.provider
        )
        return LocationFetchResult.Success(resolved)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedCurrentLocation(priority: Int): Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            try {
                fusedClient.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLastLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                fusedClient.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFromLocationManager(): Location? =
        suspendCancellableCoroutine { cont ->
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (manager == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            // Pick best available last-known first as immediate candidate
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLast: Location? = null
            for (provider in providers) {
                try {
                    val candidate = manager.getLastKnownLocation(provider)
                    if (candidate != null) {
                        val isBetter = bestLast == null ||
                            candidate.time > bestLast.time - 120_000L && candidate.accuracy < bestLast.accuracy
                        if (isBetter) bestLast = candidate
                    }
                } catch (_: Exception) {
                }
            }

            // If we have a recent (<5 min) accurate (<100m) fix, return immediately
            val now = System.currentTimeMillis()
            if (bestLast != null && (now - bestLast.time) < 300_000L && bestLast.accuracy <= 100f) {
                cont.resume(bestLast)
                return@suspendCancellableCoroutine
            }

            val activeProvider = when {
                hasFineLocationPermission() && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                    LocationManager.GPS_PROVIDER
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                    LocationManager.NETWORK_PROVIDER
                else -> null
            }

            if (activeProvider == null) {
                cont.resume(bestLast)
                return@suspendCancellableCoroutine
            }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    try {
                        manager.removeUpdates(this)
                    } catch (_: Exception) {
                    }
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
                }
            }

            cont.invokeOnCancellation {
                try {
                    manager.removeUpdates(listener)
                } catch (_: Exception) {
                }
            }

            try {
                manager.requestLocationUpdates(
                    activeProvider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(bestLast)
            }
        }

    private suspend fun resolveVietnamesePlaceName(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        provider: String?
    ): VietnamLocation = withContext(Dispatchers.IO) {
        // 1. Online Vietnamese reverse geocoder + chuẩn hóa hành chính 2 cấp sau sáp nhập 2025
        try {
            val remote = WeatherNetworkClient.reverseGeocodingApi.reverseGeocode(
                latitude = latitude,
                longitude = longitude,
                localityLanguage = "vi"
            )
            val hasAnyName = !remote.locality.isNullOrBlank() ||
                !remote.city.isNullOrBlank() ||
                !remote.principalSubdivision.isNullOrBlank()
            if (hasAnyName) {
                val (name, admin, region) = VietnamAdminMerger.normalizeTwoTierAddress(
                    rawLocality = remote.locality,
                    rawCityOrDistrict = remote.city,
                    rawProvince = remote.principalSubdivision,
                    latitude = latitude,
                    countryCode = remote.countryCode
                )
                return@withContext VietnamLocation(
                    id = "gps_current",
                    name = name,
                    adminArea = admin,
                    region = region,
                    latitude = latitude,
                    longitude = longitude,
                    isGps = true,
                    accuracyMeters = accuracyMeters,
                    provider = providerLabel(provider)
                )
            }
        } catch (_: Exception) {
        }

        // 2. Android Geocoder fallback in Vietnamese locale + chuẩn hóa sau sáp nhập
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale("vi", "VN"))
                val address = getAddressCompat(geocoder, latitude, longitude)
                if (address != null) {
                    val hasAny = !address.subLocality.isNullOrBlank() ||
                        !address.locality.isNullOrBlank() ||
                        !address.subAdminArea.isNullOrBlank() ||
                        !address.adminArea.isNullOrBlank()
                    if (hasAny) {
                        val (name, admin, region) = VietnamAdminMerger.normalizeTwoTierAddress(
                            rawLocality = address.subLocality ?: address.locality,
                            rawCityOrDistrict = address.locality ?: address.subAdminArea,
                            rawProvince = address.adminArea,
                            latitude = latitude,
                            countryCode = address.countryCode
                        )
                        return@withContext VietnamLocation(
                            id = "gps_current",
                            name = name,
                            adminArea = admin,
                            region = region,
                            latitude = latitude,
                            longitude = longitude,
                            isGps = true,
                            accuracyMeters = accuracyMeters,
                            provider = providerLabel(provider)
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 3. Offline nearest Vietnamese post-merger city fallback (giữ nguyên tọa độ GPS thực)
        val nearest = VietnamCitiesCatalog.findNearestCity(latitude, longitude)
        VietnamLocation(
            id = "gps_current",
            name = nearest?.name ?: "Vị trí hiện tại",
            adminArea = nearest?.adminArea ?: "Định vị GPS trực tiếp",
            region = nearest?.region ?: inferVietnamRegion(latitude, "VN"),
            latitude = latitude,
            longitude = longitude,
            isGps = true,
            accuracyMeters = accuracyMeters,
            provider = providerLabel(provider)
        )
    }

    @Suppress("DEPRECATION")
    private suspend fun getAddressCompat(
        geocoder: Geocoder,
        latitude: Double,
        longitude: Double
    ): android.location.Address? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                }
            }
        } else {
            geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
        }
    }

    private fun inferVietnamRegion(latitude: Double, countryCode: String?): String {
        if (countryCode != null && !countryCode.equals("VN", ignoreCase = true)) {
            return "Quốc tế"
        }
        return when {
            latitude >= 19.5 -> "Miền Bắc"
            latitude >= 11.4 -> "Miền Trung"
            else -> "Miền Nam"
        }
    }

    @SuppressLint("MissingPermission")
    fun observeSignificantLocationMoves(
        minDistanceMeters: Float = 600f,
        intervalMillis: Long = 60_000L
    ): Flow<VietnamLocation> = callbackFlow {
        if (!hasLocationPermission() || !isLocationEnabled()) {
            close()
            return@callbackFlow
        }

        val safeInterval = intervalMillis.coerceAtLeast(30_000L)
        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            safeInterval
        )
            .setMinUpdateIntervalMillis((safeInterval / 2L).coerceAtLeast(30_000L))
            .setMinUpdateDistanceMeters(minDistanceMeters)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                launch {
                    val resolved = resolveVietnamesePlaceName(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null,
                        provider = loc.provider
                    )
                    trySend(resolved)
                }
            }
        }

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: Exception) {
            close()
            return@callbackFlow
        }

        awaitClose {
            try {
                fusedClient.removeLocationUpdates(callback)
            } catch (_: Exception) {
            }
        }
    }

    private fun providerLabel(provider: String?): String = when (provider?.lowercase(Locale.US)) {
        "gps" -> "Vệ tinh GPS"
        "fused" -> "GPS + Đa cảm biến"
        "network" -> "Mạng di động / Wi-Fi"
        else -> "GPS chuẩn xác"
    }
}
