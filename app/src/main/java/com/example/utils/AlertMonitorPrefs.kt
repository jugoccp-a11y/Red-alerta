package com.example.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig

data class MonitorTarget(
    val enabled: Boolean,
    val userId: String,
    val barrioId: String,
    val barrioName: String,
    val municipality: String,
    val centerLat: Double,
    val centerLng: Double,
    val followGps: Boolean = true,
    val homeBarrioId: String = "",
    val homeBarrioName: String = "",
    val homeMunicipality: String = "",
    val homeLat: Double = -34.6037,
    val homeLng: Double = -58.3816
)

object AlertMonitorPrefs {
    private const val PREFS_NAME = "red_activa_monitor_prefs"
    private const val KEY_ENABLED = "monitor_enabled"
    private const val KEY_UID = "monitor_uid"
    private const val KEY_BARRIO_ID = "monitor_barrio_id"
    private const val KEY_BARRIO_NAME = "monitor_barrio_name"
    private const val KEY_MUNICIPALITY = "monitor_municipality"
    private const val KEY_LAT = "monitor_lat"
    private const val KEY_LNG = "monitor_lng"
    private const val KEY_FOLLOW_GPS = "monitor_follow_gps"
    private const val KEY_HOME_BARRIO_ID = "monitor_home_barrio_id"
    private const val KEY_HOME_BARRIO_NAME = "monitor_home_barrio_name"
    private const val KEY_HOME_MUNICIPALITY = "monitor_home_municipality"
    private const val KEY_HOME_LAT = "monitor_home_lat"
    private const val KEY_HOME_LNG = "monitor_home_lng"
    private const val KEY_SEEN_ALERTS = "monitor_seen_alerts"
    private const val KEY_SILENCED_ALERTS = "monitor_silenced_alerts"
    private const val KEY_SEEN_FAMILY_OVERDUE = "monitor_seen_family_overdue"
    private const val KEY_NOTIFIED_VERSION_CODE = "notified_version_code"
    private const val KEY_DISMISSED_RELEASE_VERSION_CODE = "dismissed_release_version_code"
    private const val KEY_CACHED_PLUS_ACTIVE = "cached_plus_active"

    private val lock = Any()
    @Volatile
    private var cachedSilencedAlerts: Set<String>? = null

