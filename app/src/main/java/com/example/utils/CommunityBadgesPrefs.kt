package com.example.utils

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class BadgeItemState(
    val id: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val unlocked: Boolean
)

data class BadgesSnapshot(
    val badges: List<BadgeItemState>,
    val unlockedCount: Int,
    val streakDays: Int,
    val weekOpenDays: Int,
    val totalContributions: Int
)

/**
 * Persistencia 100% local ($0 Firebase) para la Vitrina de 10 Insignias
 * y el Resumen semanal en dispositivo.
 */
object CommunityBadgesPrefs {
    private const val PREFS_NAME = "red_activa_badges_prefs"
    private const val KEY_STREAK_DAYS = "streak_days"
    private const val KEY_LAST_OPEN_DAY = "last_open_day"
    private const val KEY_OPEN_DAYS_HISTORY = "open_days_history"
    private const val KEY_SHARE_COUNT = "share_count"
    private const val KEY_ALERT_ASSIST_COUNT = "alert_assist_count"
    private const val KEY_REPORT_COUNT = "report_count"
    private const val KEY_WALK_ARRIVED_COUNT = "walk_arrived_count"
    private const val KEY_UNLOCKED_IDS = "unlocked_badge_ids"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun dayKeyFor(timeMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(timeMs))
    }

    private fun yesterdayKey(nowMs: Long): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return dayKeyFor(cal.timeInMillis)
    }

    private fun last7DayKeys(nowMs: Long): Set<String> {
        val set = mutableSetOf<String>()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        repeat(7) {
            set.add(dayKeyFor(cal.timeInMillis))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return set
    }

    /**
     * Registra la apertura diaria de la app y devuelve la lista de insignias recién desbloqueadas.
     */
    fun recordAppOpen(
        context: Context,
        profileComplete: Boolean,
        acceptedFamilyCount: Int
    ): List<String> {
        val sp = prefs(context)
        val now = System.currentTimeMillis()
        val today = dayKeyFor(now)
        val lastOpen = sp.getString(KEY_LAST_OPEN_DAY, "").orEmpty()
        var streak = sp.getInt(KEY_STREAK_DAYS, 0)

        if (lastOpen != today) {
            streak = if (lastOpen == yesterdayKey(now)) {
                streak + 1
            } else {
                1
            }
            val valid7 = last7DayKeys(now)
            val history = sp.getStringSet(KEY_OPEN_DAYS_HISTORY, emptySet())
                ?.filter { it in valid7 }
                ?.toMutableSet()
                ?: mutableSetOf()
            history.add(today)
            sp.edit()
                .putString(KEY_LAST_OPEN_DAY, today)
                .putInt(KEY_STREAK_DAYS, streak)
                .putStringSet(KEY_OPEN_DAYS_HISTORY, history)
                .apply()
        }
        return evaluateAndPersistNewUnlocks(context, profileComplete, acceptedFamilyCount)
    }

    fun recordShare(context: Context, profileComplete: Boolean, acceptedFamilyCount: Int): List<String> {
        val sp = prefs(context)
        sp.edit().putInt(KEY_SHARE_COUNT, sp.getInt(KEY_SHARE_COUNT, 0) + 1).apply()
        return evaluateAndPersistNewUnlocks(context, profileComplete, acceptedFamilyCount)
    }

    fun recordAlertAssist(context: Context, profileComplete: Boolean, acceptedFamilyCount: Int): List<String> {
        val sp = prefs(context)
        sp.edit().putInt(KEY_ALERT_ASSIST_COUNT, sp.getInt(KEY_ALERT_ASSIST_COUNT, 0) + 1).apply()
        return evaluateAndPersistNewUnlocks(context, profileComplete, acceptedFamilyCount)
    }

    fun recordReportCreated(context: Context, profileComplete: Boolean, acceptedFamilyCount: Int): List<String> {
        val sp = prefs(context)
        sp.edit().putInt(KEY_REPORT_COUNT, sp.getInt(KEY_REPORT_COUNT, 0) + 1).apply()
        return evaluateAndPersistNewUnlocks(context, profileComplete, acceptedFamilyCount)
    }

    fun recordWalkArrived(context: Context, profileComplete: Boolean, acceptedFamilyCount: Int): List<String> {
        val sp = prefs(context)
        sp.edit().putInt(KEY_WALK_ARRIVED_COUNT, sp.getInt(KEY_WALK_ARRIVED_COUNT, 0) + 1).apply()
        return evaluateAndPersistNewUnlocks(context, profileComplete, acceptedFamilyCount)
    }

    fun getSnapshot(
        context: Context,
        profileComplete: Boolean,
        acceptedFamilyCount: Int
    ): BadgesSnapshot {
        val sp = prefs(context)
        val now = System.currentTimeMillis()
        val streak = sp.getInt(KEY_STREAK_DAYS, 0).coerceAtLeast(1)
        val valid7 = last7DayKeys(now)
        val weekOpenDays = sp.getStringSet(KEY_OPEN_DAYS_HISTORY, emptySet())
            ?.count { it in valid7 }
            ?.coerceIn(1, 7)
            ?: 1
        val shares = sp.getInt(KEY_SHARE_COUNT, 0)
        val alertAssists = sp.getInt(KEY_ALERT_ASSIST_COUNT, 0)
        val reports = sp.getInt(KEY_REPORT_COUNT, 0)
        val walks = sp.getInt(KEY_WALK_ARRIVED_COUNT, 0)

        val badges = listOf(
            BadgeItemState(
                id = "first_step",
                title = "Primer paso",
                description = "Completaste tu perfil en RedActiva.",
                current = if (profileComplete) 1 else 0,
                target = 1,
                unlocked = profileComplete
            ),
            BadgeItemState(
                id = "streak_7",
                title = "Presente (7 días)",
                description = "Abriste la app 7 días seguidos.",
                current = streak.coerceAtMost(7),
                target = 7,
                unlocked = streak >= 7
            ),
            BadgeItemState(
                id = "streak_30",
                title = "Constancia (30 días)",
                description = "Abriste la app 30 días seguidos.",
                current = streak.coerceAtMost(30),
                target = 30,
                unlocked = streak >= 30
            ),
            BadgeItemState(
                id = "family_connected",
                title = "Familia conectada",
                description = "Vinculaste a tu primer familiar.",
                current = acceptedFamilyCount.coerceAtMost(1),
                target = 1,
                unlocked = acceptedFamilyCount >= 1
            ),
            BadgeItemState(
                id = "good_neighbor",
                title = "Buen vecino",
                description = "Compartiste tu barrio o invitaste vecinos (5 veces).",
                current = shares.coerceAtMost(5),
                target = 5,
                unlocked = shares >= 5
            ),
            BadgeItemState(
                id = "first_hand",
                title = "Primera mano",
                description = "Aportaste en 1 alerta real (911, Voy en ayuda o chat).",
                current = alertAssists.coerceAtMost(1),
                target = 1,
                unlocked = alertAssists >= 1
            ),
            BadgeItemState(
                id = "barrio_guard",
                title = "Guardia del barrio",
                description = "Aportaste en 10 alertas reales.",
                current = alertAssists.coerceAtMost(10),
                target = 10,
                unlocked = alertAssists >= 10
            ),
            BadgeItemState(
                id = "attentive_eye",
                title = "Ojo atento",
                description = "Creaste 1 reporte vecinal.",
                current = reports.coerceAtMost(1),
                target = 1,
                unlocked = reports >= 1
            ),
            BadgeItemState(
                id = "barrio_voice",
                title = "Voz del barrio",
                description = "Creaste 10 reportes vecinales.",
                current = reports.coerceAtMost(10),
                target = 10,
                unlocked = reports >= 10
            ),
            BadgeItemState(
                id = "safe_return",
                title = "Regreso cumplido",
                description = "Completaste 5 traslados de Regreso Seguro.",
                current = walks.coerceAtMost(5),
                target = 5,
                unlocked = walks >= 5
            )
        )
        return BadgesSnapshot(
            badges = badges,
            unlockedCount = badges.count { it.unlocked },
            streakDays = streak,
            weekOpenDays = weekOpenDays,
            totalContributions = shares + alertAssists + reports + walks
        )
    }

    fun evaluateAndPersistNewUnlocks(
        context: Context,
        profileComplete: Boolean,
        acceptedFamilyCount: Int
    ): List<String> {
        val sp = prefs(context)
        val snapshot = getSnapshot(context, profileComplete, acceptedFamilyCount)
        val previouslyUnlocked = sp.getStringSet(KEY_UNLOCKED_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val isFirstSeed = !sp.contains(KEY_UNLOCKED_IDS)
        val newlyUnlockedTitles = mutableListOf<String>()

        snapshot.badges.filter { it.unlocked }.forEach { badge ->
            if (previouslyUnlocked.add(badge.id)) {
                if (!isFirstSeed || badge.id == "first_step") {
                    newlyUnlockedTitles.add(badge.title)
                }
            }
        }
        sp.edit().putStringSet(KEY_UNLOCKED_IDS, previouslyUnlocked).apply()
        return newlyUnlockedTitles
    }
}
