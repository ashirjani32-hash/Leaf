package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminConfig
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallType
import com.example.data.Chat
import com.example.data.ChatListItem
import com.example.data.ChatMessage
import com.example.data.ChatType
import com.example.data.Community
import com.example.data.LeafChatRepository
import com.example.data.MessageType
import com.example.data.OnlineStatus
import com.example.data.StatusUpdate
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.UserChatPref
import com.example.data.UserProfile
import com.example.data.constantTimeEquals
import com.example.data.friendlyFirestoreMessage
import com.example.data.hashSaltedPasscode
import com.example.data.hashSecretCode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChatFilter { ALL, UNREAD, GROUPS, ARCHIVED }

class LeafChatViewModel(
    private val repository: LeafChatRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val googleDisplayName: String,
    val googlePhotoUrl: String,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _chatFilter = MutableStateFlow(ChatFilter.ALL)
    val chatFilter: StateFlow<ChatFilter> = _chatFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _lockedVaultUnlocked = MutableStateFlow(false)
    val lockedVaultUnlocked: StateFlow<Boolean> = _lockedVaultUnlocked.asStateFlow()

    private val _secretCodeRevealed = MutableStateFlow(false)
    val secretCodeRevealed: StateFlow<Boolean> = _secretCodeRevealed.asStateFlow()

    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked.asStateFlow()

    private val _adminConfig = MutableStateFlow<AdminConfig?>(null)
    val adminConfig: StateFlow<AdminConfig?> = _adminConfig.asStateFlow()

    private val _adminConfigLoaded = MutableStateFlow(false)
    val adminConfigLoaded: StateFlow<Boolean> = _adminConfigLoaded.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserAccount>>(emptyList())
    val adminUsers: StateFlow<List<UserAccount>> = _adminUsers.asStateFlow()

    private val _adminChats = MutableStateFlow<List<Chat>>(emptyList())
    val adminChats: StateFlow<List<Chat>> = _adminChats.asStateFlow()

    private val _adminLoading = MutableStateFlow(false)
    val adminLoading: StateFlow<Boolean> = _adminLoading.asStateFlow()

    private val _adminError = MutableStateFlow<String?>(null)
    val adminError: StateFlow<String?> = _adminError.asStateFlow()

    private var lastLockInteractionMs: Long = 0L

    val accountState: StateFlow<UiState<UserAccount?>> = repository.observeAccount(currentUserId)
        .toUiState("account")

    val profilesState: StateFlow<UiState<List<UserProfile>>> = repository.observeProfiles(currentUserId)
        .toUiState("profiles")

    private val rawChatsFlow: Flow<List<Chat>> = repository.observeChats(currentUserId)
        .catch { e -> unwrapOrRethrow("chats", e); emit(emptyList()) }

    private val rawPrefsFlow: Flow<Map<String, UserChatPref>> = repository.observeChatPrefs(currentUserId)
        .catch { e -> unwrapOrRethrow("chatPrefs", e); emit(emptyMap()) }

    private val rawProfilesFlow: Flow<List<UserProfile>> = repository.observeProfiles(currentUserId)
        .catch { e -> unwrapOrRethrow("profiles_join", e); emit(emptyList()) }

    val chatItems: StateFlow<List<ChatListItem>> = combine(
        rawChatsFlow,
        rawPrefsFlow,
        rawProfilesFlow
    ) { chats, prefs, profiles ->
        val profileMap = profiles.associateBy { it.userId }
        chats.map { chat ->
            val pref = prefs[chat.id] ?: UserChatPref()
            val peerId = chat.peerUid(currentUserId)
            val peer = if (chat.resolvedChatType() == ChatType.DIRECT && peerId != currentUserId) {
                profileMap[peerId]
            } else null
            ChatListItem(
                chat = chat,
                pref = pref,
                displayTitle = peer?.displayName?.ifBlank { chat.title } ?: chat.title,
                displayPhotoUrl = peer?.photoUrl?.ifBlank { chat.photoUrl } ?: chat.photoUrl,
                peerOnline = peer?.onlineStatus == OnlineStatus.ONLINE.name,
                peerLastSeen = peer?.lastSeenAt,
            )
        }.sortedWith(
            compareByDescending<ChatListItem> { it.pref.pinned }
                .thenByDescending { it.chat.lastMessageAt ?: it.chat.updatedAt ?: Timestamp(0, 0) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<ChatMessage>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(currentUserId, chatId)
                .catch { e -> unwrapOrRethrow("messages", e); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val updatesState: StateFlow<UiState<List<StatusUpdate>>> = repository.observeUpdates(currentUserId)
        .toUiState("updates")

    val communitiesState: StateFlow<UiState<List<Community>>> = repository.observeCommunities(currentUserId)
        .toUiState("communities")

    val callsState: StateFlow<UiState<List<CallLog>>> = repository.observeCalls(currentUserId)
        .toUiState("calls")

    init {
        viewModelScope.launch {
            repository.setOnlineStatus(true)
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("LeafChatVM", "Error observing $tag", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, "Unable to load $tag.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private fun unwrapOrRethrow(tag: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("LeafChatVM", "Stream error ($tag)", firestoreError ?: error)
    }

    private fun currentDisplayName(): String =
        (accountState.value as? UiState.Success)?.data?.displayName?.ifBlank { googleDisplayName }
            ?: googleDisplayName.ifBlank { "LeafChat User" }

    private fun currentPhotoUrl(): String =
        (accountState.value as? UiState.Success)?.data?.photoUrl?.ifBlank { googlePhotoUrl }
            ?: googlePhotoUrl

    private fun report(result: Result<*>, successMessage: String? = null) {
        result.fold(
            onSuccess = { if (successMessage != null) _events.tryEmit(successMessage) },
            onFailure = { _events.tryEmit(friendlyFirestoreMessage(it, "Action failed. Please try again.")) }
        )
    }

    // --- Navigation / Selection ---

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
    }

    fun setChatFilter(filter: ChatFilter) {
        _chatFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        val secretHash = (accountState.value as? UiState.Success)?.data?.secretCodeHash.orEmpty()
        if (secretHash.isNotBlank() && hashSecretCode(query) == secretHash) {
            _secretCodeRevealed.value = true
            _events.tryEmit("Locked chats revealed")
        }
    }

    // --- Biometric & Vault Lock ---

    fun unlockVault() {
        _lockedVaultUnlocked.value = true
        lastLockInteractionMs = System.currentTimeMillis()
    }

    fun lockVault() {
        _lockedVaultUnlocked.value = false
        _secretCodeRevealed.value = false
    }

    fun checkVaultTimeout() {
        val timeoutSec = (accountState.value as? UiState.Success)?.data?.lockTimeoutSeconds ?: 30L
        if (_lockedVaultUnlocked.value && timeoutSec > 0L) {
            val elapsedSec = (System.currentTimeMillis() - lastLockInteractionMs) / 1000L
            if (elapsedSec >= timeoutSec) {
                lockVault()
            }
        }
    }

    fun touchVaultSession() {
        if (_lockedVaultUnlocked.value) lastLockInteractionMs = System.currentTimeMillis()
    }

    // --- Onboarding & Profile ---

    fun completeOnboarding(
        displayName: String,
        username: String,
        phoneNumber: String,
        about: String,
        photoUrl: String,
        termsAccepted: Boolean,
        deviceModel: String = "",
        androidVersion: String = "",
        appVersion: String = "",
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.completeOnboarding(
                email = currentUserEmail,
                phoneNumber = phoneNumber,
                displayName = displayName,
                username = username,
                about = about,
                photoUrl = photoUrl,
                termsAccepted = termsAccepted,
                deviceModel = deviceModel,
                androidVersion = androidVersion,
                appVersion = appVersion,
            )
            report(result, "Welcome to LeafChat!")
            if (result.isSuccess) onDone()
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        phoneNumber: String,
        about: String,
        photoUrl: String,
    ) {
        viewModelScope.launch {
            report(repository.updateProfile(displayName, username, phoneNumber, about, photoUrl), "Profile updated")
        }
    }

    fun saveLocationSharing(
        deviceModel: String,
        androidVersion: String,
        appVersion: String,
        enabled: Boolean,
        latitude: Double? = null,
        longitude: Double? = null,
        label: String? = null,
    ) {
        viewModelScope.launch {
            val result = repository.updateUserDeviceAndLocation(
                deviceModel = deviceModel,
                androidVersion = androidVersion,
                appVersion = appVersion,
                locationSharingEnabled = enabled,
                latitude = latitude,
                longitude = longitude,
                locationLabel = label,
            )
            report(
                result,
                if (enabled && label != null) "Location updated: $label"
                else if (!enabled) "Location sharing turned off"
                else null
            )
        }
    }

    // --- Admin Panel ---

    fun isCurrentUserAdmin(): Boolean =
        currentUserEmail.equals("ashiralijani32@gmail.com", ignoreCase = true)

    fun loadAdminConfig() {
        viewModelScope.launch {
            _adminLoading.value = true
            _adminError.value = null
            val res = repository.getAdminConfig()
            res.fold(
                onSuccess = {
                    _adminConfig.value = it
                    _adminConfigLoaded.value = true
                },
                onFailure = {
                    _adminConfigLoaded.value = true
                    _adminError.value = friendlyFirestoreMessage(it, "Admin access requires verified admin account.")
                }
            )
            _adminLoading.value = false
        }
    }

    fun setupAdminPasscode(passcode: String) {
        if (passcode.length < 6) {
            _adminError.value = "Use at least 6 characters for the admin password."
            return
        }
        viewModelScope.launch {
            _adminLoading.value = true
            _adminError.value = null
            val res = repository.saveAdminPasscode(passcode)
            res.fold(
                onSuccess = { cfg ->
                    _adminConfig.value = cfg
                    _adminUnlocked.value = true
                    refreshAdminDashboard()
                    _events.tryEmit("Admin password saved securely")
                },
                onFailure = {
                    _adminError.value = friendlyFirestoreMessage(it, "Failed to save admin password.")
                }
            )
            _adminLoading.value = false
        }
    }

    fun verifyAdminPasscode(entered: String) {
        val cfg = _adminConfig.value
        if (cfg == null || cfg.passcodeHash.isBlank()) {
            _adminError.value = "No admin password configured yet."
            return
        }
        val candidate = hashSaltedPasscode(entered, cfg.passcodeSalt)
        if (constantTimeEquals(candidate, cfg.passcodeHash)) {
            _adminError.value = null
            _adminUnlocked.value = true
            refreshAdminDashboard()
        } else {
            _adminError.value = "Incorrect admin password."
        }
    }

    fun lockAdminPanel() {
        _adminUnlocked.value = false
        _adminError.value = null
    }

    fun refreshAdminDashboard() {
        viewModelScope.launch {
            _adminLoading.value = true
            val usersRes = repository.fetchAllUsersForAdmin()
            val chatsRes = repository.fetchAllChatsForAdmin()
            usersRes.onSuccess { _adminUsers.value = it }
            usersRes.onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Unable to load users")) }
            chatsRes.onSuccess { _adminChats.value = it }
            _adminLoading.value = false
        }
    }

    fun adminToggleSuspend(targetUid: String, suspended: Boolean, note: String) {
        viewModelScope.launch {
            val res = repository.adminUpdateUserStatus(targetUid, suspended, note)
            report(res, if (suspended) "User suspended" else "User restored")
            if (res.isSuccess) refreshAdminDashboard()
        }
    }

    fun adminDeleteUser(targetUid: String) {
        viewModelScope.launch {
            val res = repository.adminDeleteUserRecord(targetUid)
            report(res, "User record deleted")
            if (res.isSuccess) refreshAdminDashboard()
        }
    }

    fun adminDeleteChat(chatId: String) {
        viewModelScope.launch {
            val res = repository.deleteChat(chatId)
            report(res, "Chat deleted")
            if (res.isSuccess) refreshAdminDashboard()
        }
    }

    fun adminDeleteCommunity(communityId: String) {
        viewModelScope.launch {
            val res = repository.adminDeleteCommunity(communityId)
            report(res, "Community deleted")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            report(repository.updateAccountSettings(mapOf("themeMode" to mode.name)))
        }
    }

    fun updateLockSettings(
        chatLockEnabled: Boolean? = null,
        biometricEnabled: Boolean? = null,
        hideLockedNotifications: Boolean? = null,
        lockTimeoutSeconds: Long? = null,
        newSecretCode: String? = null,
    ) {
        viewModelScope.launch {
            val map = mutableMapOf<String, Any>()
            chatLockEnabled?.let { map["chatLockEnabled"] = it }
            biometricEnabled?.let { map["biometricEnabled"] = it }
            hideLockedNotifications?.let { map["hideLockedNotifications"] = it }
            lockTimeoutSeconds?.let { map["lockTimeoutSeconds"] = it }
            newSecretCode?.let { map["secretCodeHash"] = hashSecretCode(it) }
            if (map.isNotEmpty()) {
                report(repository.updateAccountSettings(map), "Privacy settings saved")
            }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteAccountData()
            report(result, "Account deleted")
            if (result.isSuccess) onDeleted()
        }
    }

    // --- Chats & Messages ---

    fun openOrCreateDirectChat(peer: UserProfile, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.createOrGetDirectChat(peer, currentDisplayName())
            result.fold(
                onSuccess = { chatId ->
                    _selectedChatId.value = chatId
                    onOpened(chatId)
                },
                onFailure = { report(result) }
            )
        }
    }

    fun openSelfNotesChat(onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.createSelfNotesChat(currentDisplayName(), currentPhotoUrl())
            result.fold(
                onSuccess = { chatId ->
                    _selectedChatId.value = chatId
                    onOpened(chatId)
                },
                onFailure = { report(result) }
            )
        }
    }

    fun createGroup(title: String, description: String, memberUids: List<String>, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.createGroupChat(title, description, memberUids, currentDisplayName())
            result.fold(
                onSuccess = { chatId ->
                    _selectedChatId.value = chatId
                    onOpened(chatId)
                },
                onFailure = { report(result) }
            )
        }
    }

    fun sendMessage(
        chat: Chat,
        type: MessageType = MessageType.TEXT,
        body: String,
        mediaUrl: String = "",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyTo: ChatMessage? = null,
        forwarded: Boolean = false,
    ) {
        if (type == MessageType.TEXT && body.isBlank()) return
        viewModelScope.launch {
            report(
                repository.sendMessage(
                    chat = chat,
                    senderName = currentDisplayName(),
                    type = type,
                    body = body,
                    mediaUrl = mediaUrl,
                    mediaLabel = mediaLabel,
                    durationSec = durationSec,
                    replyTo = replyTo,
                    forwarded = forwarded,
                )
            )
            repository.setTyping(chat, false)
        }
    }

    fun forwardMessage(targetChat: Chat, original: ChatMessage) {
        sendMessage(
            chat = targetChat,
            type = original.resolvedType(),
            body = original.body,
            mediaUrl = original.mediaUrl,
            mediaLabel = original.mediaLabel,
            durationSec = original.durationSec,
            forwarded = true,
        )
        _events.tryEmit("Message forwarded to ${targetChat.title}")
    }

    fun editMessage(chatId: String, messageId: String, newBody: String) {
        if (newBody.isBlank()) return
        viewModelScope.launch {
            report(repository.editMessage(chatId, messageId, newBody), "Message edited")
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            report(repository.deleteMessageForEveryone(chatId, messageId), "Message deleted")
        }
    }

    fun reactToMessage(chatId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            report(repository.toggleReaction(chatId, message, emoji))
        }
    }

    fun toggleStar(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            report(repository.toggleStarMessage(chatId, message))
        }
    }

    fun togglePinMessage(chat: Chat, message: ChatMessage) {
        viewModelScope.launch {
            report(repository.togglePinMessage(chat, message))
        }
    }

    fun markRead(chatId: String, messages: List<ChatMessage>) {
        viewModelScope.launch {
            repository.markMessagesRead(chatId, messages)
        }
    }

    fun setTyping(chat: Chat, typing: Boolean) {
        viewModelScope.launch {
            repository.setTyping(chat, typing)
        }
    }

    fun toggleChatPref(chatId: String, field: String, value: Boolean) {
        viewModelScope.launch {
            report(repository.updateChatPref(chatId, mapOf(field to value)))
            if (field == "locked" && value) {
                repository.updateAccountSettings(mapOf("chatLockEnabled" to true))
            }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            val result = repository.deleteChat(chatId)
            report(result, "Chat removed")
            if (_selectedChatId.value == chatId) _selectedChatId.value = null
        }
    }

    // --- Updates ---

    fun postTextStatus(caption: String, bgHex: String) {
        if (caption.isBlank()) return
        viewModelScope.launch {
            report(
                repository.postStatusUpdate(
                    ownerName = currentDisplayName(),
                    ownerPhotoUrl = currentPhotoUrl(),
                    updateType = "TEXT",
                    caption = caption,
                    bgHex = bgHex,
                ),
                "Status update posted"
            )
        }
    }

    fun postImageStatus(caption: String, mediaUrl: String) {
        viewModelScope.launch {
            report(
                repository.postStatusUpdate(
                    ownerName = currentDisplayName(),
                    ownerPhotoUrl = currentPhotoUrl(),
                    updateType = "IMAGE",
                    caption = caption,
                    bgHex = "#008069",
                    mediaUrl = mediaUrl,
                ),
                "Photo update posted"
            )
        }
    }

    fun markUpdateViewed(update: StatusUpdate) {
        viewModelScope.launch {
            repository.markUpdateViewed(update)
        }
    }

    fun deleteUpdate(updateId: String) {
        viewModelScope.launch {
            report(repository.deleteUpdate(updateId), "Update deleted")
        }
    }

    // --- Communities ---

    fun createCommunity(name: String, description: String, emoji: String, announcement: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            report(repository.createCommunity(name, description, emoji, announcement), "Community created")
        }
    }

    fun toggleJoinCommunity(community: Community) {
        viewModelScope.launch {
            report(repository.toggleJoinCommunity(community))
        }
    }

    // --- Calls ---

    fun logCall(
        peerId: String,
        peerName: String,
        peerPhotoUrl: String,
        callType: CallType,
        direction: CallDirection,
        durationSec: Long,
    ) {
        viewModelScope.launch {
            report(repository.logCall(peerId, peerName, peerPhotoUrl, callType, direction, durationSec))
        }
    }

    fun deleteCall(callId: String) {
        viewModelScope.launch {
            report(repository.deleteCallLog(callId))
        }
    }

    override fun onCleared() {
        super.onCleared()
    }
}
