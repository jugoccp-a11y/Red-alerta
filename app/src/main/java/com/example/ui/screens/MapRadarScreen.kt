package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.isActive
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BarrioStats
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.PanicAlert
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.components.BarrioStreetMap
import com.example.ui.components.MapPinItem
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.NightSurface
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.PanicCrimsonDark
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MapRadarScreen(
    profile: UserProfile,
    barrioStats: BarrioStats?,
    barrioMembersCount: Long,
    municipalityBarrios: List<BarrioStats>,
    municipalityMembersCount: Long,
    trafficLightStatus: TrafficLightStatus,
    alerts: List<PanicAlert>,
    municipalityAlerts: List<PanicAlert>,
    alertFirstSeenMs: Map<String, Long> = emptyMap(),
    reports: List<IncidentReport>,
    municipalityReports: List<IncidentReport>,
    activeWalkSession: WalkSession?,
    walkRemainingSeconds: Long,
    liveGpsLat: Double?,
    liveGpsLng: Double?,
    liveGpsAccuracyMeters: Float?,
    isLocatingGps: Boolean,
    onRequestLiveGps: () -> Unit,
    onTriggerPanic: (EmergencyType, Boolean) -> Unit,
    onUpdateHomeLocation: (Double, Double) -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    onOpenReportDialog: () -> Unit,
    onStartLocalSimulacro: () -> Unit,
    onMarkWalkArrived: (String) -> Unit,
    onOpenWalkSetup: () -> Unit,
    onActivatePlusTrial: () -> Unit,
    onGoToAccountTab: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedEmergencyType by remember { mutableStateOf(EmergencyType.SECURITY) }
    var silentMode by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHoldingPanic by remember { mutableStateOf(false) }
    var cancelWindowSeconds by remember { mutableIntStateOf(0) }
    var pendingPanicType by remember { mutableStateOf<EmergencyType?>(null) }
    var showPlusGateDialog by remember { mutableStateOf(false) }
    var selectedPin by remember { mutableStateOf<MapPinItem?>(null) }
    var isMapFullscreen by remember { mutableStateOf(false) }
    var pickHomeTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(cancelWindowSeconds) {
        if (cancelWindowSeconds > 0) {
            delay(1000L)
            if (cancelWindowSeconds == 1 && pendingPanicType != null) {
                val typeToSend = pendingPanicType!!
                pendingPanicType = null
                cancelWindowSeconds = 0
                onTriggerPanic(typeToSend, silentMode)
            } else if (cancelWindowSeconds > 1) {
                cancelWindowSeconds -= 1
            }
        }
    }

    val trafficColor = when (trafficLightStatus) {
        TrafficLightStatus.GREEN -> SafeEmerald
        TrafficLightStatus.ORANGE -> CautionAmber
        TrafficLightStatus.RED -> PanicCrimson
    }

    val registeredTotal = maxOf(barrioMembersCount, barrioStats?.registeredCount ?: 0L, 1L)
    val muniRegisteredTotal = maxOf(
        municipalityMembersCount,
        municipalityBarrios.sumOf { it.registeredCount },
        registeredTotal
    )
    val effectiveMuniAlerts = municipalityAlerts.ifEmpty { alerts }
    val effectiveMuniReports = municipalityReports.ifEmpty { reports }
    val muniActiveAlertsCount = effectiveMuniAlerts.count { it.isAlertActive }
    val muniOpenReportsCount = effectiveMuniReports.count { it.status == "OPEN" }

    val activeBarrioAlerts = remember(alerts) {
        alerts.filter { it.isAlertActive }
    }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeBarrioAlerts.isNotEmpty()) {
        if (activeBarrioAlerts.isNotEmpty()) {
            while (isActive) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val mapPins = remember(effectiveMuniAlerts, effectiveMuniReports, activeWalkSession) {
        val alertPins = effectiveMuniAlerts.take(25).map { alert ->
            MapPinItem(
                id = alert.id,
                title = "Pánico · ${alert.typeEnum.shortLabel}",
                subtitle = "${alert.senderName} · ${alert.senderAddress} (${alert.barrioName})",
                lat = alert.latitude,
                lng = alert.longitude,
                isAlert = true,
                isOpen = alert.isAlertActive,
                alertRef = alert
            )
        }
        val reportPins = effectiveMuniReports.take(30).map { rep ->
            MapPinItem(
                id = rep.id,
                title = rep.categoryEnum.label,
                subtitle = "${rep.locationLabel} (${rep.barrioName}) · ${rep.confirmCount} conf.",
                lat = rep.latitude,
                lng = rep.longitude,
                isAlert = false,
                isOpen = rep.status == "OPEN"
            )
        }
        val walkPin = if (activeWalkSession != null && activeWalkSession.hasCoordinates) {
            listOf(
                MapPinItem(
                    id = "walk_${activeWalkSession.id}",
                    title = "Volviendo a Casa · ${activeWalkSession.transportLabel}",
                    subtitle = activeWalkSession.currentLocationLabel.ifBlank { activeWalkSession.destinationLabel },
                    lat = activeWalkSession.currentLat,
                    lng = activeWalkSession.currentLng,
                    isAlert = false,
                    isOpen = true,
                    isWalkLive = true
                )
            )
        } else emptyList()
        alertPins + walkPin + reportPins
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Semáforo del barrio + contador total de vecinos registrados (no online)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, trafficColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .testTag("traffic_light_banner")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(trafficColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = trafficLightStatus.title.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = trafficColor
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Group,
                                contentDescription = "Vecinos registrados",
                                tint = CivicSky,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "En ${profile.barrioName}: $registeredTotal ${if (registeredTotal == 1L) "vecino" else "vecinos"} en alerta",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Text(
                    text = "${profile.barrioName} (${profile.municipality}) · ${trafficLightStatus.subtitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Todo ${profile.municipality}: $muniRegisteredTotal ${if (muniRegisteredTotal == 1L) "vecino" else "vecinos"} · $muniActiveAlertsCount ${if (muniActiveAlertsCount == 1) "alerta" else "alertas"} · $muniOpenReportsCount ${if (muniOpenReportsCount == 1) "reporte" else "reportes"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CivicSky
                )
            }
        }

        // Banner si hay alerta activa en el barrio del usuario (mismo municipio + barrio)
        if (activeBarrioAlerts.isNotEmpty()) {
            val topAlert = activeBarrioAlerts.first()
            val dist = GeoUtils.distanceMeters(profile.latitude, profile.longitude, topAlert.latitude, topAlert.longitude)
            val activatedMs = topAlert.createdAt?.toDate()?.time
                ?: alertFirstSeenMs[topAlert.id]
                ?: nowMs
            Surface(
                color = PanicCrimsonDark,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAlert(topAlert) }
                    .testTag("active_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "\u2757 ALERTA EN ${profile.barrioName.uppercase()} · Hace ${GeoUtils.formatElapsedSince(activatedMs, nowMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CautionAmber
                        )
                        Text(
                            text = "${topAlert.senderName} (a ${GeoUtils.formatBlocksOnly(dist)}) · ${topAlert.senderAddress}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Button(
                        onClick = { onOpenAlert(topAlert) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PanicCrimsonDark),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("ASISTIR")
                    }
                }
            }
        }

        // 2. Mapa Semáforo Amplio del Barrio con calles reales + Radio de 5 Cuadras
        Card(
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .testTag("barrio_traffic_map")
        ) {
            BarrioStreetMap(
                homeLat = profile.latitude,
                homeLng = profile.longitude,
                barrioName = profile.barrioName,
                trafficLightStatus = trafficLightStatus,
                mapPins = mapPins,
                selectedPin = selectedPin,
                onSelectPin = { selectedPin = it },
                onOpenAlert = onOpenAlert,
                onOpenExternalMap = { pin ->
                    EmergencyActions.openExternalMap(context, pin.lat, pin.lng, pin.title)
                },
                onSaveHomeLocation = onUpdateHomeLocation,
                liveGpsLat = liveGpsLat,
                liveGpsLng = liveGpsLng,
                liveGpsAccuracyMeters = liveGpsAccuracyMeters,
                externalPickTrigger = pickHomeTrigger,
                onRequestLiveGps = onRequestLiveGps,
                isFullscreen = false,
                onToggleFullscreen = { isMapFullscreen = true },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Barra rápida para corregir cualquier desfasaje del pin de casa respecto al GPS real
        val gpsDriftMeters = remember(profile.latitude, profile.longitude, liveGpsLat, liveGpsLng) {
            if (liveGpsLat != null && liveGpsLng != null) {
                GeoUtils.distanceMeters(profile.latitude, profile.longitude, liveGpsLat, liveGpsLng)
            } else null
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val gpsStatusLine = when {
                    isLocatingGps -> "Calibrando GPS de alta precisión..."
                    gpsDriftMeters != null && gpsDriftMeters > 35.0 ->
                        "Punto verde = tu GPS real (±${(liveGpsAccuracyMeters ?: 0f).toInt()}m), a ${GeoUtils.formatDistanceAndBlocks(gpsDriftMeters)} del anillo azul."
                    liveGpsLat != null ->
                        "Anillo alineado con tu GPS real (±${(liveGpsAccuracyMeters ?: 0f).toInt()}m)."
                    else ->
                        "Si el anillo se ve corrido, actualizá con tu GPS real o mové el pin a tu esquina."
                }
                Text(
                    text = gpsStatusLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (gpsDriftMeters != null && gpsDriftMeters > 35.0) CautionAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestLiveGps,
                        enabled = !isLocatingGps,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("map_refresh_gps_button")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (isLocatingGps) "Buscando..." else "Mi GPS real", maxLines = 1)
                    }
                    if (liveGpsLat != null && liveGpsLng != null && (gpsDriftMeters ?: 0.0) > 25.0) {
                        Button(
                            onClick = { onUpdateHomeLocation(liveGpsLat, liveGpsLng) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(42.dp)
                                .testTag("snap_home_to_gps_button")
                        ) {
                            Text("Fijar casa aquí", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { pickHomeTrigger += 1 },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(42.dp)
                                .testTag("manual_move_home_button")
                        ) {
                            Icon(Icons.Filled.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Mover pin manual", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Selector de Tipo de Emergencia + Modo Silencioso
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmergencyType.entries.forEach { type ->
                val icon = when (type) {
                    EmergencyType.SECURITY -> Icons.Filled.Security
                    EmergencyType.FIRE -> Icons.Filled.LocalFireDepartment
                    EmergencyType.MEDICAL -> Icons.Filled.MedicalServices
                }
                FilterChip(
                    selected = selectedEmergencyType == type,
                    onClick = { selectedEmergencyType = type },
                    label = { Text(type.shortLabel, style = MaterialTheme.typography.labelLarge) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (silentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Modo silencioso en mi teléfono",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = silentMode,
                onCheckedChange = { silentMode = it }
            )
        }

        // Ventana de 5 segundos para cancelar envío accidental
        AnimatedVisibility(visible = cancelWindowSeconds > 0) {
            Card(
                colors = CardDefaults.cardColors(containerColor = PanicCrimsonDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Enviando alerta a vecinos en ${cancelWindowSeconds}s...",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    LinearProgressIndicator(
                        progress = { (6 - cancelWindowSeconds) / 5f },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                    OutlinedButton(
                        onClick = {
                            cancelWindowSeconds = 0
                            pendingPanicType = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("CANCELAR ENVÍO")
                    }
                }
            }
        }

        // 4. Botón Principal de Pánico ("Mantener 2 segundos")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PanicCrimson, PanicCrimsonDark)
                    )
                )
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = if (isHoldingPanic) 0.9f else 0.28f),
                    shape = RoundedCornerShape(22.dp)
                )
                .pointerInput(profile.hasPlusAccess, selectedEmergencyType) {
                    detectTapGestures(
                        onPress = {
                            if (!profile.hasPlusAccess) {
                                showPlusGateDialog = true
                                return@detectTapGestures
                            }
                            isHoldingPanic = true
                            holdProgress = 0f
                            val job = scope.launch {
                                val steps = 20
                                for (i in 1..steps) {
                                    delay(100L)
                                    holdProgress = i / steps.toFloat()
                                }
                                isHoldingPanic = false
                                holdProgress = 0f
                                pendingPanicType = selectedEmergencyType
                                cancelWindowSeconds = 5
                            }
                            tryAwaitRelease()
                            if (job.isActive) {
                                job.cancel()
                                isHoldingPanic = false
                                holdProgress = 0f
                            }
                        }
                    )
                }
                .testTag("panic_hold_button"),
            contentAlignment = Alignment.Center
        ) {
            if (isHoldingPanic && holdProgress > 0f) {
                LinearProgressIndicator(
                    progress = { holdProgress },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp)),
                    color = Color.White.copy(alpha = 0.26f),
                    trackColor = Color.Transparent
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "Botón de pánico",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isHoldingPanic) "SEGUÍ MANTENIENDO..." else stringResource(R.string.panic_hold_label),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = if (profile.hasPlusAccess) "Notifica a todo ${profile.barrioName} · ${selectedEmergencyType.label}" else "Función Plan Plus ($5.000 ARS/mes) · Toca para activar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // 5. Acciones rápidas del día a día: Reportar incidente + Simulacro Local + Volviendo a Casa
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (profile.hasPlusAccess) onOpenReportDialog() else showPlusGateDialog = true
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("open_report_button")
            ) {
                Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reportar", maxLines = 1)
            }
            OutlinedButton(
                onClick = onStartLocalSimulacro,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("simulacro_button")
            ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simulacro", maxLines = 1)
            }
        }

        // Widget "Volviendo a Casa"
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = if (activeWalkSession != null) SafeEmerald else CivicSky,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (activeWalkSession != null) "Volviendo a Casa activo" else "Modo Volviendo a Casa",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val mins = walkRemainingSeconds / 60
                        val secs = walkRemainingSeconds % 60
                        Text(
                            text = if (activeWalkSession != null) {
                                buildString {
                                    append("${activeWalkSession.transportLabel} · ${activeWalkSession.destinationLabel} · ${String.format("%02d:%02d", mins, secs)}")
                                    if (activeWalkSession.currentLocationLabel.isNotBlank()) {
                                        append("\nAhora en: ${activeWalkSession.currentLocationLabel}")
                                    }
                                }
                            } else {
                                "Seguimiento en tiempo real en colectivo, tren o a pie"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (activeWalkSession != null) {
                    Button(
                        onClick = { onMarkWalkArrived(activeWalkSession.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("walk_arrived_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Llegué")
                    }
                } else {
                    TextButton(
                        onClick = {
                            if (profile.hasPlusAccess) onOpenWalkSetup() else showPlusGateDialog = true
                        },
                        modifier = Modifier.testTag("walk_start_shortcut")
                    ) {
                        Text("Iniciar")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showPlusGateDialog) {
        AlertDialog(
            onDismissRequest = { showPlusGateDialog = false },
            title = { Text("Función del Plan Plus ($5.000 ARS/mes)") },
            text = {
                Text(
                    "Con tu Plan Vecino gratis recibís alertas de todo ${profile.barrioName}, ves el mapa semáforo y llamás rápido al 911/100/107. Para activar tu Botón de Pánico, reportar incidentes y usar Volviendo a Casa podés activar la prueba gratuita de 7 días o pasar a Plan Plus."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPlusGateDialog = false
                        onActivatePlusTrial()
                    }
                ) {
                    Text("Activar prueba 7 días")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPlusGateDialog = false
                        onGoToAccountTab()
                    }
                ) {
                    Text("Ver planes")
                }
            }
        )
    }

    if (isMapFullscreen) {
        Dialog(
            onDismissRequest = { isMapFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightCanvas)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                BarrioStreetMap(
                    homeLat = profile.latitude,
                    homeLng = profile.longitude,
                    barrioName = profile.barrioName,
                    trafficLightStatus = trafficLightStatus,
                    mapPins = mapPins,
                    selectedPin = selectedPin,
                    onSelectPin = { selectedPin = it },
                    onOpenAlert = { alert ->
                        isMapFullscreen = false
                        onOpenAlert(alert)
                    },
                    onOpenExternalMap = { pin ->
                        EmergencyActions.openExternalMap(context, pin.lat, pin.lng, pin.title)
                    },
                    onSaveHomeLocation = onUpdateHomeLocation,
                    liveGpsLat = liveGpsLat,
                    liveGpsLng = liveGpsLng,
                    liveGpsAccuracyMeters = liveGpsAccuracyMeters,
                    onRequestLiveGps = onRequestLiveGps,
                    isFullscreen = true,
                    onToggleFullscreen = { isMapFullscreen = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
