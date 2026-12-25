package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LeafChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operation, path)
        }
        throw error
    }

    // --- Real-time Observers ---

    fun observeAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserAccount::class.java, estimate) else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeProfiles(uid: String): Flow<List<UserProfile>> = flow {
        val path = "profiles"
        emitAll(
            db.collection("profiles")
                .whereEqualTo("discoverable", true)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeChats(uid: String): Flow<List<Chat>> = flow {
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Chat::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeChatPrefs(uid: String): Flow<Map<String, UserChatPref>> = flow {
        val path = "users/$uid/chatPrefs"
        emitAll(
            db.collection("users").document(uid).collection("chatPrefs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserChatPref::class.java, estimate)
                        .associateBy { it.id }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(uid: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, estimate)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUpdates(uid: String): Flow<List<StatusUpdate>> = flow {
        val path = "updates"
        emitAll(
            db.collection("updates")
                .whereEqualTo("publicStatus", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StatusUpdate::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCommunities(uid: String): Flow<List<Community>> = flow {
        val path = "communities"
        emitAll(
            db.collection("communities")
                .whereEqualTo("publicCommunity", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Community::class.java, estimate)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCalls(uid: String): Flow<List<CallLog>> = flow {
        val path = "users/$uid/calls"
        emitAll(
            db.collection("users").document(uid).collection("calls")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(CallLog::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Account & Profile ---

    suspend fun completeOnboarding(
        email: String,
        phoneNumber: String,
        displayName: String,
        username: String,
        about: String,
        photoUrl: String,
        termsAccepted: Boolean,
        deviceModel: String = "",
        androidVersion: String = "",
        appVersion: String = "",
    ): Result<Unit> = runMutation(OperationType.WRITE, "users") {
        val uid = requireUid()
        val safeName = displayName.trim().take(60).ifBlank { "LeafChat User" }
        val safePhone = phoneNumber.trim().take(32)
        val safeHandle = username.trim().lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(40)
            .ifBlank { "user_${uid.take(6)}" }
        val safeAbout = about.trim().take(200).ifBlank { "Hey there! I am using LeafChat." }
        val safePhoto = photoUrl.trim().take(600)
        val userRef = db.collection("users").document(uid)
        val existingUser = userRef.get().await()

        if (existingUser.exists()) {
            userRef.update(
                mapOf(
                    "phoneNumber" to safePhone,
                    "displayName" to safeName,
                    "username" to safeHandle,
                    "about" to safeAbout,
                    "photoUrl" to safePhoto,
                    "termsAccepted" to termsAccepted,
                    "onboardingComplete" to true,
                    "deviceModel" to deviceModel.take(120),
                    "androidVersion" to androidVersion.take(40),
                    "appVersion" to appVersion.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            userRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to email.take(200).ifBlank { "unknown@leafchat.app" },
                    "phoneNumber" to safePhone,
                    "displayName" to safeName,
                    "username" to safeHandle,
                    "about" to safeAbout,
                    "photoUrl" to safePhoto,
                    "termsAccepted" to termsAccepted,
                    "onboardingComplete" to true,
                    "chatLockEnabled" to false,
                    "biometricEnabled" to true,
                    "hideLockedNotifications" to true,
                    "lockTimeoutSeconds" to 30L,
                    "themeMode" to ThemeMode.SYSTEM.name,
                    "deviceModel" to deviceModel.take(120),
                    "androidVersion" to androidVersion.take(40),
                    "appVersion" to appVersion.take(40),
                    "locationSharingEnabled" to false,
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

        val profileRef = db.collection("profiles").document(uid)
        val existingProfile = profileRef.get().await()
        if (existingProfile.exists()) {
            profileRef.update(
                mapOf(
                    "displayName" to safeName,
                    "username" to safeHandle,
                    "about" to safeAbout,
                    "photoUrl" to safePhoto,
                    "onlineStatus" to OnlineStatus.ONLINE.name,
                    "discoverable" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            profileRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "username" to safeHandle,
                    "about" to safeAbout,
                    "photoUrl" to safePhoto,
                    "onlineStatus" to OnlineStatus.ONLINE.name,
                    "discoverable" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        phoneNumber: String,
        about: String,
        photoUrl: String,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/profile") {
        val uid = requireUid()
        val safeName = displayName.trim().take(60).ifBlank { "LeafChat User" }
        val safePhone = phoneNumber.trim().take(32)
        val safeHandle = username.trim().lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(40)
            .ifBlank { "user_${uid.take(6)}" }
        val safeAbout = about.trim().take(200)
        val safePhoto = photoUrl.trim().take(600)
        val batch = db.batch()
        batch.update(
            db.collection("users").document(uid),
            mapOf(
                "displayName" to safeName,
                "username" to safeHandle,
                "phoneNumber" to safePhone,
                "about" to safeAbout,
                "photoUrl" to safePhoto,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.update(
            db.collection("profiles").document(uid),
            mapOf(
                "displayName" to safeName,
                "username" to safeHandle,
                "about" to safeAbout,
                "photoUrl" to safePhoto,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
    }

    suspend fun updateUserDeviceAndLocation(
        deviceModel: String,
        androidVersion: String,
        appVersion: String,
        locationSharingEnabled: Boolean? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        locationLabel: String? = null,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users") {
        val uid = requireUid()
        val payload = mutableMapOf<String, Any>(
            "deviceModel" to deviceModel.take(120),
            "androidVersion" to androidVersion.take(40),
            "appVersion" to appVersion.take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        locationSharingEnabled?.let { payload["locationSharingEnabled"] = it }
        if (latitude != null && longitude != null) {
            payload["latitude"] = latitude.coerceIn(-90.0, 90.0)
            payload["longitude"] = longitude.coerceIn(-180.0, 180.0)
            payload["locationLabel"] = locationLabel.orEmpty().take(160)
            payload["locationUpdatedAt"] = FieldValue.serverTimestamp()
        }
        db.collection("users").document(uid).update(payload).await()
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "profiles") {
            val uid = requireUid()
            val ref = db.collection("profiles").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "onlineStatus" to if (online) OnlineStatus.ONLINE.name else OnlineStatus.OFFLINE.name,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }

    suspend fun updateAccountSettings(fields: Map<String, Any>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users") {
            val uid = requireUid()
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(payload).await()
        }

    suspend fun deleteAccountData(): Result<Unit> =
        runMutation(OperationType.DELETE, "users") {
            val uid = requireUid()
            val batch = db.batch()
            batch.delete(db.collection("users").document(uid))
            batch.delete(db.collection("profiles").document(uid))
            batch.commit().await()
            auth.currentUser?.delete()?.await()
        }

    // --- Chats ---

    suspend fun createOrGetDirectChat(peer: UserProfile, myName: String): Result<String> =
        runMutation(OperationType.CREATE, "chats") {
            val uid = requireUid()
            val sortedPair = listOf(uid, peer.userId).sorted()
            val chatId = "dm_${sortedPair[0].take(16)}_${sortedPair[1].take(16)}"
            val ref = db.collection("chats").document(chatId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "chatType" to ChatType.DIRECT.name,
                        "title" to peer.displayName.take(80).ifBlank { "Chat" },
                        "description" to peer.about.take(300),
                        "photoUrl" to peer.photoUrl.take(600),
                        "memberUids" to sortedPair.distinct(),
                        "adminUids" to sortedPair.distinct(),
                        "createdBy" to uid,
                        "lastMessageText" to "Started a conversation with ${peer.displayName}",
                        "lastMessageSenderId" to uid,
                        "lastMessageType" to MessageType.SYSTEM.name,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "typingUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                ensureChatPref(uid, chatId)
                sendSystemNotice(chatId, uid, myName, sortedPair.distinct(), "Messages are secured in your LeafChat space.")
            }
            chatId
        }

    suspend fun createSelfNotesChat(myName: String, myPhoto: String): Result<String> =
        runMutation(OperationType.CREATE, "chats") {
            val uid = requireUid()
            val chatId = "self_${uid.take(24)}"
            val ref = db.collection("chats").document(chatId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "chatType" to ChatType.DIRECT.name,
                        "title" to "$myName (You)".take(80),
                        "description" to "Message yourself for notes, links, and reminders.",
                        "photoUrl" to myPhoto.take(600),
                        "memberUids" to listOf(uid),
                        "adminUids" to listOf(uid),
                        "createdBy" to uid,
                        "lastMessageText" to "Personal notes space ready",
                        "lastMessageSenderId" to uid,
                        "lastMessageType" to MessageType.SYSTEM.name,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "typingUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                ensureChatPref(uid, chatId)
                sendSystemNotice(chatId, uid, myName, listOf(uid), "Welcome to your private LeafChat notes. Try pinning, starring, or locking this chat.")
            }
            chatId
        }

    suspend fun createGroupChat(
        title: String,
        description: String,
        memberUids: List<String>,
        creatorName: String,
    ): Result<String> = runMutation(OperationType.CREATE, "chats") {
        val uid = requireUid()
        val members = (memberUids + uid).distinct().take(50)
        val ref = db.collection("chats").document()
        ref.set(
            mapOf(
                "chatType" to ChatType.GROUP.name,
                "title" to title.trim().take(80).ifBlank { "New Group" },
                "description" to description.trim().take(300),
                "photoUrl" to "",
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "createdBy" to uid,
                "lastMessageText" to "$creatorName created the group",
                "lastMessageSenderId" to uid,
                "lastMessageType" to MessageType.SYSTEM.name,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "typingUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        ensureChatPref(uid, ref.id)
        sendSystemNotice(ref.id, uid, creatorName, members, "$creatorName created \"${title.trim().take(60)}\"")
        ref.id
    }

    private suspend fun sendSystemNotice(
        chatId: String,
        senderId: String,
        senderName: String,
        memberUids: List<String>,
        body: String,
    ) {
        val msgRef = db.collection("chats").document(chatId).collection("messages").document()
        msgRef.set(
            mapOf(
                "chatId" to chatId,
                "senderId" to senderId,
                "senderName" to senderName.take(80),
                "memberUids" to memberUids,
                "messageType" to MessageType.SYSTEM.name,
                "body" to body.take(4000),
                "forwarded" to false,
                "edited" to false,
                "deleted" to false,
                "pinned" to false,
                "reactions" to emptyMap<String, String>(),
                "readByUids" to listOf(senderId),
                "deliveredToUids" to listOf(senderId),
                "starredByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun sendMessage(
        chat: Chat,
        senderName: String,
        type: MessageType,
        body: String,
        mediaUrl: String = "",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyTo: ChatMessage? = null,
        forwarded: Boolean = false,
    ): Result<Unit> = runMutation(OperationType.CREATE, "chats/${chat.id}/messages") {
        val uid = requireUid()
        val safeBody = body.trim().take(4000)
        val preview = when (type) {
            MessageType.IMAGE -> "Photo" + if (safeBody.isNotBlank()) " · $safeBody" else ""
            MessageType.VIDEO -> "Video" + if (safeBody.isNotBlank()) " · $safeBody" else ""
            MessageType.DOCUMENT -> "Document: ${mediaLabel.ifBlank { "File" }}"
            MessageType.AUDIO -> "Audio: ${mediaLabel.ifBlank { "Clip" }}"
            MessageType.VOICE -> "Voice message (${durationSec}s)"
            MessageType.STICKER -> "Sticker $safeBody"
            MessageType.GIF -> "GIF · $safeBody"
            else -> safeBody
        }.take(500)

        val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
        val payload = mapOf(
            "chatId" to chat.id,
            "senderId" to uid,
            "senderName" to senderName.take(80).ifBlank { "User" },
            "memberUids" to chat.memberUids,
            "messageType" to type.name,
            "body" to safeBody,
            "mediaUrl" to mediaUrl.take(1000).ifBlank { null },
            "mediaLabel" to mediaLabel.take(160).ifBlank { null },
            "durationSec" to durationSec.coerceIn(0L, 7200L),
            "replyToId" to replyTo?.id?.take(128)?.ifBlank { null },
            "replyToSender" to replyTo?.senderName?.take(80)?.ifBlank { null },
            "replyToText" to replyTo?.body?.take(300)?.ifBlank { null },
            "forwarded" to forwarded,
            "edited" to false,
            "deleted" to false,
            "pinned" to false,
            "reactions" to emptyMap<String, String>(),
            "readByUids" to listOf(uid),
            "deliveredToUids" to listOf(uid),
            "starredByUids" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        val batch = db.batch()
        batch.set(msgRef, payload)
        batch.update(
            db.collection("chats").document(chat.id),
            mapOf(
                "lastMessageText" to preview,
                "lastMessageSenderId" to uid,
                "lastMessageType" to type.name,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
    }

    suspend fun editMessage(chatId: String, messageId: String, newBody: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/$chatId/messages/$messageId") {
            requireUid()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "body" to newBody.trim().take(4000),
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun deleteMessageForEveryone(chatId: String, messageId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/$chatId/messages/$messageId") {
            requireUid()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "body" to "This message was deleted",
                        "deleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/$chatId/messages/${message.id}") {
            val uid = requireUid()
            val updated = message.reactions.toMutableMap()
            if (updated[uid] == emoji) {
                updated.remove(uid)
            } else if (updated.size < 30 || updated.containsKey(uid)) {
                updated[uid] = emoji
            }
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/$chatId/messages/${message.id}") {
            val uid = requireUid()
            val updated = if (uid in message.starredByUids) {
                message.starredByUids - uid
            } else {
                (message.starredByUids + uid).distinct().take(50)
            }
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "starredByUids" to updated,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun togglePinMessage(chat: Chat, message: ChatMessage): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/${chat.id}") {
            requireUid()
            val isAlreadyPinned = chat.pinnedMessageId == message.id
            val batch = db.batch()
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "pinnedMessageId" to if (isAlreadyPinned) "" else message.id,
                    "pinnedMessageText" to if (isAlreadyPinned) "" else message.body.take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("chats").document(chat.id).collection("messages").document(message.id),
                mapOf(
                    "pinned" to !isAlreadyPinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
        }

    suspend fun markMessagesRead(chatId: String, messages: List<ChatMessage>): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/$chatId/messages") {
            val uid = requireUid()
            val unread = messages.filter { it.senderId != uid && uid !in it.readByUids }.take(20)
            if (unread.isNotEmpty()) {
                val batch = db.batch()
                unread.forEach { msg ->
                    val newRead = (msg.readByUids + uid).distinct().take(50)
                    val newDelivered = (msg.deliveredToUids + uid).distinct().take(50)
                    batch.update(
                        db.collection("chats").document(chatId).collection("messages").document(msg.id),
                        mapOf(
                            "readByUids" to newRead,
                            "deliveredToUids" to newDelivered,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
            updateChatPref(chatId, mapOf("unreadCount" to 0L))
        }

    suspend fun setTyping(chat: Chat, typing: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "chats/${chat.id}") {
            val uid = requireUid()
            val next = if (typing) {
                (chat.typingUids + uid).distinct().take(20)
            } else {
                chat.typingUids - uid
            }
            if (next != chat.typingUids) {
                db.collection("chats").document(chat.id).update(
                    mapOf(
                        "typingUids" to next,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }

    private suspend fun ensureChatPref(uid: String, chatId: String) {
        val ref = db.collection("users").document(uid).collection("chatPrefs").document(chatId)
        if (!ref.get().await().exists()) {
            ref.set(
                mapOf(
                    "archived" to false,
                    "muted" to false,
                    "locked" to false,
                    "pinned" to false,
                    "unreadCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun updateChatPref(chatId: String, updates: Map<String, Any>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/chatPrefs/$chatId") {
            val uid = requireUid()
            val ref = db.collection("users").document(uid).collection("chatPrefs").document(chatId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val payload = updates.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(payload).await()
            } else {
                val base = mutableMapOf<String, Any>(
                    "archived" to false,
                    "muted" to false,
                    "locked" to false,
                    "pinned" to false,
                    "unreadCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                base.putAll(updates)
                ref.set(base, SetOptions.merge()).await()
            }
        }

    suspend fun deleteChat(chatId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "chats/$chatId") {
            val uid = requireUid()
            db.collection("users").document(uid).collection("chatPrefs").document(chatId).delete().await()
            db.collection("chats").document(chatId).delete().await()
        }

    // --- Status Updates ---

    suspend fun postStatusUpdate(
        ownerName: String,
        ownerPhotoUrl: String,
        updateType: String,
        caption: String,
        bgHex: String,
        mediaUrl: String = "",
    ): Result<Unit> = runMutation(OperationType.CREATE, "updates") {
        val uid = requireUid()
        val payload = mapOf(
            "ownerId" to uid,
            "ownerName" to ownerName.take(80).ifBlank { "User" },
            "ownerPhotoUrl" to ownerPhotoUrl.take(600).ifBlank { null },
            "updateType" to updateType,
            "caption" to caption.trim().take(500),
            "backgroundColorHex" to bgHex.take(16),
            "mediaUrl" to mediaUrl.take(1000).ifBlank { null },
            "viewerUids" to emptyList<String>(),
            "publicStatus" to true,
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        db.collection("updates").document().set(payload).await()
    }

    suspend fun markUpdateViewed(update: StatusUpdate): Result<Unit> =
        runMutation(OperationType.UPDATE, "updates/${update.id}") {
            val uid = requireUid()
            if (uid !in update.viewerUids && update.viewerUids.size < 50) {
                db.collection("updates").document(update.id)
                    .update(mapOf("viewerUids" to (update.viewerUids + uid).distinct()))
                    .await()
            }
        }

    suspend fun deleteUpdate(updateId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "updates/$updateId") {
            requireUid()
            db.collection("updates").document(updateId).delete().await()
        }

    // --- Communities ---

    suspend fun createCommunity(
        name: String,
        description: String,
        iconEmoji: String,
        announcement: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "communities") {
        val uid = requireUid()
        db.collection("communities").document().set(
            mapOf(
                "name" to name.trim().take(80),
                "description" to description.trim().take(400),
                "iconEmoji" to iconEmoji.take(16).ifBlank { "🌿" },
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "channelCount" to 2L,
                "publicCommunity" to true,
                "latestAnnouncement" to announcement.trim().take(400).ifBlank { "Welcome to the community!" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun toggleJoinCommunity(community: Community): Result<Unit> =
        runMutation(OperationType.UPDATE, "communities/${community.id}") {
            val uid = requireUid()
            val updated = if (uid in community.memberUids) {
                (community.memberUids - uid).ifEmpty { listOf(community.ownerId) }
            } else {
                (community.memberUids + uid).distinct().take(50)
            }
            db.collection("communities").document(community.id)
                .update(
                    mapOf(
                        "memberUids" to updated,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    // --- Calls ---

    suspend fun logCall(
        peerId: String,
        peerName: String,
        peerPhotoUrl: String,
        callType: CallType,
        direction: CallDirection,
        durationSec: Long,
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/calls") {
        val uid = requireUid()
        val payload = mapOf(
            "peerId" to peerId.take(128),
            "peerName" to peerName.take(80).ifBlank { "Contact" },
            "peerPhotoUrl" to peerPhotoUrl.take(600).ifBlank { null },
            "callType" to callType.name,
            "direction" to direction.name,
            "durationSec" to durationSec.coerceIn(0L, 86400L),
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        db.collection("users").document(uid).collection("calls").document().set(payload).await()
    }

    suspend fun deleteCallLog(callId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/calls/$callId") {
            val uid = requireUid()
            db.collection("users").document(uid).collection("calls").document(callId).delete().await()
        }

    // --- Admin Panel (Protected by Firestore isAdmin() rules) ---

    suspend fun getAdminConfig(): Result<AdminConfig?> =
        runMutation(OperationType.GET, "admin_config/security") {
            requireUid()
            val snap = db.collection("admin_config").document("security").get().await()
            if (snap.exists()) snap.toObject(AdminConfig::class.java, estimate) else null
        }

    suspend fun saveAdminPasscode(passcode: String): Result<AdminConfig> =
        runMutation(OperationType.WRITE, "admin_config/security") {
            val uid = requireUid()
            require(passcode.length >= 6) { "Password must be at least 6 characters." }
            val salt = generateRandomSalt()
            val hash = hashSaltedPasscode(passcode, salt)
            db.collection("admin_config").document("security").set(
                mapOf(
                    "passcodeHash" to hash,
                    "passcodeSalt" to salt,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            AdminConfig(id = "security", passcodeHash = hash, passcodeSalt = salt, updatedBy = uid)
        }

    suspend fun fetchAllUsersForAdmin(): Result<List<UserAccount>> =
        runMutation(OperationType.LIST, "users") {
            requireUid()
            db.collection("users").get().await()
                .toObjects(UserAccount::class.java, estimate)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    suspend fun fetchAllChatsForAdmin(): Result<List<Chat>> =
        runMutation(OperationType.LIST, "chats") {
            requireUid()
            db.collection("chats").get().await()
                .toObjects(Chat::class.java, estimate)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    suspend fun adminUpdateUserStatus(
        targetUid: String,
        suspended: Boolean,
        adminNote: String,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$targetUid") {
        requireUid()
        db.collection("users").document(targetUid).update(
            mapOf(
                "suspended" to suspended,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun adminDeleteUserRecord(targetUid: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$targetUid") {
            requireUid()
            val batch = db.batch()
            batch.delete(db.collection("users").document(targetUid))
            batch.delete(db.collection("profiles").document(targetUid))
            batch.commit().await()
        }

    suspend fun adminDeleteCommunity(communityId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "communities/$communityId") {
            requireUid()
            db.collection("communities").document(communityId).delete().await()
        }

    private suspend fun <T> runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
