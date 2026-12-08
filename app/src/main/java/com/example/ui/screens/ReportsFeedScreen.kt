package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.ReportCategory
import com.example.data.UserProfile
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch

@Composable
fun ReportsFeedScreen(
    profile: UserProfile,
    reports: List<IncidentReport>,
    showCreateDialog: Boolean,
    onOpenCreateDialog: () -> Unit,
    onDismissCreateDialog: () -> Unit,
    onSubmitReport: (
        category: ReportCategory,
        locationLabel: String,
        description: String,
        lat: Double,
        lng: Double,
        photoData: String?
    ) -> Unit,
    onConfirmReport: (String) -> Unit,
    onResolveReport: (String) -> Unit,
    onDeleteReport: (String) -> Unit,
    onActivatePlusTrial: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<ReportCategory?>(null) }
    var showPlusGate by remember { mutableStateOf(false) }
    var pendingDeleteReport by remember { mutableStateOf<IncidentReport?>(null) }

    val filteredReports = remember(reports, selectedCategory) {
        if (selectedCategory == null) reports else reports.filter { it.categoryEnum == selectedCategory }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Novedades de ${profile.barrioName}",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Reportes preventivos del sector. Por privacidad se muestran esquinas o alturas aproximadas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todos") }
                    )
                }
                items(ReportCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            if (filteredReports.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SafeEmerald,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Sin reportes en esta categoría",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Si notás una luminaria apagada o movimiento extraño en tu cuadra, podés reportarlo para mantener actualizado el semáforo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredReports, key = { it.id }) { report ->
                        ReportCard(
                            report = report,
                            currentUserId = profile.userId,
                            userLat = profile.latitude,
                            userLng = profile.longitude,
                            onConfirm = { onConfirmReport(report.id) },
                            onResolve = { onResolveReport(report.id) },
                            onRequestDelete = { pendingDeleteReport = report }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (profile.hasPlusAccess) onOpenCreateDialog() else showPlusGate = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = NightCanvas,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("report_fab_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Nuevo reporte vecinal")
        }
    }

    if (showCreateDialog) {
        CreateReportDialog(
            profile = profile,
            onDismiss = onDismissCreateDialog,
            onSubmit = onSubmitReport
        )
    }

    if (showPlusGate) {
        AlertDialog(
            onDismissRequest = { showPlusGate = false },
            title = { Text("Publicar reportes es Plan Plus") },
            text = {
                Text("Con el Plan Plus ($5.000 ARS/mes) podés subir reportes con foto y esquina exacta para actualizar el semáforo de tu barrio. ¿Querés activar la prueba gratuita de 7 días?")
            },
            confirmButton = {
                Button(onClick = {
                    showPlusGate = false
                    onActivatePlusTrial()
                }) {
                    Text("Activar prueba 7 días")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlusGate = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
    if (pendingDeleteReport != null) {
        val target = pendingDeleteReport!!
        AlertDialog(
            onDismissRequest = { pendingDeleteReport = null },
            title = { Text("¿Eliminar este reporte?") },
            text = { Text("Se borrará de forma definitiva del mapa y del listado del barrio.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReport(target.id)
                        pendingDeleteReport = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PanicCrimson, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_report_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteReport = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ReportCard(
    report: IncidentReport,
    currentUserId: String,
    userLat: Double,
    userLng: Double,
    onConfirm: () -> Unit,
    onResolve: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val isOpen = report.status == "OPEN"
    val isCreator = report.userId == currentUserId
    val alreadyConfirmed = report.confirmedByUids.contains(currentUserId)
    val catColor = when (report.categoryEnum) {
        ReportCategory.THEFT -> PanicCrimson
        ReportCategory.HAZARD -> CautionAmber
        ReportCategory.OUTAGE -> CivicSky
        ReportCategory.SUSPICIOUS -> CautionAmber
    }
    val catIcon = when (report.categoryEnum) {
        ReportCategory.THEFT -> Icons.Filled.Warning
        ReportCategory.HAZARD -> Icons.Filled.ReportProblem
        ReportCategory.OUTAGE -> Icons.Filled.FlashOff
        ReportCategory.SUSPICIOUS -> Icons.Filled.Visibility
    }
    val dist = GeoUtils.distanceMeters(userLat, userLng, report.latitude, report.longitude)

    val decodedBitmap = remember(report.photoData) {
        if (report.photoData.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(report.photoData, Base64.DEFAULT)
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            }.getOrNull()
        } else null
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(catIcon, contentDescription = null, tint = catColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = report.categoryEnum.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = catColor
                    )
                }
                Surface(
                    color = if (isOpen) catColor.copy(alpha = 0.16f) else SafeEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (isOpen) "Activo" else "Solucionado",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOpen) catColor else SafeEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${report.locationLabel} (${GeoUtils.formatDistanceAndBlocks(dist)})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Text(
                text = report.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "Foto del reporte vecinal",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Por ${report.authorName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isOpen) {
                        OutlinedButton(
                            onClick = onConfirm,
                            enabled = !alreadyConfirmed,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("${report.confirmCount}")
                        }
                        TextButton(onClick = onResolve) {
                            Text("Solucionado")
                        }
                    }
                    if (isCreator) {
                        IconButton(
                            onClick = onRequestDelete,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("delete_report_${report.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Eliminar reporte",
                                tint = PanicCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateReportDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSubmit: (
        category: ReportCategory,
        locationLabel: String,
        description: String,
        lat: Double,
        lng: Double,
        photoData: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf(ReportCategory.SUSPICIOUS) }
    var locationLabel by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isLocating by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoBase64 = EmergencyActions.compressPickedImageToBase64(context, uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo reporte en ${profile.barrioName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = locationLabel,
                    onValueChange = { locationLabel = it },
                    label = { Text("Esquina o altura aprox. (ej. Belgrano y Ruta 7)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("report_location_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 220) description = it },
                    label = { Text("Detalle breve (${description.length}/220)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("report_description_input")
                )
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (photoBase64 != null) "Foto adjuntada ✓" else "Adjuntar foto (opcional)")
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PanicCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLocating,
                onClick = {
                    when {
                        locationLabel.trim().length < 3 -> validationError = "Indicá la esquina o altura."
                        description.trim().length < 4 -> validationError = "Escribí una breve descripción."
                        else -> {
                            scope.launch {
                                isLocating = true
                                val geocoded = LocationAccuracyHelper.geocodeStreetAddress(
                                    context = context,
                                    streetAddress = locationLabel,
                                    barrioName = profile.barrioName,
                                    municipality = profile.municipality
                                )
                                val lat = geocoded?.first ?: profile.latitude
                                val lng = geocoded?.second ?: profile.longitude
                                isLocating = false
                                onSubmit(
                                    category,
                                    locationLabel,
                                    description,
                                    lat,
                                    lng,
                                    photoBase64
                                )
                                onDismiss()
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text(if (isLocating) "Ubicando..." else "Publicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
