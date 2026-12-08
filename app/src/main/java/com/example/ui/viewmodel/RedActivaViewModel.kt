package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertMessage
import com.example.data.BarrioChatMessage
import com.example.data.BarrioStats
import com.example.data.CHAT_COOLDOWN_SECONDS
import com.example.data.CameraInquiry
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.PanicAlert
import com.example.data.PlanTier
import com.example.data.RedActivaRepository
import com.example.data.ReportCategory
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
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
                Log.w(TAG, errorFallback, rootError)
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

    private val currentBarrioIdFlow: Flow<String?> = profileState.map { state ->
        (state as? UiState.Success)?.data?.barrioId?.takeIf { it.isNotBlank() }
    }

    private val currentMunicipalityFlow: Flow<String?> = profileState.map { state ->
        (state as? UiState.Success)?.data?.municipality?.takeIf { it.isNotBlank() }
    }

    val barrioStatsState: StateFlow<UiState<BarrioStats?>> =
        currentBarrioIdFlow.flatMapLatest { barrioId ->
            if (barrioId == null) flowOf(null) else repository.observeBarrioStats(barrioId)
        }.toUiStateFlow("Error al cargar estadísticas del barrio")

    val municipalityBarriosState: StateFlow<UiState<List<BarrioStats>>> =
        currentMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityBarrios(municipality)
        }.toUiStateFlow("Error al cargar barrios del municipio")

    val alertsState: StateFlow<UiState<List<PanicAlert>>> =
        currentBarrioIdFlow.flatMapLatest { barrioId ->
            if (barrioId == null) flowOf(emptyList()) else repository.observeBarrioAlerts(barrioId)
        }.toUiStateFlow("Error al observar alertas del barrio")

    val municipalityAlertsState: StateFlow<UiState<List<PanicAlert>>> =
        currentMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityAlerts(municipality)
        }.toUiStateFlow("Error al observar alertas del municipio")

    val reportsState: StateFlow<UiState<List<IncidentReport>>> =
        currentBarrioIdFlow.flatMapLatest { barrioId ->
            if (barrioId == null) flowOf(emptyList()) else repository.observeBarrioReports(barrioId)
        }.toUiStateFlow("Error al observar reportes del barrio")

    val municipalityReportsState: StateFlow<UiState<List<IncidentReport>>> =
        currentMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(emptyList()) else repository.observeMunicipalityReports(municipality)
        }.toUiStateFlow("Error al observar reportes del municipio")

    val barrioMembersCountState: StateFlow<UiState<Long>> =
        currentBarrioIdFlow.flatMapLatest { barrioId ->
            if (barrioId == null) flowOf(0L) else repository.observeBarrioMembersCount(barrioId)
        }.toUiStateFlow("Error al contar vecinos del barrio")

    val municipalityMembersCountState: StateFlow<UiState<Long>> =
        currentMunicipalityFlow.flatMapLatest { municipality ->
            if (municipality == null) flowOf(0L) else repository.observeMunicipalityMembersCount(municipality)
        }.toUiStateFlow("Error al contar vecinos del municipio")

    val barrioChatMessagesState: StateFlow<UiState<List<BarrioChatMessage>>> =
        currentBarrioIdFlow.flatMapLatest { barrioId ->
            if (barrioId == null) flowOf(emptyList()) else repository.observeBarrioChatMessages(barrioId)
        }.toUiStateFlow("Error al observar el chat vecinal")

    val walkSessionsState: StateFlow<UiState<List<WalkSession>>> =
        repository.observeWalkSessions(currentUserId)
            .toUiStateFlow("Error al observar sesiones de regreso")

    val cameraInquiriesState: StateFlow<UiState<List<CameraInquiry>>> =
        repository.observeCameraInquiries(currentUserId)
            .toUiStateFlow("Error al observar consultas de cámaras")

    private val _selectedAlertId = MutableStateFlow<String?>(null)
    val selectedAlertId: StateFlow<String?> = _selectedAlertId.asStateFlow()

    val alertMessagesState: StateFlow<UiState<List<AlertMessage>>> =
        combine(_selectedAlertId, currentBarrioIdFlow) { alertId, barrioId ->
            alertId to barrioId
        }.flatMapLatest { (alertId, barrioId) ->
            if (alertId.isNullOrBlank() || barrioId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeAlertMessages(alertId, barrioId)
        }.toUiStateFlow("Error al observar chat operativo")

    val trafficLightStatus: StateFlow<TrafficLightStatus> =
        combine(alertsState, reportsState) { alertsUi, reportsUi ->
            val alerts = (alertsUi as? UiState.Success)?.data.orEmpty()
            val reports = (reportsUi as? UiState.Success)?.data.orEmpty()
            val hasActivePanic = alerts.any { it.status == "ACTIVE" }
            val openReportsCount = reports.count { it.status == "OPEN" }
            val hasRecentTheftOrHazard = reports.any {
                it.status == "OPEN" && (it.category == ReportCategory.THEFT.name || it.category == ReportCategory.HAZARD.name)
            }
            when {
                hasActivePanic || openReportsCount >= 3 -> TrafficLightStatus.RED
                openReportsCount > 0 || hasRecentTheftOrHazard -> TrafficLightStatus.ORANGE
                else -> TrafficLightStatus.GREEN
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TrafficLightStatus.GREEN)

    private val _simulacroAlert = MutableStateFlow<PanicAlert?>(null)
    val simulacroAlert: StateFlow<PanicAlert?> = _simulacroAlert.asStateFlow()

    private val _simulacroMessages = MutableStateFlow<List<AlertMessage>>(emptyList())
    val simulacroMessages: StateFlow<List<AlertMessage>> = _simulacroMessages.asStateFlow()

    private val _chatCooldownSeconds = MutableStateFlow(0)
    val chatCooldownSeconds: StateFlow<Int> = _chatCooldownSeconds.asStateFlow()
    private var cooldownJob: Job? = null

    private val _walkRemainingSeconds = MutableStateFlow(0L)
    val walkRemainingSeconds: StateFlow<Long> = _walkRemainingSeconds.asStateFlow()
    private var walkTickerJob: Job? = null
    private var activeWalkId: String? = null

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var syncedMembershipKey: String? = null

    init {
        viewModelScope.launch {
            profileState.collect { ui ->
                val profile = (ui as? UiState.Success)?.data
                if (profile != null && profile.barrioId.isNotBlank()) {
                    val key = "${profile.userId}|${profile.barrioId}|${profile.municipality}"
                    if (syncedMembershipKey != key) {
                        syncedMembershipKey = key
                        repository.syncBarrioMembership(profile)
                    }
                }
            }
        }
        viewModelScope.launch {
            walkSessionsState.collect { ui ->
                val active = (ui as? UiState.Success)?.data?.firstOrNull { it.status == "ACTIVE" }
                if (active != null && active.id != activeWalkId) {
                    activeWalkId = active.id
                    startLocalWalkTicker(active)
                } else if (active == null) {
                    activeWalkId = null
                    walkTickerJob?.cancel()
                    _walkRemainingSeconds.value = 0L
                }
            }
        }
    }

    private fun startLocalWalkTicker(session: WalkSession) {
        walkTickerJob?.cancel()
        walkTickerJob = viewModelScope.launch {
            val totalSecs = session.durationMinutes * 60L
            val createdMs = session.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            while (true) {
                val elapsedSecs = ((System.currentTimeMillis() - createdMs) / 1000L).coerceAtLeast(0L)
                val remaining = (totalSecs - elapsedSecs).coerceAtLeast(0L)
                _walkRemainingSeconds.value = remaining
                if (remaining <= 0L) {
                    repository.updateWalkSessionStatus(session.id, "OVERDUE")
                    _actionMessage.value = "Tiempo cumplido de 'Volviendo a Casa'. Confirmá si llegaste bien o notificá."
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
        viewModelScope.launch {
            _isBusy.value = true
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
            _isBusy.value = false
            result.onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo guardar el registro" }
                .onSuccess { _actionMessage.value = "¡Bienvenido a Red Activa en $barrioName!" }
        }
    }

    fun triggerPanicAlert(
        profile: UserProfile,
        emergencyType: EmergencyType,
        silentMode: Boolean,
        latitude: Double,
        longitude: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.triggerPanicAlert(profile, emergencyType, silentMode, latitude, longitude)
            _isBusy.value = false
            result.onSuccess { alertId ->
                _selectedAlertId.value = alertId
                _actionMessage.value = "Alerta enviada a todo el barrio ${profile.barrioName}."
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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteAlert(alertId)
            _isBusy.value = false
            res.onSuccess {
                if (_selectedAlertId.value == alertId) _selectedAlertId.value = null
                _actionMessage.value = "Alerta eliminada."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar la alerta"
            }
        }
    }

    fun sendBarrioChatMessage(profile: UserProfile, text: String) {
        viewModelScope.launch {
            repository.sendBarrioChatMessage(profile, text)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo enviar el mensaje" }
        }
    }

    fun deleteBarrioChatMessage(barrioId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteBarrioChatMessage(barrioId, messageId)
                .onSuccess { _actionMessage.value = "Mensaje eliminado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar el mensaje" }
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
        photoData: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitReport(profile, category, locationLabel, description, latitude, longitude, photoData)
            _isBusy.value = false
            result.onSuccess { _actionMessage.value = "Reporte publicado en el mapa del barrio." }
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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteReport(reportId)
            _isBusy.value = false
            res.onSuccess { _actionMessage.value = "Reporte eliminado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo eliminar el reporte" }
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
        liveLocationActive: Boolean = true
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
                liveLocationActive = liveLocationActive
            )
                .onSuccess { _actionMessage.value = "Modo 'Volviendo a Casa' iniciado ($durationMinutes min)." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo iniciar el seguimiento" }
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

    fun markArrivedSafe(sessionId: String) {
        viewModelScope.launch {
            repository.updateWalkSessionStatus(sessionId, "ARRIVED")
                .onSuccess { _actionMessage.value = "¡Genial! Confirmaste que llegaste bien." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Error al confirmar llegada" }
        }
    }

    fun updateTrustedContact(name: String, phone: String) {
        viewModelScope.launch {
            repository.updateTrustedContact(name, phone)
                .onSuccess { _actionMessage.value = "Contacto familiar actualizado." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el contacto" }
        }
    }

    fun updateMedicalInfo(conditions: String, medications: String, notes: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateMedicalInfo(conditions, medications, notes)
            _isBusy.value = false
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
        viewModelScope.launch {
            _isBusy.value = true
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
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Perfil actualizado en $barrioName ($municipality)."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el perfil"
            }
        }
    }

    fun updateHomeLocation(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateHomeLocation(latitude, longitude)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Ubicación exacta de tu casa actualizada en el mapa."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo guardar la ubicación"
            }
        }
    }

    fun activatePlusOrRequest(profile: UserProfile, transferRef: String, activateTrialNow: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitPlusRequest(profile, transferRef, activateTrialNow)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (activateTrialNow) {
                    "¡Plan Plus activado! Ya podés usar Pánico, Reportes y Chat Operativo."
                } else {
                    "Comprobante enviado. Activación Plan Plus ($5.000 ARS/mes) registrada."
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo procesar el Plan Plus"
            }
        }
    }

    fun switchPlanPreview(tier: PlanTier) {
        viewModelScope.launch {
            repository.updatePlanTier(tier)
                .onSuccess { _actionMessage.value = "Cambiaste a ${tier.label}" }
        }
    }

    fun submitCameraInquiry(profile: UserProfile, propertyType: String, notes: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitCameraInquiry(profile, propertyType, notes)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Consulta enviada a La Reja Cam. Te contactaremos pronto."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo enviar la consulta"
            }
        }
    }

    fun startLocalSimulacro(profile: UserProfile) {
        // 100% LOCAL: jamás escribe en Firestore ni notifica a ningún teléfono vecino.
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
