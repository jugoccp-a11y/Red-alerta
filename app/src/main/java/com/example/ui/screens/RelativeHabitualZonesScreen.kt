package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveZoneInfo
import com.example.data.FamilyLink
import com.example.data.FamilyLiveLocation
import com.example.data.HabitualSafeZone
import com.example.data.RelativeHabitualZone
import com.example.data.TrafficLightStatus
import com.example.data.UserProfile
import com.example.ui.components.BarrioStreetMap
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.GpsFixResult
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelativeHabitualZonesScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    link: FamilyLink,
    relativeLocation: FamilyLiveLocation?,
    zonesForLink: List<RelativeHabitualZone>,
    ownHabitualZones: List<HabitualSafeZone> = emptyList(),
    liveGpsFix: GpsFixResult?,
    isBusy: Boolean,
    onSaveZone: (
        targetUid: String,
        targetName: String,
        name: String,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
        onSaved: () -> Unit
    ) -> Unit,
    onSaveOwnHabitualZone: (
        name: String,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double
    ) -> Unit = { _, _, _, _, _ -> },
    onToggleZone: (zoneId: String, enabled: Boolean) -> Unit,
    onDeleteZone: (zoneId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val relUid = link.relativeUid(profile.userId)
    val relName = resolvedRelativeName(link, profile.userId, profile.fullName)

    val startLat = relativeLocation?.takeIf { it.hasCoordinates }?.latitude
        ?: liveGpsFix?.latitude
        ?: activeZone.centerLat
    val startLng = relativeLocation?.takeIf { it.hasCoordinates }?.longitude
        ?: liveGpsFix?.longitude
        ?: activeZone.centerLng

    var monitorRelative by remember { mutableStateOf(true) }
    var selectedSavedZone by remember { mutableStateOf<HabitualSafeZone?>(null) }
    var nameInput by remember { mutableStateOf("Colegio") }
    var addressInput by remember {
        mutableStateOf(
            relativeLocation?.locationLabel?.takeIf { it.isNotBlank() }
                ?: "${activeZone.barrioName}, ${activeZone.municipality}"
        )
    }
    var anchorLat by remember { mutableDoubleStateOf(startLat) }
    var anchorLng by remember { mutableDoubleStateOf(startLng) }
    var pickedLat by remember { mutableDoubleStateOf(startLat) }
    var pickedLng by remember { mutableDoubleStateOf(startLng) }
    var radiusMeters by remember { mutableDoubleStateOf(180.0) }
    var centerTrigger by remember { mutableIntStateOf(0) }
    var isSearching by remember { mutableStateOf(false) }

    val zonesMonitoringRelative = remember(zonesForLink, relUid) {
        zonesForLink.filter { it.targetUid == relUid }
    }
    val zonesMonitoringMe = remember(zonesForLink, profile.userId) {
        zonesForLink.filter { it.targetUid == profile.userId }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Zonas habituales · ${link.relationLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CautionAmber
                        )
                        Text(
                            text = relName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar zonas habituales")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "zone_config_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Configurar aviso por lugar en 1 toque",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (monitorRelative) {
                                "Recibís notificación con sonido apenas $relName llegue o salga de este lugar."
                            } else {
                                "Tu familia recibe aviso con sonido cuando VOS llegás o salís de este lugar."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text("¿A quién cuidamos en este lugar?", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = monitorRelative,
                                onClick = { monitorRelative = true },
                                label = { Text("Cuidar a $relName") },
                                modifier = Modifier.testTag("zone_target_relative_chip")
                            )
                            FilterChip(
                                selected = !monitorRelative,
                                onClick = { monitorRelative = false },
                                label = { Text("Avisar cuando YO voy") },
                                modifier = Modifier.testTag("zone_target_self_chip")
                            )
                        }

                        if (ownHabitualZones.isNotEmpty() && monitorRelative) {
                            Text(
                                text = "Elegir de tus lugares ya guardados:",
                                style = MaterialTheme.typography.labelLarge,
                                color = CivicSky
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ownHabitualZones.forEach { saved ->
                                    FilterChip(
                                        selected = selectedSavedZone?.id == saved.id,
                                        onClick = {
                                            selectedSavedZone = saved
                                            nameInput = saved.name
                                            addressInput = saved.addressLabel.ifBlank { saved.name }
                                            anchorLat = saved.latitude
                                            anchorLng = saved.longitude
                                            pickedLat = saved.latitude
                                            pickedLng = saved.longitude
                                            radiusMeters = saved.radiusMeters
                                            centerTrigger += 1
                                        },
                                        label = {
                                            val rText = if (saved.radiusMeters >= 1000.0) "1 km" else "${saved.radiusMeters.toInt()} m"
                                            Text("${saved.name} ($rText)")
                                        },
                                        modifier = Modifier.testTag("pick_saved_zone_${saved.id}")
                                    )
                                }
                            }
                            selectedSavedZone?.let { pickedSaved ->
                                val alreadyActive = zonesMonitoringRelative.any {
                                    it.name.equals(pickedSaved.name, ignoreCase = true) && it.enabled
                                }
                                Button(
                                    enabled = !isBusy && !alreadyActive,
                                    onClick = {
                                        onSaveZone(
                                            relUid,
                                            relName,
                                            pickedSaved.name,
                                            pickedSaved.addressLabel.ifBlank { "${activeZone.barrioName}, ${activeZone.municipality}" },
                                            pickedSaved.latitude,
                                            pickedSaved.longitude,
                                            pickedSaved.radiusMeters
                                        ) {
                                            selectedSavedZone = null
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CivicSky,
                                        contentColor = NightCanvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .testTag("quick_activate_saved_zone_button")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (alreadyActive) {
                                            "'${pickedSaved.name}' ya está activo para $relName"
                                        } else {
                                            "Activar '${pickedSaved.name}' para $relName al instante"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Colegio", "Casa", "Trabajo", "Club", "Facultad").forEach { preset ->
                                FilterChip(
                                    selected = nameInput.equals(preset, ignoreCase = true),
                                    onClick = {
                                        selectedSavedZone = null
                                        nameInput = preset
                                    },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { if (it.length <= 36) nameInput = it },
                            label = { Text("Nombre de la zona (ej. Colegio)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("relative_zone_name_input")
                        )

                        OutlinedTextField(
                            value = addressInput,
                            onValueChange = { if (it.length <= 100) addressInput = it },
                            label = { Text("Buscar dirección o referencia en el mapa") },
                            singleLine = true,
                            trailingIcon = {
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (!isSearching && addressInput.trim().length >= 3) {
                                                scope.launch {
                                                    isSearching = true
                                                    val geo = LocationAccuracyHelper.geocodeArgentinaPlace(context, addressInput)
                                                    isSearching = false
                                                    if (geo != null) {
                                                        selectedSavedZone = null
                                                        anchorLat = geo.latitude
                                                        anchorLng = geo.longitude
                                                        pickedLat = geo.latitude
                                                        pickedLng = geo.longitude
                                                        addressInput = geo.addressLabel ?: addressInput
                                                        centerTrigger += 1
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = "Buscar en mapa", tint = CivicSky)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (!isSearching) {
                                                scope.launch {
                                                    isSearching = true
                                                    val fix = LocationAccuracyHelper.fetchBestGpsFix(context) ?: liveGpsFix
                                                    isSearching = false
                                                    if (fix != null) {
                                                        selectedSavedZone = null
                                                        anchorLat = fix.latitude
                                                        anchorLng = fix.longitude
                                                        pickedLat = fix.latitude
                                                        pickedLng = fix.longitude
                                                        addressInput = fix.addressLabel
                                                            ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
                                                        centerTrigger += 1
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.MyLocation, contentDescription = "Centrar en GPS", tint = SafeEmerald)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Radio de aviso (llegada y salida):", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(100.0, 180.0, 300.0, 500.0, 1000.0).forEach { r ->
                                FilterChip(
                                    selected = radiusMeters == r,
                                    onClick = { radiusMeters = r },
                                    label = { Text(if (r >= 1000.0) "1 km" else "${r.toInt()} m") }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, SafeEmerald.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        ) {
                            BarrioStreetMap(
                                homeLat = anchorLat,
                                homeLng = anchorLng,
                                barrioName = nameInput.ifBlank { "Zona" },
                                trafficLightStatus = TrafficLightStatus.GREEN,
                                mapPins = emptyList(),
                                selectedPin = null,
                                onSelectPin = {},
                                onOpenAlert = {},
                                onOpenExternalMap = {},
                                onSaveHomeLocation = { _, _ -> },
                                showHomePickerButton = false,
                                zonePickerRadiusMeters = radiusMeters,
                                externalCenterTrigger = centerTrigger,
                                onZonePickerMoved = { lat, lng ->
                                    pickedLat = lat
                                    pickedLng = lng
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isSearching) {
                                        scope.launch {
                                            isSearching = true
                                            val fix = LocationAccuracyHelper.fetchBestGpsFix(context) ?: liveGpsFix
                                            isSearching = false
                                            if (fix != null) {
                                                selectedSavedZone = null
                                                anchorLat = fix.latitude
                                                anchorLng = fix.longitude
                                                pickedLat = fix.latitude
                                                pickedLng = fix.longitude
                                                addressInput = fix.addressLabel
                                                    ?: "GPS ${String.format("%.4f", fix.latitude)}, ${String.format("%.4f", fix.longitude)}"
                                                centerTrigger += 1
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ir a GPS", maxLines = 1, softWrap = false)
                            }
                            Button(
                                enabled = !isBusy && !isSearching && nameInput.trim().length >= 2,
                                onClick = {
                                    val cleanName = nameInput.trim()
                                    val cleanAddr = addressInput.trim().ifBlank { "${activeZone.barrioName}, ${activeZone.municipality}" }
                                    if (monitorRelative) {
                                        onSaveZone(
                                            relUid,
                                            relName,
                                            cleanName,
                                            cleanAddr,
                                            pickedLat,
                                            pickedLng,
                                            radiusMeters
                                        ) {
                                            selectedSavedZone = null
                                        }
                                    } else {
                                        onSaveOwnHabitualZone(
                                            cleanName,
                                            cleanAddr,
                                            pickedLat,
                                            pickedLng,
                                            radiusMeters
                                        )
                                        selectedSavedZone = null
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafeEmerald,
                                    contentColor = NightCanvas
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("save_relative_habitual_zone_button")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (monitorRelative) "Guardar zona" else "Guardar mi lugar",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (zonesMonitoringRelative.isNotEmpty()) {
                item(key = "header_monitoring_relative") {
                    Text(
                        text = "Zonas activas para $relName (${zonesMonitoringRelative.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                items(zonesMonitoringRelative, key = { it.zoneId.ifBlank { it.id } }) { zone ->
                    RelativeZoneRowCard(
                        zone = zone,
                        canToggle = zone.createdByUid == profile.userId,
                        subtitle = if (zone.createdByUid == profile.userId) {
                            "Te avisa al salir · ${zone.addressLabel}"
                        } else {
                            "Creada por ${zone.createdByName} · ${zone.addressLabel}"
                        },
                        onCenterMap = {
                            anchorLat = zone.latitude
                            anchorLng = zone.longitude
                            pickedLat = zone.latitude
                            pickedLng = zone.longitude
                            radiusMeters = zone.radiusMeters
                            centerTrigger += 1
                        },
                        onToggle = { enabled -> onToggleZone(zone.zoneId.ifBlank { zone.id }, enabled) },
                        onDelete = { onDeleteZone(zone.zoneId.ifBlank { zone.id }) }
                    )
                }
            }

            if (zonesMonitoringMe.isNotEmpty()) {
                item(key = "header_monitoring_me") {
                    Text(
                        text = "Zonas que $relName configuró para avisarse cuando vos salís (${zonesMonitoringMe.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CivicSky
                    )
                }
                items(zonesMonitoringMe, key = { "me_${it.zoneId.ifBlank { it.id }}" }) { zone ->
                    RelativeZoneRowCard(
                        zone = zone,
                        canToggle = false,
                        subtitle = "Creada por ${zone.createdByName} · ${zone.addressLabel}",
                        onCenterMap = {
                            anchorLat = zone.latitude
                            anchorLng = zone.longitude
                            pickedLat = zone.latitude
                            pickedLng = zone.longitude
                            radiusMeters = zone.radiusMeters
                            centerTrigger += 1
                        },
                        onToggle = {},
                        onDelete = { onDeleteZone(zone.zoneId.ifBlank { zone.id }) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RelativeZoneRowCard(
    zone: RelativeHabitualZone,
    canToggle: Boolean,
    subtitle: String,
    onCenterMap: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val icon = when {
        zone.name.contains("casa", ignoreCase = true) -> Icons.Filled.Home
        zone.name.contains("trabajo", ignoreCase = true) -> Icons.Filled.Work
        zone.name.contains("cole", ignoreCase = true) ||
            zone.name.contains("escuela", ignoreCase = true) ||
            zone.name.contains("facultad", ignoreCase = true) -> Icons.Filled.School
        else -> Icons.Filled.LocationOn
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        onClick = onCenterMap,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (zone.enabled) SafeEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (zone.enabled) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${zone.name} (${if (zone.radiusMeters >= 1000.0) "1 km" else "${zone.radiusMeters.toInt()} m"})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canToggle) {
                    Switch(
                        checked = zone.enabled,
                        onCheckedChange = onToggle
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Borrar zona ${zone.name}",
                        tint = PanicCrimson.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}
