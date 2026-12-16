package com.example.ui.privacy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat
import com.example.data.AppBackdropStyle
import com.example.data.AppThemeMode
import com.example.data.CoupleSpace
import com.example.data.KangenAppearanceSettings
import com.example.data.PartnerPresence
import com.example.data.UserProfile
import com.example.domain.LocationTracker
import com.example.ui.components.BouncyButton
import com.example.ui.components.KangenBackdrop
import com.example.ui.components.TactileCard
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.sunnyTextFieldColors
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.FreshMintDeep
import com.example.ui.theme.KangenTheme

@Composable
fun PrivacyScreen(
    currentUserId: String,
    profile: UserProfile,
    couple: CoupleSpace?,
    selfPresence: PartnerPresence?,
    placesCount: Int,
    activeArrivalZoneCount: Int,
    appearanceSettings: KangenAppearanceSettings,
    isBusy: Boolean,
    hasPendingInviteAction: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectBackdropStyle: (AppBackdropStyle) -> Unit,
    onSetLocationSharing: (Boolean) -> Unit,
    onPermissionGranted: () -> Unit,
    onSaveProfile: (displayName: String, nickname: String, cityLabel: String?, partnerDraftName: String?) -> Unit,
    onOpenPairing: () -> Unit,
    onDisconnectCouple: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var hasLocationPerm by remember {
        mutableStateOf(LocationTracker.hasLocationPermission(context))
    }
    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val locLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPerm = ok
        if (ok) {
            onSetLocationSharing(true)
            onPermissionGranted()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    val isSharingActive = if (couple != null) {
        selfPresence?.sharingEnabled == true
    } else {
        profile.soloSharingEnabled
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }

    var draftDisplayName by rememberSaveable(profile.displayName) { mutableStateOf(profile.displayName) }
    var draftNickname by rememberSaveable(profile.nickname) { mutableStateOf(profile.nickname) }
    var draftCity by rememberSaveable(profile.cityLabel) { mutableStateOf(profile.cityLabel.orEmpty()) }
    var draftPartnerName by rememberSaveable(profile.partnerDraftName) {
        mutableStateOf(profile.partnerDraftName.orEmpty())
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Column {
                Text(
                    text = "SETELAN",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.tangerine
                )
                Text(
                    text = "Ruang & Tampilan",
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.ink
                )
            }

            // 1. Appearance: Theme Mode (Light / Dark / Auto) & Unique Backdrop Gallery
            TactileCard(
                containerColor = p.card.copy(alpha = 0.94f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = p.tangerineSoft,
                        border = BorderStroke(1.dp, p.tangerine.copy(alpha = 0.4f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = p.tangerine,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "TAMPILAN",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.tangerine
                        )
                        Text(
                            text = "Tema & Latar Belakang",
                            style = MaterialTheme.typography.titleLarge,
                            color = p.ink
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Tema (Otomatis / Terang / Gelap)
                Text(
                    text = "Mode warna",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.mutedInk
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(AppThemeMode.LIGHT, "Terang", Icons.Rounded.LightMode),
                        Triple(AppThemeMode.DARK, "Gelap", Icons.Rounded.DarkMode),
                        Triple(AppThemeMode.SYSTEM, "Otomatis", Icons.Rounded.BrightnessAuto)
                    ).forEach { (mode, label, icon) ->
                        val selected = appearanceSettings.themeMode == mode
                        ThemeModeChip(
                            icon = icon,
                            label = label,
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectThemeMode(mode)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_${mode.storageKey}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Desain Latar Belakang Gallery
                Text(
                    text = "Desain latar",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.mutedInk
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppBackdropStyle.entries.forEach { style ->
                        BackdropPreviewTile(
                            style = style,
                            isDarkPreview = p.isDark,
                            selected = appearanceSettings.backdropStyle == style,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectBackdropStyle(style)
                            },
                            modifier = Modifier.testTag("backdrop_style_${style.storageKey}")
                        )
                    }
                }
            }

            // 2. Couple Connection Status Card
            if (couple == null) {
                TactileCard(
                    containerColor = p.sunnySoft.copy(alpha = 0.94f),
                    borderColor = p.sunny,
                    shadowColor = p.sunny.copy(alpha = 0.35f),
                    cornerRadius = 26.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = p.card,
                            border = BorderStroke(1.2.dp, p.sunny),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = p.sunnyDeep,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasPendingInviteAction) "Permintaan Masuk" else "Belum Terhubung",
                                style = MaterialTheme.typography.titleLarge,
                                color = p.ink
                            )
                            Text(
                                text = "Hubungkan pasangan kapan saja.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.sunnyDeep
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    BouncyButton(
                        onClick = onOpenPairing,
                        enabled = !isBusy,
                        containerColor = if (hasPendingInviteAction) p.mint else p.tangerine,
                        lipColor = if (hasPendingInviteAction) FreshMintDeep else p.tangerinePressed,
                        contentColor = CrispWhite,
                        height = 50.dp,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("privacy_open_pairing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasPendingInviteAction) "Lihat Permintaan" else "Hubungkan",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                val partnerName = couple.partnerName(currentUserId)
                TactileCard(
                    containerColor = p.mintSoft.copy(alpha = 0.94f),
                    borderColor = p.mint,
                    shadowColor = p.mint.copy(alpha = 0.32f),
                    cornerRadius = 26.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TERHUBUNG",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.mintDeep
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${couple.myName(currentUserId)} & $partnerName",
                                style = MaterialTheme.typography.titleLarge,
                                color = p.ink
                            )
                            Text(
                                text = "Ruang privat berdua aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.mintDeep
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Aktif terhubung",
                            tint = p.mint,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = { showDisconnectDialog = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, p.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("disconnect_couple_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            tint = p.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Putuskan Koneksi Pasangan", color = p.error)
                    }
                }
            }

            // 3. Live Location Privacy Switch Card
            TactileCard(
                containerColor = p.card.copy(alpha = 0.94f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 24.dp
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
                            color = p.skySoft,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = p.sky,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Lokasi Langsung",
                                style = MaterialTheme.typography.titleMedium,
                                color = p.ink
                            )
                            Text(
                                text = "Koordinat terhapus otomatis saat dijeda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.mutedInk
                            )
                        }
                    }

                    Switch(
                        checked = isSharingActive,
                        enabled = !isBusy,
                        onCheckedChange = { enable ->
                            if (enable && !hasLocationPerm) {
                                locLauncher.launch(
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
                        modifier = Modifier.testTag("privacy_sharing_switch")
                    )
                }
            }

            // 4. Device Permissions Card
            TactileCard(
                containerColor = p.card.copy(alpha = 0.94f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "Izin Perangkat",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink
                )
                Spacer(modifier = Modifier.height(12.dp))

                PermissionStatusRow(
                    icon = Icons.Rounded.LocationOn,
                    title = "Lokasi GPS",
                    subtitle = if (hasLocationPerm) "Aktif saat aplikasi dibuka" else "Dibutuhkan untuk peta",
                    granted = hasLocationPerm,
                    onRequest = {
                        locLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                PermissionStatusRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifikasi",
                    subtitle = if (hasNotifPerm) "Aktif untuk kabar pasangan" else "Untuk sapaan & kabar tiba",
                    granted = hasNotifPerm,
                    onRequest = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }

            // 5. Profile & Account Card
            TactileCard(
                containerColor = p.card.copy(alpha = 0.94f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 24.dp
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
                            photoUrl = profile.photoUrl,
                            name = profile.nickname.ifBlank { profile.displayName.ifBlank { "K" } },
                            accentColor = p.tangerine,
                            size = 50.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROFIL",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.tangerine
                            )
                            Text(
                                text = profile.nickname.ifBlank { profile.displayName.ifBlank { "Kamu" } },
                                style = MaterialTheme.typography.titleLarge,
                                color = p.ink
                            )
                            val metaLine = listOfNotNull(
                                profile.displayName.takeIf { it.isNotBlank() },
                                profile.cityLabel?.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (metaLine.isNotBlank()) {
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.mutedInk
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            draftDisplayName = profile.displayName
                            draftNickname = profile.nickname
                            draftCity = profile.cityLabel.orEmpty()
                            draftPartnerName = profile.partnerDraftName.orEmpty()
                            showEditProfileDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, p.border),
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ubah profil",
                            tint = p.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ubah", color = p.ink)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.sunnySoft,
                        border = BorderStroke(1.dp, p.sunny.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$placesCount Tempat · $activeArrivalZoneCount Zona Tiba",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.sunnyDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    if (!profile.statusText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.skySoft,
                            border = BorderStroke(1.dp, p.sky.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = profile.statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = p.skyDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, p.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = p.mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar Akun", color = p.mutedInk)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Ubah Profilmu",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftNickname,
                        onValueChange = { draftNickname = it.take(30) },
                        label = { Text("Nama panggilan") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftDisplayName,
                        onValueChange = { draftDisplayName = it.take(50) },
                        label = { Text("Nama lengkap") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftCity,
                        onValueChange = { draftCity = it.take(40) },
                        label = { Text("Kota saat ini (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (couple == null) {
                        OutlinedTextField(
                            value = draftPartnerName,
                            onValueChange = { draftPartnerName = it.take(30) },
                            label = { Text("Nama panggilan pasangan (opsional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = sunnyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        val safeNick = draftNickname.trim().ifBlank { "Kamu" }
                        val safeName = draftDisplayName.trim().ifBlank { safeNick }
                        onSaveProfile(
                            safeName,
                            safeNick,
                            draftCity.trim().takeIf { it.isNotEmpty() },
                            draftPartnerName.trim().takeIf { it.isNotEmpty() }
                        )
                        showEditProfileDialog = false
                    },
                    containerColor = p.tangerine,
                    lipColor = p.tangerinePressed,
                    contentColor = CrispWhite,
                    height = 46.dp,
                    cornerRadius = 14.dp
                ) {
                    Text("Simpan", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        )
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Putuskan Koneksi?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.error
                )
            },
            text = {
                Text(
                    text = "Berbagi lokasi dihentikan dan koordinatmu langsung dihapus.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.ink
                )
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        showDisconnectDialog = false
                        onDisconnectCouple()
                    },
                    containerColor = p.error,
                    lipColor = p.error,
                    contentColor = CrispWhite,
                    height = 46.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.testTag("confirm_disconnect_button")
                ) {
                    Text("Ya, Putuskan", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        )
    }
}

@Composable
private fun ThemeModeChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "theme_chip_scale"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) p.tangerineSoft else p.softButter,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) p.tangerine else p.border
        ),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) p.tangerine else p.mutedInk,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) p.ink else p.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BackdropPreviewTile(
    style: AppBackdropStyle,
    isDarkPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "backdrop_tile_scale"
    )

    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier
            .width(126.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.2.dp,
                color = if (selected) p.tangerine else p.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                KangenBackdrop(
                    style = style,
                    isDark = isDarkPreview,
                    animate = false,
                    modifier = Modifier.fillMaxSize()
                )
                // Tiny floating miniature card silhouette so users see how cards sit over the design
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = p.card.copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, p.border),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .width(64.dp)
                        .height(22.dp)
                ) {}

                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = p.tangerine,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Aktif",
                            tint = CrispWhite,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = style.titleId,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) p.tangerine else p.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Text(
            text = style.subtitleId,
            style = MaterialTheme.typography.labelSmall,
            color = p.mutedInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    val p = KangenTheme.colors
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
                color = if (granted) p.mintSoft else p.softButter,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) p.mint else p.tangerine,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.mutedInk
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Surface(
                shape = CircleShape,
                color = p.mintSoft,
                border = BorderStroke(1.dp, p.mint)
            ) {
                Text(
                    text = "Aktif",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.mintDeep,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        } else {
            TextButton(onClick = onRequest) {
                Text("Izinkan", color = p.tangerine)
            }
        }
    }
}
