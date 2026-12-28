package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SafeEmerald

enum class PlusUpsellReason(val title: String, val benefitMessage: String) {
    THIRD_RELATIVE(
        title = "Cuidá a toda tu familia sin límite",
        benefitMessage = "En Plan Vecino ($0) tenés hasta 2 familiares vinculados y esos vínculos siguen siempre activos. Con Plan Familia Plus sumás a toda tu familia sin límite, alertas automáticas de batería baja y seguimiento en vivo."
    ),
    RELATIVE_ZONES(
        title = "Zonas habituales con aviso automático",
        benefitMessage = "Recibí un aviso tranquilo cada vez que tus familiares lleguen o salgan del colegio, el trabajo o casa. Es un beneficio de Plan Familia Plus que cubre el cuidado de todo el grupo familiar."
    ),
    LIVE_GPS_TRACKING(
        title = "GPS en vivo y Modo Encuentro",
        benefitMessage = "Acompañá en el mapa el recorrido en tiempo real durante traslados y encuentros familiares. Recordá: ante una emergencia real, el pánico de 550 m, las alertas y tu ficha médica son gratis para siempre."
    )
}

@Composable
fun PlusUpsellDialog(
    reason: PlusUpsellReason,
    canClaimReferralTrial: Boolean,
    plusMonthlyArs: Long,
    onInviteForTrial: () -> Unit,
    onViewPlans: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = CautionAmber,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = reason.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = reason.benefitMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = SafeEmerald.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$$plusMonthlyArs ARS/mes cubre el cuidado del grupo familiar, no solo una persona.",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SafeEmerald,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                if (canClaimReferralTrial) {
                    Button(
                        onClick = onInviteForTrial,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CivicSky,
                            contentColor = NightCanvas
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("upsell_invite_trial_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Probar 7 días gratis invitando a un familiar",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onViewPlans,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("upsell_view_plans_button")
                ) {
                    Text(
                        text = "Ver Plan Familia Plus ($$plusMonthlyArs/mes)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Ahora no")
            }
        }
    )
}
