package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminConfig
import com.example.data.Chat
import com.example.data.Community
import com.example.data.OnlineStatus
import com.example.data.StatusUpdate
import com.example.data.UserAccount
import com.example.data.UserProfile
import com.example.ui.components.LeafAvatar
import com.example.ui.components.LeafEmptyState
import com.example.ui.components.LeafSearchPill
import com.example.ui.components.formatChatListTime

private enum class AdminSection(val label: String) {
    USERS("Users"),
    CHATS("Chats"),
    CONTENT("Moderation"),
    SECURITY("Security"),
}

@Composable
fun AdminPanelScreen(
    isAuthorizedAdminEmail: Boolean,
    adminConfig: AdminConfig?,
    configLoaded: Boolean,
    isUnlocked: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    users: List<UserAccount>,
    profiles: List<UserProfile>,
    chats: List<Chat>,
    updates: List<StatusUpdate>,
    communities: List<Community>,
    onLoadConfig: () -> Unit,
    onSetupPasscode: (String) -> Unit,
    onVerifyPasscode: (String) -> Unit,
    onLockPanel: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSuspend: (uid: String, suspended: Boolean, note: String) -> Unit,
    onDeleteUser: (uid: String) -> Unit,
    onDeleteChat: (chatId: String) -> Unit,
    onDeleteUpdate: (updateId: String) -> Unit,
    onDeleteCommunity: (communityId: String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        if (isAuthorizedAdminEmail) onLoadConfig()
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Admin Panel",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (isUnlocked) {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh dashboard")
                    }
                    IconButton(onClick = onLockPanel) {
                        Icon(Icons.Filled.Lock, contentDescription = "Lock admin panel")
                    }
                }
            }

            when {
                !isAuthorizedAdminEmail -> {
                    LeafEmptyState(
                        icon = Icons.Filled.Lock,
                        title = "Admin access restricted",
                        subtitle = "This panel is restricted to verified LeafChat administrators. Sign in with the authorized admin Google account to continue.",
                    )
                }

                !configLoaded && isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                !isUnlocked -> {
                    AdminPasscodeGate(
                        hasExistingPasscode = adminConfig != null && adminConfig.passcodeHash.isNotBlank(),
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onSubmit = { passcode ->
                            if (adminConfig == null || adminConfig.passcodeHash.isBlank()) {
                                onSetupPasscode(passcode)
                            } else {
                                onVerifyPasscode(passcode)
                            }
                        },
                    )
                }

                else -> {
                    AdminDashboardContent(
                        users = users,
                        profiles = profiles,
                        chats = chats,
                        updates = updates,
                        communities = communities,
                        isLoading = isLoading,
                        onToggleSuspend = onToggleSuspend,
                        onDeleteUser = onDeleteUser,
                        onDeleteChat = onDeleteChat,
                        onDeleteUpdate = onDeleteUpdate,
                        onDeleteCommunity = onDeleteCommunity,
                        onChangePasscode = onSetupPasscode,
                        onLockPanel = onLockPanel,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminPasscodeGate(
    hasExistingPasscode: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onSubmit: (String) -> Unit,
) {
    var passcode by remember { mutableStateOf("") }
    var confirmPasscode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (hasExistingPasscode) Icons.Filled.Lock else Icons.Filled.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (hasExistingPasscode) "Admin Password Login" else "Set Up Admin Password",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasExistingPasscode) {
                "Enter your admin password to unlock user records, phone numbers, locations, and moderation tools."
            } else {
                "First-time setup: choose your admin panel password (stored securely as a salted hash in Firestore)."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = passcode,
            onValueChange = { passcode = it; localError = null },
            label = { Text(if (hasExistingPasscode) "Admin Password" else "Create Admin Password") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle password visibility",
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_password_input"),
        )

        if (!hasExistingPasscode) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = confirmPasscode,
                onValueChange = { confirmPasscode = it; localError = null },
                label = { Text("Confirm Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val err = localError ?: errorMessage
        if (!err.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (!hasExistingPasscode) {
                    when {
                        passcode.length < 6 -> localError = "Password must be at least 6 characters."
                        passcode != confirmPasscode -> localError = "Passwords do not match."
                        else -> onSubmit(passcode)
                    }
                } else {
                    onSubmit(passcode)
                }
            },
            enabled = !isLoading && passcode.isNotBlank(),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_login_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(if (hasExistingPasscode) "Login to Admin Panel" else "Save Password & Open")
            }
        }
    }
}

@Composable
private fun AdminDashboardContent(
    users: List<UserAccount>,
    profiles: List<UserProfile>,
    chats: List<Chat>,
    updates: List<StatusUpdate>,
    communities: List<Community>,
    isLoading: Boolean,
    onToggleSuspend: (String, Boolean, String) -> Unit,
    onDeleteUser: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onDeleteUpdate: (String) -> Unit,
    onDeleteCommunity: (String) -> Unit,
    onChangePasscode: (String) -> Unit,
    onLockPanel: () -> Unit,
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(AdminSection.USERS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<UserAccount?>(null) }
    var newPasscode by remember { mutableStateOf("") }

    val profileByUid = remember(profiles) { profiles.associateBy { it.userId } }
    val onlineCount = remember(profiles) { profiles.count { it.onlineStatus == OnlineStatus.ONLINE.name } }
    val locationSharedCount = remember(users) { users.count { it.locationSharingEnabled && it.latitude != null } }

    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) users
        else users.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.phoneNumber.contains(q, ignoreCase = true) ||
                it.username.contains(q, ignoreCase = true) ||
                it.locationLabel.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // KPI Summary Grid
        item {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminStatCard("Users", users.size.toString(), Icons.Filled.People, Modifier.weight(1f))
                AdminStatCard("Online", onlineCount.toString(), Icons.Filled.CheckCircle, Modifier.weight(1f))
                AdminStatCard("Located", locationSharedCount.toString(), Icons.Filled.LocationOn, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminStatCard("Chats", chats.size.toString(), Icons.Filled.Chat, Modifier.weight(1f))
                AdminStatCard("Updates", updates.size.toString(), Icons.Filled.Visibility, Modifier.weight(1f))
                AdminStatCard("Groups", communities.size.toString(), Icons.Filled.AdminPanelSettings, Modifier.weight(1f))
            }
        }

        // Section Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminSection.entries.forEach { tab ->
                    FilterChip(
                        selected = section == tab,
                        onClick = { section = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }
        }

        when (section) {
            AdminSection.USERS -> {
                item {
                    LeafSearchPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search name, email, phone, or city",
                    )
                }
                if (filteredUsers.isEmpty()) {
                    item {
                        LeafEmptyState(
                            icon = Icons.Filled.People,
                            title = "No matching users",
                            subtitle = "Users who register on LeafChat appear here with their details and opted-in location.",
                        )
                    }
                } else {
                    items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                        val prof = profileByUid[user.userId]
                        AdminUserCard(
                            user = user,
                            isOnline = prof?.onlineStatus == OnlineStatus.ONLINE.name,
                            onClick = { selectedUser = user },
                            onOpenMap = {
                                if (user.latitude != null && user.longitude != null) {
                                    val uri = Uri.parse("geo:${user.latitude},${user.longitude}?q=${user.latitude},${user.longitude}(${Uri.encode(user.displayName)})")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                }
                            },
                        )
                    }
                }
            }

            AdminSection.CHATS -> {
                if (chats.isEmpty()) {
                    item {
                        LeafEmptyState(
                            icon = Icons.Filled.Chat,
                            title = "No chats yet",
                            subtitle = "Active direct and group conversations appear here.",
                        )
                    }
                } else {
                    items(chats, key = { it.id }) { chat ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(chat.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${chat.chatType} · ${chat.memberUids.size} members · ${formatChatListTime(chat.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (chat.lastMessageText.isNotBlank()) {
                                        Text(
                                            chat.lastMessageText,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteChat(chat.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete chat", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.CONTENT -> {
                item {
                    Text("Status Updates (${updates.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(updates, key = { "upd_${it.id}" }) { upd ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(upd.ownerName, style = MaterialTheme.typography.titleSmall)
                                Text(upd.caption, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteUpdate(upd.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete update", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Communities (${communities.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(communities, key = { "comm_${it.id}" }) { comm ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${comm.iconEmoji} ${comm.name}", style = MaterialTheme.typography.titleSmall)
                                Text("${comm.memberUids.size} members", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeleteCommunity(comm.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete community", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            AdminSection.SECURITY -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Change Admin Password", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Stored as a salted SHA-256 hash inside admin-only Firestore rules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = newPasscode,
                                onValueChange = { newPasscode = it },
                                label = { Text("New Password (min 6 chars)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onChangePasscode(newPasscode)
                                    newPasscode = ""
                                },
                                enabled = newPasscode.length >= 6,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Update Admin Password") }
                            OutlinedButton(
                                onClick = onLockPanel,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Lock Admin Panel Now")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }

    selectedUser?.let { u ->
        var noteText by remember(u.userId) { mutableStateOf(u.adminNote) }
        AlertDialog(
            onDismissRequest = { selectedUser = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LeafAvatar(name = u.displayName, photoUrl = u.photoUrl, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                        Text("@${u.username}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoLine(Icons.Filled.Email, u.email)
                    InfoLine(Icons.Filled.Phone, u.phoneNumber.ifBlank { "No phone number added" })
                    InfoLine(
                        Icons.Filled.PhoneAndroid,
                        listOf(u.deviceModel, u.androidVersion, u.appVersion)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { "Device info pending" }
                    )
                    InfoLine(
                        Icons.Filled.LocationOn,
                        if (u.locationSharingEnabled && u.latitude != null && u.longitude != null) {
                            "${u.locationLabel.ifBlank { "Shared" }} (${ "%.4f, %.4f".format(u.latitude, u.longitude) })"
                        } else {
                            "Location not shared by user"
                        }
                    )
                    if (u.locationSharingEnabled && u.latitude != null && u.longitude != null) {
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("geo:${u.latitude},${u.longitude}?q=${u.latitude},${u.longitude}(${Uri.encode(u.displayName)})")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Open Current Location in Maps")
                        }
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(300) },
                        label = { Text("Admin note") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onToggleSuspend(u.userId, !u.suspended, noteText)
                                selectedUser = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (u.suspended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (u.suspended) "Restore" else "Suspend")
                        }
                        OutlinedButton(
                            onClick = {
                                onDeleteUser(u.userId)
                                selectedUser = null
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedUser = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun AdminUserCard(
    user: UserAccount,
    isOnline: Boolean,
    onClick: () -> Unit,
    onOpenMap: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LeafAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 44.dp, online = isOnline)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(user.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (user.suspended) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Filled.Block, contentDescription = "Suspended", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (user.locationSharingEnabled && user.latitude != null) {
                    IconButton(onClick = onOpenMap) {
                        Icon(Icons.Filled.LocationOn, contentDescription = "Open map", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = user.phoneNumber.ifBlank { "No phone" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (user.locationSharingEnabled && user.locationLabel.isNotBlank()) user.locationLabel
                    else "Location hidden",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (user.deviceModel.isNotBlank()) {
                Text(
                    text = "${user.deviceModel} · ${user.androidVersion}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}
