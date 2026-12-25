package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CallType
import com.example.data.ChatExportUtil
import com.example.data.ChatListItem
import com.example.data.ChatMessage
import com.example.data.ChatType
import com.example.data.MessageType
import com.example.media.VoiceAudioHelper
import com.example.ui.components.LeafAvatar
import com.example.ui.components.LeafSearchPill
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.formatChatListTime
import com.example.ui.components.formatDuration
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.LeafTheme

private val QuickReactions = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")
private val StickersPack = listOf("🌿", "🎉", "🔥", "💚", "✨", "🚀", "😎", "🥳", "☕", "🌟", "🙌", "👏")
private val GifCards = listOf(
    "Party Time 🎉", "Awesome Work 🚀", "Good Morning ☕", "Sending Love 💚",
    "Thumbs Up 👍", "See You Soon 👋", "Celebrate 🥳", "LOL 😂",
)

@Composable
fun ChatDetailScreen(
    chatItem: ChatListItem,
    messages: List<ChatMessage>,
    currentUserId: String,
    isDarkTheme: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendMessage: (MessageType, String, String, String, Long, ChatMessage?) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onReactMessage: (ChatMessage, String) -> Unit,
    onToggleStar: (ChatMessage) -> Unit,
    onTogglePin: (ChatMessage) -> Unit,
    onForwardRequest: (ChatMessage) -> Unit,
    onMarkRead: (List<ChatMessage>) -> Unit,
    onTypingChange: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit,
    onStartCall: (CallType) -> Unit,
    onToast: (String) -> Unit,
) {
    BackHandler(enabled = showBackButton, onBack = onBack)

    val context = LocalContext.current
    val listState = rememberLazyListState()
    val audioHelper = remember(context) { VoiceAudioHelper(context) }
    DisposableEffect(audioHelper) {
        onDispose { audioHelper.release() }
    }

    var composerText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showAttachmentTray by remember { mutableStateOf(false) }
    var showEmojiStickerTray by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var showGroupInfo by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendMessage(MessageType.IMAGE, "", uri.toString(), "Photo", 0L, replyTarget)
            replyTarget = null
            showAttachmentTray = false
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendMessage(MessageType.VIDEO, "", uri.toString(), "Video clip", 0L, replyTarget)
            replyTarget = null
            showAttachmentTray = false
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
            onSendMessage(MessageType.DOCUMENT, label, uri.toString(), label, 0L, replyTarget)
            replyTarget = null
            showAttachmentTray = false
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio clip"
            onSendMessage(MessageType.AUDIO, label, uri.toString(), label, 0L, replyTarget)
            replyTarget = null
            showAttachmentTray = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (audioHelper.startRecording() != null) {
                isRecording = true
            } else {
                onToast("Unable to start microphone recorder.")
            }
        } else {
            onToast("Microphone permission is needed for voice messages.")
        }
    }

    val filteredMessages = remember(messages, inChatQuery) {
        if (inChatQuery.isBlank()) messages
        else messages.filter { it.body.contains(inChatQuery, ignoreCase = true) }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            onMarkRead(messages)
        }
    }

    val isTyping = chatItem.chat.typingUids.any { it != currentUserId }
    val statusSubtitle = when {
        isTyping -> "typing…"
        chatItem.chat.resolvedChatType() == ChatType.GROUP ->
            "${chatItem.chat.memberUids.size} members"
        chatItem.peerOnline -> "online"
        chatItem.peerLastSeen != null -> "last seen ${formatChatListTime(chatItem.peerLastSeen)}"
        else -> "LeafChat contact"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LeafTheme.extraColors.chatCanvas)
            .imePadding(),
    ) {
        // Conversation Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets(top = 0))
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showGroupInfo = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LeafAvatar(
                        name = chatItem.displayTitle,
                        photoUrl = chatItem.displayPhotoUrl,
                        size = 40.dp,
                        isGroup = chatItem.chat.resolvedChatType() == ChatType.GROUP,
                        online = chatItem.peerOnline,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = chatItem.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isTyping || chatItem.peerOnline) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                IconButton(onClick = { onStartCall(CallType.VIDEO) }, modifier = Modifier.testTag("start_video_call_button")) {
                    Icon(Icons.Filled.Videocam, contentDescription = "Video call")
                }
                IconButton(onClick = { onStartCall(CallType.VOICE) }, modifier = Modifier.testTag("start_voice_call_button")) {
                    Icon(Icons.Filled.Call, contentDescription = "Voice call")
                }
                Box {
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Chat options")
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Search messages") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                showSearchBar = !showSearchBar
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (chatItem.pref.muted) "Unmute notifications" else "Mute notifications") },
                            onClick = {
                                showOverflowMenu = false
                                onToggleMute()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (chatItem.pref.locked) "Unlock chat" else "Lock chat") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onToggleLock()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Export chat") },
                            onClick = {
                                showOverflowMenu = false
                                ChatExportUtil.shareTranscript(context, chatItem.displayTitle, messages)
                            },
                        )
                    }
                }
            }
        }

        // In-chat search bar
        AnimatedVisibility(visible = showSearchBar) {
            LeafSearchPill(
                query = inChatQuery,
                onQueryChange = { inChatQuery = it },
                placeholder = "Search in this chat",
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        // Pinned message banner
        AnimatedVisibility(visible = chatItem.chat.pinnedMessageText.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = chatItem.chat.pinnedMessageText,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Wallpaper + Messages List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wallpaperRes = if (isDarkTheme) {
                R.drawable.img_chat_wallpaper_dark_1798194105023
            } else {
                R.drawable.img_chat_wallpaper_light_1798194086742
            }
            val wallPreview = if (LocalInspectionMode.current) painterResource(wallpaperRes) else null
            AsyncImage(
                model = wallpaperRes,
                contentDescription = null,
                placeholder = wallPreview,
                error = wallPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filteredMessages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    if (msg.resolvedType() == MessageType.SYSTEM) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    } else {
                        MessageBubble(
                            message = msg,
                            isMine = isMine,
                            currentUserId = currentUserId,
                            showSenderName = chatItem.chat.resolvedChatType() == ChatType.GROUP && !isMine,
                            isPlayingAudio = playingMessageId == msg.id,
                            onPlayAudio = {
                                if (playingMessageId == msg.id) {
                                    audioHelper.stopPlayback()
                                    playingMessageId = null
                                } else if (msg.mediaUrl.isNotBlank()) {
                                    playingMessageId = msg.id
                                    audioHelper.playUri(msg.mediaUrl) { playingMessageId = null }
                                } else {
                                    onToast("Audio file is not stored on this device.")
                                }
                            },
                            onLongClick = { selectedMessage = msg },
                        )
                    }
                }
            }
        }

        // Attachment Tray
        AnimatedVisibility(visible = showAttachmentTray) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AttachOption("Photo", Icons.Filled.Image, Color(0xFF7C3AED)) {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachOption("Video", Icons.Filled.Videocam, Color(0xFFEC4899)) {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    AttachOption("Document", Icons.AutoMirrored.Filled.InsertDriveFile, Color(0xFF2563EB)) {
                        docPicker.launch(arrayOf("application/pdf", "text/*", "application/*"))
                    }
                    AttachOption("Audio", Icons.Filled.Audiotrack, Color(0xFFF97316)) {
                        audioPicker.launch(arrayOf("audio/*"))
                    }
                }
            }
        }

        // Stickers & GIF Tray
        AnimatedVisibility(visible = showEmojiStickerTray) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Stickers & Quick GIFs", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { showEmojiStickerTray = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close tray")
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(StickersPack) { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        onSendMessage(MessageType.STICKER, emoji, "", "", 0L, replyTarget)
                                        replyTarget = null
                                        showEmojiStickerTray = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, fontSize = 26.sp)
                            }
                        }
                        items(GifCards) { gif ->
                            Surface(
                                onClick = {
                                    onSendMessage(MessageType.GIF, gif, "", "GIF", 0L, replyTarget)
                                    replyTarget = null
                                    showEmojiStickerTray = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(2.dp),
                            ) {
                                Box(
                                    modifier = Modifier.height(48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Gif,
                                        contentDescription = gif,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply / Edit Preview Bar
        AnimatedVisibility(visible = replyTarget != null || editingMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingMessage != null) "Editing message"
                            else "Replying to ${replyTarget?.senderName.orEmpty()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = (editingMessage?.body ?: replyTarget?.body).orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = {
                        replyTarget = null
                        editingMessage = null
                        composerText = ""
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                }
            }
        }

        // Bottom Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        showEmojiStickerTray = !showEmojiStickerTray
                        showAttachmentTray = false
                    }) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEmotions,
                            contentDescription = "Stickers and GIFs",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextField(
                        value = composerText,
                        onValueChange = {
                            composerText = it
                            onTypingChange(it.isNotBlank())
                        },
                        placeholder = {
                            Text(
                                text = if (isRecording) "Recording voice note…" else "Message",
                                color = if (isRecording) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        maxLines = 4,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input_field"),
                    )
                    IconButton(onClick = {
                        showAttachmentTray = !showAttachmentTray
                        showEmojiStickerTray = false
                    }, modifier = Modifier.testTag("attach_media_button")) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Attach",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = {
                    val text = composerText.trim()
                    if (isRecording) {
                        val (file, sec) = audioHelper.stopRecording()
                        isRecording = false
                        if (file != null) {
                            onSendMessage(
                                MessageType.VOICE,
                                "Voice message",
                                android.net.Uri.fromFile(file).toString(),
                                "Voice note",
                                sec,
                                replyTarget,
                            )
                            replyTarget = null
                        }
                    } else if (editingMessage != null && text.isNotBlank()) {
                        onEditMessage(editingMessage!!.id, text)
                        editingMessage = null
                        composerText = ""
                    } else if (text.isNotBlank()) {
                        onSendMessage(MessageType.TEXT, text, "", "", 0L, replyTarget)
                        composerText = ""
                        replyTarget = null
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            if (audioHelper.startRecording() != null) isRecording = true
                            else onToast("Unable to start microphone.")
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                shape = CircleShape,
                color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("send_or_mic_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            isRecording -> Icons.Filled.Stop
                            composerText.isNotBlank() || editingMessage != null -> Icons.AutoMirrored.Filled.Send
                            else -> Icons.Filled.Mic
                        },
                        contentDescription = if (isRecording) "Stop recording" else if (composerText.isNotBlank()) "Send" else "Voice message",
                        tint = Color.White,
                    )
                }
            }
        }
    }

    // Message Long-Press Context Dialog
    selectedMessage?.let { msg ->
        val isMine = msg.senderId == currentUserId
        val isStarred = currentUserId in msg.starredByUids
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuickReactions.forEach { emoji ->
                        Surface(
                            onClick = {
                                onReactMessage(msg, emoji)
                                selectedMessage = null
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MessageDialogOption(Icons.AutoMirrored.Filled.Reply, "Reply") {
                        replyTarget = msg
                        editingMessage = null
                        selectedMessage = null
                    }
                    MessageDialogOption(Icons.Filled.Forward, "Forward") {
                        onForwardRequest(msg)
                        selectedMessage = null
                    }
                    MessageDialogOption(Icons.Filled.ContentCopy, "Copy text") {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("LeafChat", msg.body))
                        onToast("Copied to clipboard")
                        selectedMessage = null
                    }
                    MessageDialogOption(
                        if (isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                        if (isStarred) "Unstar message" else "Star message",
                    ) {
                        onToggleStar(msg)
                        selectedMessage = null
                    }
                    MessageDialogOption(Icons.Filled.PushPin, if (msg.pinned) "Unpin" else "Pin message") {
                        onTogglePin(msg)
                        selectedMessage = null
                    }
                    if (isMine && !msg.deleted && msg.resolvedType() == MessageType.TEXT) {
                        MessageDialogOption(Icons.Filled.Edit, "Edit message") {
                            editingMessage = msg
                            composerText = msg.body
                            replyTarget = null
                            selectedMessage = null
                        }
                    }
                    if (isMine && !msg.deleted) {
                        MessageDialogOption(Icons.Filled.Delete, "Delete for everyone", MaterialTheme.colorScheme.error) {
                            onDeleteMessage(msg.id)
                            selectedMessage = null
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMessage = null }) { Text("Close") }
            },
        )
    }

    if (showGroupInfo) {
        AlertDialog(
            onDismissRequest = { showGroupInfo = false },
            title = { Text(chatItem.displayTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = chatItem.chat.description.ifBlank { "Private LeafChat conversation" },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Members: ${chatItem.chat.memberUids.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupInfo = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun AttachOption(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MessageDialogOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = Color.Transparent, shape = RoundedCornerShape(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    currentUserId: String,
    showSenderName: Boolean,
    isPlayingAudio: Boolean,
    onPlayAudio: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bubbleColor = if (isMine) LeafTheme.extraColors.outgoingBubble
    else LeafTheme.extraColors.incomingBubble
    val isRead = message.readByUids.any { it != message.senderId } || message.memberUids.size <= 1
    val isDelivered = message.deliveredToUids.isNotEmpty()
    val isStarred = currentUserId in message.starredByUids
    val shape = if (isMine) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    ) {
        Surface(
            color = if (message.resolvedType() == MessageType.STICKER) Color.Transparent else bubbleColor,
            shape = shape,
            shadowElevation = if (message.resolvedType() == MessageType.STICKER) 0.dp else 1.dp,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .combinedClickable(onClick = {}, onLongClick = onLongClick),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                if (showSenderName) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (message.forwarded) {
                    Text(
                        text = "Forwarded",
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        color = LeafTheme.extraColors.mutedText,
                    )
                }
                if (message.replyToText.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(
                                text = message.replyToSender,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                when {
                    message.deleted -> {
                        Text(
                            text = "This message was deleted",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = LeafTheme.extraColors.mutedText,
                        )
                    }
                    message.resolvedType() == MessageType.STICKER -> {
                        Text(message.body, fontSize = 54.sp)
                    }
                    message.resolvedType() == MessageType.GIF -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(vertical = 2.dp),
                        ) {
                            Text(
                                text = "GIF · ${message.body}",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp),
                            )
                        }
                    }
                    message.resolvedType() == MessageType.IMAGE -> {
                        if (message.mediaUrl.isNotBlank()) {
                            AsyncImage(
                                model = message.mediaUrl,
                                contentDescription = "Photo message",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        if (message.body.isNotBlank()) {
                            Text(message.body, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    message.resolvedType() == MessageType.VIDEO -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(message.mediaLabel.ifBlank { "Video clip" }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    message.resolvedType() == MessageType.DOCUMENT -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(message.mediaLabel.ifBlank { message.body }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    message.resolvedType() == MessageType.VOICE || message.resolvedType() == MessageType.AUDIO -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp),
                        ) {
                            IconButton(onClick = onPlayAudio) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlayingAudio) "Pause audio" else "Play audio",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column {
                                Text(
                                    text = if (message.resolvedType() == MessageType.VOICE) "Voice message"
                                    else message.mediaLabel.ifBlank { "Audio" },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = formatDuration(message.durationSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LeafTheme.extraColors.mutedText,
                                )
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = message.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (isStarred) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Starred",
                            tint = LeafTheme.extraColors.mutedText,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    if (message.edited) {
                        Text(
                            text = "edited",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = LeafTheme.extraColors.mutedText,
                        )
                    }
                    Text(
                        text = formatMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = LeafTheme.extraColors.mutedText,
                    )
                    if (isMine) {
                        MessageStatusTicks(read = isRead, delivered = isDelivered)
                    }
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp),
            ) {
                Text(
                    text = message.reactions.values.distinct().joinToString(" "),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}
