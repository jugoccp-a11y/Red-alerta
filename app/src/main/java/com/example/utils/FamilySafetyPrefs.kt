package com.example.utils

import android.content.Context
import android.util.Log
import com.example.data.GeoUtils
import com.example.data.HabitualSafeZone
import com.example.data.RelativeHabitualZone
import com.example.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object FamilySafetyPrefs {
    private const val PREFS_NAME = "red_activa_family_safety_prefs"
    private const val HYSTERESIS_METERS = 45.0
    private const val EVENT_COOLDOWN_MS = 90_000L

    private fun zonesKey(userId: String) = "habitual_zones_$userId"
    private fun initializedKey(userId: String) = "habitual_zones_init_$userId"
    private fun phoneKey(linkId: String) = "local_rel_phone_$linkId"
    private fun cooldownKey(userId: String, zoneId: String) = "zone_cd_${userId}_$zoneId"
    private fun relativeZoneInsideKey(userId: String, zoneId: String) = "rel_zone_in_${userId}_$zoneId"
    private fun relativeZoneCooldownKey(userId: String, zoneId: String) = "rel_zone_cd_${userId}_$zoneId"

    fun loadZones(context: Context, userId: String, profile: UserProfile? = null): List<HabitualSafeZone> {
        if (userId.isBlank()) return emptyList()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initialized = prefs.getBoolean(initializedKey(userId), false)
        val raw = prefs.getString(zonesKey(userId), null)

        if (!initialized && raw.isNullOrBlank() && profile != null &&
            profile.latitude != 0.0 && profile.longitude != 0.0
        ) {
            val defaultHome = HabitualSafeZone(
                id = "zone_casa_${userId.take(8)}",
                name = "Casa",
                addressLabel = profile.address.ifBlank { "${profile.barrioName}, ${profile.municipality}" },
                latitude = profile.latitude,
                longitude = profile.longitude,
                radiusMeters = 180.0,
                enabled = true,
                lastKnownInside = null
            )
            saveZones(context, userId, listOf(defaultHome))
            prefs.edit().putBoolean(initializedKey(userId), true).apply()
            return listOf(defaultHome)
        }

        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    try {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        val name = obj.optString("name").trim()
                        val lat = obj.optDouble("latitude", Double.NaN)
                        val lng = obj.optDouble("longitude", Double.NaN)
                        val radius = obj.optDouble("radiusMeters", 180.0)
                        if (id.isBlank() || name.isBlank() || lat.isNaN() || lng.isNaN() ||
                            lat !in -90.0..90.0 || lng !in -180.0..180.0
                        ) {
                            Log.w("FamilySafetyPrefs", "Zona habitual omitida por datos inválidos en índice $i (userId=$userId)")
                            continue
                        }
                        val safeRadius = if (radius.isNaN()) 180.0 else radius.coerceIn(80.0, 1000.0)
                        val insideVal = when {
                            obj.isNull("lastKnownInside") || !obj.has("lastKnownInside") -> null
                            else -> obj.optBoolean("lastKnownInside")
                        }
                        add(
                            HabitualSafeZone(
                                id = id,
                                name = name,
                                addressLabel = obj.optString("addressLabel"),
                                latitude = lat,
                                longitude = lng,
                                radiusMeters = safeRadius,
                                enabled = obj.optBoolean("enabled", true),
                                lastKnownInside = insideVal
                            )
                        )
                    } catch (itemError: Exception) {
                        Log.w("FamilySafetyPrefs", "No se pudo leer zona habitual índice $i (userId=$userId): ${itemError.message}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("FamilySafetyPrefs", "Error al parsear habitual_zones_$userId: ${e.message}", e)
            emptyList()
        }
    }

    fun saveZones(context: Context, userId: String, zones: List<HabitualSafeZone>) {
        if (userId.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray()
        zones.take(10).forEach { z ->
            val obj = JSONObject().apply {
                put("id", z.id)
                put("name", z.name.trim().take(36))
                put("addressLabel", z.addressLabel.trim().take(100))
                put("latitude", z.latitude)
                put("longitude", z.longitude)
                put("radiusMeters", z.radiusMeters)
                put("enabled", z.enabled)
                if (z.lastKnownInside != null) {
                    put("lastKnownInside", z.lastKnownInside)
                } else {
                    put("lastKnownInside", JSONObject.NULL)
                }
            }
            arr.put(obj)
        }
        prefs.edit()
            .putString(zonesKey(userId), arr.toString())
            .putBoolean(initializedKey(userId), true)
            .apply()
    }

    fun addOrUpdateZone(
        context: Context,
        userId: String,
        profile: UserProfile?,
        name: String,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 180.0,
        existingId: String? = null
    ): List<HabitualSafeZone> {
        val current = loadZones(context, userId, profile).toMutableList()
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: "zone_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val updated = HabitualSafeZone(
            id = id,
            name = name.trim().take(36).ifBlank { "Zona segura" },
            addressLabel = addressLabel.trim().take(100),
            latitude = latitude,
            longitude = longitude,
            radiusMeters = radiusMeters.coerceIn(80.0, 1000.0),
            enabled = true,
            lastKnownInside = null
        )
        val idx = current.indexOfFirst { it.id == id }
        if (idx >= 0) current[idx] = updated else current.add(updated)
        saveZones(context, userId, current)
        return current
    }

    fun toggleZone(
        context: Context,
        userId: String,
        profile: UserProfile?,
        zoneId: String,
        enabled: Boolean
    ): List<HabitualSafeZone> {
        val updated = loadZones(context, userId, profile).map { z ->
            if (z.id == zoneId) z.copy(enabled = enabled, lastKnownInside = if (enabled) z.lastKnownInside else null) else z
        }
        saveZones(context, userId, updated)
        return updated
    }

    fun deleteZone(
        context: Context,
        userId: String,
        profile: UserProfile?,
        zoneId: String
    ): List<HabitualSafeZone> {
        val updated = loadZones(context, userId, profile).filterNot { it.id == zoneId }
        saveZones(context, userId, updated)
        return updated
    }

    /**
     * Evalúa entradas y salidas de zonas habituales con histéresis de 45 m y cooldown
     * para evitar falsos avisos por rebote de GPS.
     */
    fun evaluateTransitions(
        context: Context,
        userId: String,
        profile: UserProfile?,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float
    ): List<String> {
        if (userId.isBlank() || accuracyMeters > 120f) return emptyList()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadZones(context, userId, profile)
        if (current.none { it.enabled }) return emptyList()

        val now = System.currentTimeMillis()
        val events = mutableListOf<String>()
        var changed = false

        val nextZones = current.map { zone ->
            if (!zone.enabled) return@map zone
            val dist = GeoUtils.distanceMeters(latitude, longitude, zone.latitude, zone.longitude)
            val prev = zone.lastKnownInside
            if (prev == null) {
                changed = true
                zone.copy(lastKnownInside = dist <= zone.radiusMeters)
            } else if (!prev && dist <= zone.radiusMeters) {
                val lastEvent = prefs.getLong(cooldownKey(userId, zone.id), 0L)
                if ((now - lastEvent) >= EVENT_COOLDOWN_MS) {
                    events.add("Llegó a ${zone.name}")
                    prefs.edit().putLong(cooldownKey(userId, zone.id), now).apply()
                }
                changed = true
                zone.copy(lastKnownInside = true)
            } else if (prev && dist >= zone.radiusMeters + HYSTERESIS_METERS) {
                val lastEvent = prefs.getLong(cooldownKey(userId, zone.id), 0L)
                if ((now - lastEvent) >= EVENT_COOLDOWN_MS) {
                    events.add("Salió de ${zone.name}")
                    prefs.edit().putLong(cooldownKey(userId, zone.id), now).apply()
                }
                changed = true
                zone.copy(lastKnownInside = false)
            } else {
                zone
            }
        }

        if (changed) {
            saveZones(context, userId, nextZones)
        }
        return events
    }

    fun saveLocalRelativePhone(context: Context, linkId: String, phone: String) {
        if (linkId.isBlank()) return
        val clean = phone.trim().take(25)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(phoneKey(linkId), clean)
            .apply()
    }

    data class RelativeZoneTransition(
        val zone: RelativeHabitualZone,
        val isArrival: Boolean
    )

    fun evaluateRelativeZoneTransitions(
        context: Context,
        userId: String,
        zones: List<RelativeHabitualZone>,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float
    ): List<RelativeZoneTransition> {
        if (userId.isBlank() || accuracyMeters > 120f) return emptyList()
        val activeZones = zones.filter { it.enabled && it.targetUid == userId && it.zoneId.isNotBlank() }
        if (activeZones.isEmpty()) return emptyList()

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val now = System.currentTimeMillis()
        val transitions = mutableListOf<RelativeZoneTransition>()
        var modified = false

        activeZones.forEach { zone ->
            val insideKey = relativeZoneInsideKey(userId, zone.zoneId)
            val cdKey = relativeZoneCooldownKey(userId, zone.zoneId)
            val dist = GeoUtils.distanceMeters(latitude, longitude, zone.latitude, zone.longitude)
            if (!prefs.contains(insideKey)) {
                editor.putBoolean(insideKey, dist <= zone.radiusMeters)
                modified = true
            } else {
                val prevInside = prefs.getBoolean(insideKey, false)
                if (!prevInside && dist <= zone.radiusMeters) {
                    val lastEvent = prefs.getLong(cdKey, 0L)
                    if ((now - lastEvent) >= EVENT_COOLDOWN_MS) {
                        transitions.add(RelativeZoneTransition(zone = zone, isArrival = true))
                        editor.putLong(cdKey, now)
                    }
                    editor.putBoolean(insideKey, true)
                    modified = true
                } else if (prevInside && dist >= zone.radiusMeters + HYSTERESIS_METERS) {
                    val lastEvent = prefs.getLong(cdKey, 0L)
                    if ((now - lastEvent) >= EVENT_COOLDOWN_MS) {
                        transitions.add(RelativeZoneTransition(zone = zone, isArrival = false))
                        editor.putLong(cdKey, now)
                    }
                    editor.putBoolean(insideKey, false)
                    modified = true
                }
            }
        }
        if (modified) {
            editor.apply()
        }
        return transitions
    }

    fun evaluateRelativeZoneExits(
        context: Context,
        userId: String,
        zones: List<RelativeHabitualZone>,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float
    ): List<RelativeHabitualZone> =
        evaluateRelativeZoneTransitions(context, userId, zones, latitude, longitude, accuracyMeters)
            .filter { !it.isArrival }
            .map { it.zone }

    fun getLocalRelativePhone(context: Context, linkId: String): String {
        if (linkId.isBlank()) return ""
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(phoneKey(linkId), "")
            .orEmpty()
    }
}
