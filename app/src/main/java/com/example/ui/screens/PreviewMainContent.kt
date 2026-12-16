package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.ActiveZoneInfo
import com.example.data.DEFAULT_UPTODOWN_URL
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.HabitualSafeZone
import com.example.data.IncidentReport
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalWeatherInfo
import com.example.data.MunicipalityChatMessage
import com.example.data.NeighborhoodSponsor
import com.example.data.ReportCategory
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.components.RedActivaAtmosphericBackground
import com.example.ui.components.RotatingLocalSponsorBanner
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SafeEmerald
import com.example.utils.MunicipalBulletinFetcher
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

private enum class PreviewTab {
    RADAR,
    FAMILY,
    CHAT,
    MUNICIPALITY,
    REPORTS
}

@Composable
fun PreviewMainContent(
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onExitPreviewToSignIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(PreviewTab.RADAR) }
    var showPreviewAccount by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showCreateReportDialog by remember { mutableStateOf(false) }
    var showWalkSetupDialog by remember { mutableStateOf(false) }

    val demoProfile = remember {
        UserProfile(
            userId = "preview_guest",
            fullName = "Modo Vista Previa",
            phone = "",
            municipality = "Moreno",
            barrioId = "moreno_la_reja",
            barrioName = "La Reja",
            address = "Av. Storni 1200 (Demo)",
            latitude = -34.6435,
            longitude = -58.8369,
            inviteCode = "RA-DEMO",
            trustedContactName = "Familiar Demo",
            trustedContactPhone = "11-0000-0000"
        )
    }

    val demoZone = remember {
        ActiveZoneInfo(
            municipality = "Moreno",
            muniChatId = "muni_moreno",
            barrioId = "moreno_la_reja",
            barrioName = "La Reja",
            centerLat = -34.6435,
            centerLng = -58.8369,
            trackingLiveGps = false,
            awayFromHome = false
        )
    }

    var previewWeather by remember {
        mutableStateOf(
            MunicipalWeatherInfo(
                locationName = "La Reja, Moreno",
                conditionLabel = "Parcialmente nublado",
                temperatureC = 23,
                feelsLikeC = 24,
                minTempC = 17,
                maxTempC = 26,
                humidityPct = 62,
                windKmh = 18,
                rainChancePct = 20,
                isStormOrHeavyRain = false,
                updatedAtLabel = "Vista previa"
            )
        )
    }
    var previewBulletins by remember { mutableStateOf<List<MunicipalBulletinItem>>(emptyList()) }
    var isLoadingBulletins by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isLoadingBulletins = true
        val fetchedWeather = MunicipalBulletinFetcher.fetchWeatherForCoordinates(
            latitude = demoZone.centerLat,
            longitude = demoZone.centerLng,
            locationName = "La Reja, Moreno"
        )
        if (fetchedWeather != null) {
            previewWeather = fetchedWeather
        }
        previewBulletins = MunicipalBulletinFetcher.fetchBulletinsForMunicipality("Moreno", previewWeather)
        isLoadingBulletins = false
    }

    var demoReports by remember {
        mutableStateOf(
            listOf(
                IncidentReport(
                    id = "demo_rep_1",
                    userId = "demo_neighbor_1",
                    authorName = "Vecino Demo",
                    barrioId = demoZone.barrioId,
                    barrioName = demoZone.barrioName,
                    municipality = demoZone.municipality,
                    category = ReportCategory.OUTAGE.name,
                    description = "Luminaria apagada en esquina de plaza barrial (ejemplo visual).",
                    locationLabel = "Av. Storni y Belgrano",
                    latitude = -34.6441,
                    longitude = -58.8355,
                    confirmCount = 3L,
                    status = "OPEN",
                    createdAt = Timestamp.now()
                )
            )
        )
    }

    var demoMessages by remember {
        mutableStateOf(
            listOf(
                MunicipalityChatMessage(
                    id = "demo_msg_1",
                    userId = "demo_neighbor_2",
                    authorName = "Laura (Vecina Demo)",
                    barrioName = "La Reja",
                    municipality = "Moreno",
                    muniId = "muni_moreno",
                    text = "Hola vecinos, vista previa del chat municipal funcionando en orden.",
                    createdAt = Timestamp.now()
                )
            )
        )
    }

    val demoFamilyLinks = remember {
        listOf(
            FamilyLink(
                id = "demo_link_1",
                requesterUid = "preview_guest",
                requesterName = "Modo Vista Previa",
                targetUid = "demo_rel_1",
                targetName = "Sofía (Demo)",
                relationLabel = "Hermana",
                status = "ACTIVE",
                memberUids = listOf("preview_guest", "demo_rel_1"),
                sharingLiveFromUids = listOf("demo_rel_1")
            )
        )
    }

    val demoLiveLocations = remember {
        listOf(
            FamilyLiveLocation(
                userId = "demo_rel_1",
                displayName = "Sofía (Demo)",
                latitude = -34.6402,
                longitude = -58.8315,
                locationLabel = "Estación La Reja (Demo)",
                batteryLevel = 84,
                batteryCharging = false,
                checkInText = "Estoy bien · En La Reja",
                checkInAtMs = System.currentTimeMillis() - 120_000L,
                liveLocationActive = true,
                authorizedViewerUids = listOf("preview_guest"),
                meetupMode = true,
                meetupTargetUid = "preview_guest"
            )
        )
    }

    var demoWalkSession by remember {
        mutableStateOf<WalkSession?>(
            WalkSession(
                id = "demo_walk_1",
                userId = "preview_guest",
                destinationLabel = "Encuentro con Sofía (Demo)",
                notifyTargetName = "Sofía (Demo)",
                transportType = "CAMINANDO",
                currentLocationLabel = "Av. Storni 1200 (Demo)",
                currentLat = demoZone.centerLat,
                currentLng = demoZone.centerLng,
                durationMinutes = 20L,
                status = "ACTIVE",
                liveLocationActive = true,
                targetRelativeUid = "demo_rel_1",
                sessionMode = "EN_CAMINO",
                targetLat = -34.6402,
                targetLng = -58.8315
            )
        )
    }

    var demoWalkRemainingSecs by remember { mutableLongStateOf(18L * 60L) }

    val demoSponsors = remember {
        listOf(
            NeighborhoodSponsor(
                id = "demo_sponsor_1",
                businessName = "Panadería La Plaza (Demo)",
                categoryLabel = "Panadería y Café",
                description = "Ejemplo de Comercio Amigo adherido a la red.",
                municipality = "Moreno",
                active = true,
                status = "APPROVED"
            )
        )
    }

    val routePoints = remember(demoWalkSession) {
        val ws = demoWalkSession
        if (ws != null && ws.isEnCamino && ws.hasCoordinates && ws.hasTargetCoordinates) {
            listOf(ws.currentLat to ws.currentLng, ws.targetLat to ws.targetLng)
        } else {
            emptyList()
        }
    }

    BackHandler {
        when {
            showPrivacyPolicy -> showPrivacyPolicy = false
            showPreviewAccount -> showPreviewAccount = false
            else -> onExitPreviewToSignIn()
        }
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
        return
    }

    fun showPreviewNotice(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    RedActivaAtmosphericBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideOrLandscape = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    if (showPreviewAccount) {
                                        IconButton(
                                            onClick = { showPreviewAccount = false },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                                        }
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_red_activa_emblem),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (showPreviewAccount) "Vista Previa · Mi Red" else "${stringResource(R.string.app_name)} · Vista Previa",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Sin cuenta · La Reja, Moreno",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CautionAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clickable { showPreviewAccount = true }
                                            .testTag("preview_account_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.AccountCircle, contentDescription = "Opciones", tint = CivicSky, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Cuenta", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    Button(
                                        onClick = onExitPreviewToSignIn,
                                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .testTag("preview_login_cta")
                                    ) {
                                        Text("Ingresar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                            Surface(
                                color = CivicSky.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = CivicSky, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Vista previa interactiva offline. Tocá 'Ingresar' para conectarte con vecinos reales.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            if (!showPreviewAccount && !isWideOrLandscape) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PreviewNavItem(
                                        label = stringResource(R.string.nav_radar),
                                        selected = activeTab == PreviewTab.RADAR,
                                        icon = if (activeTab == PreviewTab.RADAR) Icons.Filled.Map else Icons.Outlined.Map,
                                        onClick = { activeTab = PreviewTab.RADAR },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PreviewNavItem(
                                        label = stringResource(R.string.nav_family),
                                        selected = activeTab == PreviewTab.FAMILY,
                                        icon = if (activeTab == PreviewTab.FAMILY) Icons.Filled.FamilyRestroom else Icons.Outlined.FamilyRestroom,
                                        onClick = { activeTab = PreviewTab.FAMILY },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PreviewNavItem(
                                        label = stringResource(R.string.nav_chat),
                                        selected = activeTab == PreviewTab.CHAT,
                                        icon = if (activeTab == PreviewTab.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                        onClick = { activeTab = PreviewTab.CHAT },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PreviewNavItem(
                                        label = stringResource(R.string.nav_municipality),
                                        selected = activeTab == PreviewTab.MUNICIPALITY,
                                        icon = if (activeTab == PreviewTab.MUNICIPALITY) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance,
                                        onClick = { activeTab = PreviewTab.MUNICIPALITY },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PreviewNavItem(
                                        label = stringResource(R.string.nav_feed),
                                        selected = activeTab == PreviewTab.REPORTS,
                                        icon = if (activeTab == PreviewTab.REPORTS) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt,
                                        onClick = { activeTab = PreviewTab.REPORTS },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.footer_rights),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideOrLandscape && !showPreviewAccount) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NavigationRailItem(
                                selected = activeTab == PreviewTab.RADAR,
                                onClick = { activeTab = PreviewTab.RADAR },
                                icon = { Icon(if (activeTab == PreviewTab.RADAR) Icons.Filled.Map else Icons.Outlined.Map, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_radar), maxLines = 1) }
                            )
                            NavigationRailItem(
                                selected = activeTab == PreviewTab.FAMILY,
                                onClick = { activeTab = PreviewTab.FAMILY },
                                icon = { Icon(if (activeTab == PreviewTab.FAMILY) Icons.Filled.FamilyRestroom else Icons.Outlined.FamilyRestroom, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_family), maxLines = 1) }
                            )
                            NavigationRailItem(
                                selected = activeTab == PreviewTab.CHAT,
                                onClick = { activeTab = PreviewTab.CHAT },
                                icon = { Icon(if (activeTab == PreviewTab.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_chat), maxLines = 1) }
                            )
                            NavigationRailItem(
                                selected = activeTab == PreviewTab.MUNICIPALITY,
                                onClick = { activeTab = PreviewTab.MUNICIPALITY },
                                icon = { Icon(if (activeTab == PreviewTab.MUNICIPALITY) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_municipality), maxLines = 1) }
                            )
                            NavigationRailItem(
                                selected = activeTab == PreviewTab.REPORTS,
                                onClick = { activeTab = PreviewTab.REPORTS },
                                icon = { Icon(if (activeTab == PreviewTab.REPORTS) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_feed), maxLines = 1) }
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (showPreviewAccount) {
                                PreviewAccountPanel(
                                    darkThemeEnabled = darkThemeEnabled,
                                    onToggleDarkTheme = onToggleDarkTheme,
                                    onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                                    onSignInClick = onExitPreviewToSignIn
                                )
                            } else {
                                when (activeTab) {
                                    PreviewTab.RADAR -> MapRadarScreen(
                                        profile = demoProfile,
                                        activeZone = demoZone,
                                        followCurrentGps = false,
                                        barrioStats = null,
                                        barrioMembersCount = 14L,
                                        municipalityBarrios = emptyList(),
                                        municipalityMembersCount = 62L,
                                        trafficLightStatus = TrafficLightStatus.GREEN,
                                        alerts = emptyList(),
                                        municipalityAlerts = emptyList(),
                                        reports = demoReports,
                                        municipalityReports = demoReports,
                                        activeWalkSession = demoWalkSession,
                                        liveGpsLat = demoZone.centerLat,
                                        liveGpsLng = demoZone.centerLng,
                                        liveGpsAccuracyMeters = 12f,
                                        isLocatingGps = false,
                                        onToggleFollowGps = { showPreviewNotice("En vista previa el mapa está centrado en La Reja (Demo).") },
                                        onRequestLiveGps = { showPreviewNotice("Iniciá sesión con Google para activar tu GPS en vivo.") },
                                        onTriggerPanic = { type, _ ->
                                            showPreviewNotice("Simulacro de vista previa (${type.label}): no se enviaron alertas reales.")
                                        },
                                        onUpdateHomeLocation = { _, _ ->
                                            showPreviewNotice("Iniciá sesión con Google para guardar tu domicilio.")
                                        },
                                        onOpenAlert = {},
                                        municipalWeather = previewWeather,
                                        routePathPoints = routePoints,
                                        onSendWeatherAlertToFamily = {
                                            showPreviewNotice("Vista previa: 'Ojo la lluvia, ¿estás bajo techo?' listo para enviar al iniciar sesión.")
                                        }
                                    )

                                    PreviewTab.FAMILY -> FamiliaScreen(
                                        profile = demoProfile,
                                        activeZone = demoZone,
                                        familyLinks = demoFamilyLinks,
                                        familyLiveLocations = demoLiveLocations,
                                        activeWalkSession = demoWalkSession,
                                        walkRemainingSeconds = demoWalkRemainingSecs,
                                        walkPreWarningSeconds = null,
                                        habitualZones = listOf(
                                            HabitualSafeZone("demo_home", "Casa (Demo)", "Av. Storni 1200", demoZone.centerLat, demoZone.centerLng)
                                        ),
                                        showWalkSetupDialog = showWalkSetupDialog,
                                        isBusy = false,
                                        onOpenWalkSetup = { showWalkSetupDialog = true },
                                        onDismissWalkSetup = { showWalkSetupDialog = false },
                                        onStartWalkSession = { _, mins, _, _, _, _, _, _, _, _ ->
                                            demoWalkRemainingSecs = mins * 60L
                                            showPreviewNotice("Regreso Seguro demo iniciado ($mins min).")
                                        },
                                        onRefreshWalkLocation = { showPreviewNotice("Ubicación demo actualizada.") },
                                        onExtendWalkSession = { _, _ ->
                                            demoWalkRemainingSecs += 600L
                                            showPreviewNotice("+10 min sumados en vista previa.")
                                        },
                                        onMarkWalkArrived = {
                                            demoWalkSession = null
                                            showPreviewNotice("Llegada confirmada en vista previa.")
                                        },
                                        onSendSafeCheckIn = { target ->
                                            showPreviewNotice("Vista previa: aviso 'Estoy bien' para ${target ?: "Familia"}.")
                                        },
                                        onAddHabitualZone = { _, _, _, _, _ ->
                                            showPreviewNotice("Iniciá sesión para guardar zonas habituales.")
                                        },
                                        onToggleHabitualZone = { _, _ ->
                                            showPreviewNotice("Iniciá sesión para activar avisos automáticos.")
                                        },
                                        onDeleteHabitualZone = { showPreviewNotice("Disponible al iniciar sesión.") },
                                        onRequestFamilyLink = { _, _ ->
                                            showPreviewNotice("Iniciá sesión con Google para vincular familiares reales.")
                                        },
                                        onAcceptFamilyLink = {},
                                        onRemoveFamilyLink = {},
                                        onToggleShareLiveLocation = { showPreviewNotice("Compartición en vivo disponible al iniciar sesión.") },
                                        onRequestLiveLocation = { showPreviewNotice("Solicitud de GPS disponible al iniciar sesión.") },
                                        onRespondLiveLocationRequest = { _, _ -> },
                                        onOpenQuickChat = { showPreviewNotice("Chat rápido familiar disponible al iniciar sesión.") },
                                        onOpenLiveFamilyMap = { showPreviewNotice("Mapa familiar en vivo disponible al iniciar sesión.") },
                                        onAcknowledgeArrivalOkAndCloseChat = {},
                                        onGoToPlansTab = { showPreviewAccount = true },
                                        updateUrl = DEFAULT_UPTODOWN_URL,
                                        onStartMeetupEnCamino = { _, mins, tLat, tLng ->
                                            demoWalkSession = WalkSession(
                                                id = "demo_walk_1",
                                                userId = demoProfile.userId,
                                                destinationLabel = "Encuentro con Sofía (Demo)",
                                                notifyTargetName = "Sofía (Demo)",
                                                transportType = "CAMINANDO",
                                                currentLocationLabel = "Av. Storni 1200 (Demo)",
                                                currentLat = demoZone.centerLat,
                                                currentLng = demoZone.centerLng,
                                                durationMinutes = mins,
                                                status = "ACTIVE",
                                                liveLocationActive = true,
                                                targetRelativeUid = "demo_rel_1",
                                                sessionMode = "EN_CAMINO",
                                                targetLat = tLat ?: -34.6402,
                                                targetLng = tLng ?: -58.8315
                                            )
                                            demoWalkRemainingSecs = mins * 60L
                                            showPreviewNotice("Vista previa: 'Voy en camino' activado ($mins min).")
                                        }
                                    )

                                    PreviewTab.CHAT -> BarrioChatScreen(
                                        profile = demoProfile,
                                        activeZone = demoZone,
                                        municipalityNeighborsCount = 62L,
                                        activeAlerts = emptyList(),
                                        messages = demoMessages,
                                        municipalBulletins = previewBulletins,
                                        onSendMessage = { text ->
                                            demoMessages = demoMessages + MunicipalityChatMessage(
                                                id = "demo_msg_${demoMessages.size + 1}",
                                                userId = demoProfile.userId,
                                                authorName = "Vos (Vista Previa)",
                                                barrioName = demoZone.barrioName,
                                                municipality = demoZone.municipality,
                                                muniId = demoZone.muniChatId,
                                                text = text,
                                                createdAt = Timestamp.now()
                                            )
                                        },
                                        onDeleteMessage = { id ->
                                            demoMessages = demoMessages.filterNot { it.id == id }
                                        },
                                        onOpenAlert = {},
                                        onDeleteAlert = {},
                                        onOpenMunicipioTab = { activeTab = PreviewTab.MUNICIPALITY }
                                    )

                                    PreviewTab.MUNICIPALITY -> MunicipioScreen(
                                        profile = demoProfile,
                                        activeZone = demoZone,
                                        weather = previewWeather,
                                        bulletins = previewBulletins,
                                        isLoadingBulletins = isLoadingBulletins,
                                        startIoAppId = "",
                                        activeGlobalSponsors = demoSponsors,
                                        monetizationConfig = null,
                                        isBusy = false,
                                        onRefreshBulletins = {
                                            scope.launch {
                                                isLoadingBulletins = true
                                                val w = MunicipalBulletinFetcher.fetchWeatherForCoordinates(
                                                    demoZone.centerLat,
                                                    demoZone.centerLng,
                                                    "La Reja, Moreno"
                                                )
                                                if (w != null) previewWeather = w
                                                previewBulletins = MunicipalBulletinFetcher.fetchBulletinsForMunicipality("Moreno", previewWeather)
                                                isLoadingBulletins = false
                                            }
                                        },
                                        onSubmitSponsor = { _, _, _, _, _, _ ->
                                            showPreviewNotice("Iniciá sesión con Google para adherir un comercio amigo.")
                                        },
                                        onNotifyMessage = { showPreviewNotice(it) },
                                        onSendWeatherAlertToFamily = {
                                            showPreviewNotice("Vista previa: 'Ojo la lluvia, ¿estás bajo techo?' disponible al iniciar sesión.")
                                        }
                                    )

                                    PreviewTab.REPORTS -> ReportsFeedScreen(
                                        profile = demoProfile,
                                        activeZone = demoZone,
                                        reports = demoReports,
                                        reportComments = emptyList(),
                                        showCreateDialog = showCreateReportDialog,
                                        isBusy = false,
                                        onOpenCreateDialog = { showCreateReportDialog = true },
                                        onDismissCreateDialog = { showCreateReportDialog = false },
                                        onSubmitReport = { category, locLabel, desc, lat, lng, _ ->
                                            val newRep = IncidentReport(
                                                id = "demo_rep_${demoReports.size + 1}",
                                                userId = demoProfile.userId,
                                                authorName = "Vos (Vista Previa)",
                                                barrioId = demoZone.barrioId,
                                                barrioName = demoZone.barrioName,
                                                municipality = demoZone.municipality,
                                                category = category.name,
                                                description = desc,
                                                locationLabel = locLabel,
                                                latitude = lat,
                                                longitude = lng,
                                                confirmCount = 1L,
                                                status = "OPEN",
                                                createdAt = Timestamp.now()
                                            )
                                            demoReports = listOf(newRep) + demoReports
                                            showCreateReportDialog = false
                                            showPreviewNotice("Reporte agregado solo en tu vista previa local.")
                                        },
                                        onConfirmReport = { id ->
                                            demoReports = demoReports.map {
                                                if (it.id == id) it.copy(confirmCount = it.confirmCount + 1L) else it
                                            }
                                        },
                                        onResolveReport = {},
                                        onDeleteReport = { id ->
                                            demoReports = demoReports.filterNot { it.id == id }
                                        },
                                        onSelectReportForDetail = {},
                                        onSubmitComment = { _, _, _ ->
                                            showPreviewNotice("Iniciá sesión con Google para comentar reportes vecinales.")
                                        },
                                        onDeleteComment = { _, _ -> }
                                    )
                                }
                            }
                        }

                        if (!showPreviewAccount && demoSponsors.isNotEmpty()) {
                            RotatingLocalSponsorBanner(
                                sponsors = demoSponsors,
                                sectionKey = activeTab.name
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewAccountPanel(
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onSignInClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CivicSky.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Modo Vista Previa (sin cuenta)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CivicSky
                )
                Text(
                    text = "Estás recorriendo RedActiva v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}) con datos de demostración locales.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onSignInClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Iniciar sesión con Google", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (darkThemeEnabled) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = null,
                        tint = CivicSky
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (darkThemeEnabled) "Tema Oscuro Activo" else "Tema Claro Activo",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Switch(checked = darkThemeEnabled, onCheckedChange = onToggleDarkTheme)
            }
        }

        OutlinedButton(
            onClick = onOpenPrivacyPolicy,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Leer Políticas de Privacidad")
        }
    }
}

@Composable
private fun PreviewNavItem(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}
