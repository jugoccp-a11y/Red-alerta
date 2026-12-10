package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActiveZoneInfo
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.MAX_FREE_FAMILY_LINKS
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
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamiliaScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    familyLinks: List<FamilyLink>,
    familyLiveLocations: List<FamilyLiveLocation>,
    activeWalkSession: WalkSession?,
    walkRemainingSeconds: Long,
    showWalkSetupDialog: Boolean,
    isBusy: Boolean,
    onOpenWalkSetup: () -> Unit,
    onDismissWalkSetup: () -> Unit,
    onStartWalkSession: (
        destination: String,
        durationMinutes: Long,
        notifyName: String,
        transportType: String,
        transportLine: String,
        currentLocationLabel: String,
        currentLat: Double?,
        currentLng: Double?,
        liveLocationActive: Boolean
    ) -> Unit,
    onRefreshWalkLocation: (WalkSession) -> Unit,
    onMarkWalkArrived: (String) -> Unit,
    onRequestFamilyLink: (code: String, relationLabel: String) -> Unit,
    onAcceptFamilyLink: (String) -> Unit,
    onRemoveFamilyLink: (String) -> Unit,
    onGoToPlansTab: () -> Unit
) {
    val context = LocalContext.current
    val timeFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    val acceptedLinks = remember(familyLinks) { familyLinks.filter { it.isAccepted } }
    val incomingRequests = remember(familyLinks, profile.userId) {
        familyLinks.filter { it.isIncomingPendingFor(profile.userId) }
    }
    val outgoingPending = remember(familyLinks, profile.userId) {
        familyLinks.filter { it.status == "PENDING" && it.requesterUid == profile.userId }
    }

    var selectedRelativeUid by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(acceptedLinks, familyLiveLocations) {
        val current = selectedRelativeUid
        val validUids = acceptedLinks.map { it.relativeUid(profile.userId) }
        if (current == null || current !in validUids) {
            selectedRelativeUid = validUids.firstOrNull()
        }
    }

    var partnerCodeInput by remember { mutableStateOf("") }
    var relationLabelInput by remember { mutableStateOf("Familiar") }
    var selectedMapPin by remember { mutableStateOf<MapPinItem?>(null) }

    val selectedLink = acceptedLinks.firstOrNull { it.relativeUid(profile.userId) == selectedRelativeUid }
    val selectedLocation = familyLiveLocations.firstOrNull { it.userId == selectedRelativeUid }

    val reachedFreeLimit = !profile.hasPlusAccess && familyLinks.size >= MAX_FREE_FAMILY_LINKS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FamilyRestroom, contentDescription = null, tint = CivicSky, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Familia y Regreso Seguro", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Vinculá familiares dentro de la app para avisar 'Volviendo a Casa' y ver su recorrido en tiempo real.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. Modo Volviendo a Casa (avisando a tus familiares vinculados en la app)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (activeWalkSession != null) SafeEmerald else CivicSky.copy(alpha = 0.55f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = null,
                            tint = if (activeWalkSession != null) SafeEmerald else CivicSky
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Volviendo a Casa", style = MaterialTheme.typography.titleLarge)
                    }
                    if (activeWalkSession != null) {
                        val mins = walkRemainingSeconds / 60
                        val secs = walkRemainingSeconds % 60
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = CivicSky.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = activeWalkSession.transportLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CivicSky,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(color = SafeEmerald.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = if (activeWalkSession.liveLocationActive) "Compartiendo GPS a tu Familia" else "Temporizador activo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SafeEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                append("Destino: ${activeWalkSession.destinationLabel}")
                                if (activeWalkSession.currentLocationLabel.isNotBlank()) {
                                    append("\nDónde estás: ${activeWalkSession.currentLocationLabel}")
                                }
                                append("\nFamiliares avisados: ${acceptedLinks.size} enlazado(s) en la app")
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Tiempo restante: ${String.format("%02d:%02d", mins, secs)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SafeEmerald
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRefreshWalkLocation(activeWalkSession) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Actualizar GPS", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    EmergencyActions.shareWalkLiveLocation(context, profile.fullName, activeWalkSession)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Enviar link", maxLines = 1)
                            }
                        }
                        Button(
                            onClick = { onMarkWalkArrived(activeWalkSession.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("familia_walk_arrived_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ya llegué bien ✔ · Avisar Ok a mi Familia")
                        }
                    } else {
                        Text(
                            text = "Indicá si volvés en colectivo, tren o caminando. Tus familiares enlazados en Red Activa ven tu ubicación en tiempo real y reciben alerta automática si se cumple el tiempo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenWalkSetup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("familia_start_walk_button")
                        ) {
                            Text("Iniciar 'Volviendo a Casa'")
                        }
                    }
                }
            }
        }

        // 2. Solicitudes pendientes entrantes
        if (incomingRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Solicitudes de Familia pendientes",
                    style = MaterialTheme.typography.titleMedium,
                    color = CautionAmber
                )
            }
            items(incomingRequests, key = { it.id }) { req ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CautionAmber.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.requesterName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Quiere enlazarse como '${req.relationLabel}' para seguimiento mutuo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { onRemoveFamilyLink(req.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Rechazar solicitud", tint = PanicCrimson)
                            }
                            Button(
                                onClick = { onAcceptFamilyLink(req.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Aceptar")
                            }
                        }
                    }
                }
            }
        }

        // 3. Seguimiento en vivo de un familiar seleccionado + Mapa
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Mis Familiares (${acceptedLinks.size})",
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (acceptedLinks.isEmpty()) {
                        Text(
                            text = "Todavía no vinculaste familiares dentro de la app. Compartí tu Código Familiar abajo o ingresá el código de tu familiar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Quedan guardados siempre en esta lista. Tocá cualquiera para ver dónde está en tiempo real.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            acceptedLinks.forEach { link ->
                                val relUid = link.relativeUid(profile.userId)
                                val relName = link.relativeName(profile.userId)
                                val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
                                val isSelected = relUid == selectedRelativeUid
                                val (pillText, pillColor) = when (relLoc?.walkStatus) {
                                    "OVERDUE" -> "Tiempo cumplido (!)" to PanicCrimson
                                    "ACTIVE" -> "En viaje · ${relLoc.transportLabel.ifBlank { "En camino" }}" to SafeEmerald
                                    "ARRIVED" -> "Llegó bien ✔" to CivicSky
                                    else -> "Enlazado · Disponible" to MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    color = if (isSelected) CivicSky.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) CivicSky else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedRelativeUid = relUid }
                                        .testTag("family_member_card_$relUid")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "$relName · ${link.relationLabel}",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = relLoc?.locationLabel?.takeIf { it.isNotBlank() } ?: "Esperando señal GPS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = pillColor.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = pillText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = pillColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            IconButton(onClick = { onRemoveFamilyLink(link.id) }) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = "Quitar familiar",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedLink != null) {
                            val loc = selectedLocation
                            val relName = selectedLink.relativeName(profile.userId)
                            val statusText = when (loc?.walkStatus) {
                                "ACTIVE" -> "En camino (${loc.transportLabel.ifBlank { "En viaje" }}) hacia ${loc.destinationLabel}"
                                "OVERDUE" -> "Tiempo cumplido sin confirmar llegada (${loc.transportLabel})"
                                "ARRIVED" -> "Confirmó que llegó bien ✔"
                                else -> "Ubicación actual guardada en tiempo real"
                            }
                            val statusColor = when (loc?.walkStatus) {
                                "OVERDUE" -> PanicCrimson
                                "ACTIVE" -> SafeEmerald
                                "ARRIVED" -> CivicSky
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val updatedText = loc?.updatedAt?.toDate()?.let { timeFormatter.format(it) } ?: "Reciente"

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (loc?.walkStatus == "OVERDUE") {
                                            Icon(
                                                Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = PanicCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                        }
                                        Text(
                                            text = "Mapa en vivo: $relName",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Text(statusText, style = MaterialTheme.typography.bodyMedium, color = statusColor)
                                    if (loc != null && loc.locationLabel.isNotBlank()) {
                                        Text(
                                            text = "Zona: ${loc.locationLabel} · Act. $updatedText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (loc != null && loc.hasCoordinates) {
                                key(loc.userId) {
                                    val familyPin = MapPinItem(
                                        id = "family_${loc.userId}",
                                        title = "$relName · ${loc.transportLabel.ifBlank { "Familiar" }}",
                                        subtitle = loc.locationLabel.ifBlank { statusText },
                                        lat = loc.latitude,
                                        lng = loc.longitude,
                                        isAlert = loc.walkStatus == "OVERDUE",
                                        isOpen = true,
                                        isWalkLive = loc.walkStatus != "OVERDUE"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(250.dp)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    ) {
                                        BarrioStreetMap(
                                            homeLat = loc.latitude,
                                            homeLng = loc.longitude,
                                            barrioName = relName,
                                            trafficLightStatus = if (loc.walkStatus == "OVERDUE") TrafficLightStatus.RED else TrafficLightStatus.GREEN,
                                            mapPins = listOf(familyPin),
                                            selectedPin = selectedMapPin,
                                            onSelectPin = { selectedMapPin = it },
                                            onOpenAlert = {},
                                            onOpenExternalMap = { pin ->
                                                EmergencyActions.openExternalMap(context, pin.lat, pin.lng, pin.title)
                                            },
                                            onSaveHomeLocation = { _, _ -> },
                                            showHomePickerButton = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        EmergencyActions.openExternalMap(context, loc.latitude, loc.longitude, relName)
                                    },
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Abrir ubicación de $relName en Google Maps")
                                }
                            } else {
                                Text(
                                    text = "Cuando $relName abra la app o inicie 'Volviendo a Casa', su ubicación en vivo aparecerá en el mapa aquí.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (outgoingPending.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            outgoingPending.forEach { pending ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Solicitud enviada a ${pending.targetName} (esperando aceptación)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CivicSky,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onRemoveFamilyLink(pending.id) }) {
                                        Text("Cancelar", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Vincular un nuevo familiar por Código Familiar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CivicSky.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = CivicSky)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enlazar familiar dentro de la app", style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("TU CÓDIGO FAMILIAR", style = MaterialTheme.typography.labelSmall, color = CivicSky)
                                Text(
                                    text = profile.inviteCode.ifBlank { "RA-0000" },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            OutlinedButton(
                                onClick = { EmergencyActions.shareFamilyCode(context, profile.inviteCode, profile.fullName) }
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Compartir")
                            }
                        }
                    }

                    if (reachedFreeLimit) {
                        Text(
                            text = "El Plan Vecino gratuito permite hasta $MAX_FREE_FAMILY_LINKS familiares enlazados. Pasate a Plan Familia Plus ($1.900 ARS/mes) para agregar familiares ilimitados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CautionAmber
                        )
                        Button(
                            onClick = onGoToPlansTab,
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Ver Plan Familia Plus ($1.900/mes)")
                        }
                    } else {
                        OutlinedTextField(
                            value = partnerCodeInput,
                            onValueChange = { partnerCodeInput = it.uppercase().take(12) },
                            label = { Text("Código de tu familiar (ej. RA-4821)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("family_code_input")
                        )
                        OutlinedTextField(
                            value = relationLabelInput,
                            onValueChange = { if (it.length <= 24) relationLabelInput = it },
                            label = { Text("Vínculo (ej. Mamá, Pareja, Hijo/a)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onRequestFamilyLink(partnerCodeInput, relationLabelInput)
                                partnerCodeInput = ""
                            },
                            enabled = !isBusy && partnerCodeInput.trim().length >= 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_family_link_button")
                        ) {
                            Text("Enviar solicitud familiar")
                        }
                    }
                }
            }
        }
    }

    if (showWalkSetupDialog) {
        WalkSetupDialog(
            profile = profile,
            activeZone = activeZone,
            defaultNotifyName = acceptedLinks.joinToString(", ") { it.relativeName(profile.userId) }
                .ifBlank { profile.trustedContactName.ifBlank { "Mi Familia en Red Activa" } },
            onDismiss = onDismissWalkSetup,
            onConfirm = onStartWalkSession
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkSetupDialog(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    defaultNotifyName: String,
    onDismiss: () -> Unit,
    onConfirm: (
        destination: String,
        durationMinutes: Long,
        notifyName: String,
        transportType: String,
        transportLine: String,
        currentLocationLabel: String,
        currentLat: Double?,
        currentLng: Double?,
        liveLocationActive: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var transportType by remember { mutableStateOf("COLECTIVO") }
    var transportLine by remember { mutableStateOf("") }
    var currentLocationLabel by remember { mutableStateOf("${activeZone.barrioName}, ${activeZone.municipality}") }
    var currentLat by remember { mutableStateOf<Double?>(activeZone.centerLat) }
    var currentLng by remember { mutableStateOf<Double?>(activeZone.centerLng) }
    var destinationLabel by remember { mutableStateOf("Casa · ${profile.address}") }
    var durationMinutes by remember { mutableLongStateOf(25L) }
    var notifyName by remember { mutableStateOf(defaultNotifyName) }
    var liveLocationActive by remember { mutableStateOf(true) }
    var isDetectingGps by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Iniciar 'Volviendo a Casa'") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("¿En qué volvés?", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("COLECTIVO", "Colectivo", Icons.Filled.DirectionsBus),
                        Triple("TREN", "Tren", Icons.Filled.Train),
                        Triple("CAMINANDO", "A pie", Icons.AutoMirrored.Filled.DirectionsWalk),
                        Triple("OTRO", "Auto/Remís", Icons.Filled.DirectionsCar)
                    ).forEach { (key, label, icon) ->
                        FilterChip(
                            selected = transportType == key,
                            onClick = { transportType = key },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (transportType != "CAMINANDO") {
                    OutlinedTextField(
                        value = transportLine,
                        onValueChange = { if (it.length <= 60) transportLine = it },
                        label = {
                            Text(
                                when (transportType) {
                                    "COLECTIVO" -> "¿Qué línea? (ej. 501, 203, 57)"
                                    "TREN" -> "¿Qué línea/estación? (ej. Tren Sarmiento)"
                                    else -> "Vehículo / patente / app (opcional)"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = currentLocationLabel,
                    onValueChange = { if (it.length <= 120) currentLocationLabel = it },
                    label = { Text("¿Dónde estás ahora? (parada, calle, estación)") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (!isDetectingGps) {
                                    scope.launch {
                                        isDetectingGps = true
                                        val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
                                        isDetectingGps = false
                                        if (fix != null) {
                                            currentLat = fix.latitude
                                            currentLng = fix.longitude
                                            currentLocationLabel = fix.addressLabel
                                                ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Filled.MyLocation,
                                contentDescription = "Detectar ubicación actual",
                                tint = if (isDetectingGps) CautionAmber else SafeEmerald
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = destinationLabel,
                    onValueChange = { if (it.length <= 100) destinationLabel = it },
                    label = { Text("Destino") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notifyName,
                    onValueChange = { if (it.length <= 60) notifyName = it },
                    label = { Text("Familiares notificados en la app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tiempo estimado:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10L, 15L, 25L, 40L, 60L).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Compartir GPS en vivo con mi Familia",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = liveLocationActive,
                        onCheckedChange = { liveLocationActive = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (destinationLabel.trim().length >= 2) {
                        onConfirm(
                            destinationLabel,
                            durationMinutes,
                            notifyName,
                            transportType,
                            transportLine,
                            currentLocationLabel,
                            currentLat,
                            currentLng,
                            liveLocationActive
                        )
                        onDismiss()
                    }
                }
            ) {
                Text("Activar seguimiento")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
