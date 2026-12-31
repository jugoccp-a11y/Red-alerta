package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActiveZoneInfo
import com.example.data.ActivationCodeEntry
import com.example.data.AlertMessage
import com.example.data.AppMonetizationConfig
import com.example.data.BarrioStats
import com.example.data.BuenosAiresCatalog
import com.example.data.CHAT_COOLDOWN_SECONDS
import com.example.data.CameraInquiry
import com.example.data.EmergencyType
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.FamilyQuickMessage
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalWeatherInfo
import com.example.data.MunicipalityChatMessage
import com.example.data.NeighborhoodSponsor
import com.example.data.PANIC_RADIUS_METERS
import com.example.data.PanicAlert
import com.example.data.PlanSource
import com.example.data.PlanTier
import com.example.data.PlusRequest
import com.example.data.REPORT_MAP_TTL_MS
import com.example.data.RedActivaRepository
import com.example.data.RelativeHabitualZone
import com.example.data.ReportCategory
import com.example.data.ReportComment
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.data.resolveEffectivePlan
import com.example.utils.GpsFixResult
import com.example.utils.MunicipalBulletinFetcher
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class RedActivaViewModel(
    private val repository: RedActivaRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(errorFallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.e(TAG, errorFallback, rootError)
                emit(UiState.Error(rootError.message ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Error al cargar tu perfil vecinal")

    private val _liveGpsFix = MutableStateFlow<GpsFixResult?>(null)
    val liveGpsFix: StateFlow<GpsFixResult?> = _liveGpsFix.asStateFlow()

    private val _followCurrentGps = MutableStateFlow(true)
    val followCurrentGps: StateFlow<Boolean> = _followCurrentGps.asStateFlow()
    private val suppressedArrivalBroadcastIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    val activeZoneState: StateFlow<ActiveZoneInfo?> =
        combine(profileState, _liveGpsFix, _followCurrentGps) { pUi, fix, followGps ->
            val profile = (pUi as? UiState.Success)?.data ?: return@combine null
            BuenosAiresCatalog.resolveActiveZone(
                profile = profile,
                gpsLat = fix?.latitude,
                gpsLng = fix?.longitude,
                gpsMunicipalityHint = fix?.municipalityHint,
                gpsLocalityHint = fix?.localityHint,
                followCurrentGps = followGps
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val activeBarrioIdFlow: Flow<String?> = activeZoneState.map { zone ->
        zone?.barrioId?.takeIf { it.isNotBlank() }
    }.distinctUntilChanged()

    private val activeMunicipalityFlow: Flow<String?> = activeZoneState.map { zone ->
        zone?.municipality?.takeIf { it.isNotBlank() }
    }.distinctUntilChanged()

    private val activeMuniChatIdFlow: Flow<String?> = activeZoneState.map { zone ->
        zone?.muniChatId?.takeIf { it.isNotBlank() }
    }.distinctUntilChanged()

    val barrioStatsState: StateFlow<UiState<BarrioStats?>> =
        activeBarrioIdFlow.flatMapLatest { barrioId ->
            if (barrioId == null) flowOf(null) else repository.observeBarrioStats(barrioId)
        }.toUiStateFlow("Error al cargar estadísticas del barrio")

    val municipalityBarriosState: StateFlow<UiState<List<BarrioStats>>> =
        activeMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityBarrios(municipality)
        }.toUiStateFlow("Error al cargar barrios del municipio")

    val municipalityAlertsState: StateFlow<UiState<List<PanicAlert>>> =
        activeMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityAlerts(municipality)
        }.toUiStateFlow("Error al observar alertas del municipio")

    val alertsState: StateFlow<UiState<List<PanicAlert>>> =
        activeZoneState.flatMapLatest { zone ->
            if (zone == null) {
                flowOf(emptyList())
            } else {
                // Escucha todo el municipio y filtra por barrio O dentro de 550m (+100m margen GPS)
                // para que dos teléfonos en Moreno con distinto barrioId no pierdan alertas cercanas.
                repository.observeMunicipalityAlerts(zone.municipality).map { muniAlerts ->
                    muniAlerts.filter { alert ->
                        alert.barrioId == zone.barrioId ||
                            GeoUtils.distanceMeters(zone.centerLat, zone.centerLng, alert.latitude, alert.longitude) <= PANIC_RADIUS_METERS + 100.0
                    }
                }
            }
        }.toUiStateFlow("Error al observar alertas de tu zona")

    private val _tickerNowMs = MutableStateFlow(System.currentTimeMillis())

    private val rawBarrioReportsFlow: Flow<List<IncidentReport>> =
        activeZoneState.flatMapLatest { zone ->
            if (zone == null) {
                flowOf(emptyList())
            } else if (!zone.awayFromHome) {
                repository.observeBarrioReports(zone.barrioId)
            } else {
                repository.observeMunicipalityReports(zone.municipality).map { muniReports ->
                    muniReports.filter { rep ->
                        rep.barrioId == zone.barrioId ||
                            GeoUtils.distanceMeters(zone.centerLat, zone.centerLng, rep.latitude, rep.longitude) <= PANIC_RADIUS_METERS + 150.0
                    }
                }
            }
        }

    private val rawMunicipalityReportsFlow: Flow<List<IncidentReport>> =
        activeMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityReports(municipality)
        }

    val municipalityReportsState: StateFlow<UiState<List<IncidentReport>>> =
        combine(rawMunicipalityReportsFlow, _tickerNowMs) { list, nowMs ->
            list.filter { rep ->
                val createdMs = rep.createdAt?.toDate()?.time
                createdMs == null || (nowMs - createdMs) <= REPORT_MAP_TTL_MS
            }
        }.toUiStateFlow("Error al observar reportes del municipio")

    val reportsState: StateFlow<UiState<List<IncidentReport>>> =
        combine(rawBarrioReportsFlow, _tickerNowMs) { list, nowMs ->
            list.filter { rep ->
                val createdMs = rep.createdAt?.toDate()?.time
                createdMs == null || (nowMs - createdMs) <= REPORT_MAP_TTL_MS
            }
        }.toUiStateFlow("Error al observar reportes de tu zona")

    val barrioMembersCountState: StateFlow<UiState<Long>> =
        combine(
            activeBarrioIdFlow.flatMapLatest { barrioId ->
                if (barrioId == null) flowOf(emptyList()) else repository.observeBarrioMembers(barrioId)
            },
            activeBarrioIdFlow,
            _tickerNowMs
        ) { members, activeBarrioId, nowMs ->
            val liveIds = members.filter { it.isCurrentlyLive(nowMs) }.map { it.userId }.toMutableSet()
            if (BuildConfig.DEBUG && members.size > liveIds.size) {
                Log.d(TAG, "barrio_members($activeBarrioId): total=${members.size}, live=${liveIds.size}, filtrados=${members.size - liveIds.size}")
            }
            if (!activeBarrioId.isNullOrBlank()) {
                liveIds.add(currentUserId)
            }
            liveIds.size.toLong()
        }.toUiStateFlow("Error al contar dispositivos activos del barrio")

    val municipalityMembersCountState: StateFlow<UiState<Long>> =
        combine(
            activeMunicipalityFlow.flatMapLatest { municipality ->
                if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityMembers(municipality)
            },
            activeMunicipalityFlow,
            _tickerNowMs
        ) { members, activeMuni, nowMs ->
            val liveIds = members.filter { it.isCurrentlyLive(nowMs) }.map { it.userId }.toMutableSet()
            if (BuildConfig.DEBUG && members.size > liveIds.size) {
                Log.d(TAG, "muni_members($activeMuni): total=${members.size}, live=${liveIds.size}, filtrados=${members.size - liveIds.size}")
            }
            if (!activeMuni.isNullOrBlank()) {
                liveIds.add(currentUserId)
            }
            liveIds.size.toLong()
        }.toUiStateFlow("Error al contar dispositivos activos del municipio")

    val municipalityChatMessagesState: StateFlow<UiState<List<MunicipalityChatMessage>>> =
        activeMuniChatIdFlow.flatMapLatest { muniId ->
            if (muniId == null) flowOf(emptyList()) else repository.observeMunicipalityChatMessages(muniId)
        }.toUiStateFlow("Error al observar el chat municipal")

    val familyLinksState: StateFlow<UiState<List<FamilyLink>>> =
        repository.observeFamilyLinks(currentUserId)
            .toUiStateFlow("Error al cargar vínculos familiares")

    private val _selectedQuickChatLinkId = MutableStateFlow<String?>(null)
    val selectedQuickChatLinkId: StateFlow<String?> = _selectedQuickChatLinkId.asStateFlow()

    val quickChatMessagesState: StateFlow<UiState<List<FamilyQuickMessage>>> =
        combine(_selectedQuickChatLinkId, familyLinksState) { linkId, linksUi ->
            val link = (linksUi as? UiState.Success)?.data?.firstOrNull { it.id == linkId }
            linkId to (link?.quickChatEpoch ?: 1L).coerceAtLeast(1L)
        }.flatMapLatest { (linkId, epoch) ->
            if (linkId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeFamilyQuickMessages(linkId).map { msgs ->
                    msgs.filter { it.sessionEpoch == epoch }
                }
            }
        }.toUiStateFlow("Error al cargar chat rápido familiar")

    val recentIncomingQuickMessages: StateFlow<List<Pair<String, FamilyQuickMessage>>> =
        familyLinksState.flatMapLatest { linksUi ->
            val accepted = (linksUi as? UiState.Success)?.data?.filter { it.isAccepted }?.distinctBy { it.id }.orEmpty()
            if (accepted.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(accepted.map { link ->
                    val epoch = link.quickChatEpoch.coerceAtLeast(1L)
                    repository.observeFamilyQuickMessages(link.id).map { msgs ->
                        msgs.filter { it.userId != currentUserId && it.sessionEpoch == epoch }
                            .map { link.id to it }
                    }
                }) { arrays ->
                    arrays.flatMap { it }
                }
            }
        }.catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val relativeHabitualZonesState: StateFlow<UiState<List<RelativeHabitualZone>>> =
        familyLinksState.flatMapLatest { linksUi ->
            val accepted = (linksUi as? UiState.Success)?.data?.filter { it.isAccepted }?.distinctBy { it.id }.orEmpty()
            if (accepted.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(accepted.map { link ->
                    repository.observeRelativeHabitualZones(link.id)
                }) { arrays ->
                    arrays.flatMap { it }
                }
            }
        }.toUiStateFlow("Error al cargar zonas habituales por familiar")

    val familyLiveLocationsState: StateFlow<UiState<List<FamilyLiveLocation>>> =
        repository.observeAuthorizedFamilyLocations(currentUserId)
            .toUiStateFlow("Error al observar ubicación de familiares")

    val walkSessionsState: StateFlow<UiState<List<WalkSession>>> =
        repository.observeWalkSessions(currentUserId)
            .toUiStateFlow("Error al observar sesiones de regreso")

    val cameraInquiriesState: StateFlow<UiState<List<CameraInquiry>>> =
        repository.observeCameraInquiries(currentUserId)
            .toUiStateFlow("Error al observar consultas de cámaras")

    val isOwnerAdmin: Boolean
        get() = repository.isOwnerAdmin()

    val myPlusRequestsState: StateFlow<UiState<List<PlusRequest>>> =
        repository.observeMyPlusRequests(currentUserId)
            .toUiStateFlow("Error al observar solicitudes Plus")

    val activeGlobalSponsorsState: StateFlow<UiState<List<NeighborhoodSponsor>>> =
        repository.observeActiveGlobalSponsors()
            .toUiStateFlow("Error al cargar Comercios Amigos")

    val monetizationConfigState: StateFlow<UiState<AppMonetizationConfig?>> =
        repository.observeMonetizationConfig()
            .toUiStateFlow("Error al cargar configuración de monetización")

    val adminPlusRequestsState: StateFlow<UiState<List<PlusRequest>>> =
        (if (isOwnerAdmin) repository.observeAllPlusRequestsForAdmin() else flowOf(emptyList()))
            .toUiStateFlow("Error al cargar solicitudes Plus (Admin)")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        (if (isOwnerAdmin) repository.observeAllUsersForAdmin() else flowOf(emptyList()))
            .toUiStateFlow("Error al cargar usuarios (Admin)")

    val adminActivationCodesState: StateFlow<UiState<List<ActivationCodeEntry>>> =
        (if (isOwnerAdmin) repository.observeActivationCodesAdmin() else flowOf(emptyList()))
            .toUiStateFlow("Error al cargar códigos de activación")

    val adminAllSponsorsState: StateFlow<UiState<List<NeighborhoodSponsor>>> =
        (if (isOwnerAdmin) repository.observeAllSponsorsAdmin() else flowOf(emptyList()))
            .toUiStateFlow("Error al cargar Comercios Amigos (Admin)")

    val adminCameraInquiriesState: StateFlow<UiState<List<CameraInquiry>>> =
        (if (isOwnerAdmin) repository.observeAllCameraInquiriesForAdmin() else flowOf(emptyList()))
            .toUiStateFlow("Error al cargar consultas de cámaras (Admin)")

    private val _selectedAlertId = MutableStateFlow<String?>(null)
    val selectedAlertId: StateFlow<String?> = _selectedAlertId.asStateFlow()

    val alertMessagesState: StateFlow<UiState<List<AlertMessage>>> =
        combine(_selectedAlertId, activeBarrioIdFlow) { alertId, barrioId ->
            alertId to barrioId
        }.flatMapLatest { (alertId, barrioId) ->
            if (alertId.isNullOrBlank() || barrioId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeAlertMessages(alertId, barrioId)
        }.toUiStateFlow("Error al observar chat operativo")

    private val _selectedReportKey = MutableStateFlow<Pair<String, String>?>(null)

    val reportCommentsState: StateFlow<UiState<List<ReportComment>>> =
        _selectedReportKey.flatMapLatest { key ->
            if (key == null) flowOf(emptyList())
            else repository.observeReportComments(key.first, key.second)
        }.toUiStateFlow("Error al observar comentarios del reporte")

    val trafficLightStatus: StateFlow<TrafficLightStatus> =
        combine(alertsState, reportsState, _tickerNowMs) { alertsUi, reportsUi, nowMs ->
            val alerts = (alertsUi as? UiState.Success)?.data.orEmpty()
            val reports = (reportsUi as? UiState.Success)?.data.orEmpty()
            val hasActivePanic = alerts.any { it.isCurrentlyActive(nowMs) }
            val freshOpenReports = reports.filter { it.isFreshForMap(nowMs) }
            val hasRecentTheftOrHazard = freshOpenReports.any {
                it.category == ReportCategory.THEFT.name || it.category == ReportCategory.HAZARD.name
            }
            when {
                hasActivePanic || freshOpenReports.size >= 3 -> TrafficLightStatus.RED
                freshOpenReports.isNotEmpty() || hasRecentTheftOrHazard -> TrafficLightStatus.ORANGE
                else -> TrafficLightStatus.GREEN
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TrafficLightStatus.GREEN)

    private val _municipalBulletins = MutableStateFlow<List<MunicipalBulletinItem>>(emptyList())
    val municipalBulletins: StateFlow<List<MunicipalBulletinItem>> = _municipalBulletins.asStateFlow()

    private val _municipalWeather = MutableStateFlow<MunicipalWeatherInfo?>(null)
    val municipalWeather: StateFlow<MunicipalWeatherInfo?> = _municipalWeather.asStateFlow()

    private val _isLoadingBulletins = MutableStateFlow(false)
    val isLoadingBulletins: StateFlow<Boolean> = _isLoadingBulletins.asStateFlow()

    private val _simulacroAlert = MutableStateFlow<PanicAlert?>(null)
    val simulacroAlert: StateFlow<PanicAlert?> = _simulacroAlert.asStateFlow()

    private val _simulacroMessages = MutableStateFlow<List<AlertMessage>>(emptyList())
    val simulacroMessages: StateFlow<List<AlertMessage>> = _simulacroMessages.asStateFlow()

    private val _chatCooldownSeconds = MutableStateFlow(0)
    val chatCooldownSeconds: StateFlow<Int> = _chatCooldownSeconds.asStateFlow()
    private var cooldownJob: Job? = null

    private val _walkRemainingSeconds = MutableStateFlow(0L)
    val walkRemainingSeconds: StateFlow<Long> = _walkRemainingSeconds.asStateFlow()
    private val _walkPreWarningSeconds = MutableStateFlow<Long?>(null)
    val walkPreWarningSeconds: StateFlow<Long?> = _walkPreWarningSeconds.asStateFlow()
    private var walkTickerJob: Job? = null
    private var activeWalkSignature: String? = null

    private val _batteryStatus = MutableStateFlow(-1 to false)
    private val _latestCheckIn = MutableStateFlow<Pair<String, Long>?>(null)
    private val _latestZoneEvent = MutableStateFlow<ZoneEventPayload?>(null)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isSendingFamilyRequest = MutableStateFlow(false)
    val isSendingFamilyRequest: StateFlow<Boolean> = _isSendingFamilyRequest.asStateFlow()

    private var activeBusyCount = 0

    private inline fun launchBusy(crossinline block: suspend () -> Unit) {
        viewModelScope.launch {
            activeBusyCount += 1
            _isBusy.value = true
            try {
                block()
            } finally {
                activeBusyCount = (activeBusyCount - 1).coerceAtLeast(0)
                _isBusy.value = activeBusyCount > 0
            }
        }
    }

    private var syncedProfileSignature: String? = null
    private var syncedActiveZoneSignature: String? = null
    private var lastLoadedBulletinKey: String? = null
    private val syncedLinkPhones = mutableSetOf<String>()

    private val autoDeletedReportIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _tickerNowMs.value = System.currentTimeMillis()
            }
        }
        // Latido único de presencia activa (~165s, dentro de PRESENCE_TTL_MS de 6 min).
        // El envío inicial corre de inmediato; luego solo late en primer plano si el servicio 24/7 no está activo.
        viewModelScope.launch {
            delay(2_500L)
            var isFirstBeat = true
            while (true) {
                val shouldSendBeat = isFirstBeat || !com.example.service.RedActivaAlertMonitorService.isServiceRunning
                if (shouldSendBeat) {
                    val profile = (profileState.value as? UiState.Success)?.data
                    val zone = activeZoneState.value
                    if (profile != null) {
                        val targetBarrioId = zone?.barrioId ?: profile.barrioId
                        val targetMuni = zone?.municipality ?: profile.municipality
                        if (targetBarrioId.isNotBlank() && targetMuni.isNotBlank()) {
                            repository.sendPresenceHeartbeat(targetBarrioId, targetMuni, isOnline = true)
                                .onFailure { err ->
                                    Log.e(TAG, "Fallo heartbeat foreground barrio_members ($targetBarrioId / $targetMuni): ${err.message}", err)
                                }
                            isFirstBeat = false
                        }
                    }
                }
                delay(165_000L)
            }
        }
        // Auto-eliminación de reportes propios vencidos (>= 24 hs)
        viewModelScope.launch {
            combine(rawBarrioReportsFlow, rawMunicipalityReportsFlow, _tickerNowMs) { a, b, nowMs ->
                (a + b).distinctBy { it.id } to nowMs
            }.catch { /* Ignorado si no hay red */ }
                .collect { (allReports, nowMs) ->
                    allReports.forEach { rep ->
                        val createdMs = rep.createdAt?.toDate()?.time
                        if (rep.userId == currentUserId &&
                            createdMs != null &&
                            (nowMs - createdMs) > REPORT_MAP_TTL_MS &&
                            autoDeletedReportIds.add(rep.id)
                        ) {
                            repository.deleteReport(rep.id)
                        }
                    }
                }
        }
        viewModelScope.launch {
            profileState.collect { ui ->
                val profile = (ui as? UiState.Success)?.data
                if (profile != null && profile.barrioId.isNotBlank()) {
                    val sig = "${profile.userId}|${profile.fullName}|${profile.inviteCode}|${profile.phone}"
                    if (syncedProfileSignature != sig) {
                        val res = repository.syncFamilyCode(profile)
                        if (res.isSuccess) {
                            syncedProfileSignature = sig
                        } else {
                            Log.e(TAG, "No se pudo sincronizar family_codes/${profile.inviteCode}: ${res.exceptionOrNull()?.message}", res.exceptionOrNull())
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(profileState, familyLinksState) { pUi, linksUi ->
                (pUi as? UiState.Success)?.data to (linksUi as? UiState.Success)?.data.orEmpty()
            }.collect { (profile, links) ->
                if (profile == null || profile.phone.isBlank()) return@collect
                links.filter { it.isAccepted }.forEach { link ->
                    val myStoredPhone = if (link.requesterUid == profile.userId) link.requesterPhone else link.targetPhone
                    val sig = "${link.id}|${profile.phone}"
                    if (myStoredPhone != profile.phone && syncedLinkPhones.add(sig)) {
                        repository.syncOwnPhoneInFamilyLink(link, profile.phone)
                    }
                }
            }
        }
        // Sincronizar presencia vecinal del usuario con la zona GPS/barrio activa para conteo en tiempo real
        viewModelScope.launch {
            combine(profileState, activeZoneState) { pUi, zone ->
                (pUi as? UiState.Success)?.data to zone
            }.collect { (profile, zone) ->
                if (profile == null) return@collect
                val targetBarrioId = zone?.barrioId ?: profile.barrioId
                val targetBarrioName = zone?.barrioName ?: profile.barrioName
                val targetMuni = zone?.municipality ?: profile.municipality
                val targetLat = zone?.centerLat ?: profile.latitude
                val targetLng = zone?.centerLng ?: profile.longitude
                val sig = "$currentUserId|$targetBarrioId|$targetMuni"
                if (targetBarrioId.isNotBlank() && syncedActiveZoneSignature != sig) {
                    val res = repository.syncBarrioMembershipForZone(
                        barrioId = targetBarrioId,
                        barrioName = targetBarrioName,
                        municipality = targetMuni,
                        centerLat = targetLat,
                        centerLng = targetLng
                    )
                    if (res.isSuccess) {
                        syncedActiveZoneSignature = sig
                    } else {
                        Log.e(TAG, "No se pudo sincronizar barrio_members ($targetBarrioId / $targetMuni): ${res.exceptionOrNull()?.message}", res.exceptionOrNull())
                    }
                }
            }
        }
        viewModelScope.launch {
            activeZoneState.collect { zone ->
                if (zone != null && zone.municipality.isNotBlank()) {
                    val key = "${zone.municipality}|${zone.barrioName}"
                    if (lastLoadedBulletinKey != key) {
                        lastLoadedBulletinKey = key
                        refreshMunicipalBulletins(zone.municipality, zone.centerLat, zone.centerLng, zone.barrioName)
                    }
                }
            }
        }
        viewModelScope.launch {
            walkSessionsState.collect { ui ->
                val active = (ui as? UiState.Success)?.data?.firstOrNull { it.status == "ACTIVE" }
                if (active != null) {
                    val createdMs = active.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    val ageMs = (System.currentTimeMillis() - createdMs).coerceAtLeast(0L)
                    if (ageMs > (active.durationMinutes + 30L) * 60_000L) {
                        // Cerrar silenciosamente sesiones residuales antiguas de beta sin disparar OVERDUE
                        repository.updateWalkSessionStatus(active.id, "ARRIVED")
                    } else {
                        val sig = "${active.id}|${active.durationMinutes}"
                        if (sig != activeWalkSignature) {
                            activeWalkSignature = sig
                            _walkPreWarningSeconds.value = null
                            startLocalWalkTicker(active)
                        }
                    }
                } else {
                    activeWalkSignature = null
                    walkTickerJob?.cancel()
                    _walkRemainingSeconds.value = 0L
                    _walkPreWarningSeconds.value = null
                }
            }
        }
        // Publicar estado familiar (batería, check-in, zonas seguras y GPS vivo solo cuando corresponde)
        viewModelScope.launch {
            val baseFlow = combine(profileState, familyLinksState, walkSessionsState) { pUi, linksUi, walksUi ->
                Triple(
                    (pUi as? UiState.Success)?.data,
                    (linksUi as? UiState.Success)?.data.orEmpty(),
                    (walksUi as? UiState.Success)?.data.orEmpty()
                )
            }
            val liveSignalsFlow = combine(_liveGpsFix, _batteryStatus, _latestCheckIn, _latestZoneEvent) { fix, bat, ci, zoneEv ->
                Quad(fix, bat, ci, zoneEv)
            }
            combine(baseFlow, liveSignalsFlow) { base, signals ->
                base to signals
            }.collect { (base, signals) ->
                val (profile, links, walks) = base
                val (fix, battery, checkIn, zoneEvent) = signals
                if (profile == null) return@collect
                val acceptedLinks = links.filter { it.isAccepted }
                if (acceptedLinks.isEmpty()) return@collect

                val now = System.currentTimeMillis()
                val rawActiveWalk = walks.firstOrNull { it.status == "ACTIVE" }
                val activeWalk = rawActiveWalk?.takeIf {
                    val cMs = it.createdAt?.toDate()?.time ?: now
                    (now - cMs) <= (it.durationMinutes + 30L) * 60_000L
                }
                val latestWalk = walks.firstOrNull()

                val latestExpectedEndMs = latestWalk?.let { w ->
                    when (w.status) {
                        "ARRIVED" -> w.updatedAt?.toDate()?.time ?: 0L
                        "OVERDUE" -> {
                            val createdMs = w.createdAt?.toDate()?.time ?: 0L
                            if (createdMs > 0L) createdMs + w.durationMinutes * 60_000L
                            else (w.updatedAt?.toDate()?.time ?: 0L)
                        }
                        else -> 0L
                    }
                } ?: 0L

                val (status, sessionIdForEvent, eventAtMs) = when {
                    activeWalk != null -> Triple("ACTIVE", activeWalk.id, activeWalk.createdAt?.toDate()?.time ?: now)
                    latestWalk?.status == "ARRIVED" &&
                        latestWalk.id !in suppressedArrivalBroadcastIds &&
                        latestWalk.targetRelativeUid.isBlank() &&
                        latestExpectedEndMs > 0L &&
                        (now - latestExpectedEndMs) in 0L..(15L * 60L * 1000L) ->
                        Triple("ARRIVED", latestWalk.id, latestExpectedEndMs)
                    latestWalk?.status == "OVERDUE" && latestExpectedEndMs > 0L && (now - latestExpectedEndMs) in 0L..(15L * 60L * 1000L) ->
                        Triple("OVERDUE", latestWalk.id, latestExpectedEndMs)
                    else -> Triple("IDLE", "", 0L)
                }

                val isTargetedSharing = acceptedLinks.any { it.isSharingLiveBy(profile.userId) }
                val isSharingWalkCoords = activeWalk?.liveLocationActive == true
                val exposeCoordinates = isTargetedSharing || isSharingWalkCoords

                // Todos los familiares aceptados pueden ver batería, "Estoy bien" y eventos de zonas;
                // las coordenadas exactas solo se envían cuando compartió GPS o Regreso Seguro.
                val viewers = acceptedLinks.map { it.relativeUid(profile.userId) }

                val lat = if (exposeCoordinates) {
                    fix?.latitude ?: activeWalk?.currentLat?.takeIf { it != 0.0 } ?: profile.latitude
                } else 0.0
                val lng = if (exposeCoordinates) {
                    fix?.longitude ?: activeWalk?.currentLng?.takeIf { it != 0.0 } ?: profile.longitude
                } else 0.0
                val label = if (exposeCoordinates) {
                    fix?.addressLabel
                        ?: activeWalk?.currentLocationLabel?.takeIf { it.isNotBlank() }
                        ?: "${profile.barrioName}, ${profile.municipality}"
                } else ""

                val isMeetupActive = activeWalk?.isEnCamino == true && activeWalk.targetRelativeUid.isNotBlank()
                repository.publishFamilyLiveLocation(
                    profile = profile,
                    authorizedViewerUids = viewers,
                    latitude = lat,
                    longitude = lng,
                    locationLabel = label,
                    transportLabel = activeWalk?.transportLabel ?: if (status != "IDLE") latestWalk?.transportLabel.orEmpty() else "",
                    destinationLabel = activeWalk?.destinationLabel ?: if (status != "IDLE") latestWalk?.destinationLabel.orEmpty() else profile.barrioName,
                    walkStatus = status,
                    walkSessionId = sessionIdForEvent,
                    walkEventAtMs = eventAtMs,
                    batteryLevel = battery.first,
                    batteryCharging = battery.second,
                    checkInText = checkIn?.first.orEmpty(),
                    checkInAtMs = checkIn?.second ?: 0L,
                    zoneEventText = zoneEvent?.text.orEmpty(),
                    zoneEventAtMs = zoneEvent?.atMs ?: 0L,
                    zoneEventId = zoneEvent?.eventId.orEmpty(),
                    zoneEventNotifyUid = zoneEvent?.notifyUid.orEmpty(),
                    liveLocationActive = exposeCoordinates,
                    meetupMode = isMeetupActive,
                    meetupTargetUid = if (isMeetupActive) activeWalk?.targetRelativeUid.orEmpty() else "",
                    meetupTargetLat = if (isMeetupActive) activeWalk?.targetLat ?: 0.0 else 0.0,
                    meetupTargetLng = if (isMeetupActive) activeWalk?.targetLng ?: 0.0 else 0.0
                )
            }
        }
    }

    private data class ZoneEventPayload(
        val text: String,
        val atMs: Long,
        val eventId: String,
        val notifyUid: String = ""
    )

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    suspend fun markOfflineBeforeSignOut(zone: ActiveZoneInfo?) {
        val profile = (profileState.value as? UiState.Success)?.data
        val barrioId = zone?.barrioId ?: profile?.barrioId ?: ""
        val municipality = zone?.municipality ?: profile?.municipality ?: ""
        if (barrioId.isNotBlank() && municipality.isNotBlank()) {
            repository.sendPresenceHeartbeat(barrioId, municipality, isOnline = false)
        }
    }

    fun refreshPresenceNow() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val zone = activeZoneState.value
        val targetBarrioId = zone?.barrioId ?: profile.barrioId
        val targetMuni = zone?.municipality ?: profile.municipality
        if (targetBarrioId.isNotBlank() && targetMuni.isNotBlank()) {
            viewModelScope.launch {
                _tickerNowMs.value = System.currentTimeMillis()
                repository.sendPresenceHeartbeat(targetBarrioId, targetMuni, isOnline = true)
            }
        }
    }

    fun updateLiveGpsFix(fix: GpsFixResult) {
        _liveGpsFix.value = fix
    }

    fun setFollowCurrentGps(enabled: Boolean) {
        _followCurrentGps.value = enabled
    }

    fun refreshMunicipalBulletins(
        municipalityOverride: String? = null,
        latOverride: Double? = null,
        lngOverride: Double? = null,
        localityOverride: String? = null
    ) {
        val zone = activeZoneState.value
        val targetMuni = municipalityOverride ?: zone?.municipality ?: return
        val lat = latOverride ?: zone?.centerLat ?: -34.6037
        val lng = lngOverride ?: zone?.centerLng ?: -58.3816
        val locationLabel = localityOverride ?: zone?.barrioName ?: targetMuni
        viewModelScope.launch {
            _isLoadingBulletins.value = true
            val weather = MunicipalBulletinFetcher.fetchWeatherForCoordinates(lat, lng, "$locationLabel, $targetMuni")
            _municipalWeather.value = weather
            val list = MunicipalBulletinFetcher.fetchBulletinsForMunicipality(targetMuni, weather)
            _municipalBulletins.value = list
            _isLoadingBulletins.value = false
        }
    }

    fun updateBatteryStatus(level: Int, charging: Boolean) {
        _batteryStatus.value = level to charging
    }

    fun sendSafeCheckIn(zoneLabel: String, targetName: String? = null) {
        val now = System.currentTimeMillis()
        val cleanZone = zoneLabel.trim().take(70)
        val msg = if (cleanZone.isNotBlank()) "Estoy bien · En $cleanZone" else "Estoy bien"
        _latestCheckIn.value = msg to now
        _actionMessage.value = if (!targetName.isNullOrBlank()) {
            "✔ Check-in 'Estoy bien' enviado a $targetName."
        } else {
            "✔ Aviso 'Estoy bien' enviado a todos tus familiares."
        }
    }

    fun sendWeatherAlertToFamily(
        profile: UserProfile,
        links: List<FamilyLink>,
        message: String = "Ojo la lluvia, ¿estás bajo techo?"
    ) {
        val accepted = links.filter { it.isAccepted }
        if (accepted.isEmpty()) {
            _actionMessage.value = "Vinculá al menos un familiar en la pestaña Familia para enviar este aviso."
            return
        }
        val cleanMsg = message.trim().take(120).ifBlank { "Ojo la lluvia, ¿estás bajo techo?" }
        val now = System.currentTimeMillis()
        _latestCheckIn.value = cleanMsg to now
        viewModelScope.launch {
            var sentCount = 0
            accepted.forEach { link ->
                repository.sendFamilyQuickMessage(link, profile, cleanMsg, isArrivedSafe = false)
                    .onSuccess { sentCount += 1 }
            }
            _actionMessage.value = if (sentCount > 0) {
                "☔ Aviso enviado a $sentCount familiar(es): \"$cleanMsg\""
            } else {
                "No se pudo enviar el aviso de lluvia."
            }
        }
    }

    fun publishHabitualZoneEvent(eventText: String) {
        val now = System.currentTimeMillis()
        val eventId = "zn_${now}_${eventText.hashCode()}"
        _latestZoneEvent.value = ZoneEventPayload(eventText.take(120), now, eventId, notifyUid = "")
    }

    fun publishRelativeZoneEvent(zone: RelativeHabitualZone, isArrival: Boolean) {
        val now = System.currentTimeMillis()
        val eventId = "rzn_${zone.zoneId}_${if (isArrival) "in" else "out"}_$now"
        val verb = if (isArrival) "Llegó a" else "Salió de"
        val text = "$verb '${zone.name}' (${zone.radiusMeters.toInt()} m)"
        _latestZoneEvent.value = ZoneEventPayload(
            text = text.take(120),
            atMs = now,
            eventId = eventId,
            notifyUid = zone.createdByUid
        )
    }

    fun publishRelativeZoneExitEvent(zone: RelativeHabitualZone) {
        publishRelativeZoneEvent(zone, isArrival = false)
    }

    fun saveRelativeHabitualZone(
        link: FamilyLink,
        profile: UserProfile,
        targetUid: String,
        targetName: String,
        name: String,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
        onSaved: () -> Unit = {}
    ) {
        launchBusy {
            val res = repository.saveRelativeHabitualZone(
                link = link,
                profile = profile,
                targetUid = targetUid,
                targetName = targetName,
                name = name,
                addressLabel = addressLabel,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters
            )
            res.onSuccess {
                _actionMessage.value = "Zona '${name.trim()}' guardada para $targetName."
                onSaved()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo guardar la zona habitual"
            }
        }
    }

    fun toggleRelativeHabitualZone(linkId: String, zoneId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRelativeHabitualZone(linkId, zoneId, enabled)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar la zona" }
        }
    }

    fun deleteRelativeHabitualZone(linkId: String, zoneId: String) {
        viewModelScope.launch {
            repository.deleteRelativeHabitualZone(linkId, zoneId)
                .onSuccess { _actionMessage.value = "Zona habitual eliminada." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar la zona" }
        }
    }

    private fun startLocalWalkTicker(session: WalkSession) {
        walkTickerJob?.cancel()
        walkTickerJob = viewModelScope.launch {
            val totalSecs = session.durationMinutes * 60L
            val warnThresholdSecs = if (session.durationMinutes <= 5L) 60L else 120L
            val createdMs = session.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            while (true) {
                val elapsedSecs = ((System.currentTimeMillis() - createdMs) / 1000L).coerceAtLeast(0L)
                if (elapsedSecs > totalSecs + 30L * 60L) {
                    repository.updateWalkSessionStatus(session.id, "ARRIVED")
                    _walkRemainingSeconds.value = 0L
                    _walkPreWarningSeconds.value = null
                    break
                }
                val remaining = (totalSecs - elapsedSecs).coerceAtLeast(0L)
                _walkRemainingSeconds.value = remaining
                if (remaining in 1L..warnThresholdSecs) {
                    _walkPreWarningSeconds.value = remaining
                } else if (_walkPreWarningSeconds.value != null && remaining > warnThresholdSecs) {
                    _walkPreWarningSeconds.value = null
                }
                if (remaining <= 0L) {
                    _walkPreWarningSeconds.value = null
                    repository.updateWalkSessionStatus(session.id, "OVERDUE")
                    _actionMessage.value = "Tiempo cumplido de 'Volviendo a Casa'. Se avisó a tus familiares en la app."
                    break
                }
                delay(1000L)
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun selectAlert(alertId: String?) {
        _selectedAlertId.value = alertId
    }

    fun registerProfile(
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        invitedByCode: String,
        trustedContactName: String,
        trustedContactPhone: String,
        medicalConditions: String = "",
        medications: String = "",
        medicalNotes: String = ""
    ) {
        launchBusy {
            val result = repository.registerNeighborProfile(
                fullName = fullName,
                phone = phone,
                municipality = municipality,
                barrioId = barrioId,
                barrioName = barrioName,
                address = address,
                latitude = latitude,
                longitude = longitude,
                invitedByCode = invitedByCode,
                trustedContactName = trustedContactName,
                trustedContactPhone = trustedContactPhone,
                medicalConditions = medicalConditions,
                medications = medications,
                medicalNotes = medicalNotes
            )
            result.onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo guardar el registro" }
                .onSuccess { _actionMessage.value = "¡Bienvenido a Red Activa en $barrioName!" }
        }
    }

    fun triggerPanicAlert(
        profile: UserProfile,
        emergencyType: EmergencyType,
        silentMode: Boolean,
        latitude: Double,
        longitude: Double,
        targetBarrioId: String = profile.barrioId,
        targetBarrioName: String = profile.barrioName,
        targetMunicipality: String = profile.municipality,
        locationAddress: String = profile.address
    ) {
        launchBusy {
            val result = repository.triggerPanicAlert(
                profile = profile,
                emergencyType = emergencyType,
                silentMode = silentMode,
                latitude = latitude,
                longitude = longitude,
                targetBarrioId = targetBarrioId,
                targetBarrioName = targetBarrioName,
                targetMunicipality = targetMunicipality,
                locationAddress = locationAddress
            )
            result.onSuccess { alertId ->
                _selectedAlertId.value = alertId
                _actionMessage.value = "Alerta enviada a vecinos de $targetBarrioName ($targetMunicipality)."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo emitir la alerta"
            }
        }
    }

    fun markCalled911(alertId: String, callerName: String) {
        if (alertId.startsWith("simulacro_")) {
            val current = _simulacroAlert.value ?: return
            _simulacroAlert.value = current.copy(
                callerUid = currentUserId,
                callerName = callerName,
                responderCount = current.responderCount + 1
            )
            return
        }
        viewModelScope.launch {
            repository.markCalled911(alertId, callerName)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo registrar el llamado" }
        }
    }

    fun resolveAlert(alertId: String) {
        if (alertId.startsWith("simulacro_")) {
            stopSimulacro()
            return
        }
        viewModelScope.launch {
            repository.resolveAlert(alertId)
                .onSuccess {
                    if (_selectedAlertId.value == alertId) _selectedAlertId.value = null
                    _actionMessage.value = "Alerta marcada como resuelta."
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo cerrar la alerta" }
        }
    }

    fun deleteAlert(alertId: String) {
        if (alertId.startsWith("simulacro_")) {
            stopSimulacro()
            return
        }
        launchBusy {
            val res = repository.deleteAlert(alertId)
            res.onSuccess {
                if (_selectedAlertId.value == alertId) _selectedAlertId.value = null
                _actionMessage.value = "Alerta eliminada."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar la alerta"
            }
        }
    }

    fun sendMunicipalityChatMessage(
        profile: UserProfile,
        activeMunicipality: String,
        activeBarrioName: String,
        text: String
    ) {
        viewModelScope.launch {
            repository.sendMunicipalityChatMessage(profile, activeMunicipality, activeBarrioName, text)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo enviar el mensaje" }
        }
    }

    fun deleteMunicipalityChatMessage(muniId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMunicipalityChatMessage(muniId, messageId)
                .onSuccess { _actionMessage.value = "Mensaje eliminado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar el mensaje" }
        }
    }

    fun requestFamilyLink(profile: UserProfile, targetCode: String, relationLabel: String) {
        val links = (familyLinksState.value as? UiState.Success)?.data.orEmpty()
        if (_isSendingFamilyRequest.value) return
        viewModelScope.launch {
            _isSendingFamilyRequest.value = true
            try {
                val res = withTimeout(15_000L) {
                    repository.requestFamilyLinkByCode(
                        profile = profile,
                        rawCode = targetCode,
                        relationLabel = relationLabel,
                        currentLinkedCount = links.size
                    )
                }
                res.onSuccess { msg -> _actionMessage.value = msg }
                    .onFailure {
                        Log.e(TAG, "Error requestFamilyLink('$targetCode'): ${it.message}", it)
                        _actionMessage.value = it.localizedMessage ?: "No se pudo vincular al familiar"
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timeout al enviar solicitud familiar para código '$targetCode'", e)
                _actionMessage.value = "Sin respuesta del servidor. Verificá tu conexión e intentá de nuevo."
            } finally {
                _isSendingFamilyRequest.value = false
            }
        }
    }

    fun acceptFamilyLink(linkId: String, myPhone: String = "") {
        viewModelScope.launch {
            repository.acceptFamilyLink(linkId, myPhone)
                .onSuccess { _actionMessage.value = "Familiar vinculado. Ya pueden verse en tiempo real." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo aceptar la solicitud" }
        }
    }

    fun removeFamilyLink(linkId: String) {
        val relativeUid = (familyLinksState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == linkId }
            ?.relativeUid(currentUserId)
        viewModelScope.launch {
            repository.removeFamilyLink(linkId, relativeUid)
                .onSuccess {
                    if (_selectedQuickChatLinkId.value == linkId) _selectedQuickChatLinkId.value = null
                    _actionMessage.value = "Vínculo familiar eliminado de tu agenda."
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo desvincular" }
        }
    }

    fun updateFamilyLinkRelation(linkId: String, relationLabel: String) {
        viewModelScope.launch {
            repository.updateFamilyLinkRelation(linkId, relationLabel)
                .onSuccess { _actionMessage.value = "Vínculo actualizado a '${relationLabel.trim().take(30)}'." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el vínculo" }
        }
    }

    fun stopFamilyLiveConnection(link: FamilyLink) {
        val relName = link.relativeName(currentUserId)
        viewModelScope.launch {
            repository.stopFamilyLiveConnection(link)
                .onSuccess { _actionMessage.value = "Se cortó la ubicación en vivo con $relName. Podés volver a activarla cuando quieras." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo cortar la conexión en vivo" }
        }
    }

    fun selectQuickChatLink(linkId: String?) {
        _selectedQuickChatLinkId.value = linkId
    }

    fun toggleShareLiveLocation(link: FamilyLink) {
        val currentlySharing = link.isSharingLiveBy(currentUserId)
        val relName = link.relativeName(currentUserId)
        val myName = (profileState.value as? UiState.Success)?.data?.fullName.orEmpty()
        viewModelScope.launch {
            repository.setFamilyLiveLocationSharing(link.id, !currentlySharing, myName)
                .onSuccess {
                    _actionMessage.value = if (!currentlySharing) {
                        "Compartiendo tu geolocalización en tiempo real con $relName."
                    } else {
                        "Dejaste de compartir tu geolocalización en tiempo real con $relName."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar la geolocalización" }
        }
    }

    fun requestFamilyLiveLocation(link: FamilyLink, requesterName: String) {
        val relName = link.relativeName(currentUserId)
        viewModelScope.launch {
            repository.requestFamilyLiveLocation(link.id, requesterName)
                .onSuccess {
                    _actionMessage.value = "Solicitud enviada a $relName para ver su ubicación en tiempo real."
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo solicitar la ubicación" }
        }
    }

    fun respondFamilyLiveLocationRequest(link: FamilyLink, accept: Boolean) {
        val relName = link.relativeName(currentUserId)
        val myName = (profileState.value as? UiState.Success)?.data?.fullName.orEmpty()
        viewModelScope.launch {
            repository.respondFamilyLiveLocationRequest(link.id, accept, myName)
                .onSuccess {
                    _actionMessage.value = if (accept) {
                        "Aceptaste compartir tu geolocalización en tiempo real con $relName."
                    } else {
                        "Rechazaste la solicitud de ubicación de $relName."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo responder la solicitud" }
        }
    }

    fun sendFamilyQuickMessage(
        link: FamilyLink,
        profile: UserProfile,
        text: String,
        isArrivedSafe: Boolean
    ) {
        viewModelScope.launch {
            repository.sendFamilyQuickMessage(link, profile, text, isArrivedSafe)
                .onSuccess {
                    if (isArrivedSafe) {
                        closeMatchingWalkSessions(link.relativeUid(profile.userId))
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo enviar el aviso" }
        }
    }

    fun acknowledgeArrivalOkAndCloseChat(
        link: FamilyLink,
        profile: UserProfile,
        onClosed: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.acknowledgeFamilyArrivalOkAndCloseChat(link, profile)
                .onSuccess {
                    closeMatchingWalkSessions(link.relativeUid(profile.userId))
                    if (_selectedQuickChatLinkId.value == link.id) {
                        _selectedQuickChatLinkId.value = null
                    }
                    onClosed()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo cerrar el chat rápido" }
        }
    }

    private suspend fun closeMatchingWalkSessions(relativeUid: String) {
        val sessions = (walkSessionsState.value as? UiState.Success)?.data.orEmpty()
        sessions.filter {
            (it.status == "ACTIVE" || it.status == "OVERDUE") &&
                (it.targetRelativeUid.isBlank() || it.targetRelativeUid == relativeUid)
        }.forEach { session ->
            repository.updateWalkSessionStatus(session.id, "ARRIVED")
        }
    }

    fun sendOperationalMessage(
        alertId: String,
        barrioId: String,
        authorName: String,
        text: String,
        quickAction: Boolean
    ) {
        if (!quickAction && _chatCooldownSeconds.value > 0) {
            _actionMessage.value = "Esperá ${_chatCooldownSeconds.value}s antes de enviar otro mensaje."
            return
        }
        if (alertId.startsWith("simulacro_")) {
            val msg = AlertMessage(
                id = "sim_msg_${System.currentTimeMillis()}",
                userId = currentUserId,
                authorName = authorName,
                text = text.trim().take(120),
                quickAction = quickAction,
                barrioId = barrioId
            )
            _simulacroMessages.value = _simulacroMessages.value + msg
            if (!quickAction) startChatCooldown()
            return
        }
        viewModelScope.launch {
            repository.sendAlertMessage(alertId, barrioId, authorName, text, quickAction)
                .onSuccess {
                    if (!quickAction) startChatCooldown()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo enviar el mensaje" }
        }
    }

    private fun startChatCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (sec in CHAT_COOLDOWN_SECONDS downTo 1) {
                _chatCooldownSeconds.value = sec
                delay(1000L)
            }
            _chatCooldownSeconds.value = 0
        }
    }

    fun submitReport(
        profile: UserProfile,
        category: ReportCategory,
        locationLabel: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoData: String?,
        targetBarrioId: String = profile.barrioId,
        targetBarrioName: String = profile.barrioName,
        targetMunicipality: String = profile.municipality
    ) {
        launchBusy {
            val result = repository.submitReport(
                profile = profile,
                category = category,
                locationLabel = locationLabel,
                description = description,
                latitude = latitude,
                longitude = longitude,
                photoData = photoData,
                targetBarrioId = targetBarrioId,
                targetBarrioName = targetBarrioName,
                targetMunicipality = targetMunicipality
            )
            result.onSuccess { _actionMessage.value = "Reporte publicado en $targetBarrioName." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo publicar el reporte" }
        }
    }

    fun confirmReport(reportId: String) {
        viewModelScope.launch {
            repository.confirmReport(reportId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Error al confirmar" }
        }
    }

    fun resolveReport(reportId: String) {
        viewModelScope.launch {
            repository.resolveReport(reportId)
                .onSuccess { _actionMessage.value = "Reporte marcado como solucionado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo cerrar el reporte" }
        }
    }

    fun deleteReport(reportId: String) {
        launchBusy {
            val res = repository.deleteReport(reportId)
            res.onSuccess {
                if (_selectedReportKey.value?.first == reportId) {
                    _selectedReportKey.value = null
                }
                _actionMessage.value = "Reporte eliminado."
            }.onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar el reporte" }
        }
    }

    fun selectReportForComments(report: IncidentReport?) {
        _selectedReportKey.value = report?.let { it.id to it.barrioId }
    }

    fun submitReportComment(
        profile: UserProfile,
        report: IncidentReport,
        text: String,
        photoData: String?
    ) {
        launchBusy {
            val res = repository.submitReportComment(profile, report, text, photoData)
            res.onSuccess { _actionMessage.value = "Comentario publicado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo publicar el comentario" }
        }
    }

    fun deleteReportComment(reportId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteReportComment(reportId, commentId)
                .onSuccess { _actionMessage.value = "Comentario eliminado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar el comentario" }
        }
    }

    fun startWalkSession(
        destinationLabel: String,
        durationMinutes: Long,
        notifyTargetName: String,
        transportType: String = "CAMINANDO",
        transportLine: String = "",
        currentLocationLabel: String = "",
        currentLat: Double? = null,
        currentLng: Double? = null,
        liveLocationActive: Boolean = true,
        targetRelativeUid: String = "",
        sessionMode: String = "REGRESO",
        targetLat: Double? = null,
        targetLng: Double? = null
    ) {
        viewModelScope.launch {
            repository.startWalkSession(
                destinationLabel = destinationLabel,
                durationMinutes = durationMinutes,
                notifyTargetName = notifyTargetName,
                transportType = transportType,
                transportLine = transportLine,
                currentLocationLabel = currentLocationLabel,
                currentLat = currentLat,
                currentLng = currentLng,
                liveLocationActive = liveLocationActive,
                targetRelativeUid = targetRelativeUid,
                sessionMode = sessionMode,
                targetLat = targetLat,
                targetLng = targetLng
            )
                .onSuccess {
                    _actionMessage.value = if (sessionMode == "EN_CAMINO") {
                        "Voy en camino hacia $notifyTargetName ($durationMinutes min)."
                    } else {
                        "Regreso Seguro iniciado para $notifyTargetName ($durationMinutes min)."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo iniciar el seguimiento" }
        }
    }

    fun startMeetupEnCamino(
        profile: UserProfile,
        link: FamilyLink,
        durationMinutes: Long,
        originLat: Double?,
        originLng: Double?,
        originLabel: String,
        targetLat: Double?,
        targetLng: Double?
    ) {
        val targetUid = link.relativeUid(profile.userId)
        val targetName = link.relativeName(profile.userId)
        val destText = "Encuentro con $targetName"
        viewModelScope.launch {
            // Activa geolocalización en vivo en el vínculo para que ambos puedan verse en ruta
            if (!link.isSharingLiveBy(profile.userId)) {
                repository.setFamilyLiveLocationSharing(link.id, isSharing = true, sharerName = profile.fullName)
            }
            repository.startWalkSession(
                destinationLabel = destText,
                durationMinutes = durationMinutes,
                notifyTargetName = targetName,
                transportType = "CAMINANDO",
                transportLine = "",
                currentLocationLabel = originLabel,
                currentLat = originLat ?: profile.latitude,
                currentLng = originLng ?: profile.longitude,
                liveLocationActive = true,
                targetRelativeUid = targetUid,
                sessionMode = "EN_CAMINO",
                targetLat = targetLat,
                targetLng = targetLng
            ).onSuccess {
                repository.sendFamilyQuickMessage(
                    link = link,
                    profile = profile,
                    text = "Voy para allá · En camino ($durationMinutes min)",
                    isArrivedSafe = false
                )
                _actionMessage.value = "Modo 'Voy en camino' activado hacia $targetName ($durationMinutes min)."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo activar 'Voy en camino'"
            }
        }
    }

    fun updateWalkLiveLocation(
        sessionId: String,
        currentLat: Double,
        currentLng: Double,
        currentLocationLabel: String,
        liveLocationActive: Boolean = true
    ) {
        viewModelScope.launch {
            repository.updateWalkLiveLocation(
                sessionId = sessionId,
                currentLat = currentLat,
                currentLng = currentLng,
                currentLocationLabel = currentLocationLabel,
                liveLocationActive = liveLocationActive
            )
        }
    }

    fun markArrivedSafe(
        sessionId: String,
        activeSession: WalkSession? = null,
        profile: UserProfile? = null,
        familyLinks: List<FamilyLink> = emptyList(),
        targetedOnly: Boolean = false
    ) {
        _walkPreWarningSeconds.value = null
        if (targetedOnly || activeSession?.targetRelativeUid?.isNotBlank() == true) {
            suppressedArrivalBroadcastIds.add(sessionId)
        }
        viewModelScope.launch {
            repository.updateWalkSessionStatus(sessionId, "ARRIVED")
                .onSuccess {
                    val targetUid = activeSession?.targetRelativeUid.orEmpty().trim()
                    val targetLink = if (profile != null && targetUid.isNotBlank()) {
                        familyLinks.firstOrNull {
                            it.isAccepted && it.relativeUid(profile.userId) == targetUid
                        }
                    } else {
                        null
                    }
                    if (profile != null && targetLink != null) {
                        val dest = activeSession?.destinationLabel?.trim().orEmpty().ifBlank { "casa" }
                        repository.sendFamilyQuickMessage(
                            link = targetLink,
                            profile = profile,
                            text = "Ya llegué bien ✔ ($dest)",
                            isArrivedSafe = true
                        )
                        val targetName = activeSession?.notifyTargetName?.trim().orEmpty()
                            .ifBlank { targetLink.relativeName(profile.userId) }
                        _actionMessage.value = "Ya llegué ✔ Enviado solo a $targetName."
                    } else if (targetedOnly) {
                        _actionMessage.value = "Viaje cerrado como llegado ✔ (sin avisar a otros familiares)."
                    } else {
                        _actionMessage.value = "¡Genial! Confirmaste a tus familiares que llegaste bien."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Error al confirmar llegada" }
        }
    }

    fun extendWalkSession(sessionId: String, currentDurationMinutes: Long, extraMinutes: Long = 10L) {
        _walkPreWarningSeconds.value = null
        viewModelScope.launch {
            repository.extendWalkSession(sessionId, currentDurationMinutes, extraMinutes)
                .onSuccess { nextMins ->
                    _actionMessage.value = "Tiempo ampliado +${extraMinutes} min ($nextMins min totales)."
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo ampliar el tiempo" }
        }
    }

    fun updateTrustedContact(name: String, phone: String) {
        viewModelScope.launch {
            repository.updateTrustedContact(name, phone)
                .onSuccess { _actionMessage.value = "Contacto de respaldo actualizado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el contacto" }
        }
    }

    fun updateMedicalInfo(conditions: String, medications: String, notes: String) {
        launchBusy {
            val res = repository.updateMedicalInfo(conditions, medications, notes)
            res.onSuccess {
                _actionMessage.value = "Ficha médica actualizada para alertas de emergencia."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo guardar la ficha médica"
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double
    ) {
        launchBusy {
            val res = repository.updateNeighborProfile(
                fullName = fullName,
                phone = phone,
                municipality = municipality,
                barrioId = barrioId,
                barrioName = barrioName,
                address = address,
                latitude = latitude,
                longitude = longitude
            )
            res.onSuccess {
                _actionMessage.value = "Perfil actualizado en $barrioName ($municipality)."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el perfil"
            }
        }
    }

    fun updateHomeLocation(latitude: Double, longitude: Double) {
        launchBusy {
            val res = repository.updateHomeLocation(latitude, longitude)
            res.onSuccess {
                _actionMessage.value = "Ubicación exacta de tu casa actualizada en el mapa."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo guardar la ubicación"
            }
        }
    }

    fun submitPlusPayment(profile: UserProfile, transferRef: String) {
        val verifyUrl = (monetizationConfigState.value as? UiState.Success)?.data?.paymentVerifyUrl.orEmpty()
        launchBusy {
            val res = repository.submitPlusRequest(profile, transferRef, verifyUrl)
            res.onSuccess { msg ->
                _actionMessage.value = msg
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo procesar el comprobante"
            }
        }
    }

    fun redeemActivationCode(code: String, onSuccess: () -> Unit = {}) {
        launchBusy {
            val res = repository.redeemActivationCode(code)
            res.onSuccess {
                _actionMessage.value = "¡Código válido! Plan Familia Plus activado al instante."
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo canjear el código"
            }
        }
    }

    fun downgradeToFreePlan() {
        viewModelScope.launch {
            repository.downgradeToFreePlan()
                .onSuccess { _actionMessage.value = "Cambiaste a ${PlanTier.FREE.label}" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo cambiar de plan" }
        }
    }

    fun submitGlobalSponsor(
        profile: UserProfile,
        businessName: String,
        categoryLabel: String,
        description: String,
        phone: String,
        mpOperationId: String,
        onSuccess: () -> Unit = {}
    ) {
        val verifyUrl = (monetizationConfigState.value as? UiState.Success)?.data?.paymentVerifyUrl.orEmpty()
        launchBusy {
            val res = repository.submitGlobalSponsor(
                profile = profile,
                businessName = businessName,
                categoryLabel = categoryLabel,
                description = description,
                phone = phone,
                mpOperationId = mpOperationId,
                paymentVerifyUrl = verifyUrl
            )
            res.onSuccess { msg ->
                _actionMessage.value = msg
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo registrar el comercio"
            }
        }
    }

    fun approvePlusRequestAdmin(request: PlusRequest) {
        launchBusy {
            val res = repository.approvePlusRequestAdmin(request)
            res.onSuccess {
                _actionMessage.value = "Plan Plus aprobado y activado para ${request.fullName}."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo aprobar la solicitud"
            }
        }
    }

    fun rejectPlusRequestAdmin(requestId: String) {
        launchBusy {
            val res = repository.rejectPlusRequestAdmin(requestId)
            res.onSuccess {
                _actionMessage.value = "Solicitud rechazada."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo rechazar"
            }
        }
    }

    private val attemptedLifecycleKeys = mutableSetOf<String>()

    fun checkAndHandlePlanLifecycle(profile: UserProfile, familyLinks: List<FamilyLink>) {
        if (profile.userId.isBlank()) return
        val nowMs = System.currentTimeMillis()
        val effective = resolveEffectivePlan(profile, nowMs)

        // 1. Auto-degradación silenciosa si el plan o prueba venció
        if (effective.isExpired && profile.planTier != PlanTier.FREE.name) {
            val expKey = "exp_${profile.userId}_${profile.planExpiresAtMs}_${profile.planTier}"
            if (attemptedLifecycleKeys.add(expKey)) {
                viewModelScope.launch {
                    repository.downgradeExpiredPlanIfNeeded(profile, nowMs)
                }
            }
            return
        }

        // 2. Prueba gratis automática de 7 días al vincular realmente un familiar con tu código RA-XXXX
        if (!profile.referralTrialUsed) {
            val realAcceptedLink = familyLinks.firstOrNull { link ->
                link.isAccepted &&
                    link.targetUid == profile.userId &&
                    link.requesterUid.isNotBlank() &&
                    link.requesterUid != profile.userId &&
                    link.id.isNotBlank()
            }
            if (realAcceptedLink != null) {
                val refKey = "ref_${profile.userId}_${realAcceptedLink.id}"
                if (attemptedLifecycleKeys.add(refKey)) {
                    viewModelScope.launch {
                        repository.claimReferralTrialIfEligible(profile, realAcceptedLink.id, nowMs)
                            .onSuccess { granted ->
                                if (granted) {
                                    _actionMessage.value = "¡Tu familiar se sumó con tu código! Se activaron tus 7 días gratis de Familia Plus."
                                }
                            }
                    }
                }
            }
        }
    }

    fun cleanupExpiredUsersAdmin(users: List<UserProfile>) {
        val nowMs = System.currentTimeMillis()
        val expiredUsers = users.filter { user ->
            user.planTier != PlanTier.FREE.name && resolveEffectivePlan(user, nowMs).isExpired
        }
        expiredUsers.forEach { user ->
            val key = "adm_exp_${user.userId}_${user.planExpiresAtMs}_${user.planTier}"
            if (attemptedLifecycleKeys.add(key)) {
                viewModelScope.launch {
                    repository.downgradeExpiredPlanIfNeeded(user, nowMs)
                }
            }
        }
    }

    fun setUserPlanAdmin(
        targetUid: String,
        targetName: String,
        tier: PlanTier,
        durationDays: Int = 0,
        source: String = PlanSource.MANUAL,
        existingExpiresAtMs: Long = 0L
    ) {
        launchBusy {
            val res = repository.setUserPlanByAdmin(
                targetUid = targetUid,
                tier = tier,
                durationDays = durationDays,
                source = source,
                existingExpiresAtMs = existingExpiresAtMs
            )
            res.onSuccess {
                _actionMessage.value = when {
                    tier == PlanTier.TRIAL -> "Prueba de $durationDays días activada para $targetName."
                    tier == PlanTier.PLUS && durationDays > 0 -> "Plan Plus ($durationDays días) actualizado para $targetName."
                    tier == PlanTier.FREE -> "$targetName pasó a Plan Vecino (Gratis)."
                    else -> "Plan de $targetName actualizado a ${tier.label}."
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el plan"
            }
        }
    }

    fun generateActivationCodeAdmin(note: String, onCreated: (String) -> Unit = {}) {
        launchBusy {
            val res = repository.createActivationCodeAdmin(note)
            res.onSuccess { code ->
                _actionMessage.value = "Código único creado: $code"
                onCreated(code)
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo generar el código"
            }
        }
    }

    fun updateSponsorStatusAdmin(sponsorId: String, active: Boolean, status: String) {
        launchBusy {
            val res = repository.updateSponsorStatusAdmin(sponsorId, active, status)
            res.onSuccess {
                _actionMessage.value = if (active) "Comercio Amigo activado en toda la red." else "Comercio actualizado ($status)."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el comercio"
            }
        }
    }

    fun createSponsorAdmin(
        businessName: String,
        categoryLabel: String,
        description: String,
        phone: String,
        municipality: String,
        onCreated: () -> Unit = {}
    ) {
        launchBusy {
            val res = repository.createSponsorAdmin(businessName, categoryLabel, description, phone, municipality)
            res.onSuccess {
                _actionMessage.value = "Comercio Amigo '$businessName' publicado globalmente."
                onCreated()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo publicar el comercio"
            }
        }
    }

    fun deleteSponsorAdmin(sponsorId: String, businessName: String) {
        launchBusy {
            val res = repository.deleteSponsorAdmin(sponsorId)
            res.onSuccess {
                _actionMessage.value = "Comercio '$businessName' eliminado definitivamente."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar el comercio"
            }
        }
    }

    fun deleteUserAdmin(targetUid: String, targetName: String, inviteCode: String = "") {
        launchBusy {
            val res = repository.deleteUserAdmin(targetUid, inviteCode)
            res.onSuccess {
                _actionMessage.value = "Usuario '$targetName' eliminado de la base de datos."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar al usuario"
            }
        }
    }

    fun saveMonetizationConfigAdmin(
        startIoAppId: String,
        mpAlias: String,
        paymentVerifyUrl: String,
        sponsorMonthlyArs: Long,
        plusMonthlyArs: Long,
        latestVersionCode: Long = 0L,
        latestVersionName: String = "",
        updateUrl: String = ""
    ) {
        launchBusy {
            val res = repository.saveMonetizationConfigAdmin(
                startIoAppId = startIoAppId,
                mpAlias = mpAlias,
                paymentVerifyUrl = paymentVerifyUrl,
                sponsorMonthlyArs = sponsorMonthlyArs,
                plusMonthlyArs = plusMonthlyArs,
                latestVersionCode = latestVersionCode,
                latestVersionName = latestVersionName,
                updateUrl = updateUrl
            )
            res.onSuccess {
                _actionMessage.value = "Configuración global y actualizaciones guardadas."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo guardar la configuración"
            }
        }
    }

    fun updateCameraInquiryStatusAdmin(inquiryId: String, status: String) {
        launchBusy {
            val res = repository.updateCameraInquiryStatusAdmin(inquiryId, status)
            res.onSuccess {
                _actionMessage.value = if (status == "ANSWERED") {
                    "Consulta marcada como respondida."
                } else {
                    "Consulta reabierta como pendiente."
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar la consulta"
            }
        }
    }

    fun deleteCameraInquiryAdmin(inquiryId: String) {
        launchBusy {
            val res = repository.deleteCameraInquiryAdmin(inquiryId)
            res.onSuccess {
                _actionMessage.value = "Consulta eliminada."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar la consulta"
            }
        }
    }

    fun submitCameraInquiry(
        profile: UserProfile,
        contactName: String,
        contactPhone: String,
        localityLabel: String,
        propertyType: String,
        notes: String
    ) {
        launchBusy {
            val res = repository.submitCameraInquiry(
                profile = profile,
                contactName = contactName,
                contactPhone = contactPhone,
                localityLabel = localityLabel,
                propertyType = propertyType,
                notes = notes
            )
            res.onSuccess {
                _actionMessage.value = "Consulta registrada y lista para enviar a larejacam@gmail.com."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo enviar la consulta"
            }
        }
    }

    fun startLocalSimulacro(profile: UserProfile) {
        val sampleLat = profile.latitude + 0.0012
        val sampleLng = profile.longitude - 0.0009
        _simulacroMessages.value = listOf(
            AlertMessage(
                id = "sim_intro",
                userId = "sim_neighbor",
                authorName = "Sistema Simulacro",
                text = "Así recibe un vecino la alerta si fuera real (a ${GeoUtils.formatDistanceAndBlocks(GeoUtils.distanceMeters(profile.latitude, profile.longitude, sampleLat, sampleLng))}).",
                quickAction = true,
                barrioId = profile.barrioId
            )
        )
        _simulacroAlert.value = PanicAlert(
            id = "simulacro_local_1",
            userId = currentUserId,
            senderName = "${profile.fullName} (Simulacro)",
            senderAddress = profile.address,
            barrioId = profile.barrioId,
            barrioName = profile.barrioName,
            municipality = profile.municipality,
            emergencyType = EmergencyType.SECURITY.name,
            latitude = sampleLat,
            longitude = sampleLng,
            status = "ACTIVE",
            responderCount = 0L,
            silentMode = false,
            medicalConditions = profile.medicalConditions,
            medications = profile.medications,
            medicalNotes = profile.medicalNotes
        )
    }

    fun stopSimulacro() {
        _simulacroAlert.value = null
        _simulacroMessages.value = emptyList()
    }

    private companion object {
        const val TAG = "RedActivaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
