package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CivicSky
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.MonetizationManager
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Único espacio de monetización no intrusivo de RedActiva.
 * Se muestra exclusivamente en la pestaña Municipio, lejos del Botón de Pánico y de Familia/GPS.
 */
@Composable
fun StrategicSponsorBanner(
    municipality: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val startIoConfigured = remember { MonetizationManager.isStartIoConfigured() }
    var bannerFailed by remember { mutableStateOf(false) }

    LaunchedEffect(startIoConfigured) {
        if (startIoConfigured) {
            MonetizationManager.initIfConfigured(context)
        }
    }

    if (startIoConfigured && !bannerFailed) {
        ShieldSectionCard(
            accentBorder = CivicSky.copy(alpha = 0.35f),
            modifier = modifier
                .fillMaxWidth()
                .testTag("municipio_strategic_ad_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = CivicSky,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Espacio patrocinado · Mantiene RedActiva gratuita",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        factory = { ctx ->
                            val hostContext = ctx.findActivity() ?: ctx
                            Banner(
                                hostContext,
                                object : BannerListener {
                                    override fun onReceiveAd(view: View) {
                                        bannerFailed = false
                                    }

                                    override fun onFailedToReceiveAd(view: View?) {
                                        bannerFailed = true
                                    }

                                    override fun onImpression(view: View) = Unit

                                    override fun onClick(view: View) = Unit
                                }
                            )
                        }
                    )
                }
            }
        }
    } else {
        ShieldSectionCard(
            accentBorder = SafeEmerald.copy(alpha = 0.4f),
            modifier = modifier
                .fillMaxWidth()
                .testTag("municipio_local_sponsor_cta_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = SafeEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Comercio amigo · ${municipality.ifBlank { "Tu zona" }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Espacio único no intrusivo que financia RedActiva sin cortar alertas ni Familia.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                OutlinedButton(
                    onClick = { EmergencyActions.openSponsorEmail(context, municipality) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("municipio_sponsor_inquiry_button")
                ) {
                    Text("Auspiciar", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