    fun isEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun saveTarget(
        context: Context,
        userId: String,
        barrioId: String,
        barrioName: String,
        municipality: String,
        lat: Double,
        lng: Double,
        followGps: Boolean = true,
        homeBarrioId: String = barrioId,
        homeBarrioName: String = barrioName,
        homeMunicipality: String = municipality,
        homeLat: Double = lat,
        homeLng: Double = lng
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UID, userId)
            .putString(KEY_BARRIO_ID, barrioId)
            .putString(KEY_BARRIO_NAME, barrioName)
            .putString(KEY_MUNICIPALITY, municipality)
            .putFloat(KEY_LAT, lat.toFloat())
            .putFloat(KEY_LNG, lng.toFloat())
            .putBoolean(KEY_FOLLOW_GPS, followGps)
            .putString(KEY_HOME_BARRIO_ID, homeBarrioId)
            .putString(KEY_HOME_BARRIO_NAME, homeBarrioName)
            .putString(KEY_HOME_MUNICIPALITY, homeMunicipality)
            .putFloat(KEY_HOME_LAT, homeLat.toFloat())
            .putFloat(KEY_HOME_LNG, homeLng.toFloat())
            .apply()
    }

    fun getTarget(context: Context): MonitorTarget {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val barrioId = prefs.getString(KEY_BARRIO_ID, "").orEmpty()
        val barrioName = prefs.getString(KEY_BARRIO_NAME, "").orEmpty()
        val municipality = prefs.getString(KEY_MUNICIPALITY, "").orEmpty()
        val lat = prefs.getFloat(KEY_LAT, -34.6037f).toDouble()
        val lng = prefs.getFloat(KEY_LNG, -58.3816f).toDouble()
        return MonitorTarget(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            userId = prefs.getString(KEY_UID, "").orEmpty(),
            barrioId = barrioId,
            barrioName = barrioName,
            municipality = municipality,
            centerLat = lat,
            centerLng = lng,
            followGps = prefs.getBoolean(KEY_FOLLOW_GPS, true),
            homeBarrioId = prefs.getString(KEY_HOME_BARRIO_ID, barrioId).orEmpty().ifBlank { barrioId },
            homeBarrioName = prefs.getString(KEY_HOME_BARRIO_NAME, barrioName).orEmpty().ifBlank { barrioName },
            homeMunicipality = prefs.getString(KEY_HOME_MUNICIPALITY, municipality).orEmpty().ifBlank { municipality },
            homeLat = prefs.getFloat(KEY_HOME_LAT, lat.toFloat()).toDouble(),
            homeLng = prefs.getFloat(KEY_HOME_LNG, lng.toFloat()).toDouble()
        )
    }

    fun markAlertNotifiedIfNew(context: Context, alertId: String): Boolean {
        if (alertId.isBlank()) return false
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = prefs.getStringSet(KEY_SEEN_ALERTS, emptySet()).orEmpty().toMutableSet()
            if (alertId in existing) return false
            existing.add(alertId)
            val trimmed = if (existing.size > 40) existing.drop(existing.size - 40).toSet() else existing
            prefs.edit().putStringSet(KEY_SEEN_ALERTS, trimmed).commit()
            return true
        }
    }

    fun unmarkAlert(context: Context, alertId: String) {
        if (alertId.isBlank()) return
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = prefs.getStringSet(KEY_SEEN_ALERTS, emptySet()).orEmpty().toMutableSet()
            if (existing.remove(alertId)) {
                prefs.edit().putStringSet(KEY_SEEN_ALERTS, existing).commit()
            }
        }
    }

    private fun loadSilencedAlertsLocked(context: Context): MutableSet<String> {
        val current = cachedSilencedAlerts
        if (current != null) return current.toMutableSet()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = prefs.getStringSet(KEY_SILENCED_ALERTS, emptySet()).orEmpty().toMutableSet()
        cachedSilencedAlerts = loaded.toSet()
        return loaded
    }

    fun isAlertSilenced(context: Context, alertId: String): Boolean {
        if (alertId.isBlank()) return false
        val cached = cachedSilencedAlerts
        if (cached != null) return alertId in cached
        synchronized(lock) {
            return alertId in loadSilencedAlertsLocked(context)
        }
    }

    fun markAlertSilenced(context: Context, alertId: String) {
        if (alertId.isBlank()) return
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val updated = loadSilencedAlertsLocked(context)
            updated.remove(alertId)
            updated.add(alertId)
            val trimmed = if (updated.size > 60) updated.drop(updated.size - 60).toSet() else updated.toSet()
            cachedSilencedAlerts = trimmed
            prefs.edit().putStringSet(KEY_SILENCED_ALERTS, trimmed).commit()
        }
    }

    fun clearSilencedAlert(context: Context, alertId: String) {
        if (alertId.isBlank()) return
        synchronized(lock) {
            val updated = loadSilencedAlertsLocked(context)
            if (updated.remove(alertId)) {
                val next = updated.toSet()
                cachedSilencedAlerts = next
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(KEY_SILENCED_ALERTS, next)
                    .commit()
            }
        }
    }

    fun markFamilyEventIfNew(context: Context, key: String): Boolean {
        if (key.isBlank()) return false
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = prefs.getStringSet(KEY_SEEN_FAMILY_OVERDUE, emptySet()).orEmpty().toMutableSet()
            if (key in existing) return false
            existing.add(key)
            val trimmed = if (existing.size > 40) existing.drop(existing.size - 40).toSet() else existing
            prefs.edit().putStringSet(KEY_SEEN_FAMILY_OVERDUE, trimmed).commit()
            return true
        }
    }

    fun markFamilyOverdueIfNew(context: Context, key: String): Boolean = markFamilyEventIfNew(context, key)

    fun getNotifiedVersionCode(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_NOTIFIED_VERSION_CODE, 0L)
    }

    fun setNotifiedVersionCode(context: Context, versionCode: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NOTIFIED_VERSION_CODE, versionCode)
            .apply()
    }

    fun getDismissedReleaseVersionCode(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_DISMISSED_RELEASE_VERSION_CODE, 0L)
    }

    fun setDismissedReleaseVersionCode(context: Context, versionCode: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_DISMISSED_RELEASE_VERSION_CODE, versionCode)
            .apply()
    }

    fun isCachedPlusActive(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CACHED_PLUS_ACTIVE, false)
    }

    fun setCachedPlusActive(context: Context, active: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CACHED_PLUS_ACTIVE, active)
            .apply()
    }

    fun getInstalledVersionCode(context: Context): Long {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            PackageInfoCompat.getLongVersionCode(pkgInfo)
        }.getOrElse { BuildConfig.VERSION_CODE.toLong() }
    }

    fun getInstalledVersionName(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        }.getOrElse { BuildConfig.VERSION_NAME }
    }

    fun clearTarget(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_UID)
            .remove(KEY_BARRIO_ID)
            .apply()
    }
}
