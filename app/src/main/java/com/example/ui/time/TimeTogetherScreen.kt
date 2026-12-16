package com.example.ui.time

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.BucketCategory
import com.example.data.BucketItem
import com.example.data.CoupleSpace
import com.example.data.DailyQuestionDeck
import com.example.data.DailyQuestionEntry
import com.example.data.UserProfile
import com.example.domain.GeoUtils
import com.example.ui.components.BouncyButton
import com.example.ui.components.KangenTimeSkeleton
import com.example.ui.components.TactileCard
import com.example.ui.components.sunnyTextFieldColors
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FreshMintDeep
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SunnyYellowDeep
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class DateTarget {
    RELATIONSHIP_START,
    LAST_MET,
    NEXT_MEET
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeTogetherScreen(
    currentUserId: String,
    profile: UserProfile?,
    couple: CoupleSpace?,
    todayKey: String,
    todayQuestion: DailyQuestionEntry?,
    bucketItems: List<BucketItem>,
    isInitialLoading: Boolean = false,
    isBusy: Boolean,
    onUpdateDates: (
        partnerDraftName: String?,
        relationshipStartEpochMs: Long?,
        lastMetEpochMs: Long?,
        nextMeetEpochMs: Long?,
        nextMeetLabel: String?
    ) -> Unit,
    onSubmitDailyAnswer: (String) -> Unit,
    onAddBucketItem: (title: String, category: String) -> Unit,
    onToggleBucketItem: (itemId: String, completed: Boolean) -> Unit,
    onDeleteBucketItem: (itemId: String) -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val haptic = LocalHapticFeedback.current
    val myName = couple?.myName(currentUserId)
        ?: profile?.nickname?.takeIf { it.isNotBlank() }
        ?: "Kamu"
    val partnerName = couple?.partnerName(currentUserId)
        ?: profile?.partnerDraftName?.takeIf { it.isNotBlank() }
        ?: "Pasanganmu"

    val relStartMs = couple?.relationshipStartEpochMs ?: profile?.relationshipStartEpochMs
    val lastMetMs = couple?.lastMetEpochMs ?: profile?.lastMetEpochMs
    val nextMeetMs = couple?.nextMeetEpochMs ?: profile?.nextMeetEpochMs
    val nextMeetLabel = couple?.nextMeetLabel ?: profile?.nextMeetLabel

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var draftPartnerName by rememberSaveable(profile?.partnerDraftName) {
        mutableStateOf(profile?.partnerDraftName.orEmpty())
    }
    var draftRelStart by remember(relStartMs) { mutableStateOf(relStartMs) }
    var draftLastMet by remember(lastMetMs) { mutableStateOf(lastMetMs) }
    var draftNextMeet by remember(nextMeetMs) { mutableStateOf(nextMeetMs) }
    var draftNextLabel by rememberSaveable(nextMeetLabel) {
        mutableStateOf(nextMeetLabel.orEmpty())
    }
    var activePickerTarget by remember { mutableStateOf<DateTarget?>(null) }

    var dailyAnswerDraft by rememberSaveable(todayKey) { mutableStateOf("") }
    var showAddBucketDialog by remember { mutableStateOf(false) }
    var newBucketTitle by rememberSaveable { mutableStateOf("") }
    var newBucketCategory by rememberSaveable { mutableStateOf(BucketCategory.MAKAN) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WAKTU",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.tangerine
                    )
                    Text(
                        text = "$myName & $partnerName",
                        style = MaterialTheme.typography.headlineLarge,
                        color = p.ink
                    )
                }

                BouncyButton(
                    onClick = {
                        draftPartnerName = profile?.partnerDraftName.orEmpty()
                        draftRelStart = relStartMs
                        draftLastMet = lastMetMs
                        draftNextMeet = nextMeetMs
                        draftNextLabel = nextMeetLabel.orEmpty()
                        showEditDialog = true
                    },
                    enabled = !isBusy,
                    containerColor = p.sunny,
                    lipColor = SunnyYellowDeep,
                    contentColor = EspressoInk,
                    height = 44.dp,
                    cornerRadius = 15.dp,
                    modifier = Modifier.testTag("edit_time_together_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Atur tanggal",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Atur", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (isInitialLoading && relStartMs == null && nextMeetMs == null && bucketItems.isEmpty()) {
                KangenTimeSkeleton()
            } else {
            val reunionText = computeCountdownSummary(nextMeetMs, nowMs)
            TactileCard(
                containerColor = p.tangerineSoft.copy(alpha = 0.94f),
                borderColor = p.tangerine,
                shadowColor = p.tangerine.copy(alpha = 0.30f),
                cornerRadius = 28.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = p.card,
                        border = BorderStroke(1.dp, p.tangerine.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlightTakeoff,
                                contentDescription = null,
                                tint = p.tangerine,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PERTEMUAN BERIKUTNYA",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.tangerineDeep
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = reunionText.headline,
                    style = MaterialTheme.typography.displayMedium,
                    color = p.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        if (!nextMeetLabel.isNullOrBlank()) {
                            append(nextMeetLabel)
                            append(" · ")
                        }
                        append(GeoUtils.formatDateId(nextMeetMs))
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = p.tangerineDeep
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = reunionText.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.mutedInk
                )
            }

            val durationSummary = computeElapsedSummary(relStartMs, nowMs, isDuration = true)
            SunnyMilestoneCard(
                icon = Icons.Rounded.WbSunny,
                badgeLabel = "BERSAMA SEJAK",
                headline = durationSummary.headline,
                dateLine = GeoUtils.formatDateId(relStartMs),
                subtitle = durationSummary.subtitle,
                cardBg = p.sunnySoft.copy(alpha = 0.94f),
                accentColor = p.sunny,
                deepTextColor = p.sunnyDeep
            )

            val lastMetSummary = computeElapsedSummary(lastMetMs, nowMs, isDuration = false)
            SunnyMilestoneCard(
                icon = Icons.Rounded.History,
                badgeLabel = "TERAKHIR BERTEMU",
                headline = lastMetSummary.headline,
                dateLine = GeoUtils.formatDateId(lastMetMs),
                subtitle = lastMetSummary.subtitle,
                cardBg = p.skySoft.copy(alpha = 0.94f),
                accentColor = p.sky,
                deepTextColor = p.skyDeep
            )

            // Pertanyaan Hari Ini (Daily Couple Question with veiled partner reveal)
            val promptText = todayQuestion?.promptText?.takeIf { it.isNotBlank() }
                ?: DailyQuestionDeck.promptForDay(todayKey)
            val myAnswer = todayQuestion?.answers?.get(currentUserId)?.takeIf { it.isNotBlank() }
            val partnerUid = couple?.partnerUid(currentUserId)
            val partnerAnswer = partnerUid?.let { todayQuestion?.answers?.get(it) }?.takeIf { it.isNotBlank() }

            TactileCard(
                containerColor = p.card.copy(alpha = 0.95f),
                borderColor = p.tangerine.copy(alpha = 0.55f),
                shadowColor = p.tangerine.copy(alpha = 0.22f),
                cornerRadius = 26.dp,
                modifier = Modifier.testTag("daily_question_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = p.tangerineSoft,
                        border = BorderStroke(1.dp, p.tangerine.copy(alpha = 0.5f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = p.tangerine,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "PERTANYAAN HARI INI",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.tangerineDeep
                            )
                        }
                    }
                    Text(
                        text = todayKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.mutedInk
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = promptText,
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (myAnswer == null) {
                    if (couple != null && partnerAnswer != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.sunnySoft,
                            border = BorderStroke(1.dp, p.sunny),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = p.sunnyDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$partnerName sudah menjawab. Kirim jawabanmu untuk membukanya.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.sunnyDeep
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = dailyAnswerDraft,
                        onValueChange = { dailyAnswerDraft = it.take(300) },
                        placeholder = { Text("Tulis jawaban singkatmu…") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_question_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BouncyButton(
                        onClick = {
                            val trimmed = dailyAnswerDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSubmitDailyAnswer(trimmed)
                                dailyAnswerDraft = ""
                            }
                        },
                        enabled = !isBusy && dailyAnswerDraft.trim().isNotEmpty(),
                        containerColor = p.tangerine,
                        lipColor = p.tangerinePressed,
                        contentColor = CrispWhite,
                        height = 46.dp,
                        cornerRadius = 15.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_daily_answer_button")
                    ) {
                        Text("Kirim Jawaban", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = p.skySoft,
                        border = BorderStroke(1.dp, p.sky.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "$myName · Jawabanmu",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.skyDeep
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = myAnswer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.ink
                            )
                        }
                    }

                    if (couple != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (partnerAnswer != null) p.mintSoft else p.softButter,
                            border = BorderStroke(
                                1.dp,
                                if (partnerAnswer != null) p.mint else p.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = partnerName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (partnerAnswer != null) p.mintDeep else p.mutedInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = partnerAnswer ?: "Menunggu jawaban dari $partnerName…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (partnerAnswer != null) p.ink else p.mutedInk
                                )
                            }
                        }
                    }
                }
            }

            // Rencana Saat Ketemu (Reunion Bucket List)
            val doneCount = bucketItems.count { it.completed }
            val totalCount = bucketItems.size
            val progressTarget = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
            val animatedProgress by animateFloatAsState(
                targetValue = progressTarget,
                label = "bucket_progress"
            )

            TactileCard(
                containerColor = p.card.copy(alpha = 0.95f),
                borderColor = p.mint.copy(alpha = 0.6f),
                shadowColor = p.mint.copy(alpha = 0.22f),
                cornerRadius = 26.dp,
                modifier = Modifier.testTag("reunion_bucket_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = p.mintSoft,
                            border = BorderStroke(1.dp, p.mint),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = null,
                                tint = p.mintDeep,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Rencana Saat Ketemu",
                                style = MaterialTheme.typography.titleLarge,
                                color = p.ink
                            )
                            Text(
                                text = if (totalCount == 0) {
                                    "Daftar hal kecil yang ingin dilakukan bersama"
                                } else {
                                    "$doneCount dari $totalCount terwujud"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = p.mutedInk
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = p.mint,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !isBusy) {
                                newBucketTitle = ""
                                newBucketCategory = BucketCategory.MAKAN
                                showAddBucketDialog = true
                            }
                            .testTag("add_bucket_item_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Tambah rencana",
                                tint = CrispWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Tambah",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispWhite
                            )
                        }
                    }
                }

                if (totalCount > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(p.softButter)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(p.mint)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bucketItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (item.completed) p.mintSoft.copy(alpha = 0.72f) else p.softButter,
                                border = BorderStroke(
                                    1.dp,
                                    if (item.completed) p.mint else p.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isBusy) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleBucketItem(item.id, !item.completed)
                                    }
                                    .testTag("bucket_item_${item.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.completed) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.RadioButtonUnchecked
                                        },
                                        contentDescription = if (item.completed) "Selesai" else "Belum selesai",
                                        tint = if (item.completed) p.mint else p.mutedInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (item.completed) p.mutedInk else p.ink
                                        )
                                        Text(
                                            text = BucketCategory.labelId(item.category),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.completed) p.mintDeep else p.tangerineDeep
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteBucketItem(item.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus rencana",
                                            tint = p.mutedInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Belum ada rencana. Mulai dari makan malam, jalan sore, atau nonton bareng.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.mutedInk
                    )
                }
            }

            if (couple == null) {
                TactileCard(
                    containerColor = p.mintSoft.copy(alpha = 0.94f),
                    borderColor = p.mint,
                    shadowColor = p.mint.copy(alpha = 0.30f),
                    cornerRadius = 24.dp
                ) {
                    Text(
                        text = "Samakan hitungan berdua",
                        style = MaterialTheme.typography.titleLarge,
                        color = p.ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tanggalmu otomatis tersinkron saat terhubung.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.mintDeep
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BouncyButton(
                        onClick = onOpenPairing,
                        containerColor = p.mint,
                        lipColor = FreshMintDeep,
                        contentColor = CrispWhite,
                        height = 46.dp,
                        cornerRadius = 15.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hubungkan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Penanda Waktu",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    if (couple == null) {
                        OutlinedTextField(
                            value = draftPartnerName,
                            onValueChange = { draftPartnerName = it.take(30) },
                            label = { Text("Nama pasangan") },
                            placeholder = { Text("Dira") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = sunnyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    DateSelectorRow(
                        label = "Mulai bersama",
                        value = GeoUtils.formatDateId(draftRelStart),
                        onClick = { activePickerTarget = DateTarget.RELATIONSHIP_START }
                    )
                    DateSelectorRow(
                        label = "Terakhir bertemu",
                        value = GeoUtils.formatDateId(draftLastMet),
                        onClick = { activePickerTarget = DateTarget.LAST_MET }
                    )
                    DateSelectorRow(
                        label = "Rencana bertemu",
                        value = GeoUtils.formatDateId(draftNextMeet),
                        onClick = { activePickerTarget = DateTarget.NEXT_MEET }
                    )

                    OutlinedTextField(
                        value = draftNextLabel,
                        onValueChange = { draftNextLabel = it.take(60) },
                        label = { Text("Catatan rencana") },
                        placeholder = { Text("Akhir pekan di Bandung") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("next_meet_label_input")
                    )
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        onUpdateDates(
                            draftPartnerName.trim().takeIf { it.isNotEmpty() },
                            draftRelStart,
                            draftLastMet,
                            draftNextMeet,
                            draftNextLabel.trim().takeIf { it.isNotEmpty() }
                        )
                        showEditDialog = false
                    },
                    containerColor = p.tangerine,
                    lipColor = p.tangerinePressed,
                    contentColor = CrispWhite,
                    height = 46.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.testTag("save_time_together_button")
                ) {
                    Text("Simpan", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        )
    }

    activePickerTarget?.let { target ->
        val initialMillis = when (target) {
            DateTarget.RELATIONSHIP_START -> draftRelStart
            DateTarget.LAST_MET -> draftLastMet
            DateTarget.NEXT_MEET -> draftNextMeet
        } ?: System.currentTimeMillis()

        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = pickerState.selectedDateMillis
                        when (target) {
                            DateTarget.RELATIONSHIP_START -> draftRelStart = selected
                            DateTarget.LAST_MET -> draftLastMet = selected
                            DateTarget.NEXT_MEET -> draftNextMeet = selected
                        }
                        activePickerTarget = null
                    }
                ) {
                    Text("Pilih", color = p.tangerine)
                }
            },
            dismissButton = {
                TextButton(onClick = { activePickerTarget = null }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAddBucketDialog) {
        AlertDialog(
            onDismissRequest = { showAddBucketDialog = false },
            containerColor = p.card,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Rencana Baru",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newBucketTitle,
                        onValueChange = { newBucketTitle = it.take(80) },
                        label = { Text("Mau lakukan apa?") },
                        placeholder = { Text("Makan ramen malam, jalan ke pantai") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = sunnyTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bucket_title_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BucketCategory.ALL.forEach { (cat, catLabel) ->
                            val selected = newBucketCategory == cat
                            Surface(
                                shape = CircleShape,
                                color = if (selected) p.mint else p.softButter,
                                border = BorderStroke(1.2.dp, if (selected) p.mint else p.border),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { newBucketCategory = cat }
                            ) {
                                Text(
                                    text = catLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) CrispWhite else p.ink,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        val trimmed = newBucketTitle.trim()
                        if (trimmed.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddBucketItem(trimmed, newBucketCategory)
                            showAddBucketDialog = false
                        }
                    },
                    enabled = newBucketTitle.trim().isNotEmpty(),
                    containerColor = p.mint,
                    lipColor = FreshMintDeep,
                    contentColor = CrispWhite,
                    height = 46.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.testTag("confirm_add_bucket_button")
                ) {
                    Text("Tambah", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBucketDialog = false }) {
                    Text("Batal", color = p.mutedInk)
                }
            }
        )
    }
}

@Composable
private fun SunnyMilestoneCard(
    icon: ImageVector,
    badgeLabel: String,
    headline: String,
    dateLine: String,
    subtitle: String,
    cardBg: Color,
    accentColor: Color,
    deepTextColor: Color
) {
    val p = KangenTheme.colors
    TactileCard(
        containerColor = cardBg,
        borderColor = accentColor,
        shadowColor = accentColor.copy(alpha = 0.28f),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = p.card,
                border = BorderStroke(1.dp, accentColor),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = deepTextColor,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = deepTextColor
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = headline,
            style = MaterialTheme.typography.displaySmall,
            color = p.ink
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dateLine,
            style = MaterialTheme.typography.titleSmall,
            color = deepTextColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = p.mutedInk
        )
    }
}

@Composable
private fun DateSelectorRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val p = KangenTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = p.softButter,
        border = BorderStroke(1.2.dp, p.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = p.mutedInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = "Pilih $label",
                tint = p.tangerine
            )
        }
    }
}

