package com.example.ui.components

import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.NeighborhoodSponsor
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.MonetizationManager
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import kotlinx.coroutines.delay

private const val BANNER_RETRY_COOLDOWN_MS = 45_000L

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
 * Banner compacto de Start.io pensado exclusivamente para pantallas tranquilas de
 * lectura/consulta. Si no hay conexión, falla la carga o el dispositivo no soporta
 * anuncios (ej. Fire OS sin GMS), colapsa a 0.dp sin mostrar errores ni placeholders.
 */
@Composable
fun StartIoCompactBottomBanner(
    appId: String,
    adTag: String = "bottom_bar",
    modifier: Modifier = Modifier
) {
    val cleanAppId = remember(appId) { MonetizationManager.sanitizeAppId(appId) }
    val sdkReadyAppId by MonetizationManager.sdkReadyAppId.collectAsState()
    if (cleanAppId.isEmpty() || sdkReadyAppId != cleanAppId) {
        LaunchedEffect(cleanAppId, sdkReadyAppId, adTag) {
            Log.i(
                "StartIoBanner",
                "Banner omitido ($adTag): cleanAppId='$cleanAppId', sdkReadyAppId='$sdkReadyAppId'"
            )
        }
        return
    }

    var isLoaded by remember(cleanAppId) { mutableStateOf(false) }
    var isFailed by remember(cleanAppId) { mutableStateOf(false) }
    var lastFailedAtMs by remember(cleanAppId) { mutableStateOf(0L) }
    var retryAttempt by remember(cleanAppId) { mutableStateOf(0) }
    val currentAdTag by rememberUpdatedState(adTag)

    LaunchedEffect(adTag) {
        if (isFailed) {
            Log.i("StartIoBanner", "Cambio de pestaña a '$adTag': reseteando fallo previo para reintentar")
            isLoaded = false
            isFailed = false
            lastFailedAtMs = 0L
            retryAttempt++
        }
    }

    LaunchedEffect(isFailed, lastFailedAtMs) {
        if (isFailed) {
            val elapsed = (System.currentTimeMillis() - lastFailedAtMs).coerceAtLeast(0L)
            val remainingMs = (BANNER_RETRY_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
            Log.i(
                "StartIoBanner",
                "Banner colapsado a 0.dp ($currentAdTag). Reintento en ${remainingMs / 1000}s o al cambiar de pestaña"
            )
            delay(remainingMs)
            if (isFailed) {
                Log.i("StartIoBanner", "Cooldown de 45s cumplido ($currentAdTag): reintentando carga")
                isLoaded = false
                isFailed = false
                lastFailedAtMs = 0L
                retryAttempt++
            }
        }
    }

    if (isFailed) return

    val containerModifier = if (isLoaded) {
        modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("startio_compact_banner")
    } else {
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .alpha(0f)
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        key(cleanAppId, retryAttempt) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                factory = { ctx ->
                    val wrapper = FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                    runCatching {
                        val banner = Banner(ctx, object : BannerListener {
                            override fun onReceiveAd(view: View?) {
                                isFailed = false
                                isLoaded = true
                                lastFailedAtMs = 0L
                                view?.visibility = View.VISIBLE
                                MonetizationManager.reportBannerStatus("Banner activo ($currentAdTag)")
                                Log.i("StartIoBanner", "onReceiveAd OK ($currentAdTag): banner visible")
                            }

                            override fun onFailedToReceiveAd(view: View?) {
                                isLoaded = false
                                isFailed = true
                                lastFailedAtMs = System.currentTimeMillis()
                                view?.visibility = View.GONE
                                MonetizationManager.reportBannerStatus("Sin anuncio disponible ($currentAdTag)")
                                Log.e(
                                    "StartIoBanner",
                                    "onFailedToReceiveAd ($currentAdTag): colapsa a 0.dp (sin fill, red o restricciones)"
                                )
                            }

                            override fun onImpression(view: View?) {
                                Log.i("StartIoBanner", "onImpression ($currentAdTag)")
                            }

                            override fun onClick(view: View?) {
                                Log.i("StartIoBanner", "onClick ($currentAdTag)")
                            }
                        })
                        val bannerHeightPx = (50f * ctx.resources.displayMetrics.density).toInt().coerceAtLeast(1)
                        val lp = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            bannerHeightPx,
                            Gravity.CENTER
                        )
                        wrapper.addView(banner, lp)
                        banner.post {
                            runCatching {
                                if (banner.isAttachedToWindow) {
                                    Log.i(
                                        "StartIoBanner",
                                        "banner.post -> solicitando Banner 320x50 ($currentAdTag, appId='$cleanAppId', intento=$retryAttempt)"
                                    )
                                    banner.loadAd(320, 50)
                                } else {
                                    Log.i(
                                        "StartIoBanner",
                                        "banner.post omitido: vista ya no adjunta ($currentAdTag)"
                                    )
                                }
                            }.onFailure { err ->
                                isLoaded = false
                                isFailed = true
                                lastFailedAtMs = System.currentTimeMillis()
                                MonetizationManager.reportBannerStatus("No disponible en este dispositivo ($currentAdTag)")
                                Log.e(
                                    "StartIoBanner",
                                    "Excepción en banner.loadAd ($currentAdTag): ${err.message}",
                                    err
                                )
                            }
                        }
                    }.onFailure { err ->
                        isLoaded = false
                        isFailed = true
                        lastFailedAtMs = System.currentTimeMillis()
                        MonetizationManager.reportBannerStatus("No disponible en este dispositivo ($currentAdTag)")
                        Log.e(
                            "StartIoBanner",
                            "Excepción al crear Banner ($currentAdTag): ${err.message}",
                            err
                        )
                    }
                    wrapper
                },
                onRelease = { wrapper ->
                    Log.i("StartIoBanner", "onRelease ($currentAdTag): liberando banner")
                    runCatching {
                        for (i in 0 until wrapper.childCount) {
                            val child = wrapper.getChildAt(i)
                            if (child is Banner) {
                                child.hideBanner()
                            }
                        }
                        wrapper.removeAllViews()
                    }
                }
            )
        }
    }
}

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
