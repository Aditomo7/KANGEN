package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.background
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppBackdropStyle
import com.example.data.AppThemeMode
import com.example.data.InviteStatus
import com.example.data.KangenAppearanceSettings
import com.example.data.KangenRepository
import com.example.data.NoteType
import com.example.data.ThemePreferencesRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.domain.CameraTarget
import com.example.domain.GeoPoint
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.KangenBackdrop
import com.example.ui.components.KangenFloatingStatusPill
import com.example.ui.components.KangenLaunchSplashOverlay
import com.example.ui.components.LiveReactionBanner
import com.example.ui.map.LiveMapScreen
import com.example.ui.notes.LoveNotesScreen
import com.example.ui.onboarding.PairingSheetContent
import com.example.ui.places.OurPlacesScreen
import com.example.ui.privacy.PrivacyScreen
import com.example.ui.theme.KangenTheme
import com.example.ui.time.TimeTogetherScreen
import com.example.ui.viewmodel.KangenViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class KangenTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    MAP("peta", "Peta", Icons.Rounded.Explore),
    PLACES("tempat", "Tempat", Icons.Rounded.BookmarkAdded),
    NOTES("notes", "Catatan", Icons.Rounded.MarkEmailRead),
    TIME("waktu", "Waktu", Icons.Rounded.AccessTimeFilled),
    PRIVACY("privasi", "Setelan", Icons.Rounded.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            KangenAppRoot()
        }
    }
}

