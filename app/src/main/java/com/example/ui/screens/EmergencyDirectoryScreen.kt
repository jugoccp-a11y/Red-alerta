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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BuenosAiresCatalog
import com.example.data.EmergencyContactItem
import com.example.data.UserProfile
import com.example.data.WalkSession
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions

@Composable
fun EmergencyDirectoryScreen(
    profile: UserProfile,
    activeWalkSession: WalkSession?,
    walkRemainingSeconds: Long,
    showWalkSetupDialog: Boolean,
    onOpenWalkSetup: () -> Unit,
    onDismissWalkSetup: () -> Unit,
    onStartWalkSession: (destination: String, durationMinutes: Long, notifyName: String) -> Unit,
    onMarkWalkArrived: (String) -> Unit,
    onActivatePlusTrial: () -> Unit
) {
    val context = LocalContext.current
    val contacts = remember(profile.municipality) {
        BuenosAiresCatalog.directoryForMunicipality(profile.municipality)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Emergencias · ${profile.municipality}",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Marcación en 1 toque y seguimiento seguro para tu regreso a casa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tarjeta destacada: Modo Volviendo a Casa
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (activeWalkSession != null) SafeEmerald else CivicSky.copy(alpha = 0.5f),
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
                        Text(
                            text = "Modo Volviendo a Casa",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    if (activeWalkSession != null) {
                        val mins = walkRemainingSeconds / 60
                        val secs = walkRemainingSeconds % 60
                        Text(
                            text = "Trayecto: ${activeWalkSession.destinationLabel}\nAviso a: ${activeWalkSession.notifyTargetName}",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Tiempo restante: ${String.format("%02d:%02d", mins, secs)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SafeEmerald
                        )
                        Button(
                            onClick = { onMarkWalkArrived(activeWalkSession.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ya entré a casa · Todo bien")
                        }
                    } else {
                        Text(
                            text = "Si volvés tarde de la parada o estación, activá un temporizador. Si no confirmás al llegar, se alerta a tu contacto familiar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                if (profile.hasPlusAccess) onOpenWalkSetup() else onActivatePlusTrial()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("directory_start_walk_button")
                        ) {
                            Text(if (profile.hasPlusAccess) "Iniciar recorrido seguro" else "Activar prueba Plus para usar")
                        }
                    }
                }
            }
        }

        // Dirección lista para dictar al operador
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "TU DOMICILIO PARA DICTAR AL OPERADOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicSky
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${profile.address} · Barrio ${profile.barrioName} (${profile.municipality})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        items(contacts) { item ->
            DirectoryContactCard(
                contact = item,
                onCall = { EmergencyActions.dialPhoneNumber(context, item.phone) }
            )
        }
    }

    if (showWalkSetupDialog) {
        WalkSetupDialog(
            defaultNotifyName = profile.trustedContactName.ifBlank { "Familiar de confianza" },
            onDismiss = onDismissWalkSetup,
            onConfirm = onStartWalkSession
        )
    }
}

@Composable
private fun DirectoryContactCard(
    contact: EmergencyContactItem,
    onCall: () -> Unit
) {
    val badgeColor = when (contact.category) {
        "Urgente" -> PanicCrimson
        "Comisaría" -> CivicSky
        "Bomberos" -> CautionAmber
        "Hospital" -> SafeEmerald
        else -> CivicSky
    }
    val icon = when (contact.category) {
        "Hospital" -> Icons.Filled.LocalHospital
        "Comisaría" -> Icons.Filled.LocalPolice
        else -> Icons.Filled.Shield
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
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = badgeColor)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(contact.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = contact.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = contact.phone,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onCall,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Llamar a ${contact.title}", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Llamar")
            }
        }
    }
}

@Composable
private fun WalkSetupDialog(
    defaultNotifyName: String,
    onDismiss: () -> Unit,
    onConfirm: (destination: String, durationMinutes: Long, notifyName: String) -> Unit
) {
    var originLabel by remember { mutableStateOf("Desde la parada del colectivo hasta casa") }
    var durationMinutes by remember { mutableLongStateOf(15L) }
    var notifyName by remember { mutableStateOf(defaultNotifyName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Iniciar 'Volviendo a Casa'") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = originLabel,
                    onValueChange = { originLabel = it },
                    label = { Text("Trayecto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notifyName,
                    onValueChange = { notifyName = it },
                    label = { Text("Avisar a") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tiempo estimado:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10L, 15L, 25L, 40L).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (originLabel.trim().length >= 2) {
                        onConfirm(originLabel, durationMinutes, notifyName)
                        onDismiss()
                    }
                }
            ) {
                Text("Activar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
