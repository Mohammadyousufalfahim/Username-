package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.sendPasswordReset
import com.example.data.ALL_BLOOD_GROUPS
import com.example.data.AppConfig
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BangladeshLocations
import com.example.data.BlockedDevice
import com.example.data.DeviceAndImageUtils
import com.example.data.RoleAssignment
import com.example.data.TelegramConfig
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SelectionDropdown
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.VerifiedBlue

@Composable
fun AdminNotificationsTab(
    strings: AppStrings,
    isBusy: Boolean,
    onSend: (titleBn: String, titleEn: String, bodyBn: String, bodyEn: String, onDone: () -> Unit) -> Unit,
) {
    var titleBn by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var bodyBn by remember { mutableStateOf("") }
    var bodyEn by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(strings.notifications, style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = titleBn, onValueChange = { titleBn = it.take(120) },
            label = { Text(strings.notificationTitleBn) },
            singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = titleEn, onValueChange = { titleEn = it.take(120) },
            label = { Text(strings.notificationTitleEn) },
            singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = bodyBn, onValueChange = { bodyBn = it.take(1000) },
            label = { Text(strings.notificationBodyBn) },
            minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = bodyEn, onValueChange = { bodyEn = it.take(1000) },
            label = { Text(strings.notificationBodyEn) },
            minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onSend(titleBn, titleEn, bodyBn, bodyEn) {
                    titleBn = ""; titleEn = ""; bodyBn = ""; bodyEn = ""
                }
            },
            enabled = !isBusy && (titleBn.isNotBlank() || titleEn.isNotBlank()) && (bodyBn.isNotBlank() || bodyEn.isNotBlank()),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Icon(Icons.Filled.Campaign, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.sendNotification)
        }
    }
}

