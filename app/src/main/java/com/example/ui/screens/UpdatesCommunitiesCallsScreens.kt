package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallType
import com.example.data.Community
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.ui.components.LeafAvatar
import com.example.ui.components.LeafEmptyState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.formatChatListTime
import com.example.ui.components.formatDuration
import com.example.ui.theme.LeafTheme
import kotlinx.coroutines.delay

private val StatusColors = listOf("#008069", "#005C4B", "#1D4ED8", "#7C3AED", "#BE185D", "#B45309")

@Composable
fun UpdatesTabScreen(
    currentUserId: String,
    myName: String,
    myPhotoUrl: String,
    updatesState: UiState<List<StatusUpdate>>,
    onPostTextStatus: (String, String) -> Unit,
    onPostImageStatus: (String, String) -> Unit,
    onMarkViewed: (StatusUpdate) -> Unit,
    onDeleteUpdate: (String) -> Unit,
) {
    var showTextComposer by remember { mutableStateOf(false) }
    var viewingUpdate by remember { mutableStateOf<StatusUpdate?>(null) }
    var statusText by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(StatusColors.first()) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPostImageStatus("Shared a photo update", uri.toString())
        }
    }

    val updates = (updatesState as? UiState.Success)?.data.orEmpty()
    val myUpdates = updates.filter { it.ownerId == currentUserId }
    val recentUpdates = updates.filter { it.ownerId != currentUserId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        item { SectionHeaderRow("Status") }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTextComposer = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("my_status_row"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    LeafAvatar(name = myName, photoUrl = myPhotoUrl, size = 54.dp)
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add status",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("My status", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (myUpdates.isEmpty()) "Tap to add status update"
                        else "${myUpdates.size} active update(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("add_image_status_button"),
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = "Photo status")
                }
            }
        }

        if (myUpdates.isNotEmpty()) {
            items(myUpdates, key = { it.id }) { update ->
                UpdateRowItem(
                    update = update,
                    isMine = true,
                    currentUserId = currentUserId,
                    onClick = { viewingUpdate = update },
                    onDelete = { onDeleteUpdate(update.id) },
                )
            }
        }

        item { SectionHeaderRow("Recent updates") }

        if (recentUpdates.isEmpty()) {
            item {
                LeafEmptyState(
                    icon = Icons.Filled.PhotoCamera,
                    title = "No recent updates",
                    subtitle = "Share a thought or photo status with everyone on LeafChat.",
                    action = {
                        Button(onClick = { showTextComposer = true }) {
                            Text("Post status update")
                        }
                    },
                )
            }
        } else {
            items(recentUpdates, key = { it.id }) { update ->
                UpdateRowItem(
                    update = update,
                    isMine = false,
                    currentUserId = currentUserId,
                    onClick = {
                        onMarkViewed(update)
                        viewingUpdate = update
                    },
                    onDelete = {},
                )
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }

    if (showTextComposer) {
        AlertDialog(
            onDismissRequest = { showTextComposer = false },
            title = { Text("New Status Update") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = statusText,
                        onValueChange = { statusText = it.take(300) },
                        label = { Text("What's on your mind?") },
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("status_caption_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusColors.forEach { hex ->
                            val color = Color(android.graphics.Color.parseColor(hex))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selectedHex == hex) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showTextComposer = false
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick photo instead")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPostTextStatus(statusText, selectedHex)
                        statusText = ""
                        showTextComposer = false
                    },
                    enabled = statusText.isNotBlank(),
                    modifier = Modifier.testTag("publish_status_button"),
                ) {
                    Text("Post")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextComposer = false }) { Text("Cancel") }
            },
        )
    }

    viewingUpdate?.let { upd ->
        val bgColor = runCatching {
            Color(android.graphics.Color.parseColor(upd.backgroundColorHex))
        }.getOrDefault(MaterialTheme.colorScheme.primary)
        AlertDialog(
            onDismissRequest = { viewingUpdate = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LeafAvatar(name = upd.ownerName, photoUrl = upd.ownerPhotoUrl, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(upd.ownerName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatChatListTime(upd.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (upd.updateType == "IMAGE" && upd.mediaUrl.isNotBlank()) {
                        AsyncImage(
                            model = upd.mediaUrl,
                            contentDescription = "Status photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgColor)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = upd.caption,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${upd.viewerUids.size} views",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingUpdate = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun UpdateRowItem(
    update: StatusUpdate,
    isMine: Boolean,
    currentUserId: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val seen = currentUserId in update.viewerUids
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .border(
                    width = 2.5.dp,
                    color = if (seen && !isMine) MaterialTheme.colorScheme.outline
                    else MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                )
                .padding(3.dp),
        ) {
            LeafAvatar(name = update.ownerName, photoUrl = update.ownerPhotoUrl, size = 46.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isMine) "My update" else update.ownerName,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = update.caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isMine) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete update",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        } else {
            Text(
                text = formatChatListTime(update.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CommunitiesTabScreen(
    currentUserId: String,
    communitiesState: UiState<List<Community>>,
    onCreateCommunity: (name: String, description: String, emoji: String, announcement: String) -> Unit,
    onToggleJoin: (Community) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🌿") }
    var announcement by remember { mutableStateOf("") }

    val communities = (communitiesState as? UiState.Success)?.data.orEmpty()
    val emojiOptions = listOf("🌿", "🚀", "🎨", "📚", "🏃", "☕")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCreate = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "New community",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Bring topic groups and announcements together",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }

        if (communities.isEmpty()) {
            item {
                LeafEmptyState(
                    icon = Icons.Filled.Groups,
                    title = "Stay connected with communities",
                    subtitle = "Create a community hub for your team, neighborhood, or hobby group.",
                    action = {
                        Button(onClick = { showCreate = true }) {
                            Text("Create community")
                        }
                    },
                )
            }
        } else {
            items(communities, key = { it.id }) { community ->
                val isMember = currentUserId in community.memberUids
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(community.iconEmoji.ifBlank { "🌿" }, fontSize = 24.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(community.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${community.memberUids.size} members · ${community.channelCount} channels",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { onToggleJoin(community) },
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Text(if (isMember) "Joined" else "Join")
                            }
                        }
                        if (community.description.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                community.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (community.latestAnnouncement.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Announcement: ${community.latestAnnouncement}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Community") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        emojiOptions.forEach { option ->
                            Surface(
                                onClick = { emoji = option },
                                shape = CircleShape,
                                color = if (emoji == option) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Text(option, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text("Community Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it.take(300) },
                        label = { Text("Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it.take(300) },
                        label = { Text("First Announcement") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCommunity(name, desc, emoji, announcement)
                        name = ""; desc = ""; announcement = ""
                        showCreate = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun CallsTabScreen(
    callsState: UiState<List<CallLog>>,
    onRedial: (CallLog) -> Unit,
    onDeleteCall: (String) -> Unit,
) {
    val calls = (callsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        item { SectionHeaderRow("Recent") }

        if (calls.isEmpty()) {
            item {
                LeafEmptyState(
                    icon = Icons.Filled.Call,
                    title = "No calls yet",
                    subtitle = "Start a voice or video call from any chat conversation to see your call history here.",
                )
            }
        } else {
            items(calls, key = { it.id }) { call ->
                val dir = call.resolvedDirection()
                val dirIcon = when (dir) {
                    CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                    CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                    CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                }
                val dirColor = if (dir == CallDirection.MISSED) LeafTheme.extraColors.missedCall
                else MaterialTheme.colorScheme.primary

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRedial(call) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LeafAvatar(name = call.peerName, photoUrl = call.peerPhotoUrl, size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = call.peerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (dir == CallDirection.MISSED) LeafTheme.extraColors.missedCall
                            else MaterialTheme.colorScheme.onSurface,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(dirIcon, contentDescription = null, tint = dirColor, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${formatChatListTime(call.createdAt)} · ${formatDuration(call.durationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { onRedial(call) }) {
                        Icon(
                            imageVector = if (call.resolvedCallType() == CallType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Call,
                            contentDescription = "Call again",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = { onDeleteCall(call.id) }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove call log",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
fun ActiveCallDialog(
    peerName: String,
    peerPhotoUrl: String,
    callType: CallType,
    onEndCall: (durationSec: Long) -> Unit,
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    AlertDialog(
        onDismissRequest = { onEndCall(elapsedSec) },
        containerColor = Color(0xFF0B141A),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LeafAvatar(name = peerName, photoUrl = peerPhotoUrl, size = 84.dp)
                Spacer(Modifier.height(14.dp))
                Text(peerName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${if (callType == CallType.VIDEO) "Video" else "Voice"} call · ${formatDuration(elapsedSec)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB7C5CE),
                )
            }
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (muted) Color.White else Color(0xFF202C33)),
                ) {
                    Icon(
                        Icons.Filled.MicOff,
                        contentDescription = "Mute",
                        tint = if (muted) Color.Black else Color.White,
                    )
                }
                IconButton(
                    onClick = { speaker = !speaker },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (speaker) Color.White else Color(0xFF202C33)),
                ) {
                    Icon(
                        Icons.Filled.VolumeUp,
                        contentDescription = "Speaker",
                        tint = if (speaker) Color.Black else Color.White,
                    )
                }
                IconButton(
                    onClick = { onEndCall(elapsedSec) },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onEndCall(elapsedSec) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text("End Call")
            }
        },
    )
}