private data class TimeMetricCopy(val headline: String, val subtitle: String)

private fun computeCountdownSummary(targetMs: Long?, nowMs: Long): TimeMetricCopy {
    if (targetMs == null || targetMs <= 0L) {
        return TimeMetricCopy(
            headline = "Belum terjadwal",
            subtitle = "Atur tanggal temu berikutnya."
        )
    }
    val diffMs = targetMs - nowMs
    val dayMs = 86_400_000L
    val hourMs = 3_600_000L
    return when {
        diffMs > dayMs -> {
            val days = diffMs / dayMs
            val remHours = (diffMs % dayMs) / hourMs
            TimeMetricCopy(
                headline = "$days Hari · $remHours Jam",
                subtitle = "Semakin dekat ke hari temu."
            )
        }
        diffMs > 0L -> {
            val hours = (diffMs / hourMs).coerceAtLeast(1L)
            TimeMetricCopy(
                headline = "$hours Jam Lagi",
                subtitle = "Sebentar lagi bertemu."
            )
        }
        abs(diffMs) < dayMs -> TimeMetricCopy(
            headline = "Hari Ini",
            subtitle = "Selamat bertemu kembali."
        )
        else -> TimeMetricCopy(
            headline = "Telah Berlalu",
            subtitle = "Jadwalkan pertemuan selanjutnya."
        )
    }
}

private fun computeElapsedSummary(startMs: Long?, nowMs: Long, isDuration: Boolean): TimeMetricCopy {
    if (startMs == null || startMs <= 0L) {
        return TimeMetricCopy(
            headline = "Belum diisi",
            subtitle = if (isDuration) {
                "Catat hari pertama kalian."
            } else {
                "Tandai pelukan terakhir."
            }
        )
    }
    val diffMs = (nowMs - startMs).coerceAtLeast(0L)
    val totalDays = diffMs / 86_400_000L
    val years = totalDays / 365L
    val months = (totalDays % 365L) / 30L
    val days = (totalDays % 365L) % 30L
    val headline = when {
        years > 0 -> "$years Thn · $months Bln · $days Hari"
        months > 0 -> "$months Bulan · $days Hari"
        else -> "$totalDays Hari"
    }
    val subtitle = if (isDuration) {
        "$totalDays hari bersama."
    } else {
        "$totalDays hari berlalu."
    }
    return TimeMetricCopy(headline, subtitle)
}
