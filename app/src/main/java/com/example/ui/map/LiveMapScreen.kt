package com.example.ui.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CouplePlace
import com.example.data.CoupleSpace
import com.example.data.PartnerPresence
import com.example.data.PlaceCategory
import com.example.data.UserProfile
import com.example.domain.CameraTarget
import com.example.domain.DeviceLocationFix
import com.example.domain.GeoPoint
import com.example.domain.GeoUtils
import com.example.domain.LocalWeatherInfo
import com.example.domain.LocationSearchResult
import com.example.domain.LocationTracker
import com.example.domain.WeatherConditionKind
import com.example.ui.components.BouncyButton
import com.example.ui.components.KangenBouncingDots
import com.example.ui.components.KangenGpsRadarBadge
import com.example.ui.components.PokeRippleOverlay
import com.example.ui.components.PolaroidPhotoCard
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.TactileCard
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.components.sunnyTextFieldColors
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FreshMint
import com.example.ui.theme.FreshMintDeep
import com.example.ui.theme.FreshMintSoft
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SkyDeep
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SoftButter
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SunnyYellowDeep
import com.example.ui.theme.SunnyYellowSoft
import com.example.ui.theme.TangerineCoral
import com.example.ui.theme.TangerinePressed
import com.example.ui.theme.TangerineSoft
import com.example.ui.theme.WarmCocoaMuted
import com.example.ui.theme.WarmCream
import com.example.ui.theme.WarmSandBorder
import kotlinx.coroutines.delay

private val LIVE_STATUS_PRESETS = listOf(
    "Bekerja",
    "Di jalan",
    "Rindu",
    "Santai",
    "Makan",
    "Istirahat"
)

private val QUICK_POKE_PRESETS = listOf(
    "Lagi kangen",
    "Peluk jauh",
    "Lagi apa?",
    "Semangat ya"
)

