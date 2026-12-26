package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Calendar
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BangladeshLocations
import com.example.data.DeviceAndImageUtils
import com.example.data.PostReport
import com.example.data.ReportStatus
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.UserStatus
import com.example.data.VerificationDoc
import com.example.ui.components.Base64Image
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.DonorAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VerifiedBlueTick
import com.example.ui.theme.EligibleGreen
import com.example.ui.theme.EligibleGreenContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.TelegramBlue
import com.example.viewmodel.MainViewModel

@Composable
fun AdminAndModPanelScreen(
    viewModel: MainViewModel,
    role: UserRole,
    strings: AppStrings,
    language: AppLanguage,
    blueTickDays: Int,
    nowMs: Long,
    onUserClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAdmin = role == UserRole.ADMIN
    val reports by viewModel.reportsState.collectAsStateWithLifecycle()

    if (!isAdmin) {
        // STRICT Moderator View: ONLY reported posts review & removal (NO PII, NO Telegram, NO Roles!)
        Column(modifier = modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(strings.moderatorPanelTitle, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.moderatorRestrictionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
            ReportsTabContent(
                reports = reports,
                strings = strings,
                onRemovePost = { r -> viewModel.removeReportedPost(r.id, r.postId) },
                onDismissReport = { r -> viewModel.dismissReport(r.id) },
            )
        }
        return
    }

    // Full Admin Control Center (8 tabs — Notice broadcast removed per request)
    val tabs = listOf(
        strings.approvalsTab,
        strings.usersTab,
        strings.reportsTab,
        strings.rolesTab,
        strings.telegramTab,
        strings.blueTickTab,
        strings.devicesTab,
        strings.createUserTab,
    )
    var selectedTab by remember { mutableIntStateOf(0) }

    val allUsers by viewModel.adminAllUsers.collectAsStateWithLifecycle()
    val privateMap by viewModel.adminPrivateInfoMap.collectAsStateWithLifecycle()
    val verificationMap by viewModel.adminVerificationDocs.collectAsStateWithLifecycle()
    val telegramConfig by viewModel.adminTelegramConfig.collectAsStateWithLifecycle()
    val rolesList by viewModel.adminRoles.collectAsStateWithLifecycle()
    val blockedDevices by viewModel.adminBlockedDevices.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(strings.adminPanelTitle, style = MaterialTheme.typography.titleLarge)
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(tabs.size) { index ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    label = { Text(tabs[index]) },
                )
            }
        }

        when (selectedTab) {
            0 -> ApprovalsTabContent(
                pendingUsers = allUsers.filter { it.status == UserStatus.PENDING.raw },
                privateMap = privateMap,
                verificationMap = verificationMap,
                strings = strings,
                language = language,
                isBusy = isBusy,
                onApprove = { viewModel.setUserStatus(it, UserStatus.APPROVED) },
                onReject = { viewModel.setUserStatus(it, UserStatus.REJECTED) },
                onSendTelegram = { doc -> viewModel.sendVerificationToTelegram(doc) },
            )
            1 -> AllUsersTabContent(
                users = allUsers,
                privateMap = privateMap,
                blueTickDays = blueTickDays,
                nowMs = nowMs,
                strings = strings,
                language = language,
                onUserClick = onUserClick,
                onApprove = { viewModel.setUserStatus(it, UserStatus.APPROVED) },
                onSuspend = { viewModel.setUserStatus(it, UserStatus.SUSPENDED) },
                onDelete = { viewModel.deleteUser(it) },
                onBlockDevice = { hash, name ->
                    if (hash.isNotBlank() && hash != "admin-created") {
                        viewModel.blockDevice(hash, "Blocked by admin", name)
                    }
                },
                onRecordDonation = { uid, currentCount, epochMs ->
                    viewModel.adminRecordNewDonation(uid, currentCount, epochMs)
                },
            )
            2 -> ReportsTabContent(
                reports = reports,
                strings = strings,
                onRemovePost = { r -> viewModel.removeReportedPost(r.id, r.postId) },
                onDismissReport = { r -> viewModel.dismissReport(r.id) },
            )
            3 -> AdminRolesTab(
                roles = rolesList,
                allUsers = allUsers,
                privateMap = privateMap,
                strings = strings,
                onAssign = { uid, roleName, name, email -> viewModel.assignRole(uid, roleName, name, email) },
                onRemove = { uid -> viewModel.removeRole(uid) },
            )
            4 -> AdminTelegramTab(
                config = telegramConfig,
                strings = strings,
                isBusy = isBusy,
                onSave = { token, chatId, enabled -> viewModel.saveTelegramSettings(token, chatId, enabled) },
                onTest = { token, chatId -> viewModel.testTelegramBot(token, chatId) },
            )
            5 -> AdminBlueTickTab(
                appConfig = appConfig,
                strings = strings,
                language = language,
                isBusy = isBusy,
                onSave = { value, unit -> viewModel.saveBlueTickDuration(value, unit) },
            )
            6 -> AdminDevicesTab(
                blockedDevices = blockedDevices,
                strings = strings,
                onBlock = { hash, reason -> viewModel.blockDevice(hash, reason, "") },
                onUnblock = { hash -> viewModel.unblockDevice(hash) },
            )
            7 -> AdminCreateUserTab(
                strings = strings,
                language = language,
                isBusy = isBusy,
                onCreate = { name, phone, email, bg, div, dist, upz, count, lastMs, done ->
                    viewModel.adminCreateUser(name, phone, email, bg, div, dist, upz, count, lastMs, done)
                },
            )
        }
    }
}

