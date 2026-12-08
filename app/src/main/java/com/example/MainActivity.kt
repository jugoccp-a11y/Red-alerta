package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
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
import com.example.utils.LocalAlertPlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab {
    RADAR,
    REPORTS,
    CHAT,
    EMERGENCY,
    ACCOUNT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RedActivaTheme(darkTheme = true) {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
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
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localAlertPlayer = remember(context) { LocalAlertPlayer(context) }

    DisposableEffect(Unit) {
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
                    onRegister = { fullName, phone, municipality, barrioId, barrioName, address, lat, lng, invite, tName, tPhone ->
                        viewModel.registerProfile(
                            fullName, phone, municipality, barrioId, barrioName, address, lat, lng, invite, tName, tPhone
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
                        localAlertPlayer.startSirenAndVibration(scope, durationMillis = 8_000L)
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
    onOpenAlert: (PanicAlert) -> Unit,
    onCloseAlertScreen: () -> Unit,
    onStartSimulacro: () -> Unit,
    onStopSiren: () -> Unit,
    viewModel: RedActivaViewModel,
    onSignOut: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(MainTab.RADAR) }
    var showCreateReportDialog by remember { mutableStateOf(false) }
    var showWalkSetupDialog by remember { mutableStateOf(false) }

    val activeWalkSession = remember(walkSessions) {
        walkSessions.firstOrNull { it.status == "ACTIVE" }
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
        ActiveAlertScreen(
            alert = openedAlert,
            profile = profile,
            messages = if (isSim) simulacroMessages else alertMessages,
            cooldownSeconds = chatCooldownSeconds,
            isSimulacro = isSim,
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
                    reports = reports,
                    municipalityReports = municipalityReports,
                    activeWalkSession = activeWalkSession,
                    walkRemainingSeconds = walkRemainingSeconds,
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
                    onActivatePlusTrial = {
                        viewModel.activatePlusOrRequest(profile, "PRUEBA-7-DIAS", true)
                    }
                )

                MainTab.CHAT -> BarrioChatScreen(
                    profile = profile,
                    neighborsCount = maxOf(barrioMembersCount, barrioStats?.registeredCount ?: 0L, 1L),
                    activeAlerts = alerts,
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
                    onStartWalkSession = { dest, mins, notifyName ->
                        viewModel.startWalkSession(dest, mins, notifyName)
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
                    onUpdateTrustedContact = { name, phone -> viewModel.updateTrustedContact(name, phone) },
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
