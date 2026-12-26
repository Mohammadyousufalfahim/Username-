package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class BloodBankRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ─── Config & RBAC ───────────────────────────────────────────────────────
    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("global")
            .snapshots()
            .map { snap -> snap.toObject(AppConfig::class.java, estimate) ?: AppConfig() }
            .logAndRethrow(OperationType.GET, "app_config/global")

    suspend fun updateBlueTickConfig(value: Int, unit: String): Result<Unit> = runMutation(
        op = OperationType.WRITE,
        path = "app_config/global",
    ) { uid ->
        val safeValue = value.coerceIn(1, 3650)
        val safeUnit = if (unit in listOf("days", "months", "years")) unit else "days"
        val days = DeviceAndImageUtils.durationToDays(safeValue, safeUnit)
        db.collection("app_config").document("global").set(
            mapOf(
                "blueTickDurationDays" to days,
                "blueTickValue" to safeValue,
                "blueTickUnit" to safeUnit,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).awaitResult()
    }

    fun observeRole(uid: String): Flow<UserRole> =
        db.collection("roles").document(uid)
            .snapshots()
            .map { snap ->
                if (isBootstrappedAdmin()) {
                    UserRole.ADMIN
                } else {
                    when (snap.getString("role")) {
                        "ADMIN" -> UserRole.ADMIN
                        "MODERATOR" -> UserRole.MODERATOR
                        else -> UserRole.USER
                    }
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (isBootstrappedAdmin()) emit(UserRole.ADMIN) else emit(UserRole.USER)
            }

    fun observeAllRoles(): Flow<List<RoleAssignment>> =
        db.collection("roles")
            .snapshots()
            .map { snap -> snap.toObjects(RoleAssignment::class.java, estimate) }
            .logAndRethrow(OperationType.LIST, "roles")

    suspend fun assignRole(targetUid: String, role: String, displayName: String, email: String): Result<Unit> =
        runMutation(OperationType.WRITE, "roles/$targetUid") { uid ->
            require(targetUid.isNotBlank()) { "User ID required" }
            require(role in listOf("ADMIN", "MODERATOR")) { "Invalid role" }
            val ref = db.collection("roles").document(targetUid)
            val exists = ref.get().awaitResult().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "role" to role,
                        "displayName" to displayName.take(100).ifBlank { targetUid },
                        "email" to email.take(150),
                        "assignedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).awaitResult()
            } else {
                ref.set(
                    mapOf(
                        "userId" to targetUid,
                        "role" to role,
                        "displayName" to displayName.take(100).ifBlank { targetUid },
                        "email" to email.take(150),
                        "assignedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).awaitResult()
            }
        }

    suspend fun removeRole(targetUid: String): Result<Unit> =
        runMutation(OperationType.DELETE, "roles/$targetUid") {
            db.collection("roles").document(targetUid).delete().awaitResult()
        }

    // ─── Device Blocking ─────────────────────────────────────────────────────
    fun observeDeviceBlocked(deviceHash: String): Flow<Boolean> =
        db.collection("blocked_devices").document(deviceHash)
            .snapshots()
            .map { snap -> snap.exists() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(false)
            }

    fun observeBlockedDevices(): Flow<List<BlockedDevice>> =
        db.collection("blocked_devices")
            .snapshots()
            .map { snap -> snap.toObjects(BlockedDevice::class.java, estimate) }
            .logAndRethrow(OperationType.LIST, "blocked_devices")

    suspend fun blockDevice(deviceHash: String, reason: String, userName: String): Result<Unit> =
        runMutation(OperationType.CREATE, "blocked_devices/$deviceHash") { uid ->
            val cleanHash = deviceHash.trim()
            require(cleanHash.length in 6..128) { "Device hash must be 6..128 chars" }
            db.collection("blocked_devices").document(cleanHash).set(
                mapOf(
                    "deviceHash" to cleanHash,
                    "reason" to reason.trim().ifBlank { "Policy violation" }.take(300),
                    "userName" to userName.trim().take(100),
                    "blockedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun unblockDevice(deviceHash: String): Result<Unit> =
        runMutation(OperationType.DELETE, "blocked_devices/$deviceHash") {
            db.collection("blocked_devices").document(deviceHash).delete().awaitResult()
        }

    // ─── Users & Private PII ─────────────────────────────────────────────────
    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null }
            .logAndRethrow(OperationType.GET, "users/$uid", uid)

    fun observeUserPrivateInfo(uid: String): Flow<UserPrivateInfo?> =
        db.collection("users_private").document(uid)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(UserPrivateInfo::class.java, estimate) else null }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    /** Aligned with rule: allow list: if isSignedIn() && (isAdmin() || resource.data.status == 'APPROVED') */
    fun observeApprovedDonors(): Flow<List<UserProfile>> =
        db.collection("users")
            .whereEqualTo("status", UserStatus.APPROVED.raw)
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, estimate) }
            .logAndRethrow(OperationType.LIST, "users")

    /** Admin-only full user list */
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, estimate) }
            .logAndRethrow(OperationType.LIST, "users")

    /** Admin-only full PII map keyed by uid */
    fun observeAllPrivateInfoForAdmin(): Flow<Map<String, UserPrivateInfo>> =
        db.collection("users_private")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserPrivateInfo::class.java, estimate)
                    .associateBy { it.userId.ifBlank { it.id } }
            }
            .logAndRethrow(OperationType.LIST, "users_private")

    suspend fun submitDonorRegistration(
        fullName: String,
        phone: String,
        email: String,
        bloodGroup: String,
        division: String,
        district: String,
        upazila: String,
        bio: String,
        donationCount: Long,
        lastDonationEpochMs: Long,
        profilePhotoBase64: String,
        selfieBase64: String,
        nidFrontBase64: String,
        nidBackBase64: String,
        deviceHash: String,
        autoApproveForAdmin: Boolean,
        dateOfBirth: String = "",
        gender: String = "",
    ): Result<Unit> = runMutation(OperationType.CREATE, "users") { uid ->
        val safeName = fullName.trim().take(100)
        require(safeName.length >= 2) { "Name must be at least 2 characters" }
        val safePhone = phone.trim().take(30)
        require(safePhone.length >= 5) { "Valid phone number required" }
        val safeEmail = email.trim().take(150)
        require(safeEmail.length >= 3) { "Valid email required" }
        require(bloodGroup in ALL_BLOOD_GROUPS) { "Invalid blood group" }
        val safeDob = dateOfBirth.trim().take(40)
        val safeGender = gender.trim().uppercase().let {
            if (it in listOf("MALE", "FEMALE", "OTHER")) it else ""
        }

        val targetStatus = if (autoApproveForAdmin && isBootstrappedAdmin()) {
            UserStatus.APPROVED.raw
        } else {
            UserStatus.PENDING.raw
        }

        val publicMap = mapOf(
            "userId" to uid,
            "fullName" to safeName,
            "bloodGroup" to bloodGroup,
            "division" to division.trim().take(80),
            "district" to district.trim().take(80),
            "upazila" to upazila.trim().take(80),
            "status" to targetStatus,
            "donationCount" to donationCount.coerceIn(0L, 500L),
            "lastDonationEpochMs" to lastDonationEpochMs.coerceAtLeast(0L),
            "profilePhotoBase64" to profilePhotoBase64.take(255_000),
            "coverPhotoBase64" to "",
            "bio" to bio.trim().take(300),
            "deviceHash" to deviceHash.take(128),
            "dateOfBirth" to safeDob,
            "gender" to safeGender,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("users").document(uid).set(publicMap).awaitResult()

        val privateMap = mapOf(
            "userId" to uid,
            "phone" to safePhone,
            "email" to safeEmail,
            "deviceHash" to deviceHash.take(128),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("users_private").document(uid).set(privateMap).awaitResult()

        val verifyMap = mapOf(
            "userId" to uid,
            "fullName" to safeName,
            "phone" to safePhone,
            "email" to safeEmail,
            "bloodGroup" to bloodGroup,
            "division" to division.trim().take(80),
            "district" to district.trim().take(80),
            "upazila" to upazila.trim().take(80),
            "selfieBase64" to selfieBase64.take(255_000),
            "nidFrontBase64" to nidFrontBase64.take(255_000),
            "nidBackBase64" to nidBackBase64.take(255_000),
            "telegramSent" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("verification_docs").document(uid).set(verifyMap).awaitResult()
    }

    suspend fun ensureBootstrappedAdminProfile(
        displayName: String,
        email: String,
        deviceHash: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "users") { uid ->
        if (!isBootstrappedAdmin()) return@runMutation
        val userRef = db.collection("users").document(uid)
        if (!userRef.get().awaitResult().exists()) {
            userRef.set(
                mapOf(
                    "userId" to uid,
                    "fullName" to displayName.ifBlank { "Eidgah Admin" }.take(100),
                    "bloodGroup" to "O+",
                    "division" to "Chattogram",
                    "district" to "Cox's Bazar",
                    "upazila" to "Eidgah",
                    "status" to UserStatus.APPROVED.raw,
                    "donationCount" to 0L,
                    "lastDonationEpochMs" to 0L,
                    "profilePhotoBase64" to "",
                    "coverPhotoBase64" to "",
                    "bio" to "Administrator — Eidgah Blood Bank",
                    "deviceHash" to deviceHash.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
            db.collection("users_private").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "phone" to "Not set",
                    "email" to email.ifBlank { BOOTSTRAPPED_ADMIN_EMAIL }.take(150),
                    "deviceHash" to deviceHash.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }
    }

    suspend fun updateProfilePhoto(uid: String, base64: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$uid") { currentUid ->
            check(currentUid == uid || isBootstrappedAdmin()) { "Cannot edit another user's photo" }
            db.collection("users").document(uid).update(
                mapOf(
                    "profilePhotoBase64" to base64.take(255_000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun updateCoverPhoto(uid: String, base64: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$uid") { currentUid ->
            check(currentUid == uid || isBootstrappedAdmin()) { "Cannot edit another user's cover" }
            db.collection("users").document(uid).update(
                mapOf(
                    "coverPhotoBase64" to base64.take(255_000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun recordNewDonation(uid: String, newCount: Long, donationEpochMs: Long): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$uid") {
            db.collection("users").document(uid).update(
                mapOf(
                    "donationCount" to newCount.coerceIn(0L, 500L),
                    "lastDonationEpochMs" to donationEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun adminUpdateUserStatus(targetUid: String, status: UserStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$targetUid") {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "status" to status.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun adminCreateUser(
        fullName: String,
        phone: String,
        email: String,
        bloodGroup: String,
        division: String,
        district: String,
        upazila: String,
        donationCount: Long,
        lastDonationEpochMs: Long,
    ): Result<String> = try {
        requireUserId()
        val safeName = fullName.trim().take(100)
        require(safeName.length >= 2) { "Name too short" }
        val newId = "donor_" + java.util.UUID.randomUUID().toString().replace("-", "").take(16)
        db.collection("users").document(newId).set(
            mapOf(
                "userId" to newId,
                "fullName" to safeName,
                "bloodGroup" to bloodGroup,
                "division" to division,
                "district" to district,
                "upazila" to upazila,
                "status" to UserStatus.APPROVED.raw,
                "donationCount" to donationCount.coerceIn(0L, 500L),
                "lastDonationEpochMs" to lastDonationEpochMs.coerceAtLeast(0L),
                "profilePhotoBase64" to "",
                "coverPhotoBase64" to "",
                "bio" to "",
                "deviceHash" to "admin-created",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).awaitResult()
        db.collection("users_private").document(newId).set(
            mapOf(
                "userId" to newId,
                "phone" to phone.trim().take(30),
                "email" to email.trim().take(150),
                "deviceHash" to "admin-created",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).awaitResult()
        Result.success(newId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users")
        Result.failure(e)
    }

    suspend fun adminDeleteUser(targetUid: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$targetUid") {
            db.collection("users").document(targetUid).delete().awaitResult()
            try {
                db.collection("users_private").document(targetUid).delete().awaitResult()
            } catch (_: Exception) { }
            try {
                db.collection("verification_docs").document(targetUid).delete().awaitResult()
            } catch (_: Exception) { }
        }

    // ─── Verification Docs & Telegram Settings (Admin Only) ──────────────────
    fun observeVerificationDocsForAdmin(): Flow<Map<String, VerificationDoc>> =
        db.collection("verification_docs")
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationDoc::class.java, estimate)
                    .associateBy { it.userId.ifBlank { it.id } }
            }
            .logAndRethrow(OperationType.LIST, "verification_docs")

    suspend fun markVerificationTelegramSent(targetUid: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "verification_docs/$targetUid") {
            db.collection("verification_docs").document(targetUid).update(
                mapOf(
                    "telegramSent" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    fun observeTelegramConfigForAdmin(): Flow<TelegramConfig> =
        db.collection("admin_settings").document("telegram")
            .snapshots()
            .map { snap -> snap.toObject(TelegramConfig::class.java, estimate) ?: TelegramConfig() }
            .logAndRethrow(OperationType.GET, "admin_settings/telegram")

    suspend fun saveTelegramConfig(botToken: String, chatId: String, enabled: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "admin_settings/telegram") { uid ->
            db.collection("admin_settings").document("telegram").set(
                mapOf(
                    "botToken" to botToken.trim().take(200),
                    "chatId" to chatId.trim().take(64),
                    "enabled" to enabled,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    // ─── Social Media Posts, Likes, Comments & Reports ───────────────────────
    /** Aligned with rule: allow list: if isSignedIn() && (isModerator() || resource.data.status == 'ACTIVE') */
    fun observeActivePosts(): Flow<List<Post>> =
        db.collection("posts")
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrow(OperationType.LIST, "posts")

    suspend fun createPost(
        profile: UserProfile,
        content: String,
        category: PostCategory,
        bloodGroupNeeded: String,
        division: String,
        district: String,
        upazila: String,
        imageBase64: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "posts") { uid ->
        val safeContent = content.trim().take(2000)
        require(safeContent.isNotEmpty()) { "Post content cannot be empty" }
        val ref = db.collection("posts").document()
        ref.set(
            mapOf(
                "authorId" to uid,
                "authorName" to profile.fullName.ifBlank { "Donor" }.take(100),
                "authorBloodGroup" to profile.bloodGroup,
                "authorPhotoBase64" to profile.profilePhotoBase64.take(255_000),
                "authorLastDonationEpochMs" to profile.lastDonationEpochMs,
                "content" to safeContent,
                "category" to category.raw,
                "bloodGroupNeeded" to bloodGroupNeeded.take(10),
                "division" to division.take(80),
                "district" to district.take(80),
                "upazila" to upazila.take(80),
                "imageBase64" to imageBase64.take(255_000),
                "status" to "ACTIVE",
                "likeCount" to 0L,
                "commentCount" to 0L,
                "reportCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).awaitResult()
    }

    suspend fun toggleLike(postId: String, currentlyLiked: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "posts/$postId/likes") { uid ->
            val likeRef = db.collection("posts").document(postId).collection("likes").document(uid)
            val postRef = db.collection("posts").document(postId)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likeCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likeCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().awaitResult()
        }

    fun observePostLikes(postId: String): Flow<Set<String>> =
        db.collection("posts").document(postId).collection("likes")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logAndRethrow(OperationType.LIST, "posts/$postId/likes")

    fun observeComments(postId: String): Flow<List<PostComment>> =
        db.collection("posts").document(postId).collection("comments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PostComment::class.java, estimate)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrow(OperationType.LIST, "posts/$postId/comments")

    suspend fun addComment(postId: String, profile: UserProfile, text: String): Result<Unit> =
        runMutation(OperationType.CREATE, "posts/$postId/comments") { uid ->
            val safeText = text.trim().take(1000)
            require(safeText.isNotEmpty()) { "Comment cannot be empty" }
            val commentRef = db.collection("posts").document(postId).collection("comments").document()
            val postRef = db.collection("posts").document(postId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to profile.fullName.ifBlank { "Donor" }.take(100),
                    "authorBloodGroup" to profile.bloodGroup,
                    "authorPhotoBase64" to profile.profilePhotoBase64.take(255_000),
                    "text" to safeText,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().awaitResult()
        }

    suspend fun deletePost(postId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "posts/$postId") {
            db.collection("posts").document(postId).delete().awaitResult()
        }

    suspend fun setPostRemoved(postId: String, removed: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "posts/$postId") {
            db.collection("posts").document(postId).update(
                mapOf(
                    "status" to if (removed) "REMOVED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun submitReport(post: Post, reporterName: String, reason: String): Result<Unit> =
        runMutation(OperationType.CREATE, "reports") { uid ->
            val safeReason = reason.trim().take(500)
            require(safeReason.length >= 2) { "Please describe the reason" }
            val reportRef = db.collection("reports").document()
            val postRef = db.collection("posts").document(post.id)
            val batch = db.batch()
            batch.set(
                reportRef,
                mapOf(
                    "postId" to post.id,
                    "postContentSnippet" to post.content.take(280),
                    "postAuthorName" to post.authorName.take(100),
                    "reporterId" to uid,
                    "reporterName" to reporterName.ifBlank { "User" }.take(100),
                    "reason" to safeReason,
                    "status" to ReportStatus.OPEN.raw,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                postRef,
                mapOf(
                    "reportCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().awaitResult()
        }

    fun observeReportsForMod(): Flow<List<PostReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(PostReport::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrow(OperationType.LIST, "reports")

    suspend fun resolveReportAndRemovePost(reportId: String, postId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "reports/$reportId") {
            setPostRemoved(postId, removed = true).getOrThrow()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to ReportStatus.RESOLVED.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    suspend fun dismissReport(reportId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "reports/$reportId") {
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to ReportStatus.DISMISSED.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).awaitResult()
        }

    // ─── Notifications ───────────────────────────────────────────────────────
    /** Aligned with rule: allow list: if isSignedIn() && (isAdmin() || resource.data.visible == true) */
    fun observeNotifications(): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("visible", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrow(OperationType.LIST, "notifications")

    suspend fun sendBroadcastNotification(
        titleBn: String,
        titleEn: String,
        bodyBn: String,
        bodyEn: String,
        category: String = "NOTICE",
    ): Result<Unit> = runMutation(OperationType.CREATE, "notifications") { uid ->
        val safeTitleBn = titleBn.trim().ifBlank { titleEn.trim() }.take(120)
        val safeTitleEn = titleEn.trim().ifBlank { titleBn.trim() }.take(120)
        val safeBodyBn = bodyBn.trim().ifBlank { bodyEn.trim() }.take(1000)
        val safeBodyEn = bodyEn.trim().ifBlank { bodyBn.trim() }.take(1000)
        require(safeTitleBn.isNotEmpty() && safeBodyBn.isNotEmpty()) { "Title and message required" }
        db.collection("notifications").document().set(
            mapOf(
                "titleBn" to safeTitleBn,
                "titleEn" to safeTitleEn,
                "bodyBn" to safeBodyBn,
                "bodyEn" to safeBodyEn,
                "category" to category.take(40),
                "visible" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).awaitResult()
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "notifications/$notificationId") {
            db.collection("notifications").document(notificationId).delete().awaitResult()
        }

    private suspend inline fun runMutation(
        op: OperationType,
        path: String,
        block: (uid: String) -> Unit,
    ): Result<Unit> = try {
        val uid = requireUserId()
        block(uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
