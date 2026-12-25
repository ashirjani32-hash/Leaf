package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatListItem
import com.example.data.ChatType
import com.example.ui.components.LeafAvatar
import com.example.ui.components.LeafEmptyState
import com.example.ui.components.LeafSearchPill
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.formatChatListTime
import com.example.ui.theme.LeafTheme
import com.example.ui.viewmodel.ChatFilter

@Composable
fun ChatsTabScreen(
    currentUserId: String,
    chatItems: List<ChatListItem>,
    selectedChatId: String?,
    filter: ChatFilter,
    searchQuery: String,
    secretCodeRevealed: Boolean,
    hideLockedNotifications: Boolean,
    onFilterChange: (ChatFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onChatClick: (ChatListItem) -> Unit,
    onOpenLockedVault: () -> Unit,
    onStartSelfNotes: () -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onToggleMute: (String, Boolean) -> Unit,
    onToggleArchive: (String, Boolean) -> Unit,
    onToggleLock: (String, Boolean) -> Unit,
    onDeleteChat: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var actionTarget by remember { mutableStateOf<ChatListItem?>(null) }

    val lockedCount = remember(chatItems) { chatItems.count { it.pref.locked } }
    val archivedCount = remember(chatItems) { chatItems.count { it.pref.archived && !it.pref.locked } }

    val visibleItems = remember(chatItems, filter, searchQuery) {
        val base = when (filter) {
            ChatFilter.ALL -> chatItems.filter { !it.pref.locked && !it.pref.archived }
            ChatFilter.UNREAD -> chatItems.filter { !it.pref.locked && !it.pref.archived && it.pref.unreadCount > 0 }
            ChatFilter.GROUPS -> chatItems.filter { !it.pref.locked && it.chat.resolvedChatType() == ChatType.GROUP }
            ChatFilter.ARCHIVED -> chatItems.filter { !it.pref.locked && it.pref.archived }
        }
        val q = searchQuery.trim()
        if (q.isBlank()) base
        else base.filter {
            it.displayTitle.contains(q, ignoreCase = true) ||
                it.chat.lastMessageText.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        item {
            LeafSearchPill(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "Search chats or enter secret code",
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("chats_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChatFilter.entries.forEach { chip ->
                    val label = when (chip) {
                        ChatFilter.ALL -> "All"
                        ChatFilter.UNREAD -> "Unread"
                        ChatFilter.GROUPS -> "Groups"
                        ChatFilter.ARCHIVED -> "Archived"
                    }
                    FilterChip(
                        selected = filter == chip,
                        onClick = { onFilterChange(chip) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("filter_chip_${chip.name.lowercase()}"),
                    )
                }
            }
        }

        // Locked Chats Entry (shown if unlocked/revealed or user has locked chats and isn't filtering Archived)
        if ((lockedCount > 0 || secretCodeRevealed) && filter != ChatFilter.ARCHIVED) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .combinedClickable(onClick = onOpenLockedVault)
                        .padding(horizontal = 16.dp)
                        .testTag("locked_chats_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked chats",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Locked chats",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (hideLockedNotifications) {
                            Text(
                                text = "Protected by biometrics",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (lockedCount > 0) {
                        Text(
                            text = lockedCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
        }

        // Archived Entry Row
        if (archivedCount > 0 && filter == ChatFilter.ALL) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .combinedClickable(onClick = { onFilterChange(ChatFilter.ARCHIVED) })
                        .padding(horizontal = 16.dp)
                        .testTag("archived_chats_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Archive,
                            contentDescription = "Archived chats",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Archived",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = archivedCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item {
                LeafEmptyState(
                    icon = Icons.Filled.ChatBubbleOutline,
                    title = if (filter == ChatFilter.ARCHIVED) "No archived chats" else "Start your first conversation",
                    subtitle = if (filter == ChatFilter.ARCHIVED) {
                        "Long-press any chat to archive it out of your main inbox."
                    } else {
                        "Tap the New Chat button to message a friend, create a group, or open your private Notes space."
                    },
                    action = if (filter == ChatFilter.ALL && searchQuery.isBlank()) {
                        {
                            TextButton(
                                onClick = onStartSelfNotes,
                                modifier = Modifier.testTag("open_self_notes_button"),
                            ) {
                                Text("Open Personal Notes Chat")
                            }
                        }
                    } else null,
                )
            }
        } else {
            items(visibleItems, key = { it.chat.id }) { item ->
                ChatRowItem(
                    item = item,
                    currentUserId = currentUserId,
                    isSelected = item.chat.id == selectedChatId,
                    onClick = { onChatClick(item) },
                    onLongClick = { actionTarget = item },
                )
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }

    actionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text(target.displayTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChatActionRow(
                        icon = Icons.Filled.PushPin,
                        label = if (target.pref.pinned) "Unpin chat" else "Pin chat",
                        onClick = {
                            onTogglePin(target.chat.id, !target.pref.pinned)
                            actionTarget = null
                        },
                    )
                    ChatActionRow(
                        icon = Icons.Filled.NotificationsOff,
                        label = if (target.pref.muted) "Unmute notifications" else "Mute notifications",
                        onClick = {
                            onToggleMute(target.chat.id, !target.pref.muted)
                            actionTarget = null
                        },
                    )
                    ChatActionRow(
                        icon = if (target.pref.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                        label = if (target.pref.archived) "Unarchive chat" else "Archive chat",
                        onClick = {
                            onToggleArchive(target.chat.id, !target.pref.archived)
                            actionTarget = null
                        },
                    )
                    ChatActionRow(
                        icon = Icons.Filled.Lock,
                        label = if (target.pref.locked) "Unlock chat" else "Lock chat",
                        onClick = {
                            onToggleLock(target.chat.id, !target.pref.locked)
                            actionTarget = null
                        },
                    )
                    if (currentUserId in target.chat.adminUids) {
                        ChatActionRow(
                            icon = Icons.Filled.Delete,
                            label = "Delete chat",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = {
                                onDeleteChat(target.chat.id)
                                actionTarget = null
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTarget = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun ChatActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatRowItem(
    item: ChatListItem,
    currentUserId: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    else Color.Transparent
    val isTyping = item.chat.typingUids.any { it != currentUserId }
    val sentByMe = item.chat.lastMessageSenderId == currentUserId

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("chat_item_${item.chat.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LeafAvatar(
            name = item.displayTitle,
            photoUrl = item.displayPhotoUrl,
            size = 52.dp,
            isGroup = item.chat.resolvedChatType() == ChatType.GROUP,
            online = item.peerOnline,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatChatListTime(item.chat.lastMessageAt ?: item.chat.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.pref.unreadCount > 0) LeafTheme.extraColors.unreadBadge
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sentByMe && !isTyping) {
                    MessageStatusTicks(read = true, delivered = true)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = if (isTyping) "typing…" else item.chat.lastMessageText.ifBlank { "Tap to start chatting" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isTyping) FontWeight.Medium else FontWeight.Normal,
                    color = if (isTyping) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                if (item.pref.muted) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsOff,
                        contentDescription = "Muted",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                if (item.pref.pinned) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                if (item.pref.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(LeafTheme.extraColors.unreadBadge),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.pref.unreadCount.coerceAtMost(99).toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
