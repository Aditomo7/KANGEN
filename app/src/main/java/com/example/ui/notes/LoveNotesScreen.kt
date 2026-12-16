package com.example.ui.notes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CoupleNote
import com.example.data.CoupleSpace
import com.example.data.NoteReaction
import com.example.data.NoteType
import com.example.data.UserProfile
import com.example.domain.GeoUtils
import com.example.domain.PhotoEncoder
import com.example.ui.components.AnimatedSunnyCompanionBanner
import com.example.ui.components.BouncyButton
import com.example.ui.components.KangenBouncingDots
import com.example.ui.components.KangenFeedSkeletonList
import com.example.ui.components.PokeRippleOverlay
import com.example.ui.components.PolaroidPhotoCard
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.TactileCard
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.sunnyTextFieldColors
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SunnyYellowDeep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MOOD_OPTIONS = listOf(
    "Kangen",
    "Semangat",
    "Baru Sampai",
    "Pagi",
    "Malam",
    "Cerita"
)

private val QUICK_POKES = listOf(
    "Lagi kangen",
    "Peluk jauh",
    "Lagi apa?",
    "Semangat ya"
)

@Composable
fun LoveNotesScreen(
    currentUserId: String,
    profile: UserProfile?,
    couple: CoupleSpace?,
    notes: List<CoupleNote>,
    isInitialLoading: Boolean = false,
    isBusy: Boolean,
    onSendLoveNote: (body: String, moodTag: String?, photoData: String?) -> Unit,
    onSendQuickPoke: (pokeText: String) -> Unit,
    onMarkNoteRead: (String) -> Unit,
    onTogglePin: (noteId: String, currentlyPinned: Boolean) -> Unit,
    onToggleReaction: (noteId: String, currentMyReaction: String?, reactionKey: String) -> Unit,
    onDeleteOwnNote: (String) -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val myName = couple?.myName(currentUserId)
        ?: profile?.nickname?.takeIf { it.isNotBlank() }
        ?: "Kamu"
    val partnerName = couple?.partnerName(currentUserId)
        ?: profile?.partnerDraftName?.takeIf { it.isNotBlank() }
        ?: "Pasanganmu"

    var noteBody by rememberSaveable { mutableStateOf("") }
    var selectedMood by rememberSaveable { mutableStateOf<String?>(null) }
    var attachedPhotoData by remember { mutableStateOf<String?>(null) }
    var isEncodingPhoto by remember { mutableStateOf(false) }
    var showPinnedOnly by rememberSaveable { mutableStateOf(false) }
    var sparkleTrigger by remember { mutableIntStateOf(0) }
    var pokeRippleTrigger by remember { mutableIntStateOf(0) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingPhoto = true
                val encoded = withContext(Dispatchers.IO) {
                    PhotoEncoder.encodeUriToDataUri(context, uri)
                }
                attachedPhotoData = encoded
                isEncodingPhoto = false
            }
        }
    }

    val pinnedCount = remember(notes) { notes.count { it.pinned } }
    val visibleNotes = remember(notes, showPinnedOnly) {
        if (showPinnedOnly) notes.filter { it.pinned } else notes
    }

    LaunchedEffect(notes, couple) {
        if (couple != null) {
            notes.filter { it.senderUid != currentUserId && !it.readByPartner }
                .forEach { onMarkNoteRead(it.id) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "notes_header") {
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
                            photoUrl = profile?.photoUrl,
                            name = myName,
                            accentColor = p.tangerine,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "CATATAN",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.tangerine
                            )
                            Text(
                                text = if (couple != null) "Untuk $partnerName" else "Surat Kecil",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.ink
                            )
                        }
                    }
                    if (couple == null) {
                        Surface(
                            shape = CircleShape,
                            color = p.skySoft.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, p.sky),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenPairing)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = "Hubungkan pasangan",
                                    tint = p.skyDeep,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Hubungkan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.skyDeep
                                )
                            }
                        }
                    }
                }
            }

            item(key = "sunny_duo_banner") {
                AnimatedSunnyCompanionBanner(
                    myName = myName,
                    partnerName = partnerName,
                    isConnected = couple != null,
                    onPoke = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        pokeRippleTrigger++
                        onSendQuickPoke("Lagi kangen")
                    }
                )
            }

            item(key = "quick_poke_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_POKES.forEach { poke ->
                        Surface(
                            shape = CircleShape,
                            color = p.sunnySoft.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, p.sunny),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = !isBusy) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    pokeRippleTrigger++
                                    onSendQuickPoke(poke)
                                }
                                .testTag("quick_poke_chip_${poke.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WavingHand,
                                    contentDescription = null,
                                    tint = p.sunnyDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = poke,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.ink
                                )
                            }
                        }
                    }
                }
            }

            item(key = "note_composer") {
                TactileCard(
                    containerColor = p.card.copy(alpha = 0.94f),
                    borderColor = p.border,
                    shadowColor = p.shadow,
                    cornerRadius = 26.dp
                ) {
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it.take(400) },
                        placeholder = {
                            Text(
                                text = if (couple != null) {
                                    "Tulis sesuatu untuk $partnerName…"
                                } else {
                                    "Titipkan rindu di sini…"
                                }
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(18.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("love_note_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MOOD_OPTIONS.forEach { mood ->
                            val isSelected = selectedMood == mood
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) p.sunny else p.softButter,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isSelected) p.tangerine else p.border
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        selectedMood = if (isSelected) null else mood
                                    }
                            ) {
                                Text(
                                    text = mood,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) EspressoInk else p.mutedInk,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (attachedPhotoData != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PolaroidPhotoCard(
                            photoData = attachedPhotoData!!,
                            caption = "Polaroid terlampir",
                            maxHeight = 165.dp,
                            onRemove = { attachedPhotoData = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (attachedPhotoData != null) p.mintSoft else p.softButter,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (attachedPhotoData != null) p.mint else p.border
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isEncodingPhoto && !isBusy) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("attach_note_photo_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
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
                                            contentDescription = "Lampirkan foto Polaroid",
                                            tint = if (attachedPhotoData != null) p.mintDeep else p.tangerine,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (attachedPhotoData != null) "Ganti Foto" else "Foto",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (attachedPhotoData != null) p.mintDeep else p.ink
                                    )
                                }
                            }
                            Text(
                                text = "${noteBody.length}/400",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.mutedInk
                            )
                        }
                        BouncyButton(
                            onClick = {
                                val trimmed = noteBody.trim()
                                if (trimmed.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSendLoveNote(trimmed, selectedMood, attachedPhotoData)
                                    sparkleTrigger++
                                    noteBody = ""
                                    selectedMood = null
                                    attachedPhotoData = null
                                }
                            },
                            enabled = !isBusy && !isEncodingPhoto && noteBody.trim().isNotEmpty(),
                            containerColor = p.tangerine,
                            lipColor = p.tangerinePressed,
                            contentColor = CrispWhite,
                            height = 48.dp,
                            cornerRadius = 16.dp,
                            modifier = Modifier.testTag("send_love_note_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (couple != null) "Kirim" else "Simpan",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            if (notes.isNotEmpty()) {
                item(key = "notes_filter_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allSelected = !showPinnedOnly
                        Surface(
                            shape = CircleShape,
                            color = if (allSelected) p.tangerine else p.card.copy(alpha = 0.92f),
                            border = BorderStroke(1.2.dp, if (allSelected) p.tangerine else p.border),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showPinnedOnly = false }
                                .testTag("filter_notes_all")
                        ) {
                            Text(
                                text = "Semua (${notes.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (allSelected) CrispWhite else p.ink,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (showPinnedOnly) p.sunny else p.card.copy(alpha = 0.92f),
                            border = BorderStroke(1.2.dp, if (showPinnedOnly) p.sunnyDeep else p.border),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showPinnedOnly = true }
                                .testTag("filter_notes_pinned")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = if (showPinnedOnly) EspressoInk else p.sunnyDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Tersimpan ($pinnedCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showPinnedOnly) EspressoInk else p.ink
                                )
                            }
                        }
                    }
                }
            }

            if (isInitialLoading && notes.isEmpty()) {
                item(key = "notes_skeleton") {
                    KangenFeedSkeletonList(count = 3)
                }
            } else if (visibleNotes.isEmpty()) {
                item(key = "notes_empty") {
                    TactileCard(
                        containerColor = p.softButter.copy(alpha = 0.94f),
                        borderColor = p.border,
                        shadowColor = p.shadow,
                        cornerRadius = 24.dp
                    ) {
                        Text(
                            text = if (showPinnedOnly) "Belum ada surat tersimpan." else "Belum ada surat.",
                            style = MaterialTheme.typography.titleLarge,
                            color = p.ink
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (showPinnedOnly) {
                                "Ketuk ikon penanda pada surat yang ingin kamu simpan sebagai favorit."
                            } else {
                                "Tulis catatan pertama atau kirim sapaan singkat di atas."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.mutedInk
                        )
                    }
                }
            } else {
                items(visibleNotes, key = { it.id }) { note ->
                    NoteStationeryCard(
                        note = note,
                        currentUserId = currentUserId,
                        isMine = note.senderUid == currentUserId,
                        isPaired = couple != null,
                        onTogglePin = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePin(note.id, note.pinned)
                        },
                        onToggleReaction = { reactionKey ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleReaction(note.id, note.reactions[currentUserId], reactionKey)
                        },
                        onDelete = { onDeleteOwnNote(note.id) }
                    )
                }
            }
        }

        PokeRippleOverlay(triggerId = pokeRippleTrigger)
        SparkleBurstOverlay(triggerId = sparkleTrigger)
    }
}

