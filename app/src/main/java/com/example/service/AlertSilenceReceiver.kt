package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.utils.AlertMonitorPrefs
import com.example.utils.AlertNotificationHelper
import com.example.utils.EmergencyAudioController

/**
 * Recibe la acción directa "Silenciar esta alerta" desde la notificación.
 * Silencia únicamente ese alertId sin apagar el servicio ni mutear alertas futuras.
 */
class AlertSilenceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_SILENCE_ALERT) return
        val alertId = intent.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_ID)
            ?.takeIf { it.isNotBlank() } ?: return

        AlertMonitorPrefs.markAlertSilenced(context, alertId)
        EmergencyAudioController.stopIfAlert(alertId)

        // Avisar al servicio en segundo plano para cortar su MediaPlayer local solo si reproduce esta alerta
        val stopIntent = Intent(context, RedActivaAlertMonitorService::class.java).apply {
            action = RedActivaAlertMonitorService.ACTION_STOP_SIREN
            putExtra(AlertNotificationHelper.EXTRA_ALERT_ID, alertId)
        }
        runCatching { context.startService(stopIntent) }

        // Dejar la notificación visible pero no-ongoing y silenciosa para seguir viendo ubicación y chat
        val title = intent.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_TITLE).orEmpty()
        val body = intent.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_BODY).orEmpty()
        val bigText = intent.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_BIG_TEXT).orEmpty()
        val activatedAtMs = intent.getLongExtra(AlertNotificationHelper.EXTRA_ALERT_ACTIVATED_MS, 0L)
        AlertNotificationHelper.markEmergencyNotificationSilenced(
            context = context,
            alertId = alertId,
            titleFallback = title,
            bodyFallback = body,
            bigTextFallback = bigText,
            activatedAtMsFallback = activatedAtMs
        )
    }

    companion object {
        const val ACTION_SILENCE_ALERT = "com.example.service.ACTION_SILENCE_ALERT"
    }
}
