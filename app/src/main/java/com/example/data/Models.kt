package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ChatType { DIRECT, GROUP }
enum class MessageType { TEXT, IMAGE, VIDEO, DOCUMENT, AUDIO, VOICE, STICKER, GIF, SYSTEM }
enum class CallType { VOICE, VIDEO }
enum class CallDirection { INCOMING, OUTGOING, MISSED }
enum class OnlineStatus { ONLINE, OFFLINE }

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val username: String = "",
    val about: String = "Hey there! I am using LeafChat.",
    val photoUrl: String = "",
    val termsAccepted: Boolean = false,
    val onboardingComplete: Boolean = false,
    val chatLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val hideLockedNotifications: Boolean = true,
    val lockTimeoutSeconds: Long = 30L,
    val secretCodeHash: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val deviceModel: String = "",
    val androidVersion: String = "",
    val appVersion: String = "",
    val locationSharingEnabled: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationLabel: String = "",
    @ServerTimestamp val locationUpdatedAt: Timestamp? = null,
    val suspended: Boolean = false,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedThemeMode(): ThemeMode =
        ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.SYSTEM
}

@Keep
@IgnoreExtraProperties
data class AdminConfig(
    @DocumentId val id: String = "",
    val passcodeHash: String = "",
    val passcodeSalt: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val about: String = "Hey there! I am using LeafChat.",
    val photoUrl: String = "",
    val onlineStatus: String = OnlineStatus.ONLINE.name,
    val discoverable: Boolean = true,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Chat(
    @DocumentId val id: String = "",
    val chatType: String = ChatType.DIRECT.name,
    val title: String = "",
    val description: String = "",
    val photoUrl: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val createdBy: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageType: String = MessageType.TEXT.name,
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val typingUids: List<String> = emptyList(),
    val pinnedMessageId: String = "",
    val pinnedMessageText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedChatType(): ChatType =
        ChatType.entries.firstOrNull { it.name == chatType } ?: ChatType.DIRECT

    fun peerUid(currentUid: String): String =
        memberUids.firstOrNull { it != currentUid } ?: currentUid
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val messageType: String = MessageType.TEXT.name,
    val body: String = "",
    val mediaUrl: String = "",
    val mediaLabel: String = "",
    val durationSec: Long = 0L,
    val replyToId: String = "",
    val replyToSender: String = "",
    val replyToText: String = "",
    val forwarded: Boolean = false,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val pinned: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),
    val readByUids: List<String> = emptyList(),
    val deliveredToUids: List<String> = emptyList(),
    val starredByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedType(): MessageType =
        MessageType.entries.firstOrNull { it.name == messageType } ?: MessageType.TEXT
}

@Keep
@IgnoreExtraProperties
data class UserChatPref(
    @DocumentId val id: String = "",
    val archived: Boolean = false,
    val muted: Boolean = false,
    val locked: Boolean = false,
    val pinned: Boolean = false,
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerPhotoUrl: String = "",
    val updateType: String = "TEXT",
    val caption: String = "",
    val backgroundColorHex: String = "#008069",
    val mediaUrl: String = "",
    val viewerUids: List<String> = emptyList(),
    val publicStatus: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val iconEmoji: String = "🌿",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val channelCount: Long = 1L,
    val publicCommunity: Boolean = true,
    val latestAnnouncement: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallLog(
    @DocumentId val id: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val peerPhotoUrl: String = "",
    val callType: String = CallType.VOICE.name,
    val direction: String = CallDirection.OUTGOING.name,
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun resolvedCallType(): CallType =
        CallType.entries.firstOrNull { it.name == callType } ?: CallType.VOICE

    fun resolvedDirection(): CallDirection =
        CallDirection.entries.firstOrNull { it.name == direction } ?: CallDirection.OUTGOING
}

data class ChatListItem(
    val chat: Chat,
    val pref: UserChatPref,
    val displayTitle: String,
    val displayPhotoUrl: String,
    val peerOnline: Boolean,
    val peerLastSeen: Timestamp?,
)
