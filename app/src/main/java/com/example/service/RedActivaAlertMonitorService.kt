package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.GeoUtils
import com.example.data.PanicAlert
import com.example.utils.AlertMonitorPrefs
import com.example.utils.AlertNotificationHelper
import com.example.utils.LocalAlertPlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RedActivaAlertMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alertListener: ListenerRegistration? = null
    private var familyListener: ListenerRegistration? = null
    private var familyLinksListener: ListenerRegistration? = null
    private var presenceJob: Job? = null
    private var localPlayer: LocalAlertPlayer? = null
    private var currentKey: String = ""

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                localPlayer?.stop()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        localPlayer = LocalAlertPlayer(this)
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenOffReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(screenOffReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SIREN) {
            localPlayer?.stop()
            return START_STICKY
        }

        val target = AlertMonitorPrefs.getTarget(this)
        val authUid = Firebase.auth.currentUser?.uid
        val effectiveUid = authUid ?: target.userId

        if (!target.enabled || effectiveUid.isBlank() || target.barrioId.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val foregroundNotification = AlertNotificationHelper.buildMonitorServiceNotification(
            context = this,
            barrioName = target.barrioName,
            municipality = target.municipality
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                AlertNotificationHelper.MONITOR_NOTIFICATION_ID,
                foregroundNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(AlertNotificationHelper.MONITOR_NOTIFICATION_ID, foregroundNotification)
        }

        val nextKey = "$effectiveUid|${target.barrioId}|${target.municipality}"
        if (nextKey != currentKey || alertListener == null) {
            currentKey = nextKey
            attachListeners(
                uid = effectiveUid,
                barrioId = target.barrioId,
                municipality = target.municipality,
                centerLat = target.centerLat,
                centerLng = target.centerLng
            )
        }

        return START_STICKY
    }

    private fun attachListeners(
        uid: String,
        barrioId: String,
        municipality: String,
        centerLat: Double,
        centerLng: Double
    ) {
        alertListener?.remove()
        familyListener?.remove()
        familyLinksListener?.remove()
        presenceJob?.cancel()

        val dbId = getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)

        if (municipality.length >= 2 && barrioId.length >= 2) {
            presenceJob = serviceScope.launch {
                while (isActive) {
                    if (Firebase.auth.currentUser?.uid == uid) {
                        runCatching {
                            db.collection("barrio_members").document(uid).set(
                                mapOf(
                                    "userId" to uid,
                                    "barrioId" to barrioId.take(64),
                                    "municipality" to municipality.take(60),
                                    "isOnline" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    delay(60_000L)
                }
            }
        }

        alertListener = db.collection("alerts")
            .whereEqualTo("barrioId", barrioId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    Log.w(TAG, "Alert listener warning: ${error?.message}")
                    return@addSnapshotListener
                }
                val now = System.currentTimeMillis()
                val alerts = snapshot.toObjects(PanicAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val activeIncoming = alerts.filter { it.isCurrentlyActive(now) && it.userId != uid }
                val activeIds = alerts.filter { it.isCurrentlyActive(now) }.map { it.id }.toSet()

                alerts.filter { !it.isCurrentlyActive(now) }.forEach {
                    AlertNotificationHelper.cancelEmergencyNotification(this, it.id)
                    AlertMonitorPrefs.unmarkAlert(this, it.id)
                }

                activeIncoming.forEach { alert ->
                    if (AlertMonitorPrefs.markAlertNotifiedIfNew(this, alert.id)) {
                        acquireBriefWakeLock()
                        val dist = GeoUtils.distanceMeters(centerLat, centerLng, alert.latitude, alert.longitude)
                        val activatedMs = alert.createdAt?.toDate()?.time ?: now
                        AlertNotificationHelper.showEmergencyNotification(this, alert, dist, activatedMs)
                        if (!alert.silentMode) {
                            localPlayer?.startSirenAndVibration(serviceScope, durationMillis = 12_000L)
                        }
                    }
                }
                if (activeIds.isEmpty()) {
                    localPlayer?.stop()
                }
            }

        familyLinksListener = db.collection("family_links")
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val now = System.currentTimeMillis()
                val links = snapshot.toObjects(FamilyLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                links.filter { it.isAccepted }.forEach { link ->
                    if (link.isLocationRequestedFromMe(uid) && link.locationRequestAtMs > 0L) {
                        val reqAgeMs = (now - link.locationRequestAtMs).coerceAtLeast(0L)
                        if (reqAgeMs <= 10L * 60L * 1000L) {
                            val reqKey = "locreq_${link.id}_${link.locationRequestId}"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, reqKey)) {
                                acquireBriefWakeLock()
                                AlertNotificationHelper.showFamilyLocationRequestNotification(
                                    context = this,
                                    linkId = link.id,
                                    requesterName = link.locationRequestFromName.ifBlank { link.relativeName(uid) }
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }

                    if (link.isAwaitingMyOk(uid) && link.quickChatArrivalId.isNotBlank() && link.quickChatArrivalAtMs > 0L) {
                        val arrAgeMs = (now - link.quickChatArrivalAtMs).coerceAtLeast(0L)
                        if (arrAgeMs <= 15L * 60L * 1000L) {
                            val arrKey = "arr_${link.id}_${link.quickChatArrivalId}"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, arrKey)) {
                                AlertNotificationHelper.showFamilyArrivalOkNotification(
                                    context = this,
                                    memberId = link.relativeUid(uid),
                                    displayName = link.quickChatArrivalFromName.ifBlank { link.relativeName(uid) },
                                    destinationLabel = "casa"
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }
                }
            }

        familyListener = db.collection("family_locations")
            .whereArrayContains("authorizedViewerUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val now = System.currentTimeMillis()
                val locs = snapshot.toObjects(FamilyLiveLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                locs.forEach { loc ->
                    if (loc.userId == uid) return@forEach

                    // Check-in tranquilo ("Estoy bien") reciente (< 15 min)
                    if (loc.checkInText.isNotBlank() && loc.checkInAtMs > 0L) {
                        val ciAge = now - loc.checkInAtMs
                        if (ciAge in 0L..(15L * 60L * 1000L)) {
                            val ciKey = "ci_${loc.userId}_${loc.checkInAtMs}"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, ciKey)) {
                                AlertNotificationHelper.showFamilyCheckInNotification(
                                    context = this,
                                    memberId = loc.userId,
                                    eventKey = "ci_${loc.checkInAtMs}",
                                    title = "\u2714\uFE0F ${loc.displayName}: Estoy bien",
                                    message = loc.checkInText
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }

                    // Aviso automático de entrada/salida de zona habitual ("Casa", "Trabajo", "Colegio")
                    if (loc.zoneEventText.isNotBlank() && loc.zoneEventAtMs > 0L && loc.zoneEventId.isNotBlank()) {
                        val zAge = now - loc.zoneEventAtMs
                        if (zAge in 0L..(15L * 60L * 1000L)) {
                            val zKey = "zn_${loc.userId}_${loc.zoneEventId}"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, zKey)) {
                                AlertNotificationHelper.showFamilyCheckInNotification(
                                    context = this,
                                    memberId = loc.userId,
                                    eventKey = "zn_${loc.zoneEventId}",
                                    title = "\uD83D\uDCCD ${loc.displayName} · Zona segura",
                                    message = loc.zoneEventText
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }

                    val sessionKey = loc.walkSessionId.takeIf { it.isNotBlank() } ?: return@forEach
                    val eventMs = loc.walkEventAtMs
                    if (eventMs <= 0L) return@forEach
                    val ageMs = now - eventMs
                    if (ageMs < 0L || ageMs > 15L * 60L * 1000L) return@forEach

                    when (loc.walkStatus) {
                        "OVERDUE" -> {
                            val key = "${loc.userId}_${sessionKey}_OVERDUE"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, key)) {
                                acquireBriefWakeLock()
                                AlertNotificationHelper.showFamilyStatusNotification(
                                    context = this,
                                    memberId = loc.userId,
                                    title = "\u2757 ${loc.displayName} no confirmó llegada",
                                    message = "Se cumplió el tiempo de 'Volviendo a Casa' (${loc.transportLabel}). Última zona: ${loc.locationLabel.ifBlank { loc.destinationLabel }}."
                                )
                                localPlayer?.startSirenAndVibration(serviceScope, durationMillis = 7_000L)
                            }
                        }

                        "ARRIVED" -> {
                            val key = "${loc.userId}_${sessionKey}_ARRIVED"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, key)) {
                                AlertNotificationHelper.showFamilyArrivalOkNotification(
                                    context = this,
                                    memberId = loc.userId,
                                    displayName = loc.displayName,
                                    destinationLabel = loc.destinationLabel
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }
                }
            }
    }

    private fun acquireBriefWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RedActiva:AlertWake")
            wl.acquire(15_000L)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val target = AlertMonitorPrefs.getTarget(applicationContext)
        if (target.enabled && target.userId.isNotBlank() && target.barrioId.isNotBlank()) {
            runCatching {
                val restartIntent = Intent(applicationContext, ServiceRestartReceiver::class.java).apply {
                    action = ServiceRestartReceiver.ACTION_RESTART_MONITOR
                }
                val flags = PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                val pi = PendingIntent.getBroadcast(applicationContext, 9104, restartIntent, flags)
                val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                am?.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 1_200L, pi)
            }
            startOrUpdate(applicationContext)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        presenceJob?.cancel()
        alertListener?.remove()
        familyListener?.remove()
        familyLinksListener?.remove()
        localPlayer?.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "AlertMonitorSvc"
        const val ACTION_STOP_SIREN = "com.example.service.ACTION_STOP_SIREN"

        fun startOrUpdate(context: Context) {
            val target = AlertMonitorPrefs.getTarget(context)
            if (!target.enabled || target.barrioId.isBlank() || target.userId.isBlank()) {
                stop(context)
                return
            }
            val intent = Intent(context, RedActivaAlertMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }.onFailure {
                Log.w(TAG, "No se pudo iniciar monitoreo en segundo plano: ${it.message}")
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, RedActivaAlertMonitorService::class.java))
            }
        }
    }
}
