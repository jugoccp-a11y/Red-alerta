package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import android.content.Context
import android.graphics.Bitmap
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import com.example.data.GeoUtils
import com.example.data.PANIC_RADIUS_METERS
import com.example.data.PanicAlert
import com.example.data.TrafficLightStatus
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.NightOutline
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

data class MapPinItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val isAlert: Boolean,
    val isOpen: Boolean,
    val isWalkLive: Boolean = false,
    val alertRef: PanicAlert? = null
)

private enum class StreetTileStyle(val label: String) {
    OSM_STREETS("OSM"),
    ESRI_STREETS("Esri"),
    ESRI_SATELLITE("Satélite")
}

private const val MIN_ZOOM = 9
private const val MAX_ZOOM = 18
private const val DEFAULT_ZOOM = 15
private const val EARTH_CIRCUMFERENCE_METERS = 40_075_016.686

private fun lngToTileX(lng: Double, zoom: Int): Double {
    return (lng + 180.0) / 360.0 * (1 shl zoom)
}

private fun latToTileY(lat: Double, zoom: Int): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * (1 shl zoom)
}

private fun tileXToLng(tileX: Double, zoom: Int): Double {
    return tileX / (1 shl zoom) * 360.0 - 180.0
}

private fun tileYToLat(tileY: Double, zoom: Int): Double {
    val n = PI - 2.0 * PI * tileY / (1 shl zoom)
    return Math.toDegrees(atan(sinh(n)))
}

private fun buildTileUrls(style: StreetTileStyle, zoom: Int, x: Int, y: Int): Pair<String, String> {
    val osmUrl = "https://tile.openstreetmap.org/$zoom/$x/$y.png"
    val esriStreetUrl = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$y/$x"
    val esriSatUrl = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$y/$x"
    return when (style) {
        StreetTileStyle.OSM_STREETS -> osmUrl to esriStreetUrl
        StreetTileStyle.ESRI_STREETS -> esriStreetUrl to osmUrl
        StreetTileStyle.ESRI_SATELLITE -> esriSatUrl to esriStreetUrl
    }
}

private object MapTileImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            val tileDispatcher = Dispatcher().apply {
                maxRequests = 24
                maxRequestsPerHost = 12
            }
            val httpClient = OkHttpClient.Builder()
                .dispatcher(tileDispatcher)
                .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .build()

            instance ?: ImageLoader.Builder(context.applicationContext)
                .okHttpClient(httpClient)
                .allowRgb565(true)
                .crossfade(false)
                .memoryCache {
                    MemoryCache.Builder(context.applicationContext)
                        .maxSizePercent(0.20)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(context.applicationContext.cacheDir.resolve("map_tiles_cache"))
                        .maxSizeBytes(64L * 1024L * 1024L)
                        .build()
                }
                .build()
                .also { instance = it }
        }
    }
}

