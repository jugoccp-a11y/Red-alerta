package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivationCodeEntry
import com.example.data.AndroidReleaseInfo
import com.example.data.AppMonetizationConfig
import com.example.data.BarrioStats
import com.example.data.CameraInquiry
import com.example.data.DEFAULT_MP_ALIAS
import com.example.data.DEFAULT_PLUS_ARS
import com.example.data.NeighborhoodSponsor
import com.example.data.PlanTier
import com.example.data.PlusRequest
import com.example.data.UserProfile
import com.example.data.resolveEffectivePlan
import com.example.service.DailyCheckInScheduler
import com.example.service.RedActivaAlertMonitorService
import com.example.ui.components.BadgesShowcaseContent
import com.example.ui.components.EmergencyTutorialsAccordionList
import com.example.ui.components.OwnerAdminPanelContent
import com.example.ui.components.PlanCountdownBanner
import com.example.ui.components.ShieldSectionCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.AlertMonitorPrefs
import com.example.utils.AppThemePrefs
import com.example.utils.CommunityBadgesPrefs
import com.example.utils.EmergencyActions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MEDICAL_CONDITION_PRESETS = listOf(
    "Hipertensión",
    "Diabetes",
    "Epilepsia",
    "Ceguera / Baja visión",
    "Asma",
    "Cardiopatía",
    "Movilidad reducida",
    "Alergia grave"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountNetworkScreen(
    profile: UserProfile,
    barrioStats: BarrioStats?,
    cameraInquiries: List<CameraInquiry>,
    myPlusRequests: List<PlusRequest>,
    monetizationConfig: AppMonetizationConfig?,
    androidReleaseInfo: AndroidReleaseInfo? = null,
    isOwnerAdmin: Boolean,
    adminPlusRequests: List<PlusRequest>,
    adminUsers: List<UserProfile>,
    adminActivationCodes: List<ActivationCodeEntry>,
    adminAllSponsors: List<NeighborhoodSponsor>,
    adminCameraInquiries: List<CameraInquiry> = emptyList(),
    acceptedFamilyCount: Int = 0,
    activeNeighborsCount: Long = 1L,
    isBusy: Boolean,
    onSubmitPlusPayment: (transferRef: String) -> Unit,
    onRedeemActivationCode: (code: String, onSuccess: () -> Unit) -> Unit,
    onDowngradeToFree: () -> Unit,
    onApprovePlusRequestAdmin: (PlusRequest) -> Unit,
    onRejectPlusRequestAdmin: (String) -> Unit,
    onSetUserPlanAdmin: (uid: String, name: String, tier: PlanTier, durationDays: Int, existingExpiresAtMs: Long) -> Unit,
    onDeleteUserAdmin: (uid: String, name: String, inviteCode: String) -> Unit = { _, _, _ -> },
    onGenerateActivationCodeAdmin: (note: String, onCreated: (String) -> Unit) -> Unit,
    onUpdateSponsorStatusAdmin: (sponsorId: String, active: Boolean, status: String) -> Unit,
    onDeleteSponsorAdmin: (sponsorId: String, businessName: String) -> Unit = { _, _ -> },
    onCreateSponsorAdmin: (businessName: String, category: String, desc: String, phone: String, muni: String, onCreated: () -> Unit) -> Unit,
    onSaveMonetizationConfigAdmin: (
        startIoAppId: String,
        mpAlias: String,
        verifyUrl: String,
        sponsorArs: Long,
        plusArs: Long,
        latestVersionCode: Long,
        latestVersionName: String,
        updateUrl: String
    ) -> Unit,
    onUpdateCameraInquiryStatusAdmin: (inquiryId: String, status: String) -> Unit = { _, _ -> },
    onDeleteCameraInquiryAdmin: (inquiryId: String) -> Unit = {},
    onNotifyMessage: (String) -> Unit,
    onUpdateProfile: (
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double
    ) -> Unit,
    onUpdateMedicalInfo: (conditions: String, medications: String, notes: String) -> Unit,
    onSubmitCameraInquiry: (
        contactName: String,
        contactPhone: String,
        localityLabel: String,
        propertyType: String,
        notes: String
    ) -> Unit,
    onStartLocalSimulacro: () -> Unit,
    darkThemeEnabled: Boolean = true,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    openPlansDirectly: Boolean = false,
    onConsumeOpenPlans: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var backgroundGuardEnabled by remember { mutableStateOf(AlertMonitorPrefs.isEnabled(context)) }
    var dailyCheckInEnabled by remember { mutableStateOf(AppThemePrefs.isDailyCheckInEnabled(context)) }
    var transferRef by remember { mutableStateOf("") }
    var activationCodeInput by remember { mutableStateOf("") }
    var medicalConditions by remember(profile.medicalConditions) { mutableStateOf(profile.medicalConditions) }
    var medications by remember(profile.medications) { mutableStateOf(profile.medications) }
    var medicalNotes by remember(profile.medicalNotes) { mutableStateOf(profile.medicalNotes) }

    var camName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var camPhone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var camLocality by remember(profile.barrioName, profile.municipality) {
        mutableStateOf("${profile.barrioName}, ${profile.municipality}")
    }
    var propertyType by remember { mutableStateOf("CASA") }
    var cameraNotes by remember { mutableStateOf("") }

    var guardExpanded by remember { mutableStateOf(false) }
    var medicalExpanded by remember { mutableStateOf(false) }
    var planExpanded by remember(openPlansDirectly) { mutableStateOf(openPlansDirectly) }
    var adminExpanded by remember { mutableStateOf(false) }
    var inviteExpanded by remember { mutableStateOf(false) }
    var badgesExpanded by remember { mutableStateOf(false) }
    var badgesVersion by remember { mutableStateOf(0) }
    var cameraExpanded by remember { mutableStateOf(false) }
    var tutorialsExpanded by remember { mutableStateOf(false) }
    var moreToolsExpanded by remember(openPlansDirectly) { mutableStateOf(openPlansDirectly) }
    val profileComplete = remember(profile) {
        profile.fullName.isNotBlank() &&
            profile.phone.isNotBlank() &&
            profile.address.isNotBlank() &&
            profile.barrioId.isNotBlank()
    }
    val badgesSnapshot = remember(profileComplete, acceptedFamilyCount, badgesVersion) {
        CommunityBadgesPrefs.getSnapshot(context, profileComplete, acceptedFamilyCount)
    }
    val updateScope = rememberCoroutineScope()
    var manualReleaseInfo by remember { mutableStateOf<AndroidReleaseInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateDiagnosticText by remember { mutableStateOf<String?>(null) }
    var updateCheckIsError by remember { mutableStateOf(false) }

    LaunchedEffect(openPlansDirectly) {
        if (openPlansDirectly) {
            moreToolsExpanded = true
            planExpanded = true
            onConsumeOpenPlans()
        }
    }

    val mpAlias = monetizationConfig?.mpAlias?.takeIf { it.isNotBlank() } ?: DEFAULT_MP_ALIAS
    val plusMonthlyArs = monetizationConfig?.plusMonthlyArs?.takeIf { it > 0L } ?: DEFAULT_PLUS_ARS

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // 1. Perfil y Domicilio (editable)
        item {
            val isDarkCard = MaterialTheme.colorScheme.background.luminance() < 0.25f
            val sixDigitFamilyCode = remember(profile.inviteCode) {
                profile.inviteCode.trim().takeIf { it.matches(Regex("^\\d{6}$")) }
            }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkCard) 0.84f else 0.88f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(Icons.Filled.Person, contentDescription = null, tint = CivicSky)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Text(
                        text = "${profile.address} · ${profile.barrioName}, ${profile.municipality}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Tel: ${profile.phone} · Vecinos en ${profile.barrioName}: ${(barrioStats?.registeredCount ?: 1L)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sixDigitFamilyCode != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CivicSky.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "TU CÓDIGO FAMILIAR (6 DÍGITOS)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CivicSky
                                    )
                                    Text(
                                        text = sixDigitFamilyCode,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (EmergencyActions.copyTextToClipboard(context, "Código RedActiva", sixDigitFamilyCode)) {
                                                onNotifyMessage("Código $sixDigitFamilyCode copiado.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("copy_invite_code_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copiar", maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            EmergencyActions.shareFamilyCode(context, sixDigitFamilyCode, profile.fullName)
                                            val unlocked = CommunityBadgesPrefs.recordShare(context, profileComplete, acceptedFamilyCount)
                                            badgesVersion += 1
                                            unlocked.forEach { onNotifyMessage("🏅 Nueva insignia: $it") }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("share_invite_button")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Compartir código", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Enviar", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showEditProfileDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar perfil, dirección y barrio")
                    }
                    Button(
                        onClick = {
                            EmergencyActions.shareNeighborhoodShield(
                                context = context,
                                neighborCount = (barrioStats?.registeredCount ?: 1L).coerceAtLeast(1L),
                                barrioName = profile.barrioName,
                                familyCode = sixDigitFamilyCode.orEmpty()
                            )
                            val unlocked = CommunityBadgesPrefs.recordShare(context, profileComplete, acceptedFamilyCount)
                            badgesVersion += 1
                            unlocked.forEach { onNotifyMessage("🏅 Nueva insignia: $it") }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafeEmerald,
                            contentColor = NightCanvas
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_neighborhood_shield_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (profile.barrioName.isNotBlank()) {
                                "Sumar gente a ${profile.barrioName.trim()}"
                            } else {
                                "Sumar gente a mi barrio"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Cuenta regresiva respetuosa de Prueba / Plan Familia Plus
        item {
            val topEffectivePlan = remember(profile) { resolveEffectivePlan(profile) }
            PlanCountdownBanner(
                plan = topEffectivePlan,
                plusMonthlyArs = plusMonthlyArs,
                onClick = {
                    moreToolsExpanded = true
                    planExpanded = true
                }
            )
        }

        // 2. Guardia Vecinal 24/7 + Simulacro (plegable con estado visible)
        item {
            CollapsibleAccountSection(
                icon = Icons.Filled.Shield,
                accent = SafeEmerald,
                title = "Guardia 24/7 y Simulacro",
                subtitle = "Alarma con pantalla bloqueada y prueba local",
                statusBadge = if (backgroundGuardEnabled) "Activa ✔" else "Pausada",
                statusBadgeColor = if (backgroundGuardEnabled) SafeEmerald else CautionAmber,
                expanded = guardExpanded,
                onToggle = { guardExpanded = !guardExpanded }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Guardia vecinal 24/7", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "Suena la alarma aunque la app esté cerrada o el celular bloqueado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = backgroundGuardEnabled,
                        onCheckedChange = { enabled ->
                            backgroundGuardEnabled = enabled
                            AlertMonitorPrefs.setEnabled(context, enabled)
                            if (enabled) {
                                RedActivaAlertMonitorService.startOrUpdate(context)
                            } else {
                                RedActivaAlertMonitorService.stop(context)
                            }
                        }
                    )
                }
                OutlinedButton(
                    onClick = onStartLocalSimulacro,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("account_simulacro_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Probar Simulacro Local (sin avisar a nadie)")
                }
            }
        }

        // 3. Ficha Médica de Emergencia (plegable con indicador de estado)
        item {
            CollapsibleAccountSection(
                icon = Icons.Filled.MedicalServices,
                accent = PanicCrimson,
                title = "Ficha Médica y Medicación",
                subtitle = "Datos visibles al 107/SAME y vecinos ante una alerta",
                statusBadge = if (profile.hasMedicalInfo) "Completa ✔" else "Sin cargar",
                statusBadgeColor = if (profile.hasMedicalInfo) SafeEmerald else CautionAmber,
                expanded = medicalExpanded,
                onToggle = { medicalExpanded = !medicalExpanded }
            ) {
                Text(
                    text = "Si activás una alerta, tus vecinos y quien llame al 107/SAME verán tus condiciones médicas y medicación habitual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MEDICAL_CONDITION_PRESETS.forEach { preset ->
                        val currentItems = medicalConditions
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        val selected = currentItems.any { it.equals(preset, ignoreCase = true) }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val updated = if (selected) {
                                    currentItems.filterNot { it.equals(preset, ignoreCase = true) }
                                } else {
                                    currentItems + preset
                                }
                                val joined = updated.joinToString(", ")
                                if (joined.length <= 200) {
                                    medicalConditions = joined
                                }
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = medicalConditions,
                    onValueChange = { if (it.length <= 200) medicalConditions = it },
                    label = { Text("Condiciones médicas (${medicalConditions.length}/200)") },
                    placeholder = { Text("Ej. Hipertensión, Diabetes tipo 2, Ceguera...") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medical_conditions_input")
                )
                OutlinedTextField(
                    value = medications,
                    onValueChange = { if (it.length <= 200) medications = it },
                    label = { Text("Medicación habitual y dosis (${medications.length}/200)") },
                    placeholder = { Text("Ej. Enalapril 10mg, Metformina, Insulina...") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medical_medications_input")
                )
                OutlinedTextField(
                    value = medicalNotes,
                    onValueChange = { if (it.length <= 200) medicalNotes = it },
                    label = { Text("Observación vital (opcional, ${medicalNotes.length}/200)") },
                    placeholder = { Text("Ej. Grupo 0+, alérgico a penicilina...") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medical_notes_input")
                )
                Button(
                    onClick = { onUpdateMedicalInfo(medicalConditions, medications, medicalNotes) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_medical_info_button")
                ) {
                    Text("Guardar ficha médica y medicación")
                }
            }
        }

        // 4. Panel Administrador exclusivo del dueño (solo si inició sesión con larejacam@gmail.com verificado)
        if (isOwnerAdmin) {
            item {
                val pendingCount = adminPlusRequests.count { it.status == "PENDING" } +
                    adminAllSponsors.count { it.status == "PENDING" } +
                    adminCameraInquiries.count { it.status == "PENDING" }
                CollapsibleAccountSection(
                    icon = Icons.Filled.AdminPanelSettings,
                    accent = CautionAmber,
                    title = "Panel Administrador · RedActiva",
                    subtitle = "Pagos, códigos, usuarios, comercios y consultas",
                    statusBadge = if (pendingCount > 0) "$pendingCount pend." else "Admin",
                    statusBadgeColor = if (pendingCount > 0) PanicCrimson else CautionAmber,
                    expanded = adminExpanded,
                    onToggle = { adminExpanded = !adminExpanded }
                ) {
                    OwnerAdminPanelContent(
                        monetizationConfig = monetizationConfig,
                        adminPlusRequests = adminPlusRequests,
                        adminUsers = adminUsers,
                        adminActivationCodes = adminActivationCodes,
                        adminAllSponsors = adminAllSponsors,
                        adminCameraInquiries = adminCameraInquiries,
                        isBusy = isBusy,
                        onApprovePlusRequest = onApprovePlusRequestAdmin,
                        onRejectPlusRequest = onRejectPlusRequestAdmin,
                        onSetUserPlan = onSetUserPlanAdmin,
                        onDeleteUserAdmin = onDeleteUserAdmin,
                        onGenerateActivationCode = onGenerateActivationCodeAdmin,
                        onUpdateSponsorStatus = onUpdateSponsorStatusAdmin,
                        onDeleteSponsorAdmin = onDeleteSponsorAdmin,
                        onCreateSponsorAdmin = onCreateSponsorAdmin,
                        onSaveMonetizationConfig = onSaveMonetizationConfigAdmin,
                        onUpdateCameraInquiryStatus = onUpdateCameraInquiryStatusAdmin,
                        onDeleteCameraInquiry = onDeleteCameraInquiryAdmin,
                        onNotifyMessage = onNotifyMessage
                    )
                }
            }
        }

        // 5. Más herramientas (Planes, Vitrina de Insignias, tutoriales y consultas)
        item {
            val effectivePlan = remember(profile) { resolveEffectivePlan(profile) }
            val isPlus = effectivePlan.isPlusOrTrial
            val isTrial = effectivePlan.effectiveTier == PlanTier.TRIAL
            val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("es", "AR")) }
            val planStatusBadge = when {
                isTrial -> "Prueba · ${effectivePlan.remainingDays}d"
                isPlus && effectivePlan.expiresAtMs > 0L -> "Plus · ${effectivePlan.remainingDays}d"
                isPlus -> "Plus ✔"
                effectivePlan.isExpired -> "Vencido"
                else -> "Gratis"
            }
            val planSubtitle = when {
                isTrial -> "Te quedan ${effectivePlan.remainingDays} ${if (effectivePlan.remainingDays == 1) "día" else "días"} gratis de Familia Plus"
                isPlus && effectivePlan.expiresAtMs > 0L -> "Activo hasta el ${dateFormatter.format(Date(effectivePlan.expiresAtMs))}"
                isPlus -> "Cuidado completo activo para toda tu familia"
                effectivePlan.isExpired -> "Tu prueba terminó · seguís con Plan Vecino gratis y tus vínculos intactos"
                else -> "$$plusMonthlyArs ARS/mes cubre el cuidado del grupo familiar"
            }
            val latestRequest = myPlusRequests.firstOrNull()
            CollapsibleAccountSection(
                icon = Icons.Filled.Apps,
                accent = CivicSky,
                title = "Más herramientas",
                subtitle = "Planes, insignias, tutoriales y consultas",
                statusBadge = if (isPlus) planStatusBadge else "${badgesSnapshot.unlockedCount}/10 insig.",
                statusBadgeColor = if (isPlus) SafeEmerald else CivicSky,
                expanded = moreToolsExpanded,
                onToggle = { moreToolsExpanded = !moreToolsExpanded }
            ) {
                // Vitrina de Insignias + Resumen semanal (100% local, $0 Firebase)
                CollapsibleAccountSection(
                    icon = Icons.Filled.EmojiEvents,
                    accent = CautionAmber,
                    title = "Vitrina de insignias",
                    subtitle = "Resumen semanal y tus 10 logros locales",
                    statusBadge = "${badgesSnapshot.unlockedCount}/${badgesSnapshot.badges.size}",
                    statusBadgeColor = CautionAmber,
                    expanded = badgesExpanded,
                    onToggle = { badgesExpanded = !badgesExpanded }
                ) {
                    BadgesShowcaseContent(
                        snapshot = badgesSnapshot,
                        activeNeighborsCount = activeNeighborsCount
                    )
                }

                // Plan Vecino vs Plan Familia Plus
                CollapsibleAccountSection(
                    icon = Icons.Filled.Star,
                    accent = if (isTrial) CautionAmber else if (isPlus) SafeEmerald else CautionAmber,
                    title = effectivePlan.effectiveTier.label,
                    subtitle = planSubtitle,
                    statusBadge = planStatusBadge,
                    statusBadgeColor = when {
                        isTrial -> CautionAmber
                        isPlus -> SafeEmerald
                        effectivePlan.isExpired -> PanicCrimson
                        else -> CivicSky
                    },
                    expanded = planExpanded,
                    onToggle = { planExpanded = !planExpanded }
                ) {
                    Surface(
                        color = SafeEmerald.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$$plusMonthlyArs ARS/mes cubre el cuidado del grupo familiar, no solo una persona. Y ante una emergencia real, nada se bloquea jamás.",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SafeEmerald,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Text(
                        text = "• Plan Vecino ($0 — Gratis para siempre):\n" +
                            "  Pánico 550 m, alertas vecinales, alarma persistente, pantalla de alerta activa, accesos 911/100/107, ficha médica en emergencia, chat vecinal, reportes 24 hs, clima y alertas municipales, hasta 2 familiares vinculados, \"Estoy bien ✔\", \"Ya llegué ✔\", chat rápido, Regreso Seguro básico y zona local \"Casa\".\n\n" +
                            "• Plan Familia Plus ($$plusMonthlyArs ARS/mes — Paz mental para toda la familia):\n" +
                            "  Familiares ilimitados, zonas habituales compartidas ilimitadas con aviso automático de llegada/salida, seguimiento GPS en vivo en el mapa durante viajes y Modo Encuentro, y alerta automática de batería crítica (<15% sin cargar) para toda la red familiar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!isPlus) {
                        if (!profile.referralTrialUsed) {
                            Button(
                                onClick = {
                                    EmergencyActions.shareFamilyCode(context, profile.inviteCode, profile.fullName)
                                    onNotifyMessage("Cuando tu familiar ingrese y se vincule con tu código ${profile.inviteCode}, se activan tus 7 días gratis.")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CivicSky, contentColor = NightCanvas),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("plan_invite_for_trial_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Probar 7 días gratis invitando a un familiar", fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "1) Transferí $$plusMonthlyArs ARS por Mercado Pago · Alias: $mpAlias",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CivicSky
                                )
                                Button(
                                    onClick = {
                                        EmergencyActions.openMercadoPagoTransfer(context, mpAlias)
                                        onNotifyMessage("Alias '$mpAlias' copiado. Transferí $$plusMonthlyArs ARS y pegá el N° de operación.")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicSky, contentColor = NightCanvas),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("plus_open_mp_button")
                                ) {
                                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Pagar con Mercado Pago ($mpAlias)", fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(
                                    value = transferRef,
                                    onValueChange = { if (it.length <= 80) transferRef = it },
                                    label = { Text("2) N° de operación de Mercado Pago (mín. 6 dígitos)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("plus_operation_ref_input")
                                )
                                Button(
                                    onClick = {
                                        onSubmitPlusPayment(transferRef)
                                        transferRef = ""
                                    },
                                    enabled = transferRef.trim().length >= 6 && transferRef.any { it.isDigit() } && !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("plus_submit_payment_button")
                                ) {
                                    Text("Corroborar pago $$plusMonthlyArs ARS", fontWeight = FontWeight.Bold)
                                }
                                if (latestRequest != null) {
                                    val statusText = when (latestRequest.status) {
                                        "APPROVED" -> "✔ Pago #${latestRequest.transferReference} aprobado."
                                        "REJECTED" -> "✕ Comprobante #${latestRequest.transferReference} rechazado. Verificá el número."
                                        else -> "⏳ Pago #${latestRequest.transferReference} en verificación rápida."
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when (latestRequest.status) {
                                            "APPROVED" -> SafeEmerald
                                            "REJECTED" -> PanicCrimson
                                            else -> CautionAmber
                                        }
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "¿Tenés un código de activación único?",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SafeEmerald
                                )
                                OutlinedTextField(
                                    value = activationCodeInput,
                                    onValueChange = { if (it.length <= 40) activationCodeInput = it.uppercase() },
                                    label = { Text("Código Plus (ej. RA-PLUS-XXXXXX)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("plus_redeem_code_input")
                                )
                                OutlinedButton(
                                    onClick = {
                                        onRedeemActivationCode(activationCodeInput) {
                                            activationCodeInput = ""
                                        }
                                    },
                                    enabled = activationCodeInput.trim().length >= 6 && !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("plus_redeem_code_button")
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Canjear código al instante")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (isTrial) {
                                "Tu prueba gratis de Familia Plus está activa (${effectivePlan.remainingDays} ${if (effectivePlan.remainingDays == 1) "día" else "días"} restantes). ¡Disfrutá todos los beneficios con tu familia!"
                            } else if (effectivePlan.expiresAtMs > 0L) {
                                "Tu Plan Familia Plus está activo hasta el ${dateFormatter.format(Date(effectivePlan.expiresAtMs))} (quedan ${effectivePlan.remainingDays} ${if (effectivePlan.remainingDays == 1) "día" else "días"})."
                            } else {
                                "Tu suscripción Plan Familia Plus está verificada y activa."
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isTrial) CautionAmber else SafeEmerald
                        )
                        OutlinedButton(
                            onClick = onDowngradeToFree,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Volver a Plan Vecino ($0)")
                        }
                    }
                }

                // Guías rápidas y videos cortos de emergencia
                CollapsibleAccountSection(
                    icon = Icons.Filled.PlayCircle,
                    accent = PanicCrimson,
                    title = "Guías y Videos de Emergencia",
                    subtitle = "Qué hacer ante incendio, RCP, atragantamiento o calle",
                    statusBadge = "4 videos",
                    statusBadgeColor = CivicSky,
                    expanded = tutorialsExpanded,
                    onToggle = { tutorialsExpanded = !tutorialsExpanded }
                ) {
                    EmergencyTutorialsAccordionList()
                }

                // La Reja Cam - Solo consulta (proyecto en pausa)
                CollapsibleAccountSection(
                    icon = Icons.Filled.Videocam,
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = "${stringResource(R.string.la_reja_cam_brand)} · Consultas",
                    subtitle = "Proyecto en pausa · Dejá una consulta si querés que te contactemos al reactivarse",
                    statusBadge = "En pausa",
                    statusBadgeColor = CautionAmber,
                    expanded = cameraExpanded,
                    onToggle = { cameraExpanded = !cameraExpanded }
                ) {
                    Text(
                        text = "La instalación de cámaras está actualmente en pausa. Podés enviarnos igualmente una consulta a larejacam@gmail.com.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = camName,
                        onValueChange = { if (it.length <= 80) camName = it },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = camPhone,
                        onValueChange = { if (it.length <= 30) camPhone = it },
                        label = { Text("Número de contacto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = camLocality,
                        onValueChange = { if (it.length <= 80) camLocality = it },
                        label = { Text("Localidad / Barrio / Municipio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CASA" to "Casa", "COMERCIO" to "Comercio", "CUADRA" to "Cuadra").forEach { (key, label) ->
                            FilterChip(
                                selected = propertyType == key,
                                onClick = { propertyType = key },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cameraNotes,
                        onValueChange = { if (it.length <= 300) cameraNotes = it },
                        label = { Text("Tu consulta") },
                        placeholder = { Text("Escribí qué necesitás consultar...") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSubmitCameraInquiry(camName, camPhone, camLocality, propertyType, cameraNotes)
                            EmergencyActions.sendCameraEmailToLaRejaCam(
                                context = context,
                                fullName = camName,
                                phone = camPhone,
                                locality = camLocality,
                                propertyType = propertyType,
                                notes = cameraNotes
                            )
                            cameraNotes = ""
                        },
                        enabled = !isBusy && camName.trim().length >= 2 && camPhone.trim().length >= 6 && camLocality.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("camera_inquiry_submit_button")
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar consulta a larejacam@gmail.com")
                    }
                }

                // Sobre La Reja Cam (nota institucional breve y humilde + enlace externo)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .testTag("about_la_reja_cam_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = SafeEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Sobre La Reja Cam",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Somos un proyecto familiar nacido en La Reja, Moreno, dedicado a ayudar a las personas de una forma cercana y distinta a la convencional. Creamos herramientas simples para el cuidado diario: RedActiva, pensada para la red vecinal y el acompañamiento familiar, y otros proyectos independientes orientados al bienestar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, CivicSky.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .clickable {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.acaestoy.space")).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                                .testTag("open_aca_estoy_link")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Acá Estoy (web)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = CivicSky
                                    )
                                    Text(
                                        text = "Herramienta web independiente de acompañamiento para ansiedad, crisis de pánico y estrés. No reemplaza atención médica ni al 107.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.OpenInNew,
                                    contentDescription = "Abrir Acá Estoy en el navegador",
                                    tint = CivicSky,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "© 2026 La Reja Cam · Todos los derechos reservados.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // 7. Estilo visual y Políticas de Privacidad
        item {
            ShieldSectionCard(accentBorder = CivicSky.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                imageVector = if (darkThemeEnabled) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (darkThemeEnabled) "Modo Oscuro Táctico" else "Modo Claro Diurno",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Cambiá el contraste visual según sea de día o de noche.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("theme_mode_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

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
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = SafeEmerald
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Saludo diario cordial",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Un aviso breve y opcional a la mañana para acompañar a tu familia (09:00 hs).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = dailyCheckInEnabled,
                            onCheckedChange = { enabled ->
                                dailyCheckInEnabled = enabled
                                AppThemePrefs.setDailyCheckInEnabled(context, enabled)
                                if (enabled) {
                                    DailyCheckInScheduler.scheduleIfEnabled(context)
                                } else {
                                    DailyCheckInScheduler.cancel(context)
                                }
                            },
                            modifier = Modifier.testTag("daily_checkin_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("account_privacy_policy_button")
                    ) {
                        Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Políticas de Privacidad de Red Activa")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    val installedVersionCode = remember(context) { AlertMonitorPrefs.getInstalledVersionCode(context) }
                    val installedVersionName = remember(context) { AlertMonitorPrefs.getInstalledVersionName(context) }
                    val activeRelease = manualReleaseInfo ?: androidReleaseInfo
                    val remoteCode = activeRelease?.latestVersionCode ?: 0L
                    val remoteApkUrl = activeRelease?.apkUrl?.trim().orEmpty()
                    val hasValidApkUrl = activeRelease?.hasValidHttpsApkUrl == true
                    val hasNewVersion = remoteCode > installedVersionCode && hasValidApkUrl
                    val remoteLabel = activeRelease?.latestVersionName?.takeIf { it.isNotBlank() }
                        ?: "$remoteCode"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "RedActiva v$installedVersionName (Compilación $installedVersionCode)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (hasNewVersion) {
                                    "Nueva versión $remoteLabel disponible"
                                } else {
                                    "Tenés la última versión instalada"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasNewVersion) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasNewVersion) {
                            Surface(
                                color = SafeEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Nueva",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SafeEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    if (hasNewVersion) {
                        Button(
                            onClick = { EmergencyActions.openUpdateUrl(context, remoteApkUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("account_check_update_button")
                        ) {
                            Text("Descargar actualización v$remoteLabel", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (!isCheckingUpdate) {
                                isCheckingUpdate = true
                                updateCheckIsError = false
                                updateDiagnosticText = "Consultando servidor para verificar actualizaciones..."
                                updateScope.launch {
                                    try {
                                        val dbId = context.getString(R.string.firestore_database_id)
                                        val docRef = FirebaseFirestore.getInstance(dbId)
                                            .collection("app_config")
                                            .document("android_release")

                                        var originLabel = "Servidor"
                                        var serverErrorReason: String? = null
                                        val snap = try {
                                            docRef.get(Source.SERVER).await()
                                        } catch (cancelEx: kotlinx.coroutines.CancellationException) {
                                            throw cancelEx
                                        } catch (serverEx: Exception) {
                                            serverErrorReason = when (serverEx) {
                                                is FirebaseFirestoreException -> when (serverEx.code) {
                                                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Sin conexión con el servidor (red)"
                                                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permiso denegado en Firestore"
                                                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Tiempo de espera agotado"
                                                    FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Sesión no autenticada"
                                                    else -> "Error del servidor (${serverEx.code.name})"
                                                }
                                                else -> serverEx.localizedMessage?.takeIf { it.isNotBlank() }
                                                    ?: "Error de red al consultar el servidor"
                                            }
                                            val cacheSnap = runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
                                            if (cacheSnap != null && cacheSnap.exists()) {
                                                originLabel = "Caché local (falló servidor: $serverErrorReason)"
                                                cacheSnap
                                            } else {
                                                throw serverEx
                                            }
                                        }

                                        if (!snap.exists()) {
                                            manualReleaseInfo = null
                                            updateCheckIsError = true
                                            updateDiagnosticText = buildString {
                                                append("Instalada: v$installedVersionName (code $installedVersionCode)\n")
                                                append("Remota: sin documento app_config/android_release\n")
                                                append("URL HTTPS: no disponible\n")
                                                append("Origen: $originLabel")
                                            }
                                            onNotifyMessage("No se encontró configuración de actualización en el servidor.")
                                        } else {
                                            val fetchedCode = snap.getLong("latestVersionCode")
                                                ?: (snap.get("latestVersionCode") as? Number)?.toLong()
                                                ?: 0L
                                            val fetchedName = snap.getString("latestVersionName").orEmpty().trim()
                                            val fetchedUrl = snap.getString("apkUrl").orEmpty().trim()
                                            val fetchedChangelog = snap.getString("changelog").orEmpty().trim()
                                            val info = AndroidReleaseInfo(
                                                latestVersionCode = fetchedCode,
                                                latestVersionName = fetchedName,
                                                apkUrl = fetchedUrl,
                                                changelog = fetchedChangelog
                                            )
                                            val fetchedLabel = info.latestVersionName.ifBlank { "$fetchedCode" }
                                            val urlStatus = if (info.hasValidHttpsApkUrl) "Válida" else "Inválida o vacía"
                                            val isRemoteNewer = info.latestVersionCode > installedVersionCode && info.hasValidHttpsApkUrl
                                            val usedCacheFallback = serverErrorReason != null
                                            manualReleaseInfo = if (isRemoteNewer) info else null
                                            updateCheckIsError = usedCacheFallback || (info.latestVersionCode > installedVersionCode && !info.hasValidHttpsApkUrl)

                                            updateDiagnosticText = buildString {
                                                append("Instalada: v$installedVersionName (code $installedVersionCode)\n")
                                                append("Remota: v$fetchedLabel (code ${info.latestVersionCode})\n")
                                                append("URL HTTPS: $urlStatus\n")
                                                append("Origen: $originLabel")
                                            }

                                            when {
                                                isRemoteNewer -> {
                                                    val opened = EmergencyActions.openUpdateUrl(context, info.apkUrl)
                                                    if (opened) {
                                                        onNotifyMessage("Nueva versión v$fetchedLabel encontrada. Abriendo descarga.")
                                                    } else {
                                                        onNotifyMessage("Nueva versión v$fetchedLabel lista. Tocá Descargar actualización para abrir el enlace.")
                                                    }
                                                }
                                                info.latestVersionCode > installedVersionCode && !info.hasValidHttpsApkUrl -> {
                                                    onNotifyMessage("Hay una versión nueva (code ${info.latestVersionCode}), pero apkUrl no es HTTPS válido.")
                                                }
                                                usedCacheFallback -> {
                                                    onNotifyMessage("No se pudo validar en servidor ($serverErrorReason). Mostrando caché local.")
                                                }
                                                else -> {
                                                    onNotifyMessage("Estás al día con la última versión (code $installedVersionCode).")
                                                }
                                            }
                                        }
                                    } catch (cancelEx: kotlinx.coroutines.CancellationException) {
                                        throw cancelEx
                                    } catch (ex: Exception) {
                                        val reason = when (ex) {
                                            is FirebaseFirestoreException -> when (ex.code) {
                                                FirebaseFirestoreException.Code.UNAVAILABLE -> "Sin conexión con el servidor (red)"
                                                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permiso denegado en Firestore"
                                                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Tiempo de espera agotado"
                                                FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Sesión no autenticada"
                                                else -> "Error Firestore (${ex.code.name})"
                                            }
                                            else -> ex.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: "Error de red inesperado"
                                        }
                                        updateCheckIsError = true
                                        updateDiagnosticText = buildString {
                                            append("Instalada: v$installedVersionName (code $installedVersionCode)\n")
                                            append("Remota: no disponible\n")
                                            append("URL HTTPS: no verificada\n")
                                            append("Error: $reason (sin caché local)")
                                        }
                                        onNotifyMessage("No se pudo buscar actualizaciones: $reason")
                                    } finally {
                                        isCheckingUpdate = false
                                    }
                                }
                            }
                        },
                        enabled = !isCheckingUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("account_manual_search_update_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscando actualizaciones...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar actualizaciones")
                        }
                    }
                    if (!updateDiagnosticText.isNullOrBlank()) {
                        val accentColor = if (updateCheckIsError) CautionAmber else CivicSky
                        Surface(
                            color = accentColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .testTag("account_update_diagnostic_box")
                        ) {
                            Text(
                                text = updateDiagnosticText.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 8. Cerrar sesión
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showEditProfileDialog = false },
            onSave = onUpdateProfile
        )
    }
}

@Composable
private fun CollapsibleAccountSection(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    statusBadge: String,
    statusBadgeColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val isDarkSection = MaterialTheme.colorScheme.background.luminance() < 0.25f
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevron_rotation"
    )
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkSection) 0.84f else 0.88f)
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .border(
                width = 1.dp,
                color = if (expanded) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.78f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 62.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = statusBadgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusBadgeColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Contraer $title" else "Expandir $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(chevronRotation)
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}
