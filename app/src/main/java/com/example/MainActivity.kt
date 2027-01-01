package com.example

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.ActiveZoneInfo
import com.example.data.ActivationCodeEntry
import com.example.data.AndroidReleaseInfo
import com.example.data.AppMonetizationConfig
import com.example.data.BarrioStats
import com.example.data.CameraInquiry
import com.example.data.EmergencyType
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.FamilyQuickMessage
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalWeatherInfo
import com.example.data.MunicipalityChatMessage
import com.example.data.NeighborhoodSponsor
import com.example.data.PanicAlert
import com.example.data.PlanTier
import com.example.data.PlusRequest
import com.example.data.RedActivaRepository
import com.example.data.RelativeHabitualZone
import com.example.data.ReportComment
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.service.DailyCheckInScheduler
import com.example.service.RedActivaAlertMonitorService
import com.example.ui.components.EmergencyTutorialsBottomSheet
import com.example.ui.components.FeatureGuideBottomSheet
import com.example.ui.components.FeatureGuideEntry
import com.example.ui.components.HelpPillButton
import com.example.ui.components.RedActivaAtmosphericBackground
import com.example.ui.components.RotatingLocalSponsorBanner
import com.example.ui.components.StartIoCompactBottomBanner
import com.example.ui.screens.AccountNetworkScreen
import com.example.ui.screens.ActiveAlertScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BarrioChatScreen
import com.example.ui.screens.FamiliaScreen
import com.example.ui.screens.LiveFamilyMapScreen
import com.example.ui.screens.MapRadarScreen
import com.example.ui.screens.MunicipioScreen
import com.example.ui.screens.PreviewMainContent
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.QuickChatScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.RelativeHabitualZonesScreen
import com.example.ui.screens.ReportsFeedScreen
import com.example.ui.screens.resolvedRelativeName
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.RedActivaTheme
import com.example.ui.theme.SafeEmerald
import com.example.ui.viewmodel.RedActivaViewModel
import com.example.ui.viewmodel.UiState
import com.example.utils.AlertMonitorPrefs
import com.example.utils.AlertNotificationHelper
import com.example.utils.AppThemePrefs
import com.example.utils.CommunityBadgesPrefs
import com.example.utils.EmergencyActions
import com.example.utils.EmergencyAudioController
import com.example.utils.FamilySafetyPrefs
import com.example.utils.LocalAlertPlayer
import com.example.utils.LocationAccuracyHelper
import com.example.utils.MonetizationManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private enum class MainTab {
    RADAR,
    FAMILY,
    CHAT,
    MUNICIPALITY,
    REPORTS
}

