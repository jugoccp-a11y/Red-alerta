package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActiveZoneInfo
import com.example.data.GeoUtils
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalityChatMessage
import com.example.data.PanicAlert
import com.example.data.UserProfile
import com.example.ui.theme.CivicSky
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.PanicCrimsonDark
import com.example.utils.MunicipalBulletinFetcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun BarrioChatScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    municipalityNeighborsCount: Long,
    activeAlerts: List<PanicAlert>,
    alertFirstSeenMs: Map<String, Long> = emptyMap(),
    messages: List<MunicipalityChatMessage>,
    municipalBulletins: List<MunicipalBulletinItem>,
    onSendMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onOpenMunicipioTab: () -> Unit
) {
    val context = LocalContext.current
    var messageInput by remember { mutableStateOf("") }
    var alertPendingDelete by remember { mutableStateOf<PanicAlert?>(null) }
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val openAlerts = remember(activeAlerts, nowMs) {
        activeAlerts.filter { it.isCurrentlyActive(nowMs) }
    }
    LaunchedEffect(openAlerts.isNotEmpty()) {
        if (openAlerts.isNotEmpty()) {
            while (isActive) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Cabecera del Chat Municipal (cambia automáticamente al municipio donde estés)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            imageVector = Icons.Filled.ChatBubble,
                            contentDescription = null,
                            tint = CivicSky,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chat · ${activeZone.municipality}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Group,
                                contentDescription = null,
                                tint = CivicSky,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$municipalityNeighborsCount conectados",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Text(
                    text = if (activeZone.awayFromHome) {
                        "Estás ahora en ${activeZone.barrioName} (${activeZone.municipality}) · Solo ves mensajes de este municipio"
                    } else {
                        "Canal abierto de todo ${activeZone.municipality} · Tu barrio: ${activeZone.barrioName}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Alertas activas con acceso al chat operativo o eliminación por su autor
                if (openAlerts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    openAlerts.take(3).forEach { alert ->
                        val isCreator = alert.userId == profile.userId
                        Surface(
                            color = PanicCrimsonDark,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAlert(alert) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        val activatedMs = alert.createdAt?.toDate()?.time
                                            ?: alertFirstSeenMs[alert.id]
                                            ?: nowMs
                                        Text(
                                            text = "\u2757 Alerta activa: ${alert.senderName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Hace ${GeoUtils.formatElapsedSince(activatedMs, nowMs)} · Tocar para abrir chat operativo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                if (isCreator) {
                                    IconButton(
                                        onClick = { alertPendingDelete = alert },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Eliminar mi alerta",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lista de mensajes del municipio
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChatBubble,
                                contentDescription = null,
                                tint = CivicSky,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Todavía no hay mensajes en ${activeZone.municipality}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Escribí abajo para avisar cortes de calle, movimiento sospechoso o novedades en ${activeZone.barrioName}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id.ifBlank { "${it.userId}_${it.text}" } }) { msg ->
                    val isMine = msg.userId == profile.userId
                    val formattedTime = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "ahora"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            color = if (isMine) CivicSky.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .border(
                                    width = 1.dp,
                                    color = if (isMine) CivicSky.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val barrioBadge = if (msg.barrioName.isNotBlank()) " · ${msg.barrioName}" else ""
                                    Text(
                                        text = if (isMine) "Vos$barrioBadge · $formattedTime" else "${msg.authorName}$barrioBadge · $formattedTime",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CivicSky
                                    )
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isMine && msg.id.isNotBlank()) {
                                    IconButton(
                                        onClick = { onDeleteMessage(msg.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Borrar mensaje",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chips rápidos + caja de texto + resumen de Información del Municipio por debajo del chat
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            "Todo tranquilo por ${activeZone.barrioName}",
                            "¿Vieron movimiento recién?",
                            "Corte de calle / luz por la zona",
                            "Pasó el patrullero"
                        )
                    ) { quick ->
                        AssistChip(
                            onClick = { onSendMessage(quick) },
                            label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { if (it.length <= 300) messageInput = it },
                        placeholder = { Text("Escribí al chat de ${activeZone.municipality}...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("barrio_chat_input")
                    )
                    IconButton(
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                onSendMessage(messageInput)
                                messageInput = ""
                            }
                        },
                        enabled = messageInput.isNotBlank(),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("barrio_chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar mensaje al municipio",
                            tint = CivicSky
                        )
                    }
                }

                // Sección compacta debajo del chat sobre boletín e información oficial del municipio
                val latestBulletin = municipalBulletins.firstOrNull()
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMunicipioTab() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = CivicSky, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = latestBulletin?.let { "Boletín ${activeZone.municipality}: ${it.title}" }
                                    ?: "Información oficial de ${activeZone.municipality} (tormentas, cortes y emergencias)",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (latestBulletin != null) {
                                TextButton(
                                    onClick = { MunicipalBulletinFetcher.openBulletinLink(context, latestBulletin.url) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Nota", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            TextButton(
                                onClick = onOpenMunicipioTab,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Ver Municipio", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    val alertToDelete = alertPendingDelete
    if (alertToDelete != null) {
        AlertDialog(
            onDismissRequest = { alertPendingDelete = null },
            title = { Text("¿Eliminar tu alerta?") },
            text = { Text("Se borrará del mapa y del aviso de los vecinos de ${alertToDelete.barrioName}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAlert(alertToDelete.id)
                        alertPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PanicCrimson, contentColor = Color.White)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { alertPendingDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
