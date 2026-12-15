package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

/**
 * Banner compacto de Start.io (56dp de alto x >=320dp de ancho para que BannerStandard.isEnoughSize()
 * apruebe en pantallas desde 360dp con márgenes). Espera a que el SDK termine de inicializar su App ID
 * antes de crear el Banner y recrea la vista en reintentos para evitar el bloqueo callbackSent.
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
    var retryCount by remember(cleanAppId, adTag, testAdsEnabled) { mutableIntStateOf(0) }
    var retryAttempt by remember(cleanAppId, adTag, testAdsEnabled) { mutableIntStateOf(0) }

    LaunchedEffect(cleanAppId, adLoaded, retryCount, testAdsEnabled) {
        if (!adLoaded && retryCount in 1..4) {
            val backoffMs = when (retryCount) {
                1 -> 4_000L
                2 -> 10_000L
                else -> 20_000L
            }
            delay(backoffMs)
            if (!adLoaded) {
                retryAttempt += 1
            }
        }
    }

    DisposableEffect(lifecycleOwner, cleanAppId, adTag) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !adLoaded) {
                MonetizationManager.initWithAppId(context, cleanAppId)
                retryAttempt += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Surface(
        color = if (adLoaded) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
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
            if (!adLoaded) {
                Text(
                    text = if (testAdsEnabled) {
                        "Cargando banner de prueba Start.io..."
                    } else {
                        "Espacio patrocinado · RedActiva gratuita"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sdkReadyAppId == cleanAppId) {
                key(cleanAppId, adTag, retryAttempt, testAdsEnabled) {
                    AndroidView(
                        modifier = Modifier
                            .requiredWidthIn(min = 320.dp)
                            .fillMaxWidth()
                            .height(56.dp),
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
                                    }

                                    override fun onFailedToReceiveAd(view: View?) {
                                        adLoaded = false
                                        val err = (view as? Banner)?.errorMessage?.takeIf { it.isNotBlank() }
                                            ?: "sin inventario / verificación pendiente"
                                        MonetizationManager.reportBannerStatus("Sin anuncio ($adTag): $err")
                                        if (retryCount < 4) {
                                            retryCount += 1
                                        }
                                    }

                                    override fun onImpression(view: View) = Unit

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
 * Espacio comercial de Municipio:
 * 1) Banner patrocinado (Start.io).
 * 2) Comercios Amigos de la red + formulario de alta por Mercado Pago.
 */
@Composable
fun StrategicSponsorBanner(
    municipality: String,
    startIoAppId: String,
    activeSponsors: List<NeighborhoodSponsor>,
    onOpenSponsorFlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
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
                                text = "Promocioná tu negocio en toda la red de RedActiva.",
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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeSponsors.forEach { sponsor ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        SafeEmerald.copy(alpha = 0.28f),
                                        RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sponsor.businessName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = SafeEmerald.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = sponsor.categoryLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SafeEmerald,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (sponsor.description.isNotBlank()) {
                                        Text(
                                            text = sponsor.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (sponsor.municipality.isNotBlank()) {
                                        Text(
                                            text = "Zona referencia: ${sponsor.municipality}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CivicSky
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { EmergencyActions.dialPhoneNumber(context, sponsor.phone) },
                                            modifier = Modifier.weight(1f).height(44.dp)
                                        ) {
                                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Llamar", maxLines = 1, softWrap = false)
                                        }
                                        Button(
                                            onClick = {
                                                EmergencyActions.openWhatsAppChat(
                                                    context,
                                                    sponsor.phone,
                                                    "Hola ${sponsor.businessName}, te vi en RedActiva!"
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CivicSky,
                                                contentColor = NightCanvas
                                            ),
                                            modifier = Modifier.weight(1f).height(44.dp)
                                        ) {
                                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("WhatsApp", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
