package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.EmergencyType
import com.example.data.GeoUtils
import com.example.data.PanicAlert
import com.example.data.RedActivaRepository
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.ui.screens.AccountNetworkScreen
import com.example.ui.screens.ActiveAlertScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BarrioChatScreen
import com.example.ui.screens.EmergencyDirectoryScreen
import com.example.ui.screens.MapRadarScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.ReportsFeedScreen
import com.example.ui.theme.RedActivaTheme
import com.example.ui.viewmodel.RedActivaViewModel
import com.example.ui.viewmodel.UiState
import com.example.utils.AlertNotificationHelper
import com.example.utils.GpsFixResult
import com.example.utils.LocalAlertPlayer
import com.example.utils.LocationAccuracyHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class MainTab {
    RADAR,
    REPORTS,
    CHAT,
    EMERGENCY,
    ACCOUNT
}

class MainActivity : ComponentActivity() {
    private var pendingNotificationAlertId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingNotificationAlertId = intent?.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_ID)
        setContent {
            RedActivaTheme(darkTheme = true) {
                AppContent(
                    pendingNotificationAlertId = pendingNotificationAlertId,
                    onConsumeNotificationAlertId = { pendingNotificationAlertId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNotificationAlertId = intent.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_ID)
    }
}

@Composable
fun AppContent(
    pendingNotificationAlertId: String? = null,
    onConsumeNotificationAlertId: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    autoSignInChecked = true
                },
                onUnauthenticated = {
                    autoSignInChecked = true
                },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (!autoSignInChecked && user == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName.orEmpty()
        key(uid) {
            AuthenticatedShell(
                currentUserId = uid,
                defaultDisplayName = displayName,
                pendingNotificationAlertId = pendingNotificationAlertId,
                onConsumeNotificationAlertId = onConsumeNotificationAlertId,
                onSignOut = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    defaultDisplayName: String,
    pendingNotificationAlertId: String?,
    onConsumeNotificationAlertId: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localAlertPlayer = remember(context) { LocalAlertPlayer(context) }

    DisposableEffect(Unit) {
        AlertNotificationHelper.ensureChannel(context)
        onDispose { localAlertPlayer.stop() }
    }

    val viewModel: RedActivaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                RedActivaViewModel(RedActivaRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val barrioStatsState by viewModel.barrioStatsState.collectAsStateWithLifecycle()
    val barrioMembersCountState by viewModel.barrioMembersCountState.collectAsStateWithLifecycle()
    val municipalityBarriosState by viewModel.municipalityBarriosState.collectAsStateWithLifecycle()
    val municipalityMembersCountState by viewModel.municipalityMembersCountState.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val municipalityAlertsState by viewModel.municipalityAlertsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val municipalityReportsState by viewModel.municipalityReportsState.collectAsStateWithLifecycle()
    val barrioChatMessagesState by viewModel.barrioChatMessagesState.collectAsStateWithLifecycle()
    val walkSessionsState by viewModel.walkSessionsState.collectAsStateWithLifecycle()
    val cameraInquiriesState by viewModel.cameraInquiriesState.collectAsStateWithLifecycle()
    val alertMessagesState by viewModel.alertMessagesState.collectAsStateWithLifecycle()
    val trafficLightStatus by viewModel.trafficLightStatus.collectAsStateWithLifecycle()
    val selectedAlertId by viewModel.selectedAlertId.collectAsStateWithLifecycle()
    val simulacroAlert by viewModel.simulacroAlert.collectAsStateWithLifecycle()
    val simulacroMessages by viewModel.simulacroMessages.collectAsStateWithLifecycle()
    val chatCooldownSeconds by viewModel.chatCooldownSeconds.collectAsStateWithLifecycle()
    val walkRemainingSeconds by viewModel.walkRemainingSeconds.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(onClick = onSignOut, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Volver a intentar")
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                RegistrationScreen(
                    defaultDisplayName = defaultDisplayName,
                    isBusy = isBusy,
                    errorBanner = actionMessage,
                    onRegister = { fullName, phone, municipality, barrioId, barrioName, address, lat, lng, invite, tName, tPhone, medCond, meds ->
                        viewModel.registerProfile(
                            fullName, phone, municipality, barrioId, barrioName, address, lat, lng,
                            invite, tName, tPhone, medCond, meds
                        )
                    },
                    onSignOutClick = onSignOut
                )
            } else {
                RedActivaMainContent(
                    profile = profile,
                    barrioStats = (barrioStatsState as? UiState.Success)?.data,
                    barrioMembersCount = (barrioMembersCountState as? UiState.Success)?.data ?: 0L,
                    municipalityBarrios = (municipalityBarriosState as? UiState.Success)?.data.orEmpty(),
                    municipalityMembersCount = (municipalityMembersCountState as? UiState.Success)?.data ?: 0L,
                    trafficLightStatus = trafficLightStatus,
                    alerts = (alertsState as? UiState.Success)?.data.orEmpty(),
                    municipalityAlerts = (municipalityAlertsState as? UiState.Success)?.data.orEmpty(),
                    reports = (reportsState as? UiState.Success)?.data.orEmpty(),
                    municipalityReports = (municipalityReportsState as? UiState.Success)?.data.orEmpty(),
                    barrioChatMessages = (barrioChatMessagesState as? UiState.Success)?.data.orEmpty(),
                    walkSessions = (walkSessionsState as? UiState.Success)?.data.orEmpty(),
                    cameraInquiries = (cameraInquiriesState as? UiState.Success)?.data.orEmpty(),
                    alertMessages = (alertMessagesState as? UiState.Success)?.data.orEmpty(),
                    selectedAlertId = selectedAlertId,
                    simulacroAlert = simulacroAlert,
                    simulacroMessages = simulacroMessages,
                    chatCooldownSeconds = chatCooldownSeconds,
                    walkRemainingSeconds = walkRemainingSeconds,
                    isBusy = isBusy,
                    snackbarHostState = snackbarHostState,
                    pendingNotificationAlertId = pendingNotificationAlertId,
                    onConsumeNotificationAlertId = onConsumeNotificationAlertId,
                    onOpenAlert = { alert ->
                        viewModel.selectAlert(alert.id)
                        if (!alert.silentMode) {
                            localAlertPlayer.triggerShortHaptic()
                        }
                    },
                    onCloseAlertScreen = {
                        localAlertPlayer.stop()
                        viewModel.selectAlert(null)
                        viewModel.stopSimulacro()
                    },
                    onStartSimulacro = {
                        viewModel.startLocalSimulacro(profile)
                        localAlertPlayer.startSirenAndVibration(scope, durationMillis = 10_000L)
                        val sampleAlert = PanicAlert(
                            id = "simulacro_local_1",
                            userId = profile.userId,
                            senderName = "${profile.fullName} (Simulacro)",
                            senderAddress = profile.address,
                            barrioId = profile.barrioId,
                            barrioName = profile.barrioName,
                            municipality = profile.municipality,
                            emergencyType = EmergencyType.SECURITY.name,
                            latitude = profile.latitude + 0.0012,
                            longitude = profile.longitude - 0.0009,
                            status = "ACTIVE",
                            medicalConditions = profile.medicalConditions,
                            medications = profile.medications,
                            medicalNotes = profile.medicalNotes
                        )
                        val simDist = GeoUtils.distanceMeters(
                            profile.latitude, profile.longitude, sampleAlert.latitude, sampleAlert.longitude
                        )
                        AlertNotificationHelper.showEmergencyNotification(
                            context = context,
                            alert = sampleAlert,
                            distanceMeters = simDist,
                            activatedAtMs = System.currentTimeMillis()
                        )
                    },
                    onPlayBalancedAlarm = {
                        localAlertPlayer.startSirenAndVibration(scope, durationMillis = 10_000L)
                    },
                    onStopSiren = { localAlertPlayer.stop() },
                    viewModel = viewModel,
                    onSignOut = {
                        localAlertPlayer.stop()
                        onSignOut()
                    }
                )
            }
        }
    }
}

@Composable
private fun RedActivaMainContent(
    profile: UserProfile,
    barrioStats: com.example.data.BarrioStats?,
    barrioMembersCount: Long,
    municipalityBarrios: List<com.example.data.BarrioStats>,
    municipalityMembersCount: Long,
    trafficLightStatus: TrafficLightStatus,
    alerts: List<PanicAlert>,
    municipalityAlerts: List<PanicAlert>,
    reports: List<com.example.data.IncidentReport>,
    municipalityReports: List<com.example.data.IncidentReport>,
    barrioChatMessages: List<com.example.data.BarrioChatMessage>,
    walkSessions: List<com.example.data.WalkSession>,
    cameraInquiries: List<com.example.data.CameraInquiry>,
    alertMessages: List<com.example.data.AlertMessage>,
    selectedAlertId: String?,
    simulacroAlert: PanicAlert?,
    simulacroMessages: List<com.example.data.AlertMessage>,
    chatCooldownSeconds: Int,
    walkRemainingSeconds: Long,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    pendingNotificationAlertId: String?,
    onConsumeNotificationAlertId: () -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    onCloseAlertScreen: () -> Unit,
    onStartSimulacro: () -> Unit,
    onPlayBalancedAlarm: () -> Unit,
    onStopSiren: () -> Unit,
    viewModel: RedActivaViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.RADAR) }
    var showCreateReportDialog by remember { mutableStateOf(false) }
    var showWalkSetupDialog by remember { mutableStateOf(false) }

    var liveGpsFix by remember { mutableStateOf<GpsFixResult?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var notifiedAlertIds by remember { mutableStateOf(emptySet<String>()) }
    var alertFirstSeenMs by remember { mutableStateOf(emptyMap<String, Long>()) }

    val activeWalkSession = remember(walkSessions) {
        walkSessions.firstOrNull { it.status == "ACTIVE" }
    }

    fun fetchLiveGpsNow() {
        if (isLocatingGps) return
        scope.launch {
            isLocatingGps = true
            val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
            if (fix != null) liveGpsFix = fix
            isLocatingGps = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLiveGpsNow()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifOk = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifOk) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
            fetchLiveGpsNow()
        }
    }

    // Alarma sonora y notificación enriquecida para TODOS los vecinos del mismo municipio y barrio
    LaunchedEffect(alerts, profile.barrioId, profile.latitude, profile.longitude, profile.userId) {
        val activeAlertsInBarrio = alerts.filter { it.isAlertActive }
        val activeIds = activeAlertsInBarrio.map { it.id }.toSet()

        // Limpiar notificaciones de alertas ya cerradas o eliminadas
        val finishedIds = notifiedAlertIds - activeIds
        finishedIds.forEach { AlertNotificationHelper.cancelEmergencyNotification(context, it) }
        if (finishedIds.isNotEmpty()) {
            notifiedAlertIds = notifiedAlertIds - finishedIds
        }

        val now = System.currentTimeMillis()
        val missingTimes = activeAlertsInBarrio.filter { it.id !in alertFirstSeenMs }
        val updatedFirstSeen = if (missingTimes.isNotEmpty()) {
            alertFirstSeenMs + missingTimes.associate { it.id to (it.createdAt?.toDate()?.time ?: now) }
        } else {
            alertFirstSeenMs
        }
        if (updatedFirstSeen !== alertFirstSeenMs) {
            alertFirstSeenMs = updatedFirstSeen
        }

        val barrioIncoming = activeAlertsInBarrio.filter { it.userId != profile.userId }
        val newIncoming = barrioIncoming.filter { it.id !in notifiedAlertIds }
        if (newIncoming.isNotEmpty()) {
            notifiedAlertIds = notifiedAlertIds + newIncoming.map { it.id }
            val top = newIncoming.first()
            val dist = GeoUtils.distanceMeters(profile.latitude, profile.longitude, top.latitude, top.longitude)
            val activatedMs = top.createdAt?.toDate()?.time ?: updatedFirstSeen[top.id] ?: now
            AlertNotificationHelper.showEmergencyNotification(context, top, dist, activatedMs)
            if (!top.silentMode) {
                onPlayBalancedAlarm()
            }
        }
    }

    // Seguimiento GPS en tiempo real mientras esté activo "Volviendo a Casa"
    LaunchedEffect(activeWalkSession?.id, activeWalkSession?.liveLocationActive) {
        val session = activeWalkSession ?: return@LaunchedEffect
        if (session.status != "ACTIVE" || !session.liveLocationActive) return@LaunchedEffect
        while (isActive) {
            if (LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
                val fix = LocationAccuracyHelper.fetchBestGpsFix(context, maxWaitMillis = 4_500L)
                if (fix != null) {
                    liveGpsFix = fix
                    val label = fix.addressLabel ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
                    viewModel.updateWalkLiveLocation(session.id, fix.latitude, fix.longitude, label, true)
                }
            }
            delay(15_000L)
        }
    }

    LaunchedEffect(pendingNotificationAlertId) {
        val id = pendingNotificationAlertId
        if (!id.isNullOrBlank()) {
            viewModel.selectAlert(id)
            onConsumeNotificationAlertId()
        }
    }

    val openedAlert = remember(selectedAlertId, alerts, simulacroAlert) {
        when {
            simulacroAlert != null -> simulacroAlert
            selectedAlertId != null -> alerts.firstOrNull { it.id == selectedAlertId }
            else -> null
        }
    }

    if (openedAlert != null) {
        val isSim = openedAlert.id.startsWith("simulacro_")
        val activatedMs = openedAlert.createdAt?.toDate()?.time
            ?: alertFirstSeenMs[openedAlert.id]
            ?: remember(openedAlert.id) { System.currentTimeMillis() }
        ActiveAlertScreen(
            alert = openedAlert,
            profile = profile,
            messages = if (isSim) simulacroMessages else alertMessages,
            cooldownSeconds = chatCooldownSeconds,
            isSimulacro = isSim,
            activatedAtMs = activatedMs,
            onBack = onCloseAlertScreen,
            onStopSiren = onStopSiren,
            onMarkCalled911 = { viewModel.markCalled911(openedAlert.id, profile.fullName) },
            onResolveAlert = {
                onStopSiren()
                viewModel.resolveAlert(openedAlert.id)
            },
            onDeleteAlert = {
                onStopSiren()
                viewModel.deleteAlert(openedAlert.id)
            },
            onSendMessage = { text, quick ->
                viewModel.sendOperationalMessage(
                    alertId = openedAlert.id,
                    barrioId = profile.barrioId,
                    authorName = profile.fullName,
                    text = text,
                    quickAction = quick
                )
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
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
                    NavigationBar(
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        NavigationBarItem(
                            selected = activeTab == MainTab.RADAR,
                            onClick = { activeTab = MainTab.RADAR },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.RADAR) Icons.Filled.Map else Icons.Outlined.Map,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_radar)) },
                            modifier = Modifier.testTag("nav_radar")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.REPORTS,
                            onClick = { activeTab = MainTab.REPORTS },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.REPORTS) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_feed), maxLines = 1) },
                            modifier = Modifier.testTag("nav_feed")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.CHAT,
                            onClick = { activeTab = MainTab.CHAT },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_chat), maxLines = 1) },
                            modifier = Modifier.testTag("nav_chat")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.EMERGENCY,
                            onClick = { activeTab = MainTab.EMERGENCY },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.EMERGENCY) Icons.Filled.Call else Icons.Outlined.Call,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_emergency), maxLines = 1) },
                            modifier = Modifier.testTag("nav_emergency")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.ACCOUNT,
                            onClick = { activeTab = MainTab.ACCOUNT },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.ACCOUNT) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_account), maxLines = 1) },
                            modifier = Modifier.testTag("nav_account")
                        )
                    }
                    Text(
                        text = stringResource(R.string.footer_rights),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("footer_rights")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                MainTab.RADAR -> MapRadarScreen(
                    profile = profile,
                    barrioStats = barrioStats,
                    barrioMembersCount = barrioMembersCount,
                    municipalityBarrios = municipalityBarrios,
                    municipalityMembersCount = municipalityMembersCount,
                    trafficLightStatus = trafficLightStatus,
                    alerts = alerts,
                    municipalityAlerts = municipalityAlerts,
                    alertFirstSeenMs = alertFirstSeenMs,
                    reports = reports,
                    municipalityReports = municipalityReports,
                    activeWalkSession = activeWalkSession,
                    walkRemainingSeconds = walkRemainingSeconds,
                    liveGpsLat = liveGpsFix?.latitude,
                    liveGpsLng = liveGpsFix?.longitude,
                    liveGpsAccuracyMeters = liveGpsFix?.accuracyMeters,
                    isLocatingGps = isLocatingGps,
                    onRequestLiveGps = {
                        if (LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
                            fetchLiveGpsNow()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onTriggerPanic = { type, silent ->
                        viewModel.triggerPanicAlert(
                            profile = profile,
                            emergencyType = type,
                            silentMode = silent,
                            latitude = profile.latitude,
                            longitude = profile.longitude
                        )
                    },
                    onUpdateHomeLocation = { lat, lng ->
                        viewModel.updateHomeLocation(lat, lng)
                    },
                    onOpenAlert = onOpenAlert,
                    onOpenReportDialog = {
                        activeTab = MainTab.REPORTS
                        showCreateReportDialog = true
                    },
                    onStartLocalSimulacro = onStartSimulacro,
                    onMarkWalkArrived = { id -> viewModel.markArrivedSafe(id) },
                    onOpenWalkSetup = {
                        activeTab = MainTab.EMERGENCY
                        showWalkSetupDialog = true
                    },
                    onActivatePlusTrial = {
                        viewModel.activatePlusOrRequest(profile, "PRUEBA-7-DIAS", true)
                    },
                    onGoToAccountTab = { activeTab = MainTab.ACCOUNT }
                )

                MainTab.REPORTS -> ReportsFeedScreen(
                    profile = profile,
                    reports = reports,
                    showCreateDialog = showCreateReportDialog,
                    onOpenCreateDialog = { showCreateReportDialog = true },
                    onDismissCreateDialog = { showCreateReportDialog = false },
                    onSubmitReport = { category, locLabel, desc, lat, lng, photo ->
                        viewModel.submitReport(profile, category, locLabel, desc, lat, lng, photo)
                    },
                    onConfirmReport = { reportId -> viewModel.confirmReport(reportId) },
                    onResolveReport = { reportId -> viewModel.resolveReport(reportId) },
                    onDeleteReport = { reportId -> viewModel.deleteReport(reportId) },
                    onActivatePlusTrial = {
                        viewModel.activatePlusOrRequest(profile, "PRUEBA-7-DIAS", true)
                    }
                )

                MainTab.CHAT -> BarrioChatScreen(
                    profile = profile,
                    neighborsCount = maxOf(barrioMembersCount, barrioStats?.registeredCount ?: 0L, 1L),
                    activeAlerts = alerts,
                    alertFirstSeenMs = alertFirstSeenMs,
                    messages = barrioChatMessages,
                    onSendMessage = { text -> viewModel.sendBarrioChatMessage(profile, text) },
                    onDeleteMessage = { msgId -> viewModel.deleteBarrioChatMessage(profile.barrioId, msgId) },
                    onOpenAlert = onOpenAlert,
                    onDeleteAlert = { alertId ->
                        onStopSiren()
                        viewModel.deleteAlert(alertId)
                    }
                )

                MainTab.EMERGENCY -> EmergencyDirectoryScreen(
                    profile = profile,
                    activeWalkSession = activeWalkSession,
                    walkRemainingSeconds = walkRemainingSeconds,
                    showWalkSetupDialog = showWalkSetupDialog,
                    onOpenWalkSetup = { showWalkSetupDialog = true },
                    onDismissWalkSetup = { showWalkSetupDialog = false },
                    onStartWalkSession = { dest, mins, notifyName, transportType, transportLine, locLabel, lat, lng, liveActive ->
                        val initLat = lat ?: liveGpsFix?.latitude
                        val initLng = lng ?: liveGpsFix?.longitude
                        val initLabel = locLabel.ifBlank { liveGpsFix?.addressLabel.orEmpty() }
                        viewModel.startWalkSession(
                            destinationLabel = dest,
                            durationMinutes = mins,
                            notifyTargetName = notifyName,
                            transportType = transportType,
                            transportLine = transportLine,
                            currentLocationLabel = initLabel,
                            currentLat = initLat,
                            currentLng = initLng,
                            liveLocationActive = liveActive
                        )
                    },
                    onRefreshWalkLocation = { session ->
                        if (LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
                            scope.launch {
                                val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
                                if (fix != null) {
                                    liveGpsFix = fix
                                    val label = fix.addressLabel ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
                                    viewModel.updateWalkLiveLocation(session.id, fix.latitude, fix.longitude, label, true)
                                }
                            }
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onMarkWalkArrived = { id -> viewModel.markArrivedSafe(id) },
                    onActivatePlusTrial = {
                        viewModel.activatePlusOrRequest(profile, "PRUEBA-7-DIAS", true)
                    }
                )

                MainTab.ACCOUNT -> AccountNetworkScreen(
                    profile = profile,
                    barrioStats = barrioStats,
                    cameraInquiries = cameraInquiries,
                    isBusy = isBusy,
                    onActivatePlusTrial = { ref, trial ->
                        viewModel.activatePlusOrRequest(profile, ref, trial)
                    },
                    onSwitchPlanPreview = { tier -> viewModel.switchPlanPreview(tier) },
                    onUpdateProfile = { name, phone, muni, bId, bName, addr, lat, lng ->
                        viewModel.updateProfile(name, phone, muni, bId, bName, addr, lat, lng)
                    },
                    onUpdateTrustedContact = { name, phone -> viewModel.updateTrustedContact(name, phone) },
                    onUpdateMedicalInfo = { conditions, meds, notes ->
                        viewModel.updateMedicalInfo(conditions, meds, notes)
                    },
                    onSubmitCameraInquiry = { type, notes ->
                        viewModel.submitCameraInquiry(profile, type, notes)
                    },
                    onStartLocalSimulacro = onStartSimulacro,
                    onSignOut = onSignOut
                )
            }
        }
    }
}
