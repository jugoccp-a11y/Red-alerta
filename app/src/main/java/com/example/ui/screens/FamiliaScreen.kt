package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActiveZoneInfo
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.FamilyQuickMessage
import com.example.data.MAX_FREE_FAMILY_LINKS
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.components.BarrioStreetMap
import com.example.ui.components.MapPinItem
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val QUICK_CHAT_PRESETS = listOf(
    "Estoy saliendo del colegio",
    "Saliendo del trabajo / facultad",
    "Tomando el colectivo",
    "Subiendo al tren",
    "Esperando en la parada",
    "Voy en camino",
    "Demorado 10 min por tránsito",
    "Llegué a destino bien",
    "Pasando por zona oscura",
    "Llamame cuando puedas",
    "Necesito que me mires en el mapa"
)

private fun resolvedRelativeName(link: FamilyLink, myUid: String, myName: String): String {
    val candidate = link.relativeName(myUid).trim()
    if (candidate.isNotBlank() && !candidate.equals(myName.trim(), ignoreCase = true)) {
        return candidate
    }
    val alternate = listOf(link.requesterName, link.targetName)
        .map { it.trim() }
        .firstOrNull { it.isNotBlank() && !it.equals(myName.trim(), ignoreCase = true) }
    return alternate ?: link.relationLabel.ifBlank { "Familiar" }
}

