package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BuenosAiresCatalog
import com.example.data.UserProfile
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialMuni = remember(profile.municipality) {
        BuenosAiresCatalog.municipalities.firstOrNull {
            it.name.equals(profile.municipality, ignoreCase = true)
        } ?: BuenosAiresCatalog.municipalities.first()
    }
    val matchedBarrio = remember(initialMuni, profile.barrioId, profile.barrioName) {
        initialMuni.barrios.firstOrNull {
            it.id == profile.barrioId || it.name.equals(profile.barrioName, ignoreCase = true)
        }
    }

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var selectedMunicipality by remember { mutableStateOf(initialMuni) }
    var useCustomBarrio by remember { mutableStateOf(matchedBarrio == null && profile.barrioName.isNotBlank()) }
    var selectedBarrioName by remember {
        mutableStateOf(matchedBarrio?.name ?: initialMuni.barrios.first().name)
    }
    var selectedBarrioId by remember {
        mutableStateOf(matchedBarrio?.id ?: initialMuni.barrios.first().id)
    }
    var customBarrioName by remember {
        mutableStateOf(if (matchedBarrio == null) profile.barrioName else "")
    }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var latitude by remember { mutableDoubleStateOf(profile.latitude) }
    var longitude by remember { mutableDoubleStateOf(profile.longitude) }
    var coordsUpdated by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var municipalityExpanded by remember { mutableStateOf(false) }
    var barrioExpanded by remember { mutableStateOf(false) }

    fun fetchCurrentGps() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            locationStatus = "Obteniendo GPS de alta precisión..."
            val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
            isLocating = false
            if (fix != null) {
                latitude = fix.latitude
                longitude = fix.longitude
                coordsUpdated = true
                if (!fix.addressLabel.isNullOrBlank()) {
                    address = fix.addressLabel
                }
                locationStatus = "GPS actualizado (±${fix.accuracyMeters.roundToInt()} m)"
            } else {
                locationStatus = "No se pudo leer el GPS; probá 'Ubicar calle'."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) fetchCurrentGps()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar perfil y barrio") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 60) fullName = it },
                    label = { Text("Nombre y apellido") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 25) phone = it },
                    label = { Text("Teléfono celular") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_phone_input")
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { municipalityExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_profile_municipality_selector")
                    ) {
                        Text(
                            text = "Municipio: ${selectedMunicipality.name}",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Cambiar municipio")
                    }
                    DropdownMenu(
                        expanded = municipalityExpanded,
                        onDismissRequest = { municipalityExpanded = false }
                    ) {
                        BuenosAiresCatalog.municipalities.forEach { muni ->
                            DropdownMenuItem(
                                text = { Text(muni.name) },
                                onClick = {
                                    selectedMunicipality = muni
                                    val firstBarrio = muni.barrios.first()
                                    selectedBarrioName = firstBarrio.name
                                    selectedBarrioId = firstBarrio.id
                                    useCustomBarrio = false
                                    if (!coordsUpdated) {
                                        latitude = firstBarrio.lat
                                        longitude = firstBarrio.lng
                                    }
                                    municipalityExpanded = false
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { barrioExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_profile_barrio_selector")
                    ) {
                        Text(
                            text = if (useCustomBarrio) "Barrio: Otro (personalizado)" else "Barrio: $selectedBarrioName",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Cambiar barrio")
                    }
                    DropdownMenu(
                        expanded = barrioExpanded,
                        onDismissRequest = { barrioExpanded = false }
                    ) {
                        selectedMunicipality.barrios.forEach { barrio ->
                            DropdownMenuItem(
                                text = { Text(barrio.name) },
                                onClick = {
                                    useCustomBarrio = false
                                    selectedBarrioName = barrio.name
                                    selectedBarrioId = barrio.id
                                    if (!coordsUpdated) {
                                        latitude = barrio.lat
                                        longitude = barrio.lng
                                    }
                                    barrioExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Otro barrio de ${selectedMunicipality.name}...") },
                            onClick = {
                                useCustomBarrio = true
                                barrioExpanded = false
                            }
                        )
                    }
                }

                if (useCustomBarrio) {
                    OutlinedTextField(
                        value = customBarrioName,
                        onValueChange = { if (it.length <= 60) customBarrioName = it },
                        label = { Text("Nombre de tu barrio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 120) address = it },
                    label = { Text("Dirección exacta (calle y altura)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_address_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val fineOk = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val coarseOk = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (fineOk || coarseOk) {
                                fetchCurrentGps()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isLocating,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(
                            imageVector = if (coordsUpdated) Icons.Filled.CheckCircle else Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = if (coordsUpdated) SafeEmerald else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isLocating) "..." else "Mi GPS", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val bName = if (useCustomBarrio) customBarrioName.trim() else selectedBarrioName
                            if (address.trim().length < 4) {
                                locationStatus = "Escribí calle y altura primero."
                            } else {
                                scope.launch {
                                    isLocating = true
                                    locationStatus = "Buscando dirección..."
                                    val coords = LocationAccuracyHelper.geocodeStreetAddress(
                                        context = context,
                                        streetAddress = address,
                                        barrioName = bName,
                                        municipality = selectedMunicipality.name
                                    )
                                    isLocating = false
                                    if (coords != null) {
                                        latitude = coords.first
                                        longitude = coords.second
                                        coordsUpdated = true
                                        locationStatus = "Dirección ubicada ✓"
                                    } else {
                                        locationStatus = "No se encontró; usá 'Mi GPS' o ajustalo en el mapa."
                                    }
                                }
                            }
                        },
                        enabled = !isLocating,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ubicar", maxLines = 1)
                    }
                }

                if (locationStatus != null) {
                    Text(
                        text = locationStatus!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (coordsUpdated) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = PanicCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && !isLocating,
                onClick = {
                    val finalBarrioName = if (useCustomBarrio) customBarrioName.trim() else selectedBarrioName
                    val finalBarrioId = if (useCustomBarrio || !selectedBarrioName.equals(profile.barrioName, ignoreCase = true) || !selectedMunicipality.name.equals(profile.municipality, ignoreCase = true)) {
                        if (useCustomBarrio) {
                            BuenosAiresCatalog.sanitizeBarrioId(selectedMunicipality.name, finalBarrioName)
                        } else {
                            selectedBarrioId
                        }
                    } else {
                        selectedBarrioId
                    }
                    when {
                        fullName.trim().length < 2 -> validationError = "Ingresá tu nombre y apellido."
                        phone.trim().length < 6 -> validationError = "Ingresá un teléfono válido."
                        finalBarrioName.length < 2 -> validationError = "Ingresá el nombre de tu barrio."
                        address.trim().length < 4 -> validationError = "Ingresá tu calle y altura."
                        else -> {
                            validationError = null
                            onSave(
                                fullName,
                                phone,
                                selectedMunicipality.name,
                                finalBarrioId,
                                finalBarrioName,
                                address,
                                latitude,
                                longitude
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_edited_profile_button")
            ) {
                Text("Guardar cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
