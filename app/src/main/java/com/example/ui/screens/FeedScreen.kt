package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ALL_BLOOD_GROUPS
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BangladeshLocations
import com.example.data.DeviceAndImageUtils
import com.example.data.Post
import com.example.data.PostCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.toPostCategory
import com.example.ui.components.Base64Image
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.DonorAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SelectionDropdown
import com.example.ui.components.VerifiedBlueTick
import com.example.ui.theme.CrimsonPrimary
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    role: UserRole,
    strings: AppStrings,
    language: AppLanguage,
    blueTickDays: Int,
    nowMs: Long,
    onAuthorClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val postsState by viewModel.filteredPostsState.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.postCategoryFilter.collectAsStateWithLifecycle()

    var commentsPost by remember { mutableStateOf<Post?>(null) }
    var reportPost by remember { mutableStateOf<Post?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Category filter strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { viewModel.setPostCategoryFilter(null) },
                    label = { Text(strings.allCategories) },
                )
            }
            item {
                FilterChip(
                    selected = categoryFilter == PostCategory.REQUEST,
                    onClick = { viewModel.setPostCategoryFilter(PostCategory.REQUEST) },
                    label = { Text(strings.postCategoryRequest) },
                )
            }
            item {
                FilterChip(
                    selected = categoryFilter == PostCategory.STORY,
                    onClick = { viewModel.setPostCategoryFilter(PostCategory.STORY) },
                    label = { Text(strings.postCategoryStory) },
                )
            }
        }

        when (val state = postsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyStateView(
                    icon = Icons.Filled.DynamicFeed,
                    title = "${strings.errorPrefix} ${state.message}",
                )
            }
            is UiState.Success -> {
                val posts = state.data
                if (posts.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.DynamicFeed,
                        title = strings.noPosts,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(posts, key = { it.id }) { post ->
                            val likes by viewModel.observePostLikes(post.id)
                                .collectAsStateWithLifecycle(initialValue = emptySet())
                            val likedByMe = likes.contains(currentUser.userId.ifBlank { currentUser.id })
                            PostCard(
                                post = post,
                                likedByMe = likedByMe,
                                canDelete = post.authorId == viewModel.currentUserId ||
                                    role == UserRole.ADMIN || role == UserRole.MODERATOR,
                                blueTickDays = blueTickDays,
                                nowMs = nowMs,
                                strings = strings,
                                language = language,
                                onAuthorClick = { onAuthorClick(post.authorId) },
                                onToggleLike = { viewModel.toggleLike(post.id, likedByMe) },
                                onCommentClick = { commentsPost = post },
                                onReportClick = { reportPost = post },
                                onDeleteClick = { viewModel.deletePost(post.id) },
                            )
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            currentUser = currentUser,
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
                viewModel.submitReport(post, currentUser.fullName, reason) {
                    reportPost = null
                }
            },
        )
    }
}

