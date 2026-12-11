package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BuenosAiresCatalog
import com.example.data.UserProfile
import com.example.ui.theme.CivicSky
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.GpsFixResult
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var municipality by remember(profile.municipality) { mutableStateOf(profile.municipality) }
    var barrioName by remember(profile.barrioName) { mutableStateOf(profile.barrioName) }
    var barrioId by remember(profile.barrioId) { mutableStateOf(profile.barrioId) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var latitude by remember { mutableDoubleStateOf(profile.latitude) }
    var longitude by remember { mutableDoubleStateOf(profile.longitude) }
    var coordsUpdated by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun applyGeoFix(fix: GpsFixResult, overwriteAddress: Boolean) {
        latitude = fix.latitude
        longitude = fix.longitude
        coordsUpdated = true
        val rawMuni = BuenosAiresCatalog.cleanMunicipalityLabel(fix.municipalityHint)
            .ifBlank { BuenosAiresCatalog.cleanMunicipalityLabel(fix.provinceHint) }
            .ifBlank { municipality }
            .ifBlank { "Argentina" }
        val resolvedMuni = BuenosAiresCatalog.findMunicipality(rawMuni)?.name ?: rawMuni
        val resolvedBarrio = BuenosAiresCatalog.cleanMunicipalityLabel(fix.localityHint)
            .ifBlank { barrioName }
            .ifBlank { resolvedMuni }
            .take(60)
        municipality = resolvedMuni
        barrioName = resolvedBarrio
        barrioId = BuenosAiresCatalog.sanitizeBarrioId(resolvedMuni, resolvedBarrio)
        if (overwriteAddress && !fix.addressLabel.isNullOrBlank()) {
            address = fix.addressLabel
        }
    }

    fun fetchCurrentGps() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            locationStatus = "Detectando ubicación automática por GPS..."
            val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
            isLocating = false
            if (fix != null) {
                applyGeoFix(fix, overwriteAddress = true)
                locationStatus = "Actualizado a $barrioName, $municipality (±${fix.accuracyMeters.roundToInt()} m)"
            } else {
                locationStatus = "No se pudo leer el GPS; probá 'Buscar dirección'."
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
        title = { Text("Editar perfil y ubicación") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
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

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (coordsUpdated) SafeEmerald else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Barrio y municipio detectados",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (coordsUpdated) SafeEmerald else CivicSky
                        )
                        Text(
                            text = "$barrioName · $municipality",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 120) address = it },
                    label = { Text("Dirección exacta o ciudad en Argentina") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_address_input")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        modifier = Modifier.weight(1f, fill = true).height(46.dp)
                    ) {
                        Icon(
                            imageVector = if (coordsUpdated) Icons.Filled.CheckCircle else Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = if (coordsUpdated) SafeEmerald else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isLocating) "..." else "Mi GPS")
                    }

                    OutlinedButton(
                        onClick = {
                            if (address.trim().length < 4) {
                                locationStatus = "Escribí calle, altura y localidad primero."
                            } else {
                                scope.launch {
                                    isLocating = true
                                    locationStatus = "Buscando dirección en Argentina..."
                                    val fix = LocationAccuracyHelper.geocodeArgentinaPlace(context, address)
                                    isLocating = false
                                    if (fix != null) {
                                        applyGeoFix(fix, overwriteAddress = false)
                                        locationStatus = "Ubicado en $barrioName, $municipality ✓"
                                    } else {
                                        locationStatus = "No se encontró; usá 'Mi GPS' o ajustalo en el mapa."
                                    }
                                }
                            }
                        },
                        enabled = !isLocating,
                        modifier = Modifier.weight(1f, fill = true).height(46.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buscar")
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
                    when {
                        fullName.trim().length < 2 -> validationError = "Ingresá tu nombre y apellido."
                        phone.trim().length < 6 -> validationError = "Ingresá un teléfono válido."
                        barrioName.trim().length < 2 || municipality.trim().length < 2 ->
                            validationError = "Actualizá tu ubicación con 'Mi GPS' o 'Buscar'."
                        address.trim().length < 4 -> validationError = "Ingresá tu calle y altura."
                        else -> {
                            validationError = null
                            onSave(
                                fullName,
                                phone,
                                municipality.trim(),
                                barrioId.ifBlank { BuenosAiresCatalog.sanitizeBarrioId(municipality, barrioName) },
                                barrioName.trim(),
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
