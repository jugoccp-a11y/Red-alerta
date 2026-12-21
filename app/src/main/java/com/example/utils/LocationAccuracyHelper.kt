package com.example.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class GpsFixResult(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val addressLabel: String? = null,
    val municipalityHint: String? = null,
    val localityHint: String? = null,
    val provinceHint: String? = null
)

private data class ReverseGeoDetails(
    val streetLabel: String?,
    val municipalityHint: String?,
    val localityHint: String?,
    val provinceHint: String?
)

object LocationAccuracyHelper {

    fun hasFineOrCoarsePermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Escucha lecturas reales de alta precisión hasta lograr <= 25 m de error
     * (evita quedarse con una lectura vieja de Wi-Fi/antena corrida 2 cuadras).
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchBestGpsFix(
        context: Context,
        maxWaitMillis: Long = 6_000L,
        desiredAccuracyMeters: Float = 25f
    ): GpsFixResult? {
        if (!hasFineOrCoarsePermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)

        var bestLocation: Location? = runCatching { client.lastLocation.await() }.getOrNull()
            ?.takeIf { it.accuracy <= 65f && (System.currentTimeMillis() - it.time) < 25_000L }

        val freshBest = withTimeoutOrNull(maxWaitMillis) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 700L)
                    .setGranularity(Granularity.GRANULARITY_FINE)
                    .setMinUpdateIntervalMillis(400L)
                    .setMinUpdateDistanceMeters(0f)
                    .setMaxUpdates(10)
                    .build()

