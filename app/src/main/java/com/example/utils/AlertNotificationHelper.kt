package com.example.utils

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.GeoUtils
import com.example.data.PanicAlert

object AlertNotificationHelper {
    private const val CHANNEL_ID = "red_activa_emergency_alerts"
    private const val CHANNEL_NAME = "Alertas vecinales Red Activa"
    private const val MONITOR_CHANNEL_ID = "red_activa_monitor_service"
    private const val MONITOR_CHANNEL_NAME = "Escucha vecinal 24/7"
    private const val FAMILY_CHANNEL_ID = "red_activa_family_alerts"
    private const val FAMILY_CHANNEL_NAME = "Avisos Familia y Volviendo a Casa"
    private const val FAMILY_ARRIVAL_CHANNEL_ID = "red_activa_family_arrival_ok"
    private const val FAMILY_ARRIVAL_CHANNEL_NAME = "Confirmaciones de llegada segura"
    const val MONITOR_NOTIFICATION_ID = 7001
    const val EXTRA_ALERT_ID = "extra_open_alert_id"
    const val EXTRA_OPEN_FAMILY_TAB = "extra_open_family_tab"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos urgentes de siniestros vecinales incluso con pantalla bloqueada"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null) // LocalAlertPlayer reproduce la alarma sonora del dispositivo
                    enableVibration(false)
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
            if (manager.getNotificationChannel(FAMILY_CHANNEL_ID) == null) {
                val familyChannel = NotificationChannel(
                    FAMILY_CHANNEL_ID,
                    FAMILY_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos de demora o emergencia de familiares vinculados"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(familyChannel)
            }
            if (manager.getNotificationChannel(FAMILY_ARRIVAL_CHANNEL_ID) == null) {
                val arrivalChannel = NotificationChannel(
                    FAMILY_ARRIVAL_CHANNEL_ID,
                    FAMILY_ARRIVAL_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Confirmaciones tranquilas de que un familiar llegó bien a destino"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null) // LocalAlertPlayer reproduce un tono amable de bienestar
                    enableVibration(false)
                }
                manager.createNotificationChannel(arrivalChannel)
            }
        }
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
            .setContentTitle("Red Activa · Guardia activa")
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
        activatedAtMs: Long = alert.createdAt?.toDate()?.time ?: System.currentTimeMillis()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val blocksText = GeoUtils.formatBlocksOnly(distanceMeters)
        val title = "\u2757 Siniestro en ${alert.barrioName} (a $blocksText)"
        val baseLine = "\u26A0\uFE0F ${alert.senderName} está sufriendo ${alert.typeEnum.incidentPhrase}."
        val bigText = buildString {
            append(baseLine)
            append("\nUbicación: ${alert.senderAddress} · ${alert.barrioName}, ${alert.municipality}")
            if (alert.hasMedicalInfo) {
                append("\nFicha médica: ${alert.formattedMedicalSummary}")
            }
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ALERT_ID, alert.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(baseLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFD32F2F.toInt())
            .setWhen(activatedAtMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), builder.build())
        }
    }

    fun showFamilyStatusNotification(
        context: Context,
        memberId: String,
        title: String,
        message: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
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
        val notification = NotificationCompat.Builder(context, FAMILY_ARRIVAL_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\u2714\uFE0F $displayName llegó bien a casa")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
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
        val notification = NotificationCompat.Builder(context, FAMILY_ARRIVAL_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("\uD83D\uDCCD Solicitud de ubicación en vivo")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("family_req_$linkId").hashCode(), notification)
        }
    }

    fun showFamilyCheckInNotification(
        context: Context,
        memberId: String,
        eventKey: String,
        title: String,
        message: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FAMILY_TAB, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("family_ci_${memberId}_$eventKey").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, FAMILY_ARRIVAL_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(0xFF10B981.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("family_ci_${memberId}_$eventKey").hashCode(), notification)
        }
    }

    fun showWalkPreOverdueNotification(
        context: Context,
        sessionId: String,
        targetName: String,
        remainingSeconds: Long
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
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
            .setColor(0xFFF59E0B.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("walk_warn_$sessionId").hashCode(), notification)
        }
    }

    fun cancelEmergencyNotification(context: Context, alertId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(alertId.hashCode())
        }
    }
}
