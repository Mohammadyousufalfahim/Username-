package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "mohammadyousufalfahim@gmail.com"
const val DEFAULT_BLUE_TICK_DAYS = 90

val ALL_BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

enum class AppLanguage(val code: String) {
    BN("bn"),
    EN("en"),
}

enum class UserStatus(val raw: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    SUSPENDED("SUSPENDED"),
}

enum class UserRole(val raw: String) {
    USER("USER"),
    MODERATOR("MODERATOR"),
    ADMIN("ADMIN"),
}

enum class PostCategory(val raw: String) {
    REQUEST("REQUEST"),
    STORY("STORY"),
    NOTICE("NOTICE"),
}

enum class ReportStatus(val raw: String) {
    OPEN("OPEN"),
    RESOLVED("RESOLVED"),
    DISMISSED("DISMISSED"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val blueTickDurationDays: Long = DEFAULT_BLUE_TICK_DAYS.toLong(),
    val blueTickValue: Long = 3L,
    val blueTickUnit: String = "months",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TelegramConfig(
    @DocumentId val id: String = "",
    val botToken: String = "",
    val chatId: String = "",
    val enabled: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoleAssignment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "MODERATOR",
    val displayName: String = "",
    val email: String = "",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlockedDevice(
    @DocumentId val id: String = "",
    val deviceHash: String = "",
    val reason: String = "",
    val userName: String = "",
    val blockedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val bloodGroup: String = "O+",
    val division: String = "Chattogram",
    val district: String = "Cox's Bazar",
    val upazila: String = "Eidgah",
    val status: String = UserStatus.PENDING.raw,
    val donationCount: Long = 0L,
    val lastDonationEpochMs: Long = 0L,
    val profilePhotoBase64: String = "",
    val coverPhotoBase64: String = "",
    val bio: String = "",
    val deviceHash: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/** Holds pre-filled registration details across the Google Sign-In step. Never stores passwords. */
data class DraftRegistration(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val division: String = "Chattogram",
    val district: String = "Cox's Bazar",
    val upazila: String = "Eidgah",
    val selfieBase64: String = "",
    val nidFrontBase64: String = "",
    val nidBackBase64: String = "",
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phone: String = "",
    val email: String = "",
    val deviceHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VerificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val bloodGroup: String = "O+",
    val division: String = "",
    val district: String = "",
    val upazila: String = "",
    val selfieBase64: String = "",
    val nidFrontBase64: String = "",
    val nidBackBase64: String = "",
    val telegramSent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBloodGroup: String = "O+",
    val authorPhotoBase64: String = "",
    val authorLastDonationEpochMs: Long = 0L,
    val content: String = "",
    val category: String = PostCategory.REQUEST.raw,
    val bloodGroupNeeded: String = "",
    val division: String = "",
    val district: String = "",
    val upazila: String = "",
    val imageBase64: String = "",
    val status: String = "ACTIVE",
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val reportCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBloodGroup: String = "",
    val authorPhotoBase64: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostReport(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postContentSnippet: String = "",
    val postAuthorName: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reason: String = "",
    val status: String = ReportStatus.OPEN.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val bodyBn: String = "",
    val bodyEn: String = "",
    val category: String = "INFO",
    val visible: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DonorFilter(
    val bloodGroup: String? = null,
    val division: String? = null,
    val district: String? = null,
    val upazila: String? = null,
    val query: String = "",
    val eligibleOnly: Boolean = false,
    val blueTickOnly: Boolean = false,
)

fun String.toUserStatus(): UserStatus =
    enumValues<UserStatus>().firstOrNull { it.raw == this } ?: UserStatus.PENDING

fun String.toUserRole(): UserRole =
    enumValues<UserRole>().firstOrNull { it.raw == this } ?: UserRole.USER

fun String.toPostCategory(): PostCategory =
    enumValues<PostCategory>().firstOrNull { it.raw == this } ?: PostCategory.REQUEST

fun String.toReportStatus(): ReportStatus =
    enumValues<ReportStatus>().firstOrNull { it.raw == this } ?: ReportStatus.OPEN

fun displayGender(gender: String, strings: AppStrings): String = when (gender.uppercase()) {
    "MALE" -> strings.genderMale
    "FEMALE" -> strings.genderFemale
    "OTHER" -> strings.genderOther
    else -> ""
}
