package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Transgender
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.sendPasswordReset
import com.example.data.ALL_BLOOD_GROUPS
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BangladeshLocations
import com.example.data.DeviceAndImageUtils
import com.example.data.DraftRegistration
import com.example.data.UserProfile
import com.example.ui.components.Base64Image
import com.example.ui.components.DeveloperInfoDialog
import com.example.ui.components.EidgahTopBar
import com.example.ui.components.SelectionDropdown
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EligibleGreen
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private enum class AuthTab { LOGIN, REGISTER }

@Composable
fun AuthLandingScreen(
    strings: AppStrings,
    language: AppLanguage,
    onToggleLanguage: (AppLanguage) -> Unit,
    onDraftPrepared: (DraftRegistration) -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var showDeveloper by remember { mutableStateOf(false) }
    var registrationReadyForVerify by remember { mutableStateOf(false) }

    val startGoogleAuth: (String?) -> Unit = { notice ->
        errorMsg = null
        infoMsg = notice
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                infoMsg = null
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                infoMsg = null
                errorMsg = msg
            },
            onAuthCancelled = {
                isLoading = false
                infoMsg = null
            },
        )
    }

    val isDark = isSystemInDarkTheme()
    val bgGraffitiPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_login_graffiti_bg_1798227473080)
    } else null
    val muralPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_blood_graffiti_art_1798227473783)
    } else null

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle blood-donation graffiti wall artwork behind the entire login screen
            AsyncImage(
                model = R.drawable.img_login_graffiti_bg_1798227473080,
                contentDescription = null,
                placeholder = bgGraffitiPreview,
                error = bgGraffitiPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isDark) 0.55f else 0.14f),
            )
            // Soft readability scrim keeping center crisp while graffiti edges stay vivid
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.Black.copy(alpha = 0.52f),
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Black.copy(alpha = 0.45f),
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.75f),
                                )
                            }
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EidgahTopBar(
                    strings = strings,
                    language = language,
                    notificationCount = 0,
                    showNotifications = false,
                    onToggleLanguage = onToggleLanguage,
                    onDeveloperClick = { showDeveloper = true },
                )

                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AuthBrandHeader(strings = strings)

                    AuthModeSegmentedSwitch(
                        activeTab = activeTab,
                        loginLabel = strings.login,
                        registerLabel = strings.registerTabLabel,
                        onSelect = { tab ->
                            activeTab = tab
                            errorMsg = null
                            infoMsg = null
                            registrationReadyForVerify = false
                        },
                    )

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.90f else 0.95f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                CrimsonPrimary.copy(alpha = if (isDark) 0.32f else 0.20f),
                                RoundedCornerShape(24.dp),
                            ),
                    ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_mode_switch",
                    ) { tab ->
                        when (tab) {
                            AuthTab.LOGIN -> LoginFormCard(
                                strings = strings,
                                isLoading = isLoading,
                                onValidatedLogin = {
                                    // Never trigger Google account picker from Email/Password login.
                                    infoMsg = null
                                    errorMsg = null
                                },
                            )

                            AuthTab.REGISTER -> RegisterFormCard(
                                strings = strings,
                                language = language,
                                isLoading = isLoading,
                                onValidatedRegister = { draft ->
                                    // Draft holds only non-secret profile fields (never password).
                                    // Never auto-open the Google account picker on button tap.
                                    onDraftPrepared(draft)
                                    errorMsg = null
                                    infoMsg = strings.registerAuthStepNotice
                                    registrationReadyForVerify = true
                                },
                                onSwitchToLogin = {
                                    activeTab = AuthTab.LOGIN
                                    errorMsg = null
                                    infoMsg = null
                                    registrationReadyForVerify = false
                                },
                            )
                        }
                    }
                }

                if (infoMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = infoMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            if (registrationReadyForVerify && activeTab == AuthTab.REGISTER) {
                                Button(
                                    onClick = {
                                        startGoogleAuth(strings.loginAuthStepNotice)
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("register_verify_google_button"),
                                ) {
                                    Text(strings.continueWithGoogle)
                                }
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                    // Featured blood donation graffiti mural card
                    if (activeTab == AuthTab.LOGIN) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(22.dp))
                                .border(
                                    1.dp,
                                    CrimsonPrimary.copy(alpha = 0.40f),
                                    RoundedCornerShape(22.dp),
                                )
                                .testTag("login_graffiti_mural"),
                        ) {
                            AsyncImage(
                                model = R.drawable.img_blood_graffiti_art_1798227473783,
                                contentDescription = strings.tagline,
                                placeholder = muralPreview,
                                error = muralPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.72f),
                                            )
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = strings.tagline,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showDeveloper) {
        DeveloperInfoDialog(strings = strings, onDismiss = { showDeveloper = false })
    }
}

