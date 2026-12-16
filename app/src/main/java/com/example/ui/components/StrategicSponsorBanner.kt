package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NeighborhoodSponsor
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.MonetizationManager
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import com.startapp.sdk.adsbase.model.AdPreferences
import kotlinx.coroutines.delay

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun enforceUtf8WebView(view: View?) {
    when (view) {
        is WebView -> runCatching {
            view.settings.defaultTextEncodingName = "utf-8"
        }
        is ViewGroup -> {
            for (i in 0 until view.childCount) {
                enforceUtf8WebView(view.getChildAt(i))
            }
        }
    }
}

private fun findFirstWebView(view: View?): WebView? = when (view) {
    is WebView -> view
    is ViewGroup -> {
        var found: WebView? = null
        for (i in 0 until view.childCount) {
            found = findFirstWebView(view.getChildAt(i))
            if (found != null) break
        }
        found
    }
    else -> null
}

private fun inspectBannerContentHealth(
    bannerView: View?,
    onResult: (healthy: Boolean) -> Unit
) {
    val webView = (bannerView as? Banner)?.webView ?: findFirstWebView(bannerView)
    if (webView == null) {
        onResult(true)
        return
    }
    runCatching {
        webView.evaluateJavascript(
            """
            (function() {
              try {
                var txt = (document.body && document.body.innerText) ? document.body.innerText : '';
                var media = document.querySelectorAll('img,svg,canvas,video,iframe').length;
                var hasReplacement = txt.indexOf('\uFFFD') !== -1;
                if (hasReplacement && media === 0) return 'CORRUPT';
                return 'OK';
              } catch (e) {
                return 'OK';
              }
            })();
            """.trimIndent()
        ) { raw ->
            val cleaned = raw?.trim('"', ' ') ?: "OK"
            onResult(cleaned != "CORRUPT")
        }
    }.onFailure {
        onResult(true)
    }
}

/**
 * Banner compacto de Start.io (56dp de alto x >=320dp de ancho para que BannerStandard.isEnoughSize()
 * apruebe en pantallas desde 360dp con márgenes). Verifica que el HTML recibido no sea un placeholder
 * corrupto (♦ / \uFFFD) antes de mostrarlo para que el usuario nunca vea símbolos rotos.
 */
@Composable
fun StartIoCompactBottomBanner(
    appId: String,
    adTag: String = "bottom_bar",
    modifier: Modifier = Modifier
) {
    val cleanAppId = MonetizationManager.sanitizeAppId(appId)
    if (cleanAppId.isEmpty()) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val bannerHeightPx = remember(density) { with(density) { 56.dp.roundToPx() } }
    val minBannerWidthPx = remember(density) { with(density) { 320.dp.roundToPx() } }

    val sdkReadyAppId by MonetizationManager.sdkReadyAppId.collectAsStateWithLifecycle()
    val testAdsEnabled by MonetizationManager.testAdsEnabled.collectAsStateWithLifecycle()

    LaunchedEffect(cleanAppId) {
        MonetizationManager.initWithAppId(context, cleanAppId)
    }

    var adLoaded by remember(cleanAppId, adTag, testAdsEnabled) { mutableStateOf(false) }
    var adHealthy by remember(cleanAppId, adTag, testAdsEnabled) { mutableStateOf(false) }
    var retryCount by remember(cleanAppId, adTag, testAdsEnabled) { mutableIntStateOf(0) }
    var retryAttempt by remember(cleanAppId, adTag, testAdsEnabled) { mutableIntStateOf(0) }

    LaunchedEffect(cleanAppId, adLoaded, adHealthy, retryCount, testAdsEnabled) {
        if ((!adLoaded || !adHealthy) && retryCount in 1..4) {
            val backoffMs = when (retryCount) {
                1 -> 5_000L
                2 -> 12_000L
                else -> 25_000L
            }
            delay(backoffMs)
            if (!adLoaded || !adHealthy) {
                retryAttempt += 1
            }
        }
    }

    DisposableEffect(lifecycleOwner, cleanAppId, adTag) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && (!adLoaded || !adHealthy)) {
                MonetizationManager.initWithAppId(context, cleanAppId)
                retryAttempt += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val showRealBannerSurface = adLoaded && adHealthy

    Surface(
        color = if (showRealBannerSurface) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("startio_compact_bottom_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!showRealBannerSurface) {
                Text(
                    text = if (testAdsEnabled) {
                        "Cargando banner de prueba Start.io..."
                    } else {
                        "Espacio patrocinado · RedActiva gratuita"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
            if (sdkReadyAppId == cleanAppId) {
                key(cleanAppId, adTag, retryAttempt, testAdsEnabled) {
                    AndroidView(
                        modifier = Modifier
                            .requiredWidthIn(min = 320.dp)
                            .fillMaxWidth()
                            .height(56.dp)
                            .alpha(if (showRealBannerSurface) 1f else 0f),
                        factory = { ctx ->
                            val hostContext = ctx.findActivity() ?: ctx
                            MonetizationManager.initWithAppId(hostContext, cleanAppId)
                            val container = FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    bannerHeightPx
                                )
                            }
                            val prefs = AdPreferences()
                                .setAdTag(adTag)
                                .setTestMode(testAdsEnabled)
                            val banner = Banner(
                                hostContext,
                                prefs,
                                object : BannerListener {
                                    override fun onReceiveAd(view: View) {
                                        adLoaded = true
                                        enforceUtf8WebView(view)
                                        MonetizationManager.reportBannerStatus("Anuncio cargado OK ($adTag)")
                                        view.postDelayed({
                                            inspectBannerContentHealth(view) { healthy ->
                                                if (!healthy) {
                                                    adHealthy = false
                                                    MonetizationManager.reportBannerStatus(
                                                        "Placeholder de Start.io ocultado ($adTag) — revisá URL pública / validación en portal"
                                                    )
                                                    if (retryCount < 4) {
                                                        retryCount += 1
                                                    }
                                                } else {
                                                    adHealthy = true
                                                    view.postDelayed({
                                                        inspectBannerContentHealth(view) { stillHealthy ->
                                                            if (!stillHealthy) {
                                                                adHealthy = false
                                                                MonetizationManager.reportBannerStatus(
                                                                    "Placeholder de Start.io ocultado ($adTag) — revisá URL pública / validación en portal"
                                                                )
                                                            }
                                                        }
                                                    }, 750L)
                                                }
                                            }
                                        }, 450L)
                                    }

                                    override fun onFailedToReceiveAd(view: View?) {
                                        adLoaded = false
                                        adHealthy = false
                                        val err = (view as? Banner)?.errorMessage?.takeIf { it.isNotBlank() }
                                            ?: "sin inventario / verificación pendiente"
                                        MonetizationManager.reportBannerStatus("Sin anuncio ($adTag): $err")
                                        if (retryCount < 4) {
                                            retryCount += 1
                                        }
                                    }

                                    override fun onImpression(view: View) {
                                        if (adHealthy) {
                                            MonetizationManager.reportBannerStatus("Anuncio visible e impreso OK ($adTag)")
                                        }
                                    }

                                    override fun onClick(view: View) = Unit
                                }
                            ).apply {
                                setAdTag(adTag)
                                enforceUtf8WebView(this)
                            }
                            val bannerLp = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                bannerHeightPx,
                                Gravity.CENTER
                            )
                            container.addView(banner, bannerLp)
                            container.post {
                                if (container.width in 1 until minBannerWidthPx) {
                                    banner.layoutParams = FrameLayout.LayoutParams(
                                        minBannerWidthPx,
                                        bannerHeightPx,
                                        Gravity.CENTER
                                    )
                                }
                                MonetizationManager.reportBannerStatus("Solicitando anuncio ($adTag)...")
                                runCatching {
                                    banner.showBanner()
                                    enforceUtf8WebView(banner)
                                    banner.loadAd(320, 50, adTag)
                                }
                            }
                            container
                        }
                    )
                }
            }
        }
    }
}

