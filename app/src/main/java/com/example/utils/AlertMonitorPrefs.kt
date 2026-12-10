package com.example.utils

import android.content.Context

data class MonitorTarget(
    val enabled: Boolean,
    val userId: String,
    val barrioId: String,
    val barrioName: String,
    val municipality: String,
    val centerLat: Double,
    val centerLng: Double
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
    private const val KEY_SEEN_ALERTS = "monitor_seen_alerts"
    private const val KEY_SEEN_FAMILY_OVERDUE = "monitor_seen_family_overdue"

    private val lock = Any()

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
        lng: Double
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
            .apply()
    }

    fun getTarget(context: Context): MonitorTarget {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return MonitorTarget(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            userId = prefs.getString(KEY_UID, "").orEmpty(),
            barrioId = prefs.getString(KEY_BARRIO_ID, "").orEmpty(),
            barrioName = prefs.getString(KEY_BARRIO_NAME, "").orEmpty(),
            municipality = prefs.getString(KEY_MUNICIPALITY, "").orEmpty(),
            centerLat = prefs.getFloat(KEY_LAT, -34.6037f).toDouble(),
            centerLng = prefs.getFloat(KEY_LNG, -58.3816f).toDouble()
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

    fun clearTarget(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_UID)
            .remove(KEY_BARRIO_ID)
            .apply()
    }
}
