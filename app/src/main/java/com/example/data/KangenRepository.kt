package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Locale

class KangenRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
    }

    // -------------------------------------------------------------------------
    // Real-time Observers
    // -------------------------------------------------------------------------

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePersonalNotes(uid: String): Flow<List<CoupleNote>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/personalNotes"
        emitAll(
            db.collection("users").document(uid).collection("personalNotes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PersonalNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        .map { it.toCoupleNote() }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyCreatedInvites(uid: String): Flow<List<CoupleInvite>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "invites"
        emitAll(
            db.collection("invites")
                .whereEqualTo("creatorUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoupleInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyRequestedInvites(uid: String): Flow<List<CoupleInvite>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "invites"
        emitAll(
            db.collection("invites")
                .whereEqualTo("partnerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoupleInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeActiveCouple(uid: String): Flow<CoupleSpace?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "couples"
        emitAll(
            db.collection("couples")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoupleSpace::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.status == CoupleStatus.ACTIVE }
                        .maxByOrNull { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCouplePresence(coupleId: String, uid: String): Flow<List<PartnerPresence>> = flow {
        require(coupleId.isNotBlank() && uid.isNotBlank()) { "Couple ID and UID required" }
        val path = "couples/$coupleId/presence"
        emitAll(
            db.collection("couples").document(coupleId).collection("presence")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PartnerPresence::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoupleNotes(coupleId: String, uid: String): Flow<List<CoupleNote>> = flow {
        require(coupleId.isNotBlank() && uid.isNotBlank()) { "Couple ID and UID required" }
        val path = "couples/$coupleId/notes"
        emitAll(
            db.collection("couples").document(coupleId).collection("notes")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoupleNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePersonalPlaces(uid: String): Flow<List<CouplePlace>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/personalPlaces"
        emitAll(
            db.collection("users").document(uid).collection("personalPlaces")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PersonalPlace::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        .map { it.toCouplePlace() }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCouplePlaces(coupleId: String, uid: String): Flow<List<CouplePlace>> = flow {
        require(coupleId.isNotBlank() && uid.isNotBlank()) { "Couple ID and UID required" }
        val path = "couples/$coupleId/places"
        emitAll(
            db.collection("couples").document(coupleId).collection("places")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CouplePlace::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePersonalBucketItems(uid: String): Flow<List<BucketItem>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/bucketItems"
        emitAll(
            db.collection("users").document(uid).collection("bucketItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BucketItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<BucketItem> { it.completed }
                            .thenByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    )
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoupleBucketItems(coupleId: String, uid: String): Flow<List<BucketItem>> = flow {
        require(coupleId.isNotBlank() && uid.isNotBlank()) { "Couple ID and UID required" }
        val path = "couples/$coupleId/bucketItems"
        emitAll(
            db.collection("couples").document(coupleId).collection("bucketItems")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BucketItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<BucketItem> { it.completed }
                            .thenByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    )
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePersonalDailyQuestion(uid: String, dayKey: String): Flow<DailyQuestionEntry?> = flow {
        require(uid.isNotBlank() && dayKey.isNotBlank()) { "UID and dayKey required" }
        val path = "users/$uid/dailyQuestions/$dayKey"
        emitAll(
            db.collection("users").document(uid).collection("dailyQuestions").document(dayKey)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        DailyQuestionEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoupleDailyQuestion(coupleId: String, uid: String, dayKey: String): Flow<DailyQuestionEntry?> = flow {
        require(coupleId.isNotBlank() && uid.isNotBlank() && dayKey.isNotBlank()) { "IDs required" }
        val path = "couples/$coupleId/dailyQuestions/$dayKey"
        emitAll(
            db.collection("couples").document(coupleId).collection("dailyQuestions")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyQuestionEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).firstOrNull { it.dayKey == dayKey || it.id == dayKey }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreCause()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // -------------------------------------------------------------------------
    // Instant Auto-Profile & Solo Pre-Pairing Support
    // -------------------------------------------------------------------------

    suspend fun ensureInitialUserProfile(
        defaultDisplayName: String,
        photoUrl: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        val tzId = java.util.TimeZone.getDefault().id.take(64)
        val cleanPhoto = photoUrl?.trim()?.take(512)?.takeIf { it.isNotEmpty() }
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val cleanDisplay = defaultDisplayName.trim().take(60).ifBlank { "Sahabat KANGEN" }
                val cleanNick = cleanDisplay.substringBefore(" ").take(24).ifBlank { "Kamu" }
                val payload = buildMap<String, Any> {
                    put("uid", uid)
                    put("displayName", cleanDisplay)
                    put("nickname", cleanNick)
                    put("timeZoneId", tzId)
                    if (cleanPhoto != null) put("photoUrl", cleanPhoto)
                    put("soloSharingEnabled", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "timeZoneId" to tzId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) updates["photoUrl"] = cleanPhoto
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(
        displayName: String,
        nickname: String,
        cityLabel: String?,
        partnerDraftName: String? = null,
        activeCoupleId: String? = null,
        existingCoupleMemberNames: Map<String, String>? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanDisplay = displayName.trim().take(60).ifBlank { "Sahabat KANGEN" }
        val cleanNick = nickname.trim().take(40)
        if (cleanNick.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama panggilan wajib diisi."))
        }
        val cleanCity = cityLabel?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
        val cleanPartnerDraft = partnerDraftName?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("uid", uid)
                    put("displayName", cleanDisplay)
                    put("nickname", cleanNick)
                    if (cleanCity != null) put("cityLabel", cleanCity)
                    if (cleanPartnerDraft != null) put("partnerDraftName", cleanPartnerDraft)
                    put("soloSharingEnabled", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanDisplay,
                    "nickname" to cleanNick,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["cityLabel"] = cleanCity ?: FieldValue.delete()
                if (partnerDraftName != null) {
                    updates["partnerDraftName"] = cleanPartnerDraft ?: FieldValue.delete()
                }
                docRef.update(updates).await()
            }

            if (!activeCoupleId.isNullOrBlank() && existingCoupleMemberNames != null) {
                val updatedNames = existingCoupleMemberNames.toMutableMap().apply {
                    put(uid, cleanNick)
                }
                db.collection("couples").document(activeCoupleId).update(
                    mapOf(
                        "memberNames" to updatedNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("couples").document(activeCoupleId)
                    .collection("presence").document(uid)
                    .update(
                        mapOf(
                            "displayName" to cleanNick,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setSoloLocationSharing(enabled: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "soloSharingEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPersonalNote(
        senderName: String,
        noteType: String,
        body: String,
        moodTag: String?,
        locationHint: String? = null,
        photoData: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() || cleanBody.length > 280) {
            return Result.failure(IllegalArgumentException("Pesan harus antara 1 hingga 280 karakter."))
        }
        val cleanSender = senderName.trim().take(40).ifBlank { "Kamu" }
        val cleanMood = moodTag?.trim()?.take(32)?.takeIf { it.isNotEmpty() }
        val cleanHint = locationHint?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
        val cleanPhoto = photoData?.takeIf { it.isNotBlank() && it.length <= 160_000 }
        val noteRef = db.collection("users").document(uid).collection("personalNotes").document()
        return try {
            val payload = buildMap<String, Any> {
                put("senderUid", uid)
                put("senderName", cleanSender)
                put("noteType", noteType)
                put("body", cleanBody)
                if (cleanMood != null) put("moodTag", cleanMood)
                if (cleanHint != null) put("locationHint", cleanHint)
                if (cleanPhoto != null) put("photoData", cleanPhoto)
                put("pinned", false)
                put("reactions", emptyMap<String, String>())
                put("createdAt", FieldValue.serverTimestamp())
            }
            noteRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, noteRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalNote(noteId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/personalNotes/$noteId"
        return try {
            db.collection("users").document(uid)
                .collection("personalNotes").document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSoloTimeTogether(
        partnerDraftName: String?,
        relationshipStartEpochMs: Long?,
        lastMetEpochMs: Long?,
        nextMeetEpochMs: Long?,
        nextMeetLabel: String?
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val cleanLabel = nextMeetLabel?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val cleanPartner = partnerDraftName?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["partnerDraftName"] = cleanPartner ?: FieldValue.delete()
            updates["relationshipStartEpochMs"] =
                relationshipStartEpochMs?.takeIf { it > 0L } ?: FieldValue.delete()
            updates["lastMetEpochMs"] =
                lastMetEpochMs?.takeIf { it > 0L } ?: FieldValue.delete()
            updates["nextMeetEpochMs"] =
                nextMeetEpochMs?.takeIf { it > 0L } ?: FieldValue.delete()
            updates["nextMeetLabel"] = cleanLabel ?: FieldValue.delete()
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Two-Way Consent Pairing Mutations (Optional & Non-Blocking!)
    // -------------------------------------------------------------------------

    suspend fun createInviteCode(creatorNickname: String): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = creatorNickname.trim().take(40).ifBlank { "Pasangan" }
        var attemptPath = "invites"
        return try {
            var chosenCode: String? = null
            repeat(5) {
                if (chosenCode == null) {
                    val candidate = generateInviteCode()
                    val candidateRef = db.collection("invites").document(candidate)
                    attemptPath = candidateRef.path
                    val snap = candidateRef.get().await()
                    if (!snap.exists()) {
                        chosenCode = candidate
                    }
                }
            }
            val code = chosenCode ?: return Result.failure(
                IllegalStateException("Gagal membuat kode unik, silakan coba lagi.")
            )
            val inviteRef = db.collection("invites").document(code)
            attemptPath = inviteRef.path

            val batch = db.batch()
            batch.set(
                inviteRef,
                mapOf(
                    "creatorUid" to uid,
                    "creatorName" to cleanName,
                    "status" to InviteStatus.OPEN,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "activeInviteCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptPath)
            Result.failure(e)
        }
    }

    suspend fun requestPairingWithCode(rawCode: String, partnerNickname: String): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val code = rawCode.trim().uppercase(Locale.US).replace("-", "").replace(" ", "")
        if (!code.matches(Regex("^[A-Z0-9]{6,12}$"))) {
            return Result.failure(IllegalArgumentException("Kode koneksi harus terdiri dari 6 karakter huruf/angka."))
        }
        val cleanPartnerName = partnerNickname.trim().take(40).ifBlank { "Pasangan" }
        val path = "invites/$code"
        return try {
            val inviteRef = db.collection("invites").document(code)
            val snapshot = inviteRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("Kode koneksi tidak ditemukan."))
            }
            val invite = snapshot.toObject(
                CoupleInvite::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Data kode koneksi tidak valid."))

            if (invite.creatorUid == uid) {
                return Result.failure(IllegalArgumentException("Kamu tidak bisa menghubungkan kode milikmu sendiri."))
            }
            if (invite.status != InviteStatus.OPEN) {
                return Result.failure(IllegalStateException("Kode koneksi ini sudah digunakan atau sedang menunggu persetujuan."))
            }

            inviteRef.update(
                mapOf(
                    "partnerUid" to uid,
                    "partnerName" to cleanPartnerName,
                    "status" to InviteStatus.AWAITING_APPROVAL,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(invite.creatorName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePairing(invite: CoupleInvite, creatorProfile: UserProfile? = null): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val partnerUid = invite.partnerUid
        val partnerName = invite.partnerName?.trim()?.take(40)
        if (invite.creatorUid != uid || partnerUid.isNullOrBlank() || partnerName.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Permintaan koneksi belum lengkap."))
        }
        val coupleRef = db.collection("couples").document()
        val coupleId = coupleRef.id
        val memberUids = listOf(uid, partnerUid)
        val memberNames = mapOf(
            uid to invite.creatorName.trim().take(40),
            partnerUid to partnerName
        )
        val batchPath = coupleRef.path
        return try {
            val batch = db.batch()
            val couplePayload = buildMap<String, Any> {
                put("memberUids", memberUids)
                put("memberNames", memberNames)
                put("status", CoupleStatus.ACTIVE)
                creatorProfile?.relationshipStartEpochMs?.takeIf { it > 0L }?.let {
                    put("relationshipStartEpochMs", it)
                }
                creatorProfile?.lastMetEpochMs?.takeIf { it > 0L }?.let {
                    put("lastMetEpochMs", it)
                }
                creatorProfile?.nextMeetEpochMs?.takeIf { it > 0L }?.let {
                    put("nextMeetEpochMs", it)
                }
                creatorProfile?.nextMeetLabel?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let {
                    put("nextMeetLabel", it)
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(coupleRef, couplePayload)

            val selfPresenceRef = coupleRef.collection("presence").document(uid)
            batch.set(
                selfPresenceRef,
                mapOf(
                    "uid" to uid,
                    "memberUids" to memberUids,
                    "displayName" to invite.creatorName.trim().take(40),
                    "sharingEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val partnerPresenceRef = coupleRef.collection("presence").document(partnerUid)
            batch.set(
                partnerPresenceRef,
                mapOf(
                    "uid" to partnerUid,
                    "memberUids" to memberUids,
                    "displayName" to partnerName,
                    "sharingEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val inviteRef = db.collection("invites").document(invite.id)
            batch.update(
                inviteRef,
                mapOf(
                    "status" to InviteStatus.ACCEPTED,
                    "coupleId" to coupleId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "coupleId" to coupleId,
                    "activeInviteCode" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(coupleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, batchPath)
            Result.failure(e)
        }
    }

    suspend fun declineOrWithdrawInvite(inviteCode: String): Result<Unit> {
        val path = "invites/$inviteCode"
        return try {
            requireUserId()
            db.collection("invites").document(inviteCode).update(
                mapOf(
                    "partnerUid" to FieldValue.delete(),
                    "partnerName" to FieldValue.delete(),
                    "status" to InviteStatus.OPEN,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelInvite(inviteCode: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "invites/$inviteCode"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("invites").document(inviteCode),
                mapOf(
                    "status" to InviteStatus.CANCELLED,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "activeInviteCode" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCoupleLinkOnProfile(coupleId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "coupleId" to coupleId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Live Location & Privacy-by-Architecture Mutations
    // -------------------------------------------------------------------------

    suspend fun setLocationSharing(
        coupleId: String,
        enabled: Boolean,
        latitude: Double? = null,
        longitude: Double? = null,
        accuracyMeters: Double? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "couples/$coupleId/presence/$uid"
        return try {
            val docRef = db.collection("couples").document(coupleId)
                .collection("presence").document(uid)
            val updates = mutableMapOf<String, Any>(
                "sharingEnabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!enabled) {
                updates["latitude"] = FieldValue.delete()
                updates["longitude"] = FieldValue.delete()
                updates["accuracyMeters"] = FieldValue.delete()
            } else if (latitude != null && longitude != null) {
                updates["latitude"] = latitude.coerceIn(-90.0, 90.0)
                updates["longitude"] = longitude.coerceIn(-180.0, 180.0)
                if (accuracyMeters != null && accuracyMeters >= 0.0) {
                    updates["accuracyMeters"] = accuracyMeters.coerceIn(0.0, 100000.0)
                }
                updates["locationUpdatedAt"] = FieldValue.serverTimestamp()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveCoordinates(
        coupleId: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "couples/$coupleId/presence/$uid"
        return try {
            db.collection("couples").document(coupleId)
                .collection("presence").document(uid)
                .update(
                    mapOf(
                        "sharingEnabled" to true,
                        "latitude" to latitude.coerceIn(-90.0, 90.0),
                        "longitude" to longitude.coerceIn(-180.0, 180.0),
                        "accuracyMeters" to accuracyMeters.coerceIn(0.0, 100000.0),
                        "locationUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // I'm Safe & Love Notes Mutations (Active Couple)
    // -------------------------------------------------------------------------

    suspend fun sendImSafe(
        coupleId: String,
        memberUids: List<String>,
        senderName: String,
        message: String,
        locationHint: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanBody = message.trim().take(280).ifBlank { "Aku sudah sampai dengan selamat." }
        val cleanHint = locationHint?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
        val cleanSender = senderName.trim().take(40).ifBlank { "Pasangan" }
        val path = "couples/$coupleId/notes"
        return try {
            val batch = db.batch()
            val presenceRef = db.collection("couples").document(coupleId)
                .collection("presence").document(uid)
            batch.update(
                presenceRef,
                mapOf(
                    "safeStatusMessage" to cleanBody.take(160),
                    "safeCheckedInAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val noteRef = db.collection("couples").document(coupleId)
                .collection("notes").document()
            val notePayload = buildMap<String, Any> {
                put("memberUids", memberUids)
                put("senderUid", uid)
                put("senderName", cleanSender)
                put("noteType", NoteType.SAFE_CHECKIN)
                put("body", cleanBody)
                put("moodTag", "Sudah Sampai")
                if (cleanHint != null) put("locationHint", cleanHint)
                put("readByPartner", false)
                put("createdAt", FieldValue.serverTimestamp())
            }
            batch.set(noteRef, notePayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLoveNote(
        coupleId: String,
        memberUids: List<String>,
        senderName: String,
        body: String,
        moodTag: String? = null,
        photoData: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() || cleanBody.length > 280) {
            return Result.failure(IllegalArgumentException("Pesan harus antara 1 hingga 280 karakter."))
        }
        val cleanMood = moodTag?.trim()?.take(32)?.takeIf { it.isNotEmpty() }
        val cleanSender = senderName.trim().take(40).ifBlank { "Pasangan" }
        val cleanPhoto = photoData?.takeIf { it.isNotBlank() && it.length <= 160_000 }
        val noteRef = db.collection("couples").document(coupleId).collection("notes").document()
        return try {
            val payload = buildMap<String, Any> {
                put("memberUids", memberUids)
                put("senderUid", uid)
                put("senderName", cleanSender)
                put("noteType", NoteType.LOVE_NOTE)
                put("body", cleanBody)
                if (cleanMood != null) put("moodTag", cleanMood)
                if (cleanPhoto != null) put("photoData", cleanPhoto)
                put("pinned", false)
                put("reactions", emptyMap<String, String>())
                put("readByPartner", false)
                put("createdAt", FieldValue.serverTimestamp())
            }
            noteRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, noteRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleNotePin(coupleId: String?, noteId: String, pinned: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = if (!coupleId.isNullOrBlank()) {
            db.collection("couples").document(coupleId).collection("notes").document(noteId)
        } else {
            db.collection("users").document(uid).collection("personalNotes").document(noteId)
        }
        return try {
            ref.update(mapOf("pinned" to pinned)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun setNoteReaction(
        coupleId: String?,
        noteId: String,
        existingReactions: Map<String, String>,
        reactionKey: String?
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = if (!coupleId.isNullOrBlank()) {
            db.collection("couples").document(coupleId).collection("notes").document(noteId)
        } else {
            db.collection("users").document(uid).collection("personalNotes").document(noteId)
        }
        val updatedMap = existingReactions.toMutableMap().apply {
            if (reactionKey.isNullOrBlank() || this[uid] == reactionKey) {
                remove(uid)
            } else {
                put(uid, reactionKey.take(24))
            }
        }
        return try {
            ref.update(mapOf("reactions" to updatedMap)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markNoteRead(coupleId: String, noteId: String): Result<Unit> {
        val path = "couples/$coupleId/notes/$noteId"
        return try {
            requireUserId()
            db.collection("couples").document(coupleId)
                .collection("notes").document(noteId)
                .update(mapOf("readByPartner" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnNote(coupleId: String, noteId: String): Result<Unit> {
        val path = "couples/$coupleId/notes/$noteId"
        return try {
            requireUserId()
            db.collection("couples").document(coupleId)
                .collection("notes").document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Time Together & Disconnect Mutations (Active Couple)
    // -------------------------------------------------------------------------

    suspend fun updateTimeTogether(
        coupleId: String,
        relationshipStartEpochMs: Long?,
        lastMetEpochMs: Long?,
        nextMeetEpochMs: Long?,
        nextMeetLabel: String?
    ): Result<Unit> {
        val path = "couples/$coupleId"
        return try {
            requireUserId()
            val cleanLabel = nextMeetLabel?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["relationshipStartEpochMs"] =
                relationshipStartEpochMs?.takeIf { it > 0L } ?: FieldValue.delete()
            updates["lastMetEpochMs"] =
                lastMetEpochMs?.takeIf { it > 0L } ?: FieldValue.delete()
            updates["nextMeetEpochMs"] =
                nextMeetEpochMs?.takeIf { it > 0L } ?: FieldValue.delete()
            updates["nextMeetLabel"] = cleanLabel ?: FieldValue.delete()

            db.collection("couples").document(coupleId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun disconnectCouple(coupleId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "couples/$coupleId"
        return try {
            val batch = db.batch()
            val presenceRef = db.collection("couples").document(coupleId)
                .collection("presence").document(uid)
            batch.update(
                presenceRef,
                mapOf(
                    "sharingEnabled" to false,
                    "latitude" to FieldValue.delete(),
                    "longitude" to FieldValue.delete(),
                    "accuracyMeters" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val coupleRef = db.collection("couples").document(coupleId)
            batch.update(
                coupleRef,
                mapOf(
                    "status" to CoupleStatus.DISCONNECTED,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "coupleId" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Our Places & Arrival Notification Zones (Solo & Couple)
    // -------------------------------------------------------------------------

    suspend fun addPlace(
        coupleId: String?,
        memberUids: List<String>?,
        creatorName: String,
        title: String,
        category: String,
        note: String?,
        memoryDateEpochMs: Long?,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 250.0,
        arrivalAlertEnabled: Boolean = category == PlaceCategory.ARRIVAL_ZONE,
        photoData: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama tempat tidak boleh kosong."))
        }
        val cleanNote = note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
        val cleanCreator = creatorName.trim().take(40).ifBlank { "Kamu" }
        val cleanPhoto = photoData?.takeIf { it.isNotBlank() && it.length <= 160_000 }
        val safeRadius = radiusMeters.coerceIn(50.0, 5000.0)

        val placeRef = if (!coupleId.isNullOrBlank() && memberUids != null && memberUids.size == 2) {
            db.collection("couples").document(coupleId).collection("places").document()
        } else {
            db.collection("users").document(uid).collection("personalPlaces").document()
        }

        return try {
            val payload = buildMap<String, Any> {
                if (!coupleId.isNullOrBlank() && memberUids != null && memberUids.size == 2) {
                    put("memberUids", memberUids)
                }
                put("createdByUid", uid)
                put("createdByName", cleanCreator)
                put("title", cleanTitle)
                put("category", category)
                if (cleanNote != null) put("note", cleanNote)
                if (cleanPhoto != null) put("photoData", cleanPhoto)
                if (memoryDateEpochMs != null && memoryDateEpochMs > 0L) {
                    put("memoryDateEpochMs", memoryDateEpochMs)
                }
                put("latitude", latitude.coerceIn(-90.0, 90.0))
                put("longitude", longitude.coerceIn(-180.0, 180.0))
                put("radiusMeters", safeRadius)
                put("arrivalAlertEnabled", arrivalAlertEnabled)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            placeRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, placeRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePlaceArrivalAlert(
        coupleId: String?,
        placeId: String,
        enabled: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = if (!coupleId.isNullOrBlank()) {
            db.collection("couples").document(coupleId).collection("places").document(placeId)
        } else {
            db.collection("users").document(uid).collection("personalPlaces").document(placeId)
        }
        return try {
            ref.update(
                mapOf(
                    "arrivalAlertEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deletePlace(coupleId: String?, placeId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = if (!coupleId.isNullOrBlank()) {
            db.collection("couples").document(coupleId).collection("places").document(placeId)
        } else {
            db.collection("users").document(uid).collection("personalPlaces").document(placeId)
        }
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Live Mood Status, Local Timezone, Avatar Sync, Quick Poke & Arrival Alert
    // -------------------------------------------------------------------------

    suspend fun updateLiveStatus(
        statusText: String?,
        photoUrl: String?,
        activeCoupleId: String?
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanStatus = statusText?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
        val cleanPhoto = photoUrl?.trim()?.take(512)?.takeIf { it.isNotEmpty() }
        val tzId = java.util.TimeZone.getDefault().id.take(64)
        val userPath = "users/$uid"
        return try {
            val userUpdates = mutableMapOf<String, Any>(
                "timeZoneId" to tzId,
                "statusText" to (cleanStatus ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhoto != null) userUpdates["photoUrl"] = cleanPhoto
            db.collection("users").document(uid).update(userUpdates).await()

            if (!activeCoupleId.isNullOrBlank()) {
                val presUpdates = mutableMapOf<String, Any>(
                    "timeZoneId" to tzId,
                    "statusText" to (cleanStatus ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) presUpdates["photoUrl"] = cleanPhoto
                db.collection("couples").document(activeCoupleId)
                    .collection("presence").document(uid)
                    .update(presUpdates)
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun sendQuickPoke(
        coupleId: String,
        memberUids: List<String>,
        senderName: String,
        pokeText: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanPoke = pokeText.trim().take(80).ifBlank { "Lagi kangen." }
        val cleanSender = senderName.trim().take(40).ifBlank { "Pasangan" }
        val path = "couples/$coupleId/presence/$uid"
        return try {
            val batch = db.batch()
            val presRef = db.collection("couples").document(coupleId)
                .collection("presence").document(uid)
            batch.update(
                presRef,
                mapOf(
                    "lastPokeText" to cleanPoke,
                    "lastPokeAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val noteRef = db.collection("couples").document(coupleId)
                .collection("notes").document()
            batch.set(
                noteRef,
                mapOf(
                    "memberUids" to memberUids,
                    "senderUid" to uid,
                    "senderName" to cleanSender,
                    "noteType" to NoteType.POKE_NUDGE,
                    "body" to cleanPoke,
                    "moodTag" to "Sapaan",
                    "readByPartner" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendArrivalAlert(
        coupleId: String,
        memberUids: List<String>,
        senderName: String,
        placeTitle: String,
        arrived: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = placeTitle.trim().take(60)
        val cleanSender = senderName.trim().take(40).ifBlank { "Pasangan" }
        val body = if (arrived) {
            "Baru saja tiba di $cleanTitle"
        } else {
            "Baru saja berangkat dari $cleanTitle"
        }
        val path = "couples/$coupleId/notes"
        return try {
            val batch = db.batch()
            val presRef = db.collection("couples").document(coupleId)
                .collection("presence").document(uid)
            batch.update(
                presRef,
                mapOf(
                    "safeStatusMessage" to body.take(160),
                    "safeCheckedInAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val noteRef = db.collection("couples").document(coupleId)
                .collection("notes").document()
            batch.set(
                noteRef,
                mapOf(
                    "memberUids" to memberUids,
                    "senderUid" to uid,
                    "senderName" to cleanSender,
                    "noteType" to NoteType.ARRIVAL_ALERT,
                    "body" to body,
                    "moodTag" to if (arrived) "Tiba" else "Berangkat",
                    "locationHint" to cleanTitle,
                    "readByPartner" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Reunion Bucket List & Daily Couple Question (Solo & Couple)
    // -------------------------------------------------------------------------

    suspend fun addBucketItem(
        coupleId: String?,
        memberUids: List<String>?,
        creatorName: String,
        title: String,
        category: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Rencana tidak boleh kosong."))
        }
        val cleanCreator = creatorName.trim().take(40).ifBlank { "Kamu" }
        val safeCat = if (category in listOf("makan", "wisata", "nonton", "lainnya")) category else "lainnya"
        val ref = if (!coupleId.isNullOrBlank() && memberUids != null && memberUids.size == 2) {
            db.collection("couples").document(coupleId).collection("bucketItems").document()
        } else {
            db.collection("users").document(uid).collection("bucketItems").document()
        }
        return try {
            val payload = buildMap<String, Any> {
                if (!coupleId.isNullOrBlank() && memberUids != null && memberUids.size == 2) {
                    put("memberUids", memberUids)
                }
                put("createdByUid", uid)
                put("createdByName", cleanCreator)
                put("title", cleanTitle)
                put("category", safeCat)
                put("completed", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleBucketItem(
        coupleId: String?,
        itemId: String,
        completed: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = if (!coupleId.isNullOrBlank()) {
            db.collection("couples").document(coupleId).collection("bucketItems").document(itemId)
        } else {
            db.collection("users").document(uid).collection("bucketItems").document(itemId)
        }
        return try {
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBucketItem(coupleId: String?, itemId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = if (!coupleId.isNullOrBlank()) {
            db.collection("couples").document(coupleId).collection("bucketItems").document(itemId)
        } else {
            db.collection("users").document(uid).collection("bucketItems").document(itemId)
        }
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitDailyAnswer(
        coupleId: String?,
        memberUids: List<String>?,
        dayKey: String,
        promptText: String,
        existingAnswers: Map<String, String>?,
        answerText: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanAnswer = answerText.trim().take(280)
        if (cleanAnswer.isEmpty()) {
            return Result.failure(IllegalArgumentException("Jawaban tidak boleh kosong."))
        }
        val ref = if (!coupleId.isNullOrBlank() && memberUids != null && memberUids.size == 2) {
            db.collection("couples").document(coupleId).collection("dailyQuestions").document(dayKey)
        } else {
            db.collection("users").document(uid).collection("dailyQuestions").document(dayKey)
        }
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    if (!coupleId.isNullOrBlank() && memberUids != null && memberUids.size == 2) {
                        put("memberUids", memberUids)
                    }
                    put("dayKey", dayKey)
                    put("promptText", promptText.take(200))
                    put("answers", mapOf(uid to cleanAnswer))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val merged = (existingAnswers ?: emptyMap()).toMutableMap().apply {
                    put(uid, cleanAnswer)
                }
                ref.update(
                    mapOf(
                        "answers" to merged,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }
}