@Composable
fun BarrioStreetMap(
    homeLat: Double,
    homeLng: Double,
    barrioName: String,
    trafficLightStatus: TrafficLightStatus,
    mapPins: List<MapPinItem>,
    selectedPin: MapPinItem?,
    onSelectPin: (MapPinItem?) -> Unit,
    onOpenAlert: (PanicAlert) -> Unit,
    onOpenExternalMap: (MapPinItem) -> Unit,
    onSaveHomeLocation: (Double, Double) -> Unit,
    liveGpsLat: Double? = null,
    liveGpsLng: Double? = null,
    liveGpsAccuracyMeters: Float? = null,
    externalPickTrigger: Int = 0,
    onRequestLiveGps: (() -> Unit)? = null,
    showHomePickerButton: Boolean = true,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    zonePickerRadiusMeters: Double? = null,
    externalCenterTrigger: Int = 0,
    onZonePickerMoved: ((Double, Double) -> Unit)? = null,
    routePathPoints: List<Pair<Double, Double>> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isZonePickerMode = zonePickerRadiusMeters != null

    var mapSizePx by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableIntStateOf(if (isZonePickerMode) 16 else DEFAULT_ZOOM) }
    var gestureScale by remember { mutableFloatStateOf(1f) }
    var viewLat by remember { mutableDoubleStateOf(homeLat) }
    var viewLng by remember { mutableDoubleStateOf(homeLng) }
    var hasUserPanned by remember { mutableStateOf(false) }
    var isPickingHome by remember { mutableStateOf(false) }
    var tileStyle by remember { mutableStateOf(StreetTileStyle.ESRI_STREETS) }
    var showExtraControls by remember { mutableStateOf(false) }

    val currentMapPins by rememberUpdatedState(mapPins)
    val currentOnSelectPin by rememberUpdatedState(onSelectPin)
    val currentOnZonePickerMoved by rememberUpdatedState(onZonePickerMoved)
    val currentMapSize by rememberUpdatedState(mapSizePx)

    LaunchedEffect(homeLat, homeLng) {
        if (!hasUserPanned && !isPickingHome) {
            viewLat = homeLat
            viewLng = homeLng
        }
    }

    LaunchedEffect(externalCenterTrigger) {
        if (externalCenterTrigger > 0 && isZonePickerMode) {
            hasUserPanned = false
            viewLat = homeLat
            viewLng = homeLng
            zoom = 16
            gestureScale = 1f
        }
    }

    LaunchedEffect(viewLat, viewLng, isZonePickerMode) {
        if (isZonePickerMode) {
            currentOnZonePickerMoved?.invoke(viewLat, viewLng)
        }
    }

    LaunchedEffect(externalPickTrigger) {
        if (externalPickTrigger > 0 && !isZonePickerMode) {
            onSelectPin(null)
            isPickingHome = true
            viewLat = liveGpsLat ?: homeLat
            viewLng = liveGpsLng ?: homeLng
            zoom = 16
            gestureScale = 1f
        }
    }

    val baseTilePx = with(density) { 256.dp.toPx() }
    val tilePx = baseTilePx * gestureScale
    val tileImageLoader = remember(context) { MapTileImageLoader.get(context) }

    val hasAnimatedOverlay = remember(mapPins, liveGpsLat, liveGpsLng, isZonePickerMode, routePathPoints) {
        !isZonePickerMode && (
            mapPins.any { (it.isAlert && it.isOpen) || it.isWalkLive } ||
                (liveGpsLat != null && liveGpsLng != null) ||
                routePathPoints.size >= 2
            )
    }
    val pulseFactor = if (hasAnimatedOverlay) {
        val pulseTransition = rememberInfiniteTransition(label = "radarPulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        animated
    } else {
        1f
    }

    Box(
        modifier = modifier
            .background(Color(0xFF1F2937))
            .onSizeChanged { mapSizePx = it }
            .clipToBounds()
    ) {
        if (mapSizePx.width > 0 && mapSizePx.height > 0) {
            val widthPx = mapSizePx.width.toFloat()
            val heightPx = mapSizePx.height.toFloat()
            val cx = widthPx / 2f
            val cy = heightPx / 2f

            val centerWorldX = lngToTileX(viewLng, zoom)
            val centerWorldY = latToTileY(viewLat, zoom)
            val maxTiles = 1 shl zoom

            val halfTilesX = cx / tilePx
            val halfTilesY = cy / tilePx
            val minTx = floor(centerWorldX - halfTilesX).toInt()
            val maxTx = floor(centerWorldX + halfTilesX).toInt()
            val minTy = floor(centerWorldY - halfTilesY).toInt()
            val maxTy = floor(centerWorldY + halfTilesY).toInt()

            val tileSizeDp = with(density) { (tilePx + 1.5f).toDp() }

            // Precarga silenciosa del anillo de tiles alrededor del viewport para desplazamientos instantáneos
            LaunchedEffect(tileStyle, zoom, minTx, maxTx, minTy, maxTy) {
                for (tx in (minTx - 1)..(maxTx + 1)) {
                    val wrapped = ((tx % maxTiles) + maxTiles) % maxTiles
                    for (ty in (minTy - 1)..(maxTy + 1)) {
                        if (ty < 0 || ty >= maxTiles) continue
                        val isBorderRing = tx < minTx || tx > maxTx || ty < minTy || ty > maxTy
                        if (!isBorderRing) continue
                        val (prefetchUrl, _) = buildTileUrls(tileStyle, zoom, wrapped, ty)
                        tileImageLoader.enqueue(
                            ImageRequest.Builder(context)
                                .data(prefetchUrl)
                                .addHeader("User-Agent", "RedActivaAndroid/1.0 (com.aistudio.redactiva.mqtbrx)")
                                .bitmapConfig(Bitmap.Config.RGB_565)
                                .allowRgb565(true)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .build()
                        )
                    }
                }
            }

            // Capa interactiva navegable por todo Buenos Aires (sin API keys)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            var isDragging = false
                            var maxDistFromDown = 0f

                            do {
                                val event = awaitPointerEvent()
                                val pan = event.calculatePan()
                                val zoomChange = event.calculateZoom()

                                event.changes.forEach { change ->
                                    val dist = hypot(
                                        change.position.x - downPos.x,
                                        change.position.y - downPos.y
                                    )
                                    if (dist > maxDistFromDown) maxDistFromDown = dist
                                }

                                if (!isDragging &&
                                    (maxDistFromDown > 6f ||
                                        event.changes.size > 1 ||
                                        abs(zoomChange - 1f) > 0.01f)
                                ) {
                                    isDragging = true
                                }

                                if (isDragging) {
                                    hasUserPanned = true
                                    val curZoom = zoom
                                    val curCenterX = lngToTileX(viewLng, curZoom)
                                    val curCenterY = latToTileY(viewLat, curZoom)
                                    val curTilePx = baseTilePx * gestureScale

                                    viewLng = tileXToLng(curCenterX - pan.x / curTilePx, curZoom)
                                        .coerceIn(-179.9, 179.9)
                                    viewLat = tileYToLat(curCenterY - pan.y / curTilePx, curZoom)
                                        .coerceIn(-85.0, 85.0)

                                    if (zoomChange != 1f) {
                                        var nextScale = gestureScale * zoomChange
                                        if (nextScale >= 1.65f && zoom < MAX_ZOOM) {
                                            zoom += 1
                                            nextScale /= 2f
                                        } else if (nextScale <= 0.65f && zoom > MIN_ZOOM) {
                                            zoom -= 1
                                            nextScale *= 2f
                                        }
                                        gestureScale = when {
                                            zoom >= MAX_ZOOM -> nextScale.coerceIn(0.8f, 1.35f)
                                            zoom <= MIN_ZOOM -> nextScale.coerceIn(0.8f, 1.35f)
                                            else -> nextScale.coerceIn(0.6f, 1.7f)
                                        }
                                    }

                                    event.changes.forEach { change ->
                                        if (change.positionChanged()) {
                                            change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            if (!isDragging && !isPickingHome && !isZonePickerMode) {
                                val sizeNow = currentMapSize
                                if (sizeNow.width > 0 && sizeNow.height > 0) {
                                    val curZoom = zoom
                                    val curTilePx = baseTilePx * gestureScale
                                    val curCx = sizeNow.width / 2f
                                    val curCy = sizeNow.height / 2f
                                    val cX = lngToTileX(viewLng, curZoom)
                                    val cY = latToTileY(viewLat, curZoom)
                                    val hit = currentMapPins.firstOrNull { pin ->
                                        val px = curCx + ((lngToTileX(pin.lng, curZoom) - cX) * curTilePx).toFloat()
                                        val py = curCy + ((latToTileY(pin.lat, curZoom) - cY) * curTilePx).toFloat()
                                        val hitPx = with(density) {
                                            if (pin.isAlert && pin.isOpen) 40.dp.toPx().toDouble() else 28.dp.toPx().toDouble()
                                        }
                                        hypot((downPos.x - px).toDouble(), (downPos.y - py).toDouble()) <= hitPx
                                    }
                                    currentOnSelectPin(hit)
                                }
                            }
                        }
                    }
            ) {
                for (tx in minTx..maxTx) {
                    val wrappedTx = ((tx % maxTiles) + maxTiles) % maxTiles
                    for (ty in minTy..maxTy) {
                        if (ty < 0 || ty >= maxTiles) continue
                        val leftPx = (cx + (tx - centerWorldX) * tilePx).roundToInt()
                        val topPx = (cy + (ty - centerWorldY) * tilePx).roundToInt()
                        val (primaryUrl, fallbackUrl) = buildTileUrls(tileStyle, zoom, wrappedTx, ty)

                        key(tileStyle, zoom, wrappedTx, ty) {
                            var useFallback by remember(primaryUrl) { mutableStateOf(false) }
                            val activeUrl = if (useFallback) fallbackUrl else primaryUrl
                            val request = remember(activeUrl) {
                                ImageRequest.Builder(context)
                                    .data(activeUrl)
                                    .addHeader("User-Agent", "RedActivaAndroid/1.0 (com.aistudio.redactiva.mqtbrx)")
                                    .bitmapConfig(Bitmap.Config.RGB_565)
                                    .allowRgb565(true)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = request,
                                imageLoader = tileImageLoader,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                onError = {
                                    if (!useFallback) {
                                        useFallback = true
                                    }
                                },
                                modifier = Modifier
                                    .offset { IntOffset(leftPx, topPx) }
                                    .size(tileSizeDp)
                            )
                        }
                    }
                }

                // Capa vectorial encima: zona habitual en edición O semáforo del barrio, anillo de 5 cuadras (550m), pines y mira de ajuste
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val activeCenterLat = if (isPickingHome || isZonePickerMode) viewLat else homeLat
                    val metersPerTile = EARTH_CIRCUMFERENCE_METERS * cos(Math.toRadians(activeCenterLat)) / maxTiles
                    val pxPerMeter = (tilePx / metersPerTile).toFloat()

                    if (isZonePickerMode) {
                        val zoneRadiusPx = ((zonePickerRadiusMeters ?: 180.0).toFloat() * pxPerMeter).coerceAtLeast(18f)
                        val centerPos = Offset(cx, cy)
                        drawCircle(
                            color = SafeEmerald.copy(alpha = 0.16f),
                            radius = zoneRadiusPx,
                            center = centerPos
                        )
                        drawCircle(
                            color = NightCanvas.copy(alpha = 0.80f),
                            radius = zoneRadiusPx,
                            center = centerPos,
                            style = Stroke(width = 3.2.dp.toPx())
                        )
                        drawCircle(
                            color = SafeEmerald,
                            radius = zoneRadiusPx,
                            center = centerPos,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                        val crossRadius = 16.dp.toPx()
                        drawLine(
                            color = NightCanvas,
                            start = Offset(cx - crossRadius, cy),
                            end = Offset(cx + crossRadius, cy),
                            strokeWidth = 3.6.dp.toPx()
                        )
                        drawLine(
                            color = NightCanvas,
                            start = Offset(cx, cy - crossRadius),
                            end = Offset(cx, cy + crossRadius),
                            strokeWidth = 3.6.dp.toPx()
                        )
                        drawLine(
                            color = SafeEmerald,
                            start = Offset(cx - crossRadius, cy),
                            end = Offset(cx + crossRadius, cy),
                            strokeWidth = 1.8.dp.toPx()
                        )
                        drawLine(
                            color = SafeEmerald,
                            start = Offset(cx, cy - crossRadius),
                            end = Offset(cx, cy + crossRadius),
                            strokeWidth = 1.8.dp.toPx()
                        )
                        drawCircle(color = SafeEmerald, radius = 4.5.dp.toPx(), center = centerPos)
                    } else {
                        val ringCenter = if (isPickingHome) {
                            Offset(cx, cy)
                        } else {
                            val homeX = cx + ((lngToTileX(homeLng, zoom) - centerWorldX) * tilePx).toFloat()
                            val homeY = cy + ((latToTileY(homeLat, zoom) - centerWorldY) * tilePx).toFloat()
                            Offset(homeX, homeY)
                        }

                        // Halo del semáforo barrial
                        val zoneColor = when (trafficLightStatus) {
                            TrafficLightStatus.GREEN -> SafeEmerald
                            TrafficLightStatus.ORANGE -> CautionAmber
                            TrafficLightStatus.RED -> PanicCrimson
                        }
                        val barrioGlowRadius = (1100f * pxPerMeter).coerceAtLeast(18f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(zoneColor.copy(alpha = 0.16f), Color.Transparent),
                                center = ringCenter,
                                radius = barrioGlowRadius
                            ),
                            center = ringCenter,
                            radius = barrioGlowRadius
                        )

                        // Anillo geográfico destacado de 5 cuadras a la redonda (~550m)
                        val radius5BlocksPx = (PANIC_RADIUS_METERS.toFloat() * pxPerMeter).coerceAtLeast(12f)
                        drawCircle(
                            color = (if (isPickingHome) SafeEmerald else CivicSky).copy(alpha = 0.11f),
                            radius = radius5BlocksPx,
                            center = ringCenter
                        )
                        drawCircle(
                            color = NightCanvas.copy(alpha = 0.78f),
                            radius = radius5BlocksPx,
                            center = ringCenter,
                            style = Stroke(
                                width = 5.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                            )
                        )
                        drawCircle(
                            color = if (isPickingHome) SafeEmerald else CivicSky,
                            radius = radius5BlocksPx,
                            center = ringCenter,
                            style = Stroke(
                                width = 2.8f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                            )
                        )

                        // Línea de recorrido compartido ("Voy en camino") entre origen y destino
                        if (routePathPoints.size >= 2) {
                            val offsets = routePathPoints.map { (rLat, rLng) ->
                                val rx = cx + ((lngToTileX(rLng, zoom) - centerWorldX) * tilePx).toFloat()
                                val ry = cy + ((latToTileY(rLat, zoom) - centerWorldY) * tilePx).toFloat()
                                Offset(rx, ry)
                            }
                            for (idx in 0 until offsets.lastIndex) {
                                drawLine(
                                    color = NightCanvas.copy(alpha = 0.86f),
                                    start = offsets[idx],
                                    end = offsets[idx + 1],
                                    strokeWidth = 6.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = SafeEmerald,
                                    start = offsets[idx],
                                    end = offsets[idx + 1],
                                    strokeWidth = 3.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
                                )
                            }
                            val targetPos = offsets.last()
                            drawCircle(
                                color = CivicSky.copy(alpha = 0.25f),
                                radius = 22.dp.toPx() * pulseFactor,
                                center = targetPos
                            )
                            drawCircle(
                                color = NightCanvas,
                                radius = 9.dp.toPx(),
                                center = targetPos
                            )
                            drawCircle(
                                color = CivicSky,
                                radius = 6.5.dp.toPx(),
                                center = targetPos
                            )
                        }

                        // Pines de alertas (rojo pulsante ampliado), reportes y recorrido en vivo
                        mapPins.forEach { pin ->
                            val px = cx + ((lngToTileX(pin.lng, zoom) - centerWorldX) * tilePx).toFloat()
                            val py = cy + ((latToTileY(pin.lat, zoom) - centerWorldY) * tilePx).toFloat()
                            val pos = Offset(px, py)

                            val pinColor = when {
                                pin.isWalkLive -> SafeEmerald
                                pin.isAlert && pin.isOpen -> PanicCrimson
                                pin.isAlert -> CautionAmber
                                pin.isOpen -> CautionAmber
                                else -> SafeEmerald
                            }
                            if (pin.isAlert && pin.isOpen) {
                                drawCircle(
                                    color = PanicCrimson.copy(alpha = 0.24f),
                                    radius = 44.dp.toPx() * pulseFactor,
                                    center = pos
                                )
                                drawCircle(
                                    color = PanicCrimson.copy(alpha = (1.52f - pulseFactor).coerceIn(0.18f, 0.85f)),
                                    radius = 31.dp.toPx() * pulseFactor,
                                    center = pos,
                                    style = Stroke(width = 3.2.dp.toPx())
                                )
                                drawCircle(
                                    color = NightCanvas.copy(alpha = 0.92f),
                                    radius = 17.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = PanicCrimson,
                                    radius = 14.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 5.5.dp.toPx(),
                                    center = pos
                                )
                            } else if (pin.isWalkLive) {
                                drawCircle(
                                    color = SafeEmerald.copy(alpha = 0.28f),
                                    radius = 24.dp.toPx() * pulseFactor,
                                    center = pos
                                )
                                drawCircle(
                                    color = NightCanvas.copy(alpha = 0.88f),
                                    radius = 12.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = SafeEmerald,
                                    radius = 9.5.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 3.5.dp.toPx(),
                                    center = pos
                                )
                            } else {
                                drawCircle(
                                    color = NightCanvas.copy(alpha = 0.88f),
                                    radius = 10.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = pinColor,
                                    radius = 7.5.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.8.dp.toPx(),
                                    center = pos
                                )
                            }
                        }

                        // Punto en tiempo real del GPS del teléfono (para comparar contra tu domicilio guardado)
                        if (liveGpsLat != null && liveGpsLng != null) {
                            val gpsX = cx + ((lngToTileX(liveGpsLng, zoom) - centerWorldX) * tilePx).toFloat()
                            val gpsY = cy + ((latToTileY(liveGpsLat, zoom) - centerWorldY) * tilePx).toFloat()
                            val gpsPos = Offset(gpsX, gpsY)
                            val gpsAccPx = ((liveGpsAccuracyMeters ?: 25f) * pxPerMeter).coerceIn(14f, 120f)
                            drawCircle(
                                color = SafeEmerald.copy(alpha = 0.14f),
                                radius = gpsAccPx,
                                center = gpsPos
                            )
                            drawCircle(
                                color = SafeEmerald.copy(alpha = 0.30f),
                                radius = 14.dp.toPx() * pulseFactor,
                                center = gpsPos
                            )
                            drawCircle(color = NightCanvas, radius = 7.5.dp.toPx(), center = gpsPos)
                            drawCircle(color = SafeEmerald, radius = 5.5.dp.toPx(), center = gpsPos)
                        }

                        // Pin de Mi Domicilio o mira de precisión para ubicar tu casa exacta
                        if (isPickingHome) {
                            val crossRadius = 22f
                            drawLine(
                                color = NightCanvas,
                                start = Offset(cx - crossRadius, cy),
                                end = Offset(cx + crossRadius, cy),
                                strokeWidth = 5f
                            )
                            drawLine(
                                color = NightCanvas,
                                start = Offset(cx, cy - crossRadius),
                                end = Offset(cx, cy + crossRadius),
                                strokeWidth = 5f
                            )
                            drawLine(
                                color = SafeEmerald,
                                start = Offset(cx - crossRadius, cy),
                                end = Offset(cx + crossRadius, cy),
                                strokeWidth = 2.5f
                            )
                            drawLine(
                                color = SafeEmerald,
                                start = Offset(cx, cy - crossRadius),
                                end = Offset(cx, cy + crossRadius),
                                strokeWidth = 2.5f
                            )
                            drawCircle(color = SafeEmerald, radius = 6f, center = Offset(cx, cy))
                        } else {
                            drawCircle(color = CivicSky.copy(alpha = 0.28f), radius = 16.dp.toPx(), center = ringCenter)
                            drawCircle(color = NightCanvas, radius = 8.5.dp.toPx(), center = ringCenter)
                            drawCircle(color = CivicSky, radius = 6.5.dp.toPx(), center = ringCenter)
                            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = ringCenter)
                        }
                    }
                }
            }
        }

        // Leyenda superior izquierda
        Surface(
            color = (if (isPickingHome || isZonePickerMode) SafeEmerald else NightCanvas)
                .copy(alpha = if (isPickingHome || isZonePickerMode) 0.94f else 0.86f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = when {
                    isZonePickerMode -> "Mové el mapa para ubicar la zona (${zonePickerRadiusMeters?.toInt() ?: 180} m)"
                    isPickingHome -> "Deslizá hasta tu casa o esquina y guardá"
                    else -> "Argentina · $barrioName · Anillo 5 cuadras (550m)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isPickingHome || isZonePickerMode) NightCanvas else Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Barra de confirmación cuando está ajustando el domicilio en el mapa
        if (isPickingHome) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        isPickingHome = false
                        hasUserPanned = false
                        viewLat = homeLat
                        viewLng = homeLng
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = NightCanvas.copy(alpha = 0.92f),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cancelar", maxLines = 1)
                }
                if (liveGpsLat != null && liveGpsLng != null) {
                    OutlinedButton(
                        onClick = {
                            viewLat = liveGpsLat
                            viewLng = liveGpsLng
                            zoom = 17
                            gestureScale = 1f
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = NightCanvas.copy(alpha = 0.92f),
                            contentColor = CivicSky
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ir a GPS", maxLines = 1)
                    }
                } else if (onRequestLiveGps != null) {
                    OutlinedButton(
                        onClick = onRequestLiveGps,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = NightCanvas.copy(alpha = 0.92f),
                            contentColor = CivicSky
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GPS", maxLines = 1)
                    }
                }
                Button(
                    onClick = {
                        onSaveHomeLocation(viewLat, viewLng)
                        isPickingHome = false
                        hasUserPanned = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafeEmerald,
                        contentColor = NightCanvas
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Fijar casa", maxLines = 1)
                }
            }
        } else if (!isZonePickerMode && (hasUserPanned || zoom != DEFAULT_ZOOM) && selectedPin == null) {
            Surface(
                color = NightCanvas.copy(alpha = 0.9f),
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    hasUserPanned = false
                    viewLat = homeLat
                    viewLng = homeLng
                    zoom = DEFAULT_ZOOM
                    gestureScale = 1f
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .border(1.dp, CivicSky.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = null,
                        tint = CivicSky,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Volver a mis 5 cuadras",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Atribución compacta del mapa base
        if (selectedPin == null && !isPickingHome) {
            Surface(
                color = NightCanvas.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = if (tileStyle == StreetTileStyle.OSM_STREETS) "© OpenStreetMap" else "© Esri · ${tileStyle.label}",
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Controles limpios: 3 botones principales en vista integrada y todos visibles en pantalla completa
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = NightCanvas.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (onToggleFullscreen != null) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.CloseFullscreen else Icons.Filled.OpenInFull,
                                contentDescription = if (isFullscreen) "Salir de pantalla completa" else "Ampliar mapa",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            hasUserPanned = false
                            viewLat = homeLat
                            viewLng = homeLng
                            zoom = if (isZonePickerMode) 16 else DEFAULT_ZOOM
                            gestureScale = 1f
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Centrar mapa", tint = CivicSky)
                    }
                    if (!isFullscreen) {
                        IconButton(
                            onClick = { showExtraControls = !showExtraControls },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (showExtraControls) Icons.Filled.Close else Icons.Filled.Tune,
                                contentDescription = if (showExtraControls) "Ocultar opciones del mapa" else "Más opciones del mapa",
                                tint = if (showExtraControls) SafeEmerald else Color.White
                            )
                        }
                    }
                    AnimatedVisibility(visible = isFullscreen || showExtraControls) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    if (zoom < MAX_ZOOM) {
                                        zoom += 1
                                        gestureScale = 1f
                                    }
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Acercar mapa", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    if (zoom > MIN_ZOOM) {
                                        zoom -= 1
                                        gestureScale = 1f
                                    }
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Alejar mapa", tint = Color.White)
                            }
                            if (showHomePickerButton && !isZonePickerMode) {
                                IconButton(
                                    onClick = {
                                        onSelectPin(null)
                                        isPickingHome = !isPickingHome
                                        if (isPickingHome && zoom < 16) {
                                            zoom = 16
                                            gestureScale = 1f
                                        }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.EditLocationAlt,
                                        contentDescription = "Corregir ubicación de mi casa en el mapa",
                                        tint = if (isPickingHome) SafeEmerald else Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    tileStyle = when (tileStyle) {
                                        StreetTileStyle.ESRI_STREETS -> StreetTileStyle.OSM_STREETS
                                        StreetTileStyle.OSM_STREETS -> StreetTileStyle.ESRI_SATELLITE
                                        StreetTileStyle.ESRI_SATELLITE -> StreetTileStyle.ESRI_STREETS
                                    }
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Layers,
                                    contentDescription = "Cambiar tipo de mapa",
                                    tint = when (tileStyle) {
                                        StreetTileStyle.ESRI_STREETS -> SafeEmerald
                                        StreetTileStyle.OSM_STREETS -> CivicSky
                                        StreetTileStyle.ESRI_SATELLITE -> CautionAmber
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chip inferior al tocar un pin
        selectedPin?.let { pin ->
            if (!isPickingHome) {
                val dist = GeoUtils.distanceMeters(homeLat, homeLng, pin.lat, pin.lng)
                Surface(
                    color = NightCanvas.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp)
                        .border(1.dp, NightOutline, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${pin.title} · ${GeoUtils.formatDistanceAndBlocks(dist)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pin.isAlert) PanicCrimson else CautionAmber
                            )
                            Text(
                                text = pin.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        if (pin.alertRef != null) {
                            TextButton(onClick = { onOpenAlert(pin.alertRef) }) {
                                Text("Abrir")
                            }
                        } else {
                            TextButton(onClick = { onOpenExternalMap(pin) }) {
                                Text("Maps")
                            }
                        }
                    }
                }
            }
        }
    }
}
