package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveZoneInfo
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.FamilyQuickMessage
import com.example.data.DEFAULT_PLUS_ARS
import com.example.data.GeoUtils
import com.example.data.HabitualSafeZone
import com.example.data.MAX_FREE_FAMILY_LINKS
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.data.resolveEffectivePlan
import com.example.ui.components.BarrioStreetMap
import com.example.ui.components.FeatureGuideBottomSheet
import com.example.ui.components.FeatureGuideEntry
import com.example.ui.components.HelpPillButton
import com.example.ui.components.MapPinItem
import com.example.ui.components.PlanCountdownPill
import com.example.ui.components.PlusUpsellDialog
import com.example.ui.components.PlusUpsellReason
import com.example.ui.components.ShieldSectionCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.FamilySafetyPrefs
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_CHAT_TRAVEL_PRESETS = listOf(
    "Estoy saliendo del colegio",
    "Saliendo del trabajo / facultad",
    "Tomando el colectivo",
    "Subiendo al tren",
    "Esperando en la parada",
    "Voy en camino",
    "Demorado 10 min por tránsito"
)

private val QUICK_CHAT_STATUS_PRESETS = listOf(
    "Estoy bien ✔",
    "Llegué a destino bien",
    "Pasando por zona oscura",
    "Llamame cuando puedas",
    "Necesito que me mires en el mapa"
)

fun resolvedRelativeName(link: FamilyLink, myUid: String, myName: String): String {
    val candidate = link.relativeName(myUid).trim()
    if (candidate.isNotBlank() && !candidate.equals(myName.trim(), ignoreCase = true)) {
        return candidate
    }
    val alternate = listOf(link.requesterName, link.targetName)
        .map { it.trim() }
        .firstOrNull { it.isNotBlank() && !it.equals(myName.trim(), ignoreCase = true) }
    return alternate ?: link.relationLabel.ifBlank { "Familiar" }
}

