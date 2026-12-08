package com.example.utils

import android.Manifest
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
    const val EXTRA_ALERT_ID = "extra_open_alert_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos urgentes de siniestros vecinales en tu barrio"
                    setSound(null, null) // LocalAlertPlayer reproduce la alarma sonora del dispositivo
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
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
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ALERT_ID, alert.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(baseLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFFD32F2F.toInt())
            .setWhen(activatedAtMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), notification)
        }
    }

    fun cancelEmergencyNotification(context: Context, alertId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(alertId.hashCode())
        }
    }
}
