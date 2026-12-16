package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BucketItem
import com.example.data.CoupleInvite
import com.example.data.CoupleNote
import com.example.data.CouplePlace
import com.example.data.CoupleSpace
import com.example.data.DailyQuestionDeck
import com.example.data.DailyQuestionEntry
import com.example.data.InviteStatus
import com.example.data.KangenRepository
import com.example.data.NoteType
import com.example.data.PartnerPresence
import com.example.data.PlaceCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.unwrapFirestoreCause
import com.example.domain.DeviceLocationFix
import com.example.domain.GeoPoint
import com.example.domain.GeoUtils
import com.example.domain.LocalPartnerNotifier
import com.example.domain.LocalWeatherInfo
import com.example.domain.LocationSearchResult
import com.example.domain.LocationTracker
import com.example.domain.WeatherService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LiveReactionEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val body: String,
    val type: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class KangenViewModel(
    val currentUserId: String,
    private val defaultDisplayName: String,
    private val defaultPhotoUrl: String? = null,
    private val repository: KangenRepository,
    private val appContext: Context
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = error.unwrapFirestoreCause()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Gagal memuat profil"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    val activeCoupleState: StateFlow<UiState<CoupleSpace?>> =
        repository.observeActiveCouple(currentUserId)
            .map<CoupleSpace?, UiState<CoupleSpace?>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = error.unwrapFirestoreCause()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Gagal memuat koneksi pasangan"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    val createdInvites: StateFlow<List<CoupleInvite>> =
        repository.observeMyCreatedInvites(currentUserId)
            .map { list ->
                list.filter {
                    it.status == InviteStatus.OPEN || it.status == InviteStatus.AWAITING_APPROVAL
                }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreCause()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val requestedInvites: StateFlow<List<CoupleInvite>> =
        repository.observeMyRequestedInvites(currentUserId)
            .map { list ->
                list.filter { it.status == InviteStatus.AWAITING_APPROVAL }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreCause()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val presenceList: StateFlow<List<PartnerPresence>> =
        activeCoupleState
            .flatMapLatest { state ->
                val couple = (state as? UiState.Success)?.data
                if (couple == null || couple.id.isBlank()) {
                    flowOf(emptyList())
                } else {
                    repository.observeCouplePresence(couple.id, currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val notesList: StateFlow<List<CoupleNote>> =
        activeCoupleState
            .flatMapLatest { state ->
                val couple = (state as? UiState.Success)?.data
                if (couple != null && couple.id.isNotBlank()) {
                    repository.observeCoupleNotes(couple.id, currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                } else {
                    repository.observePersonalNotes(currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val placesList: StateFlow<List<CouplePlace>> =
        activeCoupleState
            .flatMapLatest { state ->
                val couple = (state as? UiState.Success)?.data
                if (couple != null && couple.id.isNotBlank()) {
                    repository.observeCouplePlaces(couple.id, currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                } else {
                    repository.observePersonalPlaces(currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val bucketItems: StateFlow<List<BucketItem>> =
        activeCoupleState
            .flatMapLatest { state ->
                val couple = (state as? UiState.Success)?.data
                if (couple != null && couple.id.isNotBlank()) {
                    repository.observeCoupleBucketItems(couple.id, currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                } else {
                    repository.observePersonalBucketItems(currentUserId)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val todayKey: String = DailyQuestionDeck.todayKey()

    val todayQuestion: StateFlow<DailyQuestionEntry?> =
        activeCoupleState
            .flatMapLatest { state ->
                val couple = (state as? UiState.Success)?.data
                if (couple != null && couple.id.isNotBlank()) {
                    repository.observeCoupleDailyQuestion(couple.id, currentUserId, todayKey)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(null)
                        }
                } else {
                    repository.observePersonalDailyQuestion(currentUserId, todayKey)
                        .catch { error ->
                            val fsErr = error.unwrapFirestoreCause()
                            if (fsErr == null && error is CancellationException) throw error
                            emit(null)
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = null
            )

    private val _selfWeather = MutableStateFlow<LocalWeatherInfo?>(null)
    val selfWeather: StateFlow<LocalWeatherInfo?> = _selfWeather.asStateFlow()

    private val _partnerWeather = MutableStateFlow<LocalWeatherInfo?>(null)
    val partnerWeather: StateFlow<LocalWeatherInfo?> = _partnerWeather.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _liveReaction = MutableStateFlow<LiveReactionEvent?>(null)
    val liveReaction: StateFlow<LiveReactionEvent?> = _liveReaction.asStateFlow()

    private val _latestDeviceFix = MutableStateFlow<DeviceLocationFix?>(null)
    val latestDeviceFix: StateFlow<DeviceLocationFix?> = _latestDeviceFix.asStateFlow()

    private val _resolvedAddressLabel = MutableStateFlow<String?>(null)
    val resolvedAddressLabel: StateFlow<String?> = _resolvedAddressLabel.asStateFlow()

    private val _isManualPinActive = MutableStateFlow(false)
    val isManualPinActive: StateFlow<Boolean> = _isManualPinActive.asStateFlow()

    private val _isGpsListening = MutableStateFlow(false)
    val isGpsListening: StateFlow<Boolean> = _isGpsListening.asStateFlow()

    private val _locationSearchResults = MutableStateFlow<List<LocationSearchResult>>(emptyList())
    val locationSearchResults: StateFlow<List<LocationSearchResult>> = _locationSearchResults.asStateFlow()

    private val _isSearchingLocation = MutableStateFlow(false)
    val isSearchingLocation: StateFlow<Boolean> = _isSearchingLocation.asStateFlow()

    private var gpsJob: Job? = null
    private var lastPushedPoint: GeoPoint? = null
    private var lastPushedAtMs: Long = 0L
    private var lastGeocodedPoint: GeoPoint? = null
    private var lastSyncedPresenceCoupleId: String? = null

    private var initialNotesSeen = false
    private val notifiedNoteIds = mutableSetOf<String>()

    // Tracks inside/outside state for each active Arrival Zone so transitions trigger only once per crossing
    private val zoneInsideState = mutableMapOf<String, Boolean>()

    init {
        viewModelScope.launch {
            repository.ensureInitialUserProfile(defaultDisplayName, defaultPhotoUrl)
        }

        // Sync couple link & avatar/timezone onto presence document once paired
        viewModelScope.launch {
            activeCoupleState.collect { coupleState ->
                val couple = (coupleState as? UiState.Success)?.data
                val profile = (userProfileState.value as? UiState.Success)?.data
                if (couple != null && profile != null && profile.coupleId != couple.id) {
                    repository.syncCoupleLinkOnProfile(couple.id)
                }
                if (couple != null && lastSyncedPresenceCoupleId != couple.id) {
                    lastSyncedPresenceCoupleId = couple.id
                    repository.updateLiveStatus(
                        statusText = profile?.statusText,
                        photoUrl = defaultPhotoUrl ?: profile?.photoUrl,
                        activeCoupleId = couple.id
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                activeCoupleState,
                presenceList,
                userProfileState,
                _isManualPinActive
            ) { coupleSt, presList, profSt, manualActive ->
                val couple = (coupleSt as? UiState.Success)?.data
                val profile = (profSt as? UiState.Success)?.data
                val shouldShare = if (couple != null) {
                    presList.firstOrNull { it.uid == currentUserId }?.sharingEnabled == true
                } else {
                    profile?.soloSharingEnabled == true
                }
                Triple(couple?.id, shouldShare, manualActive)
            }.collect { (coupleId, shouldShare, manualActive) ->
                if (shouldShare && !manualActive && LocationTracker.hasLocationPermission(appContext)) {
                    startForegroundLocationStream(coupleId)
                } else {
                    stopForegroundLocationStream()
                }
            }
        }

        // Automatically fetch live local weather for self & partner whenever coordinates update
        viewModelScope.launch {
            combine(_latestDeviceFix, presenceList) { fix, pres ->
                val selfPres = pres.firstOrNull { it.uid == currentUserId }
                val partnerPres = pres.firstOrNull { it.uid != currentUserId }
                val myPt = when {
                    fix != null -> GeoPoint(fix.latitude, fix.longitude)
                    selfPres?.hasValidCoordinates() == true -> GeoPoint(selfPres.latitude!!, selfPres.longitude!!)
                    else -> null
                }
                val partnerPt = if (partnerPres?.hasValidCoordinates() == true) {
                    GeoPoint(partnerPres.latitude!!, partnerPres.longitude!!)
                } else {
                    null
                }
                myPt to partnerPt
            }.collect { (myPt, partnerPt) ->
                if (myPt != null) {
                    launch {
                        WeatherService.fetchWeather(myPt.lat, myPt.lon)?.let {
                            _selfWeather.value = it
                        }
                    }
                }
                if (partnerPt != null) {
                    launch {
                        WeatherService.fetchWeather(partnerPt.lat, partnerPt.lon)?.let {
                            _partnerWeather.value = it
                        }
                    }
                } else {
                    _partnerWeather.value = null
                }
            }
        }

        viewModelScope.launch {
            notesList.collect { notes ->
                if (!initialNotesSeen) {
                    if (notes.isNotEmpty() || activeCoupleState.value is UiState.Success) {
                        notifiedNoteIds.addAll(notes.map { it.id })
                        initialNotesSeen = true
                    }
                    return@collect
                }
                notes.filter { it.senderUid != currentUserId && it.id !in notifiedNoteIds }
                    .forEach { newNote ->
                        notifiedNoteIds.add(newNote.id)
                        val title = when (newNote.noteType) {
                            NoteType.SAFE_CHECKIN -> "${newNote.senderName} · I'm Safe"
                            NoteType.ARRIVAL_ALERT -> "${newNote.senderName} · Kabar Tiba"
                            NoteType.POKE_NUDGE -> "Sapaan dari ${newNote.senderName}"
                            else -> "Catatan dari ${newNote.senderName}"
                        }
                        LocalPartnerNotifier.notifyPartnerEvent(
                            context = appContext,
                            notificationId = newNote.id.hashCode(),
                            title = title,
                            body = newNote.body
                        )
                        _liveReaction.value = LiveReactionEvent(
                            id = System.currentTimeMillis(),
                            title = title,
                            body = newNote.body,
                            type = newNote.noteType
                        )
                    }
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearLiveReaction() {
        _liveReaction.value = null
    }

    fun refreshLocationTrackingIfPermitted() {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val shouldShare = if (couple != null) {
            presenceList.value.firstOrNull { it.uid == currentUserId }?.sharingEnabled == true
        } else {
            profile?.soloSharingEnabled == true
        }
        if (shouldShare && !_isManualPinActive.value && LocationTracker.hasLocationPermission(appContext)) {
            startForegroundLocationStream(couple?.id)
        }
    }

    fun forceRefreshHardwareGps() {
        _isManualPinActive.value = false
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        viewModelScope.launch {
            if (!LocationTracker.hasLocationPermission(appContext)) {
                _errorMessage.value = "Izinkan akses lokasi terlebih dahulu untuk membaca GPS."
                return@launch
            }
            val fresh = LocationTracker.fetchFreshCurrentFix(appContext)
            if (fresh != null) {
                handleNewFix(fresh, couple?.id, forcePush = true)
                _feedbackMessage.value = if (LocationTracker.isLikelyEmulatorDefaultGps(fresh.latitude, fresh.longitude)) {
                    "GPS emulator di California. Cari kotamu atau tekan tahan peta."
                } else {
                    "Lokasi diperbarui."
                }
            } else {
                _feedbackMessage.value = "Mencari sinyal GPS…"
            }
            startForegroundLocationStream(couple?.id)
        }
    }

    fun searchLocation(query: String) {
        viewModelScope.launch {
            if (query.trim().length < 2) {
                _locationSearchResults.value = emptyList()
                return@launch
            }
            _isSearchingLocation.value = true
            _locationSearchResults.value = LocationTracker.searchLocations(appContext, query)
            _isSearchingLocation.value = false
        }
    }

    fun clearLocationSearch() {
        _locationSearchResults.value = emptyList()
    }

    fun applyManualLocationPin(latitude: Double, longitude: Double, label: String?) {
        stopForegroundLocationStream()
        _isManualPinActive.value = true
        val manualFix = DeviceLocationFix(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = 10.0
        )
        _latestDeviceFix.value = manualFix
        if (!label.isNullOrBlank()) {
            _resolvedAddressLabel.value = label
        } else {
            viewModelScope.launch {
                _resolvedAddressLabel.value =
                    LocationTracker.reverseGeocodeLabel(appContext, latitude, longitude)
            }
        }

        val couple = (activeCoupleState.value as? UiState.Success)?.data
        viewModelScope.launch {
            if (couple != null) {
                repository.setLocationSharing(
                    coupleId = couple.id,
                    enabled = true,
                    latitude = latitude,
                    longitude = longitude,
                    accuracyMeters = 10.0
                )
            } else {
                repository.setSoloLocationSharing(true)
            }
            evaluateArrivalZones(GeoPoint(latitude, longitude))
            _feedbackMessage.value = if (!label.isNullOrBlank()) {
                "Pin diatur ke $label."
            } else {
                "Pin lokasi disesuaikan."
            }
        }
    }

    private fun startForegroundLocationStream(coupleId: String?) {
        if (gpsJob?.isActive == true) return
        _isGpsListening.value = true
        gpsJob = viewModelScope.launch {
            try {
                LocationTracker.observeDeviceLocation(appContext)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        _isGpsListening.value = false
                    }
                    .collect { fix ->
                        if (!_isManualPinActive.value) {
                            handleNewFix(fix, coupleId, forcePush = false)
                        }
                    }
            } finally {
                _isGpsListening.value = false
            }
        }
    }

    private suspend fun handleNewFix(
        fix: DeviceLocationFix,
        coupleId: String?,
        forcePush: Boolean
    ) {
        _latestDeviceFix.value = fix
        val currentPt = GeoPoint(fix.latitude, fix.longitude)

        // Reverse-geocode area name if moved > 120m or first fix
        val movedForGeocode = lastGeocodedPoint?.let {
            GeoUtils.haversineDistanceKm(it, currentPt) * 1000.0
        } ?: Double.MAX_VALUE
        if (movedForGeocode >= 120.0) {
            lastGeocodedPoint = currentPt
            viewModelScope.launch {
                val resolved = LocationTracker.reverseGeocodeLabel(appContext, fix.latitude, fix.longitude)
                if (!resolved.isNullOrBlank() && !_isManualPinActive.value) {
                    _resolvedAddressLabel.value = resolved
                }
            }
        }

        // Foreground Arrival / Departure Geofence detection
        evaluateArrivalZones(currentPt)

        if (coupleId != null) {
            val now = System.currentTimeMillis()
            val movedMeters = lastPushedPoint?.let {
                GeoUtils.haversineDistanceKm(it, currentPt) * 1000.0
            } ?: Double.MAX_VALUE

            if (forcePush || now - lastPushedAtMs >= 8_000L || movedMeters >= 10.0) {
                val result = repository.updateLiveCoordinates(
                    coupleId = coupleId,
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    accuracyMeters = fix.accuracyMeters
                )
                if (result.isSuccess) {
                    lastPushedPoint = currentPt
                    lastPushedAtMs = now
                }
            }
        }
    }

    private suspend fun evaluateArrivalZones(currentPt: GeoPoint) {
        val activeZones = placesList.value.filter { it.arrivalAlertEnabled }
        if (activeZones.isEmpty()) return

        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val senderName = couple?.myName(currentUserId)
            ?: profile?.nickname?.takeIf { it.isNotBlank() }
            ?: "Kamu"

        for (zone in activeZones) {
            val distMeters = GeoUtils.haversineDistanceKm(
                currentPt,
                GeoPoint(zone.latitude, zone.longitude)
            ) * 1000.0
            val isInside = distMeters <= zone.radiusMeters
            val prevInside = zoneInsideState[zone.id]
            zoneInsideState[zone.id] = isInside

            if (prevInside != null && prevInside != isInside) {
                val actionLabel = if (isInside) "Baru saja tiba di ${zone.title}" else "Baru saja berangkat dari ${zone.title}"
                if (couple != null) {
                    repository.sendArrivalAlert(
                        coupleId = couple.id,
                        memberUids = couple.memberUids,
                        senderName = senderName,
                        placeTitle = zone.title,
                        arrived = isInside
                    )
                } else {
                    repository.addPersonalNote(
                        senderName = senderName,
                        noteType = NoteType.ARRIVAL_ALERT,
                        body = actionLabel,
                        moodTag = if (isInside) "Tiba" else "Berangkat",
                        locationHint = zone.title
                    )
                }
                _liveReaction.value = LiveReactionEvent(
                    id = System.currentTimeMillis(),
                    title = if (isInside) "Tiba di ${zone.title}" else "Berangkat dari ${zone.title}",
                    body = if (couple != null) "Kabar dikirim ke ${couple.partnerName(currentUserId)}." else actionLabel,
                    type = NoteType.ARRIVAL_ALERT
                )
                LocalPartnerNotifier.notifyPartnerEvent(
                    context = appContext,
                    notificationId = ("zone_${zone.id}_$isInside").hashCode(),
                    title = if (isInside) "Kabar Tiba · ${zone.title}" else "Berangkat · ${zone.title}",
                    body = actionLabel
                )
            }
        }
    }

    private fun stopForegroundLocationStream() {
        gpsJob?.cancel()
        gpsJob = null
        _isGpsListening.value = false
        lastPushedPoint = null
        lastPushedAtMs = 0L
    }

    // -------------------------------------------------------------------------
    // Our Places & Arrival Zones Actions
    // -------------------------------------------------------------------------

    fun addPlace(
        title: String,
        category: String,
        note: String?,
        memoryDateEpochMs: Long?,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 250.0,
        arrivalAlertEnabled: Boolean = category == PlaceCategory.ARRIVAL_ZONE,
        photoData: String? = null
    ) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val creatorName = couple?.myName(currentUserId)
            ?: profile?.nickname?.takeIf { it.isNotBlank() }
            ?: "Kamu"
        val cleanTitle = title.trim()
        runAction(
            successMsg = if (arrivalAlertEnabled) {
                "Zona tiba \"$cleanTitle\" aktif."
            } else {
                "\"$cleanTitle\" tersimpan."
            }
        ) {
            repository.addPlace(
                coupleId = couple?.id,
                memberUids = couple?.memberUids,
                creatorName = creatorName,
                title = cleanTitle,
                category = category,
                note = note,
                memoryDateEpochMs = memoryDateEpochMs,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters,
                arrivalAlertEnabled = arrivalAlertEnabled,
                photoData = photoData
            )
        }
    }

    fun togglePlaceArrivalAlert(placeId: String, enabled: Boolean) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        if (!enabled) {
            zoneInsideState.remove(placeId)
        }
        runAction(
            successMsg = if (enabled) "Kabar tiba diaktifkan." else "Kabar tiba dijeda."
        ) {
            repository.togglePlaceArrivalAlert(
                coupleId = couple?.id,
                placeId = placeId,
                enabled = enabled
            )
        }
    }

    fun deletePlace(placeId: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        zoneInsideState.remove(placeId)
        runAction(successMsg = "Tempat dihapus.") {
            repository.deletePlace(coupleId = couple?.id, placeId = placeId)
        }
    }

    // -------------------------------------------------------------------------
    // Live Mood Status & Quick Poke Actions
    // -------------------------------------------------------------------------

    fun updateMyLiveStatus(statusText: String?) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val clean = statusText?.trim()?.takeIf { it.isNotEmpty() }
        runAction(
            successMsg = if (clean != null) "Status: $clean" else "Status dihapus."
        ) {
            repository.updateLiveStatus(
                statusText = clean,
                photoUrl = defaultPhotoUrl ?: profile?.photoUrl,
                activeCoupleId = couple?.id
            )
        }
    }

    fun sendQuickPoke(pokeText: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val cleanPoke = pokeText.trim().ifBlank { "Lagi kangen." }
        if (couple != null) {
            val senderName = couple.myName(currentUserId)
            val partnerName = couple.partnerName(currentUserId)
            viewModelScope.launch {
                _isBusy.value = true
                _errorMessage.value = null
                val res = repository.sendQuickPoke(
                    coupleId = couple.id,
                    memberUids = couple.memberUids,
                    senderName = senderName,
                    pokeText = cleanPoke
                )
                _isBusy.value = false
                res.onSuccess {
                    _liveReaction.value = LiveReactionEvent(
                        id = System.currentTimeMillis(),
                        title = "Sapaan terkirim ke $partnerName",
                        body = "\"$cleanPoke\"",
                        type = NoteType.POKE_NUDGE
                    )
                }.onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Gagal mengirim sapaan."
                }
            }
        } else {
            val senderName = profile?.nickname?.takeIf { it.isNotBlank() } ?: "Kamu"
            viewModelScope.launch {
                _isBusy.value = true
                _errorMessage.value = null
                val res = repository.addPersonalNote(
                    senderName = senderName,
                    noteType = NoteType.POKE_NUDGE,
                    body = cleanPoke,
                    moodTag = "Sapaan"
                )
                _isBusy.value = false
                res.onSuccess {
                    _liveReaction.value = LiveReactionEvent(
                        id = System.currentTimeMillis(),
                        title = "Sapaan tercatat",
                        body = "\"$cleanPoke\"",
                        type = NoteType.POKE_NUDGE
                    )
                }.onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Gagal mencatat sapaan."
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Profile, Pairing, Location Sharing, I'm Safe, Love Notes & Time Together
    // -------------------------------------------------------------------------

    fun saveProfile(
        displayName: String,
        nickname: String,
        cityLabel: String?,
        partnerDraftName: String? = null
    ) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        runAction(successMsg = "Profil disimpan.") {
            repository.saveUserProfile(
                displayName = displayName,
                nickname = nickname,
                cityLabel = cityLabel,
                partnerDraftName = partnerDraftName,
                activeCoupleId = couple?.id,
                existingCoupleMemberNames = couple?.memberNames
            )
        }
    }

    fun createInviteCode() {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val nickname = profile?.nickname ?: "Kamu"
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val res = repository.createInviteCode(nickname)
            _isBusy.value = false
            res.onSuccess { code ->
                _feedbackMessage.value = "Kode $code siap dibagikan."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal membuat kode koneksi."
            }
        }
    }

    fun requestPairingWithCode(rawCode: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val nickname = profile?.nickname ?: "Kamu"
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val res = repository.requestPairingWithCode(rawCode, nickname)
            _isBusy.value = false
            res.onSuccess { creatorName ->
                _feedbackMessage.value = "Permintaan dikirim ke $creatorName."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal menghubungi kode pasangan."
            }
        }
    }

    fun approvePairing(invite: CoupleInvite) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val res = repository.approvePairing(invite, creatorProfile = profile)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Terhubung di KANGEN."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal menyetujui koneksi."
            }
        }
    }

    fun declineOrWithdrawInvite(inviteCode: String) {
        runAction(successMsg = "Permintaan dibatalkan.") {
            repository.declineOrWithdrawInvite(inviteCode)
        }
    }

    fun cancelInvite(inviteCode: String) {
        runAction(successMsg = "Kode dinonaktifkan.") {
            repository.cancelInvite(inviteCode)
        }
    }

    fun setLocationSharing(enabled: Boolean) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        if (!enabled) {
            stopForegroundLocationStream()
            _isManualPinActive.value = false
        }
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val res = if (couple != null) {
                val fix = if (enabled) _latestDeviceFix.value else null
                repository.setLocationSharing(
                    coupleId = couple.id,
                    enabled = enabled,
                    latitude = fix?.latitude,
                    longitude = fix?.longitude,
                    accuracyMeters = fix?.accuracyMeters
                )
            } else {
                repository.setSoloLocationSharing(enabled)
            }
            _isBusy.value = false
            res.onSuccess {
                if (enabled && !_isManualPinActive.value && LocationTracker.hasLocationPermission(appContext)) {
                    startForegroundLocationStream(couple?.id)
                    _feedbackMessage.value = if (couple != null) {
                        "Lokasi langsung aktif."
                    } else {
                        "Lokasi aktif."
                    }
                } else if (!enabled) {
                    _feedbackMessage.value = "Lokasi dijeda."
                }
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal mengubah status lokasi."
            }
        }
    }

    fun sendImSafe(message: String, locationHint: String?) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val effectiveHint = locationHint?.takeIf { it.isNotBlank() } ?: _resolvedAddressLabel.value
        if (couple != null) {
            val senderName = couple.myName(currentUserId)
            runAction(successMsg = "Kabar aman terkirim ke ${couple.partnerName(currentUserId)}.") {
                repository.sendImSafe(
                    coupleId = couple.id,
                    memberUids = couple.memberUids,
                    senderName = senderName,
                    message = message,
                    locationHint = effectiveHint
                )
            }
        } else {
            val senderName = profile?.nickname ?: "Kamu"
            runAction(successMsg = "Kabar aman tercatat.") {
                repository.addPersonalNote(
                    senderName = senderName,
                    noteType = NoteType.SAFE_CHECKIN,
                    body = message.trim().ifBlank { "Sudah sampai dengan selamat." },
                    moodTag = "Sudah Sampai",
                    locationHint = effectiveHint
                )
            }
        }
    }

    fun sendLoveNote(body: String, moodTag: String?, photoData: String? = null) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (couple != null) {
            val senderName = couple.myName(currentUserId)
            runAction(successMsg = "Catatan terkirim.") {
                repository.sendLoveNote(
                    coupleId = couple.id,
                    memberUids = couple.memberUids,
                    senderName = senderName,
                    body = body,
                    moodTag = moodTag,
                    photoData = photoData
                )
            }
        } else {
            val senderName = profile?.nickname ?: "Kamu"
            runAction(successMsg = "Catatan tersimpan.") {
                repository.addPersonalNote(
                    senderName = senderName,
                    noteType = NoteType.LOVE_NOTE,
                    body = body,
                    moodTag = moodTag,
                    photoData = photoData
                )
            }
        }
    }

    fun toggleNotePin(noteId: String, currentlyPinned: Boolean) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = repository.toggleNotePin(
                coupleId = couple?.id,
                noteId = noteId,
                pinned = !currentlyPinned
            )
            result.onSuccess {
                _feedbackMessage.value = if (!currentlyPinned) "Catatan disimpan ke favorit." else "Dilepas dari favorit."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal memperbarui favorit."
            }
        }
    }

    fun toggleNoteReaction(noteId: String, currentMyReaction: String?, reactionKey: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val existingReactions = notesList.value.firstOrNull { it.id == noteId }?.reactions ?: emptyMap()
        val nextReaction = if (currentMyReaction == reactionKey) null else reactionKey
        viewModelScope.launch {
            repository.setNoteReaction(
                coupleId = couple?.id,
                noteId = noteId,
                existingReactions = existingReactions,
                reactionKey = nextReaction
            ).onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal mengirim reaksi."
            }
        }
    }

    fun addBucketItem(title: String, category: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val profile = (userProfileState.value as? UiState.Success)?.data
        val creatorName = couple?.myName(currentUserId) ?: profile?.nickname ?: "Kamu"
        runAction(successMsg = "Rencana ditambahkan.") {
            repository.addBucketItem(
                coupleId = couple?.id,
                memberUids = couple?.memberUids ?: emptyList(),
                creatorName = creatorName,
                title = title,
                category = category
            )
        }
    }

    fun toggleBucketItem(itemId: String, completed: Boolean) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.toggleBucketItem(
                coupleId = couple?.id,
                itemId = itemId,
                completed = completed
            ).onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal memperbarui rencana."
            }
        }
    }

    fun deleteBucketItem(itemId: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        runAction(successMsg = "Rencana dihapus.") {
            repository.deleteBucketItem(
                coupleId = couple?.id,
                itemId = itemId
            )
        }
    }

    fun submitDailyAnswer(answer: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        val dayKey = todayKey
        val prompt = DailyQuestionDeck.promptForDay(dayKey)
        val existingAnswers = todayQuestion.value?.answers
        runAction(successMsg = "Jawabanmu tersimpan.") {
            repository.submitDailyAnswer(
                coupleId = couple?.id,
                memberUids = couple?.memberUids ?: emptyList(),
                dayKey = dayKey,
                promptText = prompt,
                existingAnswers = existingAnswers,
                answerText = answer
            )
        }
    }

    fun markNoteRead(noteId: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.markNoteRead(couple.id, noteId)
        }
    }

    fun deleteOwnNote(noteId: String) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        if (couple != null) {
            runAction(successMsg = "Catatan dihapus.") {
                repository.deleteOwnNote(couple.id, noteId)
            }
        } else {
            runAction(successMsg = "Catatan dihapus.") {
                repository.deletePersonalNote(noteId)
            }
        }
    }

    fun updateTimeTogether(
        partnerDraftName: String?,
        relationshipStartEpochMs: Long?,
        lastMetEpochMs: Long?,
        nextMeetEpochMs: Long?,
        nextMeetLabel: String?
    ) {
        val couple = (activeCoupleState.value as? UiState.Success)?.data
        if (couple != null) {
            runAction(successMsg = "Penanda waktu disimpan.") {
                repository.updateTimeTogether(
                    coupleId = couple.id,
                    relationshipStartEpochMs = relationshipStartEpochMs,
                    lastMetEpochMs = lastMetEpochMs,
                    nextMeetEpochMs = nextMeetEpochMs,
                    nextMeetLabel = nextMeetLabel
                )
            }
        } else {
            runAction(successMsg = "Penanda waktu disimpan.") {
                repository.updateSoloTimeTogether(
                    partnerDraftName = partnerDraftName,
                    relationshipStartEpochMs = relationshipStartEpochMs,
                    lastMetEpochMs = lastMetEpochMs,
                    nextMeetEpochMs = nextMeetEpochMs,
                    nextMeetLabel = nextMeetLabel
                )
            }
        }
    }

    fun disconnectCouple() {
        val couple = (activeCoupleState.value as? UiState.Success)?.data ?: return
        stopForegroundLocationStream()
        _isManualPinActive.value = false
        zoneInsideState.clear()
        runAction(successMsg = "Koneksi diputus.") {
            repository.disconnectCouple(couple.id)
        }
    }

    private fun runAction(
        successMsg: String? = null,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successMsg != null) _feedbackMessage.value = successMsg
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Terjadi kesalahan. Silakan coba lagi."
            }
        }
    }

    override fun onCleared() {
        stopForegroundLocationStream()
        super.onCleared()
    }
}
