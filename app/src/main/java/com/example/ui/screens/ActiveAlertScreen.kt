package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlertMessage
import com.example.data.CHAT_MAX_CHARS
import com.example.data.GeoUtils
import com.example.data.PanicAlert
import com.example.data.UserProfile
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.PanicCrimsonDark
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveAlertScreen(
    alert: PanicAlert,
    profile: UserProfile,
    messages: List<AlertMessage>,
    cooldownSeconds: Int,
    isSimulacro: Boolean,
    activatedAtMs: Long = alert.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    onBack: () -> Unit,
    onStopSiren: () -> Unit,
    onMarkCalled911: () -> Unit,
    onResolveAlert: () -> Unit,
    onDeleteAlert: () -> Unit,
    onSendMessage: (text: String, quickAction: Boolean) -> Unit
) {
    val context = LocalContext.current
    var chatInput by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val resolvedActivatedMs = remember(alert.id, alert.createdAt, activatedAtMs) {
        alert.createdAt?.toDate()?.time ?: activatedAtMs
    }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(resolvedActivatedMs) {
        while (isActive) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    // Al abrir la alerta o notificación, silenciar de inmediato el tono activo sin cerrar la alerta ni borrar la notificación
    LaunchedEffect(alert.id) {
        if (!isSimulacro && alert.userId != profile.userId) {
            onStopSiren()
        }
    }

    BackHandler(onBack = onBack)

    val distMeters = GeoUtils.distanceMeters(
        profile.latitude,
        profile.longitude,
        alert.latitude,
        alert.longitude
    )
    val isCreator = alert.userId == profile.userId
    val isAlertStillActive = isSimulacro || alert.isAlertActive

    if (!isAlertStillActive) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(24.dp)
                .testTag("alert_closed_remotely_view"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Alerta finalizada",
                tint = SafeEmerald,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Alerta cancelada / finalizada",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Todo está bien. La alerta de ${alert.senderName} ya fue cerrada.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("closed_alert_back_button")
            ) {
                Text("Volver ahora", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        // Cabecera de emergencia de alto contraste
        Surface(
            color = if (isSimulacro) CautionAmber else PanicCrimsonDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al mapa",
                            tint = if (isSimulacro) NightCanvas else Color.White
                        )
                    }
                    Text(
                        text = if (isSimulacro) stringResource(R.string.simulacro_badge) else "\u2757 EMERGENCIA ACTIVA · ${alert.typeEnum.label.uppercase()}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSimulacro) NightCanvas else Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onStopSiren,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("silence_alert_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsOff,
                            contentDescription = "Silenciar esta alerta",
                            tint = if (isSimulacro) NightCanvas else Color.White
                        )
                    }
                }

                // Contador en tiempo real de activación de la alerta
                Surface(
                    color = if (isSimulacro) NightCanvas else CautionAmber,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "\u2757 Activada hace ${GeoUtils.formatElapsedSince(resolvedActivatedMs, nowMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSimulacro) CautionAmber else NightCanvas,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("alert_elapsed_timer")
                    )
                }

                // Nombre y Dirección exacta del vecino en peligro
                Text(
                    text = alert.senderName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isSimulacro) NightCanvas else Color.White
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = if (isSimulacro) NightCanvas else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${alert.senderAddress} · ${alert.barrioName} (${GeoUtils.formatDistanceAndBlocks(distMeters)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSimulacro) NightCanvas else Color.White
                    )
                }
            }
        }

        // Contenido principal con llamadas, coordinación y chat operativo
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isCreator || isSimulacro) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SafeEmerald.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, SafeEmerald, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isSimulacro) "Simulacro local en curso" else "Activaste esta alerta",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SafeEmerald
                            )
                            Button(
                                onClick = onResolveAlert,
                                colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("resolve_alert_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSimulacro) "Finalizar simulacro" else "Ya estoy a salvo · Cerrar alerta",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (!isSimulacro) {
                                OutlinedButton(
                                    onClick = { showDeleteConfirmDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PanicCrimson),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("delete_alert_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Eliminar alerta definitivamente")
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Botones gigantes de llamada rápida 911 / 100 / 107
                Text(
                    text = if (isCreator) "Llamar a emergencias:" else "¿Cómo ayudar? Llamada rápida (dictá dirección):",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmergencyDialButton(
                        number = "911",
                        serviceLabel = "Policía",
                        color = CivicSky,
                        tag = "call_911_button",
                        modifier = Modifier.weight(1f),
                        onClick = { EmergencyActions.dialPhoneNumber(context, "911") }
                    )
                    EmergencyDialButton(
                        number = "100",
                        serviceLabel = "Bomberos",
                        color = CautionAmber,
                        tag = "call_100_button",
                        modifier = Modifier.weight(1f),
                        onClick = { EmergencyActions.dialPhoneNumber(context, "100") }
                    )
                    EmergencyDialButton(
                        number = "107",
                        serviceLabel = "SAME",
                        color = SafeEmerald,
                        tag = "call_107_button",
                        modifier = Modifier.weight(1f),
                        onClick = { EmergencyActions.dialPhoneNumber(context, "107") }
                    )
                }
            }

            item {
                // Coordinación para no saturar el 911 + Ver ruta
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (alert.callerName.isNotBlank()) {
                            Surface(
                                color = SafeEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SafeEmerald)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${alert.callerName} ya llamó al 911 · ${alert.responderCount} vecinos atentos",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SafeEmerald
                                    )
                                }
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackButtons = maxWidth < 330.dp
                            if (stackButtons) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onMarkCalled911()
                                            onSendMessage("Ya llamé al 911 con la dirección.", true)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("mark_called_911_button")
                                    ) {
                                        Text("Ya llamé al 911", maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            EmergencyActions.openExternalMap(
                                                context,
                                                alert.latitude,
                                                alert.longitude,
                                                alert.senderAddress
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ver ruta", maxLines = 1, softWrap = false)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onMarkCalled911()
                                            onSendMessage("Ya llamé al 911 con la dirección.", true)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("mark_called_911_button")
                                    ) {
                                        Text("Ya llamé al 911", maxLines = 1, softWrap = false)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            EmergencyActions.openExternalMap(
                                                context,
                                                alert.latitude,
                                                alert.longitude,
                                                alert.senderAddress
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ver ruta", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Ficha del siniestro y condiciones médicas / medicación del vecino
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (alert.hasMedicalInfo) PanicCrimson else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(16.dp)
                        )
                        .testTag("alert_medical_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MedicalServices,
                                contentDescription = null,
                                tint = if (alert.hasMedicalInfo) PanicCrimson else CivicSky,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Siniestro y ficha médica",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (alert.hasMedicalInfo) PanicCrimson else CivicSky
                            )
                        }
                        Text(
                            text = "${alert.senderName} está sufriendo ${alert.typeEnum.incidentPhrase}.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (alert.hasMedicalInfo) {
                            if (alert.medicalConditions.isNotBlank()) {
                                Text(
                                    text = "Condiciones médicas: ${alert.medicalConditions}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CautionAmber
                                )
                            }
                            if (alert.medications.isNotBlank()) {
                                Text(
                                    text = "Medicación habitual: ${alert.medications}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                            if (alert.medicalNotes.isNotBlank()) {
                                Text(
                                    text = "Observaciones: ${alert.medicalNotes}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = "Sin condiciones médicas ni medicación declaradas en su ficha.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                // Respuestas operativas en 1 toque
                Text(
                    text = "Chat operativo:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Estoy atento desde casa",
                        "Salgo a la vereda",
                        "Veo patrullero llegando",
                        "Falsa alarma"
                    ).forEach { quick ->
                        AssistChip(
                            onClick = { onSendMessage(quick, true) },
                            label = { Text(quick) }
                        )
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.userId}_${it.text}" } }) { msg ->
                val isMine = msg.userId == profile.userId
                Surface(
                    color = if (msg.quickAction) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else if (isMine) {
                        CivicSky.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = msg.authorName,
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSky
                        )
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Caja de texto limitada a 120 caracteres + cooldown 45s
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (cooldownSeconds > 0) {
                    Text(
                        text = "Podés volver a escribir en ${cooldownSeconds}s (las respuestas rápidas siguen habilitadas).",
                        style = MaterialTheme.typography.labelSmall,
                        color = CautionAmber,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { if (it.length <= CHAT_MAX_CHARS) chatInput = it },
                        placeholder = { Text("Escribí un dato concreto...") },
                        singleLine = true,
                        enabled = cooldownSeconds == 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("operational_chat_input")
                    )
                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank()) {
                                onSendMessage(chatInput, false)
                                chatInput = ""
                            }
                        },
                        enabled = chatInput.isNotBlank() && cooldownSeconds == 0,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar dato breve",
                            tint = CivicSky
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("¿Eliminar esta alerta?") },
            text = {
                Text("Se borrará del mapa y de la pantalla de los vecinos. Si la emergencia terminó y querés dejar registro, podés usar 'Cerrar alerta'.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAlert()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PanicCrimson, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_alert_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun EmergencyDialButton(
    number: String,
    serviceLabel: String,
    color: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = NightCanvas),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .testTag(tag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Call, contentDescription = "Llamar al $number $serviceLabel", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = number,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
            Text(
                text = serviceLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center
            )
        }
    }
}
