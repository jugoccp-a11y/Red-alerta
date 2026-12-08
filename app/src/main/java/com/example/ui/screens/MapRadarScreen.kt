package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarrioStats
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.PANIC_RADIUS_METERS
import com.example.data.PanicAlert
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.NightOutline
import com.example.ui.theme.NightSurface
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.PanicCrimsonDark
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot

private data class MapPinItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val isAlert: Boolean,
    val isOpen: Boolean,
    val alertRef: PanicAlert? = null
)

@Composable
fun MapRadarScreen(
    profile: UserProfile,
    barrioStats: BarrioStats?,
    trafficLightStatus: TrafficLightStatus,
    alerts: List<PanicAlert>,
    reports: List<IncidentReport>,
    activeWalkSession: WalkSession?,
    walkRemainingSeconds: Long,
    onTriggerPanic: (EmergencyType, Boolean) -> Unit,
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

    var mapScale by remember { mutableFloatStateOf(1f) }
    var mapOffset by remember { mutableStateOf(Offset.Zero) }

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

    val registeredTotal = (barrioStats?.registeredCount ?: 1L).coerceAtLeast(1L)
    val activeNearbyAlerts = alerts.filter {
        it.isAlertActive && GeoUtils.isWithinFiveBlocks(profile.latitude, profile.longitude, it.latitude, it.longitude)
    }

    val mapPins = remember(alerts, reports) {
        val alertPins = alerts.take(15).map { alert ->
            MapPinItem(
                id = alert.id,
                title = "Pánico · ${alert.typeEnum.shortLabel}",
                subtitle = "${alert.senderName} · ${alert.senderAddress}",
                lat = alert.latitude,
                lng = alert.longitude,
                isAlert = true,
                isOpen = alert.isAlertActive,
                alertRef = alert
            )
        }
        val reportPins = reports.take(20).map { rep ->
            MapPinItem(
                id = rep.id,
                title = rep.categoryEnum.label,
                subtitle = "${rep.locationLabel} · ${rep.confirmCount} conf.",
                lat = rep.latitude,
                lng = rep.longitude,
                isAlert = false,
                isOpen = rep.status == "OPEN"
            )
        }
        alertPins + reportPins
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
                    text = "${profile.municipality} · ${trafficLightStatus.subtitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Banner si hay alerta activa dentro de las 5 cuadras
        if (activeNearbyAlerts.isNotEmpty()) {
            val topAlert = activeNearbyAlerts.first()
            val dist = GeoUtils.distanceMeters(profile.latitude, profile.longitude, topAlert.latitude, topAlert.longitude)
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
                            text = "ALERTA ACTIVA A ${GeoUtils.formatDistanceAndBlocks(dist).uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${topAlert.senderName} · ${topAlert.senderAddress}",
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

        // 2. Mapa Semáforo Amplio del Barrio + Radio de 5 Cuadras
        Card(
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .testTag("barrio_traffic_map")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val pulseTransition = rememberInfiniteTransition(label = "radarPulse")
                val pulseFactor by pulseTransition.animateFloat(
                    initialValue = 0.85f,
                    targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1600),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse"
                )

                val metersPerPixelBase = 8.0 // ~2.2km visibles en todo el lienzo del barrio

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (mapScale * zoom).coerceIn(0.65f, 3.2f)
                                mapScale = newScale
                                mapOffset = Offset(
                                    x = (mapOffset.x + pan.x).coerceIn(-350f, 350f),
                                    y = (mapOffset.y + pan.y).coerceIn(-350f, 350f)
                                )
                            }
                        }
                        .pointerInput(mapPins, mapScale, mapOffset) {
                            detectTapGestures { tapOffset ->
                                val center = Offset(size.width / 2f, size.height / 2f) + mapOffset
                                val pxPerMeter = (1f / metersPerPixelBase.toFloat()) * mapScale
                                val latFactor = 111_320.0
                                val lngFactor = 111_320.0 * cos(Math.toRadians(profile.latitude))

                                val hit = mapPins.firstOrNull { pin ->
                                    val dxMeters = (pin.lng - profile.longitude) * lngFactor
                                    val dyMeters = -(pin.lat - profile.latitude) * latFactor
                                    val pinPos = center + Offset(dxMeters.toFloat() * pxPerMeter, dyMeters.toFloat() * pxPerMeter)
                                    hypot((tapOffset.x - pinPos.x).toDouble(), (tapOffset.y - pinPos.y).toDouble()) <= 44.0
                                }
                                selectedPin = hit
                            }
                        }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f) + mapOffset
                    val pxPerMeter = (1f / metersPerPixelBase.toFloat()) * mapScale
                    val latFactor = 111_320.0
                    val lngFactor = 111_320.0 * cos(Math.toRadians(profile.latitude))

                    // Fondo de cuadrícula de manzanas porteñas / bonaerenses (~110m por cuadra)
                    val blockPx = 110f * pxPerMeter
                    if (blockPx >= 8f) {
                        var gx = (center.x % blockPx) - blockPx
                        while (gx < size.width) {
                            drawLine(
                                color = NightOutline.copy(alpha = 0.42f),
                                start = Offset(gx, 0f),
                                end = Offset(gx, size.height),
                                strokeWidth = 1f
                            )
                            gx += blockPx
                        }
                        var gy = (center.y % blockPx) - blockPx
                        while (gy < size.height) {
                            drawLine(
                                color = NightOutline.copy(alpha = 0.42f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1f
                            )
                            gy += blockPx
                        }
                    }

                    // Manchas de calor semáforo del barrio amplio
                    val zoneColor = when (trafficLightStatus) {
                        TrafficLightStatus.GREEN -> SafeEmerald
                        TrafficLightStatus.ORANGE -> CautionAmber
                        TrafficLightStatus.RED -> PanicCrimson
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(zoneColor.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = (1100f * pxPerMeter).coerceAtLeast(80f)
                        ),
                        center = center,
                        radius = (1100f * pxPerMeter).coerceAtLeast(80f)
                    )

                    // Anillo de 5 cuadras a la redonda (~550m)
                    val radius5BlocksPx = (PANIC_RADIUS_METERS.toFloat() * pxPerMeter)
                    drawCircle(
                        color = CivicSky.copy(alpha = 0.10f),
                        radius = radius5BlocksPx,
                        center = center
                    )
                    drawCircle(
                        color = CivicSky.copy(alpha = 0.85f),
                        radius = radius5BlocksPx,
                        center = center,
                        style = Stroke(
                            width = 2.2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )

                    // Pines de reportes y alertas en todo el barrio
                    mapPins.forEach { pin ->
                        val dxMeters = (pin.lng - profile.longitude) * lngFactor
                        val dyMeters = -(pin.lat - profile.latitude) * latFactor
                        val pos = center + Offset(dxMeters.toFloat() * pxPerMeter, dyMeters.toFloat() * pxPerMeter)

                        val pinColor = when {
                            pin.isAlert && pin.isOpen -> PanicCrimson
                            pin.isAlert -> CautionAmber
                            pin.isOpen -> CautionAmber
                            else -> SafeEmerald
                        }
                        if (pin.isAlert && pin.isOpen) {
                            drawCircle(
                                color = PanicCrimson.copy(alpha = 0.28f),
                                radius = 26f * pulseFactor,
                                center = pos
                            )
                        }
                        drawCircle(
                            color = pinColor,
                            radius = if (pin.isAlert) 12f else 9f,
                            center = pos
                        )
                        drawCircle(
                            color = Color.White,
                            radius = if (pin.isAlert) 4.5f else 3f,
                            center = pos
                        )
                    }

                    // Pin central: Mi Domicilio
                    drawCircle(color = CivicSky.copy(alpha = 0.25f), radius = 18f, center = center)
                    drawCircle(color = CivicSky, radius = 8.5f, center = center)
                    drawCircle(color = NightCanvas, radius = 3.5f, center = center)
                }

                // Leyenda superior izquierda
                Surface(
                    color = NightCanvas.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Barrio ${profile.barrioName} · Anillo 5 cuadras (550m)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Controles de zoom derecha
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = NightCanvas.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column {
                            IconButton(
                                onClick = { mapScale = (mapScale * 1.25f).coerceAtMost(3.2f) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Acercar mapa", tint = Color.White)
                            }
                            IconButton(
                                onClick = { mapScale = (mapScale / 1.25f).coerceAtLeast(0.65f) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Alejar mapa", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    mapScale = 1f
                                    mapOffset = Offset.Zero
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Centrar en mi casa", tint = CivicSky)
                            }
                        }
                    }
                }

                // Chip inferior al tocar un pin
                selectedPin?.let { pin ->
                    val dist = GeoUtils.distanceMeters(profile.latitude, profile.longitude, pin.lat, pin.lng)
                    Surface(
                        color = NightCanvas.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pin.title} · ${GeoUtils.formatDistanceAndBlocks(dist)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pin.isAlert) PanicCrimson else CautionAmber
                                )
                                Text(
                                    text = pin.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                            if (pin.alertRef != null) {
                                TextButton(onClick = { onOpenAlert(pin.alertRef) }) {
                                    Text("Abrir")
                                }
                            } else {
                                TextButton(onClick = {
                                    EmergencyActions.openExternalMap(context, pin.lat, pin.lng, pin.title)
                                }) {
                                    Text("Maps")
                                }
                            }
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
                        text = if (profile.hasPlusAccess) "Notifica a 5 cuadras · ${selectedEmergencyType.label}" else "Función Plan Plus ($5.000 ARS/mes) · Toca para activar",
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
                                "${activeWalkSession.destinationLabel} · ${String.format("%02d:%02d", mins, secs)}"
                            } else {
                                "Temporizador de llegada segura para avisar a tu familia"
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
                    "Con tu Plan Vecino gratis recibís alertas dentro de 5 cuadras, ves el mapa semáforo y llamás rápido al 911/100/107. Para activar tu Botón de Pánico, reportar incidentes y usar Volviendo a Casa podés activar la prueba gratuita de 7 días o pasar a Plan Plus."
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
}
