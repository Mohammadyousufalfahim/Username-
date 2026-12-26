package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.BlockedDevice
import com.example.data.BloodBankRepository
import com.example.data.DeviceAndImageUtils
import com.example.data.DonorFilter
import com.example.data.Post
import com.example.data.PostCategory
import com.example.data.PostComment
import com.example.data.PostReport
import com.example.data.RoleAssignment
import com.example.data.TelegramBotService
import com.example.data.TelegramConfig
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.UserStatus
import com.example.data.VerificationDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionGate {
    data object Loading : SessionGate
    data object DeviceBlocked : SessionGate
    data object NeedsRegistration : SessionGate
    data class Pending(val profile: UserProfile) : SessionGate
    data class Rejected(val profile: UserProfile) : SessionGate
    data class Approved(val profile: UserProfile) : SessionGate
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: BloodBankRepository,
    private val telegramService: TelegramBotService,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val deviceHash: String,
    private val emailVerified: Boolean,
) : ViewModel() {

    private val isBootstrappedAdmin: Boolean =
        currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && emailVerified

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvent = _toastEvent.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _donorFilter = MutableStateFlow(DonorFilter())
    val donorFilter: StateFlow<DonorFilter> = _donorFilter.asStateFlow()

    private val _postCategoryFilter = MutableStateFlow<PostCategory?>(null)
    val postCategoryFilter: StateFlow<PostCategory?> = _postCategoryFilter.asStateFlow()

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .safeCatch(AppConfig(), "appConfig")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), AppConfig())

    val blueTickDurationDays: StateFlow<Int> = appConfig
        .map { it.blueTickDurationDays.toInt().coerceIn(1, 3650) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 90)

    val userRole: StateFlow<UserRole> = repository.observeRole(currentUserId)
        .safeCatch(if (isBootstrappedAdmin) UserRole.ADMIN else UserRole.USER, "role")
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_MS),
            if (isBootstrappedAdmin) UserRole.ADMIN else UserRole.USER,
        )

    private val deviceBlocked: StateFlow<Boolean> = repository.observeDeviceBlocked(deviceHash)
        .safeCatch(false, "deviceBlocked")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), false)

    val myProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catchFirestoreError("myProfile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val myPrivateInfo: StateFlow<UserPrivateInfo?> = repository.observeUserPrivateInfo(currentUserId)
        .safeCatch(null, "myPrivateInfo")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), null)

    val sessionGate: StateFlow<SessionGate> = combine(
        myProfile,
        deviceBlocked,
        userRole,
    ) { profileState, blocked, role ->
        val gate: SessionGate = when {
            blocked && role != UserRole.ADMIN && !isBootstrappedAdmin -> SessionGate.DeviceBlocked
            profileState is UiState.Loading -> SessionGate.Loading
            profileState is UiState.Error -> SessionGate.NeedsRegistration
            profileState is UiState.Success -> {
                val profile = profileState.data
                if (profile == null) {
                    SessionGate.NeedsRegistration
                } else {
                    when (profile.status) {
                        UserStatus.APPROVED.raw -> SessionGate.Approved(profile)
                        UserStatus.REJECTED.raw, UserStatus.SUSPENDED.raw ->
                            if (isBootstrappedAdmin) SessionGate.Approved(profile) else SessionGate.Rejected(profile)
                        else ->
                            if (isBootstrappedAdmin) SessionGate.Approved(profile) else SessionGate.Pending(profile)
                    }
                }
            }
            else -> SessionGate.Loading
        }
        gate
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), SessionGate.Loading)

    private val isApprovedOrAdmin: Flow<Boolean> = sessionGate.map { it is SessionGate.Approved }

    val postsState: StateFlow<UiState<List<Post>>> = isApprovedOrAdmin
        .flatMapLatest { approved ->
            if (!approved) flowOf(UiState.Success(emptyList()))
            else repository.observeActivePosts()
                .map<List<Post>, UiState<List<Post>>> { UiState.Success(it) }
                .catchFirestoreError("posts")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val filteredPostsState: StateFlow<UiState<List<Post>>> = combine(
        postsState,
        _postCategoryFilter,
    ) { state, category ->
        if (state !is UiState.Success || category == null) state
        else UiState.Success(state.data.filter { it.category == category.raw })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val approvedDonorsState: StateFlow<UiState<List<UserProfile>>> = isApprovedOrAdmin
        .flatMapLatest { approved ->
            if (!approved) flowOf(UiState.Success(emptyList()))
            else repository.observeApprovedDonors()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catchFirestoreError("donors")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val filteredDonors: StateFlow<List<UserProfile>> = combine(
        approvedDonorsState,
        _donorFilter,
        blueTickDurationDays,
        _nowMs,
    ) { state, filter, tickDays, now ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.filter { donor ->
            val matchGroup = filter.bloodGroup.isNullOrBlank() || donor.bloodGroup == filter.bloodGroup
            val matchDiv = filter.division.isNullOrBlank() || donor.division.equals(filter.division, ignoreCase = true)
            val matchDist = filter.district.isNullOrBlank() || donor.district.equals(filter.district, ignoreCase = true)
            val matchUpz = filter.upazila.isNullOrBlank() || donor.upazila.equals(filter.upazila, ignoreCase = true)
            val matchQuery = filter.query.isBlank() ||
                donor.fullName.contains(filter.query.trim(), ignoreCase = true) ||
                donor.upazila.contains(filter.query.trim(), ignoreCase = true) ||
                donor.district.contains(filter.query.trim(), ignoreCase = true)
            val matchEligible = !filter.eligibleOnly || DeviceAndImageUtils.isEligibleToDonate(donor.lastDonationEpochMs, now)
            val matchBlue = !filter.blueTickOnly || DeviceAndImageUtils.isBlueTickActive(donor.lastDonationEpochMs, tickDays, now)
            matchGroup && matchDiv && matchDist && matchUpz && matchQuery && matchEligible && matchBlue
        }.sortedWith(
            compareByDescending<UserProfile> {
                DeviceAndImageUtils.isBlueTickActive(it.lastDonationEpochMs, tickDays, now)
            }.thenByDescending { it.donationCount }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications()
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catchFirestoreError("notifications")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    // ─── Moderator & Admin Scoped Streams ────────────────────────────────────
    val reportsState: StateFlow<List<PostReport>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN || role == UserRole.MODERATOR) {
                repository.observeReportsForMod().safeCatch(emptyList(), "reports")
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val adminAllUsers: StateFlow<List<UserProfile>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeAllUsersForAdmin().safeCatch(emptyList(), "adminUsers")
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val adminPrivateInfoMap: StateFlow<Map<String, UserPrivateInfo>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeAllPrivateInfoForAdmin().safeCatch(emptyMap(), "adminPII")
            } else {
                flowOf(emptyMap())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyMap())

    val adminVerificationDocs: StateFlow<Map<String, VerificationDoc>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeVerificationDocsForAdmin().safeCatch(emptyMap(), "verificationDocs")
            } else {
                flowOf(emptyMap())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyMap())

    val adminTelegramConfig: StateFlow<TelegramConfig> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeTelegramConfigForAdmin().safeCatch(TelegramConfig(), "telegramConfig")
            } else {
                flowOf(TelegramConfig())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), TelegramConfig())

    val adminRoles: StateFlow<List<RoleAssignment>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeAllRoles().safeCatch(emptyList(), "roles")
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val adminBlockedDevices: StateFlow<List<BlockedDevice>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeBlockedDevices().safeCatch(emptyList(), "blockedDevices")
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    init {
        // Live clock ticker every 60 seconds for donation elapsed time & blue tick expiry
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                _nowMs.value = System.currentTimeMillis()
            }
        }
        // Automatically ensure bootstrapped admin has an approved profile
        if (isBootstrappedAdmin) {
            viewModelScope.launch {
                repository.ensureBootstrappedAdminProfile(
                    displayName = currentUserDisplayName,
                    email = currentUserEmail,
                    deviceHash = deviceHash,
                )
            }
        }
    }

    // ─── Filters ─────────────────────────────────────────────────────────────
    fun updateDonorFilter(transform: (DonorFilter) -> DonorFilter) {
        _donorFilter.value = transform(_donorFilter.value)
    }

    fun resetDonorFilter() {
        _donorFilter.value = DonorFilter()
    }

    fun setPostCategoryFilter(category: PostCategory?) {
        _postCategoryFilter.value = category
    }

    // ─── Registration & Profile ──────────────────────────────────────────────
    fun submitRegistration(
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
        dateOfBirth: String = "",
        gender: String = "",
        onDone: () -> Unit,
    ) {
        runAction {
            repository.submitDonorRegistration(
                fullName = fullName,
                phone = phone,
                email = email,
                bloodGroup = bloodGroup,
                division = division,
                district = district,
                upazila = upazila,
                bio = bio,
                donationCount = donationCount,
                lastDonationEpochMs = lastDonationEpochMs,
                profilePhotoBase64 = profilePhotoBase64,
                selfieBase64 = selfieBase64,
                nidFrontBase64 = nidFrontBase64,
                nidBackBase64 = nidBackBase64,
                deviceHash = deviceHash,
                autoApproveForAdmin = isBootstrappedAdmin,
                dateOfBirth = dateOfBirth,
                gender = gender,
            ).onSuccess {
                _toastEvent.tryEmit("Registration submitted for Admin approval")
                onDone()
            }.onFailure {
                _toastEvent.tryEmit(it.localizedMessage ?: "Failed to submit registration")
            }
        }
    }

    fun updateProfilePhoto(base64: String) = runAction {
        repository.updateProfilePhoto(currentUserId, base64)
            .onSuccess { _toastEvent.tryEmit("Profile photo updated") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Photo update failed") }
    }

    fun updateCoverPhoto(base64: String) = runAction {
        repository.updateCoverPhoto(currentUserId, base64)
            .onSuccess { _toastEvent.tryEmit("Cover photo updated") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Cover update failed") }
    }

    fun adminRecordNewDonation(
        targetUid: String,
        currentCount: Long,
        dateEpochMs: Long = System.currentTimeMillis(),
    ) = runAction {
        if (userRole.value != UserRole.ADMIN) {
            _toastEvent.tryEmit("Only Admin can update blood donation history")
            return@runAction
        }
        repository.recordNewDonation(targetUid, currentCount + 1L, dateEpochMs)
            .onSuccess {
                _nowMs.value = System.currentTimeMillis()
                _toastEvent.tryEmit("Blood donation updated!")
            }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Update failed") }
    }

    // ─── Posts, Likes, Comments, Reports ─────────────────────────────────────
    fun createPost(
        profile: UserProfile,
        content: String,
        category: PostCategory,
        bloodGroupNeeded: String,
        division: String,
        district: String,
        upazila: String,
        imageBase64: String,
        onDone: () -> Unit,
    ) = runAction {
        repository.createPost(profile, content, category, bloodGroupNeeded, division, district, upazila, imageBase64)
            .onSuccess {
                _toastEvent.tryEmit("Post published")
                onDone()
            }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Post failed") }
    }

    fun observePostLikes(postId: String): Flow<Set<String>> =
        repository.observePostLikes(postId).safeCatch(emptySet(), "likes")

    fun observeComments(postId: String): Flow<List<PostComment>> =
        repository.observeComments(postId).safeCatch(emptyList(), "comments")

    fun toggleLike(postId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.toggleLike(postId, currentlyLiked)
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Could not update reaction") }
        }
    }

    fun addComment(postId: String, profile: UserProfile, text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.addComment(postId, profile, text)
                .onSuccess { onDone() }
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Could not post comment") }
        }
    }

    fun deletePost(postId: String) = runAction {
        repository.deletePost(postId)
            .onSuccess { _toastEvent.tryEmit("Post deleted") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Delete failed") }
    }

    fun submitReport(post: Post, reporterName: String, reason: String, onDone: () -> Unit) = runAction {
        repository.submitReport(post, reporterName, reason)
            .onSuccess {
                _toastEvent.tryEmit("Report submitted")
                onDone()
            }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Report failed") }
    }

    // ─── Moderator & Admin Actions ───────────────────────────────────────────
    fun removeReportedPost(reportId: String, postId: String) = runAction {
        repository.resolveReportAndRemovePost(reportId, postId)
            .onSuccess { _toastEvent.tryEmit("Post removed") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Failed to remove post") }
    }

    fun dismissReport(reportId: String) = runAction {
        repository.dismissReport(reportId)
            .onSuccess { _toastEvent.tryEmit("Report dismissed") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Failed to dismiss report") }
    }

    fun setUserStatus(targetUid: String, status: UserStatus) = runAction {
        repository.adminUpdateUserStatus(targetUid, status)
            .onSuccess { _toastEvent.tryEmit("User status: ${status.raw}") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Status update failed") }
    }

    fun deleteUser(targetUid: String) = runAction {
        repository.adminDeleteUser(targetUid)
            .onSuccess { _toastEvent.tryEmit("User deleted") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Delete failed") }
    }

    fun sendVerificationToTelegram(doc: VerificationDoc) = runAction {
        val cfg = adminTelegramConfig.value
        if (cfg.botToken.isBlank() || cfg.chatId.isBlank()) {
            _toastEvent.tryEmit("Configure Telegram Bot Token & Chat ID first")
            return@runAction
        }
        telegramService.sendVerificationBundle(cfg.botToken, cfg.chatId, doc)
            .onSuccess { msg ->
                repository.markVerificationTelegramSent(doc.userId.ifBlank { doc.id })
                _toastEvent.tryEmit(msg)
            }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Telegram send failed") }
    }

    fun saveTelegramSettings(botToken: String, chatId: String, enabled: Boolean) = runAction {
        repository.saveTelegramConfig(botToken, chatId, enabled)
            .onSuccess { _toastEvent.tryEmit("Telegram settings saved") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Failed to save settings") }
    }

    fun testTelegramBot(botToken: String, chatId: String) = runAction {
        telegramService.testBotConnection(botToken, chatId)
            .onSuccess { msg -> _toastEvent.tryEmit(msg) }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Bot test failed") }
    }

    fun saveBlueTickDuration(value: Int, unit: String) = runAction {
        repository.updateBlueTickConfig(value, unit)
            .onSuccess { _toastEvent.tryEmit("Blue tick expiry updated") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Failed to update expiry") }
    }

    fun sendNotification(titleBn: String, titleEn: String, bodyBn: String, bodyEn: String, onDone: () -> Unit) = runAction {
        repository.sendBroadcastNotification(titleBn, titleEn, bodyBn, bodyEn)
            .onSuccess {
                _toastEvent.tryEmit("Notification sent")
                onDone()
            }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Failed to send notification") }
    }

    fun deleteNotification(id: String) = runAction {
        repository.deleteNotification(id)
            .onSuccess { _toastEvent.tryEmit("Notification deleted") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Delete failed") }
    }

    fun assignRole(targetUid: String, role: String, displayName: String, email: String) = runAction {
        repository.assignRole(targetUid, role, displayName, email)
            .onSuccess { _toastEvent.tryEmit("Assigned $role") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Role assignment failed") }
    }

    fun removeRole(targetUid: String) = runAction {
        repository.removeRole(targetUid)
            .onSuccess { _toastEvent.tryEmit("Role removed") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Failed to remove role") }
    }

    fun blockDevice(hash: String, reason: String, userName: String) = runAction {
        repository.blockDevice(hash, reason, userName)
            .onSuccess { _toastEvent.tryEmit("Device blocked") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Block failed") }
    }

    fun unblockDevice(hash: String) = runAction {
        repository.unblockDevice(hash)
            .onSuccess { _toastEvent.tryEmit("Device unblocked") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Unblock failed") }
    }

    fun adminCreateUser(
        fullName: String,
        phone: String,
        email: String,
        bloodGroup: String,
        division: String,
        district: String,
        upazila: String,
        donationCount: Long,
        lastDonationEpochMs: Long,
        onDone: () -> Unit,
    ) = runAction {
        repository.adminCreateUser(
            fullName, phone, email, bloodGroup, division, district, upazila, donationCount, lastDonationEpochMs,
        ).onSuccess {
            _toastEvent.tryEmit("User created & approved")
            onDone()
        }.onFailure {
            _toastEvent.tryEmit(it.localizedMessage ?: "Failed to create user")
        }
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun <T> Flow<UiState<T>>.catchFirestoreError(label: String): Flow<UiState<T>> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing $label", root)
            emit(UiState.Error(root.message ?: "Failed to load $label"))
        }

    private fun <T> Flow<T>.safeCatch(fallback: T, label: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error on $label", firestoreError ?: error)
            emit(fallback)
        }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_MS = 5000L
    }
}
