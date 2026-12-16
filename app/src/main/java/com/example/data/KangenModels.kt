package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object InviteStatus {
    const val OPEN = "open"
    const val AWAITING_APPROVAL = "awaiting_approval"
    const val ACCEPTED = "accepted"
    const val CANCELLED = "cancelled"
}

object CoupleStatus {
    const val ACTIVE = "active"
    const val DISCONNECTED = "disconnected"
}

object NoteType {
    const val LOVE_NOTE = "love_note"
    const val SAFE_CHECKIN = "safe_checkin"
    const val ARRIVAL_ALERT = "arrival_alert"
    const val POKE_NUDGE = "poke_nudge"
}

object NoteReaction {
    const val HEART = "heart"
    const val HUG = "hug"
    const val SPARKLE = "sparkle"
    const val SMILE = "smile"

    val ALL = listOf(
        HEART to "Sayang",
        HUG to "Peluk",
        SPARKLE to "Hangat",
        SMILE to "Senyum"
    )

    fun labelId(key: String): String = when (key) {
        HEART -> "Sayang"
        HUG -> "Peluk"
        SPARKLE -> "Hangat"
        SMILE -> "Senyum"
        else -> "Suka"
    }
}

object BucketCategory {
    const val MAKAN = "makan"
    const val WISATA = "wisata"
    const val NONTON = "nonton"
    const val LAINNYA = "lainnya"

    val ALL = listOf(
        MAKAN to "Kuliner",
        WISATA to "Jalan",
        NONTON to "Nonton",
        LAINNYA to "Lainnya"
    )

    fun labelId(cat: String): String = when (cat) {
        MAKAN -> "Kuliner"
        WISATA -> "Jalan"
        NONTON -> "Nonton"
        else -> "Lainnya"
    }
}

object PlaceCategory {
    const val FIRST_MET = "first_met"
    const val FAVORITE = "favorite"
    const val WISHLIST = "wishlist"
    const val ARRIVAL_ZONE = "arrival_zone"

    fun labelId(category: String): String = when (category) {
        FIRST_MET -> "Pertemuan Pertama"
        FAVORITE -> "Favorit"
        WISHLIST -> "Wishlist"
        ARRIVAL_ZONE -> "Zona Tiba"
        else -> "Jejak"
    }
}

