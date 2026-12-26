package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BangladeshLocations
import com.example.data.DeviceAndImageUtils
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.displayGender
import com.example.ui.components.Base64Image
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.DefaultCoverArt
import com.example.ui.components.DonorAvatar
import com.example.ui.components.VerifiedBlueTick
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueContainer
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isOwnProfile: Boolean,
    viewerRole: UserRole,
    privateInfo: UserPrivateInfo?,
    viewModel: MainViewModel,
    strings: AppStrings,
    language: AppLanguage,
    blueTickDays: Int,
    nowMs: Long,
    onBack: (() -> Unit)? = null,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val currentUserProfile = (myProfileState as? UiState.Success)?.data ?: profile
    val targetUid = profile.userId.ifBlank { profile.id }
    val userPosts = (postsState as? UiState.Success)?.data
        .orEmpty()
        .filter { it.authorId == targetUid }
    var commentsPost by remember { mutableStateOf<Post?>(null) }
    var reportPost by remember { mutableStateOf<Post?>(null) }

    val profilePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let {
                viewModel.updateProfilePhoto(it)
            }
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let {
                viewModel.updateCoverPhoto(it)
            }
        }
    }

    val blueTickActive = DeviceAndImageUtils.isBlueTickActive(profile.lastDonationEpochMs, blueTickDays, nowMs)
    val daysRemaining = DeviceAndImageUtils.blueTickDaysRemaining(profile.lastDonationEpochMs, blueTickDays, nowMs)
    val liveElapsed = DeviceAndImageUtils.formatLiveElapsed(profile.lastDonationEpochMs, strings, language, nowMs)

    // Strict PII rule: phone & email visible ONLY to owner or ADMIN (NEVER moderators or regular users!)
    val canSeePrivateContact = isOwnProfile || viewerRole == UserRole.ADMIN

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            // Cover + overlapping Avatar
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Base64Image(
                        base64 = profile.coverPhotoBase64,
                        contentDescription = strings.coverPhoto,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        fallbackContent = {
                            DefaultCoverArt(modifier = Modifier.fillMaxSize())
                        },
                    )
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .padding(8.dp)
                                .align(Alignment.TopStart)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f)),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                            )
                        }
                    }
                    if (isOwnProfile) {
                        Surface(
                            onClick = {
                                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .testTag("edit_cover_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.editCoverPhoto, color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Overlapping profile avatar
                Box(
                    modifier = Modifier
                        .padding(start = 18.dp, top = 128.dp)
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                        .clickable(enabled = isOwnProfile) {
                            profilePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                ) {
                    DonorAvatar(
                        photoBase64 = profile.profilePhotoBase64,
                        name = profile.fullName,
                        size = 92.dp,
                        borderColor = MaterialTheme.colorScheme.primary,
                    )
                    if (isOwnProfile) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = strings.editProfilePhoto, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, top = 184.dp),
                ) {
                    BloodGroupBadge(bloodGroup = profile.bloodGroup)
                }
            }
        }

        // Identity + location + Blue tick badge
        item {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    if (blueTickActive) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBlueTick(strings.verifiedDonor, size = 22.dp)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${BangladeshLocations.displayUpazila(profile.district, profile.upazila, language)}, " +
                            "${BangladeshLocations.displayDistrict(profile.division, profile.district, language)}, " +
                            BangladeshLocations.displayDivision(profile.division, language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (profile.bio.isNotBlank()) {
                    Text(text = profile.bio, style = MaterialTheme.typography.bodyMedium)
                }

                val genderLabel = displayGender(profile.gender, strings)
                val dobFormatted = profile.dateOfBirth.takeIf { it.isNotBlank() }?.let { iso ->
                    val parts = iso.split("-")
                    val raw = if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else iso
                    DeviceAndImageUtils.localizeDigits(raw, language)
                }.orEmpty()
                if (genderLabel.isNotBlank() || dobFormatted.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (genderLabel.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(genderLabel, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (dobFormatted.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Cake, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(dobFormatted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                if (blueTickActive) {
                    Surface(
                        color = VerifiedBlueContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = VerifiedBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${strings.blueTickActive} • ${DeviceAndImageUtils.localizeDigits(daysRemaining.toString(), language)} ${strings.blueTickExpiresIn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedBlue,
                            )
                        }
                    }
                }
            }
        }

        // Live donation stats card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.Bloodtype, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${DeviceAndImageUtils.localizeDigits(profile.donationCount.toString(), language)} ${strings.timesWord}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(strings.donationsCountLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = liveElapsed,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (profile.lastDonationEpochMs > 0L)
                                DeviceAndImageUtils.formatDate(profile.lastDonationEpochMs, language)
                            else strings.neverDonated,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Record new donation button (ADMIN ONLY)
        if (viewerRole == UserRole.ADMIN) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { viewModel.adminRecordNewDonation(targetUid, profile.donationCount) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("record_donation_button"),
                    ) {
                        Icon(Icons.Filled.Bloodtype, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.recordNewDonation, maxLines = 1)
                    }
                }
            }
        }

        // PII contact box (strictly Owner or Admin ONLY — never Moderators or peers!)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (canSeePrivateContact && privateInfo != null) {
                        if (!isOwnProfile) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.adminOnlyContact, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(privateInfo.phone, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(privateInfo.email, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.privateContactHidden,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (isOwnProfile) {
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.signOut)
                }
            }
        }

        // User's posts
        item {
            Text(
                text = strings.userPosts,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (userPosts.isEmpty()) {
            item {
                Text(
                    text = strings.noUserPosts,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            items(userPosts, key = { it.id }) { post ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    val likes by viewModel.observePostLikes(post.id)
                        .collectAsStateWithLifecycle(initialValue = emptySet())
                    val liked = likes.contains(viewModel.currentUserId)
                    PostCard(
                        post = post,
                        likedByMe = liked,
                        canDelete = isOwnProfile || viewerRole == UserRole.ADMIN || viewerRole == UserRole.MODERATOR,
                        blueTickDays = blueTickDays,
                        nowMs = nowMs,
                        strings = strings,
                        language = language,
                        onAuthorClick = {},
                        onToggleLike = { viewModel.toggleLike(post.id, liked) },
                        onCommentClick = { commentsPost = post },
                        onReportClick = { reportPost = post },
                        onDeleteClick = { viewModel.deletePost(post.id) },
                    )
                }
            }
        }
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            currentUser = currentUserProfile,
            strings = strings,
            language = language,
            onDismiss = { commentsPost = null },
        )
    }

    reportPost?.let { post ->
        ReportPostDialog(
            strings = strings,
            onDismiss = { reportPost = null },
            onSubmit = { reason ->
                viewModel.submitReport(post, currentUserProfile.fullName, reason) {
                    reportPost = null
                }
            },
        )
    }
}
