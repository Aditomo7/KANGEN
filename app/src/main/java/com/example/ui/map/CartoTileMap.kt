package com.example.ui.map

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.CouplePlace
import com.example.data.PlaceCategory
import com.example.domain.CameraTarget
import com.example.domain.GeoPoint
import com.example.domain.GeoUtils
import com.example.ui.components.KangenFloatingStatusPill
import com.example.ui.map.WorldMapBasemap.drawGeographicBasemap
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FreshMint
import com.example.ui.theme.FreshMintDeep
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.TangerineCoral
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MapStyleMode(val displayName: String, val shortLabel: String) {
    VOYAGER_SUNNY("Peta Jalan", "Jalan"),
    SATELLITE("Satelit", "Satelit"),
    OSM_CLASSIC("OSM Detail", "OSM"),
    ATLAS_VECTOR("Atlas Kangen", "Atlas")
}

data class MapPartnerPin(
    val label: String,
    val statusText: String? = null,
    val point: GeoPoint,
    val accuracyMeters: Double?,
    val accentColor: Color,
    val isPartner: Boolean
)

/**
 * Application-scoped resilient raster tile downloader with HTTP/1.1 compatibility,
 * disk + memory LRU cache (220 tiles), automatic Dark Mode cartography, satellite imagery,
 * timed failure recovery, and multi-provider automatic fallback.
 */
private object ResilientTileStore {
    private const val TAG = "KangenMapTiles"
    private const val RETRY_COOLDOWN_MS = 15_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val bitmaps = LruCache<String, ImageBitmap>(220)
    val inFlight: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    val failedAt = ConcurrentHashMap<String, Long>()

    private val _tileVersion = MutableStateFlow(0)
    val tileVersion = _tileVersion.asStateFlow()

    private val _activeFetches = MutableStateFlow(0)
    val activeFetches = _activeFetches.asStateFlow()

    @Volatile
    private var cachedClient: OkHttpClient? = null

    fun client(context: Context): OkHttpClient {
        return cachedClient ?: synchronized(this) {
            cachedClient ?: OkHttpClient.Builder()
                .cache(Cache(File(context.applicationContext.cacheDir, "kangen_map_tiles_v3"), 48L * 1024 * 1024))
                .protocols(listOf(Protocol.HTTP_1_1))
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
                .also { cachedClient = it }
        }
    }

    fun cacheKey(style: MapStyleMode, isDark: Boolean, z: Int, x: Int, y: Int): String {
        val themeTag = if (style == MapStyleMode.VOYAGER_SUNNY && isDark) "DARK" else "STD"
        return "${style.name}_${themeTag}_$z/$x/$y"
    }

    private fun candidateUrls(style: MapStyleMode, isDark: Boolean, z: Int, x: Int, y: Int): List<String> {
        val sub = listOf("a", "b", "c", "d")[((x + y) and 3)]
        val cartoVoyager2x = "https://$sub.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y@2x.png"
        val cartoDark2x = "https://$sub.basemaps.cartocdn.com/dark_all/$z/$x/$y@2x.png"
        val cartoDark1x = "https://$sub.basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
        val arcGisStreet = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$z/$y/$x"
        val arcGisDark = "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/$z/$y/$x"
        val arcGisSatellite = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
        val osmStandard = "https://tile.openstreetmap.org/$z/$x/$y.png"
        val osmDe = "https://tile.openstreetmap.de/$z/$x/$y.png"

        return when (style) {
            MapStyleMode.VOYAGER_SUNNY -> if (isDark) {
                listOf(cartoDark2x, cartoDark1x, arcGisDark, cartoVoyager2x)
            } else {
                listOf(cartoVoyager2x, arcGisStreet, osmStandard, osmDe)
            }
            MapStyleMode.SATELLITE -> listOf(arcGisSatellite, cartoVoyager2x, osmStandard)
            MapStyleMode.OSM_CLASSIC -> listOf(osmStandard, osmDe, cartoVoyager2x, arcGisStreet)
            MapStyleMode.ATLAS_VECTOR -> emptyList()
        }
    }

