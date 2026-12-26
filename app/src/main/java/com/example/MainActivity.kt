package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.AppLanguage
import com.example.data.BloodBankRepository
import com.example.data.DeviceAndImageUtils
import com.example.data.DraftRegistration
import com.example.data.LanguageStore
import com.example.data.TelegramBotService
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.stringsFor
import com.example.ui.components.DeveloperInfoDialog
import com.example.ui.components.EidgahTopBar
import com.example.ui.screens.AdminAndModPanelScreen
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.CreatePostDialog
import com.example.ui.screens.DeviceBlockedScreen
import com.example.ui.screens.DonorRegistrationScreen
import com.example.ui.screens.DonorSearchScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RejectedScreen
import com.example.ui.theme.EidgahBloodBankTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SessionGate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EidgahBloodBankTheme {
                EidgahBloodBankRoot()
            }
        }
    }
}

@Composable
private fun EidgahBloodBankRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languageStore = remember { LanguageStore(context) }
    val language by languageStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BN)
    val strings = remember(language) { stringsFor(language) }
    val onToggleLanguage: (AppLanguage) -> Unit = { lang ->
        scope.launch { languageStore.setLanguage(lang) }
    }

    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var draftRegistration by remember { mutableStateOf<DraftRegistration?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthLandingScreen(
            strings = strings,
            language = language,
            onToggleLanguage = onToggleLanguage,
            onDraftPrepared = { draft -> draftRegistration = draft },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = user.uid
        val deviceHash = remember { DeviceAndImageUtils.computeDeviceHash(context) }
        key(uid) {
            val vm: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        MainViewModel(
                            repository = BloodBankRepository(db),
                            telegramService = TelegramBotService(),
                            currentUserId = uid,
                            currentUserEmail = user.email.orEmpty(),
                            currentUserDisplayName = user.displayName.orEmpty(),
                            deviceHash = deviceHash,
                            emailVerified = user.isEmailVerified,
                        )
                    }
                },
            )
            AuthenticatedAppShell(
                viewModel = vm,
                strings = strings,
                language = language,
                draftRegistration = draftRegistration,
                onClearDraft = { draftRegistration = null },
                onToggleLanguage = onToggleLanguage,
                onSignOut = {
                    draftRegistration = null
                    performSignOut(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
private fun AuthenticatedAppShell(
    viewModel: MainViewModel,
    strings: com.example.data.AppStrings,
    language: AppLanguage,
    draftRegistration: DraftRegistration?,
    onClearDraft: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) {
    val gate by viewModel.sessionGate.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val role by viewModel.userRole.collectAsStateWithLifecycle()
    val blueTickDays by viewModel.blueTickDurationDays.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val myPrivateInfo by viewModel.myPrivateInfo.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val g = gate) {
        is SessionGate.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is SessionGate.DeviceBlocked -> {
            DeviceBlockedScreen(
                strings = strings,
                language = language,
                deviceHash = viewModel.deviceHash,
                onToggleLanguage = onToggleLanguage,
                onSignOut = onSignOut,
            )
        }
        is SessionGate.NeedsRegistration -> {
            DonorRegistrationScreen(
                strings = strings,
                language = language,
                initialName = viewModel.currentUserDisplayName,
                initialEmail = viewModel.currentUserEmail,
                draft = draftRegistration,
                isBusy = isBusy,
                onToggleLanguage = onToggleLanguage,
                onSignOut = onSignOut,
                onSubmit = { name, phone, email, bg, div, dist, upz, bio, count, lastMs, avatar, selfie, nidF, nidB, dob, gender ->
                    viewModel.submitRegistration(
                        fullName = name,
                        phone = phone,
                        email = email,
                        bloodGroup = bg,
                        division = div,
                        district = dist,
                        upazila = upz,
                        bio = bio,
                        donationCount = count,
                        lastDonationEpochMs = lastMs,
                        profilePhotoBase64 = avatar,
                        selfieBase64 = selfie,
                        nidFrontBase64 = nidF,
                        nidBackBase64 = nidB,
                        dateOfBirth = dob,
                        gender = gender,
                        onDone = onClearDraft,
                    )
                },
            )
        }
        is SessionGate.Pending -> {
            PendingApprovalScreen(
                strings = strings,
                language = language,
                profile = g.profile,
                onToggleLanguage = onToggleLanguage,
                onSignOut = onSignOut,
            )
        }
        is SessionGate.Rejected -> {
            RejectedScreen(
                strings = strings,
                language = language,
                profile = g.profile,
                onToggleLanguage = onToggleLanguage,
                onSignOut = onSignOut,
            )
        }
        is SessionGate.Approved -> {
            val currentUserProfile = g.profile
            val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
            val showStaffTab = role == UserRole.ADMIN || role == UserRole.MODERATOR

            val navTabs = buildList {
                add(NavTab(strings.feedTab, Icons.Filled.DynamicFeed, Icons.Outlined.DynamicFeed))
                add(NavTab(strings.searchTab, Icons.Filled.Search, Icons.Outlined.Search))
                add(NavTab(strings.profileTab, Icons.Filled.Person, Icons.Outlined.Person))
                if (showStaffTab) {
                    add(
                        NavTab(
                            if (role == UserRole.ADMIN) strings.adminTab else strings.modTab,
                            Icons.Filled.AdminPanelSettings,
                            Icons.Outlined.AdminPanelSettings,
                        )
                    )
                }
            }

            var selectedTab by remember { mutableIntStateOf(0) }
            var showNotifications by remember { mutableStateOf(false) }
            var showDeveloper by remember { mutableStateOf(false) }
            var showCreatePost by remember { mutableStateOf(false) }
            var viewingUserId by remember { mutableStateOf<String?>(null) }

            val allDonorsState by viewModel.approvedDonorsState.collectAsStateWithLifecycle()
            val adminUsers by viewModel.adminAllUsers.collectAsStateWithLifecycle()
            val adminPiiMap by viewModel.adminPrivateInfoMap.collectAsStateWithLifecycle()

            val peerProfile: UserProfile? = viewingUserId?.let { targetId ->
                (allDonorsState as? UiState.Success)?.data?.firstOrNull {
                    it.userId == targetId || it.id == targetId
                } ?: adminUsers.firstOrNull {
                    it.userId == targetId || it.id == targetId
                }
            }

            if (selectedTab >= navTabs.size) selectedTab = 0

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (!showNotifications && viewingUserId == null && selectedTab == 0) {
                            FloatingActionButton(
                                onClick = { showCreatePost = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("create_post_fab"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = strings.createPost)
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                navTabs.forEachIndexed { idx, tab ->
                                    NavigationBarItem(
                                        selected = selectedTab == idx && !showNotifications && viewingUserId == null,
                                        onClick = {
                                            selectedTab = idx
                                            showNotifications = false
                                            viewingUserId = null
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail) {
                            NavigationRail {
                                navTabs.forEachIndexed { idx, tab ->
                                    NavigationRailItem(
                                        selected = selectedTab == idx && !showNotifications && viewingUserId == null,
                                        onClick = {
                                            selectedTab = idx
                                            showNotifications = false
                                            viewingUserId = null
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            EidgahTopBar(
                                strings = strings,
                                language = language,
                                notificationCount = notifications.size,
                                role = role,
                                onNotificationClick = {
                                    showNotifications = true
                                    viewingUserId = null
                                },
                                onToggleLanguage = onToggleLanguage,
                                onDeveloperClick = { showDeveloper = true },
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                when {
                                    showNotifications -> {
                                        NotificationsScreen(
                                            notifications = notifications,
                                            role = role,
                                            strings = strings,
                                            language = language,
                                            onDelete = { viewModel.deleteNotification(it) },
                                            onBack = { showNotifications = false },
                                        )
                                    }
                                    peerProfile != null -> {
                                        val peerUid = peerProfile.userId.ifBlank { peerProfile.id }
                                        val isSelf = peerUid == viewModel.currentUserId
                                        val pii = if (isSelf) myPrivateInfo
                                        else if (role == UserRole.ADMIN) adminPiiMap[peerUid]
                                        else null
                                        ProfileScreen(
                                            profile = peerProfile,
                                            isOwnProfile = isSelf,
                                            viewerRole = role,
                                            privateInfo = pii,
                                            viewModel = viewModel,
                                            strings = strings,
                                            language = language,
                                            blueTickDays = blueTickDays,
                                            nowMs = nowMs,
                                            onBack = { viewingUserId = null },
                                            onSignOut = onSignOut,
                                        )
                                    }
                                    selectedTab == 0 -> {
                                        FeedScreen(
                                            viewModel = viewModel,
                                            currentUser = currentUserProfile,
                                            role = role,
                                            strings = strings,
                                            language = language,
                                            blueTickDays = blueTickDays,
                                            nowMs = nowMs,
                                            onAuthorClick = { authorId -> viewingUserId = authorId },
                                        )
                                    }
                                    selectedTab == 1 -> {
                                        DonorSearchScreen(
                                            viewModel = viewModel,
                                            strings = strings,
                                            language = language,
                                            blueTickDays = blueTickDays,
                                            nowMs = nowMs,
                                            onDonorClick = { donorId -> viewingUserId = donorId },
                                        )
                                    }
                                    selectedTab == 2 -> {
                                        ProfileScreen(
                                            profile = currentUserProfile,
                                            isOwnProfile = true,
                                            viewerRole = role,
                                            privateInfo = myPrivateInfo,
                                            viewModel = viewModel,
                                            strings = strings,
                                            language = language,
                                            blueTickDays = blueTickDays,
                                            nowMs = nowMs,
                                            onSignOut = onSignOut,
                                        )
                                    }
                                    selectedTab == 3 && showStaffTab -> {
                                        AdminAndModPanelScreen(
                                            viewModel = viewModel,
                                            role = role,
                                            strings = strings,
                                            language = language,
                                            blueTickDays = blueTickDays,
                                            nowMs = nowMs,
                                            onUserClick = { userId -> viewingUserId = userId },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showDeveloper) {
                DeveloperInfoDialog(strings = strings, onDismiss = { showDeveloper = false })
            }

            if (showCreatePost) {
                CreatePostDialog(
                    currentUser = currentUserProfile,
                    strings = strings,
                    language = language,
                    isBusy = isBusy,
                    onDismiss = { showCreatePost = false },
                    onPublish = { content, category, bgNeeded, div, dist, upz, img ->
                        viewModel.createPost(currentUserProfile, content, category, bgNeeded, div, dist, upz, img) {
                            showCreatePost = false
                        }
                    },
                )
            }
        }
    }
}
