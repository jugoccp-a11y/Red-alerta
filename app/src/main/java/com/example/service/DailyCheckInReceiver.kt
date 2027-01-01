package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.utils.AlertNotificationHelper
import com.example.utils.AppThemePrefs
import java.util.Calendar

/**
 * Notificación local diaria opcional ($0 Firebase) con saludo breve y cordial.
 * Usa setInexactRepeating (sin permiso SCHEDULE_EXACT_ALARM) alrededor de las 09:00 hs.
 */
object DailyCheckInScheduler {
    private const val REQUEST_CODE = 7120
    const val ACTION_DAILY_CHECKIN = "com.example.service.ACTION_DAILY_CHECKIN"
    private const val TARGET_HOUR = 9
    private const val TARGET_MINUTE = 0

    fun scheduleIfEnabled(context: Context) {
        val appCtx = context.applicationContext
        if (!AppThemePrefs.isDailyCheckInEnabled(appCtx)) {
            cancel(appCtx)
            return
        }
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(appCtx)
        val firstTrigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, TARGET_HOUR)
            set(Calendar.MINUTE, TARGET_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                firstTrigger,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }
    }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(buildPendingIntent(appCtx)) }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyCheckInReceiver::class.java).apply {
            action = ACTION_DAILY_CHECKIN
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class DailyCheckInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        if (!AppThemePrefs.isDailyCheckInEnabled(appCtx)) {
            DailyCheckInScheduler.cancel(appCtx)
            return
        }
        AlertNotificationHelper.showDailyCheckInNotification(
            context = appCtx,
            title = "Buen día 👋",
            body = "¿Alguien de la familia sale hoy? Recordá que estamos en un toque."
        )
    }
}