    fun requestTile(context: Context, style: MapStyleMode, isDark: Boolean, z: Int, x: Int, y: Int) {
        if (style == MapStyleMode.ATLAS_VECTOR) return
        val key = cacheKey(style, isDark, z, x, y)
        if (bitmaps.get(key) != null) return
        val prevFail = failedAt[key]
        if (prevFail != null && System.currentTimeMillis() - prevFail < RETRY_COOLDOWN_MS) return
        if (!inFlight.add(key)) return
        _activeFetches.update { it + 1 }

        val http = client(context)
        val urls = candidateUrls(style, isDark, z, x, y)

        scope.launch {
            var decoded: ImageBitmap? = null
            try {
                for (url in urls) {
                    try {
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) KANGEN/1.1")
                            .header("Accept", "image/png,image/jpeg,image/webp,image/*;q=0.8")
                            .build()
                        http.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val bytes = resp.body?.bytes()
                                if (bytes != null && bytes.size > 100) {
                                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    if (bmp != null) {
                                        decoded = bmp.asImageBitmap()
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Tile fallback for $url: ${e.message}")
                    }
                    if (decoded != null) break
                }
            } finally {
                if (decoded != null) {
                    bitmaps.put(key, decoded!!)
                    failedAt.remove(key)
                } else {
                    failedAt[key] = System.currentTimeMillis()
                }
                inFlight.remove(key)
                _activeFetches.update { (it - 1).coerceAtLeast(0) }
                _tileVersion.update { it + 1 }
            }
        }
    }
}

fun placeCategoryColor(category: String): Color = when (category) {
    PlaceCategory.FIRST_MET -> SunnyYellow
    PlaceCategory.FAVORITE -> TangerineCoral
    PlaceCategory.WISHLIST -> SkyCerulean
    PlaceCategory.ARRIVAL_ZONE -> FreshMint
    else -> TangerineCoral
}

@Composable
fun CartoTileMap(
    cameraTarget: CameraTarget,
    cameraCommandId: Int,
    zoomStepDelta: Float,
    zoomStepCommandId: Int,
    styleMode: MapStyleMode,
    selfPin: MapPartnerPin?,
    partnerPin: MapPartnerPin?,
    savedPlaces: List<CouplePlace> = emptyList(),
    selectedPlaceId: String? = null,
    onPlaceSelected: ((CouplePlace?) -> Unit)? = null,
    onPinSelected: ((isPartner: Boolean) -> Unit)? = null,
    onMapLongPress: ((GeoPoint) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val isDark = p.isDark
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tileVersion by ResilientTileStore.tileVersion.collectAsState()
    val activeFetches by ResilientTileStore.activeFetches.collectAsState()

    var centerLat by remember { mutableDoubleStateOf(cameraTarget.center.lat) }
    var centerLon by remember { mutableDoubleStateOf(cameraTarget.center.lon) }
    var zoom by remember { mutableFloatStateOf(cameraTarget.zoom) }

    val flyProgress = remember { Animatable(1f) }
    val zoomAnim = remember { Animatable(cameraTarget.zoom) }

    // Smooth animated fly-to glide whenever cameraCommandId increments
    LaunchedEffect(cameraCommandId) {
        if (cameraCommandId > 0) {
            val startLat = centerLat
            val startLon = centerLon
            val startZoom = zoom
            val endLat = cameraTarget.center.lat
            val endLon = cameraTarget.center.lon
            val endZoom = cameraTarget.zoom.coerceIn(2.5f, 18.0f)

            flyProgress.snapTo(0f)
            flyProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            ) {
                val t = value.toDouble()
                centerLat = startLat + (endLat - startLat) * t
                centerLon = startLon + (endLon - startLon) * t
                zoom = (startZoom + (endZoom - startZoom) * value).coerceIn(2.5f, 18.0f)
            }
        }
    }

    // Smooth zoom step glide for +/- buttons
    LaunchedEffect(zoomStepCommandId) {
        if (zoomStepCommandId > 0) {
            val startZ = zoom
            val endZ = (zoom + zoomStepDelta).coerceIn(2.5f, 18.0f)
            zoomAnim.snapTo(startZ)
            zoomAnim.animateTo(
                targetValue = endZ,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            ) {
                zoom = value
            }
        }
    }

    val latestPlaces by rememberUpdatedState(savedPlaces)
    val latestSelfPin by rememberUpdatedState(selfPin)
    val latestPartnerPin by rememberUpdatedState(partnerPin)
    val latestOnPlaceSelected by rememberUpdatedState(onPlaceSelected)
    val latestOnPinSelected by rememberUpdatedState(onPinSelected)
    val latestOnMapLongPress by rememberUpdatedState(onMapLongPress)

    val infiniteTransition = rememberInfiniteTransition(label = "sunny_map_anim")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val bobAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_bob"
    )
    val planeT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arc_plane"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(WorldMapBasemap.oceanBackground(isDark))
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val baseTilePx = with(density) { 180.dp.toPx() }.coerceAtLeast(256f)
        val hitThresholdPx = with(density) { 38.dp.toPx() }

