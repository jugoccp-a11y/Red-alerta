package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BuenosAiresCatalog
import com.example.ui.theme.CivicSky
import com.example.ui.theme.SafeEmerald
import com.example.utils.GpsFixResult
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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
        trustedContactPhone: String,
        medicalConditions: String,
        medications: String
    ) -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by rememberSaveable { mutableIntStateOf(1) }
    var fullName by rememberSaveable { mutableStateOf(defaultDisplayName) }
    var phone by rememberSaveable { mutableStateOf("") }
    var detectedMunicipality by rememberSaveable { mutableStateOf("") }
    var detectedBarrioName by rememberSaveable { mutableStateOf("") }
    var detectedProvince by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableDoubleStateOf(-34.6037) }
    var longitude by rememberSaveable { mutableDoubleStateOf(-58.3816) }
    var gpsDetected by rememberSaveable { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    var inviteCode by rememberSaveable { mutableStateOf("") }
    var trustedName by rememberSaveable { mutableStateOf("") }
    var trustedPhone by rememberSaveable { mutableStateOf("") }
    var medicalConditions by rememberSaveable { mutableStateOf("") }
    var medications by rememberSaveable { mutableStateOf("") }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = currentStep > 1 && !isBusy) {
        localValidationError = null
        currentStep -= 1
    }

    fun applyGeoFix(fix: GpsFixResult, overwriteBlankAddress: Boolean) {
        latitude = fix.latitude
        longitude = fix.longitude
        gpsDetected = true
        val rawMuni = BuenosAiresCatalog.cleanMunicipalityLabel(fix.municipalityHint)
            .ifBlank { BuenosAiresCatalog.cleanMunicipalityLabel(fix.provinceHint) }
            .ifBlank { "Argentina" }
        val resolvedMuni = BuenosAiresCatalog.findMunicipality(rawMuni)?.name ?: rawMuni
        val resolvedBarrio = BuenosAiresCatalog.cleanMunicipalityLabel(fix.localityHint)
            .ifBlank { resolvedMuni }
            .take(60)
        detectedMunicipality = resolvedMuni
        detectedBarrioName = resolvedBarrio
        detectedProvince = BuenosAiresCatalog.cleanMunicipalityLabel(fix.provinceHint)
        if ((overwriteBlankAddress || address.isBlank()) && !fix.addressLabel.isNullOrBlank()) {
            address = fix.addressLabel
        }
    }

    fun fetchCurrentGps() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            gpsStatus = "Detectando tu ubicación automática en Argentina..."
            val fix = LocationAccuracyHelper.fetchBestGpsFix(context)
            isLocating = false
            if (fix != null) {
                applyGeoFix(fix, overwriteBlankAddress = true)
                gpsStatus = "Ubicación detectada: $detectedBarrioName, $detectedMunicipality (±${fix.accuracyMeters.roundToInt()} m)"
            } else {
                gpsStatus = "No pudimos leer el GPS; escribí tu calle y localidad y tocá 'Buscar dirección'."
            }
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
            gpsStatus = "Permiso denegado: escribí tu calle, ciudad y provincia y tocá 'Buscar dirección'."
        }
    }

    LaunchedEffect(Unit) {
        if (LocationAccuracyHelper.hasFineOrCoarsePermission(context)) {
            fetchCurrentGps()
        }
    }

    fun submitRegistration() {
        val finalMunicipality = detectedMunicipality.trim()
        val finalBarrioName = detectedBarrioName.trim()
        when {
            fullName.trim().length < 2 -> {
                localValidationError = "Ingresá tu nombre y apellido."
                currentStep = 1
            }
            phone.trim().length < 6 -> {
                localValidationError = "Ingresá un teléfono válido."
                currentStep = 1
            }
            !gpsDetected || finalMunicipality.length < 2 || finalBarrioName.length < 2 -> {
                localValidationError = "Tocá 'Detectar por GPS' o 'Buscar dirección' para detectar tu zona en Argentina."
                currentStep = 2
            }
            address.trim().length < 4 -> {
                localValidationError = "Ingresá tu calle y altura."
                currentStep = 2
            }
            else -> {
                localValidationError = null
                val finalBarrioId = BuenosAiresCatalog.sanitizeBarrioId(finalMunicipality, finalBarrioName)
                onRegister(
                    fullName,
                    phone,
                    finalMunicipality,
                    finalBarrioId,
                    finalBarrioName,
                    address,
                    latitude,
                    longitude,
                    inviteCode,
                    trustedName,
                    trustedPhone,
                    medicalConditions,
                    medications
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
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

            // Guided 3-step indicator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val stepTitle = when (currentStep) {
                    1 -> "Paso 1 de 3 · Tus datos"
                    2 -> "Paso 2 de 3 · Tu ubicación"
                    else -> "Paso 3 de 3 · Familia y salud (opcional)"
                }
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (step in 1..3) {
                        val active = step <= currentStep
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = currentStep,
                label = "registration_step"
            ) { step ->
                when (step) {
                    1 -> {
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
                                Text(
                                    text = "Así te verán tus familiares y vecinos cercanos cuando necesites ayuda.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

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
                                    label = { Text("Código de invitación (opcional)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_invite_input")
                                )
                            }
                        }
                    }

                    2 -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (gpsDetected) SafeEmerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(18.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("2. Ubicación automática en Argentina", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Detectamos tu barrio automáticamente para conectarte con alertas cercanas en un radio de 5 cuadras.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Surface(
                                    color = if (gpsDetected) SafeEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (gpsDetected) SafeEmerald else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .testTag("auto_detected_zone_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (gpsDetected) {
                                                "Zona detectada automáticamente"
                                            } else {
                                                "Zona aún no detectada"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (gpsDetected) SafeEmerald else CivicSky
                                        )
                                        Text(
                                            text = if (gpsDetected) {
                                                buildString {
                                                    append("$detectedBarrioName · $detectedMunicipality")
                                                    if (detectedProvince.isNotBlank() && !detectedProvince.equals(detectedMunicipality, ignoreCase = true)) {
                                                        append(" ($detectedProvince)")
                                                    }
                                                }
                                            } else {
                                                "Tocá 'Detectar por GPS' o buscá tu calle y localidad abajo."
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = { Text("Dirección exacta o ciudad (ej. San Martín 450, Córdoba)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_address_input")
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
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
                                        modifier = Modifier
                                            .weight(1f, fill = true)
                                            .height(48.dp)
                                            .testTag("detect_gps_button")
                                    ) {
                                        Icon(
                                            imageVector = if (gpsDetected) Icons.Filled.CheckCircle else Icons.Filled.MyLocation,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isLocating) "Detectando..." else "Detectar por GPS")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (address.trim().length < 4) {
                                                gpsStatus = "Escribí calle, altura y localidad en Argentina primero."
                                            } else {
                                                scope.launch {
                                                    isLocating = true
                                                    gpsStatus = "Buscando ubicación en Argentina..."
                                                    val fix = LocationAccuracyHelper.geocodeArgentinaPlace(context, address)
                                                    isLocating = false
                                                    if (fix != null) {
                                                        applyGeoFix(fix, overwriteBlankAddress = false)
                                                        gpsStatus = "Ubicado en $detectedBarrioName, $detectedMunicipality ✓"
                                                    } else {
                                                        gpsStatus = "No encontramos esa dirección; agregá localidad/provincia o usá GPS."
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isLocating,
                                        modifier = Modifier
                                            .weight(1f, fill = true)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buscar dirección")
                                    }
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
                    }

                    else -> {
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
                                Text("3. Familia y ficha médica (opcional)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Podés completarlo ahora o más tarde desde Familia y Mi Red. Tu ficha médica ayuda a vecinos y ambulancia ante una emergencia.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = trustedName,
                                    onValueChange = { trustedName = it },
                                    label = { Text("Nombre del familiar (opcional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = trustedPhone,
                                    onValueChange = { trustedPhone = it },
                                    label = { Text("Teléfono del familiar (opcional)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = medicalConditions,
                                    onValueChange = { if (it.length <= 200) medicalConditions = it },
                                    label = { Text("Condiciones médicas (opcional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = medications,
                                    onValueChange = { if (it.length <= 200) medications = it },
                                    label = { Text("Medicación habitual (opcional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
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

            when (currentStep) {
                1 -> {
                    Button(
                        onClick = {
                            when {
                                fullName.trim().length < 2 ->
                                    localValidationError = "Ingresá tu nombre y apellido."
                                phone.trim().length < 6 ->
                                    localValidationError = "Ingresá un teléfono válido."
                                else -> {
                                    localValidationError = null
                                    currentStep = 2
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("Siguiente · Tu ubicación", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }

                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                localValidationError = null
                                currentStep = 1
                            },
                            modifier = Modifier
                                .weight(0.38f)
                                .height(54.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Atrás")
                        }
                        Button(
                            onClick = {
                                val finalMunicipality = detectedMunicipality.trim()
                                val finalBarrioName = detectedBarrioName.trim()
                                when {
                                    !gpsDetected || finalMunicipality.length < 2 || finalBarrioName.length < 2 ->
                                        localValidationError = "Tocá 'Detectar por GPS' o 'Buscar dirección' para detectar tu zona en Argentina."
                                    address.trim().length < 4 ->
                                        localValidationError = "Ingresá tu calle y altura."
                                    else -> {
                                        localValidationError = null
                                        currentStep = 3
                                    }
                                }
                            },
                            enabled = !isLocating,
                            modifier = Modifier
                                .weight(0.62f)
                                .height(54.dp)
                        ) {
                            Text("Siguiente", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                localValidationError = null
                                currentStep = 2
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(0.36f)
                                .height(56.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Atrás")
                        }
                        Button(
                            onClick = { submitRegistration() },
                            enabled = !isBusy && !isLocating,
                            modifier = Modifier
                                .weight(0.64f)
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
                                Text("Activar cuenta", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    TextButton(
                        onClick = { submitRegistration() },
                        enabled = !isBusy && !isLocating,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Omitir datos opcionales y activar ahora")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