@Composable
private fun KangenAppRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val themeRepo = remember(appContext) { ThemePreferencesRepository(appContext) }
    val appearanceSettings by themeRepo.settingsFlow.collectAsStateWithLifecycle(
        initialValue = KangenAppearanceSettings()
    )

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (showLaunchSplash) {
            delay(1250L)
            showLaunchSplash = false
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    KangenTheme(
        themeMode = appearanceSettings.themeMode,
        backdropStyle = appearanceSettings.backdropStyle
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthenticated = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                AuthenticatedKangenApp(
                    currentUserId = user.uid,
                    googleDisplayName = user.displayName.orEmpty(),
                    googlePhotoUrl = user.photoUrl?.toString(),
                    appearanceSettings = appearanceSettings,
                    onSelectThemeMode = { mode ->
                        scope.launch { themeRepo.setThemeMode(mode) }
                    },
                    onSelectBackdropStyle = { style ->
                        scope.launch { themeRepo.setBackdropStyle(style) }
                    },
                    onSignedOut = { currentUser = null }
                )
            }

            KangenLaunchSplashOverlay(
                visible = showLaunchSplash,
                backdropStyle = appearanceSettings.backdropStyle
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedKangenApp(
    currentUserId: String,
    googleDisplayName: String,
    googlePhotoUrl: String?,
    appearanceSettings: KangenAppearanceSettings,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectBackdropStyle: (AppBackdropStyle) -> Unit,
    onSignedOut: () -> Unit
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val repository = remember(appContext) { KangenRepository(appContext) }

    val viewModel: KangenViewModel = viewModel(
        key = "kangen_vm_$currentUserId",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return KangenViewModel(
                    currentUserId = currentUserId,
                    defaultDisplayName = googleDisplayName,
                    defaultPhotoUrl = googlePhotoUrl,
                    repository = repository,
                    appContext = appContext
                ) as T
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val coupleState by viewModel.activeCoupleState.collectAsStateWithLifecycle()
    val createdInvites by viewModel.createdInvites.collectAsStateWithLifecycle()
    val requestedInvites by viewModel.requestedInvites.collectAsStateWithLifecycle()
    val presenceList by viewModel.presenceList.collectAsStateWithLifecycle()
    val notesList by viewModel.notesList.collectAsStateWithLifecycle()
    val placesList by viewModel.placesList.collectAsStateWithLifecycle()
    val bucketItems by viewModel.bucketItems.collectAsStateWithLifecycle()
    val todayQuestion by viewModel.todayQuestion.collectAsStateWithLifecycle()
    val selfWeather by viewModel.selfWeather.collectAsStateWithLifecycle()
    val partnerWeather by viewModel.partnerWeather.collectAsStateWithLifecycle()
    val latestDeviceFix by viewModel.latestDeviceFix.collectAsStateWithLifecycle()
    val resolvedAddressLabel by viewModel.resolvedAddressLabel.collectAsStateWithLifecycle()
    val isManualPinActive by viewModel.isManualPinActive.collectAsStateWithLifecycle()
    val locationSearchResults by viewModel.locationSearchResults.collectAsStateWithLifecycle()
    val isSearchingLocation by viewModel.isSearchingLocation.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val liveReaction by viewModel.liveReaction.collectAsStateWithLifecycle()

    val unreadNotesCount = remember(notesList, currentUserId) {
        notesList.count { it.senderUid != currentUserId && !it.readByPartner }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }
    LaunchedEffect(errorMessage) {
        val msg = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearError()
    }

    val resolvedProfile: UserProfile = (profileState as? UiState.Success)?.data
        ?: UserProfile(
            id = currentUserId,
            uid = currentUserId,
            displayName = googleDisplayName.ifBlank { "Kamu" },
            nickname = googleDisplayName.trim().substringBefore(" ").ifBlank { "Kamu" },
            photoUrl = googlePhotoUrl
        )

    val activeCouple = (coupleState as? UiState.Success)?.data
    val isInitialCloudLoading = profileState is UiState.Loading || coupleState is UiState.Loading
    val hasPendingInviteAction = createdInvites.any { it.status == InviteStatus.AWAITING_APPROVAL }

    var selectedTab by rememberSaveable { mutableStateOf(KangenTab.MAP) }
    var showPairingSheet by rememberSaveable { mutableStateOf(false) }

    // Cross-tab smooth fly-to bridge ("Buka di Peta" from OurPlacesScreen -> LiveMapScreen)
    var pendingMapFocusTarget by remember { mutableStateOf<CameraTarget?>(null) }
    var pendingMapFocusId by remember { mutableIntStateOf(0) }
    var pendingSelectedPlaceId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeCouple?.id) {
        if (activeCouple != null && showPairingSheet) {
            showPairingSheet = false
        }
    }

    BackHandler(enabled = selectedTab != KangenTab.MAP) {
        selectedTab = KangenTab.MAP
    }

    val selfPresence = presenceList.firstOrNull { it.uid == currentUserId }
    val currentUserGeo = remember(latestDeviceFix, selfPresence) {
        when {
            latestDeviceFix != null -> GeoPoint(latestDeviceFix!!.latitude, latestDeviceFix!!.longitude)
            selfPresence?.hasValidCoordinates() == true -> GeoPoint(selfPresence.latitude!!, selfPresence.longitude!!)
            else -> null
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        // Full-bleed bespoke editorial backdrop beneath all screens
        KangenBackdrop(
            style = appearanceSettings.backdropStyle,
            isDark = p.isDark,
            animate = selectedTab != KangenTab.MAP,
            modifier = Modifier.fillMaxSize()
        )

        val tabContent: @Composable (Modifier) -> Unit = { contentMod ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "kangen_tab_transition",
                modifier = contentMod
            ) { tab ->
                when (tab) {
                    KangenTab.MAP -> LiveMapScreen(
                        currentUserId = currentUserId,
                        profile = resolvedProfile,
                        couple = activeCouple,
                        presenceList = presenceList,
                        placesList = placesList,
                        latestDeviceFix = latestDeviceFix,
                        resolvedAddressLabel = resolvedAddressLabel,
                        isManualPinActive = isManualPinActive,
                        locationSearchResults = locationSearchResults,
                        isSearchingLocation = isSearchingLocation,
                        isBusy = isBusy,
                        hasPendingInviteAction = hasPendingInviteAction,
                        selfWeather = selfWeather,
                        partnerWeather = partnerWeather,
                        externalFocusTarget = pendingMapFocusTarget,
                        externalFocusCommandId = pendingMapFocusId,
                        externalSelectedPlaceId = pendingSelectedPlaceId,
                        onSetLocationSharing = viewModel::setLocationSharing,
                        onPermissionGranted = viewModel::refreshLocationTrackingIfPermitted,
                        onForceRefreshGps = viewModel::forceRefreshHardwareGps,
                        onSearchLocation = viewModel::searchLocation,
                        onClearLocationSearch = viewModel::clearLocationSearch,
                        onApplyManualPin = viewModel::applyManualLocationPin,
                        onAddPlaceQuick = { title, category, note, lat, lon, arrivalEnabled ->
                            viewModel.addPlace(
                                title = title,
                                category = category,
                                note = note,
                                memoryDateEpochMs = null,
                                latitude = lat,
                                longitude = lon,
                                radiusMeters = 250.0,
                                arrivalAlertEnabled = arrivalEnabled,
                                photoData = null
                            )
                        },
                        onTogglePlaceArrival = viewModel::togglePlaceArrivalAlert,
                        onUpdateLiveStatus = viewModel::updateMyLiveStatus,
                        onSendQuickPoke = viewModel::sendQuickPoke,
                        onSendImSafe = viewModel::sendImSafe,
                        onOpenPairing = { showPairingSheet = true }
                    )

                    KangenTab.PLACES -> OurPlacesScreen(
                        currentUserId = currentUserId,
                        couple = activeCouple,
                        places = placesList,
                        currentUserLocation = currentUserGeo,
                        resolvedAddressLabel = resolvedAddressLabel,
                        locationSearchResults = locationSearchResults,
                        isSearchingLocation = isSearchingLocation,
                        isInitialLoading = isInitialCloudLoading,
                        isBusy = isBusy,
                        onAddPlace = viewModel::addPlace,
                        onToggleArrivalAlert = viewModel::togglePlaceArrivalAlert,
                        onDeletePlace = viewModel::deletePlace,
                        onViewOnMap = { place ->
                            pendingMapFocusTarget = CameraTarget(
                                GeoPoint(place.latitude, place.longitude),
                                15.4f
                            )
                            pendingSelectedPlaceId = place.id
                            pendingMapFocusId++
                            selectedTab = KangenTab.MAP
                        },
                        onSearchLocation = viewModel::searchLocation,
                        onClearLocationSearch = viewModel::clearLocationSearch
                    )

                    KangenTab.NOTES -> LoveNotesScreen(
                        currentUserId = currentUserId,
                        profile = resolvedProfile,
                        couple = activeCouple,
                        notes = notesList,
                        isInitialLoading = isInitialCloudLoading,
                        isBusy = isBusy,
                        onSendLoveNote = viewModel::sendLoveNote,
                        onSendQuickPoke = viewModel::sendQuickPoke,
                        onMarkNoteRead = viewModel::markNoteRead,
                        onTogglePin = viewModel::toggleNotePin,
                        onToggleReaction = viewModel::toggleNoteReaction,
                        onDeleteOwnNote = viewModel::deleteOwnNote,
                        onOpenPairing = { showPairingSheet = true }
                    )

                    KangenTab.TIME -> TimeTogetherScreen(
                        currentUserId = currentUserId,
                        profile = resolvedProfile,
                        couple = activeCouple,
                        todayKey = viewModel.todayKey,
                        todayQuestion = todayQuestion,
                        bucketItems = bucketItems,
                        isInitialLoading = isInitialCloudLoading,
                        isBusy = isBusy,
                        onUpdateDates = viewModel::updateTimeTogether,
                        onSubmitDailyAnswer = viewModel::submitDailyAnswer,
                        onAddBucketItem = viewModel::addBucketItem,
                        onToggleBucketItem = viewModel::toggleBucketItem,
                        onDeleteBucketItem = viewModel::deleteBucketItem,
                        onOpenPairing = { showPairingSheet = true }
                    )

                    KangenTab.PRIVACY -> PrivacyScreen(
                        currentUserId = currentUserId,
                        profile = resolvedProfile,
                        couple = activeCouple,
                        selfPresence = selfPresence,
                        placesCount = placesList.size,
                        activeArrivalZoneCount = placesList.count { it.arrivalAlertEnabled },
                        appearanceSettings = appearanceSettings,
                        isBusy = isBusy,
                        hasPendingInviteAction = hasPendingInviteAction,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectBackdropStyle = onSelectBackdropStyle,
                        onSetLocationSharing = viewModel::setLocationSharing,
                        onPermissionGranted = viewModel::refreshLocationTrackingIfPermitted,
                        onSaveProfile = viewModel::saveProfile,
                        onOpenPairing = { showPairingSheet = true },
                        onDisconnectCouple = viewModel::disconnectCouple,
                        onSignOut = {
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                    )
                }
            }
        }

        if (useRail) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = p.ink,
                            contentColor = p.canvas,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = p.card.copy(alpha = 0.96f),
                        contentColor = p.ink,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        KangenTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            val (activeBg, activeTint) = tabColors(tab)
                            val showBadge = tab == KangenTab.NOTES && unreadNotesCount > 0
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (showBadge) {
                                                Badge(containerColor = p.tangerine) {
                                                    Text(
                                                        text = unreadNotesCount.coerceAtMost(9).toString(),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = activeTint,
                                    selectedTextColor = p.ink,
                                    indicatorColor = activeBg,
                                    unselectedIconColor = p.mutedInk,
                                    unselectedTextColor = p.mutedInk
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                    tabContent(Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = p.ink,
                            contentColor = p.canvas,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                },
                bottomBar = {
                    SunnyPlayfulBottomBar(
                        selectedTab = selectedTab,
                        unreadNotesCount = unreadNotesCount,
                        onSelectTab = { selectedTab = it }
                    )
                }
            ) { innerPadding ->
                tabContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }

        // Global Celebratory Live Reaction Banner
        val reaction = liveReaction
        val bannerAccent = when (reaction?.type) {
            NoteType.SAFE_CHECKIN, NoteType.ARRIVAL_ALERT -> p.mint
            NoteType.POKE_NUDGE -> p.sunny
            else -> p.tangerine
        }
        val bannerBg = when (reaction?.type) {
            NoteType.SAFE_CHECKIN, NoteType.ARRIVAL_ALERT -> p.mintSoft
            NoteType.POKE_NUDGE -> p.sunnySoft
            else -> p.tangerineSoft
        }
        LiveReactionBanner(
            title = reaction?.title,
            body = reaction?.body,
            accentColor = bannerAccent,
            containerColor = bannerBg,
            visible = reaction != null,
            onDismiss = viewModel::clearLiveReaction,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .widthIn(max = 540.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Subtle flagship floating sync pill during cloud actions
        KangenFloatingStatusPill(
            visible = isBusy && reaction == null,
            label = "Menyinkronkan…",
            accentColor = p.tangerine,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        )
    }

    // Non-blocking optional Pairing ModalBottomSheet accessible anytime
    if (showPairingSheet && activeCouple == null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPairingSheet = false },
            sheetState = sheetState,
            containerColor = p.canvas,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            PairingSheetContent(
                profile = resolvedProfile,
                createdInvites = createdInvites,
                requestedInvites = requestedInvites,
                isBusy = isBusy,
                onCreateInvite = viewModel::createInviteCode,
                onRequestCode = viewModel::requestPairingWithCode,
                onApproveInvite = viewModel::approvePairing,
                onDeclineInvite = viewModel::declineOrWithdrawInvite,
                onCancelInvite = viewModel::cancelInvite,
                onDismiss = { showPairingSheet = false }
            )
        }
    }
}

@Composable
private fun tabColors(tab: KangenTab): Pair<Color, Color> {
    val p = KangenTheme.colors
    return when (tab) {
        KangenTab.MAP -> p.skySoft to p.sky
        KangenTab.PLACES -> p.sunnySoft to p.sunnyDeep
        KangenTab.NOTES -> p.tangerineSoft to p.tangerine
        KangenTab.TIME -> p.sunnySoft to p.ink
        KangenTab.PRIVACY -> p.mintSoft to p.mint
    }
}

@Composable
private fun SunnyPlayfulBottomBar(
    selectedTab: KangenTab,
    unreadNotesCount: Int,
    onSelectTab: (KangenTab) -> Unit
) {
    val p = KangenTheme.colors
    Surface(
        color = p.card.copy(alpha = 0.97f),
        border = BorderStroke(1.2.dp, p.border),
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KangenTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val (activeBg, activeTint) = tabColors(tab)
                val showBadge = tab == KangenTab.NOTES && unreadNotesCount > 0
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tab_bounce_${tab.route}"
                )

                Surface(
                    shape = CircleShape,
                    color = if (isSelected) activeBg else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.2.dp, activeTint.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.route}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(
                            horizontal = if (isSelected) 13.dp else 11.dp,
                            vertical = 10.dp
                        )
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) activeTint else p.mutedInk,
                                modifier = Modifier.size(21.dp)
                            )
                            if (showBadge) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(p.tangerine)
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandHorizontally(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(150)),
                            exit = shrinkHorizontally(tween(140)) + fadeOut(tween(100))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.ink
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
