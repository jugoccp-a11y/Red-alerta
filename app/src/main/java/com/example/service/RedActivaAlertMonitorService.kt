package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.BuenosAiresCatalog
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.FamilyQuickMessage
import com.example.data.GeoUtils
import com.example.data.PANIC_RADIUS_METERS
import com.example.data.PanicAlert
import com.example.data.UserProfile
import com.example.utils.AlertMonitorPrefs
import com.example.utils.AlertNotificationHelper
import com.example.utils.EmergencyAudioController
import com.example.utils.LocationAccuracyHelper
import com.example.utils.LocalAlertPlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RedActivaAlertMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alertListener: ListenerRegistration? = null
    private var familyListener: ListenerRegistration? = null
    private var familyLinksListener: ListenerRegistration? = null
    private var releaseListener: ListenerRegistration? = null
    private val quickMessageListeners = mutableMapOf<String, ListenerRegistration>()
    private val latestQuickChatEpochs = mutableMapOf<String, Long>()
    private val knownActiveAlertIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private var presenceJob: Job? = null
    private var localPlayer: LocalAlertPlayer? = null
    private var currentKey: String = ""

    private val systemHardwareReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (EmergencyAudioController.shouldSilenceOnScreenOff()) {
                        val playingId = EmergencyAudioController.activeAlertId
                        if (!playingId.isNullOrBlank()) {
                            AlertMonitorPrefs.markAlertSilenced(this@RedActivaAlertMonitorService, playingId)
                            AlertNotificationHelper.markEmergencyNotificationSilenced(this@RedActivaAlertMonitorService, playingId)
                        }
                        EmergencyAudioController.stopIfAlert(playingId)
                        localPlayer?.stopEmergencyOnly()
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    // Encender la pantalla para leer la alerta NO debe silenciar la alarma de pánico.
                    Log.d(TAG, "ACTION_SCREEN_ON recibido; alarma se mantiene activa hasta silenciado explícito.")
                }
                VOLUME_CHANGED_ACTION -> {
                    val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                    val isRelevantStream = streamType == -1 ||
                        streamType == AudioManager.STREAM_ALARM ||
                        streamType == AudioManager.STREAM_RING ||
                        streamType == AudioManager.STREAM_MUSIC
                    val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                    val prevVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_PREV_VALUE, -1)
                    val changed = newVol != -1 && prevVol != -1 && newVol != prevVol
                    if (isRelevantStream && changed && EmergencyAudioController.shouldSilenceOnVolumeChange()) {
                        val playingId = EmergencyAudioController.activeAlertId
                        Log.i(TAG, "Silenciando alertId=$playingId por cambio de volumen (stream=$streamType, $prevVol->$newVol).")
                        if (!playingId.isNullOrBlank()) {
                            AlertMonitorPrefs.markAlertSilenced(this@RedActivaAlertMonitorService, playingId)
                            AlertNotificationHelper.markEmergencyNotificationSilenced(this@RedActivaAlertMonitorService, playingId)
                        }
                        EmergencyAudioController.stopIfAlert(playingId)
                        localPlayer?.stopEmergencyOnly()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        localPlayer = LocalAlertPlayer(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(VOLUME_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            this,
            systemHardwareReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SIREN) {
            val alertId = intent.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_ID)
            if (!alertId.isNullOrBlank()) {
                AlertMonitorPrefs.markAlertSilenced(this, alertId)
                EmergencyAudioController.stopIfAlert(alertId)
                if (EmergencyAudioController.activeAlertId == null) {
                    localPlayer?.stopEmergencyOnly()
                }
            } else {
                val playingId = EmergencyAudioController.activeAlertId
                if (!playingId.isNullOrBlank()) {
                    AlertMonitorPrefs.markAlertSilenced(this, playingId)
                }
                EmergencyAudioController.stopAll()
                localPlayer?.stopEmergencyOnly()
            }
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
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    AlertNotificationHelper.MONITOR_NOTIFICATION_ID,
                    foregroundNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(AlertNotificationHelper.MONITOR_NOTIFICATION_ID, foregroundNotification)
            }
        } catch (e: Exception) {
            isServiceRunning = false
            Log.e(TAG, "Error crítico en startForeground (Android ${Build.VERSION.SDK_INT}): ${e.message}", e)
            stopSelf()
            return START_NOT_STICKY
        }
        isServiceRunning = true

        val cleanBarrioId = target.barrioId.trim().take(64)
        val cleanMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(target.municipality)
            .ifBlank { target.municipality.trim() }
            .take(60)
        val nextKey = "$effectiveUid|$cleanBarrioId|$cleanMuni"
        if (nextKey != currentKey || alertListener == null) {
            currentKey = nextKey
            attachListeners(
                uid = effectiveUid,
                barrioId = cleanBarrioId,
                municipality = cleanMuni,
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
        releaseListener?.remove()
        quickMessageListeners.values.forEach { it.remove() }
        quickMessageListeners.clear()
        latestQuickChatEpochs.clear()
        presenceJob?.cancel()

        val dbId = getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)

        releaseListener = db.collection("app_config").document("android_release")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                runCatching {
                    val latestVersionCode = snapshot.getLong("latestVersionCode")
                        ?: (snapshot.get("latestVersionCode") as? Number)?.toLong()
                        ?: 0L
                    val latestVersionName = snapshot.getString("latestVersionName").orEmpty().trim()
                    val apkUrl = snapshot.getString("apkUrl").orEmpty().trim()
                    val installedVersionCode = AlertMonitorPrefs.getInstalledVersionCode(this)
                    val alreadyNotified = AlertMonitorPrefs.getNotifiedVersionCode(this)
                    val alreadyDismissed = AlertMonitorPrefs.getDismissedReleaseVersionCode(this)
                    if (latestVersionCode > installedVersionCode &&
                        latestVersionCode > alreadyNotified &&
                        latestVersionCode > alreadyDismissed &&
                        apkUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        AlertMonitorPrefs.setNotifiedVersionCode(this, latestVersionCode)
                        AlertNotificationHelper.showAppUpdateNotification(
                            context = this,
                            latestVersionCode = latestVersionCode,
                            latestVersionName = latestVersionName
                        )
                    }
                }
            }

        if (municipality.length >= 2 && barrioId.length >= 2) {
            presenceJob = serviceScope.launch {
                var activeBarrioId = barrioId
                var activeMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality).ifBlank { municipality }
                var activeBarrioName = AlertMonitorPrefs.getTarget(this@RedActivaAlertMonitorService).barrioName
                var activeLat = centerLat
                var activeLng = centerLng

                while (isActive) {
                    val savedTarget = AlertMonitorPrefs.getTarget(this@RedActivaAlertMonitorService)
                    if (savedTarget.followGps && LocationAccuracyHelper.hasFineOrCoarsePermission(this@RedActivaAlertMonitorService)) {
                        try {
                            val fix = LocationAccuracyHelper.fetchBestGpsFix(
                                context = this@RedActivaAlertMonitorService,
                                maxWaitMillis = 3_500L,
                                desiredAccuracyMeters = 80f
                            )
                            if (fix != null) {
                                val syntheticHome = UserProfile(
                                    userId = uid,
                                    municipality = savedTarget.homeMunicipality.ifBlank { savedTarget.municipality },
                                    barrioId = savedTarget.homeBarrioId.ifBlank { savedTarget.barrioId },
                                    barrioName = savedTarget.homeBarrioName.ifBlank { savedTarget.barrioName },
                                    latitude = savedTarget.homeLat,
                                    longitude = savedTarget.homeLng
                                )
                                val resolved = BuenosAiresCatalog.resolveActiveZone(
                                    profile = syntheticHome,
                                    gpsLat = fix.latitude,
                                    gpsLng = fix.longitude,
                                    gpsMunicipalityHint = fix.municipalityHint,
                                    gpsLocalityHint = fix.localityHint,
                                    followCurrentGps = true
                                )
                                activeLat = resolved.centerLat
                                activeLng = resolved.centerLng
                                val resolvedMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(resolved.municipality)
                                    .ifBlank { resolved.municipality.trim() }
                                val resolvedBarrioId = resolved.barrioId.trim().take(64)
                                if (resolvedBarrioId.isNotBlank() &&
                                    (resolvedBarrioId != activeBarrioId || resolvedMuni != activeMuni)
                                ) {
                                    activeBarrioId = resolvedBarrioId
                                    activeMuni = resolvedMuni
                                    activeBarrioName = resolved.barrioName
                                    AlertMonitorPrefs.saveTarget(
                                        context = this@RedActivaAlertMonitorService,
                                        userId = uid,
                                        barrioId = activeBarrioId,
                                        barrioName = activeBarrioName,
                                        municipality = activeMuni,
                                        lat = activeLat,
                                        lng = activeLng,
                                        followGps = savedTarget.followGps,
                                        homeBarrioId = syntheticHome.barrioId,
                                        homeBarrioName = syntheticHome.barrioName,
                                        homeMunicipality = syntheticHome.municipality,
                                        homeLat = syntheticHome.latitude,
                                        homeLng = syntheticHome.longitude
                                    )
                                    launch(Dispatchers.Main) {
                                        startOrUpdate(this@RedActivaAlertMonitorService)
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "No se pudo obtener GPS en segundo plano: ${e.message}", e)
                        }
                    }

                    val authUid = Firebase.auth.currentUser?.uid
                    if (authUid == uid) {
                        val canonicalMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(activeMuni)
                            .ifBlank { activeMuni.trim() }
                            .take(60)
                        val cleanBarrio = activeBarrioId.trim().take(64)
                        try {
                            db.collection("barrio_members").document(uid).set(
                                mapOf(
                                    "userId" to uid,
                                    "barrioId" to cleanBarrio,
                                    "municipality" to canonicalMuni,
                                    "isOnline" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Fallo heartbeat barrio_members/$uid (barrio=$cleanBarrio, muni=$canonicalMuni): ${e.message}", e)
                        }
                    } else {
                        Log.w(TAG, "Heartbeat omitido: authUid=$authUid no coincide con targetUid=$uid")
                    }
                    delay(165_000L)
                }
            }
        }

        val canonicalMuniForAlerts = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
            .ifBlank { municipality.trim() }
            .take(60)
        val alertsQuery = if (canonicalMuniForAlerts.length >= 2) {
            db.collection("alerts").whereEqualTo("municipality", canonicalMuniForAlerts)
        } else {
            db.collection("alerts").whereEqualTo("barrioId", barrioId.trim().take(64))
        }
        knownActiveAlertIds.clear()
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "Escuchando alertas en muni='$canonicalMuniForAlerts' barrio='$barrioId' uid='$uid'")
        }

        alertListener = alertsQuery.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    Log.e(TAG, "Error en alertListener (${error?.code}): ${error?.message}", error)
                    return@addSnapshotListener
                }
                val now = System.currentTimeMillis()
                val alerts = snapshot.toObjects(PanicAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val targetBarrioClean = barrioId.trim().take(64)
                val inRangeAlerts = alerts.filter { alert ->
                    val dist = GeoUtils.distanceMeters(centerLat, centerLng, alert.latitude, alert.longitude)
                    alert.barrioId == targetBarrioClean || dist <= PANIC_RADIUS_METERS + 100.0
                }
                val activeIncoming = inRangeAlerts.filter { it.isCurrentlyActive(now) && it.userId != uid }
                val activeIds = inRangeAlerts.filter { it.isCurrentlyActive(now) }.map { it.id }.toSet()
                val previouslyActiveIds = knownActiveAlertIds.toSet()
                val closedRemotelyIds = previouslyActiveIds - activeIds
                val nonActiveIds = alerts.filter { !it.isCurrentlyActive(now) }.map { it.id }.toSet()
                val cleanupIds = (nonActiveIds + closedRemotelyIds).filter { it.isNotBlank() }.toSet()

                cleanupIds.forEach { closedId ->
                    EmergencyAudioController.stopIfAlert(closedId)
                    AlertNotificationHelper.cancelEmergencyNotification(this, closedId)
                    AlertMonitorPrefs.unmarkAlert(this, closedId)
                    AlertMonitorPrefs.clearSilencedAlert(this, closedId)
                    if (closedId in closedRemotelyIds) {
                        val reason = alerts.firstOrNull { it.id == closedId }?.status?.let { "status=$it" } ?: "eliminada o fuera de rango"
                        Log.i(TAG, "Alerta $closedId cerrada remotamente ($reason); alarma, vibración y notificación canceladas.")
                    }
                }
                knownActiveAlertIds.clear()
                knownActiveAlertIds.addAll(activeIds)

                activeIncoming.forEach { alert ->
                    val alreadySilenced = AlertMonitorPrefs.isAlertSilenced(this, alert.id)
                    val dist = GeoUtils.distanceMeters(centerLat, centerLng, alert.latitude, alert.longitude)
                    val isNewNotification = AlertMonitorPrefs.markAlertNotifiedIfNew(this, alert.id)
                    if (isNewNotification) {
                        Log.i(TAG, "Nueva alerta entrante alertId=${alert.id} barrio=${alert.barrioId} dist=${dist.toInt()}m silent=${alert.silentMode} silenced=$alreadySilenced")
                        acquireBriefWakeLock()
                        val activatedMs = alert.createdAt?.toDate()?.time ?: now
                        AlertNotificationHelper.showEmergencyNotification(
                            context = this,
                            alert = alert,
                            distanceMeters = dist,
                            activatedAtMs = activatedMs,
                            silenced = alreadySilenced
                        )
                    }
                    if (!alert.silentMode && !alreadySilenced && !EmergencyAudioController.isPlayingAlert(alert.id)) {
                        Log.i(TAG, "Disparando alarma sonora desde Service para alertId=${alert.id} (isNew=$isNewNotification)")
                        acquireBriefWakeLock()
                        localPlayer?.startSirenAndVibration(
                            scope = serviceScope,
                            durationMillis = Long.MAX_VALUE,
                            alertId = alert.id
                        )
                    }
                }
                val currentPlayingId = EmergencyAudioController.activeAlertId
                if (activeIds.isEmpty() &&
                    (currentPlayingId.isNullOrBlank() ||
                        (!currentPlayingId.startsWith("walk_overdue_") && !currentPlayingId.startsWith("simulacro_")))
                ) {
                    localPlayer?.stopEmergencyOnly()
                }
            }

        familyLinksListener = db.collection("family_links")
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val now = System.currentTimeMillis()
                val links = snapshot.toObjects(FamilyLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

                // Notificar solicitudes entrantes de vínculo familiar recientes (< 10 min)
                links.filter { it.isIncomingPendingFor(uid) }.forEach { req ->
                    val createdMs = req.createdAt?.toDate()?.time ?: 0L
                    if (createdMs > 0L && (now - createdMs) in 0L..(10L * 60L * 1000L)) {
                        val reqKey = "linkreq_${req.id}"
                        if (AlertMonitorPrefs.markFamilyEventIfNew(this, reqKey)) {
                            acquireBriefWakeLock()
                            AlertNotificationHelper.showFamilyRequestNotification(
                                context = this,
                                linkId = req.id,
                                requesterName = req.requesterName.ifBlank { "Familiar" },
                                relationLabel = req.relationLabel.ifBlank { "Familiar" }
                            )
                            localPlayer?.playArrivalOkChime(serviceScope)
                        }
                    }
                }

                val accepted = links.filter { it.isAccepted }
                val acceptedIds = accepted.map { it.id }.toSet()

                // Limpiar listeners de chats eliminados
                val toRemove = quickMessageListeners.keys.filter { it !in acceptedIds }
                toRemove.forEach { linkId ->
                    quickMessageListeners.remove(linkId)?.remove()
                    latestQuickChatEpochs.remove(linkId)
                }

                accepted.forEach { link ->
                    latestQuickChatEpochs[link.id] = link.quickChatEpoch.coerceAtLeast(1L)
                    if (!quickMessageListeners.containsKey(link.id)) {
                        quickMessageListeners[link.id] = db.collection("family_links")
                            .document(link.id)
                            .collection("quick_messages")
                            .whereArrayContains("memberUids", uid)
                            .addSnapshotListener { msgSnap, msgErr ->
                                if (msgErr != null || msgSnap == null) return@addSnapshotListener
                                val msgNow = System.currentTimeMillis()
                                val currentEpoch = latestQuickChatEpochs[link.id] ?: 1L
                                val msgs = msgSnap.toObjects(
                                    FamilyQuickMessage::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                                msgs.forEach { msg ->
                                    if (msg.userId != uid && msg.sessionEpoch == currentEpoch) {
                                        val msgMs = msg.createdAt?.toDate()?.time ?: 0L
                                        if (msgMs > 0L && (msgNow - msgMs) in 0L..(10L * 60L * 1000L)) {
                                            val qmKey = "qm_${link.id}_${msg.id}"
                                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, qmKey)) {
                                                acquireBriefWakeLock()
                                                AlertNotificationHelper.showFamilyQuickMessageNotification(
                                                    context = this,
                                                    linkId = link.id,
                                                    msgId = msg.id,
                                                    senderName = msg.senderName.ifBlank { link.relativeName(uid) },
                                                    text = msg.text
                                                )
                                                localPlayer?.playArrivalOkChime(serviceScope)
                                            }
                                        }
                                    }
                                }
                            }
                    }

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

                    if (link.locationShareFromUid.isNotBlank() &&
                        link.locationShareFromUid != uid &&
                        link.locationShareId.isNotBlank() &&
                        link.locationShareAtMs > 0L
                    ) {
                        val shareAgeMs = now - link.locationShareAtMs
                        if (shareAgeMs in 0L..(10L * 60L * 1000L)) {
                            val shareKey = "locshare_${link.id}_${link.locationShareId}"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, shareKey)) {
                                acquireBriefWakeLock()
                                AlertNotificationHelper.showFamilyLiveLocationSharedNotification(
                                    context = this,
                                    linkId = link.id,
                                    sharerName = link.locationShareFromName.ifBlank { link.relativeName(uid) }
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
                                acquireBriefWakeLock()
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
                                acquireBriefWakeLock()
                                AlertNotificationHelper.showFamilyCheckInNotification(
                                    context = this,
                                    memberId = loc.userId,
                                    eventKey = "ci_${loc.checkInAtMs}",
                                    title = "\u2714\uFE0F ${loc.displayName}: Estoy bien",
                                    message = loc.checkInText,
                                    isZoneAlert = false
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }

                    // Aviso automático de entrada/salida de zona habitual ("Casa", "Trabajo", "Colegio")
                    val zoneAudienceMatches = loc.zoneEventNotifyUid.isBlank() || loc.zoneEventNotifyUid == uid
                    if (zoneAudienceMatches &&
                        loc.zoneEventText.isNotBlank() &&
                        loc.zoneEventAtMs > 0L &&
                        loc.zoneEventId.isNotBlank()
                    ) {
                        val zAge = now - loc.zoneEventAtMs
                        if (zAge in 0L..(15L * 60L * 1000L)) {
                            val zKey = "zn_${loc.userId}_${loc.zoneEventId}"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, zKey)) {
                                acquireBriefWakeLock()
                                AlertNotificationHelper.showFamilyCheckInNotification(
                                    context = this,
                                    memberId = loc.userId,
                                    eventKey = "zn_${loc.zoneEventId}",
                                    title = "\uD83D\uDCCD ${loc.displayName} · Zona habitual",
                                    message = loc.zoneEventText,
                                    isZoneAlert = true
                                )
                                localPlayer?.playArrivalOkChime(serviceScope)
                            }
                        }
                    }

                    // Alerta automática de batería crítica (< 15% y sin cargar) — beneficio Familia Plus / Prueba
                    if (AlertMonitorPrefs.isCachedPlusActive(this) &&
                        loc.batteryLevel in 1..14 &&
                        !loc.batteryCharging
                    ) {
                        val hourBucket = now / 3_600_000L
                        val batKey = "bat_${loc.userId}_$hourBucket"
                        if (AlertMonitorPrefs.markFamilyEventIfNew(this, batKey)) {
                            acquireBriefWakeLock()
                            AlertNotificationHelper.showFamilyStatusNotification(
                                context = this,
                                memberId = loc.userId,
                                title = "🔋 Batería crítica de ${loc.displayName} (${loc.batteryLevel}%)",
                                message = "El celular no está cargando. Conviene chequear cómo está."
                            )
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
                                localPlayer?.startSirenAndVibration(
                                    scope = serviceScope,
                                    durationMillis = Long.MAX_VALUE,
                                    alertId = "walk_overdue_${loc.userId}_$sessionKey"
                                )
                            }
                        }

                        "ARRIVED" -> {
                            val key = "${loc.userId}_${sessionKey}_ARRIVED"
                            if (AlertMonitorPrefs.markFamilyEventIfNew(this, key)) {
                                acquireBriefWakeLock()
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

    @Suppress("DEPRECATION")
    private fun acquireBriefWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val screenWl = runCatching {
                pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "RedActiva:AlertScreenWake"
                ).apply { acquire(12_000L) }
            }.getOrNull()
            if (screenWl == null) {
                val partialWl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RedActiva:AlertWake")
                partialWl.acquire(15_000L)
            }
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

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "onTimeout recibido (startId=$startId, fgsType=$fgsType). Deteniendo servicio ordenadamente para evitar cierre inesperado.")
        isServiceRunning = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf(startId)
    }

    override fun onDestroy() {
        isServiceRunning = false
        runCatching { unregisterReceiver(systemHardwareReceiver) }
        presenceJob?.cancel()
        alertListener?.remove()
        familyListener?.remove()
        familyLinksListener?.remove()
        releaseListener?.remove()
        quickMessageListeners.values.forEach { it.remove() }
        quickMessageListeners.clear()
        localPlayer?.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "AlertMonitorSvc"
        @Volatile
        var isServiceRunning: Boolean = false
            private set
        const val ACTION_STOP_SIREN = "com.example.service.ACTION_STOP_SIREN"
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        private const val EXTRA_VOLUME_STREAM_PREV_VALUE = "android.media.EXTRA_VOLUME_STREAM_PREV_VALUE"

        fun startOrUpdate(context: Context) {
            val target = AlertMonitorPrefs.getTarget(context)
            if (!target.enabled || target.barrioId.isBlank() || target.userId.isBlank()) {
                stop(context)
                return
            }
            val intent = Intent(context, RedActivaAlertMonitorService::class.java)
            try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo iniciar monitoreo en segundo plano: ${e.message}", e)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, RedActivaAlertMonitorService::class.java))
            }
        }
    }
}