@Composable
private fun NoteStationeryCard(
    note: CoupleNote,
    currentUserId: String,
    isMine: Boolean,
    isPaired: Boolean,
    onTogglePin: () -> Unit,
    onToggleReaction: (String) -> Unit,
    onDelete: () -> Unit
) {
    val p = KangenTheme.colors
    val isSafe = note.noteType == NoteType.SAFE_CHECKIN
    val isArrival = note.noteType == NoteType.ARRIVAL_ALERT
    val isPoke = note.noteType == NoteType.POKE_NUDGE
    val myReaction = note.reactions[currentUserId]

    val cardBg = when {
        isSafe -> p.mintSoft.copy(alpha = 0.94f)
        isArrival -> p.skySoft.copy(alpha = 0.94f)
        isPoke -> p.sunnySoft.copy(alpha = 0.94f)
        isMine -> p.card.copy(alpha = 0.94f)
        else -> p.softButter.copy(alpha = 0.94f)
    }
    val cardBorder = when {
        note.pinned -> p.sunnyDeep
        isSafe -> p.mint
        isArrival -> p.sky
        isPoke -> p.sunny
        isMine -> p.sky.copy(alpha = 0.55f)
        else -> p.tangerine.copy(alpha = 0.55f)
    }
    val senderChipBg = when {
        isSafe -> p.mint
        isArrival -> p.sky
        isPoke -> SunnyYellowDeep
        isMine -> p.sky
        else -> p.tangerine
    }

    TactileCard(
        containerColor = cardBg,
        borderColor = cardBorder,
        shadowColor = cardBorder.copy(alpha = 0.30f),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp)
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
                    color = senderChipBg
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        val badgeIcon = when {
                            isSafe -> Icons.Rounded.VerifiedUser
                            isArrival -> Icons.Rounded.NotificationsActive
                            isPoke -> Icons.Rounded.WavingHand
                            else -> null
                        }
                        if (badgeIcon != null) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = CrispWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = if (isMine) "${note.senderName} · Kamu" else note.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrispWhite
                        )
                    }
                }
                if (!note.moodTag.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = p.card,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Text(
                            text = note.moodTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.tangerineDeep,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("pin_note_${note.id}")
                ) {
                    Icon(
                        imageVector = if (note.pinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (note.pinned) "Lepas dari favorit" else "Simpan ke favorit",
                        tint = if (note.pinned) p.sunnyDeep else p.mutedInk,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (isMine) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus catatan",
                            tint = p.mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = note.body,
            style = MaterialTheme.typography.bodyLarge,
            color = p.ink
        )

        if (!note.photoData.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            PolaroidPhotoCard(
                photoData = note.photoData,
                maxHeight = 200.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!note.locationHint.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = if (isArrival) p.skyDeep else p.mintDeep,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = note.locationHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isArrival) p.skyDeep else p.mintDeep
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 1-Tap Reaction Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NoteReaction.ALL.forEach { (reactionKey, reactionLabel) ->
                val isMineSelected = myReaction == reactionKey
                val count = note.reactions.values.count { it == reactionKey }
                val activeChip = isMineSelected || count > 0
                Surface(
                    shape = CircleShape,
                    color = when {
                        isMineSelected -> p.tangerineSoft
                        count > 0 -> p.sunnySoft
                        else -> p.card.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isMineSelected -> p.tangerine
                            count > 0 -> p.sunny
                            else -> p.border
                        }
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onToggleReaction(reactionKey) }
                        .testTag("react_${note.id}_$reactionKey")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = reactionIcon(reactionKey),
                            contentDescription = null,
                            tint = if (activeChip) p.tangerineDeep else p.mutedInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (count > 0) "$reactionLabel $count" else reactionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeChip) p.ink else p.mutedInk
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = GeoUtils.formatShortDateTimeId(note.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = p.mutedInk
            )
            if (isMine && isPaired) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = if (note.readByPartner) p.mint else p.mutedInk,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (note.readByPartner) "Dibaca" else "Terkirim",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (note.readByPartner) p.mintDeep else p.mutedInk
                    )
                }
            }
        }
    }
}

private fun reactionIcon(key: String): ImageVector = when (key) {
    NoteReaction.HEART -> Icons.Rounded.Favorite
    NoteReaction.HUG -> Icons.Rounded.VolunteerActivism
    NoteReaction.SPARKLE -> Icons.Rounded.LocalFireDepartment
    else -> Icons.Rounded.Mood
}