@Composable
fun PostCard(
    post: Post,
    likedByMe: Boolean,
    canDelete: Boolean,
    blueTickDays: Int,
    nowMs: Long,
    strings: AppStrings,
    language: AppLanguage,
    onAuthorClick: () -> Unit,
    onToggleLike: () -> Unit,
    onCommentClick: () -> Unit,
    onReportClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val heartScale by animateFloatAsState(
        targetValue = if (likedByMe) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "heart_scale",
    )
    val isVerified = DeviceAndImageUtils.isBlueTickActive(post.authorLastDonationEpochMs, blueTickDays, nowMs)
    val category = post.category.toPostCategory()
    val categoryLabel = when (category) {
        PostCategory.REQUEST -> strings.postCategoryRequest
        PostCategory.STORY -> strings.postCategoryStory
        PostCategory.NOTICE -> strings.postCategoryNotice
    }
    val categoryColor = when (category) {
        PostCategory.REQUEST -> MaterialTheme.colorScheme.primaryContainer
        PostCategory.STORY -> MaterialTheme.colorScheme.tertiaryContainer
        PostCategory.NOTICE -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick),
                ) {
                    DonorAvatar(photoBase64 = post.authorPhotoBase64, name = post.authorName, size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (isVerified) {
                                Spacer(Modifier.width(4.dp))
                                VerifiedBlueTick(strings.verifiedDonor, size = 16.dp)
                            }
                        }
                        val timeText = post.createdAt?.toDate()?.time?.let {
                            DeviceAndImageUtils.formatRelativeTimestamp(it, language, strings)
                        } ?: ""
                        Text(
                            text = "${post.authorBloodGroup} • $timeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (post.bloodGroupNeeded.isNotBlank()) {
                    BloodGroupBadge(bloodGroup = post.bloodGroupNeeded)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Category & location row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(color = categoryColor, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                if (post.upazila.isNotBlank() || post.district.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = listOfNotNull(
                                post.upazila.takeIf { it.isNotBlank() }?.let {
                                    BangladeshLocations.displayUpazila(post.district, it, language)
                                },
                                post.district.takeIf { it.isNotBlank() }?.let {
                                    BangladeshLocations.displayDistrict(post.division, it, language)
                                },
                            ).joinToString(", "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (post.imageBase64.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Base64Image(
                    base64 = post.imageBase64,
                    contentDescription = "Post image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(4.dp))

            // Actions bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("like_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = if (likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Love",
                            tint = if (likedByMe) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp).scale(heartScale),
                        )
                    }
                    Text(
                        text = DeviceAndImageUtils.localizeDigits(post.likeCount.coerceAtLeast(0).toString(), language),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.width(12.dp))
                    IconButton(
                        onClick = onCommentClick,
                        modifier = Modifier.testTag("comment_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = strings.comments,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = DeviceAndImageUtils.localizeDigits(post.commentCount.coerceAtLeast(0).toString(), language),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onReportClick) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = strings.reportPost,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (canDelete) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostDialog(
    currentUser: UserProfile,
    strings: AppStrings,
    language: AppLanguage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (
        content: String,
        category: PostCategory,
        bloodGroupNeeded: String,
        division: String,
        district: String,
        upazila: String,
        imageBase64: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PostCategory.REQUEST) }
    var bloodGroupNeeded by remember { mutableStateOf(currentUser.bloodGroup) }
    var imageBase64 by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let { imageBase64 = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createPost) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PostCategory.entries.filter { it != PostCategory.NOTICE }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    when (cat) {
                                        PostCategory.REQUEST -> strings.postCategoryRequest
                                        PostCategory.STORY -> strings.postCategoryStory
                                        PostCategory.NOTICE -> strings.postCategoryNotice
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
                if (category == PostCategory.REQUEST) {
                    SelectionDropdown(
                        label = strings.bloodGroupNeeded,
                        selectedText = bloodGroupNeeded,
                        options = ALL_BLOOD_GROUPS.map { it to it },
                        onSelect = { bloodGroupNeeded = it },
                    )
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(2000) },
                    placeholder = { Text(strings.postPlaceholder) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("post_content_input"),
                )
                OutlinedButton(
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageBase64.isNotBlank()) strings.photoSelected else strings.attachImage)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        onPublish(
                            content,
                            category,
                            if (category == PostCategory.REQUEST) bloodGroupNeeded else "",
                            currentUser.division,
                            currentUser.district,
                            currentUser.upazila,
                            imageBase64,
                        )
                    }
                },
                enabled = content.isNotBlank() && !isBusy,
                modifier = Modifier.testTag("publish_post_button"),
            ) {
                Text(strings.publishPost)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    viewModel: MainViewModel,
    currentUser: UserProfile,
    strings: AppStrings,
    language: AppLanguage,
    onDismiss: () -> Unit,
) {
    val comments by viewModel.observeComments(post.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(strings.comments, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            if (comments.isEmpty()) {
                Text(
                    text = strings.noComments,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                ) {
                    items(comments, key = { it.id }) { c ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DonorAvatar(photoBase64 = c.authorPhotoBase64, name = c.authorName, size = 34.dp)
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${c.authorName} ${if (c.authorBloodGroup.isNotBlank()) "• ${c.authorBloodGroup}" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(text = c.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it.take(1000) },
                    placeholder = { Text(strings.commentPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val txt = commentText.trim()
                        if (txt.isNotEmpty()) {
                            viewModel.addComment(post.id, currentUser, txt) {
                                commentText = ""
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.send,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun ReportPostDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.reportPost) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(500) },
                label = { Text(strings.reportReason) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
        confirmButton = {
            Button(
                onClick = { if (reason.trim().length >= 2) onSubmit(reason.trim()) },
                enabled = reason.trim().length >= 2,
            ) {
                Text(strings.submitReport)
            }
        },
    )
}