@Composable
private fun AuthBrandHeader(strings: AppStrings) {
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_blood_bank_logo_1798220035735)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(CrimsonDark, CrimsonPrimary, Color(0xFFD32F2F))
                )
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(58.dp),
            ) {
                AsyncImage(
                    model = R.drawable.ic_blood_bank_logo_1798220035735,
                    contentDescription = strings.appName,
                    placeholder = logoPreview,
                    error = logoPreview,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.authSecurityBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthModeSegmentedSwitch(
    activeTab: AuthTab,
    loginLabel: String,
    registerLabel: String,
    onSelect: (AuthTab) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AuthSegmentItem(
                label = loginLabel,
                icon = Icons.AutoMirrored.Filled.Login,
                selected = activeTab == AuthTab.LOGIN,
                testTag = "tab_login_button",
                onClick = { onSelect(AuthTab.LOGIN) },
                modifier = Modifier.weight(1f),
            )
            AuthSegmentItem(
                label = registerLabel,
                icon = Icons.Filled.PersonAdd,
                selected = activeTab == AuthTab.REGISTER,
                testTag = "tab_register_button",
                onClick = { onSelect(AuthTab.REGISTER) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AuthSegmentItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "segment_bg",
    )
    val content by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "segment_fg",
    )

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LoginFormCard(
    strings: AppStrings,
    isLoading: Boolean,
    onValidatedLogin: () -> Unit,
) {
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showForgotPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = strings.welcomeBackTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.welcomeBackSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(2.dp))

        OutlinedTextField(
            value = emailOrPhone,
            onValueChange = {
                emailOrPhone = it
                localError = null
            },
            label = { Text(strings.emailOrPhone) },
            leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_identifier_input"),
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                localError = null
            },
            label = { Text(strings.password) },
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_password_input"),
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = { showForgotPassword = true },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .heightIn(min = 48.dp)
                    .testTag("forgot_password_button"),
            ) {
                Text(
                    text = strings.forgotPassword,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (localError != null) {
            Text(
                text = localError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                when {
                    emailOrPhone.trim().length < 4 -> localError = strings.emailOrPhoneRequiredError
                    password.length < 6 -> localError = strings.passwordMinError
                    else -> {
                        onValidatedLogin()
                        localError = strings.passwordAuthNotEnabledError
                    }
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("login_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.loginButtonLabel, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showForgotPassword) {
        ForgotPasswordDialog(
            strings = strings,
            initialEmail = if (emailOrPhone.contains("@")) emailOrPhone.trim() else "",
            onDismiss = { showForgotPassword = false },
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    strings: AppStrings,
    initialEmail: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf(initialEmail) }
    var sending by remember { mutableStateOf(false) }
    var sentSuccess by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(strings.forgotPasswordTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.forgotPasswordSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                        sentSuccess = false
                    },
                    label = { Text(strings.email) },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    singleLine = true,
                    enabled = !sending,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_password_email_input"),
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (sentSuccess) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EligibleGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.resetLinkSentMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = email.trim()
                    if (!trimmed.contains("@") || !trimmed.contains(".")) {
                        errorMessage = strings.emailInvalidError
                        return@Button
                    }
                    sending = true
                    errorMessage = null
                    sendPasswordReset(
                        email = trimmed,
                        scope = scope,
                        onSuccess = {
                            sending = false
                            sentSuccess = true
                        },
                        onError = { msg ->
                            sending = false
                            errorMessage = msg
                        },
                    )
                },
                enabled = !sending,
                modifier = Modifier.testTag("send_reset_link_button"),
            ) {
                if (sending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(strings.sendResetLink)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !sending,
                modifier = Modifier.testTag("forgot_password_cancel_button"),
            ) {
                Text(if (sentSuccess) strings.close else strings.cancel)
            }
        },
    )
}

@Composable
private fun RegisterFormCard(
    strings: AppStrings,
    language: AppLanguage,
    isLoading: Boolean,
    onValidatedRegister: (DraftRegistration) -> Unit,
    onSwitchToLogin: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var division by remember { mutableStateOf("Chattogram") }
    var district by remember { mutableStateOf("Cox's Bazar") }
    var upazila by remember { mutableStateOf("Eidgah") }
    var selfieB64 by remember { mutableStateOf("") }
    var nidFrontB64 by remember { mutableStateOf("") }
    var nidBackB64 by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var detectingLocation by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var autoLocationPrompted by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val nidFrontPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let {
                nidFrontB64 = it
                localError = null
            }
        }
    }
    val nidBackPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let {
                nidBackB64 = it
                localError = null
            }
        }
    }
    val selfieCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) scope.launch {
            selfieB64 = DeviceAndImageUtils.compressBitmapToBase64(bitmap)
            localError = null
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) selfieCameraLauncher.launch(null)
        else localError = strings.cameraPermissionDenied
    }

    val runAutoLocation = {
        detectingLocation = true
        locationMessage = null
        scope.launch {
            DeviceAndImageUtils.detectBangladeshLocation(context)
                .onSuccess { (div, dist, upz) ->
                    division = div
                    district = dist
                    upazila = upz
                    locationMessage = strings.locationAutoFilled
                }
                .onFailure {
                    locationMessage = strings.locationPermissionDenied
                }
            detectingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) runAutoLocation()
        else locationMessage = strings.locationPermissionDenied
    }

    LaunchedEffect(Unit) {
        if (!autoLocationPrompted) {
            autoLocationPrompted = true
            val hasLoc = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasLoc) runAutoLocation()
            else locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            shape = RoundedCornerShape(999.dp),
        ) {
            Text(
                text = strings.stepOneOfTwo,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = strings.registerHeaderTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.registerHeaderSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = {
                fullName = it
                localError = null
            },
            label = { Text(strings.fullName) },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_name_input"),
        )

        OutlinedTextField(
            value = phone,
            onValueChange = {
                phone = it
                localError = null
            },
            label = { Text(strings.phone) },
            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_phone_input"),
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                localError = null
            },
            label = { Text(strings.email) },
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_email_input"),
        )

        DateOfBirthField(
            label = strings.dateOfBirth,
            placeholder = strings.dateOfBirthPlaceholder,
            valueIso = dateOfBirth,
            language = language,
            onPicked = { iso ->
                dateOfBirth = iso
                localError = null
            },
            testTag = "register_dob_field",
        )

        GenderSelectorRow(
            strings = strings,
            selectedGender = gender,
            onSelect = { selected ->
                gender = selected
                localError = null
            },
        )

        // Auto-detected Division, District, Upazila
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.autoLocationHeader,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    val hasLoc = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasLoc) runAutoLocation()
                    else locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        )
                    )
                },
                enabled = !detectingLocation,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("register_detect_location_button"),
            ) {
                if (detectingLocation) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.detectingLocation)
                } else {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.detectLocation)
                }
            }
            if (locationMessage != null) {
                Text(
                    text = locationMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            val districts = BangladeshLocations.districtsFor(division)
            val upazilas = BangladeshLocations.upazilasFor(division, district)

            SelectionDropdown(
                label = strings.division,
                selectedText = BangladeshLocations.displayDivision(division, language),
                options = BangladeshLocations.divisions.map {
                    it.en to if (language == AppLanguage.BN) it.bn else it.en
                },
                onSelect = { newDiv ->
                    division = newDiv
                    val firstDist = BangladeshLocations.districtsFor(newDiv).firstOrNull()
                    district = firstDist?.en.orEmpty()
                    upazila = firstDist?.upazilas?.firstOrNull()?.en.orEmpty()
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectionDropdown(
                    label = strings.district,
                    selectedText = BangladeshLocations.displayDistrict(division, district, language),
                    options = districts.map {
                        it.en to if (language == AppLanguage.BN) it.bn else it.en
                    },
                    onSelect = { newDist ->
                        district = newDist
                        upazila = BangladeshLocations.upazilasFor(division, newDist).firstOrNull()?.en.orEmpty()
                    },
                    modifier = Modifier.weight(1f),
                )
                SelectionDropdown(
                    label = strings.upazila,
                    selectedText = BangladeshLocations.displayUpazila(district, upazila, language),
                    options = upazilas.map {
                        it.en to if (language == AppLanguage.BN) it.bn else it.en
                    },
                    onSelect = { upazila = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Verification photos for Admin approval & Telegram bot forwarding
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PhotoCaptureRow(
                title = strings.liveSelfie,
                base64 = selfieB64,
                buttonLabel = strings.takePhoto,
                icon = Icons.Filled.CameraAlt,
                selectedLabel = strings.photoSelected,
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) selfieCameraLauncher.launch(null)
                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
            )
            PhotoCaptureRow(
                title = strings.nidFront,
                base64 = nidFrontB64,
                buttonLabel = strings.choosePhoto,
                icon = Icons.Filled.PhotoLibrary,
                selectedLabel = strings.photoSelected,
                onClick = {
                    nidFrontPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
            PhotoCaptureRow(
                title = strings.nidBack,
                base64 = nidBackB64,
                buttonLabel = strings.choosePhoto,
                icon = Icons.Filled.PhotoLibrary,
                selectedLabel = strings.photoSelected,
                onClick = {
                    nidBackPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
        }

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                localError = null
            },
            label = { Text(strings.password) },
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_password_input"),
        )

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                localError = null
            },
            label = { Text(strings.confirmPassword) },
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { confirmVisible = !confirmVisible }) {
                    Icon(
                        imageVector = if (confirmVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (confirmVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                    )
                }
            },
            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
            supportingText = if (confirmPassword.isNotEmpty() && confirmPassword != password) {
                { Text(strings.passwordMismatchError) }
            } else null,
            visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_confirm_password_input"),
        )

        if (localError != null) {
            Text(
                text = localError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                val trimmedName = fullName.trim()
                val trimmedPhone = phone.trim()
                val trimmedEmail = email.trim()
                when {
                    trimmedName.length < 2 -> localError = strings.nameInvalidError
                    trimmedPhone.count(Char::isDigit) < 7 -> localError = strings.phoneInvalidError
                    !trimmedEmail.contains("@") || !trimmedEmail.contains(".") -> localError = strings.emailInvalidError
                    dateOfBirth.isBlank() -> localError = strings.dobRequiredError
                    gender.isBlank() -> localError = strings.genderRequiredError
                    selfieB64.isBlank() -> localError = strings.selfieRequiredError
                    nidFrontB64.isBlank() -> localError = strings.nidFrontRequiredError
                    nidBackB64.isBlank() -> localError = strings.nidBackRequiredError
                    password.length < 6 -> localError = strings.passwordMinError
                    confirmPassword != password -> localError = strings.passwordMismatchError
                    else -> {
                        localError = null
                        onValidatedRegister(
                            DraftRegistration(
                                fullName = trimmedName,
                                phone = trimmedPhone,
                                email = trimmedEmail,
                                dateOfBirth = dateOfBirth,
                                gender = gender,
                                division = division,
                                district = district,
                                upazila = upazila,
                                selfieBase64 = selfieB64,
                                nidFrontBase64 = nidFrontB64,
                                nidBackBase64 = nidBackB64,
                            )
                        )
                    }
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("signup_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(strings.createAccountButton, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }

        TextButton(
            onClick = onSwitchToLogin,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp)
                .testTag("switch_to_login_button"),
        ) {
            Text(strings.alreadyHaveAccount, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun DateOfBirthField(
    label: String,
    placeholder: String,
    valueIso: String,
    language: AppLanguage,
    onPicked: (String) -> Unit,
    testTag: String,
) {
    val context = LocalContext.current
    val displayText = remember(valueIso, language) {
        if (valueIso.isBlank()) ""
        else {
            val parts = valueIso.split("-")
            if (parts.size == 3) {
                val formatted = "${parts[2]}/${parts[1]}/${parts[0]}"
                DeviceAndImageUtils.localizeDigits(formatted, language)
            } else {
                DeviceAndImageUtils.localizeDigits(valueIso, language)
            }
        }
    }

    val openPicker = {
        val cal = Calendar.getInstance()
        val existingParts = valueIso.split("-")
        if (existingParts.size == 3) {
            val y = existingParts[0].toIntOrNull()
            val m = existingParts[1].toIntOrNull()
            val d = existingParts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
            }
        } else {
            cal.add(Calendar.YEAR, -22)
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                onPicked(iso)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    Surface(
        onClick = openPicker,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Cake,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = displayText.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (displayText.isNotBlank()) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
internal fun GenderSelectorRow(
    strings: AppStrings,
    selectedGender: String,
    onSelect: (String) -> Unit,
) {
    val options = listOf(
        Triple("MALE", strings.genderMale, Icons.Filled.Male),
        Triple("FEMALE", strings.genderFemale, Icons.Filled.Female),
        Triple("OTHER", strings.genderOther, Icons.Filled.Transgender),
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = strings.gender,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (key, label, icon) ->
                val isSelected = selectedGender.equals(key, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(key) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gender_chip_${key.lowercase()}"),
                )
            }
        }
    }
}

@Composable
fun DonorRegistrationScreen(
    strings: AppStrings,
    language: AppLanguage,
    initialName: String,
    initialEmail: String,
    draft: DraftRegistration? = null,
    isBusy: Boolean,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
    onSubmit: (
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
        dateOfBirth: String,
        gender: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(draft?.fullName?.ifBlank { initialName } ?: initialName) }
    var phone by remember { mutableStateOf(draft?.phone.orEmpty()) }
    var email by remember { mutableStateOf(draft?.email?.ifBlank { initialEmail } ?: initialEmail) }
    var dateOfBirth by remember { mutableStateOf(draft?.dateOfBirth.orEmpty()) }
    var gender by remember { mutableStateOf(draft?.gender.orEmpty()) }
    var bloodGroup by remember { mutableStateOf("O+") }
    var division by remember { mutableStateOf(draft?.division?.ifBlank { "Chattogram" } ?: "Chattogram") }
    var district by remember { mutableStateOf(draft?.district?.ifBlank { "Cox's Bazar" } ?: "Cox's Bazar") }
    var upazila by remember { mutableStateOf(draft?.upazila?.ifBlank { "Eidgah" } ?: "Eidgah") }
    var bio by remember { mutableStateOf("") }
    var donationCountText by remember { mutableStateOf("0") }
    var lastDonationEpochMs by remember { mutableLongStateOf(0L) }

    var profilePhotoB64 by remember { mutableStateOf("") }
    var selfieB64 by remember { mutableStateOf(draft?.selfieBase64.orEmpty()) }
    var nidFrontB64 by remember { mutableStateOf(draft?.nidFrontBase64.orEmpty()) }
    var nidBackB64 by remember { mutableStateOf(draft?.nidBackBase64.orEmpty()) }

    var detectingLocation by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeveloper by remember { mutableStateOf(false) }

    // Photo pickers (zero storage permission via Android Photo Picker!)
    val profilePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let { profilePhotoB64 = it }
        }
    }
    val nidFrontPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let { nidFrontB64 = it }
        }
    }
    val nidBackPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            DeviceAndImageUtils.compressUriToBase64(context, uri)?.let { nidBackB64 = it }
        }
    }
    val selfieCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) scope.launch {
            selfieB64 = DeviceAndImageUtils.compressBitmapToBase64(bitmap)
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) selfieCameraLauncher.launch(null)
        else validationError = strings.cameraPermissionDenied
    }

    val runAutoLocation = {
        detectingLocation = true
        locationMessage = null
        scope.launch {
            DeviceAndImageUtils.detectBangladeshLocation(context)
                .onSuccess { (div, dist, upz) ->
                    division = div
                    district = dist
                    upazila = upz
                    locationMessage = strings.locationAutoFilled
                }
                .onFailure {
                    locationMessage = strings.locationPermissionDenied
                }
            detectingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) runAutoLocation()
        else locationMessage = strings.locationPermissionDenied
    }

    var autoLocationAsked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (draft == null && !autoLocationAsked) {
            autoLocationAsked = true
            val hasLoc = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasLoc) runAutoLocation()
            else locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EidgahTopBar(
                strings = strings,
                language = language,
                notificationCount = 0,
                showNotifications = false,
                onToggleLanguage = onToggleLanguage,
                onDeveloperClick = { showDeveloper = true },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = strings.stepTwoOfTwo,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Text(
                    text = strings.registrationTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = strings.registrationSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(strings.fullName) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reg_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reg_phone_input"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.email) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reg_email_input"),
                )

                DateOfBirthField(
                    label = strings.dateOfBirth,
                    placeholder = strings.dateOfBirthPlaceholder,
                    valueIso = dateOfBirth,
                    language = language,
                    onPicked = { dateOfBirth = it },
                    testTag = "reg_dob_field",
                )

                GenderSelectorRow(
                    strings = strings,
                    selectedGender = gender,
                    onSelect = { gender = it },
                )

                SelectionDropdown(
                    label = strings.bloodGroup,
                    selectedText = bloodGroup,
                    options = ALL_BLOOD_GROUPS.map { it to it },
                    onSelect = { bloodGroup = it },
                )

                // Auto location button
                OutlinedButton(
                    onClick = {
                        val hasLoc = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasLoc) runAutoLocation()
                        else locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION,
                            )
                        )
                    },
                    enabled = !detectingLocation,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("detect_location_button"),
                ) {
                    if (detectingLocation) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.detectingLocation)
                    } else {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.detectLocation)
                    }
                }
                if (locationMessage != null) {
                    Text(
                        text = locationMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // Cascading Division -> District -> Upazila
                val districts = BangladeshLocations.districtsFor(division)
                val upazilas = BangladeshLocations.upazilasFor(division, district)

                SelectionDropdown(
                    label = strings.division,
                    selectedText = BangladeshLocations.displayDivision(division, language),
                    options = BangladeshLocations.divisions.map {
                        it.en to if (language == AppLanguage.BN) it.bn else it.en
                    },
                    onSelect = { newDiv ->
                        division = newDiv
                        val firstDist = BangladeshLocations.districtsFor(newDiv).firstOrNull()
                        district = firstDist?.en.orEmpty()
                        upazila = firstDist?.upazilas?.firstOrNull()?.en.orEmpty()
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectionDropdown(
                        label = strings.district,
                        selectedText = BangladeshLocations.displayDistrict(division, district, language),
                        options = districts.map {
                            it.en to if (language == AppLanguage.BN) it.bn else it.en
                        },
                        onSelect = { newDist ->
                            district = newDist
                            upazila = BangladeshLocations.upazilasFor(division, newDist).firstOrNull()?.en.orEmpty()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SelectionDropdown(
                        label = strings.upazila,
                        selectedText = BangladeshLocations.displayUpazila(district, upazila, language),
                        options = upazilas.map {
                            it.en to if (language == AppLanguage.BN) it.bn else it.en
                        },
                        onSelect = { upazila = it },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Donation history
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = donationCountText,
                        onValueChange = { if (it.all(Char::isDigit)) donationCountText = it.take(3) },
                        label = { Text(strings.totalDonations) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    cal.set(y, m, d, 12, 0, 0)
                                    lastDonationEpochMs = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH),
                            ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (lastDonationEpochMs > 0L) DeviceAndImageUtils.formatDate(lastDonationEpochMs, language)
                            else strings.pickDate,
                            maxLines = 1,
                        )
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(300) },
                    label = { Text(strings.bio) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // 4 Photo upload cards
                PhotoCaptureRow(
                    title = strings.profilePhoto,
                    base64 = profilePhotoB64,
                    buttonLabel = strings.choosePhoto,
                    icon = Icons.Filled.PhotoLibrary,
                    selectedLabel = strings.photoSelected,
                    onClick = { profilePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                )
                PhotoCaptureRow(
                    title = strings.liveSelfie,
                    base64 = selfieB64,
                    buttonLabel = strings.takePhoto,
                    icon = Icons.Filled.CameraAlt,
                    selectedLabel = strings.photoSelected,
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) selfieCameraLauncher.launch(null)
                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                )
                PhotoCaptureRow(
                    title = strings.nidFront,
                    base64 = nidFrontB64,
                    buttonLabel = strings.choosePhoto,
                    icon = Icons.Filled.PhotoLibrary,
                    selectedLabel = strings.photoSelected,
                    onClick = { nidFrontPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                )
                PhotoCaptureRow(
                    title = strings.nidBack,
                    base64 = nidBackB64,
                    buttonLabel = strings.choosePhoto,
                    icon = Icons.Filled.PhotoLibrary,
                    selectedLabel = strings.photoSelected,
                    onClick = { nidBackPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Button(
                    onClick = {
                        when {
                            fullName.trim().length < 2 -> validationError = strings.nameInvalidError
                            phone.trim().length < 5 -> validationError = strings.phoneInvalidError
                            email.trim().length < 3 -> validationError = strings.emailInvalidError
                            selfieB64.isBlank() -> validationError = strings.selfieRequiredError
                            nidFrontB64.isBlank() -> validationError = strings.nidFrontRequiredError
                            nidBackB64.isBlank() -> validationError = strings.nidBackRequiredError
                            else -> {
                                validationError = null
                                onSubmit(
                                    fullName.trim(),
                                    phone.trim(),
                                    email.trim(),
                                    bloodGroup,
                                    division,
                                    district,
                                    upazila,
                                    bio.trim(),
                                    donationCountText.toLongOrNull() ?: 0L,
                                    lastDonationEpochMs,
                                    profilePhotoB64,
                                    selfieB64,
                                    nidFrontB64,
                                    nidBackB64,
                                    dateOfBirth,
                                    gender,
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_registration_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(strings.submitRegistration, style = MaterialTheme.typography.titleMedium)
                    }
                }

                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.signOut)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeveloper) {
        DeveloperInfoDialog(strings = strings, onDismiss = { showDeveloper = false })
    }
}

@Composable
private fun PhotoCaptureRow(
    title: String,
    base64: String,
    buttonLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selectedLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Base64Image(
                        base64 = base64,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        fallbackContent = {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (base64.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EligibleGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(selectedLabel, style = MaterialTheme.typography.labelSmall, color = EligibleGreen)
                        }
                    } else {
                        Text(buttonLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            OutlinedButton(onClick = onClick, shape = RoundedCornerShape(10.dp)) {
                Text(buttonLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun StatusGateScreen(
    strings: AppStrings,
    language: AppLanguage,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    containerTint: Color,
    title: String,
    subtitle: String,
    profile: UserProfile? = null,
    deviceHash: String = "",
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) {
    var showDeveloper by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EidgahTopBar(
                strings = strings,
                language = language,
                notificationCount = 0,
                showNotifications = false,
                onToggleLanguage = onToggleLanguage,
                onDeveloperClick = { showDeveloper = true },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(containerTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(44.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (profile != null) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("${profile.fullName} • ${profile.bloodGroup}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${BangladeshLocations.displayUpazila(profile.district, profile.upazila, language)}, " +
                                    "${BangladeshLocations.displayDistrict(profile.division, profile.district, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (deviceHash.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${strings.deviceIdLabel} ${deviceHash.take(14)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(24.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut)
                }
            }
        }
    }
    if (showDeveloper) {
        DeveloperInfoDialog(strings = strings, onDismiss = { showDeveloper = false })
    }
}

@Composable
fun PendingApprovalScreen(
    strings: AppStrings,
    language: AppLanguage,
    profile: UserProfile,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) = StatusGateScreen(
    strings = strings,
    language = language,
    icon = Icons.Filled.HourglassTop,
    iconTint = PendingAmber,
    containerTint = PendingAmberContainer,
    title = strings.pendingTitle,
    subtitle = strings.pendingSubtitle,
    profile = profile,
    onToggleLanguage = onToggleLanguage,
    onSignOut = onSignOut,
)

@Composable
fun RejectedScreen(
    strings: AppStrings,
    language: AppLanguage,
    profile: UserProfile,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) = StatusGateScreen(
    strings = strings,
    language = language,
    icon = Icons.Filled.Block,
    iconTint = MaterialTheme.colorScheme.error,
    containerTint = MaterialTheme.colorScheme.errorContainer,
    title = strings.rejectedTitle,
    subtitle = strings.rejectedSubtitle,
    profile = profile,
    onToggleLanguage = onToggleLanguage,
    onSignOut = onSignOut,
)

@Composable
fun DeviceBlockedScreen(
    strings: AppStrings,
    language: AppLanguage,
    deviceHash: String,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) = StatusGateScreen(
    strings = strings,
    language = language,
    icon = Icons.Filled.Block,
    iconTint = MaterialTheme.colorScheme.error,
    containerTint = MaterialTheme.colorScheme.errorContainer,
    title = strings.blockedTitle,
    subtitle = strings.blockedSubtitle,
    deviceHash = deviceHash,
    onToggleLanguage = onToggleLanguage,
    onSignOut = onSignOut,
)