@Composable
fun FamiliaScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    familyLinks: List<FamilyLink>,
    familyLiveLocations: List<FamilyLiveLocation>,
    activeWalkSession: WalkSession?,
    walkRemainingSeconds: Long,
    showWalkSetupDialog: Boolean,
    quickChatLink: FamilyLink?,
    quickChatMessages: List<FamilyQuickMessage>,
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
        liveLocationActive: Boolean,
        targetRelativeUid: String
    ) -> Unit,
    onRefreshWalkLocation: (WalkSession) -> Unit,
    onMarkWalkArrived: (String) -> Unit,
    onRequestFamilyLink: (code: String, relationLabel: String) -> Unit,
    onAcceptFamilyLink: (String) -> Unit,
    onRemoveFamilyLink: (String) -> Unit,
    onToggleShareLiveLocation: (FamilyLink) -> Unit,
    onRequestLiveLocation: (FamilyLink) -> Unit,
    onRespondLiveLocationRequest: (FamilyLink, Boolean) -> Unit,
    onOpenQuickChat: (FamilyLink) -> Unit,
    onDismissQuickChat: () -> Unit,
    onSendQuickChatMessage: (FamilyLink, String, Boolean) -> Unit,
    onAcknowledgeArrivalOkAndCloseChat: (FamilyLink) -> Unit,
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
    val incomingLocationRequests = remember(acceptedLinks, profile.userId) {
        acceptedLinks.filter { it.isLocationRequestedFromMe(profile.userId) }
    }
    val awaitingArrivalOkLinks = remember(acceptedLinks, profile.userId) {
        acceptedLinks.filter { it.isAwaitingMyOk(profile.userId) }
    }

    var showAddFamilyDialog by remember { mutableStateOf(false) }
    var expandedMenuLinkId by remember { mutableStateOf<String?>(null) }
    var liveMapLinkId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteLink by remember { mutableStateOf<FamilyLink?>(null) }
    var walkTargetLink by remember { mutableStateOf<FamilyLink?>(null) }
    var avatarTargetLinkId by remember { mutableStateOf<String?>(null) }
    var avatarVersion by remember { mutableIntStateOf(0) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val linkId = avatarTargetLinkId
        if (uri != null && !linkId.isNullOrBlank()) {
            if (EmergencyActions.saveFamilyAvatar(context, linkId, uri)) {
                avatarVersion += 1
            }
        }
        avatarTargetLinkId = null
    }

    val liveMapLink = remember(liveMapLinkId, acceptedLinks) {
        liveMapLinkId?.let { id -> acceptedLinks.firstOrNull { it.id == id } }
    }
    val reachedFreeLimit = !profile.hasPlusAccess && familyLinks.size >= MAX_FREE_FAMILY_LINKS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera limpia con acceso compacto para agregar un familiar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FamilyRestroom,
                    contentDescription = null,
                    tint = CivicSky,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mis Familiares (${acceptedLinks.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Agenda guardada · Tocá un familiar para opciones o Regreso Seguro",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = { showAddFamilyDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 46.dp)
                    .testTag("open_add_family_dialog_button")
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar", maxLines = 1, softWrap = false)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Regreso Seguro en curso (activado desde el menú de algún familiar)
            if (activeWalkSession != null) {
                item(key = "active_walk_card") {
                    val mins = walkRemainingSeconds / 60
                    val secs = walkRemainingSeconds % 60
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SafeEmerald.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, SafeEmerald, RoundedCornerShape(16.dp))
                            .testTag("active_walk_banner")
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
                                Text(
                                    text = "Regreso Seguro · ${activeWalkSession.notifyTargetName}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SafeEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format("%02d:%02d", mins, secs),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "${activeWalkSession.transportLabel} · Destino: ${activeWalkSession.destinationLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeWalkSession.currentLocationLabel.isNotBlank()) {
                                Text(
                                    text = "Ubicación actual: ${activeWalkSession.currentLocationLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CivicSky
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRefreshWalkLocation(activeWalkSession) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("GPS", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { EmergencyActions.shareWalkLiveLocation(context, profile.fullName, activeWalkSession) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Enviar", maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = { onMarkWalkArrived(activeWalkSession.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .defaultMinSize(minHeight = 46.dp)
                                        .testTag("family_walk_arrived_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Llegué ✔", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            // Confirmaciones de llegada pendientes de OK
            if (awaitingArrivalOkLinks.isNotEmpty()) {
                items(awaitingArrivalOkLinks, key = { "arrival_ok_${it.id}" }) { link ->
                    val relName = link.quickChatArrivalFromName
                        .takeIf { it.isNotBlank() && !it.equals(profile.fullName, ignoreCase = true) }
                        ?: resolvedRelativeName(link, profile.userId, profile.fullName)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SafeEmerald.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, SafeEmerald, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "\u2714\uFE0F $relName ya llegó a casa",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SafeEmerald
                                )
                                Text(
                                    text = "Confirmá OK para cerrar el aviso.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = { onAcknowledgeArrivalOkAndCloseChat(link) },
                                colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 46.dp)
                                    .testTag("banner_arrival_ok_${link.id}")
                            ) {
                                Text("OK", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Solicitudes entrantes de geolocalización en tiempo real
            if (incomingLocationRequests.isNotEmpty()) {
                items(incomingLocationRequests, key = { "loc_req_${it.id}" }) { link ->
                    val requesterName = link.locationRequestFromName
                        .takeIf { it.isNotBlank() && !it.equals(profile.fullName, ignoreCase = true) }
                        ?: resolvedRelativeName(link, profile.userId, profile.fullName)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CivicSky.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, CivicSky, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "\uD83D\uDCCD $requesterName solicita tu geolocalización en tiempo real",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRespondLiveLocationRequest(link, false) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Rechazar")
                                }
                                Button(
                                    onClick = { onRespondLiveLocationRequest(link, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Compartir GPS")
                                }
                            }
                        }
                    }
                }
            }

            // Solicitudes entrantes de vínculo familiar
            if (incomingRequests.isNotEmpty()) {
                items(incomingRequests, key = { "link_req_${it.id}" }) { req ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CautionAmber.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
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
                                    text = "Quiere agregarse como '${req.relationLabel}'.",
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

            // Lista principal: ÚNICAMENTE los familiares agregados
            if (acceptedLinks.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FamilyRestroom,
                                contentDescription = null,
                                tint = CivicSky,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Todavía no tenés familiares en tu agenda",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Agregá a tu familia con su Código Familiar. Quedan guardados siempre en esta lista.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showAddFamilyDialog = true },
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Agregar primer familiar")
                            }
                        }
                    }
                }
            } else {
                items(acceptedLinks, key = { it.id }) { link ->
                    val relUid = link.relativeUid(profile.userId)
                    val relName = resolvedRelativeName(link, profile.userId, profile.fullName)
                    val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
                    val iAmSharingToRel = link.isSharingLiveBy(profile.userId)
                    val relIsSharingToMe = link.isSharingLiveBy(relUid) || (relLoc?.liveLocationActive == true && relLoc.hasCoordinates)
                    val menuExpanded = expandedMenuLinkId == link.id
                    val avatarBitmap = remember(link.id, avatarVersion) {
                        EmergencyActions.loadFamilyAvatarBitmap(context, link.id)?.asImageBitmap()
                    }

                    Box {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (relIsSharingToMe) SafeEmerald.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { expandedMenuLinkId = link.id }
                                .testTag("family_member_card_$relUid")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(CivicSky.copy(alpha = 0.16f))
                                            .border(1.dp, CivicSky.copy(alpha = 0.45f), CircleShape)
                                            .clickable {
                                                avatarTargetLinkId = link.id
                                                avatarPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("family_avatar_$relUid"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap,
                                                contentDescription = "Foto de $relName",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = relName.take(1).uppercase().ifBlank { "F" },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = CivicSky
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = relName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (iAmSharingToRel) {
                                            Text(
                                                text = "${link.relationLabel} · Compartiendo tu GPS en vivo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SafeEmerald
                                            )
                                        } else if (relIsSharingToMe) {
                                            Text(
                                                text = relLoc?.locationLabel?.takeIf { it.isNotBlank() }
                                                    ?: "${link.relationLabel} · Compartiendo ubicación en vivo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SafeEmerald
                                            )
                                        } else {
                                            Text(
                                                text = "${link.relationLabel} · Tocá para acciones o foto",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (relIsSharingToMe && relLoc != null && relLoc.hasCoordinates) {
                                        Surface(
                                            color = SafeEmerald.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .clickable { liveMapLinkId = link.id }
                                                .testTag("view_live_map_$relUid")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = "Ver mapa en vivo",
                                                    tint = SafeEmerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Ver mapa",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = SafeEmerald,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { expandedMenuLinkId = link.id },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("family_menu_button_$relUid")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = "Opciones de $relName",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Menú de acciones del familiar (incluye Regreso Seguro dirigido, Chat rápido y Foto local)
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { expandedMenuLinkId = null }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (iAmSharingToRel) {
                                            "Detener geolocalización en tiempo real"
                                        } else {
                                            "Enviar geolocalización en tiempo real"
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.ShareLocation,
                                        contentDescription = null,
                                        tint = if (iAmSharingToRel) CautionAmber else SafeEmerald
                                    )
                                },
                                onClick = {
                                    expandedMenuLinkId = null
                                    onToggleShareLiveLocation(link)
                                },
                                modifier = Modifier.testTag("menu_send_live_geo_$relUid")
                            )
                            DropdownMenuItem(
                                text = { Text("Solicitar geolocalización en tiempo real") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.MyLocation,
                                        contentDescription = null,
                                        tint = CivicSky
                                    )
                                },
                                onClick = {
                                    expandedMenuLinkId = null
                                    onRequestLiveLocation(link)
                                },
                                modifier = Modifier.testTag("menu_request_live_geo_$relUid")
                            )
                            DropdownMenuItem(
                                text = { Text("Regreso Seguro (avisar a $relName)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                        contentDescription = null,
                                        tint = SafeEmerald
                                    )
                                },
                                onClick = {
                                    expandedMenuLinkId = null
                                    walkTargetLink = link
                                    onOpenWalkSetup()
                                },
                                modifier = Modifier.testTag("menu_walk_safe_$relUid")
                            )
                            DropdownMenuItem(
                                text = { Text("Chat rápido") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = CivicSky
                                    )
                                },
                                onClick = {
                                    expandedMenuLinkId = null
                                    onOpenQuickChat(link)
                                },
                                modifier = Modifier.testTag("menu_quick_chat_$relUid")
                            )
                            DropdownMenuItem(
                                text = { Text(if (avatarBitmap != null) "Cambiar foto del contacto" else "Agregar foto del contacto") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AddAPhoto,
                                        contentDescription = null,
                                        tint = CivicSky
                                    )
                                },
                                onClick = {
                                    expandedMenuLinkId = null
                                    avatarTargetLinkId = link.id
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("menu_change_photo_$relUid")
                            )
                            if (avatarBitmap != null) {
                                DropdownMenuItem(
                                    text = { Text("Quitar foto del contacto") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = null,
                                            tint = CautionAmber
                                        )
                                    },
                                    onClick = {
                                        expandedMenuLinkId = null
                                        EmergencyActions.deleteFamilyAvatar(context, link.id)
                                        avatarVersion += 1
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Eliminar de la lista de familiares",
                                        color = PanicCrimson
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = PanicCrimson
                                    )
                                },
                                onClick = {
                                    expandedMenuLinkId = null
                                    pendingDeleteLink = link
                                },
                                modifier = Modifier.testTag("menu_remove_family_$relUid")
                            )
                        }
                    }
                }
            }

            // Solicitudes salientes en curso (solo si hay)
            if (outgoingPending.isNotEmpty()) {
                items(outgoingPending, key = { "out_${it.id}" }) { pending ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Solicitud enviada a ${pending.targetName} (pendiente)",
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

    // Diálogo para agregar un nuevo familiar por código
    if (showAddFamilyDialog) {
        AddFamilyDialog(
            profile = profile,
            reachedFreeLimit = reachedFreeLimit,
            isBusy = isBusy,
            onDismiss = { showAddFamilyDialog = false },
            onRequestLink = { code, relation ->
                onRequestFamilyLink(code, relation)
                showAddFamilyDialog = false
            },
            onGoToPlans = {
                showAddFamilyDialog = false
                onGoToPlansTab()
            }
        )
    }

    // Mapa continuo en tiempo real dentro de la app para el familiar que comparte ubicación
    if (liveMapLink != null) {
        val relUid = liveMapLink.relativeUid(profile.userId)
        val relName = resolvedRelativeName(liveMapLink, profile.userId, profile.fullName)
        val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
        LiveFamilyMapDialog(
            relativeName = relName,
            location = relLoc,
            timeFormatter = timeFormatter,
            onDismiss = { liveMapLinkId = null }
        )
    }

    // Chat rápido únicamente por botones predefinidos (sin teclado ni campo de texto libre)
    if (quickChatLink != null) {
        QuickChatDialog(
            profile = profile,
            link = quickChatLink,
            messages = quickChatMessages,
            timeFormatter = timeFormatter,
            onDismiss = onDismissQuickChat,
            onSendPreset = { text, isArrivedSafe ->
                onSendQuickChatMessage(quickChatLink, text, isArrivedSafe)
            },
            onAcknowledgeOkAndClose = {
                onAcknowledgeArrivalOkAndCloseChat(quickChatLink)
            }
        )
    }

    // Confirmación antes de eliminar un familiar de la agenda guardada
    if (pendingDeleteLink != null) {
        val target = pendingDeleteLink!!
        val targetName = resolvedRelativeName(target, profile.userId, profile.fullName)
        AlertDialog(
            onDismissRequest = { pendingDeleteLink = null },
            title = { Text("¿Eliminar a $targetName?") },
            text = { Text("Dejará de estar en tu agenda de familiares y se detendrá el intercambio de ubicación.") },
            confirmButton = {
                Button(
                    onClick = {
                        EmergencyActions.deleteFamilyAvatar(context, target.id)
                        onRemoveFamilyLink(target.id)
                        pendingDeleteLink = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PanicCrimson, contentColor = Color.White)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLink = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showWalkSetupDialog) {
        val targetLink = walkTargetLink
        val targetRelUid = targetLink?.relativeUid(profile.userId).orEmpty()
        val defaultNotifyName = targetLink?.let { resolvedRelativeName(it, profile.userId, profile.fullName) }
            ?: acceptedLinks.joinToString(", ") { resolvedRelativeName(it, profile.userId, profile.fullName) }
                .ifBlank { profile.trustedContactName.ifBlank { "Mi Familia en Red Activa" } }
        WalkSetupDialog(
            profile = profile,
            activeZone = activeZone,
            defaultNotifyName = defaultNotifyName,
            onDismiss = {
                walkTargetLink = null
                onDismissWalkSetup()
            },
            onConfirm = { dest, mins, notifyName, tType, tLine, locLabel, lat, lng, liveActive ->
                onStartWalkSession(dest, mins, notifyName, tType, tLine, locLabel, lat, lng, liveActive, targetRelUid)
                walkTargetLink = null
            }
        )
    }
}

@Composable
private fun AddFamilyDialog(
    profile: UserProfile,
    reachedFreeLimit: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRequestLink: (code: String, relationLabel: String) -> Unit,
    onGoToPlans: () -> Unit
) {
    val context = LocalContext.current
    var partnerCodeInput by remember { mutableStateOf("") }
    var relationLabelInput by remember { mutableStateOf("Familiar") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar familiar") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                }
            }
        },
        confirmButton = {
            if (reachedFreeLimit) {
                Button(onClick = onGoToPlans) {
                    Text("Ver Plan Plus")
                }
            } else {
                Button(
                    onClick = { onRequestLink(partnerCodeInput, relationLabelInput) },
                    enabled = !isBusy && partnerCodeInput.trim().length >= 4,
                    modifier = Modifier.testTag("request_family_link_button")
                ) {
                    Text("Enviar solicitud")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun LiveFamilyMapDialog(
    relativeName: String,
    location: FamilyLiveLocation?,
    timeFormatter: SimpleDateFormat,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPin by remember { mutableStateOf<MapPinItem?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NightCanvas)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ubicación en tiempo real",
                        style = MaterialTheme.typography.labelMedium,
                        color = SafeEmerald
                    )
                    Text(
                        text = relativeName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    if (location != null) {
                        val updatedText = location.updatedAt?.toDate()?.let { timeFormatter.format(it) } ?: "En vivo"
                        Text(
                            text = "${location.locationLabel.ifBlank { "Señal GPS activa" }} · Act. $updatedText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar mapa")
                }
            }

            if (location != null && location.hasCoordinates) {
                key(location.userId) {
                    val pin = MapPinItem(
                        id = "live_${location.userId}",
                        title = relativeName,
                        subtitle = location.locationLabel.ifBlank { "Ubicación en tiempo real" },
                        lat = location.latitude,
                        lng = location.longitude,
                        isAlert = false,
                        isOpen = true,
                        isWalkLive = true
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        BarrioStreetMap(
                            homeLat = location.latitude,
                            homeLng = location.longitude,
                            barrioName = relativeName,
                            trafficLightStatus = TrafficLightStatus.GREEN,
                            mapPins = listOf(pin),
                            selectedPin = selectedPin,
                            onSelectPin = { selectedPin = it },
                            onOpenAlert = {},
                            onOpenExternalMap = { p ->
                                EmergencyActions.openExternalMap(context, p.lat, p.lng, p.title)
                            },
                            onSaveHomeLocation = { _, _ -> },
                            liveGpsLat = location.latitude,
                            liveGpsLng = location.longitude,
                            showHomePickerButton = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        EmergencyActions.openExternalMap(context, location.latitude, location.longitude, relativeName)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir en Google Maps")
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Esperando señal GPS en tiempo real de $relativeName...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickChatDialog(
    profile: UserProfile,
    link: FamilyLink,
    messages: List<FamilyQuickMessage>,
    timeFormatter: SimpleDateFormat,
    onDismiss: () -> Unit,
    onSendPreset: (text: String, isArrivedSafe: Boolean) -> Unit,
    onAcknowledgeOkAndClose: () -> Unit
) {
    val relName = resolvedRelativeName(link, profile.userId, profile.fullName)
    val awaitingMyOk = link.isAwaitingMyOk(profile.userId)
    val iSentArrived = link.quickChatAwaitingOkUid == profile.userId
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(NightCanvas)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            val isCompactHeight = maxHeight < 460.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Cabecera segura respecto a statusBar y notch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat rápido · ${link.relationLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CivicSky
                        )
                        Text(
                            text = relName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar chat rápido")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Historial desplazable con peso flexible para no tapar nunca el botón inferior
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Avisos instantáneos en 1 toque",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Deslizá los mensajes predefinidos abajo y elegí cómo vas viajando. Cuando toques 'Ya llegué a casa' y $relName confirme OK, el chat y tu regreso activo se cierran limpios.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(messages, key = { it.id.ifBlank { "${it.userId}_${it.text}_${it.sessionEpoch}" } }) { msg ->
                            val isMine = msg.userId == profile.userId
                            val isArrivedMsg = msg.messageType == "ARRIVED_SAFE"
                            val ts = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "ahora"
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Surface(
                                    color = when {
                                        isArrivedMsg -> SafeEmerald.copy(alpha = 0.2f)
                                        isMine -> CivicSky.copy(alpha = 0.18f)
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .border(
                                            width = 1.dp,
                                            color = if (isArrivedMsg) SafeEmerald else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        Text(
                                            text = "${if (isMine) "Vos" else msg.senderName} · $ts",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isArrivedMsg) SafeEmerald else CivicSky
                                        )
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (isArrivedMsg) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Panel inferior compacto y siempre visible (franja horizontal + botón verde anclado)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (awaitingMyOk) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SafeEmerald.copy(alpha = 0.18f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, SafeEmerald, RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val senderLabel = link.quickChatArrivalFromName
                                        .takeIf { it.isNotBlank() && !it.equals(profile.fullName, ignoreCase = true) }
                                        ?: relName
                                    Text(
                                        text = "\u2714\uFE0F $senderLabel avisó que ya llegó a casa",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SafeEmerald
                                    )
                                    Button(
                                        onClick = onAcknowledgeOkAndClose,
                                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("quick_chat_ok_button")
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("OK · Cerrar aviso", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        } else if (iSentArrived) {
                            Text(
                                text = "Ya avisaste que llegaste a casa. Esperando el OK de $relName...",
                                style = MaterialTheme.typography.labelMedium,
                                color = SafeEmerald
                            )
                        }

                        if (!isCompactHeight) {
                            val columns = remember { QUICK_CHAT_PRESETS.chunked(2) }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(columns) { pair ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pair.forEach { preset ->
                                            OutlinedButton(
                                                onClick = { onSendPreset(preset, false) },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.height(42.dp)
                                            ) {
                                                Text(
                                                    text = preset,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(QUICK_CHAT_PRESETS) { preset ->
                                    OutlinedButton(
                                        onClick = { onSendPreset(preset, false) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onSendPreset("Ya llegué a casa", true) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("quick_chat_arrived_home_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ya llegué a casa",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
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
        title = { Text("Regreso Seguro · Avisando a $defaultNotifyName") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
