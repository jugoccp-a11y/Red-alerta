package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald

data class EmergencyTutorialTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val videoId: String,
    val durationBadge: String,
    val sourceLabel: String,
    val icon: ImageVector,
    val accent: Color,
    val steps: List<String>
)

val EMERGENCY_TUTORIAL_TOPICS = listOf(
    EmergencyTutorialTopic(
        id = "fire",
        title = "Qué hacer ante un incendio",
        subtitle = "Humo, evacuación segura y corte rápido",
        videoId = "fDjb-o3lUFs",
        durationBadge = "Máx. 2 min · Español",
        sourceLabel = "Umivale Activa · Prevención",
        icon = Icons.Filled.LocalFireDepartment,
        accent = CautionAmber,
        steps = listOf(
            "1. Activá Pánico Fuego o llamá al 100 / 911 y evacuá de inmediato.",
            "2. Si hay humo, desplazate agachado o gateando cubriendo nariz y boca con tela húmeda.",
            "3. Tocá las puertas con el dorso de la mano antes de abrir y nunca uses ascensores."
        )
    ),
    EmergencyTutorialTopic(
        id = "medical_rcp",
        title = "Emergencia médica y RCP",
        subtitle = "Reanimación solo con las manos",
        videoId = "wbp_AdGkWPM",
        durationBadge = "Máx. 2 min · Español",
        sourceLabel = "Ministerio de Salud Argentina",
        icon = Icons.Filled.MedicalServices,
        accent = PanicCrimson,
        steps = listOf(
            "1. Verificá si responde y respira normal; activá Pánico Médica o llamá al 107 (SAME).",
            "2. Apoyá el talón de una mano en el centro del pecho y la otra encima con brazos rectos.",
            "3. Comprimí fuerte y rápido (100 a 120 por min) sin parar hasta que llegue ayuda."
        )
    ),
    EmergencyTutorialTopic(
        id = "heimlich",
        title = "Atragantamiento (Heimlich)",
        subtitle = "Desobstrucción rápida en adultos",
        videoId = "2ZpKC4ACsVs",
        durationBadge = "Máx. 2 min · Español",
        sourceLabel = "Capacitanet · Primeros Auxilios",
        icon = Icons.Filled.ReportProblem,
        accent = SafeEmerald,
        steps = listOf(
            "1. Si no puede toser, hablar ni respirar, parate detrás y rodeale la cintura.",
            "2. Cerrá un puño justo arriba del ombligo y sujetalo firme con la otra mano.",
            "3. Presioná fuerte hacia adentro y hacia arriba hasta liberar la vía aérea."
        )
    ),
    EmergencyTutorialTopic(
        id = "street_pas",
        title = "Incidente en la calle (PAS)",
        subtitle = "Proteger, Avisar y Socorrer ante robos o choques",
        videoId = "qR7V99Q5gKo",
        durationBadge = "Máx. 2 min · Español",
        sourceLabel = "Fundación Mapfre · Conducta PAS",
        icon = Icons.Filled.Security,
        accent = CivicSky,
        steps = listOf(
            "1. PROTEGER: resguardate del tránsito o de agresores antes de acercarte.",
            "2. AVISAR: llamá al 911 / 107 o enviá alerta indicando ubicación exacta.",
            "3. SOCORRER: acompañá al herido sin moverlo ni quitar cascos ante golpes fuertes."
        )
    )
)

@Composable
fun EmergencyTutorialsAccordionList(
    modifier: Modifier = Modifier
) {
    var expandedTopicId by remember { mutableStateOf<String?>(null) }
    var activePlayerTopicId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Guías prácticas con video corto incrustado (hasta 2 minutos en español). Tocá un tema para desplegarlo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        EMERGENCY_TUTORIAL_TOPICS.forEach { topic ->
            val isExpanded = expandedTopicId == topic.id
            val isPlayingInline = activePlayerTopicId == topic.id
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isExpanded) topic.accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emergency_tutorial_topic_${topic.id}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable {
                                if (isExpanded) {
                                    expandedTopicId = null
                                    if (activePlayerTopicId == topic.id) {
                                        activePlayerTopicId = null
                                    }
                                } else {
                                    expandedTopicId = topic.id
                                    if (activePlayerTopicId != topic.id) {
                                        activePlayerTopicId = null
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Surface(
                                color = topic.accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = topic.icon,
                                        contentDescription = null,
                                        tint = topic.accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = topic.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isExpanded) "Contraer guía" else "Desplegar guía",
                            tint = topic.accent
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            topic.steps.forEach { step ->
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            YouTubeMiniTutorialEmbed(
                                videoId = topic.videoId,
                                title = topic.title,
                                durationBadge = topic.durationBadge,
                                sourceLabel = topic.sourceLabel,
                                isPlayingInline = isPlayingInline,
                                onPlayInline = { activePlayerTopicId = topic.id }
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeMiniTutorialEmbed(
    videoId: String,
    title: String,
    durationBadge: String,
    sourceLabel: String,
    isPlayingInline: Boolean,
    onPlayInline: () -> Unit
) {
    val context = LocalContext.current
    val watchUrl = "https://www.youtube.com/watch?v=$videoId"
    val thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(NightCanvas)
                .border(1.dp, CivicSky.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        ) {
            if (isPlayingInline) {
                var webViewRef by remember { mutableStateOf<WebView?>(null) }
                DisposableEffect(videoId) {
                    onDispose {
                        runCatching {
                            webViewRef?.stopLoading()
                            webViewRef?.destroy()
                        }
                        webViewRef = null
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            webChromeClient = WebChromeClient()
                            webViewClient = WebViewClient()
                            val html = """
                                <!DOCTYPE html>
                                <html>
                                <head>
                                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                                  <style>
                                    html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                                    iframe { border: 0; width: 100%; height: 100%; }
                                  </style>
                                </head>
                                <body>
                                  <iframe
                                    src="https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&rel=0&playsinline=1&hl=es&end=120"
                                    title="$title"
                                    referrerpolicy="strict-origin-when-cross-origin"
                                    allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                                    allowfullscreen>
                                  </iframe>
                                </body>
                                </html>
                            """.trimIndent()
                            loadDataWithBaseURL(
                                "https://www.redactiva.app",
                                html,
                                "text/html",
                                "utf-8",
                                null
                            )
                            webViewRef = this
                        }
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onPlayInline)
                        .testTag("youtube_thumb_play_$videoId")
                ) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = "Reproducir tutorial: $title",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.58f)
                                    )
                                )
                            )
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = durationBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = PanicCrimson,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Reproducir video tutorial",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)))
                    }
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = CivicSky, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Abrir en YouTube", style = MaterialTheme.typography.labelSmall, color = CivicSky)
                Spacer(modifier = Modifier.width(3.dp))
                Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = CivicSky, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyTutorialsBottomSheet(
    onDismiss: () -> Unit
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
                .testTag("emergency_tutorials_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Guías rápidas de emergencia",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pasos concretos y video corto en español (máx. 2 min)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar guías")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                EmergencyTutorialsAccordionList()
            }
        }
    }
}
