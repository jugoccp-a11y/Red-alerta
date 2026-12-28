package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NeighborhoodSponsor
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions

private fun List<NeighborhoodSponsor>.onlyRealActiveSponsors(): List<NeighborhoodSponsor> =
    filter {
        it.active &&
            !it.id.startsWith("demo_", ignoreCase = true) &&
            it.businessName.isNotBlank() &&
            it.phone.isNotBlank() &&
            (it.status.equals("ACTIVE", ignoreCase = true) ||
                it.status.equals("APPROVED", ignoreCase = true))
    }

/**
 * Desactivado por directiva ejecutiva: no renderiza placeholders, textos de
 * "Espacio patrocinado", cajas vacías ni dispara el SDK de Start.io.
 */
@Composable
fun StartIoCompactBottomBanner(
    appId: String,
    adTag: String = "bottom_bar",
    modifier: Modifier = Modifier
) = Unit

/**
 * Banner rotativo de "Comercio Amigo".
 * Solo se renderiza si existe al menos un sponsor real activo y aprobado.
 * Si no hay sponsors reales cargados, no ocupa ningún espacio ni dibuja contenedores.
 */
@Composable
fun RotatingLocalSponsorBanner(
    sponsors: List<NeighborhoodSponsor>,
    sectionKey: String,
    modifier: Modifier = Modifier
) {
    val realSponsors = remember(sponsors) { sponsors.onlyRealActiveSponsors() }
    if (realSponsors.isEmpty()) return

    val context = LocalContext.current
    var previousSponsorId by remember { mutableStateOf<String?>(null) }
    var selectedSponsor by remember { mutableStateOf<NeighborhoodSponsor?>(null) }
    var detailSponsor by remember { mutableStateOf<NeighborhoodSponsor?>(null) }

    LaunchedEffect(sectionKey, realSponsors) {
        val pool = if (realSponsors.size > 1 && previousSponsorId != null) {
            realSponsors.filter { it.id != previousSponsorId }.ifEmpty { realSponsors }
        } else {
            realSponsors
        }
        val picked = pool.randomOrNull()
        selectedSponsor = picked
        previousSponsorId = picked?.id
    }

    val sponsor = selectedSponsor ?: realSponsors.firstOrNull() ?: return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, CautionAmber.copy(alpha = 0.72f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { detailSponsor = sponsor }
            .testTag("rotating_local_sponsor_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            CautionAmber.copy(alpha = 0.20f),
                            SafeEmerald.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Surface(
                    color = CautionAmber,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "COMERCIO AMIGO",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = NightCanvas,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sponsor.businessName} · ${sponsor.categoryLabel}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = sponsor.description.ifBlank {
                        sponsor.municipality.takeIf { it.isNotBlank() }?.let { "Zona $it" }
                            ?: "Comercio amigo de RedActiva"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { EmergencyActions.dialPhoneNumber(context, sponsor.phone) }
                        .testTag("rotating_sponsor_call_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Llamar a ${sponsor.businessName}",
                            tint = SafeEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    color = CivicSky,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            EmergencyActions.openWhatsAppChat(
                                context,
                                sponsor.phone,
                                "Hola ${sponsor.businessName}, vi tu comercio en RedActiva!"
                            )
                        }
                        .testTag("rotating_sponsor_whatsapp_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = "WhatsApp de ${sponsor.businessName}",
                            tint = NightCanvas,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    detailSponsor?.let { active ->
        AlertDialog(
            onDismissRequest = { detailSponsor = null },
            icon = { Icon(Icons.Filled.Storefront, contentDescription = null, tint = CautionAmber) },
            title = { Text(active.businessName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Comercio Amigo · ${active.categoryLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CautionAmber
                    )
                    if (active.description.isNotBlank()) {
                        Text(active.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (active.municipality.isNotBlank()) {
                        Text(
                            text = "Zona referencia: ${active.municipality}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSky
                        )
                    }
                    Text(
                        text = "Tel: ${active.phone}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailSponsor = null
                        EmergencyActions.openWhatsAppChat(
                            context,
                            active.phone,
                            "Hola ${active.businessName}, vi tu comercio en RedActiva!"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CivicSky, contentColor = NightCanvas)
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            detailSponsor = null
                            EmergencyActions.dialPhoneNumber(context, active.phone)
                        }
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Llamar")
                    }
                    TextButton(onClick = { detailSponsor = null }) {
                        Text("Cerrar")
                    }
                }
            }
        )
    }
}

/**
 * Desactivado por directiva ejecutiva: no renderiza bloques de publicidad ni
 * tarjetas de espacio reservado para sponsors dentro de Municipio.
 * Se conserva la firma para mantener compatibilidad de compilación.
 */
@Composable
fun StrategicSponsorBanner(
    municipality: String,
    startIoAppId: String,
    activeSponsors: List<NeighborhoodSponsor>,
    onOpenSponsorFlow: () -> Unit,
    modifier: Modifier = Modifier
) = Unit