class MainActivity : ComponentActivity() {
    private var pendingNotificationAlertId by mutableStateOf<String?>(null)
    private var pendingOpenFamilyTab by mutableStateOf(false)
    private var activeStopSirenAction: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        handleLockScreenWake(intent)
        consumeIntentExtras(intent)
        DailyCheckInScheduler.scheduleIfEnabled(this)
        setContent {
            var darkThemeEnabled by remember { mutableStateOf(AppThemePrefs.isDarkTheme(this)) }
            LaunchedEffect(darkThemeEnabled) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkThemeEnabled) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkThemeEnabled) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }
            RedActivaTheme(darkTheme = darkThemeEnabled) {
                AppContent(
                    darkThemeEnabled = darkThemeEnabled,
                    onToggleDarkTheme = { enabled ->
                        darkThemeEnabled = enabled
                        AppThemePrefs.setDarkTheme(this, enabled)
                    },
                    pendingNotificationAlertId = pendingNotificationAlertId,
                    pendingOpenFamilyTab = pendingOpenFamilyTab,
                    onRegisterStopSiren = { callback -> activeStopSirenAction = callback },
                    onSilenceAllSirens = { silenceAllActiveSirens() },
                    onConsumeNotificationAlertId = { pendingNotificationAlertId = null },
                    onConsumeOpenFamilyTab = { pendingOpenFamilyTab = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLockScreenWake(intent)
        consumeIntentExtras(intent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
        ) {
            if (EmergencyAudioController.isEmergencyPlaying()) {
                val activeId = EmergencyAudioController.activeAlertId
                silenceAlertOnly(activeId)
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun silenceAlertOnly(alertId: String?) {
        if (!alertId.isNullOrBlank()) {
            AlertMonitorPrefs.markAlertSilenced(this, alertId)
            AlertNotificationHelper.markEmergencyNotificationSilenced(this, alertId)
            EmergencyAudioController.stopIfAlert(alertId)
        } else {
            val currentId = EmergencyAudioController.activeAlertId
            if (!currentId.isNullOrBlank()) {
                AlertMonitorPrefs.markAlertSilenced(this, currentId)
                AlertNotificationHelper.markEmergencyNotificationSilenced(this, currentId)
            }
            EmergencyAudioController.stopAll()
        }
        activeStopSirenAction?.invoke()
        if (AlertMonitorPrefs.isEnabled(this)) {
            runCatching {
                startService(
                    Intent(this, RedActivaAlertMonitorService::class.java).apply {
                        action = RedActivaAlertMonitorService.ACTION_STOP_SIREN
                        if (!alertId.isNullOrBlank()) {
                            putExtra(AlertNotificationHelper.EXTRA_ALERT_ID, alertId)
                        }
                    }
                )
            }
        }
    }

    private fun silenceAllActiveSirens() {
        silenceAlertOnly(EmergencyAudioController.activeAlertId)
    }

    private fun consumeIntentExtras(intent: Intent?) {
        val alertId = intent?.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_ID)
        val shouldSilenceOnOpen = intent?.getBooleanExtra(AlertNotificationHelper.EXTRA_SILENCE_ON_OPEN, false) == true
        if (!alertId.isNullOrBlank()) {
            pendingNotificationAlertId = alertId
            // No silenciar automáticamente al despertar pantalla bloqueada por Full-Screen Intent:
            // solo silenciar si el intent lo pidió explícitamente o si el usuario toca "Silenciar esta alerta" / tecla volumen.
            if (shouldSilenceOnOpen) {
                silenceAlertOnly(alertId)
            }
        }
        if (intent?.getBooleanExtra(AlertNotificationHelper.EXTRA_OPEN_FAMILY_TAB, false) == true) {
            pendingOpenFamilyTab = true
        }
    }

    private fun handleLockScreenWake(intent: Intent?) {
        val hasAlertIntent = !intent?.getStringExtra(AlertNotificationHelper.EXTRA_ALERT_ID).isNullOrBlank()
        if (!hasAlertIntent) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}

@Composable
fun AppContent(
    darkThemeEnabled: Boolean = true,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    pendingNotificationAlertId: String? = null,
    pendingOpenFamilyTab: Boolean = false,
    onRegisterStopSiren: ((() -> Unit)?) -> Unit = {},
    onSilenceAllSirens: () -> Unit = {},
    onConsumeNotificationAlertId: () -> Unit = {},
    onConsumeOpenFamilyTab: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var showPreAuthPrivacy by rememberSaveable { mutableStateOf(false) }
    var isPreviewMode by rememberSaveable { mutableStateOf(false) }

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
        if (showPreAuthPrivacy) {
            PrivacyPolicyScreen(onBack = { showPreAuthPrivacy = false })
        } else if (isPreviewMode) {
            PreviewMainContent(
                darkThemeEnabled = darkThemeEnabled,
                onToggleDarkTheme = onToggleDarkTheme,
                onExitPreviewToSignIn = { isPreviewMode = false }
            )
        } else {
            AuthScreen(
                onOpenPrivacyPolicy = { showPreAuthPrivacy = true },
                onEnterPreviewMode = { isPreviewMode = true },
                onAuthSuccess = {
                    isPreviewMode = false
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName.orEmpty()
        key(uid) {
            AuthenticatedShell(
                currentUserId = uid,
                defaultDisplayName = displayName,
                darkThemeEnabled = darkThemeEnabled,
                onToggleDarkTheme = onToggleDarkTheme,
                pendingNotificationAlertId = pendingNotificationAlertId,
                pendingOpenFamilyTab = pendingOpenFamilyTab,
                onRegisterStopSiren = onRegisterStopSiren,
                onSilenceAllSirens = onSilenceAllSirens,
                onConsumeNotificationAlertId = onConsumeNotificationAlertId,
                onConsumeOpenFamilyTab = onConsumeOpenFamilyTab,
                onSignOut = {
                    RedActivaAlertMonitorService.stop(context)
                    AlertMonitorPrefs.clearTarget(context)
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
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    pendingNotificationAlertId: String?,
    pendingOpenFamilyTab: Boolean,
    onRegisterStopSiren: ((() -> Unit)?) -> Unit,
    onSilenceAllSirens: () -> Unit,
    onConsumeNotificationAlertId: () -> Unit,
    onConsumeOpenFamilyTab: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localAlertPlayer = remember(context) { LocalAlertPlayer(context) }

    DisposableEffect(Unit) {
        AlertNotificationHelper.ensureChannel(context)
        onRegisterStopSiren {
            EmergencyAudioController.stopAll()
            localAlertPlayer.stopEmergencyOnly()
        }
        onDispose {
            onRegisterStopSiren(null)
            val activeId = EmergencyAudioController.activeAlertId
            val shouldHandoff = EmergencyAudioController.isEmergencyPlaying() &&
                !activeId.isNullOrBlank() &&
                !AlertMonitorPrefs.isAlertSilenced(context, activeId) &&
                AlertMonitorPrefs.isEnabled(context)
            localAlertPlayer.stopEmergencyOnly()
            if (shouldHandoff) {
                Log.i("RedActivaPanic", "MainActivity onDispose durante alerta activa=$activeId; delegando al Service.")
                RedActivaAlertMonitorService.startOrUpdate(context)
            }
        }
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
    val activeZoneState by viewModel.activeZoneState.collectAsStateWithLifecycle()
    val followCurrentGps by viewModel.followCurrentGps.collectAsStateWithLifecycle()
    val liveGpsFix by viewModel.liveGpsFix.collectAsStateWithLifecycle()
    val barrioStatsState by viewModel.barrioStatsState.collectAsStateWithLifecycle()
    val barrioMembersCountState by viewModel.barrioMembersCountState.collectAsStateWithLifecycle()
    val municipalityBarriosState by viewModel.municipalityBarriosState.collectAsStateWithLifecycle()
    val municipalityMembersCountState by viewModel.municipalityMembersCountState.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val municipalityAlertsState by viewModel.municipalityAlertsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val municipalityReportsState by viewModel.municipalityReportsState.collectAsStateWithLifecycle()
    val municipalityChatMessagesState by viewModel.municipalityChatMessagesState.collectAsStateWithLifecycle()
    val familyLinksState by viewModel.familyLinksState.collectAsStateWithLifecycle()
    val selectedQuickChatLinkId by viewModel.selectedQuickChatLinkId.collectAsStateWithLifecycle()
    val quickChatMessagesState by viewModel.quickChatMessagesState.collectAsStateWithLifecycle()
    val recentIncomingQuickMessages by viewModel.recentIncomingQuickMessages.collectAsStateWithLifecycle()
    val relativeHabitualZonesState by viewModel.relativeHabitualZonesState.collectAsStateWithLifecycle()
    val familyLiveLocationsState by viewModel.familyLiveLocationsState.collectAsStateWithLifecycle()
    val municipalBulletins by viewModel.municipalBulletins.collectAsStateWithLifecycle()
    val municipalWeather by viewModel.municipalWeather.collectAsStateWithLifecycle()
    val isLoadingBulletins by viewModel.isLoadingBulletins.collectAsStateWithLifecycle()
    val walkSessionsState by viewModel.walkSessionsState.collectAsStateWithLifecycle()
    val cameraInquiriesState by viewModel.cameraInquiriesState.collectAsStateWithLifecycle()
    val myPlusRequestsState by viewModel.myPlusRequestsState.collectAsStateWithLifecycle()
    val activeGlobalSponsorsState by viewModel.activeGlobalSponsorsState.collectAsStateWithLifecycle()
    val monetizationConfigState by viewModel.monetizationConfigState.collectAsStateWithLifecycle()
    val adminPlusRequestsState by viewModel.adminPlusRequestsState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminActivationCodesState by viewModel.adminActivationCodesState.collectAsStateWithLifecycle()
    val adminAllSponsorsState by viewModel.adminAllSponsorsState.collectAsStateWithLifecycle()
    val adminCameraInquiriesState by viewModel.adminCameraInquiriesState.collectAsStateWithLifecycle()
    val activeStartIoAppId by MonetizationManager.activeStartIoAppId.collectAsStateWithLifecycle()
    val alertMessagesState by viewModel.alertMessagesState.collectAsStateWithLifecycle()
    val reportCommentsState by viewModel.reportCommentsState.collectAsStateWithLifecycle()
    val trafficLightStatus by viewModel.trafficLightStatus.collectAsStateWithLifecycle()
    val selectedAlertId by viewModel.selectedAlertId.collectAsStateWithLifecycle()
    val simulacroAlert by viewModel.simulacroAlert.collectAsStateWithLifecycle()
    val simulacroMessages by viewModel.simulacroMessages.collectAsStateWithLifecycle()
    val chatCooldownSeconds by viewModel.chatCooldownSeconds.collectAsStateWithLifecycle()
    val walkRemainingSeconds by viewModel.walkRemainingSeconds.collectAsStateWithLifecycle()
    val walkPreWarningSeconds by viewModel.walkPreWarningSeconds.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isSendingFamilyRequest by viewModel.isSendingFamilyRequest.collectAsStateWithLifecycle()

    val monetizationConfig = (monetizationConfigState as? UiState.Success)?.data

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
                val activeZone = activeZoneState ?: ActiveZoneInfo(
                    municipality = profile.municipality,
                    muniChatId = com.example.data.BuenosAiresCatalog.municipalityChatId(profile.municipality),
                    barrioId = profile.barrioId,
                    barrioName = profile.barrioName,
                    centerLat = profile.latitude,
                    centerLng = profile.longitude,
                    trackingLiveGps = false,
                    awayFromHome = false
                )

                RedActivaMainContent(
                    profile = profile,
                    darkThemeEnabled = darkThemeEnabled,
                    onToggleDarkTheme = onToggleDarkTheme,
                    activeZone = activeZone,
                    followCurrentGps = followCurrentGps,
                    liveGpsFix = liveGpsFix,
                    barrioStats = (barrioStatsState as? UiState.Success)?.data,
                    barrioMembersCount = (barrioMembersCountState as? UiState.Success)?.data ?: run {
                        if (barrioMembersCountState is UiState.Error) {
                            Log.e("RedActivaPresence", "Error barrioMembersCountState: ${(barrioMembersCountState as UiState.Error).message}")
                        }
                        0L
                    },
                    municipalityBarrios = (municipalityBarriosState as? UiState.Success)?.data.orEmpty(),
                    municipalityMembersCount = (municipalityMembersCountState as? UiState.Success)?.data ?: run {
                        if (municipalityMembersCountState is UiState.Error) {
                            Log.e("RedActivaPresence", "Error municipalityMembersCountState: ${(municipalityMembersCountState as UiState.Error).message}")
                        }
                        0L
                    },
                    trafficLightStatus = trafficLightStatus,
                    alerts = (alertsState as? UiState.Success)?.data.orEmpty(),
                    alertsLoaded = alertsState is UiState.Success,
                    municipalityAlerts = (municipalityAlertsState as? UiState.Success)?.data.orEmpty(),
                    reports = (reportsState as? UiState.Success)?.data.orEmpty(),
                    municipalityReports = (municipalityReportsState as? UiState.Success)?.data.orEmpty(),
                    municipalityChatMessages = (municipalityChatMessagesState as? UiState.Success)?.data.orEmpty(),
                    familyLinks = (familyLinksState as? UiState.Success)?.data ?: run {
                        if (familyLinksState is UiState.Error) {
                            Log.e("RedActivaData", "Error familyLinksState: ${(familyLinksState as UiState.Error).message}")
                        }
                        emptyList()
                    },
                    selectedQuickChatLinkId = selectedQuickChatLinkId,
                    quickChatMessages = (quickChatMessagesState as? UiState.Success)?.data.orEmpty(),
                    recentIncomingQuickMessages = recentIncomingQuickMessages,
                    relativeHabitualZones = (relativeHabitualZonesState as? UiState.Success)?.data.orEmpty(),
                    familyLiveLocations = (familyLiveLocationsState as? UiState.Success)?.data.orEmpty(),
                    municipalBulletins = municipalBulletins,
                    municipalWeather = municipalWeather,
                    isLoadingBulletins = isLoadingBulletins,
                    walkSessions = (walkSessionsState as? UiState.Success)?.data.orEmpty(),
                    cameraInquiries = (cameraInquiriesState as? UiState.Success)?.data.orEmpty(),
                    myPlusRequests = (myPlusRequestsState as? UiState.Success)?.data.orEmpty(),
                    activeGlobalSponsors = (activeGlobalSponsorsState as? UiState.Success)?.data.orEmpty(),
                    monetizationConfig = monetizationConfig,
                    startIoAppId = activeStartIoAppId,
                    isOwnerAdmin = viewModel.isOwnerAdmin,
                    adminPlusRequests = (adminPlusRequestsState as? UiState.Success)?.data.orEmpty(),
                    adminUsers = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                    adminActivationCodes = (adminActivationCodesState as? UiState.Success)?.data.orEmpty(),
                    adminAllSponsors = (adminAllSponsorsState as? UiState.Success)?.data.orEmpty(),
                    adminCameraInquiries = (adminCameraInquiriesState as? UiState.Success)?.data.orEmpty(),
                    alertMessages = (alertMessagesState as? UiState.Success)?.data.orEmpty(),
                    reportComments = (reportCommentsState as? UiState.Success)?.data.orEmpty(),
                    selectedAlertId = selectedAlertId,
                    simulacroAlert = simulacroAlert,
                    simulacroMessages = simulacroMessages,
                    chatCooldownSeconds = chatCooldownSeconds,
                    walkRemainingSeconds = walkRemainingSeconds,
                    walkPreWarningSeconds = walkPreWarningSeconds,
                    isBusy = isBusy,
                    isSendingFamilyRequest = isSendingFamilyRequest,
                    snackbarHostState = snackbarHostState,
                    pendingNotificationAlertId = pendingNotificationAlertId,
                    pendingOpenFamilyTab = pendingOpenFamilyTab,
                    onConsumeNotificationAlertId = onConsumeNotificationAlertId,
                    onConsumeOpenFamilyTab = onConsumeOpenFamilyTab,
                    onOpenAlert = { alert ->
                        AlertMonitorPrefs.markAlertSilenced(context, alert.id)
                        AlertNotificationHelper.markEmergencyNotificationSilenced(context, alert.id)
                        EmergencyAudioController.stopIfAlert(alert.id)
                        localAlertPlayer.stopEmergencyOnly()
                        viewModel.selectAlert(alert.id)
                        if (!alert.silentMode) {
                            localAlertPlayer.triggerShortHaptic()
                        }
                    },
                    onCloseAlertScreen = {
                        onSilenceAllSirens()
                        localAlertPlayer.stopEmergencyOnly()
                        viewModel.selectAlert(null)
                        viewModel.stopSimulacro()
                    },
                    onStartSimulacro = {
                        viewModel.startLocalSimulacro(profile)
                        AlertMonitorPrefs.clearSilencedAlert(context, "simulacro_local_1")
                        localAlertPlayer.startSirenAndVibration(
                            scope = scope,
                            durationMillis = Long.MAX_VALUE,
                            alertId = "simulacro_local_1"
                        )
                        val sampleAlert = PanicAlert(
                            id = "simulacro_local_1",
                            userId = profile.userId,
                            senderName = "${profile.fullName} (Simulacro)",
                            senderAddress = profile.address,
                            barrioId = activeZone.barrioId,
                            barrioName = activeZone.barrioName,
                            municipality = activeZone.municipality,
                            emergencyType = EmergencyType.SECURITY.name,
                            latitude = activeZone.centerLat + 0.0012,
                            longitude = activeZone.centerLng - 0.0009,
                            status = "ACTIVE",
                            medicalConditions = profile.medicalConditions,
                            medications = profile.medications,
                            medicalNotes = profile.medicalNotes
                        )
                        val simDist = GeoUtils.distanceMeters(
                            activeZone.centerLat, activeZone.centerLng, sampleAlert.latitude, sampleAlert.longitude
                        )
                        AlertNotificationHelper.showEmergencyNotification(
                            context = context,
                            alert = sampleAlert,
                            distanceMeters = simDist,
                            activatedAtMs = System.currentTimeMillis(),
                            silenced = false
                        )
                    },
                    onPlayBalancedAlarm = { alertId ->
                        localAlertPlayer.startSirenAndVibration(
                            scope = scope,
                            durationMillis = Long.MAX_VALUE,
                            alertId = alertId
                        )
                    },
                    onPlayArrivalOkChime = {
                        localAlertPlayer.playArrivalOkChime(scope)
                    },
                    onStopSiren = {
                        onSilenceAllSirens()
                        localAlertPlayer.stopEmergencyOnly()
                    },
                    viewModel = viewModel,
                    onSignOut = {
                        scope.launch {
                            withTimeoutOrNull(1200L) {
                                viewModel.markOfflineBeforeSignOut(activeZone)
                            }
                            localAlertPlayer.stop()
                            onSignOut()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RedActivaMainContent(
    profile: UserProfile,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    activeZone: ActiveZoneInfo,
    followCurrentGps: Boolean,
    liveGpsFix: com.example.utils.GpsFixResult?,
    barrioStats: BarrioStats?,
    barrioMembersCount: Long,
    municipalityBarrios: List<BarrioStats>,
    municipalityMembersCount: Long,
    trafficLightStatus: TrafficLightStatus,
    alerts: List<PanicAlert>,
    alertsLoaded: Boolean = true,
    municipalityAlerts: List<PanicAlert>,
    reports: List<IncidentReport>,
    municipalityReports: List<IncidentReport>,
    municipalityChatMessages: List<MunicipalityChatMessage>,
    familyLinks: List<FamilyLink>,
    selectedQuickChatLinkId: String?,
    quickChatMessages: List<FamilyQuickMessage>,
    recentIncomingQuickMessages: List<Pair<String, FamilyQuickMessage>>,
    relativeHabitualZones: List<RelativeHabitualZone>,
    familyLiveLocations: List<FamilyLiveLocation>,
    municipalBulletins: List<MunicipalBulletinItem>,
    municipalWeather: MunicipalWeatherInfo?,
    isLoadingBulletins: Boolean,
    walkSessions: List<WalkSession>,
    cameraInquiries: List<CameraInquiry>,
    myPlusRequests: List<PlusRequest>,
    activeGlobalSponsors: List<NeighborhoodSponsor>,
    monetizationConfig: AppMonetizationConfig?,
    startIoAppId: String,
    isOwnerAdmin: Boolean,
    adminPlusRequests: List<PlusRequest>,
    adminUsers: List<UserProfile>,
    adminActivationCodes: List<ActivationCodeEntry>,
    adminAllSponsors: List<NeighborhoodSponsor>,
    adminCameraInquiries: List<CameraInquiry> = emptyList(),
    alertMessages: List<com.example.data.AlertMessage>,
    reportComments: List<ReportComment>,
    selectedAlertId: String?,
    simulacroAlert: PanicAlert?,
    simulacroMessages: List<com.example.data.AlertMessage>,
    chatCooldownSeconds: Int,
    walkRemainingSeconds: Long,
    walkPreWarningSeconds: Long?,
    isBusy: Boolean,
    isSendingFamilyRequest: Boolean,
    snackbarHostState: SnackbarHostState,
    pendingNotificationAlertId: String?,
    pendingOpenFamilyTab: Boolean,
    onConsumeNotificationAlertId: () -> Unit,
    onConsumeOpenFamilyTab: () -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    onCloseAlertScreen: () -> Unit,
    onStartSimulacro: () -> Unit,
    onPlayBalancedAlarm: (alertId: String?) -> Unit,
    onPlayArrivalOkChime: () -> Unit,
    onStopSiren: () -> Unit,
    viewModel: RedActivaViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.RADAR) }
    var showAccountScreen by rememberSaveable { mutableStateOf(false) }
    var openPlansDirectly by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showCreateReportDialog by remember { mutableStateOf(false) }
    var showWalkSetupDialog by remember { mutableStateOf(false) }
    var showTopHelpSheet by remember { mutableStateOf(false) }
    var showEmergencyTutorialsSheet by remember { mutableStateOf(false) }
    var liveFamilyMapLinkId by rememberSaveable { mutableStateOf<String?>(null) }
    var habitualZonesLinkId by rememberSaveable { mutableStateOf<String?>(null) }
    var habitualZones by remember(profile.userId, profile.latitude, profile.longitude) {
        mutableStateOf(FamilySafetyPrefs.loadZones(context, profile.userId, profile))
    }
    var lastWarnedWalkSignature by remember { mutableStateOf<String?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var hasLocationPermission by remember {
        mutableStateOf(LocationAccuracyHelper.hasFineOrCoarsePermission(context))
    }
    var alertFirstSeenMs by remember { mutableStateOf(emptyMap<String, Long>()) }
    var knownActiveAlertIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastActiveOpenedAlert by remember { mutableStateOf<PanicAlert?>(null) }
    var remoteClosedAlert by remember { mutableStateOf<PanicAlert?>(null) }
    var lastWalkLocationPushMs by remember { mutableLongStateOf(0L) }
    var autoArrivedSessionId by remember { mutableStateOf<String?>(null) }
    val installedVersionCode = remember(context) {
        AlertMonitorPrefs.getInstalledVersionCode(context)
    }
    var androidReleaseInfo by remember { mutableStateOf<AndroidReleaseInfo?>(null) }
    var dismissedReleaseDialogVersion by remember {
        mutableLongStateOf(AlertMonitorPrefs.getDismissedReleaseVersionCode(context))
    }

    LaunchedEffect(profile.userId, installedVersionCode) {
        runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            val snap = FirebaseFirestore.getInstance(dbId)
                .collection("app_config")
                .document("android_release")
                .get()
                .await()
            if (snap.exists()) {
                val remoteCode = snap.getLong("latestVersionCode")
                    ?: (snap.get("latestVersionCode") as? Number)?.toLong()
                    ?: 0L
                val info = AndroidReleaseInfo(
                    latestVersionCode = remoteCode,
                    latestVersionName = snap.getString("latestVersionName").orEmpty().trim(),
                    apkUrl = snap.getString("apkUrl").orEmpty().trim(),
                    changelog = snap.getString("changelog").orEmpty().trim()
                )
                androidReleaseInfo = if (info.latestVersionCode > installedVersionCode && info.hasValidHttpsApkUrl) {
                    info
                } else {
                    null
                }
            } else {
                androidReleaseInfo = null
            }
        }
    }

    val activeWalkSession = remember(walkSessions) {
        walkSessions.firstOrNull { it.status == "ACTIVE" }
    }
    val effectiveUpdateUrl = remember(androidReleaseInfo?.apkUrl) {
        androidReleaseInfo?.apkUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()
    }
    val meetupRoutePathPoints = remember(activeWalkSession, liveGpsFix, familyLiveLocations, activeZone) {
        val session = activeWalkSession
        if (session != null && session.isEnCamino && session.status == "ACTIVE") {
            val startLat = liveGpsFix?.latitude ?: session.currentLat.takeIf { it != 0.0 } ?: activeZone.centerLat
            val startLng = liveGpsFix?.longitude ?: session.currentLng.takeIf { it != 0.0 } ?: activeZone.centerLng
            val relLoc = familyLiveLocations.firstOrNull { it.userId == session.targetRelativeUid && it.hasCoordinates }
            val endLat = relLoc?.latitude ?: session.targetLat.takeIf { it != 0.0 }
            val endLng = relLoc?.longitude ?: session.targetLng.takeIf { it != 0.0 }
            if (endLat != null && endLng != null) {
                listOf(startLat to startLng, endLat to endLng)
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }
    }
    val incomingFamilyCount = remember(familyLinks, profile.userId) {
        familyLinks.count { it.isIncomingPendingFor(profile.userId) }
    }
    val locationRequestCount = remember(familyLinks, profile.userId) {
        familyLinks.count { it.isLocationRequestedFromMe(profile.userId) }
    }
    val awaitingArrivalOkCount = remember(familyLinks, profile.userId) {
        familyLinks.count { it.isAwaitingMyOk(profile.userId) }
    }
    val familyOverdueCount = remember(familyLiveLocations) {
        familyLiveLocations.count { it.walkStatus == "OVERDUE" }
    }
    val familyBadgeCount = incomingFamilyCount + locationRequestCount + awaitingArrivalOkCount + familyOverdueCount

    fun fetchLiveGpsNow() {
        if (isLocatingGps) return
        scope.launch {
            isLocatingGps = true
            val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
            if (fix != null) viewModel.updateLiveGpsFix(fix)
            isLocatingGps = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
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
        val locOk = LocationAccuracyHelper.hasFineOrCoarsePermission(context)
        hasLocationPermission = locOk
        if (locOk) {
            fetchLiveGpsNow()
        }
    }

    // Lectura real de batería para mostrarla a los familiares vinculados
    LaunchedEffect(profile.userId) {
        while (isActive) {
            val (level, charging) = EmergencyActions.readBatteryStatus(context)
            viewModel.updateBatteryStatus(level, charging)
            delay(60_000L)
        }
    }

    // Flujo continuo en tiempo real (cada ~5s / 25m) para actualizar mapa, zonas habituales y GPS familiar
    val isSharingLiveToAnyRelative = remember(familyLinks, profile.userId) {
        familyLinks.any { it.isAccepted && it.isSharingLiveBy(profile.userId) }
    }
    val hasEnabledHabitualZones = remember(habitualZones, relativeHabitualZones, profile.userId) {
        habitualZones.any { it.enabled } ||
            relativeHabitualZones.any { it.enabled && it.targetUid == profile.userId }
    }
    val shouldStreamGps = followCurrentGps ||
        activeWalkSession?.liveLocationActive == true ||
        isSharingLiveToAnyRelative ||
        hasEnabledHabitualZones
    LaunchedEffect(shouldStreamGps, hasLocationPermission) {
        if (!shouldStreamGps || !hasLocationPermission) return@LaunchedEffect
        LocationAccuracyHelper.observeLiveLocationUpdates(
            context = context,
            intervalMillis = 5_000L,
            minDistanceMeters = 25f
        ).collect { fix ->
            viewModel.updateLiveGpsFix(fix)
        }
    }

    // Evaluar entradas/salidas de zonas propias y salidas de zonas marcadas por familiares
    LaunchedEffect(liveGpsFix, profile.userId, relativeHabitualZones) {
        val fix = liveGpsFix ?: return@LaunchedEffect
        val events = FamilySafetyPrefs.evaluateTransitions(
            context = context,
            userId = profile.userId,
            profile = profile,
            latitude = fix.latitude,
            longitude = fix.longitude,
            accuracyMeters = fix.accuracyMeters
        )
        if (events.isNotEmpty()) {
            habitualZones = FamilySafetyPrefs.loadZones(context, profile.userId, profile)
            events.forEach { ev ->
                viewModel.publishHabitualZoneEvent(ev)
            }
        }

        val relativeTransitions = FamilySafetyPrefs.evaluateRelativeZoneTransitions(
            context = context,
            userId = profile.userId,
            zones = relativeHabitualZones,
            latitude = fix.latitude,
            longitude = fix.longitude,
            accuracyMeters = fix.accuracyMeters
        )
        relativeTransitions.forEach { tr ->
            viewModel.publishRelativeZoneEvent(tr.zone, tr.isArrival)
        }
    }

    // Recordatorio previo antes de disparar alarma de atraso (OVERDUE) en Regreso Seguro
    LaunchedEffect(walkPreWarningSeconds, activeWalkSession?.id, activeWalkSession?.durationMinutes) {
        val session = activeWalkSession ?: return@LaunchedEffect
        val remaining = walkPreWarningSeconds ?: return@LaunchedEffect
        val sig = "${session.id}|${session.durationMinutes}"
        if (lastWarnedWalkSignature != sig) {
            lastWarnedWalkSignature = sig
            AlertNotificationHelper.showWalkPreOverdueNotification(
                context = context,
                sessionId = session.id,
                targetName = session.notifyTargetName,
                remainingSeconds = remaining
            )
            onPlayArrivalOkChime()
        }
    }

    // Sincronizar Servicio 24/7 en segundo plano / pantalla bloqueada con la zona activa
    LaunchedEffect(
        profile.userId,
        activeZone.barrioId,
        activeZone.municipality,
        activeZone.centerLat,
        activeZone.centerLng,
        followCurrentGps,
        profile.barrioId,
        profile.municipality
    ) {
        AlertMonitorPrefs.saveTarget(
            context = context,
            userId = profile.userId,
            barrioId = activeZone.barrioId,
            barrioName = activeZone.barrioName,
            municipality = activeZone.municipality,
            lat = activeZone.centerLat,
            lng = activeZone.centerLng,
            followGps = followCurrentGps,
            homeBarrioId = profile.barrioId,
            homeBarrioName = profile.barrioName,
            homeMunicipality = profile.municipality,
            homeLat = profile.latitude,
            homeLng = profile.longitude
        )
        if (AlertMonitorPrefs.isEnabled(context)) {
            RedActivaAlertMonitorService.startOrUpdate(context)
        }
    }

    // Única fuente de verdad para vencimientos, prueba automática por referido y caché de alertas de batería crítica (<15%)
    LaunchedEffect(
        profile.userId,
        profile.planTier,
        profile.planExpiresAtMs,
        profile.referralTrialUsed,
        familyLinks
    ) {
        val effective = com.example.data.resolveEffectivePlan(profile)
        AlertMonitorPrefs.setCachedPlusActive(context, effective.isPlusOrTrial)
        viewModel.checkAndHandlePlanLifecycle(profile, familyLinks)
    }

    LaunchedEffect(monetizationConfig, context) {
        MonetizationManager.updateRemoteConfig(context, monetizationConfig)
    }

    // Auto-limpieza silenciosa cuando el administrador carga la lista de usuarios
    LaunchedEffect(isOwnerAdmin, adminUsers) {
        if (isOwnerAdmin && adminUsers.isNotEmpty()) {
            viewModel.cleanupExpiredUsersAdmin(adminUsers)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activeZone.barrioId, activeZone.municipality) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPresenceNow()
                if (AlertMonitorPrefs.isEnabled(context)) {
                    RedActivaAlertMonitorService.startOrUpdate(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Alarma sonora y notificación compartida (sin duplicar si ya la disparó el Service en segundo plano)
    LaunchedEffect(alerts, alertsLoaded, activeZone.barrioId, activeZone.centerLat, activeZone.centerLng, profile.userId) {
        val now = System.currentTimeMillis()
        val activeAlertsInBarrio = alerts.filter { it.isCurrentlyActive(now) }
        val activeIds = activeAlertsInBarrio.map { it.id }.toSet()
        val closedRemotelyIds = if (alertsLoaded) knownActiveAlertIds - activeIds else emptySet()
        val nonActiveIds = alerts.filter { it.id !in activeIds }.map { it.id }.toSet()
        val cleanupIds = (nonActiveIds + closedRemotelyIds).filter { it.isNotBlank() }.toSet()

        cleanupIds.forEach { closedId ->
            EmergencyAudioController.stopIfAlert(closedId)
            AlertNotificationHelper.cancelEmergencyNotification(context, closedId)
            AlertMonitorPrefs.unmarkAlert(context, closedId)
            AlertMonitorPrefs.clearSilencedAlert(context, closedId)
            if (closedId in closedRemotelyIds) {
                val reason = alerts.firstOrNull { it.id == closedId }?.status?.let { "status=$it" } ?: "eliminada"
                Log.i("RedActivaPanic", "MainActivity: alerta $closedId cerrada remotamente ($reason); audio y notificación detenidos.")
            }
        }
        if (alertsLoaded) {
            knownActiveAlertIds = activeIds
        }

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
        barrioIncoming.forEach { alert ->
            val alreadySilenced = AlertMonitorPrefs.isAlertSilenced(context, alert.id)
            if (AlertMonitorPrefs.markAlertNotifiedIfNew(context, alert.id)) {
                val dist = GeoUtils.distanceMeters(activeZone.centerLat, activeZone.centerLng, alert.latitude, alert.longitude)
                val activatedMs = alert.createdAt?.toDate()?.time ?: updatedFirstSeen[alert.id] ?: now
                Log.i("RedActivaPanic", "MainActivity notificando alerta entrante alertId=${alert.id} dist=${dist.toInt()}m silent=${alert.silentMode} silenced=$alreadySilenced")
                AlertNotificationHelper.showEmergencyNotification(context, alert, dist, activatedMs, silenced = alreadySilenced)
            }
            if (!alert.silentMode && !alreadySilenced && !EmergencyAudioController.isPlayingAlert(alert.id)) {
                Log.i("RedActivaPanic", "MainActivity iniciando alarma sonora para alertId=${alert.id}")
                onPlayBalancedAlarm(alert.id)
            }
        }
    }

    // Solicitudes de vínculo, ubicación en vivo, compartición activa y avisos 'Ya llegué a casa' (con sonido obligatorio)
    LaunchedEffect(familyLinks, profile.userId) {
        val now = System.currentTimeMillis()
        familyLinks.filter { it.isIncomingPendingFor(profile.userId) }.forEach { req ->
            val createdMs = req.createdAt?.toDate()?.time ?: 0L
            if (createdMs > 0L && (now - createdMs) in 0L..(10L * 60L * 1000L)) {
                val reqKey = "linkreq_${req.id}"
                if (AlertMonitorPrefs.markFamilyEventIfNew(context, reqKey)) {
                    AlertNotificationHelper.showFamilyRequestNotification(
                        context = context,
                        linkId = req.id,
                        requesterName = req.requesterName.ifBlank { "Familiar" },
                        relationLabel = req.relationLabel.ifBlank { "Familiar" }
                    )
                    onPlayArrivalOkChime()
                }
            }
        }

        familyLinks.filter { it.isAccepted }.forEach { link ->
            if (link.isLocationRequestedFromMe(profile.userId) && link.locationRequestAtMs > 0L) {
                val reqAgeMs = now - link.locationRequestAtMs
                if (reqAgeMs in 0L..(10L * 60L * 1000L)) {
                    val reqKey = "locreq_${link.id}_${link.locationRequestId}"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, reqKey)) {
                        AlertNotificationHelper.showFamilyLocationRequestNotification(
                            context = context,
                            linkId = link.id,
                            requesterName = link.locationRequestFromName.ifBlank { link.relativeName(profile.userId) }
                        )
                        onPlayArrivalOkChime()
                    }
                }
            }
            if (link.locationShareFromUid.isNotBlank() &&
                link.locationShareFromUid != profile.userId &&
                link.locationShareId.isNotBlank() &&
                link.locationShareAtMs > 0L
            ) {
                val shareAgeMs = now - link.locationShareAtMs
                if (shareAgeMs in 0L..(10L * 60L * 1000L)) {
                    val shareKey = "locshare_${link.id}_${link.locationShareId}"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, shareKey)) {
                        AlertNotificationHelper.showFamilyLiveLocationSharedNotification(
                            context = context,
                            linkId = link.id,
                            sharerName = link.locationShareFromName.ifBlank { link.relativeName(profile.userId) }
                        )
                        onPlayArrivalOkChime()
                    }
                }
            }
            if (link.isAwaitingMyOk(profile.userId) && link.quickChatArrivalId.isNotBlank() && link.quickChatArrivalAtMs > 0L) {
                val arrAgeMs = now - link.quickChatArrivalAtMs
                if (arrAgeMs in 0L..(15L * 60L * 1000L)) {
                    val arrKey = "arr_${link.id}_${link.quickChatArrivalId}"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, arrKey)) {
                        AlertNotificationHelper.showFamilyArrivalOkNotification(
                            context = context,
                            memberId = link.relativeUid(profile.userId),
                            displayName = link.quickChatArrivalFromName.ifBlank { link.relativeName(profile.userId) },
                            destinationLabel = "casa"
                        )
                        onPlayArrivalOkChime()
                    }
                }
            }
        }
    }

    // Mensajes entrantes de Chat Rápido entre familiares (siempre con sonido)
    LaunchedEffect(recentIncomingQuickMessages, familyLinks, profile.userId) {
        val now = System.currentTimeMillis()
        recentIncomingQuickMessages.forEach { (linkId, msg) ->
            val msgMs = msg.createdAt?.toDate()?.time ?: 0L
            if (msgMs > 0L && (now - msgMs) in 0L..(10L * 60L * 1000L)) {
                val qmKey = "qm_${linkId}_${msg.id}"
                if (AlertMonitorPrefs.markFamilyEventIfNew(context, qmKey)) {
                    val fallbackName = familyLinks.firstOrNull { it.id == linkId }?.relativeName(profile.userId) ?: "Familiar"
                    AlertNotificationHelper.showFamilyQuickMessageNotification(
                        context = context,
                        linkId = linkId,
                        msgId = msg.id,
                        senderName = msg.senderName.ifBlank { fallbackName },
                        text = msg.text
                    )
                    onPlayArrivalOkChime()
                }
            }
        }
    }

    // Eventos de familiares en primer plano (cada viaje independiente; estricto < 15 min para no disparar betas viejas)
    LaunchedEffect(familyLiveLocations, profile.userId) {
        val now = System.currentTimeMillis()
        familyLiveLocations.forEach { loc ->
            if (loc.userId == profile.userId) return@forEach

            if (loc.checkInText.isNotBlank() && loc.checkInAtMs > 0L) {
                val ciAge = now - loc.checkInAtMs
                if (ciAge in 0L..(15L * 60L * 1000L)) {
                    val ciKey = "ci_${loc.userId}_${loc.checkInAtMs}"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, ciKey)) {
                        AlertNotificationHelper.showFamilyCheckInNotification(
                            context = context,
                            memberId = loc.userId,
                            eventKey = "ci_${loc.checkInAtMs}",
                            title = "\u2714\uFE0F ${loc.displayName}: Estoy bien",
                            message = loc.checkInText,
                            isZoneAlert = false
                        )
                        onPlayArrivalOkChime()
                    }
                }
            }

            val zoneAudienceMatches = loc.zoneEventNotifyUid.isBlank() || loc.zoneEventNotifyUid == profile.userId
            if (zoneAudienceMatches &&
                loc.zoneEventText.isNotBlank() &&
                loc.zoneEventAtMs > 0L &&
                loc.zoneEventId.isNotBlank()
            ) {
                val zAge = now - loc.zoneEventAtMs
                if (zAge in 0L..(15L * 60L * 1000L)) {
                    val zKey = "zn_${loc.userId}_${loc.zoneEventId}"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, zKey)) {
                        AlertNotificationHelper.showFamilyCheckInNotification(
                            context = context,
                            memberId = loc.userId,
                            eventKey = "zn_${loc.zoneEventId}",
                            title = "\uD83D\uDCCD ${loc.displayName} · Zona habitual",
                            message = loc.zoneEventText,
                            isZoneAlert = true
                        )
                        onPlayArrivalOkChime()
                    }
                }
            }

            val sessionKey = loc.walkSessionId.takeIf { it.isNotBlank() } ?: return@forEach
            val eventTimeMs = loc.walkEventAtMs
            if (eventTimeMs <= 0L) return@forEach
            val ageMs = now - eventTimeMs
            if (ageMs < 0L || ageMs > 15L * 60L * 1000L) return@forEach
            when (loc.walkStatus) {
                "OVERDUE" -> {
                    val key = "${loc.userId}_${sessionKey}_OVERDUE"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, key)) {
                        AlertNotificationHelper.showFamilyStatusNotification(
                            context = context,
                            memberId = loc.userId,
                            title = "\u2757 ${loc.displayName} no confirmó llegada",
                            message = "Se cumplió el tiempo de 'Volviendo a Casa' (${loc.transportLabel}). Última zona: ${loc.locationLabel.ifBlank { loc.destinationLabel }}."
                        )
                        onPlayBalancedAlarm("walk_overdue_${loc.userId}_$sessionKey")
                    }
                }
                "ARRIVED" -> {
                    val key = "${loc.userId}_${sessionKey}_ARRIVED"
                    if (AlertMonitorPrefs.markFamilyEventIfNew(context, key)) {
                        AlertNotificationHelper.showFamilyArrivalOkNotification(
                            context = context,
                            memberId = loc.userId,
                            displayName = loc.displayName,
                            destinationLabel = loc.destinationLabel
                        )
                        onPlayArrivalOkChime()
                    }
                }
            }
        }
    }

    // Publicar cada actualización GPS en vivo mientras esté activo "Volviendo a Casa"
    LaunchedEffect(activeWalkSession?.id, activeWalkSession?.liveLocationActive, liveGpsFix) {
        val session = activeWalkSession ?: return@LaunchedEffect
        val fix = liveGpsFix ?: return@LaunchedEffect
        if (session.status != "ACTIVE" || !session.liveLocationActive) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if ((now - lastWalkLocationPushMs) >= 8_000L) {
            lastWalkLocationPushMs = now
            val label = fix.addressLabel ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
            viewModel.updateWalkLiveLocation(session.id, fix.latitude, fix.longitude, label, true)
        }
    }

    // Cierre automático cuando estás "Voy en camino" y llegás a <= 60 metros del punto de encuentro (luego de 15s)
    LaunchedEffect(activeWalkSession?.id, activeWalkSession?.sessionMode, liveGpsFix, familyLiveLocations) {
        val session = activeWalkSession ?: return@LaunchedEffect
        if (!session.isEnCamino || session.status != "ACTIVE") return@LaunchedEffect
        if (autoArrivedSessionId == session.id) return@LaunchedEffect
        val fix = liveGpsFix ?: return@LaunchedEffect
        val createdMs = session.createdAt?.toDate()?.time ?: 0L
        val elapsedMs = if (createdMs > 0L) (System.currentTimeMillis() - createdMs) else 0L
        if (elapsedMs < 15_000L) return@LaunchedEffect
        val relLiveLoc = familyLiveLocations.firstOrNull { it.userId == session.targetRelativeUid && it.hasCoordinates }
        val tLat = relLiveLoc?.latitude ?: session.targetLat.takeIf { it != 0.0 } ?: return@LaunchedEffect
        val tLng = relLiveLoc?.longitude ?: session.targetLng.takeIf { it != 0.0 } ?: return@LaunchedEffect
        val dist = GeoUtils.distanceMeters(fix.latitude, fix.longitude, tLat, tLng)
        if (dist <= 60.0) {
            autoArrivedSessionId = session.id
            onPlayArrivalOkChime()
            viewModel.markArrivedSafe(
                sessionId = session.id,
                activeSession = session,
                profile = profile,
                familyLinks = familyLinks,
                targetedOnly = true
            )
            snackbarHostState.showSnackbar("✔ ¡Llegaste al encuentro con ${session.notifyTargetName}!")
        }
    }

    LaunchedEffect(pendingNotificationAlertId, alertsLoaded) {
        val id = pendingNotificationAlertId
        if (!id.isNullOrBlank()) {
            onStopSiren()
            showAccountScreen = false
            val now = System.currentTimeMillis()
            val match = alerts.firstOrNull { it.id == id }
            if (alertsLoaded && (match == null || !match.isCurrentlyActive(now))) {
                AlertNotificationHelper.cancelEmergencyNotification(context, id)
                AlertMonitorPrefs.unmarkAlert(context, id)
                AlertMonitorPrefs.clearSilencedAlert(context, id)
                Log.i("RedActivaPanic", "Notificación tocada de alerta ya cerrada/eliminada: alertId=$id")
                snackbarHostState.showSnackbar("Esta alerta ya fue cancelada o finalizada.")
            } else {
                viewModel.selectAlert(id)
            }
            onConsumeNotificationAlertId()
        }
    }

    LaunchedEffect(pendingOpenFamilyTab) {
        if (pendingOpenFamilyTab) {
            showAccountScreen = false
            activeTab = MainTab.FAMILY
            onConsumeOpenFamilyTab()
        }
    }

    // Cerrar automáticamente ActiveAlertScreen si la alerta fue cancelada/resuelta o eliminada remotamente
    LaunchedEffect(selectedAlertId, alerts, alertsLoaded, simulacroAlert) {
        val selId = selectedAlertId
        if (selId.isNullOrBlank() || simulacroAlert != null || selId.startsWith("simulacro_")) {
            if (selId.isNullOrBlank()) {
                lastActiveOpenedAlert = null
            }
            return@LaunchedEffect
        }
        val now = System.currentTimeMillis()
        val match = alerts.firstOrNull { it.id == selId }
        if (match != null && match.isCurrentlyActive(now)) {
            lastActiveOpenedAlert = match
            remoteClosedAlert = null
        } else if (alertsLoaded) {
            val closedSnapshot = (match ?: lastActiveOpenedAlert ?: PanicAlert(id = selId, senderName = "tu familiar o vecino"))
                .copy(status = "RESOLVED")
            val reason = match?.status?.let { "status=$it" } ?: "eliminada"
            EmergencyAudioController.stopIfAlert(selId)
            if (EmergencyAudioController.activeAlertId == selId) {
                onStopSiren()
            }
            AlertNotificationHelper.cancelEmergencyNotification(context, selId)
            AlertMonitorPrefs.unmarkAlert(context, selId)
            AlertMonitorPrefs.clearSilencedAlert(context, selId)
            Log.i("RedActivaPanic", "ActiveAlertScreen cerrada remotamente: alertId=$selId ($reason)")
            if (closedSnapshot.userId == profile.userId) {
                remoteClosedAlert = null
                lastActiveOpenedAlert = null
                onCloseAlertScreen()
            } else {
                remoteClosedAlert = closedSnapshot
                delay(2_000L)
                if (remoteClosedAlert?.id == selId) {
                    remoteClosedAlert = null
                    lastActiveOpenedAlert = null
                    onCloseAlertScreen()
                }
            }
        }
    }

    val openedAlert = remember(selectedAlertId, alerts, simulacroAlert, remoteClosedAlert) {
        when {
            simulacroAlert != null -> simulacroAlert
            remoteClosedAlert != null -> remoteClosedAlert
            selectedAlertId != null -> alerts.firstOrNull { it.id == selectedAlertId && it.isCurrentlyActive() }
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
            onBack = {
                remoteClosedAlert = null
                lastActiveOpenedAlert = null
                onCloseAlertScreen()
            },
            onStopSiren = {
                AlertMonitorPrefs.markAlertSilenced(context, openedAlert.id)
                AlertNotificationHelper.markEmergencyNotificationSilenced(context, openedAlert.id)
                onStopSiren()
            },
            onMarkCalled911 = {
                val profComplete = profile.fullName.isNotBlank() && profile.phone.isNotBlank() && profile.address.isNotBlank() && profile.barrioId.isNotBlank()
                val famCount = familyLinks.count { it.isAccepted }
                val unlocked = CommunityBadgesPrefs.recordAlertAssist(context, profComplete, famCount)
                unlocked.forEach { badgeName -> scope.launch { snackbarHostState.showSnackbar("🏅 Nueva insignia: $badgeName") } }
                viewModel.markCalled911(openedAlert.id, profile.fullName)
            },
            onResolveAlert = {
                onStopSiren()
                viewModel.resolveAlert(openedAlert.id)
            },
            onDeleteAlert = {
                onStopSiren()
                viewModel.deleteAlert(openedAlert.id)
            },
            onSendMessage = { text, quick ->
                val profComplete = profile.fullName.isNotBlank() && profile.phone.isNotBlank() && profile.address.isNotBlank() && profile.barrioId.isNotBlank()
                val famCount = familyLinks.count { it.isAccepted }
                val unlocked = CommunityBadgesPrefs.recordAlertAssist(context, profComplete, famCount)
                unlocked.forEach { badgeName -> scope.launch { snackbarHostState.showSnackbar("🏅 Nueva insignia: $badgeName") } }
                viewModel.sendOperationalMessage(
                    alertId = openedAlert.id,
                    barrioId = activeZone.barrioId,
                    authorName = profile.fullName,
                    text = text,
                    quickAction = quick
                )
            }
        )
        return
    }

    val quickChatLink = remember(selectedQuickChatLinkId, familyLinks) {
        selectedQuickChatLinkId?.let { id -> familyLinks.firstOrNull { it.id == id && it.isAccepted } }
    }
    if (quickChatLink != null) {
        BackHandler { viewModel.selectQuickChatLink(null) }
        QuickChatScreen(
            profile = profile,
            link = quickChatLink,
            messages = quickChatMessages,
            onDismiss = { viewModel.selectQuickChatLink(null) },
            onSendPreset = { text, isArrivedSafe ->
                if (isArrivedSafe) onPlayArrivalOkChime()
                viewModel.sendFamilyQuickMessage(quickChatLink, profile, text, isArrivedSafe)
            },
            onAcknowledgeOkAndClose = {
                onPlayArrivalOkChime()
                viewModel.acknowledgeArrivalOkAndCloseChat(quickChatLink, profile) {
                    viewModel.selectQuickChatLink(null)
                }
            }
        )
        return
    }

    val liveMapLink = remember(liveFamilyMapLinkId, familyLinks) {
        liveFamilyMapLinkId?.let { id -> familyLinks.firstOrNull { it.id == id && it.isAccepted } }
    }
    if (liveMapLink != null) {
        val relUid = liveMapLink.relativeUid(profile.userId)
        val relName = resolvedRelativeName(liveMapLink, profile.userId, profile.fullName)
        val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
        BackHandler { liveFamilyMapLinkId = null }
        LiveFamilyMapScreen(
            relativeName = relName,
            location = relLoc,
            ownLat = liveGpsFix?.latitude ?: activeZone.centerLat,
            ownLng = liveGpsFix?.longitude ?: activeZone.centerLng,
            ownName = profile.fullName,
            activeWalkSession = activeWalkSession,
            onDismiss = { liveFamilyMapLinkId = null }
        )
        return
    }

    val habitualZonesLink = remember(habitualZonesLinkId, familyLinks) {
        habitualZonesLinkId?.let { id -> familyLinks.firstOrNull { it.id == id && it.isAccepted } }
    }
    if (habitualZonesLink != null) {
        val relUid = habitualZonesLink.relativeUid(profile.userId)
        val relLoc = familyLiveLocations.firstOrNull { it.userId == relUid }
        val zonesForLink = remember(relativeHabitualZones, habitualZonesLink.id) {
            relativeHabitualZones.filter { it.linkId == habitualZonesLink.id }
        }
        BackHandler { habitualZonesLinkId = null }
        RelativeHabitualZonesScreen(
            profile = profile,
            activeZone = activeZone,
            link = habitualZonesLink,
            relativeLocation = relLoc,
            zonesForLink = zonesForLink,
            ownHabitualZones = habitualZones,
            liveGpsFix = liveGpsFix,
            isBusy = isBusy,
            onSaveZone = { targetUid, targetName, name, addressLabel, lat, lng, radius, onSaved ->
                viewModel.saveRelativeHabitualZone(
                    link = habitualZonesLink,
                    profile = profile,
                    targetUid = targetUid,
                    targetName = targetName,
                    name = name,
                    addressLabel = addressLabel,
                    latitude = lat,
                    longitude = lng,
                    radiusMeters = radius,
                    onSaved = onSaved
                )
            },
            onSaveOwnHabitualZone = { name, addr, lat, lng, radius ->
                habitualZones = FamilySafetyPrefs.addOrUpdateZone(
                    context = context,
                    userId = profile.userId,
                    profile = profile,
                    name = name,
                    addressLabel = addr,
                    latitude = lat,
                    longitude = lng,
                    radiusMeters = radius
                )
            },
            onToggleZone = { zoneId, enabled ->
                viewModel.toggleRelativeHabitualZone(habitualZonesLink.id, zoneId, enabled)
            },
            onDeleteZone = { zoneId ->
                viewModel.deleteRelativeHabitualZone(habitualZonesLink.id, zoneId)
            },
            onDismiss = { habitualZonesLinkId = null }
        )
        return
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
        return
    }

    if (showAccountScreen) {
        BackHandler { showAccountScreen = false }
    }

    val badgeProfileComplete = remember(profile) {
        profile.fullName.isNotBlank() &&
            profile.phone.isNotBlank() &&
            profile.address.isNotBlank() &&
            profile.barrioId.isNotBlank()
    }
    val acceptedFamilyCountForBadges = remember(familyLinks) {
        familyLinks.count { it.isAccepted }
    }
    LaunchedEffect(profile.userId, badgeProfileComplete, acceptedFamilyCountForBadges) {
        if (profile.userId.isNotBlank()) {
            val unlocked = CommunityBadgesPrefs.recordAppOpen(
                context = context,
                profileComplete = badgeProfileComplete,
                acceptedFamilyCount = acceptedFamilyCountForBadges
            )
            unlocked.forEach { badgeName ->
                snackbarHostState.showSnackbar("🏅 Nueva insignia: $badgeName")
            }
        }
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
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 1.dp,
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
                                if (showAccountScreen) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IconButton(
                                            onClick = { showAccountScreen = false },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Volver",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Mi Red y Perfil",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${profile.barrioName} (${profile.municipality})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_red_activa_emblem),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val topZoneLabel = if (activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true)) {
                                                activeZone.municipality
                                            } else {
                                                "${activeZone.barrioName}, ${activeZone.municipality}"
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (activeZone.awayFromHome) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.secondary)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                }
                                                Text(
                                                    text = if (activeZone.awayFromHome) {
                                                        "En vivo: $topZoneLabel"
                                                    } else {
                                                        topZoneLabel
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (activeZone.awayFromHome) {
                                                        MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    },
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HelpPillButton(
                                            onClick = { showTopHelpSheet = true },
                                            testTag = "top_help_button",
                                            compact = true
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 38.dp)
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    RoundedCornerShape(999.dp)
                                                )
                                                .clickable { showAccountScreen = true }
                                                .testTag("open_account_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AccountCircle,
                                                    contentDescription = "Abrir Mi Red y perfil",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = stringResource(R.string.nav_account),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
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
                        if (!showAccountScreen && !isWideOrLandscape) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ResponsiveBottomNavItem(
                                    label = stringResource(R.string.nav_radar),
                                    selected = activeTab == MainTab.RADAR,
                                    icon = if (activeTab == MainTab.RADAR) Icons.Filled.Map else Icons.Outlined.Map,
                                    badgeCount = 0,
                                    tag = "nav_radar",
                                    onClick = { activeTab = MainTab.RADAR },
                                    modifier = Modifier.weight(1f)
                                )
                                ResponsiveBottomNavItem(
                                    label = stringResource(R.string.nav_family),
                                    selected = activeTab == MainTab.FAMILY,
                                    icon = if (activeTab == MainTab.FAMILY) Icons.Filled.FamilyRestroom else Icons.Outlined.FamilyRestroom,
                                    badgeCount = familyBadgeCount,
                                    tag = "nav_family",
                                    onClick = { activeTab = MainTab.FAMILY },
                                    modifier = Modifier.weight(1f)
                                )
                                ResponsiveBottomNavItem(
                                    label = stringResource(R.string.nav_chat),
                                    selected = activeTab == MainTab.CHAT,
                                    icon = if (activeTab == MainTab.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                    badgeCount = 0,
                                    tag = "nav_chat",
                                    onClick = { activeTab = MainTab.CHAT },
                                    modifier = Modifier.weight(1f)
                                )
                                ResponsiveBottomNavItem(
                                    label = stringResource(R.string.nav_municipality),
                                    selected = activeTab == MainTab.MUNICIPALITY,
                                    icon = if (activeTab == MainTab.MUNICIPALITY) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance,
                                    badgeCount = 0,
                                    tag = "nav_municipality",
                                    onClick = { activeTab = MainTab.MUNICIPALITY },
                                    modifier = Modifier.weight(1f)
                                )
                                ResponsiveBottomNavItem(
                                    label = stringResource(R.string.nav_feed),
                                    selected = activeTab == MainTab.REPORTS,
                                    icon = if (activeTab == MainTab.REPORTS) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt,
                                    badgeCount = 0,
                                    tag = "nav_feed",
                                    onClick = { activeTab = MainTab.REPORTS },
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
                                .testTag("footer_rights")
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
                if (isWideOrLandscape && !showAccountScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp)
                    ) {
                        NavigationRailItem(
                            selected = activeTab == MainTab.RADAR,
                            onClick = { activeTab = MainTab.RADAR },
                            icon = { Icon(if (activeTab == MainTab.RADAR) Icons.Filled.Map else Icons.Outlined.Map, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_radar), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("nav_radar")
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.FAMILY,
                            onClick = { activeTab = MainTab.FAMILY },
                            icon = {
                                BadgedBox(badge = { if (familyBadgeCount > 0) Badge(containerColor = PanicCrimson) { Text("$familyBadgeCount") } }) {
                                    Icon(if (activeTab == MainTab.FAMILY) Icons.Filled.FamilyRestroom else Icons.Outlined.FamilyRestroom, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(R.string.nav_family), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("nav_family")
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.CHAT,
                            onClick = { activeTab = MainTab.CHAT },
                            icon = { Icon(if (activeTab == MainTab.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_chat), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("nav_chat")
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.MUNICIPALITY,
                            onClick = { activeTab = MainTab.MUNICIPALITY },
                            icon = { Icon(if (activeTab == MainTab.MUNICIPALITY) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_municipality), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("nav_municipality")
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.REPORTS,
                            onClick = { activeTab = MainTab.REPORTS },
                            icon = { Icon(if (activeTab == MainTab.REPORTS) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_feed), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("nav_feed")
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showAccountScreen) {
                AccountNetworkScreen(
                    profile = profile,
                    barrioStats = barrioStats,
                    cameraInquiries = cameraInquiries,
                    myPlusRequests = myPlusRequests,
                    monetizationConfig = monetizationConfig,
                    androidReleaseInfo = androidReleaseInfo,
                    isOwnerAdmin = isOwnerAdmin,
                    adminPlusRequests = adminPlusRequests,
                    adminUsers = adminUsers,
                    adminActivationCodes = adminActivationCodes,
                    adminAllSponsors = adminAllSponsors,
                    adminCameraInquiries = adminCameraInquiries,
                    acceptedFamilyCount = acceptedFamilyCountForBadges,
                    activeNeighborsCount = maxOf(municipalityMembersCount, barrioMembersCount),
                    isBusy = isBusy,
                    onSubmitPlusPayment = { ref -> viewModel.submitPlusPayment(profile, ref) },
                    onRedeemActivationCode = { code, onDone -> viewModel.redeemActivationCode(code, onDone) },
                    onDowngradeToFree = { viewModel.downgradeToFreePlan() },
                    onApprovePlusRequestAdmin = { req -> viewModel.approvePlusRequestAdmin(req) },
                    onRejectPlusRequestAdmin = { id -> viewModel.rejectPlusRequestAdmin(id) },
                    onSetUserPlanAdmin = { uid, name, tier, durationDays, existingExpiresAtMs ->
                        viewModel.setUserPlanAdmin(uid, name, tier, durationDays, com.example.data.PlanSource.MANUAL, existingExpiresAtMs)
                    },
                    onDeleteUserAdmin = { uid, name, code -> viewModel.deleteUserAdmin(uid, name, code) },
                    onGenerateActivationCodeAdmin = { note, onCreated -> viewModel.generateActivationCodeAdmin(note, onCreated) },
                    onUpdateSponsorStatusAdmin = { id, active, status -> viewModel.updateSponsorStatusAdmin(id, active, status) },
                    onDeleteSponsorAdmin = { id, bName -> viewModel.deleteSponsorAdmin(id, bName) },
                    onCreateSponsorAdmin = { bName, cat, desc, phone, muni, onDone ->
                        viewModel.createSponsorAdmin(bName, cat, desc, phone, muni, onDone)
                    },
                    onSaveMonetizationConfigAdmin = { appId, alias, verifyUrl, sponsorArs, plusArs, latestVerCode, latestVerName, updUrl ->
                        viewModel.saveMonetizationConfigAdmin(appId, alias, verifyUrl, sponsorArs, plusArs, latestVerCode, latestVerName, updUrl)
                    },
                    onUpdateCameraInquiryStatusAdmin = { id, status ->
                        viewModel.updateCameraInquiryStatusAdmin(id, status)
                    },
                    onDeleteCameraInquiryAdmin = { id ->
                        viewModel.deleteCameraInquiryAdmin(id)
                    },
                    onNotifyMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    onUpdateProfile = { name, phone, muni, bId, bName, addr, lat, lng ->
                        viewModel.updateProfile(name, phone, muni, bId, bName, addr, lat, lng)
                    },
                    onUpdateMedicalInfo = { conditions, meds, notes ->
                        viewModel.updateMedicalInfo(conditions, meds, notes)
                    },
                    onSubmitCameraInquiry = { contactName, contactPhone, localityLabel, type, notes ->
                        viewModel.submitCameraInquiry(profile, contactName, contactPhone, localityLabel, type, notes)
                    },
                    onStartLocalSimulacro = onStartSimulacro,
                    darkThemeEnabled = darkThemeEnabled,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                    openPlansDirectly = openPlansDirectly,
                    onConsumeOpenPlans = { openPlansDirectly = false },
                    onSignOut = onSignOut
                )
            } else {
                when (activeTab) {
                    MainTab.RADAR -> MapRadarScreen(
                        profile = profile,
                        activeZone = activeZone,
                        followCurrentGps = followCurrentGps,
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
                        liveGpsLat = liveGpsFix?.latitude,
                        liveGpsLng = liveGpsFix?.longitude,
                        liveGpsAccuracyMeters = liveGpsFix?.accuracyMeters,
                        isLocatingGps = isLocatingGps,
                        onToggleFollowGps = { enabled ->
                            viewModel.setFollowCurrentGps(enabled)
                            if (enabled && LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
                                fetchLiveGpsNow()
                            }
                        },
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
                                latitude = activeZone.centerLat,
                                longitude = activeZone.centerLng,
                                targetBarrioId = activeZone.barrioId,
                                targetBarrioName = activeZone.barrioName,
                                targetMunicipality = activeZone.municipality,
                                locationAddress = if (activeZone.awayFromHome) {
                                    liveGpsFix?.addressLabel ?: "Zona ${activeZone.barrioName}"
                                } else {
                                    profile.address
                                }
                            )
                        },
                        onUpdateHomeLocation = { lat, lng ->
                            viewModel.updateHomeLocation(lat, lng)
                        },
                        onOpenAlert = onOpenAlert,
                        municipalWeather = municipalWeather,
                        routePathPoints = meetupRoutePathPoints,
                        onSendWeatherAlertToFamily = {
                            viewModel.sendWeatherAlertToFamily(profile, familyLinks)
                        },
                        onOpenWalkSetup = {
                            showWalkSetupDialog = true
                            activeTab = MainTab.FAMILY
                        },
                        onOpenFamilyTab = {
                            activeTab = MainTab.FAMILY
                        },
                        onMarkWalkArrived = { session ->
                            onPlayArrivalOkChime()
                            val unlocked = CommunityBadgesPrefs.recordWalkArrived(context, badgeProfileComplete, acceptedFamilyCountForBadges)
                            unlocked.forEach { badgeName -> scope.launch { snackbarHostState.showSnackbar("🏅 Nueva insignia: $badgeName") } }
                            viewModel.markArrivedSafe(
                                sessionId = session.id,
                                activeSession = session,
                                profile = profile,
                                familyLinks = familyLinks,
                                targetedOnly = true
                            )
                        }
                    )

                    MainTab.FAMILY -> {
                        FamiliaScreen(
                            profile = profile,
                            activeZone = activeZone,
                            familyLinks = familyLinks,
                            familyLiveLocations = familyLiveLocations,
                            activeWalkSession = activeWalkSession,
                            walkRemainingSeconds = walkRemainingSeconds,
                            walkPreWarningSeconds = walkPreWarningSeconds,
                            habitualZones = habitualZones,
                            showWalkSetupDialog = showWalkSetupDialog,
                            isBusy = isBusy,
                            isSendingFamilyRequest = isSendingFamilyRequest,
                            onOpenWalkSetup = { showWalkSetupDialog = true },
                            onDismissWalkSetup = { showWalkSetupDialog = false },
                            onStartWalkSession = { dest, mins, notifyName, transportType, transportLine, locLabel, lat, lng, liveActive, targetRelUid ->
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
                                    liveLocationActive = liveActive,
                                    targetRelativeUid = targetRelUid
                                )
                            },
                            onRefreshWalkLocation = { session ->
                                if (LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
                                    scope.launch {
                                        val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
                                        if (fix != null) {
                                            viewModel.updateLiveGpsFix(fix)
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
                            onExtendWalkSession = { sessionId, currentMins ->
                                viewModel.extendWalkSession(sessionId, currentMins, extraMinutes = 10L)
                            },
                            onMarkWalkArrived = { id ->
                                onPlayArrivalOkChime()
                                val unlocked = CommunityBadgesPrefs.recordWalkArrived(context, badgeProfileComplete, acceptedFamilyCountForBadges)
                                unlocked.forEach { badgeName -> scope.launch { snackbarHostState.showSnackbar("🏅 Nueva insignia: $badgeName") } }
                                val session = walkSessions.firstOrNull { it.id == id }
                                viewModel.markArrivedSafe(
                                    sessionId = id,
                                    activeSession = session,
                                    profile = profile,
                                    familyLinks = familyLinks,
                                    targetedOnly = session?.targetRelativeUid?.isNotBlank() == true
                                )
                            },
                            onSendSafeCheckIn = { targetName ->
                                onPlayArrivalOkChime()
                                val zoneText = if (activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true)) {
                                    activeZone.municipality
                                } else {
                                    "${activeZone.barrioName}, ${activeZone.municipality}"
                                }
                                viewModel.sendSafeCheckIn(zoneText, targetName)
                            },
                            onAddHabitualZone = { name, addr, lat, lng, radius ->
                                habitualZones = FamilySafetyPrefs.addOrUpdateZone(
                                    context = context,
                                    userId = profile.userId,
                                    profile = profile,
                                    name = name,
                                    addressLabel = addr,
                                    latitude = lat,
                                    longitude = lng,
                                    radiusMeters = radius
                                )
                            },
                            onToggleHabitualZone = { zoneId, enabled ->
                                habitualZones = FamilySafetyPrefs.toggleZone(
                                    context = context,
                                    userId = profile.userId,
                                    profile = profile,
                                    zoneId = zoneId,
                                    enabled = enabled
                                )
                            },
                            onDeleteHabitualZone = { zoneId ->
                                habitualZones = FamilySafetyPrefs.deleteZone(
                                    context = context,
                                    userId = profile.userId,
                                    profile = profile,
                                    zoneId = zoneId
                                )
                            },
                            onRequestFamilyLink = { code, relation ->
                                viewModel.requestFamilyLink(profile, code, relation)
                            },
                            onAcceptFamilyLink = { linkId -> viewModel.acceptFamilyLink(linkId, profile.phone) },
                            onRemoveFamilyLink = { linkId -> viewModel.removeFamilyLink(linkId) },
                            onUpdateFamilyRelation = { linkId, newLabel ->
                                viewModel.updateFamilyLinkRelation(linkId, newLabel)
                            },
                            onStopLiveConnection = { link ->
                                viewModel.stopFamilyLiveConnection(link)
                            },
                            onToggleShareLiveLocation = { link -> viewModel.toggleShareLiveLocation(link) },
                            onRequestLiveLocation = { link ->
                                viewModel.requestFamilyLiveLocation(link, profile.fullName)
                            },
                            onRespondLiveLocationRequest = { link, accept ->
                                viewModel.respondFamilyLiveLocationRequest(link, accept)
                            },
                            onOpenQuickChat = { link -> viewModel.selectQuickChatLink(link.id) },
                            onOpenLiveFamilyMap = { link -> liveFamilyMapLinkId = link.id },
                            onOpenRelativeZones = { link -> habitualZonesLinkId = link.id },
                            relativeHabitualZonesCountByLink = remember(relativeHabitualZones) {
                                relativeHabitualZones.groupingBy { it.linkId }.eachCount()
                            },
                            onAcknowledgeArrivalOkAndCloseChat = { link ->
                                onPlayArrivalOkChime()
                                viewModel.acknowledgeArrivalOkAndCloseChat(link, profile) {
                                    viewModel.selectQuickChatLink(null)
                                }
                            },
                            onGoToPlansTab = {
                                openPlansDirectly = true
                                showAccountScreen = true
                            },
                            updateUrl = effectiveUpdateUrl,
                            plusMonthlyArs = monetizationConfig?.plusMonthlyArs?.takeIf { it > 0L } ?: com.example.data.DEFAULT_PLUS_ARS,
                            onStartMeetupEnCamino = { link, durationMins, targetLat, targetLng ->
                                val origLat = liveGpsFix?.latitude ?: activeZone.centerLat
                                val origLng = liveGpsFix?.longitude ?: activeZone.centerLng
                                val origLabel = liveGpsFix?.addressLabel
                                    ?: "${activeZone.barrioName}, ${activeZone.municipality}"
                                viewModel.startMeetupEnCamino(
                                    profile = profile,
                                    link = link,
                                    durationMinutes = durationMins,
                                    originLat = origLat,
                                    originLng = origLng,
                                    originLabel = origLabel,
                                    targetLat = targetLat,
                                    targetLng = targetLng
                                )
                            }
                        )
                    }

                    MainTab.CHAT -> BarrioChatScreen(
                        profile = profile,
                        activeZone = activeZone,
                        municipalityNeighborsCount = municipalityMembersCount,
                        activeAlerts = alerts,
                        alertFirstSeenMs = alertFirstSeenMs,
                        messages = municipalityChatMessages,
                        municipalBulletins = municipalBulletins,
                        onSendMessage = { text ->
                            viewModel.sendMunicipalityChatMessage(
                                profile = profile,
                                activeMunicipality = activeZone.municipality,
                                activeBarrioName = activeZone.barrioName,
                                text = text
                            )
                        },
                        onDeleteMessage = { msgId ->
                            viewModel.deleteMunicipalityChatMessage(activeZone.muniChatId, msgId)
                        },
                        onOpenAlert = onOpenAlert,
                        onDeleteAlert = { alertId ->
                            onStopSiren()
                            viewModel.deleteAlert(alertId)
                        },
                        onOpenMunicipioTab = { activeTab = MainTab.MUNICIPALITY }
                    )

                    MainTab.MUNICIPALITY -> MunicipioScreen(
                        profile = profile,
                        activeZone = activeZone,
                        weather = municipalWeather,
                        bulletins = municipalBulletins,
                        isLoadingBulletins = isLoadingBulletins,
                        startIoAppId = startIoAppId,
                        activeGlobalSponsors = activeGlobalSponsors,
                        monetizationConfig = monetizationConfig,
                        isBusy = isBusy,
                        onRefreshBulletins = {
                            viewModel.refreshMunicipalBulletins(
                                municipalityOverride = activeZone.municipality,
                                latOverride = activeZone.centerLat,
                                lngOverride = activeZone.centerLng,
                                localityOverride = activeZone.barrioName
                            )
                        },
                        onSubmitSponsor = { bName, cat, desc, phone, opId, onDone ->
                            viewModel.submitGlobalSponsor(profile, bName, cat, desc, phone, opId, onDone)
                        },
                        onNotifyMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        onSendWeatherAlertToFamily = {
                            viewModel.sendWeatherAlertToFamily(profile, familyLinks)
                        }
                    )

                    MainTab.REPORTS -> ReportsFeedScreen(
                        profile = profile,
                        activeZone = activeZone,
                        reports = reports,
                        reportComments = reportComments,
                        showCreateDialog = showCreateReportDialog,
                        isBusy = isBusy,
                        onOpenCreateDialog = { showCreateReportDialog = true },
                        onDismissCreateDialog = { showCreateReportDialog = false },
                        onSubmitReport = { category, locLabel, desc, lat, lng, photo ->
                            val unlocked = CommunityBadgesPrefs.recordReportCreated(context, badgeProfileComplete, acceptedFamilyCountForBadges)
                            unlocked.forEach { badgeName -> scope.launch { snackbarHostState.showSnackbar("🏅 Nueva insignia: $badgeName") } }
                            viewModel.submitReport(
                                profile = profile,
                                category = category,
                                locationLabel = locLabel,
                                description = desc,
                                latitude = lat,
                                longitude = lng,
                                photoData = photo,
                                targetBarrioId = activeZone.barrioId,
                                targetBarrioName = activeZone.barrioName,
                                targetMunicipality = activeZone.municipality
                            )
                        },
                        onConfirmReport = { reportId -> viewModel.confirmReport(reportId) },
                        onResolveReport = { reportId -> viewModel.resolveReport(reportId) },
                        onDeleteReport = { reportId -> viewModel.deleteReport(reportId) },
                        onSelectReportForDetail = { report -> viewModel.selectReportForComments(report) },
                        onSubmitComment = { report, text, photo ->
                            viewModel.submitReportComment(profile, report, text, photo)
                        },
                        onDeleteComment = { reportId, commentId ->
                            viewModel.deleteReportComment(reportId, commentId)
                        }
                    )
                }
            }
        }
                    val realActiveSponsors = remember(activeGlobalSponsors) {
                        activeGlobalSponsors.filter {
                            it.active &&
                                !it.id.startsWith("demo_", ignoreCase = true) &&
                                it.businessName.isNotBlank() &&
                                it.phone.isNotBlank() &&
                                (it.status.equals("ACTIVE", ignoreCase = true) ||
                                    it.status.equals("APPROVED", ignoreCase = true))
                        }
                    }
                    if (!showAccountScreen && realActiveSponsors.isNotEmpty()) {
                        RotatingLocalSponsorBanner(
                            sponsors = realActiveSponsors,
                            sectionKey = activeTab.name
                        )
                    }
                    val effectivePlanForAds = remember(profile) {
                        com.example.data.resolveEffectivePlan(profile)
                    }
                    val hasAnyActiveAlert = remember(alerts, municipalityAlerts, simulacroAlert, remoteClosedAlert) {
                        simulacroAlert != null ||
                            alerts.any { it.isCurrentlyActive() } ||
                            municipalityAlerts.any { it.isCurrentlyActive() }
                    }
                    val isCalmAdScreen = showAccountScreen ||
                        activeTab == MainTab.RADAR ||
                        activeTab == MainTab.FAMILY ||
                        activeTab == MainTab.CHAT ||
                        activeTab == MainTab.MUNICIPALITY ||
                        activeTab == MainTab.REPORTS
                    val bannerAdTag = when {
                        showAccountScreen -> "account_bottom"
                        activeTab == MainTab.RADAR -> "radar_bottom"
                        activeTab == MainTab.FAMILY -> "family_bottom"
                        activeTab == MainTab.CHAT -> "chat_bottom"
                        activeTab == MainTab.MUNICIPALITY -> "municipio_bottom"
                        activeTab == MainTab.REPORTS -> "reports_bottom"
                        else -> ""
                    }
                    if (isCalmAdScreen &&
                        !effectivePlanForAds.isPlusOrTrial &&
                        !hasAnyActiveAlert &&
                        startIoAppId.isNotBlank() &&
                        bannerAdTag.isNotEmpty()
                    ) {
                        StartIoCompactBottomBanner(
                            appId = startIoAppId,
                            adTag = bannerAdTag
                        )
                    }
                }
            }
        }
    }
    }

    if (showTopHelpSheet) {
        val (guideTitle, guideSubtitle, guideEntries) = when (activeTab) {
            MainTab.RADAR -> Triple(
                "¿Cómo funciona el Radar Vecinal?",
                "Explicación clara del Semáforo, Pánico y GPS en vivo",
                listOf(
                    FeatureGuideEntry(
                        icon = Icons.Filled.Traffic,
                        accent = SafeEmerald,
                        title = "Semáforo de tu zona",
                        description = "Verde indica tranquilidad, Naranja marca reportes en las últimas 24 hs y Rojo alerta pánico activo en tu radio."
                    ),
                    FeatureGuideEntry(
                        icon = Icons.Filled.NotificationsActive,
                        accent = PanicCrimson,
                        title = "Botón de Pánico (2 segundos)",
                        description = "Elegí Seguridad, Fuego o Médica y mantené 2s. Suena en vecinos cercanos (con 5s para cancelar antes del envío)."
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
                        title = "Donde estoy / Mi casa fija",
                        description = "En 'Donde estoy' el mapa y las alertas viajan con vos; en 'Mi casa fija' seguís protegido alrededor de tu domicilio."
                    )
                )
            )
            MainTab.FAMILY -> Triple(
                "¿Cómo funciona la sección Familia?",
                "Vínculos, Regreso Seguro y Zonas Habituales",
                listOf(
                    FeatureGuideEntry(
                        icon = Icons.Filled.QrCode2,
                        accent = CivicSky,
                        title = "Vincular familiar con código",
                        description = "Compartí tu código de invitación o ingresá el de un familiar para enlazarse de forma privada."
                    ),
                    FeatureGuideEntry(
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        accent = SafeEmerald,
                        title = "Volviendo a Casa (Regreso Seguro)",
                        description = "Fijá destino, tiempo y medio de viaje. Avisa si llegaste bien o alerta con sirena si vence el plazo sin confirmar."
                    ),
                    FeatureGuideEntry(
                        icon = Icons.Filled.MyLocation,
                        accent = CivicSky,
                        title = "Ubicación en vivo y Zonas Habituales",
                        description = "Cada miembro elige cuándo compartir su GPS y puede configurar avisos automáticos al entrar o salir de casa, escuela o trabajo."
                    )
                )
            )
            MainTab.CHAT -> Triple(
                "¿Cómo funciona el Chat Vecinal?",
                "Coordinación en vivo por municipio y alertas fijadas",
                listOf(
                    FeatureGuideEntry(
                        icon = Icons.Filled.ChatBubble,
                        accent = CivicSky,
                        title = "Canal unificado por municipio",
                        description = "Conversá en tiempo real con vecinos activos dentro de tu municipio o localidad actual."
                    ),
                    FeatureGuideEntry(
                        icon = Icons.Filled.NotificationsActive,
                        accent = PanicCrimson,
                        title = "Alertas de pánico fijadas arriba",
                        description = "Si hay una emergencia vigente, aparece destacada encima del chat para asistir o abrir el canal operativo al instante."
                    )
                )
            )
            MainTab.MUNICIPALITY -> Triple(
                "¿Cómo funciona la sección Municipio?",
                "Clima local, boletines oficiales y teléfonos de emergencia",
                listOf(
                    FeatureGuideEntry(
                        icon = Icons.Filled.WbSunny,
                        accent = SafeEmerald,
                        title = "Clima y boletín oficial",
                        description = "Se actualiza según tu ubicación actual con datos meteorológicos y avisos municipales de la zona."
                    ),
                    FeatureGuideEntry(
                        icon = Icons.Filled.PhoneInTalk,
                        accent = CivicSky,
                        title = "Teléfonos de Emergencia desplegables",
                        description = "Tocá el bloque de teléfonos para desplegar 911, SAME 107, Bomberos 100, Defensa Civil 103 y líneas locales."
                    )
                )
            )
            MainTab.REPORTS -> Triple(
                "¿Cómo funcionan los Reportes?",
                "Avisos barriales con foto y validez de 24 horas",
                listOf(
                    FeatureGuideEntry(
                        icon = Icons.Filled.ReportProblem,
                        accent = CautionAmber,
                        title = "Publicar reporte barrial",
                        description = "Subí robos, luminaria rota, corte de calle o sospechosos con foto y ubicación exacta; caducan automáticamente a las 24 hs."
                    ),
                    FeatureGuideEntry(
                        icon = Icons.Filled.Groups,
                        accent = SafeEmerald,
                        title = "Confirmar y comentar",
                        description = "Los vecinos pueden confirmar hechos reales para dar prioridad y sumar comentarios en tiempo real."
                    )
                )
            )
        }

        FeatureGuideBottomSheet(
            title = guideTitle,
            subtitle = guideSubtitle,
            entries = guideEntries,
            onDismiss = { showTopHelpSheet = false },
            testTagPrefix = "top_help",
            extraAction = {
                OutlinedButton(
                    onClick = {
                        showTopHelpSheet = false
                        showEmergencyTutorialsSheet = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("open_emergency_tutorials_from_help")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircle,
                        contentDescription = null,
                        tint = PanicCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ver guías rápidas y videos de emergencia")
                }
            }
        )
    }

    if (showEmergencyTutorialsSheet) {
        EmergencyTutorialsBottomSheet(
            onDismiss = { showEmergencyTutorialsSheet = false }
        )
    }

    val pendingRelease = androidReleaseInfo
    if (pendingRelease != null &&
        pendingRelease.latestVersionCode > installedVersionCode &&
        pendingRelease.latestVersionCode > dismissedReleaseDialogVersion &&
        pendingRelease.hasValidHttpsApkUrl
    ) {
        val versionLabel = pendingRelease.latestVersionName.ifBlank { "${pendingRelease.latestVersionCode}" }
        val markDismissed = {
            dismissedReleaseDialogVersion = pendingRelease.latestVersionCode
            AlertMonitorPrefs.setDismissedReleaseVersionCode(context, pendingRelease.latestVersionCode)
        }
        AlertDialog(
            onDismissRequest = markDismissed,
            icon = {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "Actualización disponible",
                    tint = SafeEmerald
                )
            },
            title = {
                Text(
                    text = "Hay una mejora disponible de RedActiva",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Versión $versionLabel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SafeEmerald
                    )
                    Text(
                        text = pendingRelease.changelog.ifBlank {
                            "Incluye mejoras de estabilidad y seguridad para tu barrio y familia."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        markDismissed()
                        EmergencyActions.openUpdateUrl(context, pendingRelease.apkUrl)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafeEmerald,
                        contentColor = NightCanvas
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("android_release_update_now_button")
                ) {
                    Text("Actualizar ahora", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = markDismissed,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("android_release_later_button")
                ) {
                    Text("Más tarde")
                }
            }
        )
    }
}

@Composable
private fun ResponsiveBottomNavItem(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    badgeCount: Int,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val activeBg = if (selected) activeColor.copy(alpha = 0.16f) else Color.Transparent
    val tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp, horizontal = 2.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(activeBg)
                .then(
                    if (selected) {
                        Modifier.border(1.dp, activeColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(containerColor = PanicCrimson) {
                            Text("$badgeCount")
                        }
                    }
                ) {
                    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
                }
            } else {
                Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = (-0.2).sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}