object DailyQuestionDeck {
    private val prompts = listOf(
        "Hal kecil apa yang bikin kamu tersenyum hari ini?",
        "Makanan pertama apa yang paling ingin kita santap begitu bertemu?",
        "Lagu apa yang belakangan ini paling mengingatkanmu padaku?",
        "Kalau akhir pekan ini kita sekota, kita mau pergi ke mana?",
        "Kebiasaan kecilku apa yang paling sering kamu rindukan?",
        "Momen terakhir kita bertemu yang masih paling jelas di ingatanmu?",
        "Jam berapa hari ini kamu paling merasa kangen?",
        "Satu tempat baru di Indonesia yang ingin sekali kamu jelajahi berdua?",
        "Apa hal yang sedang bikin kamu bangga dengan dirimu minggu ini?",
        "Kalau bisa kirim satu barang lewat teleportasi sekarang, kamu mau kirim apa?",
        "Cerita singkat apa dari harimu yang belum sempat kamu bagi?",
        "Minuman apa yang paling cocok menemani obrolan malam kita?",
        "Apa satu hal sederhana dariku yang selalu bikin harimu tenang?",
        "Film atau serial apa yang wajib kita tonton bareng nanti?",
        "Kalau hari ini hujan turun, kegiatan apa yang paling seru dilakukan berdua?",
        "Hal apa yang paling kamu nantikan dari pertemuan kita selanjutnya?",
        "Kapan terakhir kali kamu membuka foto kita lalu senyum sendiri?",
        "Menurutmu, kita paling kompak saat melakukan apa?",
        "Satu kalimat penyemangat yang ingin kamu titipkan untuk besok?",
        "Kota mana yang suasananya paling cocok buat kita berlama-lama?",
        "Apa menu sarapan impianmu saat liburan berdua nanti?",
        "Hal lucu apa yang pernah terjadi di antara kita dan masih kamu ingat?",
        "Kalau kita punya satu hari bebas tanpa ponsel, kita mau ngapain?",
        "Apa warna yang paling menggambarkan perasaanmu hari ini?",
        "Pujian singkat apa yang ingin kamu ucapkan ke pasanganmu hari ini?",
        "Jam berapa waktu favoritmu untuk telepon atau video call?",
        "Hal baru apa yang ingin kita pelajari atau coba bersama tahun ini?",
        "Kafe atau sudut kota seperti apa yang ingin kita kunjungi berdua?",
        "Apa satu doa kecilmu untuk kita berdua malam ini?",
        "Jika pertemuan berikutnya tinggal satu jam lagi, apa hal pertama yang kamu lakukan?"
    )

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))

    fun promptForDay(dayKey: String): String {
        val hash = dayKey.fold(0) { acc, c -> (acc * 31 + c.code) and 0x7fffffff }
        return prompts[hash % prompts.size]
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val nickname: String = "",
    val cityLabel: String? = null,
    val photoUrl: String? = null,
    val statusText: String? = null,
    val timeZoneId: String? = null,
    val partnerDraftName: String? = null,
    val coupleId: String? = null,
    val activeInviteCode: String? = null,
    val soloSharingEnabled: Boolean = false,
    val relationshipStartEpochMs: Long? = null,
    val lastMetEpochMs: Long? = null,
    val nextMeetEpochMs: Long? = null,
    val nextMeetLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalNote(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val noteType: String = NoteType.LOVE_NOTE,
    val body: String = "",
    val moodTag: String? = null,
    val locationHint: String? = null,
    val photoData: String? = null,
    val pinned: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCoupleNote(): CoupleNote = CoupleNote(
        id = id,
        memberUids = listOf(senderUid),
        senderUid = senderUid,
        senderName = senderName,
        noteType = noteType,
        body = body,
        moodTag = moodTag,
        locationHint = locationHint,
        photoData = photoData,
        pinned = pinned,
        reactions = reactions,
        readByPartner = false,
        createdAt = createdAt
    )
}

@Keep
@IgnoreExtraProperties
data class PersonalPlace(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val title: String = "",
    val category: String = PlaceCategory.FAVORITE,
    val note: String? = null,
    val photoData: String? = null,
    val memoryDateEpochMs: Long? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radiusMeters: Double = 250.0,
    val arrivalAlertEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCouplePlace(): CouplePlace = CouplePlace(
        id = id,
        memberUids = listOf(createdByUid),
        createdByUid = createdByUid,
        createdByName = createdByName,
        title = title,
        category = category,
        note = note,
        photoData = photoData,
        memoryDateEpochMs = memoryDateEpochMs,
        latitude = latitude,
        longitude = longitude,
        radiusMeters = radiusMeters,
        arrivalAlertEnabled = arrivalAlertEnabled,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Keep
@IgnoreExtraProperties
data class CouplePlace(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val createdByName: String = "",
    val title: String = "",
    val category: String = PlaceCategory.FAVORITE,
    val note: String? = null,
    val photoData: String? = null,
    val memoryDateEpochMs: Long? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radiusMeters: Double = 250.0,
    val arrivalAlertEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BucketItem(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val createdByName: String = "",
    val title: String = "",
    val category: String = BucketCategory.MAKAN,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyQuestionEntry(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val dayKey: String = "",
    val promptText: String = "",
    val answers: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoupleInvite(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val status: String = InviteStatus.OPEN,
    val partnerUid: String? = null,
    val partnerName: String? = null,
    val coupleId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoupleSpace(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val status: String = CoupleStatus.ACTIVE,
    val relationshipStartEpochMs: Long? = null,
    val lastMetEpochMs: Long? = null,
    val nextMeetEpochMs: Long? = null,
    val nextMeetLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun partnerUid(myUid: String): String? = memberUids.firstOrNull { it != myUid }

    fun partnerName(myUid: String): String {
        val otherUid = partnerUid(myUid) ?: return "Pasangan"
        return memberNames[otherUid]?.takeIf { it.isNotBlank() } ?: "Pasangan"
    }

    fun myName(myUid: String): String =
        memberNames[myUid]?.takeIf { it.isNotBlank() } ?: "Kamu"
}

@Keep
@IgnoreExtraProperties
data class PartnerPresence(
    @DocumentId val id: String = "",
    val uid: String = "",
    val memberUids: List<String> = emptyList(),
    val displayName: String = "",
    val photoUrl: String? = null,
    val statusText: String? = null,
    val timeZoneId: String? = null,
    val sharingEnabled: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Double? = null,
    @ServerTimestamp val locationUpdatedAt: Timestamp? = null,
    val safeStatusMessage: String? = null,
    @ServerTimestamp val safeCheckedInAt: Timestamp? = null,
    val lastPokeText: String? = null,
    @ServerTimestamp val lastPokeAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasValidCoordinates(): Boolean =
        sharingEnabled && latitude != null && longitude != null
}

@Keep
@IgnoreExtraProperties
data class CoupleNote(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val noteType: String = NoteType.LOVE_NOTE,
    val body: String = "",
    val moodTag: String? = null,
    val locationHint: String? = null,
    val photoData: String? = null,
    val pinned: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),
    val readByPartner: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