private fun resolvedInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "F"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamiliaScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    familyLinks: List<FamilyLink>,
    familyLiveLocations: List<FamilyLiveLocation>,
    activeWalkSession: WalkSession?,
    walkRemainingSeconds: Long,
    walkPreWarningSeconds: Long?,
    habitualZones: List<HabitualSafeZone>,
    showWalkSetupDialog: Boolean,
    isBusy: Boolean,
    isSendingFamilyRequest: Boolean = false,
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
    onExtendWalkSession: (sessionId: String, currentDurationMinutes: Long) -> Unit,
    onMarkWalkArrived: (String) -> Unit,
    onSendSafeCheckIn: (targetName: String?) -> Unit,
    onAddHabitualZone: (name: String, addressLabel: String, lat: Double, lng: Double, radiusMeters: Double) -> Unit,
    onToggleHabitualZone: (zoneId: String, enabled: Boolean) -> Unit,
    onDeleteHabitualZone: (zoneId: String) -> Unit,
    onRequestFamilyLink: (code: String, relationLabel: String) -> Unit,
    onAcceptFamilyLink: (String) -> Unit,
    onRemoveFamilyLink: (String) -> Unit,
    onUpdateFamilyRelation: (linkId: String, relationLabel: String) -> Unit = { _, _ -> },
    onStopLiveConnection: (FamilyLink) -> Unit = {},
    onToggleShareLiveLocation: (FamilyLink) -> Unit,
    onRequestLiveLocation: (FamilyLink) -> Unit,
    onRespondLiveLocationRequest: (FamilyLink, Boolean) -> Unit,
    onOpenQuickChat: (FamilyLink) -> Unit,
    onOpenLiveFamilyMap: (FamilyLink) -> Unit,
    onOpenRelativeZones: (FamilyLink) -> Unit = {},
    relativeHabitualZonesCountByLink: Map<String, Int> = emptyMap(),
    onAcknowledgeArrivalOkAndCloseChat: (FamilyLink) -> Unit,
    onGoToPlansTab: () -> Unit,
    updateUrl: String = "",
    plusMonthlyArs: Long = DEFAULT_PLUS_ARS,
    onStartMeetupEnCamino: (link: FamilyLink, durationMinutes: Long, targetLat: Double?, targetLng: Double?) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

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
    var showAddZoneDialog by remember { mutableStateOf(false) }
    var actionSheetLinkId by remember { mutableStateOf<String?>(null) }
    var locationChoiceLink by remember { mutableStateOf<FamilyLink?>(null) }
    var editRelationLink by remember { mutableStateOf<FamilyLink?>(null) }
    var pendingDeleteLink by remember { mutableStateOf<FamilyLink?>(null) }
    var walkTargetLink by remember { mutableStateOf<FamilyLink?>(null) }
    var meetupTargetLink by remember { mutableStateOf<FamilyLink?>(null) }
    var phonePromptState by remember { mutableStateOf<Pair<FamilyLink, Boolean>?>(null) } // Boolean = true -> WhatsApp, false -> Dial
    var localPhoneVersion by remember { mutableIntStateOf(0) }
    var avatarTargetLinkId by remember { mutableStateOf<String?>(null) }
    var avatarVersion by remember { mutableIntStateOf(0) }
    var showFamilyGuideSheet by remember { mutableStateOf(false) }
    var upsellReason by remember { mutableStateOf<PlusUpsellReason?>(null) }

    val familyGuideEntries = remember {
        listOf(
            FeatureGuideEntry(
                icon = Icons.Filled.PersonAdd,
                accent = CivicSky,
                title = "Agregar familiar por código",
                description = "Compartí tu Código Familiar o ingresá el de tu familiar. Una vez aceptado queda guardado para siempre en tu agenda."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.CheckCircle,
                accent = SafeEmerald,
                title = "Estoy bien (por contacto)",
                description = "Entrá al menú 'Más' de cada familiar para enviarle un aviso tranquilo individual confirmando que estás o llegaste bien."
            ),
            FeatureGuideEntry(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                accent = SafeEmerald,
                title = "Regreso Seguro (+10 min)",
                description = "Indicá destino, transporte y tiempo. Antes de cumplirse la hora suena un aviso previo para sumar +10 min o tocar 'Llegué ✔'."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.ShareLocation,
                accent = CivicSky,
                title = "GPS en vivo y batería",
                description = "Desde el menú de cada familiar enviás o pedís ubicación real, ves su batería y podés abrir el botón 'Ver mapa' en directo."
            ),
            FeatureGuideEntry(
                icon = Icons.AutoMirrored.Filled.Chat,
                accent = CivicSky,
                title = "Chat rápido y 'Ya llegué a casa'",
                description = "Enviá avisos en 1 toque ('Tomando el colectivo', 'Voy en camino') y al confirmar OK tu familiar se cierra limpio el viaje."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.Call,
                accent = SafeEmerald,
                title = "Llamar y WhatsApp directos",
                description = "Tocá cualquier familiar para abrir su menú y llamarlo por teléfono o escribirle por WhatsApp al instante."
            ),
            FeatureGuideEntry(
                icon = Icons.Filled.Home,
                accent = CautionAmber,
                title = "Zonas habituales automáticas",
                description = "Configurá Casa, Trabajo o Colegio: cuando entrás o salís de ese radio, la app avisa automáticamente a tus familiares."
            )
        )
    }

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

    val effectivePlan = remember(profile) { resolveEffectivePlan(profile) }
    val reachedFreeLimit = !effectivePlan.isPlusOrTrial && familyLinks.size >= MAX_FREE_FAMILY_LINKS

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
        // Cabecera limpia con ? Ayuda y Agregar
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
                        text = "Tu círculo cercano en un toque",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HelpPillButton(
                    onClick = { showFamilyGuideSheet = true },
                    testTag = "family_guide_toggle",
                    label = "?"
                )
                Button(
                    onClick = {
                        if (reachedFreeLimit) {
                            upsellReason = PlusUpsellReason.THIRD_RELATIVE
                        } else {
                            showAddFamilyDialog = true
                        }
                    },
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
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (effectivePlan.effectiveTier == com.example.data.PlanTier.TRIAL ||
            effectivePlan.isExpired ||
            (effectivePlan.effectiveTier == com.example.data.PlanTier.PLUS && effectivePlan.expiresAtMs > 0L)
        ) {
            PlanCountdownPill(
                plan = effectivePlan,
                plusMonthlyArs = plusMonthlyArs,
                onClick = onGoToPlansTab,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Regreso Seguro en curso (con alerta previa antes de OVERDUE y botón +10 min)
            if (activeWalkSession != null) {
                item(key = "active_walk_card") {
                    val mins = walkRemainingSeconds / 60
                    val secs = walkRemainingSeconds % 60
                    val isPreWarning = walkPreWarningSeconds != null
                    val accentColor = if (isPreWarning) CautionAmber else SafeEmerald
                    Card(
                        colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, accentColor, RoundedCornerShape(16.dp))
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
                                    text = if (activeWalkSession.isEnCamino) {
                                        "Voy en camino · ${activeWalkSession.notifyTargetName}"
                                    } else {
                                        "Regreso Seguro · ${activeWalkSession.notifyTargetName}"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accentColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format("%02d:%02d", mins, secs),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isPreWarning) {
                                Surface(
                                    color = CautionAmber.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "⏳ Aviso previo: si no llegaste, tocá '+10 min' antes de que suene alarma de demora.",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${activeWalkSession.transportLabel} · Destino: ${activeWalkSession.destinationLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeWalkSession.isEnCamino) {
                                val targetLive = familyLiveLocations.firstOrNull {
                                    it.userId == activeWalkSession.targetRelativeUid && it.hasCoordinates
                                }
                                val tLat = targetLive?.latitude ?: activeWalkSession.targetLat.takeIf { it != 0.0 }
                                val tLng = targetLive?.longitude ?: activeWalkSession.targetLng.takeIf { it != 0.0 }
                                val cLat = activeWalkSession.currentLat.takeIf { it != 0.0 } ?: activeZone.centerLat
                                val cLng = activeWalkSession.currentLng.takeIf { it != 0.0 } ?: activeZone.centerLng
                                if (tLat != null && tLng != null) {
                                    val remDist = GeoUtils.distanceMeters(cLat, cLng, tLat, tLng)
                                    Text(
                                        text = "Encuentro a ${GeoUtils.formatDistanceAndBlocks(remDist)} · Avisa automático al llegar (≤60 m)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = SafeEmerald
                                    )
                                }
                            }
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
                                    onClick = {
                                        onExtendWalkSession(activeWalkSession.id, activeWalkSession.durationMinutes)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("extend_walk_10m_button")
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+10 min", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { onRefreshWalkLocation(activeWalkSession) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(0.85f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("GPS", maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = { onMarkWalkArrived(activeWalkSession.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("family_walk_arrived_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Llegué ✔", maxLines = 1, softWrap = false)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    EmergencyActions.shareTripInvite(
                                        context = context,
                                        userName = profile.fullName,
                                        destinationLabel = activeWalkSession.destinationLabel,
                                        updateUrl = updateUrl
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("share_trip_invite_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = CivicSky, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Seguime en este viaje con RedActiva", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                color = MaterialTheme.colorScheme.onSurface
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

            // Lista principal: familiares agregados (con batería %, estado Estoy Bien / Zona segura, Llamar y WhatsApp)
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
                    val relInitials = remember(relName) { resolvedInitials(relName) }
                    val relPhone = remember(link, localPhoneVersion) {
                        link.relativePhone(profile.userId)
                            .ifBlank { FamilySafetyPrefs.getLocalRelativePhone(context, link.id) }
                    }
                    val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
                    val iAmSharingToRel = link.isSharingLiveBy(profile.userId)
                    val hasAuthorizedView = relLoc?.authorizedViewerUids?.contains(profile.userId) == true
                    val relIsSharingToMe = link.isSharingLiveBy(relUid) ||
                        (hasAuthorizedView && relLoc?.liveLocationActive == true && relLoc.hasCoordinates)
                    val isEnCaminoWithThisRel = activeWalkSession?.isEnCamino == true &&
                        activeWalkSession.targetRelativeUid == relUid
                    val isRelHeadingToMe = relLoc?.walkStatus == "ACTIVE" &&
                        relLoc.meetupMode &&
                        (relLoc.meetupTargetUid.isBlank() || relLoc.meetupTargetUid == profile.userId)
                    val isRelWalkActive = relLoc?.walkStatus == "ACTIVE"
                    val isLowBattery = relLoc != null && relLoc.batteryLevel in 0..14 && !relLoc.batteryCharging
                    val avatarBitmap = remember(link.id, avatarVersion) {
                        EmergencyActions.loadFamilyAvatarBitmap(context, link.id)?.asImageBitmap()
                    }

                    // Línea pasiva de ubicación/estado: 100% local a los datos recibidos (no envía notificaciones ni solicitudes)
                    val passiveLocationInfo = remember(
                        relLoc,
                        relIsSharingToMe,
                        isEnCaminoWithThisRel,
                        isRelHeadingToMe,
                        isRelWalkActive
                    ) {
                        val hasCheckIn = relLoc != null && relLoc.checkInText.isNotBlank() &&
                            relLoc.checkInAtMs >= relLoc.zoneEventAtMs
                        val hasZoneEvent = relLoc != null && relLoc.zoneEventText.isNotBlank()
                        val rawLocLabel = relLoc?.locationLabel?.trim().orEmpty()
                        when {
                            isRelHeadingToMe || isEnCaminoWithThisRel ->
                                Triple("En camino hacia vos", Icons.AutoMirrored.Filled.DirectionsWalk, CivicSky)
                            isRelWalkActive ->
                                Triple("Regreso Seguro activo", Icons.AutoMirrored.Filled.DirectionsWalk, CivicSky)
                            relIsSharingToMe && rawLocLabel.isNotBlank() -> {
                                val formatted = if (rawLocLabel.startsWith("En ", ignoreCase = true)) rawLocLabel else "En $rawLocLabel"
                                Triple(formatted, Icons.Filled.LocationOn, SafeEmerald)
                            }
                            relIsSharingToMe ->
                                Triple("Ubicación en vivo activa", Icons.Filled.LocationOn, CivicSky)
                            hasCheckIn -> {
                                val formattedTime = if (relLoc!!.checkInAtMs > 0L) {
                                    " · ${timeFormatter.format(Date(relLoc.checkInAtMs))}"
                                } else ""
                                Triple("${relLoc.checkInText}$formattedTime", Icons.Filled.CheckCircle, SafeEmerald)
                            }
                            hasZoneEvent ->
                                Triple(relLoc!!.zoneEventText, Icons.Filled.LocationOn, SafeEmerald)
                            else ->
                                Triple("Ubicación no compartida", Icons.Filled.LocationOff, null)
                        }
                    }

                    val hasCalmSafeStatus = passiveLocationInfo.third == SafeEmerald
                    val avatarAccent = when {
                        isLowBattery -> CautionAmber
                        isRelHeadingToMe || isEnCaminoWithThisRel || isRelWalkActive || relIsSharingToMe || iAmSharingToRel -> CivicSky
                        hasCalmSafeStatus -> SafeEmerald
                        else -> CivicSky
                    }
                    val cardBorderColor = when {
                        isLowBattery -> CautionAmber.copy(alpha = 0.65f)
                        relIsSharingToMe || isRelHeadingToMe || isEnCaminoWithThisRel -> CivicSky.copy(alpha = 0.55f)
                        hasCalmSafeStatus -> SafeEmerald.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.outline
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = cardBorderColor,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("family_member_card_$relUid")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. Encabezado humano: avatar con iniciales/foto + nombre + vínculo + batería siempre visible + 'Más'
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(avatarAccent.copy(alpha = 0.16f))
                                        .border(1.5.dp, avatarAccent.copy(alpha = 0.65f), CircleShape)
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
                                            text = relInitials,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = avatarAccent,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = relName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = link.relationLabel.ifBlank { "Familiar" },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        BatteryStatusBadge(
                                            level = relLoc?.batteryLevel ?: -1,
                                            charging = relLoc?.batteryCharging == true
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { actionSheetLinkId = link.id },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("family_menu_button_$relUid")
                                ) {
                                    Text(
                                        text = "Más",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "Más opciones de $relName",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // 2. Dónde está la persona (una sola línea calma, pasiva y sin notificar al otro)
                            val statusColor = passiveLocationInfo.third ?: MaterialTheme.colorScheme.onSurfaceVariant
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = passiveLocationInfo.second,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = passiveLocationInfo.first,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (passiveLocationInfo.third != null) FontWeight.Medium else FontWeight.Normal
                                        ),
                                        color = if (passiveLocationInfo.third != null) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // 3. Tres acciones diarias claras (48.dp mínimo, sin textos largos)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (relPhone.isNotBlank()) {
                                            EmergencyActions.dialPhoneNumber(context, relPhone)
                                        } else {
                                            phonePromptState = link to false
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("family_call_button_$relUid")
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Llamar", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (relPhone.isNotBlank()) {
                                            EmergencyActions.openWhatsAppChat(
                                                context = context,
                                                phone = relPhone,
                                                prefilledMessage = "Hola $relName, te escribo desde Red Activa."
                                            )
                                        } else {
                                            phonePromptState = link to true
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1.08f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("family_whatsapp_button_$relUid")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WhatsApp", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                }
                                if (relIsSharingToMe && relLoc != null && relLoc.hasCoordinates) {
                                    Button(
                                        onClick = { onOpenLiveFamilyMap(link) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1.08f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("view_live_map_$relUid")
                                    ) {
                                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Ver mapa",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { locationChoiceLink = link },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1.08f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("family_location_button_$relUid")
                                    ) {
                                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = CivicSky, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Ubicación", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Solicitudes salientes en curso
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

            // Zonas habituales automáticas (Casa, Trabajo, Colegio)
            item(key = "habitual_zones_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mis avisos automáticos por lugar",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Avisa a tu familia cuando vos entrás o salís de Casa, Trabajo o Colegio. (Para marcar lugares de un familiar, tocá 'Más' en su tarjeta.)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { showAddZoneDialog = true },
                                modifier = Modifier.testTag("add_habitual_zone_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Agregar")
                            }
                        }

                        if (habitualZones.isEmpty()) {
                            Text(
                                text = "Todavía no configuraste avisos propios.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            habitualZones.forEach { zone ->
                                val icon = when {
                                    zone.name.contains("casa", ignoreCase = true) -> Icons.Filled.Home
                                    zone.name.contains("trabajo", ignoreCase = true) -> Icons.Filled.Work
                                    zone.name.contains("cole", ignoreCase = true) ||
                                        zone.name.contains("escuela", ignoreCase = true) ||
                                        zone.name.contains("facultad", ignoreCase = true) -> Icons.Filled.School
                                    else -> Icons.Filled.LocationOn
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (zone.enabled) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${zone.name} (${zone.radiusMeters.toInt()} m)",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (zone.addressLabel.isNotBlank()) {
                                                Text(
                                                    text = zone.addressLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = zone.enabled,
                                            onCheckedChange = { onToggleHabitualZone(zone.id, it) }
                                        )
                                        IconButton(
                                            onClick = { onDeleteHabitualZone(zone.id) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Borrar zona ${zone.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
            isSending = isSendingFamilyRequest,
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

    // Diálogo suave de mejora a Plan Familia Plus (sin presiones ni bloqueos de emergencia)
    upsellReason?.let { reason ->
        PlusUpsellDialog(
            reason = reason,
            canClaimReferralTrial = !profile.referralTrialUsed,
            plusMonthlyArs = plusMonthlyArs,
            onInviteForTrial = {
                upsellReason = null
                EmergencyActions.shareFamilyCode(context, profile.inviteCode, profile.fullName)
            },
            onViewPlans = {
                upsellReason = null
                onGoToPlansTab()
            },
            onDismiss = { upsellReason = null }
        )
    }

    // Diálogo para crear zona habitual automática
    if (showAddZoneDialog) {
        AddHabitualZoneDialog(
            activeZone = activeZone,
            onDismiss = { showAddZoneDialog = false },
            onSaveZone = { name, addr, lat, lng, radius ->
                onAddHabitualZone(name, addr, lat, lng, radius)
                showAddZoneDialog = false
            }
        )
    }

    // Diálogo rápido si un familiar antiguo no tiene teléfono sincronizado aún
    if (phonePromptState != null) {
        val (targetLink, openWhatsAppAfter) = phonePromptState!!
        val relName = resolvedRelativeName(targetLink, profile.userId, profile.fullName)
        var manualPhone by remember(targetLink.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { phonePromptState = null },
            title = { Text("Teléfono de $relName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ingresá el celular de $relName una sola vez para llamarlo o escribirle por WhatsApp directo desde acá.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = manualPhone,
                        onValueChange = { if (it.length <= 25) manualPhone = it },
                        label = { Text("Ej. 11 5555-1234") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = manualPhone.filter { it.isDigit() }.length >= 6,
                    onClick = {
                        FamilySafetyPrefs.saveLocalRelativePhone(context, targetLink.id, manualPhone)
                        localPhoneVersion += 1
                        val saved = manualPhone
                        phonePromptState = null
                        if (openWhatsAppAfter) {
                            EmergencyActions.openWhatsAppChat(
                                context,
                                saved,
                                "Hola $relName, te escribo desde Red Activa."
                            )
                        } else {
                            EmergencyActions.dialPhoneNumber(context, saved)
                        }
                    }
                ) {
                    Text(if (openWhatsAppAfter) "Guardar y abrir WhatsApp" else "Guardar y llamar")
                }
            },
            dismissButton = {
                TextButton(onClick = { phonePromptState = null }) {
                    Text("Cancelar")
                }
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

    val sheetLink = remember(actionSheetLinkId, acceptedLinks) {
        actionSheetLinkId?.let { id -> acceptedLinks.firstOrNull { it.id == id } }
    }
    if (sheetLink != null) {
        val relUid = sheetLink.relativeUid(profile.userId)
        val relName = resolvedRelativeName(sheetLink, profile.userId, profile.fullName)
        val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
        val iAmSharingToRel = sheetLink.isSharingLiveBy(profile.userId)
        val relIsSharingToMe = sheetLink.isSharingLiveBy(relUid) ||
            (relLoc?.authorizedViewerUids?.contains(profile.userId) == true && relLoc.liveLocationActive && relLoc.hasCoordinates)
        val zonesForLinkCount = relativeHabitualZonesCountByLink[sheetLink.id] ?: 0
        FamilyActionsBottomSheet(
            relName = relName,
            relUid = relUid,
            relationLabel = sheetLink.relationLabel,
            hasActiveLiveConnection = iAmSharingToRel || relIsSharingToMe,
            zonesCount = zonesForLinkCount,
            onDismiss = { actionSheetLinkId = null },
            onOpenRelativeZones = {
                actionSheetLinkId = null
                if (!effectivePlan.isPlusOrTrial) {
                    upsellReason = PlusUpsellReason.RELATIVE_ZONES
                } else {
                    onOpenRelativeZones(sheetLink)
                }
            },
            onEditRelation = {
                actionSheetLinkId = null
                editRelationLink = sheetLink
            },
            onStopLiveConnection = {
                actionSheetLinkId = null
                onStopLiveConnection(sheetLink)
            },
            onDeleteRelative = {
                actionSheetLinkId = null
                pendingDeleteLink = sheetLink
            }
        )
    }

    // Diálogo contextual del botón 'Ubicación' (Enviar o Solicitar sin saturar la tarjeta)
    if (locationChoiceLink != null) {
        val target = locationChoiceLink!!
        val targetName = resolvedRelativeName(target, profile.userId, profile.fullName)
        val iAmSharing = target.isSharingLiveBy(profile.userId)
        AlertDialog(
            onDismissRequest = { locationChoiceLink = null },
            title = { Text("Ubicación con $targetName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Solo se comparte cuando vos o $targetName lo eligen. Mirar su tarjeta nunca envía avisos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            locationChoiceLink = null
                            if (!iAmSharing && !effectivePlan.isPlusOrTrial) {
                                upsellReason = PlusUpsellReason.LIVE_GPS_TRACKING
                            } else {
                                onToggleShareLiveLocation(target)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (iAmSharing) CautionAmber else SafeEmerald,
                            contentColor = NightCanvas
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("location_dialog_share_${target.id}")
                    ) {
                        Icon(Icons.Filled.ShareLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (iAmSharing) "Dejar de enviar mi ubicación" else "Enviar mi ubicación en vivo",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            locationChoiceLink = null
                            onRequestLiveLocation(target)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("location_dialog_request_${target.id}")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = CivicSky, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Solicitar su ubicación")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { locationChoiceLink = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cerrar")
                }
            }
        )
    }

    // Diálogo para editar vínculo / apodo (2..30 caracteres, compatible con firestore.rules)
    if (editRelationLink != null) {
        val target = editRelationLink!!
        val targetName = resolvedRelativeName(target, profile.userId, profile.fullName)
        var newRelation by remember(target.id) { mutableStateOf(target.relationLabel) }
        val quickSuggestions = listOf("Mamá", "Papá", "Abuela", "Abuelo", "Pareja", "Hijo/a", "Hermano/a")
        AlertDialog(
            onDismissRequest = { editRelationLink = null },
            title = { Text("Editar vínculo con $targetName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Elegí un apodo cálido para reconocerlo al instante.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newRelation,
                        onValueChange = { if (it.length <= 30) newRelation = it },
                        label = { Text("Vínculo o apodo") },
                        singleLine = true,
                        supportingText = { Text("${newRelation.trim().length}/30 caracteres") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_relation_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSuggestions.forEach { preset ->
                            FilterChip(
                                selected = newRelation.equals(preset, ignoreCase = true),
                                onClick = { newRelation = preset },
                                label = { Text(preset) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newRelation.trim().length in 2..30,
                    onClick = {
                        onUpdateFamilyRelation(target.id, newRelation.trim())
                        editRelationLink = null
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("save_relation_button")
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editRelationLink = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (meetupTargetLink != null) {
        val target = meetupTargetLink!!
        val targetRelUid = target.relativeUid(profile.userId)
        val targetName = resolvedRelativeName(target, profile.userId, profile.fullName)
        val targetLoc = familyLiveLocations.firstOrNull { it.userId == targetRelUid && it.hasCoordinates }
        var selectedMins by remember(target.id) { mutableLongStateOf(20L) }
        AlertDialog(
            onDismissRequest = { meetupTargetLink = null },
            title = { Text("Voy en camino hacia $targetName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (targetLoc != null) {
                            "Se trazará la ruta en vivo hasta la ubicación actual de $targetName y el recorrido finalizará solo al encontrarte (≤60 m)."
                        } else {
                            "Activá 'Voy en camino' para compartir tu GPS en tiempo real con $targetName mientras vas hacia el encuentro."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Tiempo estimado:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15L, 20L, 30L).forEach { mins ->
                            FilterChip(
                                selected = selectedMins == mins,
                                onClick = { selectedMins = mins },
                                label = { Text("${mins} min") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStartMeetupEnCamino(
                            target,
                            selectedMins,
                            targetLoc?.latitude,
                            targetLoc?.longitude
                        )
                        meetupTargetLink = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_meetup_en_camino_btn")
                ) {
                    Text("Iniciar camino", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { meetupTargetLink = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showFamilyGuideSheet) {
        FeatureGuideBottomSheet(
            title = "¿Cómo funciona cada función de Familia?",
            subtitle = "Guía rápida para vos y tu red familiar",
            entries = familyGuideEntries,
            onDismiss = { showFamilyGuideSheet = false },
            testTagPrefix = "family"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FamilyActionsBottomSheet(
    relName: String,
    relUid: String,
    relationLabel: String,
    hasActiveLiveConnection: Boolean,
    zonesCount: Int,
    onDismiss: () -> Unit,
    onOpenRelativeZones: () -> Unit,
    onEditRelation: () -> Unit,
    onStopLiveConnection: () -> Unit,
    onDeleteRelative: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val initials = relName.trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "F" }
                    Surface(
                        color = CivicSky.copy(alpha = 0.22f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CivicSky.copy(alpha = 0.55f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CivicSky
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = relName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = relationLabel.ifBlank { "Familiar" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar menú")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Menú 'Más' limpio: máximo 4 opciones, sin repetir Llamar, WhatsApp, Ubicación ni Voy en camino
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    FamilySheetActionRow(
                        icon = Icons.Filled.LocationOn,
                        tint = SafeEmerald,
                        label = if (zonesCount > 0) "Avisos por lugar ($zonesCount)" else "Avisos por lugar",
                        subtitle = "Casa, colegio, trabajo...",
                        onClick = onOpenRelativeZones,
                        testTag = "menu_habitual_zones_$relUid"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    FamilySheetActionRow(
                        icon = Icons.Filled.Edit,
                        tint = CivicSky,
                        label = "Editar vínculo / apodo",
                        subtitle = "Ej. Mamá, Papá, Abuela, Pareja",
                        onClick = onEditRelation,
                        testTag = "menu_edit_relation_$relUid"
                    )
                    if (hasActiveLiveConnection) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        FamilySheetActionRow(
                            icon = Icons.Filled.LocationOff,
                            tint = CautionAmber,
                            label = "Cortar conexión en vivo",
                            subtitle = "Deja de compartir ubicación entre ambos (podés reactivarla)",
                            onClick = onStopLiveConnection,
                            testTag = "menu_stop_live_connection_$relUid"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            FamilySheetActionRow(
                icon = Icons.Filled.Delete,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                label = "Quitar familiar",
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onDeleteRelative,
                testTag = "menu_remove_family_$relUid"
            )
        }
    }
}

@Composable
private fun FamilySheetActionRow(
    icon: ImageVector,
    tint: Color,
    label: String,
    subtitle: String? = null,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = labelColor
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BatteryStatusBadge(level: Int, charging: Boolean) {
    val hasLevel = level in 0..100
    val tint = when {
        !hasLevel -> MaterialTheme.colorScheme.onSurfaceVariant
        charging -> SafeEmerald
        level < 15 -> CautionAmber
        else -> SafeEmerald
    }
    val icon = when {
        !hasLevel -> Icons.Filled.BatteryFull
        charging -> Icons.Filled.BatteryChargingFull
        level < 15 -> Icons.Filled.BatteryAlert
        else -> Icons.Filled.BatteryFull
    }
    val desc = if (hasLevel) {
        if (charging) "Batería $level por ciento cargando" else "Batería $level por ciento"
    } else {
        "Batería sin dato todavía"
    }
    Surface(
        color = tint.copy(alpha = if (hasLevel) 0.16f else 0.12f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = if (hasLevel) "$level%" else "--%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddHabitualZoneDialog(
    activeZone: ActiveZoneInfo,
    onDismiss: () -> Unit,
    onSaveZone: (name: String, addressLabel: String, lat: Double, lng: Double, radiusMeters: Double) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nameInput by remember { mutableStateOf("Trabajo") }
    var addressInput by remember { mutableStateOf("${activeZone.barrioName}, ${activeZone.municipality}") }
    var selectedLat by remember { mutableDoubleStateOf(activeZone.centerLat) }
    var selectedLng by remember { mutableDoubleStateOf(activeZone.centerLng) }
    var radiusMeters by remember { mutableDoubleStateOf(180.0) }
    var isSearching by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva zona habitual automática") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Elegí o escribí el nombre:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Casa", "Trabajo", "Colegio", "Facultad").forEach { preset ->
                        FilterChip(
                            selected = nameInput.equals(preset, ignoreCase = true),
                            onClick = { nameInput = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 30) nameInput = it },
                    label = { Text("Nombre de la zona") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { if (it.length <= 90) addressInput = it },
                    label = { Text("Dirección o lugar (tocá lupa o GPS)") },
                    singleLine = true,
                    trailingIcon = {
                        Row {
                            IconButton(
                                onClick = {
                                    if (!isSearching && addressInput.trim().length >= 3) {
                                        scope.launch {
                                            isSearching = true
                                            val geo = LocationAccuracyHelper.geocodeArgentinaPlace(context, addressInput)
                                            isSearching = false
                                            if (geo != null) {
                                                selectedLat = geo.latitude
                                                selectedLng = geo.longitude
                                                addressInput = geo.addressLabel ?: addressInput
                                            }
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Buscar dirección", tint = CivicSky)
                            }
                            IconButton(
                                onClick = {
                                    if (!isSearching) {
                                        scope.launch {
                                            isSearching = true
                                            val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
                                            isSearching = false
                                            if (fix != null) {
                                                selectedLat = fix.latitude
                                                selectedLng = fix.longitude
                                                addressInput = fix.addressLabel
                                                    ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
                                            }
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Usar mi GPS actual", tint = SafeEmerald)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Radio de detección:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(120.0, 180.0, 300.0).forEach { r ->
                        FilterChip(
                            selected = radiusMeters == r,
                            onClick = { radiusMeters = r },
                            label = { Text("${r.toInt()} m") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = nameInput.trim().length >= 2 && !isSearching,
                onClick = { onSaveZone(nameInput.trim(), addressInput.trim(), selectedLat, selectedLng, radiusMeters) }
            ) {
                Text("Guardar zona")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun normalizeFamilyCodeInput(raw: String): String {
    return raw
        .replace(Regex("[\\u2010-\\u2015\\u2212]"), "-")
        .replace(Regex("\\s+"), "")
        .uppercase()
        .take(16)
}

@Composable
private fun AddFamilyDialog(
    profile: UserProfile,
    reachedFreeLimit: Boolean,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onRequestLink: (code: String, relationLabel: String) -> Unit,
    onGoToPlans: () -> Unit
) {
    val context = LocalContext.current
    var partnerCodeInput by remember { mutableStateOf("") }
    var relationLabelInput by remember { mutableStateOf("Familiar") }
    val normalizedCode = partnerCodeInput.filter { it.isDigit() }.take(6)
    val canSubmit = !isSending && normalizedCode.length == 6

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Agregar familiar") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text("TU CÓDIGO FAMILIAR", style = MaterialTheme.typography.labelSmall, color = CivicSky)
                            Text(
                                text = profile.inviteCode.ifBlank { "------" },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (profile.inviteCode.isNotBlank()) {
                                        val copied = EmergencyActions.copyTextToClipboard(
                                            context,
                                            "Código Familiar RedActiva",
                                            profile.inviteCode
                                        )
                                        if (copied) {
                                            Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("copy_family_code_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Copiar", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { EmergencyActions.shareFamilyCode(context, profile.inviteCode, profile.fullName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("share_family_code_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Compartir", maxLines = 1, softWrap = false)
                            }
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
                        onValueChange = { raw ->
                            partnerCodeInput = raw.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Código de 6 dígitos (ej. 482917)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("family_code_input")
                    )
                    if (isSending) {
                        Text(
                            text = "Enviando solicitud...",
                            style = MaterialTheme.typography.bodySmall,
                            color = CivicSky
                        )
                    } else if (partnerCodeInput.isNotEmpty() && !canSubmit) {
                        Text(
                            text = "Completá los 6 dígitos del código familiar (ej. 482917).",
                            style = MaterialTheme.typography.bodySmall,
                            color = CautionAmber
                        )
                    }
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
                    onClick = { onRequestLink(normalizedCode, relationLabelInput) },
                    enabled = canSubmit,
                    modifier = Modifier.testTag("request_family_link_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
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

/**
 * Pantalla completa integrada dentro del Activity (no Dialog OS) para que los WindowInsets
 * de Xiaomi / Android con barra de 3 botones nunca tapen el botón inferior.
 */
@Composable
fun LiveFamilyMapScreen(
    relativeName: String,
    location: FamilyLiveLocation?,
    ownLat: Double? = null,
    ownLng: Double? = null,
    ownName: String = "Vos",
    activeWalkSession: WalkSession? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val timeFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    var selectedPin by remember { mutableStateOf<MapPinItem?>(null) }

    val hasOwnCoords = ownLat != null && ownLng != null && ownLat != 0.0 && ownLng != 0.0
    val isMyMeetupWithRel = activeWalkSession?.isEnCamino == true &&
        location != null &&
        activeWalkSession.targetRelativeUid == location.userId
    val isRelMeetupWithMe = location?.meetupMode == true
    val isMeetupOverlay = location != null && location.hasCoordinates && hasOwnCoords &&
        (isMyMeetupWithRel || isRelMeetupWithMe)
    val routePathPoints = remember(isMeetupOverlay, ownLat, ownLng, location?.latitude, location?.longitude) {
        if (isMeetupOverlay && ownLat != null && ownLng != null && location != null) {
            listOf(ownLat to ownLng, location.latitude to location.longitude)
        } else {
            emptyList()
        }
    }
    val meetupDistanceMeters = remember(routePathPoints) {
        if (routePathPoints.size == 2) {
            GeoUtils.distanceMeters(
                routePathPoints[0].first,
                routePathPoints[0].second,
                routePathPoints[1].first,
                routePathPoints[1].second
            )
        } else null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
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
                        text = if (isMeetupOverlay) "Encuentro en camino en vivo" else "Ubicación en tiempo real",
                        style = MaterialTheme.typography.labelMedium,
                        color = SafeEmerald
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = relativeName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        if (location != null && location.batteryLevel in 0..100) {
                            BatteryStatusBadge(level = location.batteryLevel, charging = location.batteryCharging)
                        }
                    }
                    if (location != null) {
                        val updatedText = location.updatedAt?.toDate()?.let { timeFormatter.format(it) } ?: "En vivo"
                        Text(
                            text = "${location.locationLabel.ifBlank { "Señal GPS activa" }} · Act. $updatedText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar mapa")
                }
            }
        },
        bottomBar = {
            if (location != null && location.hasCoordinates) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    OutlinedButton(
                        onClick = {
                            EmergencyActions.openExternalMap(context, location.latitude, location.longitude, relativeName)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir en Google Maps")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (location != null && location.hasCoordinates) {
                key(location.userId) {
                    val relPin = MapPinItem(
                        id = "live_${location.userId}",
                        title = relativeName,
                        subtitle = location.locationLabel.ifBlank { "Ubicación en tiempo real" },
                        lat = location.latitude,
                        lng = location.longitude,
                        isAlert = false,
                        isOpen = true,
                        isWalkLive = true
                    )
                    val pins = if (isMeetupOverlay && ownLat != null && ownLng != null) {
                        listOf(
                            relPin,
                            MapPinItem(
                                id = "live_self",
                                title = ownName,
                                subtitle = "Tu posición actual",
                                lat = ownLat,
                                lng = ownLng,
                                isAlert = false,
                                isOpen = true,
                                isWalkLive = true
                            )
                        )
                    } else {
                        listOf(relPin)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        BarrioStreetMap(
                            homeLat = location.latitude,
                            homeLng = location.longitude,
                            barrioName = relativeName,
                            trafficLightStatus = TrafficLightStatus.GREEN,
                            mapPins = pins,
                            selectedPin = selectedPin,
                            onSelectPin = { selectedPin = it },
                            onOpenAlert = {},
                            onOpenExternalMap = { p ->
                                EmergencyActions.openExternalMap(context, p.lat, p.lng, p.title)
                            },
                            onSaveHomeLocation = { _, _ -> },
                            liveGpsLat = ownLat ?: location.latitude,
                            liveGpsLng = ownLng ?: location.longitude,
                            showHomePickerButton = false,
                            routePathPoints = routePathPoints,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (meetupDistanceMeters != null) {
                            Surface(
                                color = NightCanvas.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                                    .border(1.dp, SafeEmerald, RoundedCornerShape(999.dp))
                            ) {
                                Text(
                                    text = "Distancia entre ambos: ${GeoUtils.formatDistanceAndBlocks(meetupDistanceMeters)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SafeEmerald,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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

/**
 * Pantalla completa de Chat Rápido renderizada dentro del Activity principal
 * para respetar siempre los WindowInsets de navegación (Xiaomi 14C / 3 botones) y evitar recortes.
 */
@Composable
fun QuickChatScreen(
    profile: UserProfile,
    link: FamilyLink,
    messages: List<FamilyQuickMessage>,
    onDismiss: () -> Unit,
    onSendPreset: (text: String, isArrivedSafe: Boolean) -> Unit,
    onAcknowledgeOkAndClose: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val relName = resolvedRelativeName(link, profile.userId, profile.fullName)
    val awaitingMyOk = link.isAwaitingMyOk(profile.userId)
    val iSentArrived = link.quickChatAwaitingOkUid == profile.userId
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCompactHeight = maxHeight < 460.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                }
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .padding(bottom = 6.dp),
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
                                            .height(48.dp)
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

                        var presetTab by remember { mutableIntStateOf(0) } // 0 = Viajando, 1 = Estado
                        val activePresets = if (presetTab == 0) QUICK_CHAT_TRAVEL_PRESETS else QUICK_CHAT_STATUS_PRESETS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = presetTab == 0,
                                onClick = { presetTab = 0 },
                                label = { Text("Viajando", maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = presetTab == 1,
                                onClick = { presetTab = 1 },
                                label = { Text("Estado / Aviso", maxLines = 1, softWrap = false) }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = if (isCompactHeight) 96.dp else 148.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activePresets.forEach { preset ->
                                    OutlinedButton(
                                        onClick = { onSendPreset(preset, false) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                    ) {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelLarge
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
                                .height(48.dp)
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
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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
