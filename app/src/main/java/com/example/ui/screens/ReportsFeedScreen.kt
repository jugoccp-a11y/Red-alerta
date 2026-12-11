package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.io.File
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActiveZoneInfo
import com.example.data.GeoUtils
import com.example.data.IncidentReport
import com.example.data.REPORT_MAP_TTL_MS
import com.example.data.ReportCategory
import com.example.data.ReportComment
import com.example.data.UserProfile
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions
import com.example.utils.LocationAccuracyHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ReportsFeedScreen(
    profile: UserProfile,
    activeZone: ActiveZoneInfo,
    reports: List<IncidentReport>,
    reportComments: List<ReportComment>,
    showCreateDialog: Boolean,
    isBusy: Boolean,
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
    onSelectReportForDetail: (IncidentReport?) -> Unit,
    onSubmitComment: (IncidentReport, String, String?) -> Unit,
    onDeleteComment: (reportId: String, commentId: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<ReportCategory?>(null) }
    var pendingDeleteReport by remember { mutableStateOf<IncidentReport?>(null) }
    var selectedDetailReportId by remember { mutableStateOf<String?>(null) }
    val dateTimeFormatter = remember { SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()) }

    val selectedDetailReport = remember(selectedDetailReportId, reports) {
        selectedDetailReportId?.let { id -> reports.firstOrNull { it.id == id } }
    }

    val nowMs = System.currentTimeMillis()
    val filteredReports = remember(reports, selectedCategory, nowMs) {
        reports.filter { rep ->
            val createdMs = rep.createdAt?.toDate()?.time
            val within24h = createdMs == null || (nowMs - createdMs) <= REPORT_MAP_TTL_MS
            val catOk = selectedCategory == null || rep.categoryEnum == selectedCategory
            within24h && catOk
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Novedades de ${activeZone.barrioName}",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "${activeZone.municipality} · Reportes vecinales vigentes por 24 hs (caducan y se eliminan automáticamente).",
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
                        label = { Text("Todas las categ.") }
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
                            text = "Sin reportes en este filtro",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Si notás una luminaria apagada o movimiento extraño en tu cuadra, tocá '+' para avisar al barrio.",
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
                            userLat = activeZone.centerLat,
                            userLng = activeZone.centerLng,
                            dateTimeFormatter = dateTimeFormatter,
                            onOpenDetail = {
                                selectedDetailReportId = report.id
                                onSelectReportForDetail(report)
                            },
                            onConfirm = { onConfirmReport(report.id) },
                            onResolve = { onResolveReport(report.id) },
                            onRequestDelete = { pendingDeleteReport = report }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenCreateDialog,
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
            activeZone = activeZone,
            onDismiss = onDismissCreateDialog,
            onSubmit = onSubmitReport
        )
    }

    if (selectedDetailReport != null) {
        ReportDetailCommentsDialog(
            report = selectedDetailReport,
            profile = profile,
            comments = reportComments,
            dateTimeFormatter = dateTimeFormatter,
            isBusy = isBusy,
            onDismiss = {
                selectedDetailReportId = null
                onSelectReportForDetail(null)
            },
            onSubmitComment = { text, photo ->
                onSubmitComment(selectedDetailReport, text, photo)
            },
            onDeleteComment = { commentId ->
                onDeleteComment(selectedDetailReport.id, commentId)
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
                        if (selectedDetailReportId == target.id) {
                            selectedDetailReportId = null
                            onSelectReportForDetail(null)
                        }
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
    dateTimeFormatter: SimpleDateFormat,
    onOpenDetail: () -> Unit,
    onConfirm: () -> Unit,
    onResolve: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val isOpen = report.status == "OPEN"
    val isFresh = report.isFreshForMap()
    val isExpired = report.isExpiredFromMap()
    val isCreator = report.userId == currentUserId
    val alreadyConfirmed = report.confirmedByUids.contains(currentUserId)
    val catColor = when {
        !isOpen || isExpired -> MaterialTheme.colorScheme.onSurfaceVariant
        report.categoryEnum == ReportCategory.THEFT -> PanicCrimson
        report.categoryEnum == ReportCategory.HAZARD -> CautionAmber
        report.categoryEnum == ReportCategory.OUTAGE -> CivicSky
        else -> CautionAmber
    }
    val catIcon = when {
        isExpired -> Icons.Filled.History
        report.categoryEnum == ReportCategory.THEFT -> Icons.Filled.Warning
        report.categoryEnum == ReportCategory.HAZARD -> Icons.Filled.ReportProblem
        report.categoryEnum == ReportCategory.OUTAGE -> Icons.Filled.FlashOff
        else -> Icons.Filled.Visibility
    }
    val dist = GeoUtils.distanceMeters(userLat, userLng, report.latitude, report.longitude)
    val timestampLabel = report.createdAt?.toDate()?.let { dateTimeFormatter.format(it) } ?: "Reciente"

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
            .clickable { onOpenDetail() }
            .testTag("report_card_${report.id}")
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
                val (badgeLabel, badgeColor) = if (!isOpen) {
                    "Solucionado" to SafeEmerald
                } else {
                    "Vigente (<24h)" to catColor
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Por ${report.authorName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Publicado: $timestampLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicSky
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isFresh) {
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail() }
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Comment,
                    contentDescription = null,
                    tint = CivicSky,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tocá para ver comentarios de vecinos o subir foto",
                    style = MaterialTheme.typography.labelSmall,
                    color = CivicSky
                )
            }
        }
    }
}

