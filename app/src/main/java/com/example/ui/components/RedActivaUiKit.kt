package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import com.example.data.DEFAULT_PLUS_ARS
import com.example.data.EffectivePlanStatus
import com.example.data.PlanTier
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicIndigoGlow
import com.example.ui.theme.CivicSky
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald

data class FeatureGuideEntry(
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val description: String
)

/**
 * Atmospheric backdrop with subtle radial civic glow so screens feel layered rather than flat.
 */
@Composable
fun RedActivaAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.25f
    val skyGlow = CivicSky.copy(alpha = if (isDark) 0.13f else 0.11f)
    val emeraldGlow = SafeEmerald.copy(alpha = if (isDark) 0.10f else 0.08f)
    val warmGlow = CautionAmber.copy(alpha = if (isDark) 0.06f else 0.06f)
    val indigoGlow = CivicIndigoGlow.copy(alpha = if (isDark) 0.07f else 0.04f)
    val verticalTintTop = if (isDark) Color(0xFF101D35) else Color(0xFFFAF8F2)
    val verticalTintBottom = if (isDark) Color(0xFF070D18) else Color(0xFFF1EEE6)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(verticalTintTop, bg, verticalTintBottom)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(skyGlow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.06f),
                        radius = size.maxDimension * 0.56f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(emeraldGlow, Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.36f),
                        radius = size.maxDimension * 0.48f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(indigoGlow, Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.82f),
                        radius = size.maxDimension * 0.46f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(warmGlow, Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.90f),
                        radius = size.maxDimension * 0.40f
                    )
                )
            },
        content = content
    )
}

/**
 * Glassmorphic-inspired Civic Shield card with consistent border and elevation.
 */
@Composable
fun ShieldSectionCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    val borderColor = accentBorder ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        content()
    }
}

/**
 * Interactive "Cómo funciona cada función" guide card designed for adult legibility.
 */
@Composable
fun FeatureGuideCard(
    title: String,
    subtitle: String,
    entries: List<FeatureGuideEntry>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    ShieldSectionCard(
        accentBorder = accent.copy(alpha = 0.45f),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("${testTagPrefix}_guide_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("${testTagPrefix}_guide_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.HelpOutline,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (expanded) "Ocultar" else "Ver guía",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Ocultar guía" else "Expandir guía",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.height(2.dp))
                    entries.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = item.accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpPillButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    label: String = "Ayuda",
    compact: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .defaultMinSize(minHeight = if (compact) 36.dp else 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.HelpOutline,
                contentDescription = "Ver guía de ayuda",
                tint = accent,
                modifier = Modifier.size(if (compact) 15.dp else 17.dp)
            )
            Spacer(modifier = Modifier.width(if (compact) 4.dp else 5.dp))
            Text(
                text = label,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                },
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureGuideBottomSheet(
    title: String,
    subtitle: String,
    entries: List<FeatureGuideEntry>,
    onDismiss: () -> Unit,
    testTagPrefix: String,
    extraAction: (@Composable () -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp)
                .testTag("${testTagPrefix}_guide_card"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar guía")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                entries.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = item.accent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (extraAction != null) {
                extraAction()
            }
            Button(
                onClick = onDismiss,
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Entendido", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private data class CountdownCopy(
    val title: String,
    val subtitle: String,
    val pillText: String,
    val accent: Color,
    val icon: ImageVector
)

private fun buildPlanCountdownCopy(
    plan: EffectivePlanStatus,
    plusMonthlyArs: Long
): CountdownCopy? {
    val formattedPrice = "%,d".format(java.util.Locale("es", "AR"), plusMonthlyArs)
    return when {
        plan.effectiveTier == PlanTier.TRIAL && plan.isPlusOrTrial -> {
            val title = when {
                plan.remainingDays <= 1 -> "Mañana vence tu prueba · Ver Plan Familia Plus"
                plan.remainingDays == 2 -> "Te quedan 2 días de prueba gratis"
                else -> "Te quedan ${plan.remainingDays} días de prueba gratis"
            }
            val pill = if (plan.remainingDays <= 1) "Prueba: vence mañana" else "Prueba: ${plan.remainingDays}d"
            CountdownCopy(
                title = title,
                subtitle = "$$formattedPrice/mes cubre a toda tu familia (GPS en vivo, zonas y batería crítica).",
                pillText = pill,
                accent = if (plan.remainingDays <= 2) CautionAmber else SafeEmerald,
                icon = Icons.Filled.Schedule
            )
        }
        plan.effectiveTier == PlanTier.PLUS && plan.isPlusOrTrial && plan.expiresAtMs > 0L -> {
            val title = when {
                plan.remainingDays <= 1 -> "Mañana vence tu Plan Familia Plus"
                plan.remainingDays <= 3 -> "Te quedan ${plan.remainingDays} días de Plan Familia Plus"
                else -> "Plan Familia Plus activo · ${plan.remainingDays} días"
            }
            CountdownCopy(
                title = title,
                subtitle = "Toda tu red familiar está protegida sin límites.",
                pillText = "Plus: ${plan.remainingDays}d",
                accent = if (plan.remainingDays <= 3) CautionAmber else SafeEmerald,
                icon = Icons.Filled.Star
            )
        }
        plan.isExpired -> {
            CountdownCopy(
                title = "Tu prueba terminó · Recuperar Plan Familia Plus ($$formattedPrice/mes)",
                subtitle = "Seguís con Plan Vecino gratis y tus vínculos intactos.",
                pillText = "Prueba vencida · Ver Plus",
                accent = PanicCrimson,
                icon = Icons.Filled.Schedule
            )
        }
        else -> null
    }
}

/**
 * Tarjeta respetuosa y clara de cuenta regresiva de Prueba / Plan Familia Plus para Mi Red / Perfil.
 */
@Composable
fun PlanCountdownBanner(
    plan: EffectivePlanStatus,
    plusMonthlyArs: Long = DEFAULT_PLUS_ARS,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = buildPlanCountdownCopy(plan, plusMonthlyArs) ?: return
    Surface(
        color = copy.accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, copy.accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("plan_countdown_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = copy.accent.copy(alpha = 0.20f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = copy.icon,
                        contentDescription = null,
                        tint = copy.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = copy.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = copy.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Ver Plan Familia Plus",
                tint = copy.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Pastilla discreta de cuenta regresiva de Prueba / Plan Familia Plus para la pantalla Familia.
 */
@Composable
fun PlanCountdownPill(
    plan: EffectivePlanStatus,
    plusMonthlyArs: Long = DEFAULT_PLUS_ARS,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = buildPlanCountdownCopy(plan, plusMonthlyArs) ?: return
    Surface(
        color = copy.accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, copy.accent.copy(alpha = 0.50f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("family_plan_countdown_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = copy.icon,
                contentDescription = null,
                tint = copy.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = copy.pillText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = copy.accent,
                maxLines = 1,
                softWrap = false
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Ver detalles del plan",
                tint = copy.accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
