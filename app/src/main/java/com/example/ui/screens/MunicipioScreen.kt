package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.ActiveZoneInfo
import com.example.data.AppMonetizationConfig
import com.example.data.BuenosAiresCatalog
import com.example.data.DEFAULT_MP_ALIAS
import com.example.data.DEFAULT_SPONSOR_ARS
import com.example.data.EmergencyContactItem
import com.example.data.MunicipalBulletinCategory
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalWeatherInfo
import com.example.data.NeighborhoodSponsor
import com.example.data.UserProfile
import com.example.ui.components.StrategicSponsorBanner
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.MunicipalBulletinFetcher

@Composable
fun MunicipioScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    weather: MunicipalWeatherInfo?,
    bulletins: List<MunicipalBulletinItem>,
    isLoadingBulletins: Boolean,
    startIoAppId: String,
    activeGlobalSponsors: List<NeighborhoodSponsor>,
    monetizationConfig: AppMonetizationConfig?,
    isBusy: Boolean,
    onRefreshBulletins: () -> Unit,
    onSubmitSponsor: (
        businessName: String,
        categoryLabel: String,
        description: String,
        phone: String,
        mpOperationId: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onSendWeatherAlertToFamily: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<MunicipalBulletinCategory?>(null) }
    var showSponsorDialog by remember { mutableStateOf(false) }
    var emergencyPhonesExpanded by remember { mutableStateOf(false) }
    var dismissedWeatherBanner by remember(weather?.conditionLabel) { mutableStateOf(false) }

    val mpAlias = monetizationConfig?.mpAlias?.takeIf { it.isNotBlank() } ?: DEFAULT_MP_ALIAS
    val sponsorMonthlyArs = monetizationConfig?.sponsorMonthlyArs?.takeIf { it > 0L } ?: DEFAULT_SPONSOR_ARS

    val contacts = remember(activeZone.municipality) {
        BuenosAiresCatalog.directoryForMunicipality(activeZone.municipality)
    }

    val filteredBulletins = remember(bulletins, selectedCategory) {
        if (selectedCategory == null) bulletins else bulletins.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = CivicSky, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Municipio · ${activeZone.municipality}",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = if (activeZone.awayFromHome) {
                                "Actualizado según tu GPS actual en ${activeZone.barrioName}"
                            } else {
                                "Boletín oficial, clima, tránsito y teléfonos de emergencia"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshBulletins,
                    enabled = !isLoadingBulletins,
                    modifier = Modifier.testTag("refresh_municipio_bulletins_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Actualizar avisos del municipio", tint = CivicSky)
                }
            }
        }

        // Aviso liviano de tormenta o lluvia fuerte (descartable con botón rápido para avisar a la familia)
        if (weather?.isSevereAlert == true && !dismissedWeatherBanner) {
            item {
                Surface(
                    color = CautionAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("municipio_severe_weather_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Thunderstorm,
                                    contentDescription = null,
                                    tint = CautionAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Alerta de tormenta/viento · ${weather.conditionLabel}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { dismissedWeatherBanner = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cerrar aviso de clima",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Button(
                            onClick = onSendWeatherAlertToFamily,
                            colors = ButtonDefaults.buttonColors(containerColor = CautionAmber, contentColor = NightCanvas),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("municipio_weather_alert_family_btn")
                        ) {
                            Text("Ojo la lluvia, ¿estás bajo techo?", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Clima en tiempo real de la zona activa (Open-Meteo + enlace oficial SMN)
        item {
            LiveMunicipalWeatherCard(
                weather = weather,
                zoneLabel = if (activeZone.barrioName.equals(activeZone.municipality, ignoreCase = true)) {
                    activeZone.municipality
                } else {
                    "${activeZone.barrioName}, ${activeZone.municipality}"
                },
                isLoading = isLoadingBulletins,
                onOpenSmn = {
                    MunicipalBulletinFetcher.openBulletinLink(
                        context,
                        weather?.sourceUrl ?: "https://www.smn.gob.ar/alertas"
                    )
                }
            )
        }

        // Convivencia simultánea: Start.io + Comercios Amigos globales (sin segmentación por zona)
        item {
            StrategicSponsorBanner(
                municipality = activeZone.municipality,
                startIoAppId = startIoAppId,
                activeSponsors = activeGlobalSponsors,
                onOpenSponsorFlow = { showSponsorDialog = true }
            )
        }

        // Categorías de avisos oficiales
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todos") }
                    )
                }
                items(MunicipalBulletinCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        item {
            Text(
                text = "Avisos oficiales, tormentas, tránsito y obras",
                style = MaterialTheme.typography.titleMedium,
                color = CivicSky
            )
        }

        if (isLoadingBulletins && bulletins.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filteredBulletins, key = { it.id }) { item ->
                val catColor = when (item.category) {
                    MunicipalBulletinCategory.WEATHER -> CautionAmber
                    MunicipalBulletinCategory.TRAFFIC -> PanicCrimson
                    MunicipalBulletinCategory.MUNICIPAL -> CivicSky
                }
                val catIcon = when (item.category) {
                    MunicipalBulletinCategory.WEATHER -> Icons.Filled.Thunderstorm
                    MunicipalBulletinCategory.TRAFFIC -> Icons.Filled.Traffic
                    MunicipalBulletinCategory.MUNICIPAL -> Icons.Filled.AccountBalance
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .clickable { MunicipalBulletinFetcher.openBulletinLink(context, item.url) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(catIcon, contentDescription = null, tint = catColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(item.category.label, style = MaterialTheme.typography.labelMedium, color = catColor)
                            }
                            Text(
                                text = item.publishedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Abrir fuente", style = MaterialTheme.typography.labelSmall, color = CivicSky)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = CivicSky, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Dirección lista para dictar + Teléfonos desplegables del municipio activo
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CivicSky.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .testTag("municipio_emergency_phones_collapsible")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clickable { emergencyPhonesExpanded = !emergencyPhonesExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                color = PanicCrimson.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = null,
                                        tint = PanicCrimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Teléfonos de Emergencia · ${activeZone.municipality}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (emergencyPhonesExpanded) {
                                        "Tocá para ocultar la lista (${contacts.size} números)"
                                    } else {
                                        "911 · 100 · 107 · Comisaría y más (${contacts.size}) · Tocá para desplegar"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CivicSky
                                )
                            }
                        }
                        Icon(
                            imageVector = if (emergencyPhonesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (emergencyPhonesExpanded) "Ocultar teléfonos" else "Ver teléfonos",
                            tint = CivicSky
                        )
                    }

                    AnimatedVisibility(visible = emergencyPhonesExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "TU UBICACIÓN PARA DICTAR AL OPERADOR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CivicSky
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (activeZone.awayFromHome) {
                                            "${activeZone.barrioName} (${activeZone.municipality}) · GPS actual: ${String.format("%.4f", activeZone.centerLat)}, ${String.format("%.4f", activeZone.centerLng)}"
                                        } else {
                                            "${profile.address} · Barrio ${profile.barrioName} (${profile.municipality})"
                                        },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            }
                            contacts.forEach { contact ->
                                MunicipalityEmergencyContactCard(
                                    contact = contact,
                                    onCall = { EmergencyActions.dialPhoneNumber(context, contact.phone) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSponsorDialog) {
        SponsorMercadoPagoDialog(
            defaultPhone = profile.phone,
            mpAlias = mpAlias,
            sponsorMonthlyArs = sponsorMonthlyArs,
            isBusy = isBusy,
            onOpenMercadoPago = {
                EmergencyActions.openMercadoPagoTransfer(context, mpAlias)
                onNotifyMessage("Alias '$mpAlias' copiado. Realizá la transferencia en Mercado Pago y cargá el N° de operación.")
            },
            onDismiss = { showSponsorDialog = false },
            onSubmit = { businessName, categoryLabel, description, phone, opId ->
                onSubmitSponsor(businessName, categoryLabel, description, phone, opId) {
                    showSponsorDialog = false
                }
            }
        )
    }
}

@Composable
private fun SponsorMercadoPagoDialog(
    defaultPhone: String,
    mpAlias: String,
    sponsorMonthlyArs: Long,
    isBusy: Boolean,
    onOpenMercadoPago: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (businessName: String, categoryLabel: String, description: String, phone: String, mpOperationId: String) -> Unit
) {
    var businessName by remember { mutableStateOf("") }
    var categoryLabel by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var mpOperationId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Storefront, contentDescription = null, tint = SafeEmerald) },
        title = { Text("Auspiciar comercio amigo") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Promocioná tu negocio en toda la red de RedActiva para que vecinos de cualquier municipio te contacten directo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { if (it.length <= 60) businessName = it },
                    label = { Text("Nombre del comercio *") },
                    placeholder = { Text("Ej. Farmacia San Martín") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sponsor_business_name_input")
                )
                OutlinedTextField(
                    value = categoryLabel,
                    onValueChange = { if (it.length <= 50) categoryLabel = it },
                    label = { Text("Rubro *") },
                    placeholder = { Text("Ej. Farmacia 24hs / Ferretería") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 140) description = it },
                    label = { Text("Promo o detalle breve (opcional)") },
                    placeholder = { Text("Ej. 10% dto. a vecinos de RedActiva") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 25) phone = it },
                    label = { Text("Teléfono / WhatsApp *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Pago por Mercado Pago · $$sponsorMonthlyArs ARS/mes",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SafeEmerald
                        )
                        Text(
                            text = "Alias: $mpAlias (se copia automáticamente al abrir Mercado Pago)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSky
                        )
                        Button(
                            onClick = onOpenMercadoPago,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CivicSky,
                                contentColor = NightCanvas
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("sponsor_open_mp_button")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mercado Pago (alias $mpAlias)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = mpOperationId,
                            onValueChange = { if (it.length <= 60) mpOperationId = it },
                            label = { Text("N° de operación de Mercado Pago *") },
                            placeholder = { Text("Pegá el número del comprobante") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sponsor_mp_operation_input")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(businessName, categoryLabel, description, phone, mpOperationId) },
                enabled = !isBusy &&
                    businessName.trim().length >= 2 &&
                    categoryLabel.trim().length >= 2 &&
                    phone.trim().length >= 6 &&
                    mpOperationId.trim().length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = NightCanvas),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Publicar comercio", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun LiveMunicipalWeatherCard(
    weather: MunicipalWeatherInfo?,
    zoneLabel: String,
    isLoading: Boolean,
    onOpenSmn: () -> Unit
) {
    val accentColor = when {
        weather?.isStormOrHeavyRain == true -> CautionAmber
        else -> CivicSky
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .clickable { onOpenSmn() }
            .testTag("municipio_live_weather_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (weather?.isStormOrHeavyRain == true) Icons.Filled.Thunderstorm else Icons.Filled.WbSunny,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Clima en ${weather?.locationName ?: zoneLabel}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (weather != null) {
                                "${weather.conditionLabel} · Act. ${weather.updatedAtLabel}"
                            } else if (isLoading) {
                                "Consultando pronóstico actual..."
                            } else {
                                "Tocá para ver alertas del Servicio Meteorológico Nacional"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = accentColor
                        )
                    }
                }
                if (weather != null) {
                    Text(
                        text = "${weather.temperatureC}°C",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
            }

            if (weather != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = CivicSky, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Lluvia ${weather.rainChancePct}% · Hum. ${weather.humidityPct}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Air, contentDescription = null, tint = CivicSky, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Viento ${weather.windKmh} km/h",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sensación ${weather.feelsLikeC}° · Mín ${weather.minTempC}° / Máx ${weather.maxTempC}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ver SMN", style = MaterialTheme.typography.labelSmall, color = CivicSky)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = CivicSky, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MunicipalityEmergencyContactCard(
    contact: EmergencyContactItem,
    onCall: () -> Unit
) {
    val badgeColor = when (contact.category) {
        "Urgente" -> PanicCrimson
        "Comisaría" -> CivicSky
        "Bomberos" -> CautionAmber
        "Hospital" -> SafeEmerald
        else -> CivicSky
    }
    val icon = when (contact.category) {
        "Hospital" -> Icons.Filled.LocalHospital
        "Comisaría" -> Icons.Filled.LocalPolice
        else -> Icons.Filled.Shield
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = badgeColor)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(contact.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = contact.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = contact.phone,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onCall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Llamar a ${contact.title}", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Llamar", maxLines = 1, softWrap = false)
            }
        }
    }
}
