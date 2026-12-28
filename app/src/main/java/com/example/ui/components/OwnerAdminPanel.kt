package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.ActivationCodeEntry
import com.example.data.AppMonetizationConfig
import com.example.data.CameraInquiry
import com.example.data.DEFAULT_MP_ALIAS
import com.example.data.DEFAULT_PLUS_ARS
import com.example.data.DEFAULT_SPONSOR_ARS
import com.example.data.NeighborhoodSponsor
import com.example.data.PlanSource
import com.example.data.PlanTier
import com.example.data.PlusRequest
import com.example.data.UserProfile
import com.example.data.resolveEffectivePlan
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.AlertMonitorPrefs
import com.example.utils.EmergencyActions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerAdminPanelContent(
    monetizationConfig: AppMonetizationConfig?,
    adminPlusRequests: List<PlusRequest>,
    adminUsers: List<UserProfile>,
    adminActivationCodes: List<ActivationCodeEntry>,
    adminAllSponsors: List<NeighborhoodSponsor>,
    adminCameraInquiries: List<CameraInquiry> = emptyList(),
    isBusy: Boolean,
    onApprovePlusRequest: (PlusRequest) -> Unit,
    onRejectPlusRequest: (String) -> Unit,
    onSetUserPlan: (uid: String, name: String, tier: PlanTier, durationDays: Int, existingExpiresAtMs: Long) -> Unit,
    onDeleteUserAdmin: (uid: String, name: String, inviteCode: String) -> Unit = { _, _, _ -> },
    onGenerateActivationCode: (note: String, onCreated: (String) -> Unit) -> Unit,
    onUpdateSponsorStatus: (sponsorId: String, active: Boolean, status: String) -> Unit,
    onDeleteSponsorAdmin: (sponsorId: String, businessName: String) -> Unit = { _, _ -> },
    onCreateSponsorAdmin: (businessName: String, category: String, desc: String, phone: String, muni: String, onCreated: () -> Unit) -> Unit,
    onSaveMonetizationConfig: (
        startIoAppId: String,
        mpAlias: String,
        verifyUrl: String,
        sponsorArs: Long,
        plusArs: Long,
        latestVersionCode: Long,
        latestVersionName: String,
        updateUrl: String
    ) -> Unit,
    onUpdateCameraInquiryStatus: (inquiryId: String, status: String) -> Unit = { _, _ -> },
    onDeleteCameraInquiry: (inquiryId: String) -> Unit = {},
    onNotifyMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) }

    val pendingPlusCount = adminPlusRequests.count { it.status == "PENDING" }
    val pendingSponsorCount = adminAllSponsors.count { it.status == "PENDING" }
    val pendingInquiriesCount = adminCameraInquiries.count { it.status == "PENDING" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_owner_panel_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = CautionAmber, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Control exclusivo del dueño · larejacam@gmail.com",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = CautionAmber
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                label = { Text("Pagos Plus ($pendingPlusCount)") }
            )
            FilterChip(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                label = { Text("Códigos") }
            )
            FilterChip(
                selected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                label = { Text("Vecinos (${adminUsers.size})") }
            )
            FilterChip(
                selected = selectedSection == 3,
                onClick = { selectedSection = 3 },
                label = { Text("Comercios ($pendingSponsorCount)") }
            )
            FilterChip(
                selected = selectedSection == 4,
                onClick = { selectedSection = 4 },
                label = { Text("Start.io y MP") }
            )
            FilterChip(
                selected = selectedSection == 5,
                onClick = { selectedSection = 5 },
                label = { Text("Consultas ($pendingInquiriesCount)") },
                modifier = Modifier.testTag("admin_tab_camera_inquiries")
            )
        }

        when (selectedSection) {
            0 -> AdminPlusRequestsSection(
                requests = adminPlusRequests,
                isBusy = isBusy,
                onApprove = onApprovePlusRequest,
                onReject = onRejectPlusRequest
            )

            1 -> AdminActivationCodesSection(
                codes = adminActivationCodes,
                isBusy = isBusy,
                onGenerate = onGenerateActivationCode,
                onCopyCode = { code ->
                    EmergencyActions.copyTextToClipboard(context, "Código RedActiva Plus", code)
                    onNotifyMessage("Código $code copiado.")
                }
            )

            2 -> AdminUsersAuditSection(
                users = adminUsers,
                isBusy = isBusy,
                onSetUserPlan = onSetUserPlan,
                onDeleteUser = onDeleteUserAdmin
            )

            3 -> AdminSponsorsSection(
                sponsors = adminAllSponsors,
                isBusy = isBusy,
                onUpdateStatus = onUpdateSponsorStatus,
                onDeleteSponsor = onDeleteSponsorAdmin,
                onCreateSponsor = onCreateSponsorAdmin
            )

            4 -> AdminConfigSection(
                config = monetizationConfig,
                isBusy = isBusy,
                onSave = onSaveMonetizationConfig
            )

            5 -> AdminCameraInquiriesSection(
                inquiries = adminCameraInquiries,
                isBusy = isBusy,
                onUpdateStatus = onUpdateCameraInquiryStatus,
                onDelete = onDeleteCameraInquiry
            )
        }
    }
}

