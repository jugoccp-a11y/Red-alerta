package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ActiveZoneInfo
import com.example.data.BarrioStats
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.MunicipalWeatherInfo
import com.example.data.PanicAlert
import com.example.data.REPORT_MAP_TTL_MS
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.components.BarrioStreetMap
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
    liveGpsLat: Double?,
    liveGpsLng: Double?,
    liveGpsAccuracyMeters: Float?,
    isLocatingGps: Boolean,
    onToggleFollowGps: (Boolean) -> Unit,
    onRequestLiveGps: () -> Unit,
    onTriggerPanic: (EmergencyType, Boolean) -> Unit,
    onUpdateHomeLocation: (Double, Double) -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    municipalWeather: MunicipalWeatherInfo? = null,
    routePathPoints: List<Pair<Double, Double>> = emptyList(),
    onSendWeatherAlertToFamily: () -> Unit = {},
    onOpenWalkSetup: () -> Unit = {},
    onOpenFamilyTab: () -> Unit = {},
    onMarkWalkArrived: (WalkSession) -> Unit = {}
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
    var dismissedWeatherBanner by remember(municipalWeather?.conditionLabel) { mutableStateOf(false) }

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
    val muniAlerts24hCount = remember(municipalityAlerts, alerts, nowMs) {
        municipalityAlerts.ifEmpty { alerts }.count { alert ->
            val createdMs = alert.createdAt?.toDate()?.time ?: return@count alert.isCurrentlyActive(nowMs)
            (nowMs - createdMs) in 0L..REPORT_MAP_TTL_MS
        }
    }
    val muniActiveAlertsCount = effectiveMuniAlerts.size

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
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Fila superior compacta: vecinos conectados (primer + segundo plano)
            val isSameZoneAsMuni = activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true) ||
                activeZone.barrioName.contains(activeZone.municipality, ignoreCase = true)
            val zoneDisplayLabel = if (isSameZoneAsMuni) {
                activeZone.municipality
            } else {
                "${activeZone.barrioName}, ${activeZone.municipality}"
            }
            val syncedMuniCount = maxOf(liveMuniCount, liveBarrioCount)
            val neighborsBadgeText = if (!isSameZoneAsMuni && liveBarrioCount > 0L && syncedMuniCount > liveBarrioCount) {
                "Vecinos en alerta (${activeZone.municipality}): $syncedMuniCount · ${activeZone.barrioName}: $liveBarrioCount"
            } else {
                "Vecinos en alerta (${activeZone.municipality}): $syncedMuniCount"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("live_neighbors_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = "Vecinos en alerta en el municipio",
                            tint = CivicSky,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = neighborsBadgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 1. Semáforo compacto del sector actual (misma información en menos altura)
            ShieldSectionCard(
                accentBorder = trafficColor.copy(alpha = 0.65f),
                modifier = Modifier.testTag("traffic_light_banner")
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    trafficColor.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(trafficColor.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(trafficColor)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = trafficLightStatus.title.uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = trafficColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = zoneDisplayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    val muniPrefix = if (isSameZoneAsMuni) "Total zona" else "Zona ${activeZone.municipality}"
                    val liveSuffix = if (activeZone.awayFromHome) " · GPS vivo 550m" else ""
                    val alertWord = if (muniAlerts24hCount == 1) "alerta" else "alertas"
                    val activeSuffix = if (muniActiveAlertsCount > 0) " ($muniActiveAlertsCount activa${if (muniActiveAlertsCount == 1) "" else "s"})" else ""
                    Text(
                        text = "$muniPrefix: $syncedMuniCount activos · $muniAlerts24hCount $alertWord en 24h$activeSuffix$liveSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Aviso liviano de tormenta / lluvia intensa (descartable con botón rápido a familia)
            if (municipalWeather?.isSevereAlert == true && !dismissedWeatherBanner) {
                Surface(
                    color = CautionAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("radar_severe_weather_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Thunderstorm,
                                    contentDescription = null,
                                    tint = CautionAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${municipalWeather.conditionLabel} · Lluvia ${municipalWeather.rainChancePct}% · Viento ${municipalWeather.windKmh} km/h",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { dismissedWeatherBanner = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cerrar aviso de clima",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Button(
                            onClick = onSendWeatherAlertToFamily,
                            colors = ButtonDefaults.buttonColors(containerColor = CautionAmber, contentColor = NightCanvas),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("radar_weather_alert_family_btn")
                        ) {
                            Text(
                                text = "Ojo la lluvia, ¿estás bajo techo?",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (activeWalkSession?.isEnCamino == true && routePathPoints.size >= 2) {
                val meetupDist = GeoUtils.distanceMeters(
                    routePathPoints[0].first,
                    routePathPoints[0].second,
                    routePathPoints[1].first,
                    routePathPoints[1].second
                )
                Surface(
                    color = SafeEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SafeEmerald.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "En camino hacia ${activeWalkSession.notifyTargetName} · A ${GeoUtils.formatDistanceAndBlocks(meetupDist)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SafeEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAlert(topAlert) }
                        .testTag("active_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "\u2757 ALERTA EN ${topAlert.barrioName.uppercase()} · Hace ${GeoUtils.formatElapsedSince(activatedMs, nowMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CautionAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${topAlert.senderName} (a ${GeoUtils.formatBlocksOnly(dist)}) · ${topAlert.senderAddress}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onOpenAlert(topAlert) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PanicCrimsonDark),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text("ASISTIR", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = cancelWindowSeconds > 0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PanicCrimsonDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Enviando alerta a vecinos en ${cancelWindowSeconds}s...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("CANCELAR ENVÍO")
                        }
                    }
                }
            }

            // 2. Bloque unificado y compacto de Pánico con los 3 tipos de emergencia integrados adentro
            val panicZoneLabel = if (activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true)) {
                activeZone.municipality
            } else {
                "${activeZone.barrioName} (${activeZone.municipality})"
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = Color.White.copy(alpha = if (isHoldingPanic) 0.95f else 0.32f)
                ),
                shadowElevation = 4.dp,
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(PanicCrimsonDeep, PanicCrimsonDark)
                            )
                        )
                ) {
                    // Tira superior integrada dentro del bloque de pánico: Seguridad · Fuego · Médica + Silencioso
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmergencyType.entries.forEach { type ->
                            val selected = selectedEmergencyType == type
                            val icon = when (type) {
                                EmergencyType.SECURITY -> Icons.Filled.Security
                                EmergencyType.FIRE -> Icons.Filled.LocalFireDepartment
                                EmergencyType.MEDICAL -> Icons.Filled.MedicalServices
                            }
                            val chipWeight = when (type) {
                                EmergencyType.SECURITY -> 1.24f
                                EmergencyType.FIRE -> 0.88f
                                EmergencyType.MEDICAL -> 0.94f
                            }
                            Surface(
                                color = if (selected) Color.White else Color.Black.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(12.dp),
                                border = if (!selected) {
                                    BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                                } else null,
                                modifier = Modifier
                                    .weight(chipWeight)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedEmergencyType = type }
                                    .testTag("panic_type_${type.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = type.label,
                                        tint = if (selected) PanicCrimsonDark else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = type.shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) PanicCrimsonDark else Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Surface(
                            color = if (silentMode) Color.White else Color.Black.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(12.dp),
                            border = if (!silentMode) BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)) else null,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { silentMode = !silentMode }
                                .testTag("panic_silent_toggle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (silentMode) {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    contentDescription = if (silentMode) "Modo silencioso activo" else "Modo con sonido activo",
                                    tint = if (silentMode) PanicCrimsonDark else Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

                    // Área principal de pulsación (mantener 2s)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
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
                                modifier = Modifier.matchParentSize(),
                                color = Color.White.copy(alpha = 0.30f),
                                trackColor = Color.Transparent
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.20f),
                                shape = CircleShape,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Botón de pánico",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = if (isHoldingPanic) "SEGUÍ MANTENIENDO..." else stringResource(R.string.panic_hold_label),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val silentTag = if (silentMode) " · Silencioso" else ""
                                Text(
                                    text = "${selectedEmergencyType.label}$silentTag · $panicZoneLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2b. Accesos rápidos protagonistas: Regreso Seguro + Familia en vivo
            val isWalkActive = activeWalkSession != null && activeWalkSession.status == "ACTIVE"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenWalkSetup,
                    border = BorderStroke(1.dp, CivicSky.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("radar_walk_setup_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = CivicSky,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isWalkActive) "Ver viaje" else "Voy en camino",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenFamilyTab,
                    border = BorderStroke(1.dp, SafeEmerald.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("radar_open_family_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FamilyRestroom,
                        contentDescription = null,
                        tint = SafeEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Familia en vivo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Botón condicional compacto: visible ÚNICAMENTE cuando hay un viaje activo
            if (isWalkActive && activeWalkSession != null) {
                val waitingName = activeWalkSession.notifyTargetName.trim()
                val arrivedLabel = if (waitingName.isNotBlank()) {
                    "Ya llegué ✔ · Avisar a $waitingName"
                } else {
                    "Ya llegué ✔"
                }
                Button(
                    onClick = { onMarkWalkArrived(activeWalkSession) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafeEmerald,
                        contentColor = NightCanvas
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("radar_arrived_safe_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Confirmar que ya llegué bien",
                        tint = NightCanvas,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = arrivedLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3. Mapa Semáforo Navegable (visible directamente sin necesidad de hacer scroll)
            Card(
                colors = CardDefaults.cardColors(containerColor = NightSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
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
                routePathPoints = routePathPoints,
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

        Spacer(modifier = Modifier.height(6.dp))
    }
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
                    routePathPoints = routePathPoints,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