        val intZoom = floor(zoom).toInt().coerceIn(2, 18)
        val tileScaleFactor = 2.0.pow((zoom - intZoom).toDouble())
        val renderedTileSizePx = baseTilePx.toDouble() * tileScaleFactor
        val maxTilesPerAxis = 1 shl intZoom

        val (centerWorldX, centerWorldY) = GeoUtils.latLonToWorldPixel(
            lat = centerLat,
            lon = centerLon,
            zoom = zoom.toDouble(),
            tileSize = baseTilePx.toDouble()
        )
        val topLeftWorldX = centerWorldX - widthPx / 2.0
        val topLeftWorldY = centerWorldY - heightPx / 2.0

        val minTileX = floor(topLeftWorldX / renderedTileSizePx).toInt() - 1
        val maxTileX = floor((topLeftWorldX + widthPx) / renderedTileSizePx).toInt() + 1
        val minTileY = floor(topLeftWorldY / renderedTileSizePx).toInt().coerceAtLeast(0)
        val maxTileY = floor((topLeftWorldY + heightPx) / renderedTileSizePx).toInt()
            .coerceAtMost(maxTilesPerAxis - 1)

        LaunchedEffect(intZoom, minTileX, maxTileX, minTileY, maxTileY, styleMode, isDark) {
            if (styleMode != MapStyleMode.ATLAS_VECTOR && widthPx > 0f && heightPx > 0f) {
                for (ty in minTileY..maxTileY) {
                    for (tx in minTileX..maxTileX) {
                        val wrappedX = ((tx % maxTilesPerAxis) + maxTilesPerAxis) % maxTilesPerAxis
                        ResilientTileStore.requestTile(
                            context = context,
                            style = styleMode,
                            isDark = isDark,
                            z = intZoom,
                            x = wrappedX,
                            y = ty
                        )
                    }
                }
            }
        }

        var visibleRasterTiles = 0
        if (tileVersion >= 0 && styleMode != MapStyleMode.ATLAS_VECTOR && widthPx > 0f && heightPx > 0f) {
            for (ty in minTileY..maxTileY) {
                for (tx in minTileX..maxTileX) {
                    val wrappedX = ((tx % maxTilesPerAxis) + maxTilesPerAxis) % maxTilesPerAxis
                    val key = ResilientTileStore.cacheKey(styleMode, isDark, intZoom, wrappedX, ty)
                    if (ResilientTileStore.bitmaps.get(key) != null) visibleRasterTiles++
                }
            }
        }

        fun project(pt: GeoPoint): Offset {
            val (px, py) = GeoUtils.latLonToWorldPixel(
                lat = pt.lat,
                lon = pt.lon,
                zoom = zoom.toDouble(),
                tileSize = baseTilePx.toDouble()
            )
            return Offset(
                x = (px - topLeftWorldX).toFloat(),
                y = (py - topLeftWorldY).toFloat()
            )
        }

        val selfScreen = selfPin?.let { project(it.point) }
        val partnerScreen = partnerPin?.let { project(it.point) }
        val placeScreens = savedPlaces.map { it to project(GeoPoint(it.latitude, it.longitude)) }

