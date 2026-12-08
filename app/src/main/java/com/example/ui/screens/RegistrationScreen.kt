package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BuenosAiresCatalog
import com.example.ui.theme.SafeEmerald
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

@Composable
fun RegistrationScreen(
    defaultDisplayName: String,
    isBusy: Boolean,
    errorBanner: String?,
    onRegister: (
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        invitedByCode: String,
        trustedContactName: String,
        trustedContactPhone: String
    ) -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val defaultMunicipality = BuenosAiresCatalog.municipalities.first()
    val defaultBarrio = defaultMunicipality.barrios.first()

    var fullName by remember { mutableStateOf(defaultDisplayName) }
    var phone by remember { mutableStateOf("") }
    var selectedMunicipality by remember { mutableStateOf(defaultMunicipality) }
    var selectedBarrioName by remember { mutableStateOf(defaultBarrio.name) }
    var selectedBarrioId by remember { mutableStateOf(defaultBarrio.id) }
    var useCustomBarrio by remember { mutableStateOf(false) }
    var customBarrioName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var latitude by remember { mutableDoubleStateOf(defaultBarrio.lat) }
    var longitude by remember { mutableDoubleStateOf(defaultBarrio.lng) }
    var gpsDetected by remember { mutableStateOf(false) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    var inviteCode by remember { mutableStateOf("") }
    var trustedName by remember { mutableStateOf("") }
    var trustedPhone by remember { mutableStateOf("") }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    var municipalityExpanded by remember { mutableStateOf(false) }
    var barrioExpanded by remember { mutableStateOf(false) }

    @SuppressLint("MissingPermission")
    fun fetchCurrentGps() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        gpsStatus = "Detectando ubicación GPS..."
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    latitude = location.latitude
                    longitude = location.longitude
                    gpsDetected = true
                    gpsStatus = "GPS fijado (${String.format("%.4f", latitude)}, ${String.format("%.4f", longitude)})"
                } else {
                    gpsStatus = "No se pudo obtener GPS preciso; usaremos el centro de tu barrio."
                }
            }
            .addOnFailureListener {
                gpsStatus = "No se pudo leer el GPS; usaremos las coordenadas del barrio."
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentGps()
        } else {
            gpsStatus = "Permiso denegado: usaremos la zona central del barrio elegido."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Registro Vecinal",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                TextButton(onClick = onSignOutClick) {
                    Text("Cambiar cuenta")
                }
            }

            Text(
                text = "Completá tu domicilio en Buenos Aires para recibir alertas en un radio de 5 cuadras y ver el semáforo de tu barrio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("1. Tus datos personales", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nombre y apellido") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Teléfono celular (ej. 11 5555-1234)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_phone_input")
                    )

                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it.uppercase() },
                        label = { Text("Código de invitación (opcional: ej. REJA2026)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_invite_input")
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("2. Municipio, barrio y domicilio", style = MaterialTheme.typography.titleMedium)

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { municipalityExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("municipality_selector")
                        ) {
                            Text(
                                text = "Municipio / Partido: ${selectedMunicipality.name}",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Elegir municipio")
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
                                        if (!gpsDetected) {
                                            latitude = firstBarrio.lat
                                            longitude = firstBarrio.lng
                                        }
                                        useCustomBarrio = false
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
                                .height(52.dp)
                                .testTag("barrio_selector")
                        ) {
                            Text(
                                text = if (useCustomBarrio) "Barrio: Otro (personalizado)" else "Barrio: $selectedBarrioName",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Elegir barrio")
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
                                        if (!gpsDetected) {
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
                            onValueChange = { customBarrioName = it },
                            label = { Text("Escribí el nombre de tu barrio") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Dirección exacta (Calle y altura, ej. Mitre 1420)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_address_input")
                    )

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detect_gps_button")
                    ) {
                        Icon(
                            imageVector = if (gpsDetected) Icons.Filled.CheckCircle else Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = if (gpsDetected) SafeEmerald else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (gpsDetected) "Ubicación GPS vinculada" else "Usar mi ubicación GPS actual")
                    }

                    if (gpsStatus != null) {
                        Text(
                            text = gpsStatus!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (gpsDetected) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("3. Contacto familiar (opcional)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Para el modo 'Volviendo a Casa' y avisos si no respondés a tiempo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = trustedName,
                        onValueChange = { trustedName = it },
                        label = { Text("Nombre del familiar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = trustedPhone,
                        onValueChange = { trustedPhone = it },
                        label = { Text("Teléfono del familiar") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val messageToShow = localValidationError ?: errorBanner
            if (messageToShow != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = messageToShow,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val finalBarrioName = if (useCustomBarrio) customBarrioName.trim() else selectedBarrioName
                    val finalBarrioId = if (useCustomBarrio) {
                        BuenosAiresCatalog.sanitizeBarrioId(selectedMunicipality.name, finalBarrioName)
                    } else {
                        selectedBarrioId
                    }
                    when {
                        fullName.trim().length < 2 -> localValidationError = "Ingresá tu nombre y apellido."
                        phone.trim().length < 6 -> localValidationError = "Ingresá un teléfono válido."
                        finalBarrioName.length < 2 -> localValidationError = "Ingresá el nombre de tu barrio."
                        address.trim().length < 4 -> localValidationError = "Ingresá tu calle y altura."
                        else -> {
                            localValidationError = null
                            onRegister(
                                fullName,
                                phone,
                                selectedMunicipality.name,
                                finalBarrioId,
                                finalBarrioName,
                                address,
                                latitude,
                                longitude,
                                inviteCode,
                                trustedName,
                                trustedPhone
                            )
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("register_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Activar mi cuenta vecinal", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