/**
 * Banner publicitario compacto de "Comercio Amigo" que rota al azar cada vez que el usuario
 * cambia de sección (Mapa, Familia, Chat, Municipio, Reportes).
 * Mantiene diseño llamativo y diferenciado sin ocupar espacio excesivo.
 */
@Composable
fun RotatingLocalSponsorBanner(
    sponsors: List<NeighborhoodSponsor>,
    sectionKey: String,
    modifier: Modifier = Modifier
) {
    if (sponsors.isEmpty()) return

    val context = LocalContext.current
    var previousSponsorId by remember { mutableStateOf<String?>(null) }
    var selectedSponsor by remember { mutableStateOf<NeighborhoodSponsor?>(null) }
    var detailSponsor by remember { mutableStateOf<NeighborhoodSponsor?>(null) }

    LaunchedEffect(sectionKey, sponsors) {
        val pool = if (sponsors.size > 1 && previousSponsorId != null) {
            sponsors.filter { it.id != previousSponsorId }.ifEmpty { sponsors }
        } else {
            sponsors
        }
        val picked = pool.randomOrNull()
        selectedSponsor = picked
        previousSponsorId = picked?.id
    }

    val sponsor = selectedSponsor ?: sponsors.firstOrNull() ?: return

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
                        .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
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
                        .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            EmergencyActions.openWhatsAppChat(
                                context,
                                sponsor.phone,
                                "Hola ${sponsor.businessName}, vi tu publicidad en RedActiva!"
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
                            "Hola ${active.businessName}, vi tu publicidad en RedActiva!"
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
 * Espacio comercial de Municipio:
 * 1) Banner patrocinado (Start.io).
 * 2) Tarjeta compacta "Comercios Amigos · Red Global" con botón de adhesión por Mercado Pago
 *    (los comercios adheridos ya no se apilan en lista acá sino que rotan al azar por toda la app).
 */
@Composable
fun StrategicSponsorBanner(
    municipality: String,
    startIoAppId: String,
    activeSponsors: List<NeighborhoodSponsor>,
    onOpenSponsorFlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (startIoAppId.isNotBlank()) {
            ShieldSectionCard(
                accentBorder = CivicSky.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("municipio_strategic_ad_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = CivicSky,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Anuncio · Mantiene RedActiva gratuita",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StartIoCompactBottomBanner(
                        appId = startIoAppId,
                        adTag = "municipio_banner"
                    )
                }
            }
        }

        ShieldSectionCard(
            accentBorder = SafeEmerald.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("municipio_local_sponsor_cta_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = SafeEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Comercios Amigos · Red Global",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Promocioná tu negocio en banners rotativos por toda la app.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = onOpenSponsorFlow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafeEmerald,
                            contentColor = NightCanvas
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("municipio_sponsor_inquiry_button")
                    ) {
                        Text("Auspiciar", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }
                if (activeSponsors.isNotEmpty()) {
                    Text(
                        text = "${activeSponsors.size} comercio(s) activo(s) rotando al azar en las secciones.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CautionAmber
                    )
                }
            }
        }
    }
}
