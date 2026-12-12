package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Traffic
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
import com.example.data.ActiveZoneInfo
import com.example.data.BarrioStats
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.PanicAlert
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.components.BarrioStreetMap
import com.example.ui.components.FeatureGuideBottomSheet
import com.example.ui.components.FeatureGuideEntry
import com.example.ui.components.HelpPillButton
import com.example.ui.components.MapPinItem
import com.example.ui.components.ShieldSectionCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.NightSurface
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.PanicCrimsonDark
import com.example.ui.theme.PanicCrimsonDeep
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapRadarScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    followCurrentGps: Boolean,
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
    onToggleFollowGps: (Boolean) -> Unit,
    onRequestLiveGps: () -> Unit,
    onTriggerPanic: (EmergencyType, Boolean) -> Unit,
    onUpdateHomeLocation: (Double, Double) -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    onOpenReportDialog: () -> Unit,
    onStartLocalSimulacro: () -> Unit,
    onMarkWalkArrived: (String) -> Unit,
    onGoToFamilyTab: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedEmergencyType by remember { mutableStateOf(EmergencyType.SECURITY) }
    var silentMode by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHoldingPanic by remember { mutableStateOf(false) }
    var cancelWindowSeconds by remember { mutableIntStateOf(0) }
    var pendingPanicType by remember { mutableStateOf<EmergencyType?>(null) }
    var selectedPin by remember { mutableStateOf<MapPinItem?>(null) }
    var isMapFullscreen by remember { mutableStateOf(false) }
    var pickHomeTrigger by remember { mutableIntStateOf(0) }
    var showHomeGuideSheet by remember { mutableStateOf(false) }

    val homeGuideEntries = remember {
        listOf(
            FeatureGuideEntry(
                icon = Icons.Filled.Traffic,
                accent = SafeEmerald,
                title = "Semáforo de tu zona",
                description = "Verde indica tranquilidad, Naranja marca reportes barriales en las últimas 24 hs y Rojo alerta pánico activo en tu radio."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.NotificationsActive,
                accent = PanicCrimson,
                title = "Botón de Pánico (2 segundos)",
                description = "Elegí Seguridad, Bomberos o Médica y mantené 2s. Suena en los vecinos de tu barrio (con 5s para cancelar antes del envío)."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.Map,
                accent = CivicSky,
                title = "Mapa y Anillo de 5 cuadras",
                description = "Mostrá alertas activas y reportes recientes (24 hs). Podés tocar cada marcador, ampliar el mapa o mover el pin de tu casa."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.MyLocation,
                accent = SafeEmerald,
                title = "Seguir donde estoy / Mi casa fija",
                description = "En 'Seguir donde estoy' el mapa y las alertas viajan con vos; en 'Mi casa fija' seguís protegido alrededor de tu domicilio."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.ReportProblem,
                accent = CautionAmber,
                title = "Reportar y Simulacro Local",
                description = "Reportar publica hechos del barrio con foto (caducan en 24 hs). Simulacro prueba la sirena solo en tu teléfono sin molestar a nadie."
            ),
            FeatureGuideEntry(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                accent = CivicSky,
                title = "Acceso rápido a Familia",
                description = "Desde la tarjeta inferior controlás un Regreso Seguro activo o saltás directo a tu agenda de familiares."
            )
        )
    }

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

    val liveBarrioCount = barrioMembersCount
    val liveMuniCount = municipalityMembersCount

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val effectiveMuniAlerts = remember(municipalityAlerts, alerts, nowMs) {
        municipalityAlerts.ifEmpty { alerts }.filter { it.isCurrentlyActive(nowMs) }
    }
    val effectiveMuniReports = remember(municipalityReports, reports, nowMs) {
        municipalityReports.ifEmpty { reports }.filter { it.isFreshForMap(nowMs) }
    }
    val muniActiveAlertsCount = effectiveMuniAlerts.size
    val muniOpenReportsCount = effectiveMuniReports.size

    val activeBarrioAlerts = remember(alerts, nowMs) {
        alerts.filter { it.isCurrentlyActive(nowMs) }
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
                isOpen = true,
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
                isOpen = true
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fila superior: estado rápido + botón ? Ayuda
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = "Vecinos activos en la zona",
                            tint = CivicSky,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "En ${activeZone.barrioName}: $liveBarrioCount activos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HelpPillButton(
                    onClick = { showHomeGuideSheet = true },
                    testTag = "home_guide_toggle"
                )
            }

            // 1. Semáforo del sector actual
            ShieldSectionCard(
                accentBorder = trafficColor.copy(alpha = 0.65f),
                modifier = Modifier.testTag("traffic_light_banner")
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    trafficColor.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(trafficColor.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(trafficColor)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = trafficLightStatus.title.uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = trafficColor
                            )
                        }
                    }
                    val isSameZoneAsMuni = activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true) ||
                        activeZone.barrioName.contains(activeZone.municipality, ignoreCase = true)
                    val zoneDisplayLabel = if (isSameZoneAsMuni) {
                        activeZone.barrioName
                    } else {
                        "${activeZone.barrioName} (${activeZone.municipality})"
                    }
                    Text(
                        text = if (activeZone.awayFromHome) {
                            "GPS en vivo en $zoneDisplayLabel · Radio 550m"
                        } else {
                            "$zoneDisplayLabel · ${trafficLightStatus.subtitle}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val muniPrefix = if (isSameZoneAsMuni) "Total zona" else "Zona ${activeZone.municipality}"
                    Text(
                        text = "$muniPrefix: $liveMuniCount activos · $muniActiveAlertsCount alert. · $muniOpenReportsCount rep. (24h)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

        // Banner si hay alerta activa vigente en la zona actual
        if (activeBarrioAlerts.isNotEmpty()) {
            val topAlert = activeBarrioAlerts.first()
            val dist = GeoUtils.distanceMeters(activeZone.centerLat, activeZone.centerLng, topAlert.latitude, topAlert.longitude)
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
                            text = "\u2757 ALERTA EN ${topAlert.barrioName.uppercase()} · Hace ${GeoUtils.formatElapsedSince(activatedMs, nowMs)}",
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

        // 2. Selección limpia de tipo + Modo silencioso agrupados antes del Botón de Pánico
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tipo de emergencia",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilterChip(
                        selected = silentMode,
                        onClick = { silentMode = !silentMode },
                        leadingIcon = {
                            Icon(
                                imageVector = if (silentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (silentMode) "Silencioso ✔" else "Con sonido",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            label = { Text(type.shortLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 84.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PanicCrimson, PanicCrimsonDeep, PanicCrimsonDark)
                    )
                )
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = if (isHoldingPanic) 0.95f else 0.35f),
                    shape = RoundedCornerShape(24.dp)
                )
                .pointerInput(selectedEmergencyType) {
                    detectTapGestures(
                        onPress = {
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
                        .matchParentSize()
                        .clip(RoundedCornerShape(24.dp)),
                    color = Color.White.copy(alpha = 0.28f),
                    trackColor = Color.Transparent
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Botón de pánico",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = if (isHoldingPanic) "SEGUÍ MANTENIENDO..." else stringResource(R.string.panic_hold_label),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    val panicZoneLabel = if (activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true)) {
                        activeZone.municipality
                    } else {
                        "${activeZone.barrioName} (${activeZone.municipality})"
                    }
                    Text(
                        text = "Notifica en $panicZoneLabel · ${selectedEmergencyType.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        // 3. Mapa Semáforo Navegable (centrado en tu zona actual o tu domicilio con radio 550m)
        Card(
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .testTag("barrio_traffic_map")
        ) {
            BarrioStreetMap(
                homeLat = activeZone.centerLat,
                homeLng = activeZone.centerLng,
                barrioName = activeZone.barrioName,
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
                showHomePickerButton = !activeZone.awayFromHome,
                isFullscreen = false,
                onToggleFullscreen = { isMapFullscreen = true },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Barra GPS simplificada: selector limpio de 2 modos + acción rápida
        val gpsDriftMeters = remember(profile.latitude, profile.longitude, liveGpsLat, liveGpsLng) {
            if (liveGpsLat != null && liveGpsLng != null) {
                GeoUtils.distanceMeters(profile.latitude, profile.longitude, liveGpsLat, liveGpsLng)
            } else null
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Selector tipo pill: Donde estoy vs Mi casa fija
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = if (followCurrentGps) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onToggleFollowGps(true) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = if (followCurrentGps) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Donde estoy",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (followCurrentGps) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            color = if (!followCurrentGps) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onToggleFollowGps(false) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = null,
                                    tint = if (!followCurrentGps) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Mi casa fija",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (!followCurrentGps) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                val gpsPlaceLabel = if (activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true)) {
                    activeZone.municipality
                } else {
                    "${activeZone.barrioName}, ${activeZone.municipality}"
                }
                val gpsStatusLine = when {
                    isLocatingGps -> "Buscando señal GPS actual..."
                    activeZone.awayFromHome ->
                        "Siguiendo tu ubicación en $gpsPlaceLabel (±${(liveGpsAccuracyMeters ?: 0f).toInt()}m)."
                    gpsDriftMeters != null && gpsDriftMeters > 35.0 ->
                        "Tu GPS está a ${GeoUtils.formatDistanceAndBlocks(gpsDriftMeters)} de tu casa guardada."
                    liveGpsLat != null ->
                        "Anillo alineado con tu ubicación real (±${(liveGpsAccuracyMeters ?: 0f).toInt()}m)."
                    else ->
                        "Tocá 'Actualizar GPS' para centrar el mapa donde estés."
                }
                Text(
                    text = gpsStatusLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!activeZone.awayFromHome && gpsDriftMeters != null && gpsDriftMeters > 35.0) CautionAmber else MaterialTheme.colorScheme.onSurfaceVariant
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
                            .height(44.dp)
                            .testTag("map_refresh_gps_button")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (isLocatingGps) "Buscando..." else "Actualizar GPS", maxLines = 1)
                    }
                    if (!activeZone.awayFromHome && liveGpsLat != null && liveGpsLng != null && (gpsDriftMeters ?: 0.0) > 25.0) {
                        Button(
                            onClick = { onUpdateHomeLocation(liveGpsLat, liveGpsLng) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(44.dp)
                                .testTag("snap_home_to_gps_button")
                        ) {
                            Text("Fijar casa aquí", maxLines = 1)
                        }
                    } else if (!activeZone.awayFromHome) {
                        OutlinedButton(
                            onClick = { pickHomeTrigger += 1 },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(44.dp)
                                .testTag("manual_move_home_button")
                        ) {
                            Icon(Icons.Filled.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Mover pin casa", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4. Reportar incidente + Simulacro Local
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenReportDialog,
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

        // 5. Acceso directo a Familia / Volviendo a Casa
        ShieldSectionCard(
            accentBorder = if (activeWalkSession != null) SafeEmerald.copy(alpha = 0.65f) else null,
            modifier = Modifier.clickable { onGoToFamilyTab() }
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
                        tint = if (activeWalkSession != null) SafeEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (activeWalkSession != null) "Volviendo a Casa activo" else "Familia y Regreso Seguro",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val mins = walkRemainingSeconds / 60
                        val secs = walkRemainingSeconds % 60
                        Text(
                            text = if (activeWalkSession != null) {
                                "${activeWalkSession.transportLabel} · ${activeWalkSession.destinationLabel} · ${String.format("%02d:%02d", mins, secs)}"
                            } else {
                                "Avisá y compartí ubicación en vivo con tus familiares en la app"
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
                        Text("Llegué ✔")
                    }
                } else {
                    TextButton(
                        onClick = onGoToFamilyTab,
                        modifier = Modifier.testTag("walk_start_shortcut")
                    ) {
                        Text("Ir a Familia")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
    }

    if (showHomeGuideSheet) {
        FeatureGuideBottomSheet(
            title = "¿Cómo funciona la página principal?",
            subtitle = "Explicación clara de cada herramienta del Mapa y Pánico",
            entries = homeGuideEntries,
            onDismiss = { showHomeGuideSheet = false },
            testTagPrefix = "home"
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
                    homeLat = activeZone.centerLat,
                    homeLng = activeZone.centerLng,
                    barrioName = activeZone.barrioName,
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
                    showHomePickerButton = !activeZone.awayFromHome,
                    isFullscreen = true,
                    onToggleFullscreen = { isMapFullscreen = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
