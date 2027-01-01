package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.SafeEmerald
import com.example.utils.BadgeItemState
import com.example.utils.BadgesSnapshot

private fun badgeIconAndTint(id: String): Pair<ImageVector, Color> = when (id) {
    "first_step" -> Icons.Filled.Flag to SafeEmerald
    "streak_7" -> Icons.Filled.CalendarToday to CivicSky
    "streak_30" -> Icons.Filled.LocalFireDepartment to CautionAmber
    "family_connected" -> Icons.Filled.FamilyRestroom to SafeEmerald
    "good_neighbor" -> Icons.Filled.Group to CivicSky
    "first_hand" -> Icons.Filled.VolunteerActivism to CautionAmber
    "barrio_guard" -> Icons.Filled.Shield to SafeEmerald
    "attentive_eye" -> Icons.Filled.Visibility to CivicSky
    "barrio_voice" -> Icons.Filled.RecordVoiceOver to CautionAmber
    "safe_return" -> Icons.Filled.DirectionsWalk to SafeEmerald
    else -> Icons.Filled.EmojiEvents to CautionAmber
}

/**
 * Tarjeta compacta de Resumen semanal 100% local ($0 Firebase).
 */
@Composable
fun WeeklyLocalSummaryCard(
    weekOpenDays: Int,
    activeNeighborsCount: Long,
    totalContributions: Int,
    modifier: Modifier = Modifier
) {
    val daysWord = if (weekOpenDays == 1) "día" else "días"
    val contribWord = if (totalContributions == 1) "aporte" else "aportes"
    val neighborWord = if (activeNeighborsCount == 1L) "vecino activo" else "vecinos activos"

    Surface(
        color = SafeEmerald.copy(alpha = 0.11f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SafeEmerald.copy(alpha = 0.40f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_local_summary_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = SafeEmerald.copy(alpha = 0.18f),
                shape = CircleShape,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.HealthAndSafety,
                        contentDescription = null,
                        tint = SafeEmerald,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Resumen semanal en tu dispositivo",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Esta semana en tu app: $weekOpenDays $daysWord ingresando · $activeNeighborsCount $neighborWord ahora · $totalContributions $contribWord en tu red.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Contenido modesto y ordenado de la Vitrina de 10 Insignias (100% local, $0 Firebase).
 */
@Composable
fun BadgesShowcaseContent(
    snapshot: BadgesSnapshot,
    activeNeighborsCount: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WeeklyLocalSummaryCard(
            weekOpenDays = snapshot.weekOpenDays,
            activeNeighborsCount = activeNeighborsCount,
            totalContributions = snapshot.totalContributions
        )

        Text(
            text = "Lograste ${snapshot.unlockedCount} de ${snapshot.badges.size} insignias · Racha actual: ${snapshot.streakDays} ${if (snapshot.streakDays == 1) "día" else "días"}. Todo se guarda solo en tu celular.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            snapshot.badges.forEach { badge ->
                BadgeRowItem(badge = badge)
            }
        }
    }
}

@Composable
private fun BadgeRowItem(badge: BadgeItemState) {
    val (icon, baseAccent) = badgeIconAndTint(badge.id)
    val accent = if (badge.unlocked) baseAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val progress = if (badge.target > 0) (badge.current.toFloat() / badge.target.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        color = if (badge.unlocked) {
            baseAccent.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) baseAccent.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("badge_item_${badge.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = if (badge.unlocked) baseAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (badge.unlocked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Insignia lograda",
                                tint = baseAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Lograda",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = baseAccent
                            )
                        }
                    } else {
                        Text(
                            text = "${badge.current}/${badge.target}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = badge.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (badge.unlocked) baseAccent else CivicSky.copy(alpha = 0.65f),
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}
