package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Switch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.location.LocationHelper
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ChatListItem
import com.example.data.ThemeMode
import com.example.data.UserAccount
import com.example.data.UserProfile
import com.example.ui.components.LeafAvatar
import com.example.ui.components.LeafSearchPill

@Composable
fun NewChatDialog(
    currentUserId: String,
    profiles: List<UserProfile>,
    onStartSelfNotes: () -> Unit,
    onSelectPeer: (UserProfile) -> Unit,
    onCreateGroup: (title: String, desc: String, memberUids: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var groupMode by remember { mutableStateOf(false) }
    var groupTitle by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    val selectedMembers = remember { mutableStateListOf<String>() }

    val peers = remember(profiles, currentUserId, search) {
        profiles.filter { it.userId != currentUserId }.filter {
            search.isBlank() ||
                it.displayName.contains(search, ignoreCase = true) ||
                it.username.contains(search, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (groupMode) "New Group" else "New Chat") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (groupMode) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it.take(80) },
                        label = { Text("Group name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it.take(200) },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Surface(
                        onClick = { onStartSelfNotes(); onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Message Yourself", style = MaterialTheme.typography.titleSmall)
                                Text("Private notes & reminders", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Surface(
                        onClick = { groupMode = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text("Create new group", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                LeafSearchPill(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search LeafChat users",
                )

                LazyColumn(modifier = Modifier.weight(1f)) {
                    if (peers.isEmpty()) {
                        item {
                            Text(
                                text = if (groupMode) "You can create a group now and invite friends later."
                                else "No other LeafChat accounts discovered yet. Use Message Yourself to start right away!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        items(peers, key = { it.userId }) { peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (groupMode) {
                                            if (peer.userId in selectedMembers) selectedMembers.remove(peer.userId)
                                            else selectedMembers.add(peer.userId)
                                        } else {
                                            onSelectPeer(peer)
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LeafAvatar(name = peer.displayName, photoUrl = peer.photoUrl, size = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "@${peer.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (groupMode) {
                                    Checkbox(
                                        checked = peer.userId in selectedMembers,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedMembers.add(peer.userId)
                                            else selectedMembers.remove(peer.userId)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (groupMode) {
                Button(
                    onClick = {
                        onCreateGroup(groupTitle, groupDesc, selectedMembers.toList())
                        onDismiss()
                    },
                    enabled = groupTitle.isNotBlank(),
                ) { Text("Create Group") }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (groupMode) groupMode = false else onDismiss() }) {
                Text(if (groupMode) "Back" else "Close")
            }
        },
    )
}

@Composable
fun ForwardMessageDialog(
    chats: List<ChatListItem>,
    onSelectChat: (ChatListItem) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Forward message to") },
        text = {
            LazyColumn(modifier = Modifier.height(280.dp)) {
                items(chats, key = { it.chat.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectChat(item)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LeafAvatar(name = item.displayTitle, photoUrl = item.displayPhotoUrl, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(item.displayTitle, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun SettingsScreen(
    account: UserAccount?,
    fallbackName: String,
    fallbackEmail: String,
    fallbackPhoto: String,
    isAdminAccount: Boolean,
    onUpdateProfile: (name: String, username: String, phoneNumber: String, about: String, photoUrl: String) -> Unit,
    onUpdateLocationSharing: (enabled: Boolean, lat: Double?, lon: Double?, label: String?) -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onOpenLockedVault: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEditProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }

    val name = account?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val username = account?.username.orEmpty()
    val phone = account?.phoneNumber.orEmpty()
    val about = account?.about.orEmpty()
    val photo = account?.photoUrl?.ifBlank { fallbackPhoto } ?: fallbackPhoto
    val themeMode = account?.resolvedThemeMode() ?: ThemeMode.SYSTEM
    val locationEnabled = account?.locationSharingEnabled ?: false

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = LocationHelper.fetchCurrentLocation(context)
                onUpdateLocationSharing(true, loc?.latitude, loc?.longitude, loc?.label)
            }
        } else {
            onUpdateLocationSharing(false, null, null, null)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Settings", style = MaterialTheme.typography.titleLarge)
            }

            // Profile Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showEditProfile = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LeafAvatar(name = name, photoUrl = photo, size = 64.dp)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = buildString {
                            if (username.isNotBlank()) append("@$username · ")
                            append(fallbackEmail)
                            if (phone.isNotBlank()) append(" · $phone")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = about.ifBlank { "Hey there! I am using LeafChat." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = MaterialTheme.colorScheme.primary)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            // Theme selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Brightness6, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = mode == themeMode
                            Surface(
                                onClick = { onChangeTheme(mode) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Opt-in Foreground Location Sharing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Share location for support", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (locationEnabled && !account?.locationLabel.isNullOrBlank()) {
                            "Shared: ${account?.locationLabel}"
                        } else if (locationEnabled) {
                            "Enabled (foreground only)"
                        } else {
                            "Off · Only visible to verified admin if enabled"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = locationEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) {
                                scope.launch {
                                    val loc = LocationHelper.fetchCurrentLocation(context)
                                    onUpdateLocationSharing(true, loc?.latitude, loc?.longitude, loc?.label)
                                }
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                    )
                                )
                            }
                        } else {
                            onUpdateLocationSharing(false, null, null, null)
                        }
                    },
                    modifier = Modifier.testTag("location_sharing_switch"),
                )
            }

            SettingsActionItem(
                icon = Icons.Filled.Lock,
                title = "Chat Lock & Biometrics",
                subtitle = "Manage locked chats, secret code, and timeouts",
                onClick = onOpenLockedVault,
            )
            if (isAdminAccount) {
                SettingsActionItem(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = "Admin Panel",
                    subtitle = "Password-protected users, locations & moderation",
                    onClick = onOpenAdminPanel,
                )
            }
            SettingsActionItem(
                icon = Icons.Filled.Shield,
                title = "Terms & Privacy Policy",
                subtitle = "How LeafChat protects your identity and chats",
                onClick = { showTerms = true },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SettingsActionItem(
                icon = Icons.AutoMirrored.Filled.Logout,
                title = "Log out",
                subtitle = "Sign out of this session safely",
                onClick = onSignOut,
            )
            SettingsActionItem(
                icon = Icons.Filled.DeleteForever,
                title = "Delete account",
                subtitle = "Permanently remove your profile and account record",
                tint = MaterialTheme.colorScheme.error,
                onClick = { showDeleteConfirm = true },
            )
        }
    }

    if (showEditProfile) {
        var editName by remember(name) { mutableStateOf(name) }
        var editHandle by remember(username) { mutableStateOf(username) }
        var editPhone by remember(phone) { mutableStateOf(phone) }
        var editAbout by remember(about) { mutableStateOf(about) }
        var editPhoto by remember(photo) { mutableStateOf(photo) }

        val picker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) editPhoto = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LeafAvatar(name = editName, photoUrl = editPhoto, size = 56.dp)
                        Spacer(Modifier.width(12.dp))
                        TextButton(onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) { Text("Change photo") }
                    }
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(60) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editHandle,
                        onValueChange = { editHandle = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '.' || c == '_' }.take(40) },
                        label = { Text("Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(32) },
                        label = { Text("Phone Number") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        placeholder = { Text("+92 300 1234567") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editAbout,
                        onValueChange = { editAbout = it.take(200) },
                        label = { Text("About") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(editName, editHandle, editPhone, editAbout, editPhoto)
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete account permanently?") },
            text = { Text("Your LeafChat profile, settings, and account record will be deleted permanently. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showTerms) {
        TermsPolicyDialog(onDismiss = { showTerms = false })
    }
}

@Composable
private fun SettingsActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
