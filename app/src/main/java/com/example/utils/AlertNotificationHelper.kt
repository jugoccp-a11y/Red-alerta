package com.example.utils

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.PanicAlert
import com.example.service.AlertSilenceReceiver
import java.util.concurrent.ConcurrentHashMap

object AlertNotificationHelper {
    private const val CHANNEL_ID = "red_activa_emergency_alerts_v2"
    private const val CHANNEL_NAME = "Alertas vecinales urgentes"
    private const val MONITOR_CHANNEL_ID = "red_activa_monitor_service"
    private const val MONITOR_CHANNEL_NAME = "Escucha vecinal 24/7"
    private const val FAMILY_CHANNEL_ID = "red_activa_family_alerts_v2"
    private const val FAMILY_CHANNEL_NAME = "Avisos urgentes de Familia"
    private const val FAMILY_NOTICES_CHANNEL_ID = "red_activa_family_notices_v2"
    private const val FAMILY_NOTICES_CHANNEL_NAME = "Mensajes y avisos entre familiares"
    private const val UPDATES_CHANNEL_ID = "red_activa_app_updates"
    private const val UPDATES_CHANNEL_NAME = "Actualizaciones de RedActiva"
    private const val DAILY_CHECKIN_CHANNEL_ID = "red_activa_daily_checkin"
    private const val DAILY_CHECKIN_CHANNEL_NAME = "Saludo diario cordial"
    const val MONITOR_NOTIFICATION_ID = 7001
    private const val APP_UPDATE_NOTIFICATION_ID = 7099
    private const val DAILY_CHECKIN_NOTIFICATION_ID = 7120
    const val EXTRA_ALERT_ID = "extra_open_alert_id"
    const val EXTRA_SILENCE_ON_OPEN = "extra_silence_on_open"
    const val EXTRA_ALERT_TITLE = "extra_alert_title"
    const val EXTRA_ALERT_BODY = "extra_alert_body"
    const val EXTRA_ALERT_BIG_TEXT = "extra_alert_big_text"
    const val EXTRA_ALERT_ACTIVATED_MS = "extra_alert_activated_ms"
    const val EXTRA_OPEN_FAMILY_TAB = "extra_open_family_tab"

    private data class EmergencyNotifSnapshot(
        val title: String,
        val body: String,
        val bigText: String,
        val activatedAtMs: Long
    )

    private val emergencySnapshots = ConcurrentHashMap<String, EmergencyNotifSnapshot>()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val alarmUri = runCatching {
                    Uri.parse("android.resource://${context.packageName}/${R.raw.civic_alert_pulse}")
                }.getOrElse {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                val alarmAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos urgentes de siniestros vecinales incluso con pantalla bloqueada"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    setSound(alarmUri, alarmAttrs)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 650L, 180L, 650L, 180L, 900L)
                    enableLights(true)
                    lightColor = 0xFFE84560.toInt()
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(MONITOR_CHANNEL_ID) == null) {
                val monitorChannel = NotificationChannel(
                    MONITOR_CHANNEL_ID,
                    MONITOR_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Mantiene activa la recepción de alertas vecinales en segundo plano"
                    setSound(null, null)
                    enableVibration(false)
                }
                manager.createNotificationChannel(monitorChannel)
            }