@Composable
private fun ApprovalsTabContent(
    pendingUsers: List<UserProfile>,
    privateMap: Map<String, UserPrivateInfo>,
    verificationMap: Map<String, VerificationDoc>,
    strings: AppStrings,
    language: AppLanguage,
    isBusy: Boolean,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onSendTelegram: (VerificationDoc) -> Unit,
) {
    if (pendingUsers.isEmpty()) {
        EmptyStateView(icon = Icons.Filled.HourglassEmpty, title = strings.noPendingApprovals)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(pendingUsers, key = { it.userId.ifBlank { it.id } }) { user ->
            val uid = user.userId.ifBlank { user.id }
            val pii = privateMap[uid]
            val doc = verificationMap[uid]

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonorAvatar(photoBase64 = user.profilePhotoBase64, name = user.fullName, size = 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${BangladeshLocations.displayUpazila(user.district, user.upazila, language)}, " +
                                    BangladeshLocations.displayDistrict(user.division, user.district, language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BloodGroupBadge(user.bloodGroup)
                    }

                    if (pii != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(pii.phone, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(pii.email, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (doc != null) {
                        Text(strings.verificationPhotos, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VerificationThumb(strings.liveSelfie, doc.selfieBase64, Modifier.weight(1f))
                            VerificationThumb(strings.nidFront, doc.nidFrontBase64, Modifier.weight(1f))
                            VerificationThumb(strings.nidBack, doc.nidBackBase64, Modifier.weight(1f))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                color = if (doc.telegramSent) EligibleGreenContainer else PendingAmberContainer,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (doc.telegramSent) strings.telegramSentBadge else strings.telegramNotSentBadge,
                                    color = if (doc.telegramSent) EligibleGreen else PendingAmber,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = { onSendTelegram(doc) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.Send, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.sendToTelegram, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onApprove(uid) },
                            colors = ButtonDefaults.buttonColors(containerColor = EligibleGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.approve)
                        }
                        OutlinedButton(
                            onClick = { onReject(uid) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.reject)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationThumb(label: String, base64: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Base64Image(
                base64 = base64,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                fallbackContent = {
                    Text("—", style = MaterialTheme.typography.bodySmall)
                },
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun AllUsersTabContent(
    users: List<UserProfile>,
    privateMap: Map<String, UserPrivateInfo>,
    blueTickDays: Int,
    nowMs: Long,
    strings: AppStrings,
    language: AppLanguage,
    onUserClick: (String) -> Unit,
    onApprove: (String) -> Unit,
    onSuspend: (String) -> Unit,
    onDelete: (String) -> Unit,
    onBlockDevice: (String, String) -> Unit,
    onRecordDonation: (String, Long, Long) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(users, query) {
        if (query.isBlank()) users
        else users.filter {
            it.fullName.contains(query.trim(), true) ||
                it.bloodGroup.contains(query.trim(), true) ||
                (privateMap[it.userId]?.phone?.contains(query.trim(), true) == true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(strings.searchByNameHint) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
            val uid = user.userId.ifBlank { user.id }
            val pii = privateMap[uid]
            val blueActive = DeviceAndImageUtils.isBlueTickActive(user.lastDonationEpochMs, blueTickDays, nowMs)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonorAvatar(user.profilePhotoBase64, user.fullName, size = 42.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                                if (blueActive) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBlueTick(strings.verifiedDonor, size = 15.dp)
                                }
                            }
                            Text(
                                "${user.status} • ${DeviceAndImageUtils.localizeDigits(user.donationCount.toString(), language)} ${strings.timesWord}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BloodGroupBadge(user.bloodGroup)
                    }
                    if (pii != null) {
                        Text("📞 ${pii.phone}  |  ✉ ${pii.email}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onUserClick(uid) }, shape = RoundedCornerShape(10.dp)) {
                            Text(strings.viewProfile, style = MaterialTheme.typography.labelSmall)
                        }
                        if (user.status != UserStatus.APPROVED.raw) {
                            Button(onClick = { onApprove(uid) }, shape = RoundedCornerShape(10.dp)) {
                                Text(strings.approve, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(onClick = { onSuspend(uid) }, shape = RoundedCornerShape(10.dp)) {
                                Text(strings.suspend, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val cal = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    val chosen = Calendar.getInstance().apply {
                                        set(year, month, day, 12, 0, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }
                                    onRecordDonation(uid, user.donationCount, chosen.timeInMillis)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH),
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_record_donation_button_$uid"),
                    ) {
                        Icon(Icons.Filled.Bloodtype, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.recordNewDonation, style = MaterialTheme.typography.labelMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (user.deviceHash.isNotBlank() && user.deviceHash != "admin-created") {
                            OutlinedButton(
                                onClick = { onBlockDevice(user.deviceHash, user.fullName) },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.blockDevice, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedButton(
                            onClick = { onDelete(uid) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsTabContent(
    reports: List<PostReport>,
    strings: AppStrings,
    onRemovePost: (PostReport) -> Unit,
    onDismissReport: (PostReport) -> Unit,
) {
    val openReports = reports.filter { it.status == ReportStatus.OPEN.raw }
    if (openReports.isEmpty()) {
        EmptyStateView(icon = Icons.Filled.Flag, title = strings.noReports)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(openReports, key = { it.id }) { report ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${report.postAuthorName} • ${report.reporterName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = report.postContentSnippet,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Text(
                        text = "${strings.reportReason}: ${report.reason}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRemovePost(report) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.removePost, color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onDismissReport(report) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.dismissReport, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