        // Compute dynamic scale bar length & readable metric label
        val mpp = GeoUtils.metersPerPixel(centerLat, zoom.toDouble()) * (256.0 / baseTilePx)
        val scaleTargetPx = with(density) { 86.dp.toPx() }.toDouble()
        val rawMeters = (mpp * scaleTargetPx).coerceAtLeast(10.0)
        val niceMeters = remember(rawMeters) { niceRoundMeters(rawMeters) }
        val scaleBarDp = with(density) { (niceMeters / mpp).toFloat().coerceIn(32f, 130f).toDp() }
        val scaleLabel = remember(niceMeters) {
            if (niceMeters >= 1000.0) "${(niceMeters / 1000.0).roundToInt()} km" else "${niceMeters.roundToInt()} m"
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(baseTilePx) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                        val oldZoom = zoom.toDouble()
                        val (cwx, cwy) = GeoUtils.latLonToWorldPixel(
                            lat = centerLat,
                            lon = centerLon,
                            zoom = oldZoom,
                            tileSize = baseTilePx.toDouble()
                        )
                        val oldTopLeftX = cwx - size.width / 2.0
                        val oldTopLeftY = cwy - size.height / 2.0

                        // Anchor pinch zoom to the actual finger centroid!
                        val anchorGeo = GeoUtils.worldPixelToLatLon(
                            px = oldTopLeftX + centroid.x,
                            py = oldTopLeftY + centroid.y,
                            zoom = oldZoom,
                            tileSize = baseTilePx.toDouble()
                        )

                        val newZoom = if (gestureZoom != 1f) {
                            val deltaZoom = ln(gestureZoom.toDouble()) / ln(2.0)
                            (zoom + deltaZoom.toFloat()).coerceIn(2.5f, 18.0f)
                        } else {
                            zoom
                        }

                        val (anchorNewX, anchorNewY) = GeoUtils.latLonToWorldPixel(
                            lat = anchorGeo.lat,
                            lon = anchorGeo.lon,
                            zoom = newZoom.toDouble(),
                            tileSize = baseTilePx.toDouble()
                        )
                        val newCenterWorldX = anchorNewX - (centroid.x - size.width / 2.0) - pan.x
                        val newCenterWorldY = anchorNewY - (centroid.y - size.height / 2.0) - pan.y

                        val newCenter = GeoUtils.worldPixelToLatLon(
                            px = newCenterWorldX,
                            py = newCenterWorldY,
                            zoom = newZoom.toDouble(),
                            tileSize = baseTilePx.toDouble()
                        )
                        centerLat = newCenter.lat
                        centerLon = newCenter.lon
                        zoom = newZoom
                    }
                }
                .pointerInput(baseTilePx) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val currentZoom = zoom.toDouble()
                            val (cwx, cwy) = GeoUtils.latLonToWorldPixel(
                                lat = centerLat,
                                lon = centerLon,
                                zoom = currentZoom,
                                tileSize = baseTilePx.toDouble()
                            )
                            val tlx = cwx - size.width / 2.0
                            val tly = cwy - size.height / 2.0

                            // 1. Check partner pin or self pin tap first
                            val partnerHit = latestPartnerPin?.let { pin ->
                                val (px, py) = GeoUtils.latLonToWorldPixel(
                                    pin.point.lat, pin.point.lon, currentZoom, baseTilePx.toDouble()
                                )
                                hypot((px - tlx) - tapOffset.x, (py - tly) - tapOffset.y) <= hitThresholdPx
                            } == true
                            if (partnerHit) {
                                latestOnPlaceSelected?.invoke(null)
                                latestOnPinSelected?.invoke(true)
                                return@detectTapGestures
                            }

                            val selfHit = latestSelfPin?.let { pin ->
                                val (px, py) = GeoUtils.latLonToWorldPixel(
                                    pin.point.lat, pin.point.lon, currentZoom, baseTilePx.toDouble()
                                )
                                hypot((px - tlx) - tapOffset.x, (py - tly) - tapOffset.y) <= hitThresholdPx
                            } == true
                            if (selfHit) {
                                latestOnPlaceSelected?.invoke(null)
                                latestOnPinSelected?.invoke(false)
                                return@detectTapGestures
                            }

                            // 2. Check saved places tap
                            val hit = latestPlaces.minByOrNull { place ->
                                val (px, py) = GeoUtils.latLonToWorldPixel(
                                    lat = place.latitude,
                                    lon = place.longitude,
                                    zoom = currentZoom,
                                    tileSize = baseTilePx.toDouble()
                                )
                                hypot((px - tlx) - tapOffset.x, (py - tly) - tapOffset.y)
                            }?.takeIf { place ->
                                val (px, py) = GeoUtils.latLonToWorldPixel(
                                    lat = place.latitude,
                                    lon = place.longitude,
                                    zoom = currentZoom,
                                    tileSize = baseTilePx.toDouble()
                                )
                                hypot((px - tlx) - tapOffset.x, (py - tly) - tapOffset.y) <= hitThresholdPx
                            }
                            latestOnPlaceSelected?.invoke(hit)
                        },
                        onDoubleTap = { tapOffset ->
                            // Smooth zoom-in anchored toward the double-tapped point!
                            val startZoom = zoom
                            val targetZoom = (zoom + 1.25f).coerceIn(2.5f, 18.0f)
                            val (cwx, cwy) = GeoUtils.latLonToWorldPixel(
                                lat = centerLat,
                                lon = centerLon,
                                zoom = startZoom.toDouble(),
                                tileSize = baseTilePx.toDouble()
                            )
                            val tlx = cwx - size.width / 2.0
                            val tly = cwy - size.height / 2.0
                            val tappedGeo = GeoUtils.worldPixelToLatLon(
                                px = tlx + tapOffset.x,
                                py = tly + tapOffset.y,
                                zoom = startZoom.toDouble(),
                                tileSize = baseTilePx.toDouble()
                            )
                            val startLat = centerLat
                            val startLon = centerLon
                            val endLat = startLat + (tappedGeo.lat - startLat) * 0.55
                            val endLon = startLon + (tappedGeo.lon - startLon) * 0.55
                            scope.launch {
                                flyProgress.snapTo(0f)
                                flyProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                ) {
                                    val t = value.toDouble()
                                    centerLat = startLat + (endLat - startLat) * t
                                    centerLon = startLon + (endLon - startLon) * t
                                    zoom = startZoom + (targetZoom - startZoom) * value
                                }
                            }
                        },
                        onLongPress = { offset ->
                            val currentZoom = zoom.toDouble()
                            val (cwx, cwy) = GeoUtils.latLonToWorldPixel(
                                lat = centerLat,
                                lon = centerLon,
                                zoom = currentZoom,
                                tileSize = baseTilePx.toDouble()
                            )
                            val tlx = cwx - size.width / 2.0
                            val tly = cwy - size.height / 2.0
                            val pt = GeoUtils.worldPixelToLatLon(
                                px = tlx + offset.x,
                                py = tly + offset.y,
                                zoom = currentZoom,
                                tileSize = baseTilePx.toDouble()
                            )
                            latestOnMapLongPress?.invoke(pt)
                        }
                    )
                }
        ) {
            val rev = tileVersion
            if (rev < 0) return@Canvas

            // 1. Instant real-coordinate vector geographic atlas (Day & Night aware on Frame 0!)
            drawGeographicBasemap(
                zoom = zoom,
                isDark = isDark,
                project = ::project
            )

            // 2. High-detail raster tiles with zero-flicker parent-tile fallback while zooming
            if (styleMode != MapStyleMode.ATLAS_VECTOR) {
                val drawTilePx = renderedTileSizePx.roundToInt() + 1
                for (ty in minTileY..maxTileY) {
                    for (tx in minTileX..maxTileX) {
                        val wrappedX = ((tx % maxTilesPerAxis) + maxTilesPerAxis) % maxTilesPerAxis
                        val screenX = (tx.toDouble() * renderedTileSizePx - topLeftWorldX).roundToInt()
                        val screenY = (ty.toDouble() * renderedTileSizePx - topLeftWorldY).roundToInt()
                        val key = ResilientTileStore.cacheKey(styleMode, isDark, intZoom, wrappedX, ty)
                        val exactImg = ResilientTileStore.bitmaps.get(key)
                        if (exactImg != null) {
                            drawImage(
                                image = exactImg,
                                dstOffset = IntOffset(screenX, screenY),
                                dstSize = IntSize(drawTilePx, drawTilePx)
                            )
                        } else {
                            // Zero-flicker parent tile quadrant fallback (z-1, then z-2)
                            var fallbackDrawn = false
                            for (dz in 1..2) {
                                val pz = intZoom - dz
                                if (pz < 2) break
                                val shift = 1 shl dz
                                val px = wrappedX shr dz
                                val py = ty shr dz
                                val parentKey = ResilientTileStore.cacheKey(styleMode, isDark, pz, px, py)
                                val parentImg = ResilientTileStore.bitmaps.get(parentKey)
                                if (parentImg != null) {
                                    val subW = (parentImg.width / shift).coerceAtLeast(1)
                                    val subH = (parentImg.height / shift).coerceAtLeast(1)
                                    val srcX = (wrappedX % shift) * subW
                                    val srcY = (ty % shift) * subH
                                    drawImage(
                                        image = parentImg,
                                        srcOffset = IntOffset(srcX, srcY),
                                        srcSize = IntSize(subW, subH),
                                        dstOffset = IntOffset(screenX, screenY),
                                        dstSize = IntSize(drawTilePx, drawTilePx)
                                    )
                                    fallbackDrawn = true
                                    break
                                }
                            }
                            if (fallbackDrawn) continue
                        }
                    }
                }
            }

            // 3. Saved Our Places & Arrival Zone Geofence Rings
            placeScreens.forEach { (place, pos) ->
                if (pos.x !in -240f..(size.width + 240f) || pos.y !in -240f..(size.height + 240f)) {
                    return@forEach
                }
                val accent = placeCategoryColor(place.category)
                val isSelected = place.id == selectedPlaceId

                if (place.arrivalAlertEnabled) {
                    val zoneMpp = GeoUtils.metersPerPixel(place.latitude, zoom.toDouble()) * (256.0 / baseTilePx)
                    val ringRadiusPx = (place.radiusMeters / zoneMpp).toFloat().coerceIn(22f, 220f)
                    drawCircle(
                        color = FreshMint.copy(alpha = if (isSelected) 0.24f else 0.14f),
                        radius = ringRadiusPx,
                        center = pos
                    )
                    drawCircle(
                        color = FreshMint.copy(alpha = if (isSelected) 0.90f else 0.60f),
                        radius = ringRadiusPx,
                        center = pos,
                        style = Stroke(
                            width = if (isSelected) 3f else 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }

                if (isSelected) {
                    val haloR = 18f + pulseProgress * 24f
                    drawCircle(
                        color = accent.copy(alpha = (1f - pulseProgress) * 0.58f),
                        radius = haloR,
                        center = pos
                    )
                }

                val pinRadius = if (isSelected) 16.5f else 13f
                val tail = Path().apply {
                    moveTo(pos.x - pinRadius * 0.65f, pos.y + pinRadius * 0.45f)
                    lineTo(pos.x, pos.y + pinRadius * 1.45f)
                    lineTo(pos.x + pinRadius * 0.65f, pos.y + pinRadius * 0.45f)
                    close()
                }
                drawPath(tail, color = CrispWhite)
                drawCircle(color = CrispWhite, radius = pinRadius + 3f, center = pos)
                drawCircle(color = accent, radius = pinRadius, center = pos)

                when (place.category) {
                    PlaceCategory.FIRST_MET -> {
                        val star = Path().apply {
                            val outer = pinRadius * 0.58f
                            val inner = pinRadius * 0.26f
                            for (i in 0 until 10) {
                                val r = if (i % 2 == 0) outer else inner
                                val a = (-PI / 2.0 + i * PI / 5.0).toFloat()
                                val sx = pos.x + cos(a) * r
                                val sy = pos.y + sin(a) * r
                                if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                            }
                            close()
                        }
                        drawPath(star, color = EspressoInk)
                    }
                    PlaceCategory.WISHLIST -> {
                        val diamond = Path().apply {
                            val r = pinRadius * 0.5f
                            moveTo(pos.x, pos.y - r)
                            lineTo(pos.x + r, pos.y)
                            lineTo(pos.x, pos.y + r)
                            lineTo(pos.x - r, pos.y)
                            close()
                        }
                        drawPath(diamond, color = CrispWhite)
                    }
                    PlaceCategory.ARRIVAL_ZONE -> {
                        drawCircle(color = CrispWhite, radius = pinRadius * 0.42f, center = pos)
                        drawCircle(color = FreshMintDeep, radius = pinRadius * 0.2f, center = pos)
                    }
                    else -> {
                        drawCircle(color = CrispWhite, radius = pinRadius * 0.36f, center = pos)
                    }
                }
            }

            // 4. Curved tangerine flight path + gliding paper airplane between active couple pins
            if (selfScreen != null && partnerScreen != null) {
                val midX = (selfScreen.x + partnerScreen.x) / 2f
                val midY = (selfScreen.y + partnerScreen.y) / 2f
                val distPx = hypot(
                    (partnerScreen.x - selfScreen.x).toDouble(),
                    (partnerScreen.y - selfScreen.y).toDouble()
                ).toFloat()
                val arcLift = (distPx * 0.24f).coerceIn(28f, 165f)
                val control = Offset(midX, midY - arcLift)

                val arcPath = Path().apply {
                    moveTo(selfScreen.x, selfScreen.y)
                    quadraticTo(control.x, control.y, partnerScreen.x, partnerScreen.y)
                }

                drawPath(
                    path = arcPath,
                    color = if (isDark) Color(0xFF1A1614).copy(alpha = 0.85f) else CrispWhite.copy(alpha = 0.90f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = arcPath,
                    color = TangerineCoral,
                    style = Stroke(
                        width = 3.8f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )

                val oneMinus = 1f - planeT
                val px = oneMinus * oneMinus * selfScreen.x + 2 * oneMinus * planeT * control.x + planeT * planeT * partnerScreen.x
                val py = oneMinus * oneMinus * selfScreen.y + 2 * oneMinus * planeT * control.y + planeT * planeT * partnerScreen.y
                val dx = 2 * oneMinus * (control.x - selfScreen.x) + 2 * planeT * (partnerScreen.x - control.x)
                val dy = 2 * oneMinus * (control.y - selfScreen.y) + 2 * planeT * (partnerScreen.y - control.y)
                val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

                rotate(degrees = deg, pivot = Offset(px, py)) {
                    val plane = Path().apply {
                        moveTo(px + 13f, py)
                        lineTo(px - 10f, py - 8f)
                        lineTo(px - 6f, py)
                        lineTo(px - 10f, py + 8f)
                        close()
                    }
                    drawPath(plane, color = SunnyYellow)
                    drawPath(plane, color = EspressoInk, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
                }
            }

            // 5. Smiling bobbing pins + GPS accuracy ring
            listOfNotNull(
                selfPin?.let { it to selfScreen },
                partnerPin?.let { it to partnerScreen }
            ).forEach { (pin, pos) ->
                if (pos == null) return@forEach

                pin.accuracyMeters?.let { acc ->
                    val accMpp = GeoUtils.metersPerPixel(pin.point.lat, zoom.toDouble()) * (256.0 / baseTilePx)
                    val radiusPx = (acc / accMpp).toFloat().coerceIn(22f, 180f)
                    drawCircle(
                        color = pin.accentColor.copy(alpha = 0.16f),
                        radius = radiusPx,
                        center = pos
                    )
                    drawCircle(
                        color = pin.accentColor.copy(alpha = 0.50f),
                        radius = radiusPx,
                        center = pos,
                        style = Stroke(width = 2f)
                    )
                }

                val pulseRadius = 16f + (pulseProgress * 30f)
                val pulseAlpha = (1f - pulseProgress) * 0.45f
                drawCircle(
                    color = pin.accentColor.copy(alpha = pulseAlpha),
                    radius = pulseRadius,
                    center = pos
                )

                val bobY = sin(if (pin.isPartner) bobAngle + 1.5f else bobAngle) * 3.5f
                val headCenter = Offset(pos.x, pos.y + bobY)
                drawCircle(color = CrispWhite, radius = 17.5f, center = headCenter)
                drawCircle(color = pin.accentColor, radius = 14f, center = headCenter)
                drawCircle(EspressoInk, radius = 2f, center = Offset(headCenter.x - 4.2f, headCenter.y - 1.5f))
                drawCircle(EspressoInk, radius = 2f, center = Offset(headCenter.x + 4.2f, headCenter.y - 1.5f))
                val smile = Path().apply {
                    moveTo(headCenter.x - 3.8f, headCenter.y + 2.5f)
                    quadraticTo(headCenter.x, headCenter.y + 6f, headCenter.x + 3.8f, headCenter.y + 2.5f)
                }
                drawPath(smile, color = EspressoInk, style = Stroke(width = 1.8f, cap = StrokeCap.Round))
            }
        }

        // City labels when viewing the vector basemap or while satellite has no city labels
        if (styleMode == MapStyleMode.ATLAS_VECTOR || styleMode == MapStyleMode.SATELLITE || visibleRasterTiles == 0) {
            WorldMapBasemap.cities.forEach { city ->
                if (zoom >= city.minZoom) {
                    val pos = project(city.point)
                    if (pos.x in 24f..(widthPx - 64f) && pos.y in 120f..(heightPx - 140f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.offset {
                                IntOffset(
                                    x = (pos.x - 4.dp.toPx()).roundToInt(),
                                    y = (pos.y - 10.dp.toPx()).roundToInt()
                                )
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (city.isPrimary) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (city.isPrimary) p.tangerine else p.mint)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = p.card.copy(alpha = 0.90f),
                                border = BorderStroke(0.8.dp, p.border)
                            ) {
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.ink,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact floating labels for visible Saved Places (Dark Mode aware!)
        placeScreens.forEach { (place, pos) ->
            val isSelected = place.id == selectedPlaceId
            if ((zoom >= 9.5f || isSelected) &&
                pos.x in 16f..(widthPx - 60f) &&
                pos.y in 120f..(heightPx - 140f)
            ) {
                val accent = placeCategoryColor(place.category)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) p.softButter else p.card.copy(alpha = 0.94f),
                    border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, accent),
                    shadowElevation = if (isSelected) 4.dp else 1.dp,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (pos.x - 36.dp.toPx()).roundToInt(),
                            y = (pos.y + 18.dp.toPx()).roundToInt()
                        )
                    }
                ) {
                    Text(
                        text = place.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (place.category == PlaceCategory.FIRST_MET) p.sunnyDeep else p.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Floating name + live status pills above active GPS pins (Dark Mode aware!)
        listOfNotNull(
            selfPin?.let { it to selfScreen },
            partnerPin?.let { it to partnerScreen }
        ).forEach { (pin, pos) ->
            if (pos != null && pos.x in -40f..(widthPx + 40f) && pos.y in -40f..(heightPx + 40f)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (pos.x - 52.dp.toPx()).roundToInt(),
                            y = (pos.y - if (!pin.statusText.isNullOrBlank()) 68.dp.toPx() else 50.dp.toPx()).roundToInt()
                        )
                    }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = p.card.copy(alpha = 0.96f),
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.5.dp, pin.accentColor)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(pin.accentColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = pin.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = p.ink
                            )
                        }
                    }
                    if (!pin.statusText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = p.softButter.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, p.border),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = pin.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Map Scale Bar + Clean Attribution Badge + Live Tile Loader Pill
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 102.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KangenFloatingStatusPill(
                    visible = activeFetches > 0 && styleMode != MapStyleMode.ATLAS_VECTOR,
                    label = "Memuat peta…",
                    accentColor = p.sky
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.card.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(scaleBarDp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(p.ink.copy(alpha = 0.78f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = scaleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.ink
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.card.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, p.border)
                ) {
                    val attrText = when {
                        styleMode == MapStyleMode.SATELLITE && visibleRasterTiles > 0 -> "© Esri World Imagery"
                        visibleRasterTiles > 0 -> "© OpenStreetMap · CARTO"
                        else -> "Atlas KANGEN"
                    }
                    Text(
                        text = attrText,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.mutedInk,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

private fun niceRoundMeters(meters: Double): Double {
    val steps = doubleArrayOf(
        10.0, 20.0, 50.0, 100.0, 200.0, 500.0,
        1_000.0, 2_000.0, 5_000.0, 10_000.0, 20_000.0, 50_000.0,
        100_000.0, 200_000.0, 500_000.0, 1_000_000.0, 2_000_000.0
    )
    return steps.firstOrNull { it >= meters * 0.75 } ?: steps.last()
}