            val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val soundAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            if (manager.getNotificationChannel(FAMILY_CHANNEL_ID) == null) {
                val familyChannel = NotificationChannel(
                    FAMILY_CHANNEL_ID,
                    FAMILY_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos importantes de demora, zonas habituales o alertas familiares"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(defaultSound, soundAttrs)
                    enableVibration(true)
                }
                manager.createNotificationChannel(familyChannel)
            }
            if (manager.getNotificationChannel(FAMILY_NOTICES_CHANNEL_ID) == null) {
                val noticesChannel = NotificationChannel(
                    FAMILY_NOTICES_CHANNEL_ID,
                    FAMILY_NOTICES_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Mensajes de chat rápido, Estoy bien, ubicación compartida y confirmaciones familiares"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(defaultSound, soundAttrs)
                    enableVibration(true)
                }
                manager.createNotificationChannel(noticesChannel)
            }
            if (manager.getNotificationChannel(UPDATES_CHANNEL_ID) == null) {
                val updatesChannel = NotificationChannel(
                    UPDATES_CHANNEL_ID,
                    UPDATES_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Avisos cuando hay una nueva versión disponible de RedActiva"
                    setSound(defaultSound, soundAttrs)
                    enableVibration(false)
                }
                manager.createNotificationChannel(updatesChannel)
            }
            if (manager.getNotificationChannel(DAILY_CHECKIN_CHANNEL_ID) == null) {
                val checkInChannel = NotificationChannel(
                    DAILY_CHECKIN_CHANNEL_ID,
                    DAILY_CHECKIN_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Un saludo breve y opcional una vez al día para acompañar a tu familia"
                    setSound(defaultSound, soundAttrs)
                    enableVibration(false)
                }
                manager.createNotificationChannel(checkInChannel)
            }
        }
    }

    fun canUseFullScreenAlerts(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return manager.canUseFullScreenIntent()
    }

    private fun hasNotifyPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildMonitorServiceNotification(
        context: Context,
        barrioName: String,
        municipality: String
    ): Notification {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            MONITOR_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val label = when {
            barrioName.isBlank() -> "Tu barrio"
            barrioName.equals(municipality, ignoreCase = true) -> municipality
            else -> "$barrioName ($municipality)"
        }
        return NotificationCompat.Builder(context, MONITOR_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("RedActiva · Guardia activa")
            .setContentText("Escuchando alertas de pánico en $label aun con pantalla bloqueada")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun showEmergencyNotification(
        context: Context,
        alert: PanicAlert,
        distanceMeters: Double,
        activatedAtMs: Long = alert.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        silenced: Boolean = AlertMonitorPrefs.isAlertSilenced(context, alert.id)
    ) {
        if (!hasNotifyPermission(context)) {
            Log.e("AlertNotif", "Permiso POST_NOTIFICATIONS denegado: no se puede mostrar notificación de emergencia para alertId=${alert.id}")
            return
        }

        ensureChannel(context)
        val blocksText = GeoUtils.formatBlocksOnly(distanceMeters)
        val typeHeader = when (alert.typeEnum) {
            EmergencyType.SECURITY -> "Alerta de Seguridad"
            EmergencyType.FIRE -> "Alerta de Incendio"
            EmergencyType.MEDICAL -> "Alerta Médica"
        }
        val title = "$typeHeader · ${alert.senderName}"
        val locationRef = buildString {
            val addr = alert.senderAddress.trim()
            val barrio = alert.barrioName.trim()
            if (addr.isNotBlank()) append(addr)
            if (barrio.isNotBlank() && !addr.contains(barrio, ignoreCase = true)) {
                if (isNotEmpty()) append(", ")
                append(barrio)
            }
            if (isEmpty()) append("tu zona")
        }
        val baseLine = "En $locationRef ($blocksText). Tocá para ver y coordinar ayuda o llamar al 911."
        val bigText = buildString {
            append(baseLine)
            if (alert.municipality.isNotBlank()) {
                append("\nLocalidad: ${alert.municipality}")
            }
            if (alert.hasMedicalInfo) {
                append("\nFicha médica: ${alert.formattedMedicalSummary}")
            }
            if (silenced) {
                append("\nSonido silenciado para esta alerta. Seguís viendo ubicación y chat.")
            }
        }

        emergencySnapshots[alert.id] = EmergencyNotifSnapshot(
            title = title,
            body = baseLine,
            bigText = bigText,
            activatedAtMs = activatedAtMs
        )

        postEmergencyNotification(
            context = context,
            alertId = alert.id,
            title = title,
            body = baseLine,
            bigText = bigText,
            activatedAtMs = activatedAtMs,
            silenced = silenced
        )
    }

    fun markEmergencyNotificationSilenced(
        context: Context,
        alertId: String,
        titleFallback: String = "",
        bodyFallback: String = "",
        bigTextFallback: String = "",
        activatedAtMsFallback: Long = 0L
    ) {
        if (alertId.isBlank()) return
        if (!hasNotifyPermission(context)) {
            Log.w("AlertNotif", "Permiso POST_NOTIFICATIONS denegado al marcar silenciada alertId=$alertId")
            return
        }
        val snap = emergencySnapshots[alertId]
        val title = snap?.title?.takeIf { it.isNotBlank() }
            ?: titleFallback.takeIf { it.isNotBlank() }
            ?: "Alerta activa (silenciada)"
        val body = snap?.body?.takeIf { it.isNotBlank() }
            ?: bodyFallback.takeIf { it.isNotBlank() }
            ?: "Sonido silenciado para esta alerta. Tocá para seguir viendo ubicación y chat."
        val rawBig = snap?.bigText?.takeIf { it.isNotBlank() }
            ?: bigTextFallback.takeIf { it.isNotBlank() }
            ?: body
        val bigText = if (rawBig.contains("Sonido silenciado", ignoreCase = true)) {
            rawBig
        } else {
            "$rawBig\nSonido silenciado para esta alerta. Seguís viendo ubicación y chat."
        }
        val activatedMs = snap?.activatedAtMs?.takeIf { it > 0L }
            ?: activatedAtMsFallback.takeIf { it > 0L }
            ?: System.currentTimeMillis()

        postEmergencyNotification(
            context = context,
            alertId = alertId,
            title = title,
            body = body,
            bigText = bigText,
            activatedAtMs = activatedMs,
            silenced = true
        )
    }

    private fun postEmergencyNotification(
        context: Context,
        alertId: String,
        title: String,
        body: String,
        bigText: String,
        activatedAtMs: Long,
        silenced: Boolean
    ) {
        ensureChannel(context)
        val viewIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ALERT_ID, alertId)
        }
        val viewPendingIntent = PendingIntent.getActivity(
            context,
            alertId.hashCode(),
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (silenced) "$title · Silenciada" else title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(if (silenced) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(if (silenced) 0xFF64748B.toInt() else 0xFFD32F2F.toInt())
            .setWhen(activatedAtMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setOngoing(!silenced)
            .setSilent(silenced)
            .setOnlyAlertOnce(silenced)
            .setAutoCancel(false)
            .setContentIntent(viewPendingIntent)

        if (!silenced) {
            if (!canUseFullScreenAlerts(context)) {
                Log.w("AlertNotif", "Permiso USE_FULL_SCREEN_INTENT no habilitado por el sistema en Android 14+.")
            }
            val silenceIntent = Intent(context, AlertSilenceReceiver::class.java).apply {
                action = AlertSilenceReceiver.ACTION_SILENCE_ALERT
                putExtra(EXTRA_ALERT_ID, alertId)
                putExtra(EXTRA_ALERT_TITLE, title)
                putExtra(EXTRA_ALERT_BODY, body)
                putExtra(EXTRA_ALERT_BIG_TEXT, bigText)
                putExtra(EXTRA_ALERT_ACTIVATED_MS, activatedAtMs)
            }
            val silencePendingIntent = PendingIntent.getBroadcast(
                context,
                ("silence_$alertId").hashCode(),
                silenceIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Silenciar esta alerta", silencePendingIntent)
            builder.setFullScreenIntent(viewPendingIntent, true)
            builder.setVibrate(longArrayOf(0L, 650L, 180L, 650L, 180L, 900L))
        }

        builder.addAction(0, "Ver alerta", viewPendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(alertId.hashCode(), builder.build())
        }
    }

    fun showFamilyStatusNotification(
        context: Context,
        memberId: String,
        title: String,
        message: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("family_$memberId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, FAMILY_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("family_$memberId").hashCode(), notification)
        }
    }

    fun showFamilyArrivalOkNotification(
        context: Context,
        memberId: String,
        displayName: String,
        destinationLabel: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("family_ok_$memberId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dest = destinationLabel.ifBlank { "casa" }
        val message = "Ok \u2714\uFE0F $displayName avisó que ya llegó bien a $dest. Tocá OK en Chat rápido para cerrar."
        val notification = NotificationCompat.Builder(context, FAMILY_NOTICES_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\u2714\uFE0F $displayName llegó bien a casa")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setColor(0xFF10B981.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("family_ok_$memberId").hashCode(), notification)
        }
    }

    fun showFamilyLocationRequestNotification(
        context: Context,
        linkId: String,
        requesterName: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("family_req_$linkId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val message = "$requesterName solicita ver tu geolocalización en tiempo real. Entrá a Familia para aceptar o rechazar."
        val notification = NotificationCompat.Builder(context, FAMILY_NOTICES_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\uD83D\uDCCD Solicitud de ubicación en vivo")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("family_req_$linkId").hashCode(), notification)
        }
    }

    fun showFamilyLiveLocationSharedNotification(
        context: Context,
        linkId: String,
        sharerName: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("family_share_$linkId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val message = "$sharerName comenzó a compartir su geolocalización en tiempo real. Tocá 'Ver mapa' en Familia."
        val notification = NotificationCompat.Builder(context, FAMILY_NOTICES_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\uD83D\uDCCD $sharerName compartió su ubicación")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setColor(0xFF10B981.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("family_share_$linkId").hashCode(), notification)
        }
    }

    fun showFamilyQuickMessageNotification(
        context: Context,
        linkId: String,
        msgId: String,
        senderName: String,
        text: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val notifId = ("family_qm_${linkId}_$msgId").hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, FAMILY_NOTICES_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\uD83D\uDCAC $senderName (Chat familiar)")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun showFamilyRequestNotification(
        context: Context,
        linkId: String,
        requesterName: String,
        relationLabel: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val notifId = ("family_link_$linkId").hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val message = "$requesterName te envió una solicitud para agregarse como $relationLabel en Familia."
        val notification = NotificationCompat.Builder(context, FAMILY_NOTICES_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 Nueva solicitud familiar")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun showFamilyCheckInNotification(
        context: Context,
        memberId: String,
        eventKey: String,
        title: String,
        message: String,
        isZoneAlert: Boolean = false
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val notifId = ("family_ci_${memberId}_$eventKey").hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val channel = if (isZoneAlert) FAMILY_CHANNEL_ID else FAMILY_NOTICES_CHANNEL_ID
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setColor(if (isZoneAlert) 0xFFF59E0B.toInt() else 0xFF10B981.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun showWalkPreOverdueNotification(
        context: Context,
        sessionId: String,
        targetName: String,
        remainingSeconds: Long
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("walk_warn_$sessionId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val minsLeft = ((remainingSeconds + 59L) / 60L).coerceAtLeast(1L)
        val message = "Falta${if (minsLeft == 1L) "" else "n"} ~$minsLeft min para avisar demora a $targetName. Entrá para sumar +10 min o confirmar 'Llegué ✔'."
        val notification = NotificationCompat.Builder(context, FAMILY_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⏳ Regreso Seguro por vencer")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setColor(0xFFF59E0B.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("walk_warn_$sessionId").hashCode(), notification)
        }
    }

    fun showAppUpdateNotification(
        context: Context,
        latestVersionCode: Long,
        latestVersionName: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val versionLabel = latestVersionName.trim().ifBlank { "$latestVersionCode" }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            APP_UPDATE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, UPDATES_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("RedActiva tiene una nueva versión disponible")
            .setContentText("Tocá para actualizar a la versión $versionLabel")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setColor(0xFF10B981.toInt())
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(APP_UPDATE_NOTIFICATION_ID, notification)
        }
    }

    fun showDailyCheckInNotification(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotifyPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            DAILY_CHECKIN_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, DAILY_CHECKIN_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setColor(0xFF16A37A.toInt())
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(DAILY_CHECKIN_NOTIFICATION_ID, notification)
        }
    }

    fun cancelEmergencyNotification(context: Context, alertId: String) {
        emergencySnapshots.remove(alertId)
        runCatching {
            NotificationManagerCompat.from(context).cancel(alertId.hashCode())
        }
    }
}
