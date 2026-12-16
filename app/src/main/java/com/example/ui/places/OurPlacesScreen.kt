package com.example.ui.places

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CouplePlace
import com.example.data.CoupleSpace
import com.example.data.PlaceCategory
import com.example.domain.GeoPoint
import com.example.domain.GeoUtils
import com.example.domain.LocationSearchResult
import com.example.domain.PhotoEncoder
import com.example.ui.components.BouncyButton
import com.example.ui.components.KangenBouncingDots
import com.example.ui.components.KangenFeedSkeletonList
import com.example.ui.components.PolaroidPhotoCard
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.TactileCard
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.components.sunnyTextFieldColors
import com.example.ui.map.placeCategoryColor
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SkyDeep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FILTER_OPTIONS = listOf(
    null to "Semua",
    PlaceCategory.FIRST_MET to "Pertemuan",
    PlaceCategory.FAVORITE to "Favorit",
    PlaceCategory.WISHLIST to "Wishlist",
    PlaceCategory.ARRIVAL_ZONE to "Zona Tiba"
)

private val RADIUS_PRESETS = listOf(150.0, 250.0, 500.0, 1000.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OurPlacesScreen(
    currentUserId: String,
    couple: CoupleSpace?,
    places: List<CouplePlace>,
    currentUserLocation: GeoPoint?,
    resolvedAddressLabel: String?,
    locationSearchResults: List<LocationSearchResult>,
    isSearchingLocation: Boolean,
    isInitialLoading: Boolean = false,
    isBusy: Boolean,
    onAddPlace: (
        title: String,
        category: String,
        note: String?,
        memoryDateEpochMs: Long?,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
        arrivalAlertEnabled: Boolean,
        photoData: String?
    ) -> Unit,
    onToggleArrivalAlert: (placeId: String, enabled: Boolean) -> Unit,
    onDeletePlace: (placeId: String) -> Unit,
    onViewOnMap: (CouplePlace) -> Unit,
    onSearchLocation: (String) -> Unit,
    onClearLocationSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    var activeFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var sparkleTrigger by remember { mutableIntStateOf(0) }

    val filteredPlaces = remember(places, activeFilter) {
        if (activeFilter == null) places else places.filter { it.category == activeFilter }
    }
    val activeArrivalCount = remember(places) { places.count { it.arrivalAlertEnabled } }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "places_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TEMPAT KITA",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.tangerine
                        )
                        Text(
                            text = "Jejak & Zona",
                            style = MaterialTheme.typography.headlineLarge,
                            color = p.ink
                        )
                    }
                    BouncyButton(
                        onClick = { showAddDialog = true },
                        enabled = !isBusy,
                        containerColor = p.tangerine,
                        lipColor = p.tangerinePressed,
                        contentColor = CrispWhite,
                        height = 46.dp,
                        cornerRadius = 16.dp,
                        modifier = Modifier.testTag("add_place_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item(key = "places_summary") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TactileCard(
                        containerColor = p.sunnySoft.copy(alpha = 0.94f),
                        borderColor = p.sunny,
                        shadowColor = p.sunny.copy(alpha = 0.30f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdded,
                                contentDescription = null,
                                tint = p.sunnyDeep,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${places.size}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tersimpan",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.sunnyDeep
                        )
                    }

                    TactileCard(
                        containerColor = p.mintSoft.copy(alpha = 0.94f),
                        borderColor = p.mint,
                        shadowColor = p.mint.copy(alpha = 0.30f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = p.mintDeep,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$activeArrivalCount",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Zona Tiba",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.mintDeep
                        )
                    }
                }
            }

            item(key = "places_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FILTER_OPTIONS.forEach { (cat, label) ->
                        val selected = activeFilter == cat
                        val pillColor = if (cat == null) p.tangerine else placeCategoryColor(cat)
                        Surface(
                            shape = CircleShape,
                            color = if (selected) pillColor else p.card.copy(alpha = 0.92f),
                            border = BorderStroke(
                                1.3.dp,
                                if (selected) pillColor else p.border
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { activeFilter = cat }
                                .testTag("filter_place_${cat ?: "all"}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = when {
                                    selected && cat == PlaceCategory.FIRST_MET -> EspressoInk
                                    selected -> CrispWhite
                                    else -> p.ink
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (isInitialLoading && places.isEmpty()) {
                item(key = "places_skeleton") {
                    KangenFeedSkeletonList(count = 3)
                }
            } else if (filteredPlaces.isEmpty()) {
                item(key = "places_empty") {
                    TactileCard(
                        containerColor = p.softButter.copy(alpha = 0.94f),
                        borderColor = p.border,
                        shadowColor = p.shadow,
                        cornerRadius = 26.dp
                    ) {
                        Text(
                            text = if (places.isEmpty()) "Belum ada jejak." else "Kategori ini masih kosong.",
                            style = MaterialTheme.typography.titleLarge,
                            color = p.ink
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tandai tempat berkesan atau zona rumah untuk kabar tiba otomatis.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.mutedInk
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        BouncyButton(
                            onClick = { showAddDialog = true },
                            containerColor = p.tangerine,
                            lipColor = p.tangerinePressed,
                            contentColor = CrispWhite,
                            height = 48.dp,
                            cornerRadius = 16.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tandai Tempat", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                items(filteredPlaces, key = { it.id }) { place ->
                    SavedPlaceCard(
                        place = place,
                        currentUserLocation = currentUserLocation,
                        isBusy = isBusy,
                        onToggleArrival = { enabled -> onToggleArrivalAlert(place.id, enabled) },
                        onViewOnMap = { onViewOnMap(place) },
                        onDelete = { onDeletePlace(place.id) }
                    )
                }
            }
        }

        SparkleBurstOverlay(triggerId = sparkleTrigger)
    }

    if (showAddDialog) {
        AddPlaceDialog(
            currentUserLocation = currentUserLocation,
            resolvedAddressLabel = resolvedAddressLabel,
            locationSearchResults = locationSearchResults,
            isSearchingLocation = isSearchingLocation,
            onSearchLocation = onSearchLocation,
            onClearLocationSearch = onClearLocationSearch,
            onDismiss = {
                showAddDialog = false
                onClearLocationSearch()
            },
            onConfirm = { title, category, note, dateMs, lat, lon, radius, arrivalEnabled, photoData ->
                onAddPlace(title, category, note, dateMs, lat, lon, radius, arrivalEnabled, photoData)
                sparkleTrigger++
                showAddDialog = false
                onClearLocationSearch()
            }
        )
    }
}

@Composable
private fun SavedPlaceCard(
    place: CouplePlace,
    currentUserLocation: GeoPoint?,
    isBusy: Boolean,
    onToggleArrival: (Boolean) -> Unit,
    onViewOnMap: () -> Unit,
    onDelete: () -> Unit
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    val accent = placeCategoryColor(place.category)
    val softBg = when (place.category) {
        PlaceCategory.FIRST_MET -> p.sunnySoft
        PlaceCategory.FAVORITE -> p.tangerineSoft
        PlaceCategory.WISHLIST -> p.skySoft
        PlaceCategory.ARRIVAL_ZONE -> p.mintSoft
        else -> p.softButter
    }
    val icon: ImageVector = when (place.category) {
        PlaceCategory.FIRST_MET -> Icons.Rounded.Star
        PlaceCategory.FAVORITE -> Icons.Rounded.Favorite
        PlaceCategory.WISHLIST -> Icons.Rounded.FlightTakeoff
        PlaceCategory.ARRIVAL_ZONE -> Icons.Rounded.NotificationsActive
        else -> Icons.Rounded.Place
    }
    val distanceLabel = remember(place.latitude, place.longitude, currentUserLocation) {
        currentUserLocation?.let { me ->
            val km = GeoUtils.haversineDistanceKm(me, GeoPoint(place.latitude, place.longitude))
            "${GeoUtils.formatDistanceKm(km)} darimu"
        }
    }

    TactileCard(
        containerColor = p.card.copy(alpha = 0.94f),
        borderColor = accent.copy(alpha = 0.55f),
        shadowColor = accent.copy(alpha = 0.25f),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("place_card_${place.id}")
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
                Surface(
                    shape = CircleShape,
                    color = softBg,
                    border = BorderStroke(1.2.dp, accent),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (place.category == PlaceCategory.FIRST_MET) p.sunnyDeep else accent,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = p.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = PlaceCategory.labelId(place.category),
                            style = MaterialTheme.typography.labelMedium,
                            color = when (place.category) {
                                PlaceCategory.FIRST_MET -> p.sunnyDeep
                                PlaceCategory.FAVORITE -> p.tangerineDeep
                                PlaceCategory.WISHLIST -> p.skyDeep
                                else -> p.mintDeep
                            }
                        )
                        if (distanceLabel != null) {
                            Text(
                                text = "· $distanceLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.mutedInk
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onDelete,
                enabled = !isBusy,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus tempat",
                    tint = p.mutedInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (place.memoryDateEpochMs != null && place.memoryDateEpochMs > 0L) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = p.mutedInk,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = GeoUtils.formatDateId(place.memoryDateEpochMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = p.mutedInk
                )
            }
        }

        if (!place.photoData.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            PolaroidPhotoCard(
                photoData = place.photoData,
                maxHeight = 185.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!place.note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.softButter,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = place.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.ink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (place.arrivalAlertEnabled) p.mintSoft else p.softButter,
            border = BorderStroke(
                1.dp,
                if (place.arrivalAlertEnabled) p.mint else p.border
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (place.arrivalAlertEnabled) "Kabar Tiba Aktif" else "Kabar Tiba",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (place.arrivalAlertEnabled) p.mintDeep else p.ink
                    )
                    Text(
                        text = "Radius ${place.radiusMeters.toInt()} m",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.mutedInk
                    )
                }
                Switch(
                    checked = place.arrivalAlertEnabled,
                    enabled = !isBusy,
                    onCheckedChange = onToggleArrival,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CrispWhite,
                        checkedTrackColor = p.mint,
                        uncheckedThumbColor = CrispWhite,
                        uncheckedTrackColor = p.border
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BouncyButton(
                onClick = onViewOnMap,
                containerColor = p.sky,
                lipColor = SkyDeep,
                contentColor = CrispWhite,
                height = 44.dp,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("view_place_on_map_${place.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka di Peta", style = MaterialTheme.typography.labelLarge)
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
                containerColor = p.tangerine,
                lipColor = p.tangerinePressed,
                contentColor = CrispWhite,
                height = 44.dp,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(0.72f)
                    .testTag("route_place_${place.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Directions,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Rute", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPlaceDialog(
    currentUserLocation: GeoPoint?,
    resolvedAddressLabel: String?,
    locationSearchResults: List<LocationSearchResult>,
    isSearchingLocation: Boolean,
    onSearchLocation: (String) -> Unit,
    onClearLocationSearch: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        category: String,
        note: String?,
        memoryDateEpochMs: Long?,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
        arrivalAlertEnabled: Boolean,
        photoData: String?
    ) -> Unit
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(PlaceCategory.FAVORITE) }
    var note by rememberSaveable { mutableStateOf("") }
    var memoryDateMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var photoData by remember { mutableStateOf<String?>(null) }
    var isEncodingPhoto by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingPhoto = true
                photoData = withContext(Dispatchers.IO) {
                    PhotoEncoder.encodeUriToDataUri(context, uri)
                }
                isEncodingPhoto = false
            }
        }
    }

    var chosenLat by rememberSaveable { mutableDoubleStateOf(currentUserLocation?.lat ?: Double.NaN) }
    var chosenLon by rememberSaveable { mutableDoubleStateOf(currentUserLocation?.lon ?: Double.NaN) }
    var chosenLocationLabel by rememberSaveable {
        mutableStateOf(
            if (currentUserLocation != null) {
                resolvedAddressLabel ?: "Lokasimu Saat Ini"
            } else {
                ""
            }
        )
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var arrivalEnabled by rememberSaveable { mutableStateOf(false) }
    var radiusMeters by rememberSaveable { mutableDoubleStateOf(250.0) }

    val hasValidCoords = !chosenLat.isNaN() && !chosenLon.isNaN()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Simpan Tempat",
                style = MaterialTheme.typography.headlineMedium,
                color = p.ink
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Nama tempat") },
                    placeholder = { Text("Kafe pertama, Rumah, Kampus") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = sunnyTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_place_title_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.mutedInk
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            PlaceCategory.FIRST_MET to "Pertemuan",
                            PlaceCategory.FAVORITE to "Favorit",
                            PlaceCategory.WISHLIST to "Wishlist",
                            PlaceCategory.ARRIVAL_ZONE to "Zona Tiba"
                        ).forEach { (cat, label) ->
                            val selected = category == cat
                            val color = placeCategoryColor(cat)
                            Surface(
                                shape = CircleShape,
                                color = if (selected) color else p.softButter,
                                border = BorderStroke(1.2.dp, if (selected) color else p.border),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        category = cat
                                        if (cat == PlaceCategory.ARRIVAL_ZONE) {
                                            arrivalEnabled = true
                                        }
                                    }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        selected && cat == PlaceCategory.FIRST_MET -> EspressoInk
                                        selected -> CrispWhite
                                        else -> p.ink
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Lokasi",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.mutedInk
                    )
                    if (hasValidCoords) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.mintSoft,
                            border = BorderStroke(1.dp, p.mint),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = p.mintDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = chosenLocationLabel.ifBlank {
                                        "%.4f, %.4f".format(chosenLat, chosenLon)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.mintDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (currentUserLocation != null) {
                        OutlinedButton(
                            onClick = {
                                chosenLat = currentUserLocation.lat
                                chosenLon = currentUserLocation.lon
                                chosenLocationLabel = resolvedAddressLabel ?: "Lokasimu"
                                onClearLocationSearch()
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
                            Text("Gunakan Lokasiku", color = p.skyDeep)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it.take(80) },
                            placeholder = { Text("Cari alamat atau kota…") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = sunnyTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        BouncyButton(
                            onClick = { onSearchLocation(searchQuery) },
                            enabled = searchQuery.trim().length >= 2 && !isSearchingLocation,
                            containerColor = p.tangerine,
                            lipColor = p.tangerinePressed,
                            contentColor = CrispWhite,
                            height = 50.dp,
                            cornerRadius = 14.dp
                        ) {
                            if (isSearchingLocation) {
                                KangenBouncingDots(
                                    color = CrispWhite,
                                    dotSize = 5.dp,
                                    spacing = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Cari",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = locationSearchResults.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 160.dp)
                        ) {
                            locationSearchResults.take(4).forEach { res ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.softButter,
                                    border = BorderStroke(1.dp, p.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            chosenLat = res.latitude
                                            chosenLon = res.longitude
                                            chosenLocationLabel = res.title
                                            if (title.isBlank()) title = res.title.take(60)
                                            onClearLocationSearch()
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                        Text(
                                            text = res.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = p.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (res.subtitle.isNotBlank()) {
                                            Text(
                                                text = res.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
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

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(220) },
                    label = { Text("Cerita singkat (opsional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = sunnyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = p.tangerine,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = memoryDateMs?.let { GeoUtils.formatDateId(it) } ?: "Tanggal berkesan (opsional)",
                        color = p.ink
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isEncodingPhoto,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (photoData != null) p.mint else p.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_place_photo_button")
                ) {
                    if (isEncodingPhoto) {
                        KangenBouncingDots(
                            color = p.tangerine,
                            dotSize = 5.dp,
                            spacing = 3.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = if (photoData != null) p.mintDeep else p.tangerine,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (photoData != null) "Ganti foto Polaroid" else "Tambah foto Polaroid (opsional)",
                        color = p.ink
                    )
                }

                if (photoData != null) {
                    PolaroidPhotoCard(
                        photoData = photoData!!,
                        maxHeight = 140.dp,
                        onRemove = { photoData = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (arrivalEnabled) p.mintSoft else p.softButter,
                    border = BorderStroke(1.dp, if (arrivalEnabled) p.mint else p.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kabar Tiba Otomatis",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.ink
                                )
                                Text(
                                    text = "Beritahu saat tiba atau berangkat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.mutedInk
                                )
                            }
                            Switch(
                                checked = arrivalEnabled,
                                onCheckedChange = { arrivalEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CrispWhite,
                                    checkedTrackColor = p.mint,
                                    uncheckedThumbColor = CrispWhite,
                                    uncheckedTrackColor = p.border
                                )
                            )
                        }
                        if (arrivalEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RADIUS_PRESETS.forEach { rad ->
                                    val sel = radiusMeters == rad
                                    Surface(
                                        shape = CircleShape,
                                        color = if (sel) p.mint else p.card,
                                        border = BorderStroke(1.dp, if (sel) p.mint else p.border),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { radiusMeters = rad }
                                    ) {
                                        Text(
                                            text = if (rad >= 1000.0) "1 km" else "${rad.toInt()} m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (sel) CrispWhite else p.ink,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            BouncyButton(
                onClick = {
                    if (title.trim().isNotEmpty() && hasValidCoords) {
                        onConfirm(
                            title.trim(),
                            category,
                            note.trim().takeIf { it.isNotEmpty() },
                            memoryDateMs,
                            chosenLat,
                            chosenLon,
                            radiusMeters,
                            arrivalEnabled,
                            photoData
                        )
                    }
                },
                enabled = title.trim().isNotEmpty() && hasValidCoords && !isEncodingPhoto,
                containerColor = p.tangerine,
                lipColor = p.tangerinePressed,
                contentColor = CrispWhite,
                height = 46.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.testTag("confirm_add_place_button")
            ) {
                Text("Simpan", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = p.mutedInk)
            }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = memoryDateMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        memoryDateMs = state.selectedDateMillis
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih", color = p.tangerine)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
