package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatListItem
import com.example.data.UserAccount
import com.example.data.findActivity
import com.example.data.hashSecretCode
import com.example.security.BiometricAvailability
import com.example.security.BiometricLockManager
import com.example.ui.components.LeafEmptyState

@Composable
fun LockedChatsScreen(
    currentUserId: String,
    account: UserAccount?,
    lockedChats: List<ChatListItem>,
    isUnlocked: Boolean,
    onUnlockSuccess: () -> Unit,
    onLockAgain: () -> Unit,
    onOpenChat: (ChatListItem) -> Unit,
    onUnlockChat: (String) -> Unit,
    onUpdateLockSettings: (biometric: Boolean?, hidePreviews: Boolean?, timeoutSec: Long?, secretCode: String?) -> Unit,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activity = context.findActivity() as? FragmentActivity
    val bioAvailability = remember(context) { BiometricLockManager.checkAvailability(context) }

    var showSecretPrompt by remember { mutableStateOf(false) }
    var secretInput by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var newSecretCode by remember { mutableStateOf("") }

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
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Locked chats",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(Icons.Filled.Key, contentDescription = "Lock settings")
                }
                if (isUnlocked) {
                    IconButton(onClick = onLockAgain) {
                        Icon(Icons.Filled.Lock, contentDescription = "Lock vault")
                    }
                }
            }

            if (!isUnlocked) {
                // Locked Gate Screen using real AndroidX BiometricPrompt + Secret Code fallback
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val vaultPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_locked_vault_1798194084727)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_locked_vault_1798194084727,
                        contentDescription = "Locked chats privacy vault",
                        placeholder = vaultPreview,
                        error = vaultPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(32.dp)),
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "Your locked chats are protected",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Unlock with your device fingerprint, face, or device PIN. Notification previews stay hidden while locked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(28.dp))
                    Button(
                        onClick = {
                            if (activity == null) {
                                onToast("Biometric prompt requires an active device screen.")
                            } else if (bioAvailability == BiometricAvailability.AVAILABLE) {
                                BiometricLockManager.authenticate(
                                    activity = activity,
                                    title = "Unlock Locked Chats",
                                    subtitle = "Use fingerprint, face, or device PIN",
                                    onSuccess = onUnlockSuccess,
                                    onError = { msg -> onToast(msg) },
                                )
                            } else {
                                onToast(
                                    if (bioAvailability == BiometricAvailability.NOT_ENROLLED) {
                                        "No fingerprint or screen lock enrolled in device Settings."
                                    } else {
                                        "Biometric hardware unavailable. Set a secret code in Lock settings."
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("biometric_unlock_button"),
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Unlock with Biometrics / PIN")
                    }

                    if (!account?.secretCodeHash.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showSecretPrompt = true },
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Use Secret Code")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    if (lockedChats.isEmpty()) {
                        item {
                            LeafEmptyState(
                                icon = Icons.Filled.LockOpen,
                                title = "No locked chats yet",
                                subtitle = "Long-press any chat from your inbox or open its menu to move it into this private vault.",
                            )
                        }
                    } else {
                        items(lockedChats, key = { it.chat.id }) { item ->
                            ChatRowItem(
                                item = item,
                                currentUserId = currentUserId,
                                isSelected = false,
                                onClick = { onOpenChat(item) },
                                onLongClick = { onUnlockChat(item.chat.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSecretPrompt) {
        AlertDialog(
            onDismissRequest = { showSecretPrompt = false },
            title = { Text("Enter Secret Code") },
            text = {
                OutlinedTextField(
                    value = secretInput,
                    onValueChange = { secretInput = it },
                    label = { Text("Secret Code") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val savedHash = account?.secretCodeHash.orEmpty()
                    if (savedHash.isNotBlank() && hashSecretCode(secretInput) == savedHash) {
                        secretInput = ""
                        showSecretPrompt = false
                        onUnlockSuccess()
                    } else {
                        onToast("Incorrect secret code")
                    }
                }) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { showSecretPrompt = false }) { Text("Cancel") }
            },
        )
    }

    if (showSettingsDialog) {
        val bioEnabled = account?.biometricEnabled ?: true
        val hideNotifs = account?.hideLockedNotifications ?: true
        val timeoutSec = account?.lockTimeoutSeconds ?: 30L
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Chat Lock Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Biometric unlock", modifier = Modifier.weight(1f))
                        Switch(
                            checked = bioEnabled,
                            onCheckedChange = { onUpdateLockSettings(it, null, null, null) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hide notification previews", modifier = Modifier.weight(1f))
                        Switch(
                            checked = hideNotifs,
                            onCheckedChange = { onUpdateLockSettings(null, it, null, null) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0L to "Off", 30L to "30s", 120L to "2m", 300L to "5m").forEach { (sec, label) ->
                            OutlinedButton(
                                onClick = { onUpdateLockSettings(null, null, sec, null) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (timeoutSec == sec) "•$label" else label)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newSecretCode,
                        onValueChange = { newSecretCode = it.take(24) },
                        label = { Text("Set or change Secret Code") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newSecretCode.isNotBlank()) {
                        onUpdateLockSettings(null, null, null, newSecretCode)
                        newSecretCode = ""
                    }
                    showSettingsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Close") }
            },
        )
    }
}