@Composable
private fun ReportDetailCommentsDialog(
    report: IncidentReport,
    profile: UserProfile,
    comments: List<ReportComment>,
    dateTimeFormatter: SimpleDateFormat,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitComment: (String, String?) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val context = LocalContext.current
    var commentText by remember { mutableStateOf("") }
    var commentPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var showPhotoSourceMenu by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val commentPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            commentPhotoBase64 = EmergencyActions.compressPickedImageToBase64(context, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            commentPhotoBase64 = EmergencyActions.compressCameraFileToBase64(file)
        } else {
            runCatching { file?.delete() }
        }
        pendingCameraFile = null
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val target = EmergencyActions.createCameraPhotoTarget(context) ?: return
        pendingCameraUri = target.first
        pendingCameraFile = target.second
        takePictureLauncher.launch(target.first)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
    }

    val reportBitmap = remember(report.photoData) {
        if (report.photoData.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(report.photoData, Base64.DEFAULT)
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            }.getOrNull()
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NightCanvas)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header del reporte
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
                            text = report.categoryEnum.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = CautionAmber
                        )
                        Text(
                            text = report.locationLabel,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar detalle")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = report.description,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (reportBitmap != null) {
                                    Image(
                                        bitmap = reportBitmap,
                                        contentDescription = "Foto del reporte",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                val ts = report.createdAt?.toDate()?.let { dateTimeFormatter.format(it) } ?: "Reciente"
                                Text(
                                    text = "Por ${report.authorName} · ${report.barrioName} · $ts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CivicSky
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Comentarios de vecinos (${comments.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = CivicSky
                        )
                    }

                    if (comments.isEmpty()) {
                        item {
                            Text(
                                text = "Todavía no hay comentarios. Podés sumar información útil o una foto opcional del lugar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { comment ->
                            val cBitmap = remember(comment.photoData) {
                                if (comment.photoData.isNotBlank()) {
                                    runCatching {
                                        val bytes = Base64.decode(comment.photoData, Base64.DEFAULT)
                                        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
                                    }.getOrNull()
                                } else null
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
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
                                        val cTime = comment.createdAt?.toDate()?.let { dateTimeFormatter.format(it) } ?: "Reciente"
                                        Text(
                                            text = "${comment.authorName} · $cTime",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CivicSky
                                        )
                                        if (comment.userId == profile.userId) {
                                            IconButton(
                                                onClick = { onDeleteComment(comment.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = "Eliminar comentario",
                                                    tint = PanicCrimson,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (comment.text.isNotBlank()) {
                                        Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (cBitmap != null) {
                                        Image(
                                            bitmap = cBitmap,
                                            contentDescription = "Foto agregada por vecino",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compositor abajo
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (commentPhotoBase64 != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Foto lista para adjuntar ✓",
                                style = MaterialTheme.typography.labelMedium,
                                color = SafeEmerald
                            )
                            TextButton(onClick = { commentPhotoBase64 = null }) {
                                Text("Quitar foto")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box {
                            IconButton(
                                onClick = { showPhotoSourceMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("comment_attach_photo_button")
                            ) {
                                Icon(
                                    Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Adjuntar foto de galería o cámara",
                                    tint = if (commentPhotoBase64 != null) SafeEmerald else CivicSky
                                )
                            }
                            DropdownMenu(
                                expanded = showPhotoSourceMenu,
                                onDismissRequest = { showPhotoSourceMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Elegir de Galería") },
                                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = CivicSky) },
                                    onClick = {
                                        showPhotoSourceMenu = false
                                        commentPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sacar foto con Cámara") },
                                    leadingIcon = { Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = SafeEmerald) },
                                    onClick = {
                                        showPhotoSourceMenu = false
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            launchCameraCapture()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { if (it.length <= 220) commentText = it },
                            placeholder = { Text("Comentá algo a los vecinos...") },
                            maxLines = 3,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_comment_input")
                        )
                        Button(
                            onClick = {
                                onSubmitComment(commentText, commentPhotoBase64)
                                commentText = ""
                                commentPhotoBase64 = null
                            },
                            enabled = !isBusy && (commentText.trim().length >= 2 || commentPhotoBase64 != null),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("submit_report_comment_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar comentario", modifier = Modifier.size(18.dp))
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
    activeZone: ActiveZoneInfo,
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
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoBase64 = EmergencyActions.compressPickedImageToBase64(context, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            photoBase64 = EmergencyActions.compressCameraFileToBase64(file)
        } else {
            runCatching { file?.delete() }
        }
        pendingCameraFile = null
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val target = EmergencyActions.createCameraPhotoTarget(context) ?: return
        pendingCameraUri = target.first
        pendingCameraFile = target.second
        takePictureLauncher.launch(target.first)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Nuevo reporte en ${activeZone.barrioName}")
                Text(
                    text = "Zona actual: ${activeZone.municipality}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CivicSky
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("report_gallery_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galería", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("report_camera_button")
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cámara", maxLines = 1, softWrap = false)
                    }
                }
                if (photoBase64 != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Foto adjuntada ✓",
                            style = MaterialTheme.typography.labelMedium,
                            color = SafeEmerald
                        )
                        TextButton(onClick = { photoBase64 = null }) {
                            Text("Quitar")
                        }
                    }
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
                                    barrioName = activeZone.barrioName,
                                    municipality = activeZone.municipality
                                )
                                val lat = geocoded?.first ?: activeZone.centerLat
                                val lng = geocoded?.second ?: activeZone.centerLng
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
