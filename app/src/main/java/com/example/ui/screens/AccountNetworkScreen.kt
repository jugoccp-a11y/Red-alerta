package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarrioStats
import com.example.data.CameraInquiry
import com.example.data.PlanTier
import com.example.data.UserProfile
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions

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
    isBusy: Boolean,
    onActivatePlusTrial: (transferRef: String, activateTrialNow: Boolean) -> Unit,
    onSwitchPlanPreview: (PlanTier) -> Unit,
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
    onUpdateTrustedContact: (name: String, phone: String) -> Unit,
    onUpdateMedicalInfo: (conditions: String, medications: String, notes: String) -> Unit,
    onSubmitCameraInquiry: (propertyType: String, notes: String) -> Unit,
    onStartLocalSimulacro: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var transferRef by remember { mutableStateOf("") }
    var trustedName by remember(profile.trustedContactName) { mutableStateOf(profile.trustedContactName) }
    var trustedPhone by remember(profile.trustedContactPhone) { mutableStateOf(profile.trustedContactPhone) }
    var medicalConditions by remember(profile.medicalConditions) { mutableStateOf(profile.medicalConditions) }
    var medications by remember(profile.medications) { mutableStateOf(profile.medications) }
    var medicalNotes by remember(profile.medicalNotes) { mutableStateOf(profile.medicalNotes) }
    var propertyType by remember { mutableStateOf("CASA") }
    var cameraNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Perfil y Domicilio (editable)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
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
                }
            }
        }

        // 2. Ficha Médica de Emergencia (condiciones y medicación visibles en alertas reales)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (profile.hasMedicalInfo) PanicCrimson.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = PanicCrimson)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ficha Médica, Condiciones y Medicación",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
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
        }

        // 3. Contacto familiar de confianza + Simulacro Local
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Contacto familiar y Simulacro", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = trustedName,
                        onValueChange = { trustedName = it },
                        label = { Text("Nombre del familiar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = trustedPhone,
                        onValueChange = { trustedPhone = it },
                        label = { Text("Teléfono familiar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onUpdateTrustedContact(trustedName, trustedPhone) },
                        enabled = trustedName.trim().length >= 2 && trustedPhone.trim().length >= 6,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Guardar contacto familiar")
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
        }

        // 4. Plan Freemium vs Plan Plus ($5.000 ARS/mes)
        item {
            val isPlus = profile.hasPlusAccess
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (isPlus) SafeEmerald else CautionAmber, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (isPlus) SafeEmerald else CautionAmber
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = profile.tierEnum.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Text(
                        text = "• Plan Vecino ($0): Recibís alertas de todo ${profile.barrioName}, ves mapa semáforo y llamás rápido al 911/100/107.\n• Plan Plus ($5.000 ARS/mes): Botón de Pánico, Reportes con foto, Chat operativo, Volviendo a Casa y grupo familiar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!isPlus) {
                        Button(
                            onClick = { onActivatePlusTrial("PRUEBA-7-DIAS", true) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("activate_plus_trial_button")
                        ) {
                            Text("Activar prueba Plus gratis (7 días)")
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
                                    text = "Suscripción mensual: $5.000 ARS · Alias: redactiva.vecinal.mp",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CivicSky
                                )
                                OutlinedTextField(
                                    value = transferRef,
                                    onValueChange = { transferRef = it },
                                    label = { Text("N° de comprobante / referencia") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = {
                                        if (transferRef.trim().length >= 2) {
                                            onActivatePlusTrial(transferRef, false)
                                            transferRef = ""
                                        }
                                    },
                                    enabled = transferRef.trim().length >= 2 && !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Informar pago $5.000 ARS")
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSwitchPlanPreview(PlanTier.FREE) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Probar vista de Plan Vecino (Gratis)")
                        }
                    }
                }
            }
        }

        // 5. Invitar Vecinos de tu Barrio
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = CivicSky)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invitá a tu barrio", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Tu código de invitación: ${profile.inviteCode}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CivicSky
                    )
                    Button(
                        onClick = {
                            EmergencyActions.shareInviteCode(context, profile.inviteCode, profile.barrioName)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_invite_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compartir invitación por WhatsApp")
                    }
                }
            }
        }

        // 6. Sección Futura: La Reja Cam - Instalación de Cámaras
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CivicSky.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = CivicSky)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.la_reja_cam_brand)} · Instalación de Cámaras",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "¿Querés reforzar tu vivienda, comercio o cuadra con cámaras de seguridad? Dejanos tu consulta para presupuestar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CASA" to "Casa", "COMERCIO" to "Comercio", "CUADRA" to "Cuadra").forEach { (key, label) ->
                            FilterChip(
                                selected = propertyType == key,
                                onClick = { propertyType = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cameraNotes,
                        onValueChange = { if (it.length <= 300) cameraNotes = it },
                        label = { Text("Cantidad aprox. de cámaras o consulta") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSubmitCameraInquiry(propertyType, cameraNotes)
                            cameraNotes = ""
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("camera_inquiry_submit_button")
                    ) {
                        Text("Solicitar presupuesto La Reja Cam")
                    }
                    if (cameraInquiries.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tenés ${cameraInquiries.size} consulta(s) registrada(s).",
                                style = MaterialTheme.typography.labelMedium,
                                color = SafeEmerald
                            )
                        }
                    }
                }
            }
        }

        // 7. Cerrar sesión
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

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showEditProfileDialog = false },
            onSave = onUpdateProfile
        )
    }
}