@Composable
private fun AdminPlusRequestsSection(
    requests: List<PlusRequest>,
    isBusy: Boolean,
    onApprove: (PlusRequest) -> Unit,
    onReject: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (requests.isEmpty()) {
            Text(
                text = "No hay comprobantes enviados todavía.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            requests.take(25).forEach { req ->
                val badgeColor = when (req.status) {
                    "APPROVED" -> SafeEmerald
                    "REJECTED" -> PanicCrimson
                    else -> CautionAmber
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = req.fullName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = req.status,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                        if (req.userEmail.isNotBlank()) {
                            Text(
                                text = req.userEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = CivicSky
                            )
                        }
                        Text(
                            text = "N° Op. MP: ${req.transferReference} · $${req.amountArs} ARS",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (req.status == "PENDING") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onApprove(req) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafeEmerald,
                                        contentColor = NightCanvas
                                    ),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Aprobar Plus", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { onReject(req.id) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Rechazar", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminActivationCodesSection(
    codes: List<ActivationCodeEntry>,
    isBusy: Boolean,
    onGenerate: (note: String, onCreated: (String) -> Unit) -> Unit,
    onCopyCode: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Generá códigos de 1 solo uso para activar Plan Plus al instante apenas corroborás una transferencia.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 80) note = it },
            label = { Text("Nota / N° operación MP (opcional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onGenerate(note) { generated ->
                    note = ""
                    onCopyCode(generated)
                }
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = CivicSky, contentColor = NightCanvas),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("admin_generate_code_button")
        ) {
            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Generar código único Plus", fontWeight = FontWeight.Bold)
        }

        codes.take(20).forEach { entry ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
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
                            text = entry.code,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (entry.used) MaterialTheme.colorScheme.onSurfaceVariant else SafeEmerald
                        )
                        val desc = buildString {
                            append(if (entry.used) "Usado" else "Disponible")
                            if (entry.note.isNotBlank()) append(" · ${entry.note}")
                        }
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!entry.used) {
                        OutlinedButton(
                            onClick = { onCopyCode(entry.code) },
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copiar", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersAuditSection(
    users: List<UserProfile>,
    isBusy: Boolean,
    onSetUserPlan: (uid: String, name: String, tier: PlanTier, durationDays: Int, existingExpiresAtMs: Long) -> Unit,
    onDeleteUser: (uid: String, name: String, inviteCode: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var userToDelete by remember { mutableStateOf<UserProfile?>(null) }
    val nowMs = remember(users) { System.currentTimeMillis() }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("es", "AR")) }

    val counters = remember(users, nowMs) {
        var freeCount = 0
        var trialCount = 0
        var plusCount = 0
        var expiredCount = 0
        users.forEach { user ->
            val status = resolveEffectivePlan(user, nowMs)
            when {
                status.isExpired -> expiredCount++
                status.effectiveTier == PlanTier.TRIAL -> trialCount++
                status.effectiveTier == PlanTier.PLUS -> plusCount++
                else -> freeCount++
            }
        }
        listOf(
            Triple("Gratis", freeCount, CivicSky),
            Triple("Prueba activa", trialCount, CautionAmber),
            Triple("Plus activo", plusCount, SafeEmerald),
            Triple("Vencidos", expiredCount, PanicCrimson)
        )
    }

    val filtered = remember(users, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) users else users.filter {
            it.fullName.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.barrioName.lowercase().contains(q) ||
                it.municipality.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Contadores rápidos de 1 vistazo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            counters.forEach { (label, count, color) ->
                Surface(
                    color = color.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = color
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar vecino por nombre, barrio o teléfono") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        filtered.take(30).forEach { user ->
            val status = resolveEffectivePlan(user, nowMs)
            val badgeText = when {
                status.isExpired && status.rawTier == PlanTier.TRIAL -> "Prueba vencida → Gratis"
                status.isExpired -> "Plus vencido → Gratis"
                status.effectiveTier == PlanTier.TRIAL -> "PRUEBA (quedan ${status.remainingDays} ${if (status.remainingDays == 1) "día" else "días"})"
                status.effectiveTier == PlanTier.PLUS && status.expiresAtMs > 0L -> {
                    val formattedDate = dateFormatter.format(Date(status.expiresAtMs))
                    "PLUS (vence $formattedDate · quedan ${status.remainingDays} ${if (status.remainingDays == 1) "día" else "días"})"
                }
                status.effectiveTier == PlanTier.PLUS -> "PLUS (activo manual)"
                else -> "VECINO (Gratis)"
            }
            val badgeColor = when {
                status.isExpired -> PanicCrimson
                status.effectiveTier == PlanTier.TRIAL -> CautionAmber
                status.effectiveTier == PlanTier.PLUS -> SafeEmerald
                else -> CivicSky
            }
            val originLabel = status.sourceLabel.takeIf { it.isNotBlank() }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(
                                text = user.fullName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${user.barrioName}, ${user.municipality} · ${user.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { userToDelete = user },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("admin_delete_user_${user.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Eliminar usuario ${user.fullName}",
                                tint = PanicCrimson
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (originLabel != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = originLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // 3 botones rápidos (48.dp touch target)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSetUserPlan(user.userId, user.fullName, PlanTier.TRIAL, 7, user.planExpiresAtMs)
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_trial_7d_${user.userId}")
                        ) {
                            Text("+7 días Prueba", maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = {
                                onSetUserPlan(user.userId, user.fullName, PlanTier.PLUS, 30, user.planExpiresAtMs)
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafeEmerald,
                                contentColor = NightCanvas
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_plus_30d_${user.userId}")
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+30 días Plus", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                onSetUserPlan(user.userId, user.fullName, PlanTier.FREE, 0, 0L)
                            },
                            enabled = !isBusy && (status.isPlusOrTrial || status.isExpired || user.planTier != PlanTier.FREE.name),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_set_free_${user.userId}")
                        ) {
                            Text("Pasar a Gratis", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }

    userToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = PanicCrimson) },
            title = { Text("Eliminar usuario") },
            text = {
                Text(
                    "¿Seguro que querés borrar definitivamente a ${target.fullName} (${target.barrioName}, ${target.municipality}) de la base de datos?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        userToDelete = null
                        onDeleteUser(target.userId, target.fullName, target.inviteCode)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PanicCrimson, contentColor = NightCanvas)
                ) {
                    Text("Eliminar definitivo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AdminSponsorsSection(
    sponsors: List<NeighborhoodSponsor>,
    isBusy: Boolean,
    onUpdateStatus: (sponsorId: String, active: Boolean, status: String) -> Unit,
    onDeleteSponsor: (sponsorId: String, businessName: String) -> Unit,
    onCreateSponsor: (businessName: String, category: String, desc: String, phone: String, muni: String, onCreated: () -> Unit) -> Unit
) {
    var bName by remember { mutableStateOf("") }
    var bCat by remember { mutableStateOf("") }
    var bDesc by remember { mutableStateOf("") }
    var bPhone by remember { mutableStateOf("") }
    var bMuni by remember { mutableStateOf("") }
    var sponsorToDelete by remember { mutableStateOf<NeighborhoodSponsor?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Comercios Amigos globales (visibles en todos los municipios).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        sponsors.take(25).forEach { sponsor ->
            val sid = sponsor.sponsorId.ifBlank { sponsor.id }
            val badgeColor = if (sponsor.active) SafeEmerald else CautionAmber
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${sponsor.businessName} (${sponsor.categoryLabel})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = sponsor.status,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor
                        )
                    }
                    Text(
                        text = "Tel: ${sponsor.phone} · MP Op: ${sponsor.mpOperationId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicSky
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!sponsor.active) {
                            Button(
                                onClick = { onUpdateStatus(sid, true, "ACTIVE") },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("Activar global", maxLines = 1, softWrap = false)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onUpdateStatus(sid, false, "PAUSED") },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("Pausar", maxLines = 1, softWrap = false)
                            }
                        }
                        if (sponsor.status == "PENDING") {
                            OutlinedButton(
                                onClick = { onUpdateStatus(sid, false, "REJECTED") },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("Rechazar", maxLines = 1, softWrap = false)
                            }
                        }
                        IconButton(
                            onClick = { sponsorToDelete = sponsor },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("admin_delete_sponsor_$sid")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Eliminar comercio ${sponsor.businessName}",
                                tint = PanicCrimson
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text("Publicar Comercio Amigo directo", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        OutlinedTextField(value = bName, onValueChange = { if (it.length <= 60) bName = it }, label = { Text("Comercio") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bCat, onValueChange = { if (it.length <= 50) bCat = it }, label = { Text("Rubro") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bDesc, onValueChange = { if (it.length <= 140) bDesc = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bPhone, onValueChange = { if (it.length <= 25) bPhone = it }, label = { Text("Teléfono / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bMuni, onValueChange = { if (it.length <= 60) bMuni = it }, label = { Text("Zona de referencia (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                onCreateSponsor(bName, bCat, bDesc, bPhone, bMuni) {
                    bName = ""
                    bCat = ""
                    bDesc = ""
                    bPhone = ""
                    bMuni = ""
                }
            },
            enabled = !isBusy && bName.trim().length >= 2 && bCat.trim().length >= 2 && bPhone.trim().length >= 6,
            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Publicar Comercio Amigo")
        }
    }

    sponsorToDelete?.let { target ->
        val sid = target.sponsorId.ifBlank { target.id }
        AlertDialog(
            onDismissRequest = { sponsorToDelete = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = PanicCrimson) },
            title = { Text("Eliminar Comercio Amigo") },
            text = {
                Text("¿Eliminar definitivamente el anuncio de '${target.businessName}'? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        sponsorToDelete = null
                        onDeleteSponsor(sid, target.businessName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PanicCrimson, contentColor = NightCanvas)
                ) {
                    Text("Eliminar definitivo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sponsorToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AdminConfigSection(
    config: AppMonetizationConfig?,
    isBusy: Boolean,
    onSave: (
        startIoAppId: String,
        mpAlias: String,
        verifyUrl: String,
        sponsorArs: Long,
        plusArs: Long,
        latestVersionCode: Long,
        latestVersionName: String,
        updateUrl: String
    ) -> Unit
) {
    val startIoAppId = config?.startIoAppId.orEmpty()
    var mpAlias by remember(config?.mpAlias) {
        mutableStateOf(config?.mpAlias?.ifBlank { DEFAULT_MP_ALIAS } ?: DEFAULT_MP_ALIAS)
    }
    var verifyUrl by remember(config?.paymentVerifyUrl) {
        mutableStateOf(config?.paymentVerifyUrl.orEmpty())
    }
    var plusArsText by remember(config?.plusMonthlyArs) {
        mutableStateOf((config?.plusMonthlyArs?.takeIf { it > 0L } ?: DEFAULT_PLUS_ARS).toString())
    }
    var sponsorArsText by remember(config?.sponsorMonthlyArs) {
        mutableStateOf((config?.sponsorMonthlyArs?.takeIf { it > 0L } ?: DEFAULT_SPONSOR_ARS).toString())
    }
    val context = LocalContext.current
    val installedVersionCode = remember(context) { AlertMonitorPrefs.getInstalledVersionCode(context) }
    val installedVersionName = remember(context) { AlertMonitorPrefs.getInstalledVersionName(context) }
    var latestVersionCodeText by remember(config?.latestVersionCode, installedVersionCode) {
        mutableStateOf(
            (config?.latestVersionCode?.takeIf { it > 0L } ?: installedVersionCode).toString()
        )
    }
    var latestVersionName by remember(config?.latestVersionName, installedVersionName) {
        mutableStateOf(config?.latestVersionName?.ifBlank { installedVersionName } ?: installedVersionName)
    }
    var updateUrl by remember(config?.updateUrl) {
        mutableStateOf(config?.updateUrl.orEmpty())
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = mpAlias,
            onValueChange = { if (it.length <= 40) mpAlias = it },
            label = { Text("Alias Mercado Pago") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = plusArsText,
                onValueChange = { plusArsText = it.filter { ch -> ch.isDigit() }.take(7) },
                label = { Text("Plus ($ ARS)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = sponsorArsText,
                onValueChange = { sponsorArsText = it.filter { ch -> ch.isDigit() }.take(7) },
                label = { Text("Comercio ($ ARS)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = verifyUrl,
            onValueChange = { if (it.length <= 200) verifyUrl = it },
            label = { Text("URL verificación automática MP (HTTPS opcional)") },
            placeholder = { Text("https://tu-backend.../verify-mp") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            text = "Aviso de actualización remota (app_config/android_release)",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = SafeEmerald
        )
        Text(
            text = "Versión instalada actual: v$installedVersionName (Código $installedVersionCode). Cargá los 4 campos en Firebase Console cuando publiques un nuevo APK en GitHub Releases.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = latestVersionCodeText,
                onValueChange = { latestVersionCodeText = it.filter { ch -> ch.isDigit() }.take(6) },
                label = { Text("Último versionCode") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = latestVersionName,
                onValueChange = { if (it.length <= 24) latestVersionName = it },
                label = { Text("Última versión (ej. 0.1.5)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = updateUrl,
            onValueChange = { if (it.length <= 240) updateUrl = it },
            label = { Text("Enlace de actualización (HTTPS opcional)") },
            placeholder = { Text("https://github.com/jugoccp-a11y/Red-alerta/releases") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onSave(
                    startIoAppId,
                    mpAlias,
                    verifyUrl,
                    sponsorArsText.toLongOrNull() ?: DEFAULT_SPONSOR_ARS,
                    plusArsText.toLongOrNull() ?: DEFAULT_PLUS_ARS,
                    latestVersionCodeText.toLongOrNull() ?: 0L,
                    latestVersionName,
                    updateUrl
                )
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = CivicSky, contentColor = NightCanvas),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("admin_save_config_button")
        ) {
            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Guardar configuración global", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminCameraInquiriesSection(
    inquiries: List<CameraInquiry>,
    isBusy: Boolean,
    onUpdateStatus: (inquiryId: String, status: String) -> Unit,
    onDelete: (inquiryId: String) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Consultas recibidas sobre La Reja Cam (proyecto en pausa). Solo visibles para vos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (inquiries.isEmpty()) {
            Text(
                text = "Todavía no hay consultas registradas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            inquiries.take(40).forEach { inquiry ->
                val isAnswered = inquiry.status == "ANSWERED"
                val badgeColor = if (isAnswered) SafeEmerald else CautionAmber
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = inquiry.fullName.ifBlank { "Vecino" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (isAnswered) "RESPONDIDA" else "PENDIENTE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                        Text(
                            text = "${inquiry.propertyType} · ${inquiry.barrioName} (${inquiry.municipality})",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSky
                        )
                        if (inquiry.notes.isNotBlank()) {
                            Text(
                                text = inquiry.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { EmergencyActions.dialPhoneNumber(context, inquiry.phone) },
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Llamar", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = {
                                    EmergencyActions.openWhatsAppChat(
                                        context,
                                        inquiry.phone,
                                        "Hola ${inquiry.fullName}, te respondemos por tu consulta de La Reja Cam en RedActiva."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CivicSky, contentColor = NightCanvas),
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("WhatsApp", maxLines = 1, softWrap = false)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nextStatus = if (isAnswered) "PENDING" else "ANSWERED"
                                    onUpdateStatus(inquiry.id, nextStatus)
                                },
                                enabled = !isBusy && inquiry.id.isNotBlank(),
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isAnswered) "Reabrir" else "Respondida", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { onDelete(inquiry.id) },
                                enabled = !isBusy && inquiry.id.isNotBlank(),
                                modifier = Modifier.weight(0.75f).height(42.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Borrar consulta", tint = PanicCrimson, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Borrar", color = PanicCrimson, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
