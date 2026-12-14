package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.BuenosAiresCatalog
import com.example.data.EmergencyContactItem
import com.example.data.MunicipalBulletinCategory
import com.example.data.MunicipalBulletinItem
import com.example.data.MunicipalWeatherInfo
import com.example.data.UserProfile
import com.example.ui.components.StrategicSponsorBanner
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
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
    onRefreshBulletins: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<MunicipalBulletinCategory?>(null) }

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

        // Único espacio estratégico no intrusivo (lejos del pánico y de Familia/GPS)
        item {
            StrategicSponsorBanner(municipality = activeZone.municipality)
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

        // Dirección lista para dictar + Teléfonos dinámicos del municipio activo
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Teléfonos de Emergencia · ${activeZone.municipality}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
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
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        items(contacts, key = { "${it.title}_${it.phone}" }) { contact ->
            MunicipalityEmergencyContactCard(
                contact = contact,
                onCall = { EmergencyActions.dialPhoneNumber(context, contact.phone) }
            )
        }
    }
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