                var localBest: Location? = bestLocation
                var resumed = false

                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        for (loc in result.locations) {
                            if (localBest == null || loc.accuracy < localBest!!.accuracy) {
                                localBest = loc
                            }
                            if (loc.accuracy <= desiredAccuracyMeters && !resumed) {
                                resumed = true
                                client.removeLocationUpdates(this)
                                continuation.resume(localBest)
                                return
                            }
                        }
                    }
                }

                runCatching {
                    client.requestLocationUpdates(request, callback, Looper.getMainLooper())
                        .addOnFailureListener {
                            if (!resumed) {
                                resumed = true
                                continuation.resume(localBest)
                            }
                        }
                }.onFailure {
                    if (!resumed) {
                        resumed = true
                        continuation.resume(localBest)
                    }
                }

                continuation.invokeOnCancellation {
                    runCatching { client.removeLocationUpdates(callback) }
                }
            }
        }

        val chosen = when {
            freshBest != null && (bestLocation == null || freshBest.accuracy <= bestLocation.accuracy) -> freshBest
            bestLocation != null -> bestLocation
            else -> runCatching {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
            }.getOrNull()
        } ?: return null

        val details = reverseGeocodeDetails(context, chosen.latitude, chosen.longitude)
        return GpsFixResult(
            latitude = chosen.latitude,
            longitude = chosen.longitude,
            accuracyMeters = chosen.accuracy,
            addressLabel = details?.streetLabel,
            municipalityHint = details?.municipalityHint,
            localityHint = details?.localityHint,
            provinceHint = details?.provinceHint
        )
    }

    /**
     * Flujo continuo de ubicacion GPS cada ~5s / 25m para que el mapa y el municipio activo
     * se actualicen al instante mientras el usuario viaja, sin esperar 45 segundos ni bloquear con geocoding en cada tick.
     */
    @SuppressLint("MissingPermission")
    fun observeLiveLocationUpdates(
        context: Context,
        intervalMillis: Long = 5_000L,
        minDistanceMeters: Float = 25f
    ): kotlinx.coroutines.flow.Flow<GpsFixResult> = kotlinx.coroutines.flow.callbackFlow {
        val appContext = context.applicationContext
        if (!hasFineOrCoarsePermission(appContext)) {
            close()
            return@callbackFlow
        }
        val client = LocationServices.getFusedLocationProviderClient(appContext)
        var lastGeocodedLat: Double? = null
        var lastGeocodedLng: Double? = null
        var lastGeocodedAtMs = 0L
        var cachedDetails: ReverseGeoDetails? = null

        suspend fun emitLocation(loc: Location) {
            val now = System.currentTimeMillis()
            val prevLat = lastGeocodedLat
            val prevLng = lastGeocodedLng
            val movedMeters = if (prevLat != null && prevLng != null) {
                val results = FloatArray(1)
                Location.distanceBetween(prevLat, prevLng, loc.latitude, loc.longitude, results)
                results[0]
            } else Float.MAX_VALUE

            if (cachedDetails == null || movedMeters >= 110f || (now - lastGeocodedAtMs) >= 40_000L) {
                val freshDetails = reverseGeocodeDetails(appContext, loc.latitude, loc.longitude)
                if (freshDetails != null) {
                    cachedDetails = freshDetails
                    lastGeocodedLat = loc.latitude
                    lastGeocodedLng = loc.longitude
                    lastGeocodedAtMs = now
                }
            }

            trySend(
                GpsFixResult(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    accuracyMeters = loc.accuracy,
                    addressLabel = cachedDetails?.streetLabel,
                    municipalityHint = cachedDetails?.municipalityHint,
                    localityHint = cachedDetails?.localityHint,
                    provinceHint = cachedDetails?.provinceHint
                )
            )
        }

        val scope = this
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMillis)
            .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
            .setMinUpdateIntervalMillis(3_000L)
            .setMinUpdateDistanceMeters(minDistanceMeters)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                scope.launch(Dispatchers.IO) {
                    emitLocation(loc)
                }
            }
        }

        runCatching {
            val cached = client.lastLocation.await()
            if (cached != null && (System.currentTimeMillis() - cached.time) < 120_000L) {
                scope.launch(Dispatchers.IO) { emitLocation(cached) }
            }
        }

        runCatching {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener { close() }
        }.onFailure {
            close()
        }

        awaitClose {
            runCatching { client.removeLocationUpdates(callback) }
        }
    }

    suspend fun reverseGeocodeAddress(context: Context, lat: Double, lng: Double): String? =
        reverseGeocodeDetails(context, lat, lng)?.streetLabel

    private fun cleanAdminName(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase()
        if (lower.contains("ciudad autónoma de buenos aires") ||
            lower.contains("ciudad autonoma de buenos aires") ||
            lower.contains("autonomous city of buenos aires") ||
            lower == "caba" ||
            lower == "capital federal" ||
            lower.matches(Regex("^comuna\\s+\\d+.*"))
        ) {
            return "CABA"
        }
        return trimmed
            .replace("^Partido de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Departamento de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Departamento\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Municipio de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Municipalidad de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("^Ciudad de\\s+".toRegex(RegexOption.IGNORE_CASE), "")
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private fun extractAdminDetails(addr: android.location.Address): Triple<String?, String?, String?> {
        val province = cleanAdminName(addr.adminArea)
        val rawSubAdmin = cleanAdminName(addr.subAdminArea)
        val rawLocality = cleanAdminName(addr.locality)
        val rawSubLocality = cleanAdminName(addr.subLocality)
        val featureFallback = addr.featureName?.takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } }

        val locality = rawSubLocality ?: rawLocality ?: featureFallback
        val isAmbiguousCapitalOrCenter = rawSubAdmin.equals("Capital", ignoreCase = true) ||
            rawSubAdmin.equals("Centro", ignoreCase = true)
        val muni = when {
            province == "CABA" || rawSubAdmin == "CABA" || rawLocality == "CABA" -> "CABA"
            isAmbiguousCapitalOrCenter -> rawLocality ?: province ?: rawSubAdmin
            !rawSubAdmin.isNullOrBlank() -> rawSubAdmin
            !rawLocality.isNullOrBlank() -> rawLocality
            else -> province
        }
        return Triple(muni, locality, province)
    }

    private suspend fun reverseGeocodeDetails(context: Context, lat: Double, lng: Double): ReverseGeoDetails? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!Geocoder.isPresent()) return@runCatching null
                val geocoder = Geocoder(context, Locale("es", "AR"))
                val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(2500L) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(lat, lng, 1) { list ->
                                cont.resume(list.firstOrNull())
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                } ?: return@runCatching null

                val streetText = listOfNotNull(
                    addr.thoroughfare,
                    addr.subThoroughfare
                ).joinToString(" ").trim()
                    .ifBlank { addr.getAddressLine(0)?.substringBefore(",")?.trim().orEmpty() }

                val (muni, locality, province) = extractAdminDetails(addr)

                ReverseGeoDetails(
                    streetLabel = streetText.ifBlank { null },
                    municipalityHint = muni,
                    localityHint = locality,
                    provinceHint = province
                )
            }.getOrNull()
        }

    suspend fun geocodeStreetAddress(
        context: Context,
        streetAddress: String,
        barrioName: String,
        municipality: String
    ): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val query = listOf(streetAddress.trim(), barrioName.trim(), municipality.trim(), "Argentina")
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
            val geocoder = Geocoder(context, Locale("es", "AR"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(3000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocationName(query, 1) { list ->
                            val first = list.firstOrNull()
                            cont.resume(if (first != null) first.latitude to first.longitude else null)
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocationName(query, 1)
                val first = list?.firstOrNull()
                if (first != null) first.latitude to first.longitude else null
            }
        }.getOrNull()
    }

    suspend fun geocodeArgentinaPlace(
        context: Context,
        rawQuery: String
    ): GpsFixResult? = withContext(Dispatchers.IO) {
        runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val cleaned = rawQuery.trim()
            if (cleaned.length < 3) return@runCatching null
            val query = if (cleaned.contains("argentina", ignoreCase = true)) {
                cleaned
            } else {
                "$cleaned, Argentina"
            }
            val geocoder = Geocoder(context, Locale("es", "AR"))
            val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(3500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocationName(query, 1) { list ->
                            cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 1)?.firstOrNull()
            } ?: return@runCatching null

            val streetText = listOfNotNull(
                addr.thoroughfare,
                addr.subThoroughfare
            ).joinToString(" ").trim()
                .ifBlank { addr.getAddressLine(0)?.substringBefore(",")?.trim().orEmpty() }

            val (extractedMuni, extractedLocality, extractedProvince) = extractAdminDetails(addr)
            var locality = extractedLocality
            var muni = extractedMuni
            var province = extractedProvince

            if (muni.isNullOrBlank() || locality.isNullOrBlank()) {
                val rev = reverseGeocodeDetails(context, addr.latitude, addr.longitude)
                if (locality.isNullOrBlank()) locality = rev?.localityHint
                if (muni.isNullOrBlank()) muni = rev?.municipalityHint
                if (province.isNullOrBlank()) province = rev?.provinceHint
            }

            GpsFixResult(
                latitude = addr.latitude,
                longitude = addr.longitude,
                accuracyMeters = 30f,
                addressLabel = streetText.ifBlank { cleaned },
                municipalityHint = muni,
                localityHint = locality,
                provinceHint = province
            )
        }.getOrNull()
    }
}