@Composable
fun AdminRolesTab(
    roles: List<RoleAssignment>,
    allUsers: List<UserProfile>,
    privateMap: Map<String, UserPrivateInfo>,
    strings: AppStrings,
    onAssign: (uid: String, role: String, displayName: String, email: String) -> Unit,
    onRemove: (uid: String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (roles.isEmpty()) {
            item { EmptyStateView(icon = Icons.Filled.Shield, title = strings.noRoles) }
        } else {
            items(roles, key = { it.userId.ifBlank { it.id } }) { r ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("${r.role} • ${r.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemove(r.userId.ifBlank { r.id }) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = strings.removeRole, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(strings.usersTab, style = MaterialTheme.typography.titleMedium)
        }
        items(allUsers, key = { "assign_${it.userId.ifBlank { it.id }}" }) { u ->
            val uid = u.userId.ifBlank { u.id }
            val email = privateMap[uid]?.email.orEmpty()
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${u.fullName} (${u.bloodGroup})", style = MaterialTheme.typography.titleSmall)
                    if (email.isNotBlank()) Text(email, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onAssign(uid, "ADMIN", u.fullName, email) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text(strings.addAdmin, style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = { onAssign(uid, "MODERATOR", u.fullName, email) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text(strings.addModerator, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminTelegramTab(
    config: TelegramConfig,
    strings: AppStrings,
    isBusy: Boolean,
    onSave: (botToken: String, chatId: String, enabled: Boolean) -> Unit,
    onTest: (botToken: String, chatId: String) -> Unit,
) {
    var botToken by remember { mutableStateOf(config.botToken) }
    var chatId by remember { mutableStateOf(config.chatId) }
    var enabled by remember { mutableStateOf(config.enabled) }

    LaunchedEffect(config.botToken, config.chatId, config.enabled) {
        if (config.botToken.isNotBlank()) botToken = config.botToken
        if (config.chatId.isNotBlank()) chatId = config.chatId
        enabled = config.enabled
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Send, contentDescription = null, tint = TelegramBlue)
            Spacer(Modifier.width(8.dp))
            Text(strings.telegramTab, style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(
            value = botToken,
            onValueChange = { botToken = it.trim() },
            label = { Text(strings.botToken) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = chatId,
            onValueChange = { chatId = it.trim() },
            label = { Text(strings.telegramChatId) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings.enabledLabel, style = MaterialTheme.typography.bodyLarge)
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { onSave(botToken, chatId, enabled) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            ) { Text(strings.saveSettings) }
            OutlinedButton(
                onClick = { onTest(botToken, chatId) },
                enabled = !isBusy && botToken.isNotBlank() && chatId.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            ) { Text(strings.testBot) }
        }
    }
}

@Composable
fun AdminBlueTickTab(
    appConfig: AppConfig,
    strings: AppStrings,
    language: AppLanguage,
    isBusy: Boolean,
    onSave: (value: Int, unit: String) -> Unit,
) {
    var valueText by remember { mutableStateOf(appConfig.blueTickValue.toString()) }
    var unit by remember { mutableStateOf(appConfig.blueTickUnit) }

    LaunchedEffect(appConfig.blueTickValue, appConfig.blueTickUnit) {
        valueText = appConfig.blueTickValue.toString()
        unit = appConfig.blueTickUnit
    }

    val previewDays = DeviceAndImageUtils.durationToDays(valueText.toIntOrNull() ?: 90, unit)

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Verified, contentDescription = null, tint = VerifiedBlue)
            Spacer(Modifier.width(8.dp))
            Text(strings.blueTickDurationTitle, style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = "${strings.currentExpiryLabel} ${DeviceAndImageUtils.localizeDigits(appConfig.blueTickDurationDays.toString(), language)} ${strings.unitDays}",
            style = MaterialTheme.typography.bodyMedium,
            color = VerifiedBlue,
        )
        OutlinedTextField(
            value = valueText,
            onValueChange = { if (it.all(Char::isDigit)) valueText = it.take(4) },
            label = { Text(strings.durationValue) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "days" to strings.unitDays,
                "months" to strings.unitMonths,
                "years" to strings.unitYears,
            ).forEach { (key, label) ->
                FilterChip(
                    selected = unit == key,
                    onClick = { unit = key },
                    label = { Text(label) },
                )
            }
        }
        Text(
            text = "= ${DeviceAndImageUtils.localizeDigits(previewDays.toString(), language)} ${strings.unitDays}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Button(
            onClick = { onSave(valueText.toIntOrNull() ?: 90, unit) },
            enabled = !isBusy && (valueText.toIntOrNull() ?: 0) >= 1,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text(strings.saveSettings) }
    }
}

@Composable
fun AdminDevicesTab(
    blockedDevices: List<BlockedDevice>,
    strings: AppStrings,
    onBlock: (hash: String, reason: String) -> Unit,
    onUnblock: (hash: String) -> Unit,
) {
    var hashInput by remember { mutableStateOf("") }
    var reasonInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = hashInput,
                onValueChange = { hashInput = it.trim() },
                label = { Text(strings.deviceHashInput) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = reasonInput,
                onValueChange = { reasonInput = it.take(300) },
                label = { Text(strings.blockReason) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (hashInput.length >= 6) {
                        onBlock(hashInput, reasonInput)
                        hashInput = ""
                        reasonInput = ""
                    }
                },
                enabled = hashInput.length >= 6,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.blockDevice)
            }
        }
        if (blockedDevices.isEmpty()) {
            item { EmptyStateView(icon = Icons.Filled.Block, title = strings.noBlockedDevices) }
        } else {
            items(blockedDevices, key = { it.deviceHash.ifBlank { it.id } }) { d ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.deviceHash, style = MaterialTheme.typography.titleSmall)
                            Text(d.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { onUnblock(d.deviceHash.ifBlank { d.id }) }, shape = RoundedCornerShape(10.dp)) {
                            Text(strings.unblockDevice, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCreateUserTab(
    strings: AppStrings,
    language: AppLanguage,
    isBusy: Boolean,
    onCreate: (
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
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = language == AppLanguage.BN

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var division by remember { mutableStateOf("Chattogram") }
    var district by remember { mutableStateOf("Cox's Bazar") }
    var upazila by remember { mutableStateOf("Eidgah") }
    var donations by remember { mutableStateOf("0") }
    var sendingReset by remember { mutableStateOf(false) }
    var authStatusMsg by remember { mutableStateOf<String?>(null) }
    var authIsError by remember { mutableStateOf(false) }

    val districts = BangladeshLocations.districtsFor(division)
    val upazilas = BangladeshLocations.upazilasFor(division, district)

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(strings.createUserTitle, style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.email) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        SelectionDropdown(strings.bloodGroup, bloodGroup, ALL_BLOOD_GROUPS.map { it to it }, { bloodGroup = it })
        SelectionDropdown(
            strings.division,
            BangladeshLocations.displayDivision(division, language),
            BangladeshLocations.divisions.map { it.en to if (language == AppLanguage.BN) it.bn else it.en },
            {
                division = it
                val d = BangladeshLocations.districtsFor(it).firstOrNull()
                district = d?.en.orEmpty()
                upazila = d?.upazilas?.firstOrNull()?.en.orEmpty()
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectionDropdown(
                strings.district,
                BangladeshLocations.displayDistrict(division, district, language),
                districts.map { it.en to if (language == AppLanguage.BN) it.bn else it.en },
                {
                    district = it
                    upazila = BangladeshLocations.upazilasFor(division, it).firstOrNull()?.en.orEmpty()
                },
                modifier = Modifier.weight(1f),
            )
            SelectionDropdown(
                strings.upazila,
                BangladeshLocations.displayUpazila(district, upazila, language),
                upazilas.map { it.en to if (language == AppLanguage.BN) it.bn else it.en },
                { upazila = it },
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = donations,
            onValueChange = { if (it.all(Char::isDigit)) donations = it.take(3) },
            label = { Text(strings.totalDonations) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onCreate(name, phone, email, bloodGroup, division, district, upazila, donations.toLongOrNull() ?: 0L, 0L) {
                    name = ""; phone = ""; donations = "0"
                }
            },
            enabled = !isBusy && name.trim().length >= 2 && phone.trim().length >= 5,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_create_user_submit"),
        ) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.createUserAction)
        }

        Spacer(Modifier.height(6.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_password_setup_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBn) "লগইন পাসওয়ার্ড সেটআপ (Firebase Auth)" else "Login Password Setup (Firebase Auth)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = if (isBn) {
                        "নিরাপত্তার জন্য পাসওয়ার্ড ডাটাবেসে (Firestore) সংরক্ষণ করা হয় না। ইউজারের পাসওয়ার্ড সেট করতে Firebase Console ব্যবহার করুন অথবা নিচে থেকে পাসওয়ার্ড সেট/রিসেট ইমেইল পাঠান।"
                    } else {
                        "For security, passwords are never stored in Firestore. Create the user's password in Firebase Console or send a password setup/reset link below."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (authStatusMsg != null) {
                    Surface(
                        color = if (authIsError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = authStatusMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (authIsError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val trimmedEmail = email.trim()
                        if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
                            authIsError = true
                            authStatusMsg = if (isBn) "উপরের বক্সে সঠিক ইমেইল লিখুন।" else "Enter a valid email address above."
                            return@OutlinedButton
                        }
                        sendingReset = true
                        authStatusMsg = null
                        sendPasswordReset(
                            email = trimmedEmail,
                            scope = scope,
                            onSuccess = {
                                sendingReset = false
                                authIsError = false
                                authStatusMsg = if (isBn) {
                                    "পাসওয়ার্ড সেট/রিসেট লিংক পাঠানো হয়েছে: $trimmedEmail"
                                } else {
                                    "Password setup/reset link sent to: $trimmedEmail"
                                }
                            },
                            onError = { err ->
                                sendingReset = false
                                authIsError = true
                                authStatusMsg = err
                            },
                        )
                    },
                    enabled = !sendingReset,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_send_password_reset_button"),
                ) {
                    if (sendingReset) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "পাসওয়ার্ড সেট/রিসেট ইমেইল পাঠান" else "Send Password Reset Email")
                    }
                }

                Button(
                    onClick = {
                        val url = "https://console.firebase.google.com/project/gen-lang-client-0385872471/authentication/users"
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, url, Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_open_firebase_console_users"),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "Firebase Console-এ পাসওয়ার্ড অ্যাকাউন্ট খুলুন" else "Open Firebase Auth Console")
                }
            }
        }
    }
}
