package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.FamilyLiveLocation
import com.example.data.GeoUtils
import com.example.data.PanicAlert
import com.example.utils.AlertMonitorPrefs
import com.example.utils.AlertNotificationHelper
import com.example.utils.LocalAlertPlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class RedActivaAlertMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alertListener: ListenerRegistration? = null
    private var familyListener: ListenerRegistration? = null
    private var localPlayer: LocalAlertPlayer? = null
    private var currentKey: String = ""

    override fun onCreate() {
        super.onCreate()
        localPlayer = LocalAlertPlayer(this)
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
            attachListeners(effectiveUid, target.barrioId, target.centerLat, target.centerLng)
        }

        return START_STICKY
    }

    private fun attachListeners(
        uid: String,
        barrioId: String,
        centerLat: Double,
        centerLng: Double
    ) {
        alertListener?.remove()
        familyListener?.remove()

        val dbId = getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)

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

                // Cancel notifications for resolved/expired/deleted alerts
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

        familyListener = db.collection("family_locations")
            .whereArrayContains("authorizedViewerUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val now = System.currentTimeMillis()
                val locs = snapshot.toObjects(FamilyLiveLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                locs.forEach { loc ->
                    val sessionKey = loc.walkSessionId.ifBlank { "legacy_${loc.updatedAt?.seconds ?: 0L}" }
                    val eventMs = loc.walkEventAtMs.takeIf { it > 0L } ?: (loc.updatedAt?.toDate()?.time ?: 0L)
                    val ageMs = if (eventMs > 0L) (now - eventMs).coerceAtLeast(0L) else Long.MAX_VALUE

                    when (loc.walkStatus) {
                        "OVERDUE" -> {
                            // Solo alertar viajes recientes (< 90 min) y 1 sola vez por walkSessionId
                            if (loc.walkSessionId.isNotBlank() && ageMs <= 90L * 60L * 1000L) {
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
                        }

                        "ARRIVED" -> {
                            if (loc.walkSessionId.isNotBlank() && ageMs <= 20L * 60L * 1000L) {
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
    }

    private fun acquireBriefWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RedActiva:AlertWake")
            wl.acquire(15_000L)
        }
    }

    override fun onDestroy() {
        alertListener?.remove()
        familyListener?.remove()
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