@Composable
fun LiveMapScreen(
    currentUserId: String,
    profile: UserProfile?,
    couple: CoupleSpace?,
    presenceList: List<PartnerPresence>,
    placesList: List<CouplePlace>,
    latestDeviceFix: DeviceLocationFix?,
    resolvedAddressLabel: String?,
    isManualPinActive: Boolean,
    locationSearchResults: List<LocationSearchResult>,
    isSearchingLocation: Boolean,
    isBusy: Boolean,
    hasPendingInviteAction: Boolean,
    selfWeather: LocalWeatherInfo? = null,
    partnerWeather: LocalWeatherInfo? = null,
    externalFocusTarget: CameraTarget? = null,
    externalFocusCommandId: Int = 0,
    externalSelectedPlaceId: String? = null,
    onSetLocationSharing: (Boolean) -> Unit,
    onPermissionGranted: () -> Unit,
    onForceRefreshGps: () -> Unit,
    onSearchLocation: (String) -> Unit,
    onClearLocationSearch: () -> Unit,
    onApplyManualPin: (lat: Double, lon: Double, label: String?) -> Unit,
    onAddPlaceQuick: (
        title: String,
        category: String,
        note: String?,
        lat: Double,
        lon: Double,
        arrivalAlertEnabled: Boolean
    ) -> Unit,
    onTogglePlaceArrival: (placeId: String, enabled: Boolean) -> Unit,
    onUpdateLiveStatus: (String?) -> Unit,
    onSendQuickPoke: (String) -> Unit,
    onSendImSafe: (message: String, locationHint: String?) -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var hasLocationPermission by remember {
        mutableStateOf(LocationTracker.hasLocationPermission(context))
    }

    val selfPresence = presenceList.firstOrNull { it.uid == currentUserId }
    val partnerPresence = presenceList.firstOrNull { it.uid != currentUserId }

    val myName = couple?.myName(currentUserId)
        ?: profile?.nickname?.takeIf { it.isNotBlank() }
        ?: "Kamu"
    val partnerName = couple?.partnerName(currentUserId)
        ?: profile?.partnerDraftName?.takeIf { it.isNotBlank() }
        ?: "Pasangan"

    val myStatusText = selfPresence?.statusText ?: profile?.statusText
    val partnerStatusText = partnerPresence?.statusText

    val isSharingActive = if (couple != null) {
        selfPresence?.sharingEnabled == true
    } else {
        profile?.soloSharingEnabled == true
    }

    val selfGeo: GeoPoint? = when {
        isManualPinActive && latestDeviceFix != null ->
            GeoPoint(latestDeviceFix.latitude, latestDeviceFix.longitude)
        couple != null && selfPresence?.hasValidCoordinates() == true ->
            GeoPoint(selfPresence.latitude!!, selfPresence.longitude!!)
        isSharingActive && latestDeviceFix != null ->
            GeoPoint(latestDeviceFix.latitude, latestDeviceFix.longitude)
        else -> null
    }
    val selfAccuracy: Double? = when {
        isManualPinActive -> null
        couple != null && selfPresence?.hasValidCoordinates() == true -> selfPresence.accuracyMeters
        isSharingActive -> latestDeviceFix?.accuracyMeters
        else -> null
    }

    val partnerGeo = if (couple != null && partnerPresence?.hasValidCoordinates() == true) {
        GeoPoint(partnerPresence.latitude!!, partnerPresence.longitude!!)
    } else {
        null
    }

    val isEmulatorDefaultGps = !isManualPinActive &&
        selfGeo != null &&
        LocationTracker.isLikelyEmulatorDefaultGps(selfGeo.lat, selfGeo.lon)

    val selfPin = selfGeo?.let {
        MapPartnerPin(
            label = if (isManualPinActive) "$myName (Pin)" else myName,
            statusText = myStatusText,
            point = it,
            accuracyMeters = selfAccuracy,
            accentColor = SkyCerulean,
            isPartner = false
        )
    }
    val partnerPin = partnerGeo?.let {
        MapPartnerPin(
            label = partnerName,
            statusText = partnerStatusText,
            point = it,
            accuracyMeters = partnerPresence?.accuracyMeters,
            accentColor = TangerineCoral,
            isPartner = true
        )
    }

    val distanceKm = remember(selfGeo, partnerGeo) {
        if (selfGeo != null && partnerGeo != null) {
            GeoUtils.haversineDistanceKm(selfGeo, partnerGeo)
        } else {
            null
        }
    }

    var mapStyle by rememberSaveable { mutableStateOf(MapStyleMode.VOYAGER_SUNNY) }
    var cameraTarget by remember {
        mutableStateOf(CameraTarget(GeoPoint(-6.85, 108.85), 6.4f))
    }
    var cameraCommandId by remember { mutableIntStateOf(0) }
    var zoomStepDelta by remember { mutableFloatStateOf(0f) }
    var zoomStepCommandId by remember { mutableIntStateOf(0) }
    var didInitialCameraFocus by remember { mutableStateOf(false) }

    var selectedPlaceId by remember { mutableStateOf<String?>(null) }
    val selectedPlace = remember(placesList, selectedPlaceId) {
        placesList.firstOrNull { it.id == selectedPlaceId }
    }
    var selectedPinIsPartner by remember { mutableStateOf<Boolean?>(null) }
    var showLayerPicker by remember { mutableStateOf(false) }

    var showSafeDialog by remember { mutableStateOf(false) }
    var safeMessage by rememberSaveable { mutableStateOf("Sudah sampai dengan selamat.") }
    var safeHint by rememberSaveable { mutableStateOf("") }

    var showStatusDialog by remember { mutableStateOf(false) }
    var showPokeDialog by remember { mutableStateOf(false) }
    var longPressedPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var quickPlaceTitle by rememberSaveable { mutableStateOf("") }
    var quickPlaceCategory by rememberSaveable { mutableStateOf(PlaceCategory.FAVORITE) }

    var sparkleTrigger by remember { mutableIntStateOf(0) }
    var pokeRippleTrigger by remember { mutableIntStateOf(0) }

    var showLocationSearchDialog by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val partnerLocalClock = remember(partnerPresence?.timeZoneId, nowMs) {
        GeoUtils.formatLocalClock(partnerPresence?.timeZoneId)
    }
    val partnerTzDiff = remember(partnerPresence?.timeZoneId) {
        GeoUtils.formatTimeZoneDiff(partnerPresence?.timeZoneId)
    }

    // External fly-to request (e.g. clicking "Lihat di Peta" in OurPlacesScreen)
    LaunchedEffect(externalFocusCommandId) {
        if (externalFocusCommandId > 0 && externalFocusTarget != null) {
            cameraTarget = externalFocusTarget
            cameraCommandId++
            selectedPlaceId = externalSelectedPlaceId
            didInitialCameraFocus = true
        }
    }

    // Automatically focus on real location once available
    LaunchedEffect(selfGeo, partnerGeo) {
        if (!didInitialCameraFocus && (selfGeo != null || partnerGeo != null)) {
            cameraTarget = when {
                selfGeo != null && partnerGeo != null -> GeoUtils.computeFitCamera(selfGeo, partnerGeo)
                partnerGeo != null -> CameraTarget(partnerGeo, 14.2f)
                selfGeo != null -> CameraTarget(selfGeo, 14.2f)
                else -> cameraTarget
            }
            cameraCommandId++
            didInitialCameraFocus = true
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            onSetLocationSharing(true)
            onPermissionGranted()
            onForceRefreshGps()
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "pair_cta_pulse")
    val ctaScale by pulseInf.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_scale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-bleed interactive geographic + street tile map with smooth fly-to & place pins
        CartoTileMap(
            cameraTarget = cameraTarget,
            cameraCommandId = cameraCommandId,
            zoomStepDelta = zoomStepDelta,
            zoomStepCommandId = zoomStepCommandId,
            styleMode = mapStyle,
            selfPin = selfPin,
            partnerPin = partnerPin,
            savedPlaces = placesList,
            selectedPlaceId = selectedPlaceId,
            onPlaceSelected = { tappedPlace ->
                selectedPlaceId = tappedPlace?.id
                if (tappedPlace != null) {
                    selectedPinIsPartner = null
                    showLayerPicker = false
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    cameraTarget = CameraTarget(
                        GeoPoint(tappedPlace.latitude, tappedPlace.longitude),
                        15.2f
                    )
                    cameraCommandId++
                }
            },
            onPinSelected = { isPartner ->
                val targetPoint = if (isPartner) partnerGeo else selfGeo
                if (targetPoint != null) {
                    selectedPlaceId = null
                    showLayerPicker = false
                    selectedPinIsPartner = isPartner
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    cameraTarget = CameraTarget(targetPoint, 14.8f)
                    cameraCommandId++
                }
            },
            onMapLongPress = { tapped ->
                showLayerPicker = false
                selectedPinIsPartner = null
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                quickPlaceTitle = ""
                quickPlaceCategory = PlaceCategory.FAVORITE
                longPressedPoint = tapped
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Compact Top Floating HUD Bar + LDR Status & Local Clock Strip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileCard(
                containerColor = p.card.copy(alpha = 0.95f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    UserAvatarBadge(
                        photoUrl = if (couple != null) partnerPresence?.photoUrl ?: profile?.photoUrl else profile?.photoUrl,
                        name = if (couple != null) partnerName else myName,
                        accentColor = if (couple != null) p.tangerine else p.sky,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val headline = when {
                            distanceKm != null -> GeoUtils.formatDistanceKm(distanceKm)
                            !resolvedAddressLabel.isNullOrBlank() && selfGeo != null -> resolvedAddressLabel
                            selfGeo != null -> "Lokasimu"
                            else -> "Peta Berdua"
                        }
                        val subline = when {
                            couple != null && partnerGeo != null ->
                                "$partnerName · ${GeoUtils.formatRelativeTimeId(partnerPresence?.locationUpdatedAt, nowMs)}"
                            couple != null ->
                                "$partnerName · Jeda"
                            isManualPinActive ->
                                "Pin manual · Tahan peta untuk menandai"
                            selfGeo != null ->
                                "GPS · ${GeoUtils.formatAccuracyMeters(selfAccuracy)}"
                            else ->
                                "${mapStyle.displayName} · Tahan peta untuk menandai"
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleLarge,
                            color = p.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (couple != null) {
                        val liveColor = if (partnerGeo != null) p.mint else p.sunny
                        val liveBg = if (partnerGeo != null) p.mintSoft else p.sunnySoft
                        val liveText = if (partnerGeo != null) p.mintDeep else p.sunnyDeep
                        Surface(
                            shape = CircleShape,
                            color = liveBg,
                            border = BorderStroke(1.2.dp, liveColor)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(liveColor)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (partnerGeo != null) "Live" else "Jeda",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = liveText
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = if (hasPendingInviteAction) FreshMint else TangerineCoral,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = ctaScale
                                    scaleY = ctaScale
                                }
                                .clip(CircleShape)
                                .clickable(onClick = onOpenPairing)
                                .testTag("open_pairing_pill_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = CrispWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasPendingInviteAction) "Undangan!" else "Hubungkan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CrispWhite
                                )
                            }
                        }
                    }
                }
            }

            // Sleek Horizontal LDR Context Strip (My Live Status + Partner Local Clock + Active Places Count)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (!myStatusText.isNullOrBlank()) p.sunnySoft else p.card.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, if (!myStatusText.isNullOrBlank()) p.sunny else p.border),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showStatusDialog = true }
                        .testTag("map_live_status_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mood,
                            contentDescription = "Ubah status aktivitas",
                            tint = p.tangerine,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = myStatusText ?: "Tulis status",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.ink
                        )
                    }
                }

                if (couple != null && partnerLocalClock != null) {
                    Surface(
                        shape = CircleShape,
                        color = p.skySoft,
                        border = BorderStroke(1.2.dp, p.sky),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Waktu lokal pasangan",
                                tint = p.skyDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = buildString {
                                    append("$partnerName $partnerLocalClock")
                                    if (!partnerTzDiff.isNullOrBlank()) append(" ($partnerTzDiff)")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = p.skyDeep
                            )
                        }
                    }
                }

                if (couple != null && partnerWeather != null) {
                    Surface(
                        shape = CircleShape,
                        color = p.card.copy(alpha = 0.94f),
                        border = BorderStroke(1.2.dp, p.tangerine),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                partnerGeo?.let { pt ->
                                    selectedPlaceId = null
                                    selectedPinIsPartner = true
                                    cameraTarget = CameraTarget(pt, 14.8f)
                                    cameraCommandId++
                                }
                            }
                            .testTag("map_partner_weather_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = weatherConditionIcon(partnerWeather.kind),
                                contentDescription = "Cuaca pasangan",
                                tint = p.tangerine,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "$partnerName ${partnerWeather.temperatureC}°C · ${partnerWeather.labelId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.ink
                            )
                        }
                    }
                }

                if (selfWeather != null) {
                    Surface(
                        shape = CircleShape,
                        color = p.card.copy(alpha = 0.94f),
                        border = BorderStroke(1.2.dp, p.sky),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                selfGeo?.let { pt ->
                                    selectedPlaceId = null
                                    selectedPinIsPartner = false
                                    cameraTarget = CameraTarget(pt, 14.8f)
                                    cameraCommandId++
                                }
                            }
                            .testTag("map_self_weather_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = weatherConditionIcon(selfWeather.kind),
                                contentDescription = "Cuaca lokasimu",
                                tint = p.skyDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${selfWeather.temperatureC}°C · ${selfWeather.labelId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.ink
                            )
                        }
                    }
                }

                if (couple != null && !partnerStatusText.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = p.tangerineSoft,
                        border = BorderStroke(1.2.dp, p.tangerine),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = "$partnerName: $partnerStatusText",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.ink,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                if (selfGeo != null) {
                    Surface(
                        shape = CircleShape,
                        color = p.card.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, p.border),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPlaceId = null
                                selectedPinIsPartner = false
                                cameraTarget = CameraTarget(selfGeo, 15.0f)
                                cameraCommandId++
                            }
                            .testTag("map_focus_self_pill")
                    ) {
                        Text(
                            text = "Fokus Kamu",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.skyDeep,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                if (partnerGeo != null) {
                    Surface(
                        shape = CircleShape,
                        color = p.card.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, p.border),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPlaceId = null
                                selectedPinIsPartner = true
                                cameraTarget = CameraTarget(partnerGeo, 15.0f)
                                cameraCommandId++
                            }
                            .testTag("map_focus_partner_pill")
                    ) {
                        Text(
                            text = "Fokus $partnerName",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.tangerineDeep,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isEmulatorDefaultGps,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.sunnySoft,
                    border = BorderStroke(1.2.dp, p.sunny),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showLocationSearchDialog = true }
                        .testTag("emulator_gps_adjust_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Place,
                            contentDescription = null,
                            tint = p.sunnyDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GPS emulator di California · Cari kotamu",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.sunnyDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val partnerSafeMsg = partnerPresence?.safeStatusMessage
            AnimatedVisibility(
                visible = couple != null && !partnerSafeMsg.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.mintSoft,
                    border = BorderStroke(1.2.dp, p.mint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Status aman pasangan",
                            tint = p.mint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$partnerName: $partnerSafeMsg",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isSharingActive && selfGeo == null && hasLocationPermission,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
            ) {
                KangenGpsRadarBadge(
                    label = "Mencari sinyal GPS…",
                    modifier = Modifier.testTag("map_gps_acquiring_badge")
                )
            }
        }

        // 3. Right-side Tactile Map Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SunnyMapActionIcon(
                icon = Icons.Rounded.Search,
                contentDescription = "Cari atau sesuaikan lokasi",
                tint = p.tangerine,
                testTag = "map_search_location_button",
                onClick = { showLocationSearchDialog = true }
            )
            SunnyMapActionIcon(
                icon = Icons.Rounded.Add,
                contentDescription = "Perbesar peta",
                tint = p.ink,
                testTag = "map_zoom_in_button",
                onClick = {
                    zoomStepDelta = 1.0f
                    zoomStepCommandId++
                }
            )
            SunnyMapActionIcon(
                icon = Icons.Rounded.Remove,
                contentDescription = "Perkecil peta",
                tint = p.ink,
                testTag = "map_zoom_out_button",
                onClick = {
                    zoomStepDelta = -1.0f
                    zoomStepCommandId++
                }
            )
            if (selfGeo != null && partnerGeo != null) {
                SunnyMapActionIcon(
                    icon = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Tampilkan keduanya di peta",
                    tint = p.tangerine,
                    testTag = "map_fit_both_button",
                    onClick = {
                        cameraTarget = GeoUtils.computeFitCamera(selfGeo, partnerGeo)
                        cameraCommandId++
                    }
                )
            }
            SunnyMapActionIcon(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Perbarui dan fokus ke GPS lokasiku",
                tint = p.sky,
                testTag = "map_my_location_button",
                onClick = {
                    if (!hasLocationPermission) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    } else {
                        if (!isSharingActive) {
                            onSetLocationSharing(true)
                        }
                        onForceRefreshGps()
                        if (selfGeo != null) {
                            cameraTarget = CameraTarget(selfGeo, 15.0f)
                            cameraCommandId++
                        }
                    }
                }
            )
            SunnyMapActionIcon(
                icon = Icons.Rounded.Layers,
                contentDescription = "Pilih gaya peta",
                tint = if (showLayerPicker) p.tangerine else p.ink,
                testTag = "map_style_button",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showLayerPicker = !showLayerPicker
                }
            )
        }

        // Interactive Floating Map Layer Picker Popover (Jalan / Satelit / OSM / Atlas)
        AnimatedVisibility(
            visible = showLayerPicker,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(130)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 68.dp, top = 148.dp)
        ) {
            TactileCard(
                containerColor = p.card.copy(alpha = 0.97f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(10.dp)
            ) {
                Text(
                    text = "GAYA PETA",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.tangerine,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MapStyleMode.entries.forEach { style ->
                        val active = mapStyle == style
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) p.tangerineSoft else p.softButter,
                            border = BorderStroke(
                                1.2.dp,
                                if (active) p.tangerine else p.border
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mapStyle = style
                                    showLayerPicker = false
                                }
                                .testTag("map_layer_${style.name.lowercase()}")
                        ) {
                            Text(
                                text = style.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) p.tangerineDeep else p.ink,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Bottom Dock Column (Tappable Selected Place Preview Card + Compact Action Dock)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Animated Partner/Self Pin Detail Card when a pin is tapped
            val activePinIsPartner = selectedPinIsPartner
            val activePinGeo = when (activePinIsPartner) {
                true -> partnerGeo
                false -> selfGeo
                null -> null
            }
            AnimatedVisibility(
                visible = activePinIsPartner != null && activePinGeo != null,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(150))
            ) {
                if (activePinIsPartner != null && activePinGeo != null) {
                    val isPartnerCard = activePinIsPartner
                    val accent = if (isPartnerCard) p.tangerine else p.sky
                    val cardName = if (isPartnerCard) partnerName else myName
                    val cardPhoto = if (isPartnerCard) partnerPresence?.photoUrl else profile?.photoUrl
                    val cardWeather = if (isPartnerCard) partnerWeather else selfWeather
                    val cardStatus = if (isPartnerCard) partnerStatusText else myStatusText
                    val cardSubtitle = if (isPartnerCard) {
                        buildString {
                            if (distanceKm != null) append("${GeoUtils.formatDistanceKm(distanceKm)} darimu")
                            if (partnerLocalClock != null) {
                                if (isNotEmpty()) append(" · ")
                                append(partnerLocalClock)
                            }
                            append(" · ")
                            append(GeoUtils.formatRelativeTimeId(partnerPresence?.locationUpdatedAt, nowMs))
                        }
                    } else {
                        buildString {
                            if (!resolvedAddressLabel.isNullOrBlank()) append(resolvedAddressLabel)
                            else append("Lokasimu")
                            append(" · ")
                            append(if (isManualPinActive) "Pin manual" else GeoUtils.formatAccuracyMeters(selfAccuracy))
                        }
                    }

                    TactileCard(
                        containerColor = p.card.copy(alpha = 0.98f),
                        borderColor = accent,
                        shadowColor = accent.copy(alpha = 0.28f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("map_pin_detail_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                UserAvatarBadge(
                                    photoUrl = cardPhoto,
                                    name = cardName,
                                    accentColor = accent,
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPartnerCard) "$cardName · Pasangan" else "$cardName · Kamu",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = p.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cardSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { selectedPinIsPartner = null },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup detail pin",
                                    tint = p.mutedInk
                                )
                            }
                        }

                        if (cardWeather != null || !cardStatus.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (cardWeather != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = p.softButter,
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = weatherConditionIcon(cardWeather.kind),
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${cardWeather.temperatureC}°C ${cardWeather.labelId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.ink
                                            )
                                        }
                                    }
                                }
                                if (!cardStatus.isNullOrBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = p.sunnySoft,
                                        border = BorderStroke(1.dp, p.sunny)
                                    ) {
                                        Text(
                                            text = cardStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.sunnyDeep,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BouncyButton(
                                onClick = {
                                    openGoogleMapsDirections(
                                        context = context,
                                        lat = activePinGeo.lat,
                                        lon = activePinGeo.lon,
                                        label = cardName
                                    )
                                },
                                containerColor = p.sky,
                                lipColor = SkyDeep,
                                contentColor = CrispWhite,
                                height = 42.dp,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_open_directions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Directions,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buka Rute", style = MaterialTheme.typography.labelLarge)
                            }
                            if (isPartnerCard) {
                                BouncyButton(
                                    onClick = {
                                        selectedPinIsPartner = null
                                        showPokeDialog = true
                                    },
                                    containerColor = p.tangerine,
                                    lipColor = p.tangerinePressed,
                                    contentColor = CrispWhite,
                                    height = 42.dp,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.weight(0.85f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WavingHand,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sapa", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Animated Saved Place Preview Card when a pin is tapped
            AnimatedVisibility(
                visible = selectedPlace != null,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(150))
            ) {
                selectedPlace?.let { place ->
                    val accent = placeCategoryColor(place.category)
                    val distLabel = selfGeo?.let { me ->
                        val km = GeoUtils.haversineDistanceKm(me, GeoPoint(place.latitude, place.longitude))
                        GeoUtils.formatDistanceKm(km)
                    }
                    TactileCard(
                        containerColor = p.card.copy(alpha = 0.98f),
                        borderColor = accent,
                        shadowColor = accent.copy(alpha = 0.30f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = PlaceCategory.labelId(place.category).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (place.category == PlaceCategory.FIRST_MET) p.sunnyDeep else accent
                                )
                                Text(
                                    text = place.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (distLabel != null) {
                                    Text(
                                        text = "$distLabel darimu · Radius ${place.radiusMeters.toInt()} m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.mutedInk
                                    )
                                }
                            }
                            IconButton(
                                onClick = { selectedPlaceId = null },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup detail tempat",
                                    tint = p.mutedInk
                                )
                            }
                        }
                        if (!place.photoData.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            PolaroidPhotoCard(
                                photoData = place.photoData,
                                maxHeight = 128.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (!place.note.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = place.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (place.arrivalAlertEnabled) p.mintSoft else p.softButter,
                                border = BorderStroke(1.dp, if (place.arrivalAlertEnabled) p.mint else p.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Text(
                                        text = if (place.arrivalAlertEnabled) "Kabar tiba aktif" else "Kabar tiba",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (place.arrivalAlertEnabled) p.mintDeep else p.mutedInk
                                    )
                                    Switch(
                                        checked = place.arrivalAlertEnabled,
                                        enabled = !isBusy,
                                        onCheckedChange = { enabled ->
                                            onTogglePlaceArrival(place.id, enabled)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CrispWhite,
                                            checkedTrackColor = p.mint,
                                            uncheckedThumbColor = CrispWhite,
                                            uncheckedTrackColor = p.border
                                        )
                                    )
                                }
                            }
                            BouncyButton(
                                onClick = {
                                    openGoogleMapsDirections(
                                        context = context,
                                        lat = place.latitude,
                                        lon = place.longitude,
                                        label = place.title
                                    )
                                },
                                containerColor = p.sky,
                                lipColor = SkyDeep,
                                contentColor = CrispWhite,
                                height = 44.dp,
                                cornerRadius = 14.dp,
                                modifier = Modifier.testTag("place_open_directions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Directions,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Rute", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            TactileCard(
                containerColor = p.card.copy(alpha = 0.96f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSharingActive) p.mintSoft else p.softButter,
                        border = BorderStroke(
                            1.2.dp,
                            if (isSharingActive) p.mint else p.border
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSharingActive) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                                contentDescription = "Status GPS",
                                tint = if (isSharingActive) p.mint else p.mutedInk,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Switch(
                                checked = isSharingActive,
                                enabled = !isBusy,
                                onCheckedChange = { enable ->
                                    if (enable && !hasLocationPermission) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        onSetLocationSharing(enable)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CrispWhite,
                                    checkedTrackColor = p.mint,
                                    uncheckedThumbColor = CrispWhite,
                                    uncheckedTrackColor = p.border
                                ),
                                modifier = Modifier.testTag("map_sharing_switch")
                            )
                        }
                    }

                    // 1-Tap Bouncy Quick Poke ("Sapa!")
                    BouncyButton(
                        onClick = { showPokeDialog = true },
                        enabled = !isBusy,
                        containerColor = SunnyYellow,
                        lipColor = SunnyYellowDeep,
                        contentColor = EspressoInk,
                        height = 48.dp,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("map_quick_poke_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WavingHand,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Sapa",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // 1-Tap Bouncy I'm Safe
                    BouncyButton(
                        onClick = { showSafeDialog = true },
                        enabled = !isBusy,
                        containerColor = FreshMint,
                        lipColor = FreshMintDeep,
                        contentColor = CrispWhite,
                        height = 48.dp,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("im_safe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "I'm Safe",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        PokeRippleOverlay(triggerId = pokeRippleTrigger)
        SparkleBurstOverlay(triggerId = sparkleTrigger)
    }

    // Quick Poke Picker Dialog
    if (showPokeDialog) {
        AlertDialog(
            onDismissRequest = { showPokeDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Sapa $partnerName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kirim ketukan hangat ke layarnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.mutedInk
                    )
                    QUICK_POKE_PRESETS.forEach { preset ->
                        BouncyButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSendQuickPoke(preset)
                                pokeRippleTrigger++
                                showPokeDialog = false
                            },
                            containerColor = p.tangerine,
                            lipColor = p.tangerinePressed,
                            contentColor = CrispWhite,
                            height = 46.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WavingHand,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(preset, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPokeDialog = false }) {
                    Text("Tutup", color = p.mutedInk)
                }
            }
        )
    }

    // Live Activity / Mood Status Picker Dialog
    if (showStatusDialog) {
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Sedang apa?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tampil singkat di atas pin lokasimu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.mutedInk
                    )
                    LIVE_STATUS_PRESETS.forEach { preset ->
                        val selected = myStatusText == preset
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) p.sunnySoft else p.softButter,
                            border = BorderStroke(1.2.dp, if (selected) p.tangerine else p.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateLiveStatus(preset)
                                    showStatusDialog = false
                                }
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.ink,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    if (!myStatusText.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                onUpdateLiveStatus(null)
                                showStatusDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hapus status", color = p.tangerine)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatusDialog = false }) {
                    Text("Tutup", color = p.mutedInk)
                }
            }
        )
    }

    // Long-Press Map Action Dialog
    longPressedPoint?.let { tapped ->
        AlertDialog(
            onDismissRequest = { longPressedPoint = null },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Tandai Titik Ini",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "%.4f, %.4f".format(tapped.lat, tapped.lon),
                        style = MaterialTheme.typography.labelMedium,
                        color = p.mutedInk
                    )
                    OutlinedButton(
                        onClick = {
                            onApplyManualPin(tapped.lat, tapped.lon, null)
                            cameraTarget = CameraTarget(tapped, 14.8f)
                            cameraCommandId++
                            longPressedPoint = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, p.sky),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = p.skyDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pindahkan Pin ke Sini", color = p.skyDeep)
                    }

                    Text(
                        text = "Atau simpan sebagai tempat berkesan:",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.ink
                    )
                    OutlinedTextField(
                        value = quickPlaceTitle,
                        onValueChange = { quickPlaceTitle = it.take(60) },
                        placeholder = { Text("Nama tempat") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            PlaceCategory.FIRST_MET to "Pertemuan",
                            PlaceCategory.FAVORITE to "Favorit",
                            PlaceCategory.WISHLIST to "Wishlist",
                            PlaceCategory.ARRIVAL_ZONE to "Zona Tiba"
                        ).forEach { (cat, label) ->
                            val sel = quickPlaceCategory == cat
                            val col = placeCategoryColor(cat)
                            Surface(
                                shape = CircleShape,
                                color = if (sel) col else p.softButter,
                                border = BorderStroke(1.dp, if (sel) col else p.border),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { quickPlaceCategory = cat }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        sel && cat == PlaceCategory.FIRST_MET -> EspressoInk
                                        sel -> CrispWhite
                                        else -> p.ink
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        val titleClean = quickPlaceTitle.trim()
                        if (titleClean.isNotEmpty()) {
                            onAddPlaceQuick(
                                titleClean,
                                quickPlaceCategory,
                                null,
                                tapped.lat,
                                tapped.lon,
                                quickPlaceCategory == PlaceCategory.ARRIVAL_ZONE
                            )
                            sparkleTrigger++
                            longPressedPoint = null
                        }
                    },
                    enabled = quickPlaceTitle.trim().isNotEmpty(),
                    containerColor = p.tangerine,
                    lipColor = p.tangerinePressed,
                    contentColor = CrispWhite,
                    height = 44.dp,
                    cornerRadius = 14.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Tempat", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { longPressedPoint = null }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        )
    }

    // Location Search & Adjustment Dialog
    if (showLocationSearchDialog) {
        AlertDialog(
            onDismissRequest = {
                showLocationSearchDialog = false
                onClearLocationSearch()
            },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Cari Lokasi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cari kota atau alamat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.mutedInk
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it.take(80) },
                            placeholder = { Text("Bandung, Surabaya, BSD…") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = sunnyTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("location_search_input")
                        )
                        BouncyButton(
                            onClick = { onSearchLocation(searchQuery) },
                            enabled = searchQuery.trim().length >= 2 && !isSearchingLocation,
                            containerColor = p.tangerine,
                            lipColor = p.tangerinePressed,
                            contentColor = CrispWhite,
                            height = 52.dp,
                            cornerRadius = 16.dp,
                            modifier = Modifier.testTag("location_search_submit_button")
                        ) {
                            if (isSearchingLocation) {
                                KangenBouncingDots(
                                    color = CrispWhite,
                                    dotSize = 6.dp,
                                    spacing = 4.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Cari lokasi",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (locationSearchResults.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(locationSearchResults) { item ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = p.softButter,
                                    border = BorderStroke(1.dp, p.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onApplyManualPin(item.latitude, item.longitude, item.title)
                                            cameraTarget = CameraTarget(
                                                GeoPoint(item.latitude, item.longitude),
                                                14.5f
                                            )
                                            cameraCommandId++
                                            showLocationSearchDialog = false
                                            onClearLocationSearch()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Place,
                                            contentDescription = null,
                                            tint = p.tangerine,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = p.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = p.mutedInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            showLocationSearchDialog = false
                            onClearLocationSearch()
                            if (!hasLocationPermission) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                if (!isSharingActive) onSetLocationSharing(true)
                                onForceRefreshGps()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, p.sky),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("reset_to_hardware_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = p.skyDeep,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kembali ke GPS", color = p.skyDeep)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationSearchDialog = false
                        onClearLocationSearch()
                    }
                ) {
                    Text("Tutup", color = p.mutedInk)
                }
            }
        )
    }

    if (showSafeDialog) {
        AlertDialog(
            onDismissRequest = { showSafeDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "I'm Safe",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (couple != null) {
                            "Kirim kabar aman ke $partnerName."
                        } else {
                            "Catat kabar aman singkat."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.mutedInk
                    )
                    OutlinedTextField(
                        value = safeMessage,
                        onValueChange = { safeMessage = it.take(180) },
                        label = { Text("Pesan") },
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("safe_message_input")
                    )
                    OutlinedTextField(
                        value = safeHint,
                        onValueChange = { safeHint = it.take(60) },
                        label = { Text("Tempat (opsional)") },
                        placeholder = { Text(resolvedAddressLabel ?: "Rumah, Stasiun, Kantor") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("safe_location_hint_input")
                    )
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSendImSafe(safeMessage, safeHint.takeIf { it.isNotBlank() })
                        sparkleTrigger++
                        showSafeDialog = false
                    },
                    containerColor = p.mint,
                    lipColor = FreshMintDeep,
                    contentColor = CrispWhite,
                    height = 46.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.testTag("confirm_im_safe_button")
                ) {
                    Text("Kirim", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSafeDialog = false }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        )
    }
}

@Composable
private fun SunnyMapActionIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val p = KangenTheme.colors
    Surface(
        shape = CircleShape,
        color = p.card.copy(alpha = 0.96f),
        shadowElevation = 3.dp,
        border = BorderStroke(1.5.dp, p.border),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

private fun weatherConditionIcon(kind: WeatherConditionKind): ImageVector = when (kind) {
    WeatherConditionKind.CLEAR_DAY -> Icons.Rounded.WbSunny
    WeatherConditionKind.CLEAR_NIGHT -> Icons.Rounded.NightsStay
    WeatherConditionKind.PARTLY_CLOUDY, WeatherConditionKind.CLOUDY, WeatherConditionKind.FOG -> Icons.Rounded.Cloud
    WeatherConditionKind.RAIN -> Icons.Rounded.WaterDrop
    WeatherConditionKind.STORM -> Icons.Rounded.Thunderstorm
}

