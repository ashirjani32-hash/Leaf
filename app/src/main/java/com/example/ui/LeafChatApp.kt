package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CallDirection
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.LeafChatRepository
import com.example.data.MessageType
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.components.LeafAvatar
import com.example.ui.components.LeafEmptyState
import com.example.BuildConfig
import com.example.location.LocationHelper
import com.example.ui.screens.ActiveCallDialog
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CallsTabScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.CommunitiesTabScreen
import com.example.ui.screens.ForwardMessageDialog
import com.example.ui.screens.LockedChatsScreen
import com.example.ui.screens.NewChatDialog
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpdatesTabScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.LeafChatTheme
import com.example.ui.theme.LeafTheme
import com.example.ui.viewmodel.LeafChatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CHATS("Chats", Icons.Filled.Chat, Icons.Outlined.Chat),
    UPDATES("Updates", Icons.Filled.Update, Icons.Outlined.Update),
    COMMUNITIES("Communities", Icons.Filled.Groups, Icons.Outlined.Groups),
    CALLS("Calls", Icons.Filled.Call, Icons.Outlined.Call),
}

private data class ActiveCallState(
    val peerId: String,
    val peerName: String,
    val peerPhotoUrl: String,
    val callType: CallType,
)

@Composable
fun LeafChatApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    if (currentUser == null) {
        LeafChatTheme {
            WelcomeAuthScreen(onAuthSuccess = {})
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedLeafChat(user = user)
        }
    }
}

@Composable
private fun AuthenticatedLeafChat(user: FirebaseUser) {
    val viewModel: LeafChatViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                LeafChatViewModel(
                    repository = LeafChatRepository(db),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    googleDisplayName = user.displayName.orEmpty(),
                    googlePhotoUrl = user.photoUrl?.toString().orEmpty(),
                )
            }
        }
    )

    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val account = (accountState as? UiState.Success)?.data
    val isDark = when (account?.resolvedThemeMode() ?: ThemeMode.SYSTEM) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    // Re-check chat lock timeout on resume
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkVaultTimeout()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LeafChatTheme(darkTheme = isDark) {
        when (val state = accountState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    LeafEmptyState(
                        icon = Icons.Filled.Lock,
                        title = "Unable to load account",
                        subtitle = state.message,
                    )
                }
            }
            is UiState.Success -> {
                val acc = state.data
                if (acc == null || !acc.onboardingComplete) {
                    OnboardingFlowScreen(
                        initialDisplayName = user.displayName.orEmpty(),
                        initialEmail = user.email.orEmpty(),
                        initialPhotoUrl = user.photoUrl?.toString().orEmpty(),
                        onComplete = { name, handle, phone, about, photo ->
                            viewModel.completeOnboarding(
                                displayName = name,
                                username = handle,
                                phoneNumber = phone,
                                about = about,
                                photoUrl = photo,
                                termsAccepted = true,
                                deviceModel = LocationHelper.deviceModel(),
                                androidVersion = LocationHelper.androidVersion(),
                                appVersion = BuildConfig.VERSION_NAME,
                            )
                        },
                    )
                } else {
                    MainWorkspaceScreen(
                        viewModel = viewModel,
                        account = acc,
                        isDarkTheme = isDark,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspaceScreen(
    viewModel: LeafChatViewModel,
    account: com.example.data.UserAccount,
    isDarkTheme: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val chatItems by viewModel.chatItems.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val updatesState by viewModel.updatesState.collectAsStateWithLifecycle()
    val communitiesState by viewModel.communitiesState.collectAsStateWithLifecycle()
    val callsState by viewModel.callsState.collectAsStateWithLifecycle()
    val filter by viewModel.chatFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.lockedVaultUnlocked.collectAsStateWithLifecycle()
    val secretRevealed by viewModel.secretCodeRevealed.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(MainTab.CHATS) }
    var showSettings by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showLockedVault by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var forwardCandidate by remember { mutableStateOf<ChatMessage?>(null) }
    var activeCall by remember { mutableStateOf<ActiveCallState?>(null) }

    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val adminConfig by viewModel.adminConfig.collectAsStateWithLifecycle()
    val adminConfigLoaded by viewModel.adminConfigLoaded.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminChats by viewModel.adminChats.collectAsStateWithLifecycle()
    val adminLoading by viewModel.adminLoading.collectAsStateWithLifecycle()
    val adminError by viewModel.adminError.collectAsStateWithLifecycle()

    val cameraStatusPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.postImageStatus("Shared a photo", uri.toString())
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraStatusPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            cameraStatusPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showAdminPanel) {
        val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
        val updates = (updatesState as? UiState.Success)?.data.orEmpty()
        val communities = (communitiesState as? UiState.Success)?.data.orEmpty()
        AdminPanelScreen(
            isAuthorizedAdminEmail = viewModel.isCurrentUserAdmin(),
            adminConfig = adminConfig,
            configLoaded = adminConfigLoaded,
            isUnlocked = adminUnlocked,
            isLoading = adminLoading,
            errorMessage = adminError,
            users = adminUsers,
            profiles = profiles,
            chats = adminChats,
            updates = updates,
            communities = communities,
            onLoadConfig = { viewModel.loadAdminConfig() },
            onSetupPasscode = { viewModel.setupAdminPasscode(it) },
            onVerifyPasscode = { viewModel.verifyAdminPasscode(it) },
            onLockPanel = { viewModel.lockAdminPanel() },
            onRefresh = { viewModel.refreshAdminDashboard() },
            onToggleSuspend = { uid, suspended, note -> viewModel.adminToggleSuspend(uid, suspended, note) },
            onDeleteUser = { uid -> viewModel.adminDeleteUser(uid) },
            onDeleteChat = { cid -> viewModel.adminDeleteChat(cid) },
            onDeleteUpdate = { uid -> viewModel.deleteUpdate(uid) },
            onDeleteCommunity = { cid -> viewModel.adminDeleteCommunity(cid) },
            onBack = {
                viewModel.lockAdminPanel()
                showAdminPanel = false
            },
        )
        return
    }

    if (showSettings) {
        SettingsScreen(
            account = account,
            fallbackName = viewModel.googleDisplayName,
            fallbackEmail = viewModel.currentUserEmail,
            fallbackPhoto = viewModel.googlePhotoUrl,
            isAdminAccount = viewModel.isCurrentUserAdmin(),
            onUpdateProfile = { name, handle, phone, about, photo ->
                viewModel.updateProfile(name, handle, phone, about, photo)
            },
            onUpdateLocationSharing = { enabled, lat, lon, label ->
                viewModel.saveLocationSharing(
                    deviceModel = LocationHelper.deviceModel(),
                    androidVersion = LocationHelper.androidVersion(),
                    appVersion = BuildConfig.VERSION_NAME,
                    enabled = enabled,
                    latitude = lat,
                    longitude = lon,
                    label = label,
                )
            },
            onChangeTheme = { viewModel.setThemeMode(it) },
            onOpenLockedVault = {
                showSettings = false
                showLockedVault = true
            },
            onOpenAdminPanel = {
                showSettings = false
                showAdminPanel = true
            },
            onSignOut = {
                signOutUser(credentialManager, scope)
            },
            onDeleteAccount = {
                viewModel.deleteAccount { signOutUser(credentialManager, scope) }
            },
            onBack = { showSettings = false },
        )
        return
    }

    if (showLockedVault) {
        val lockedItems = remember(chatItems) { chatItems.filter { it.pref.locked } }
        LockedChatsScreen(
            currentUserId = viewModel.currentUserId,
            account = account,
            lockedChats = lockedItems,
            isUnlocked = vaultUnlocked,
            onUnlockSuccess = { viewModel.unlockVault() },
            onLockAgain = { viewModel.lockVault() },
            onOpenChat = { item ->
                viewModel.touchVaultSession()
                viewModel.selectChat(item.chat.id)
                showLockedVault = false
            },
            onUnlockChat = { chatId -> viewModel.toggleChatPref(chatId, "locked", false) },
            onUpdateLockSettings = { bio, hide, timeout, code ->
                viewModel.updateLockSettings(
                    biometricEnabled = bio,
                    hideLockedNotifications = hide,
                    lockTimeoutSeconds = timeout,
                    newSecretCode = code,
                )
            },
            onBack = { showLockedVault = false },
            onToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
        )
        return
    }

    val selectedChatItem = chatItems.firstOrNull { it.chat.id == selectedChatId }
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        if (!isWideScreen && selectedChatItem != null) {
            ChatDetailScreen(
                chatItem = selectedChatItem,
                messages = activeMessages,
                currentUserId = viewModel.currentUserId,
                isDarkTheme = isDarkTheme,
                showBackButton = true,
                onBack = { viewModel.selectChat(null) },
                onSendMessage = { type, body, mediaUrl, label, dur, reply ->
                    viewModel.sendMessage(selectedChatItem.chat, type, body, mediaUrl, label, dur, reply)
                },
                onEditMessage = { id, body -> viewModel.editMessage(selectedChatItem.chat.id, id, body) },
                onDeleteMessage = { id -> viewModel.deleteMessage(selectedChatItem.chat.id, id) },
                onReactMessage = { msg, emoji -> viewModel.reactToMessage(selectedChatItem.chat.id, msg, emoji) },
                onToggleStar = { msg -> viewModel.toggleStar(selectedChatItem.chat.id, msg) },
                onTogglePin = { msg -> viewModel.togglePinMessage(selectedChatItem.chat, msg) },
                onForwardRequest = { msg -> forwardCandidate = msg },
                onMarkRead = { msgs -> viewModel.markRead(selectedChatItem.chat.id, msgs) },
                onTypingChange = { typing -> viewModel.setTyping(selectedChatItem.chat, typing) },
                onToggleMute = { viewModel.toggleChatPref(selectedChatItem.chat.id, "muted", !selectedChatItem.pref.muted) },
                onToggleLock = {
                    val locking = !selectedChatItem.pref.locked
                    viewModel.toggleChatPref(selectedChatItem.chat.id, "locked", locking)
                    if (locking) viewModel.selectChat(null)
                },
                onStartCall = { type ->
                    activeCall = ActiveCallState(
                        peerId = selectedChatItem.chat.peerUid(viewModel.currentUserId),
                        peerName = selectedChatItem.displayTitle,
                        peerPhotoUrl = selectedChatItem.displayPhotoUrl,
                        callType = type,
                    )
                },
                onToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = LeafTheme.extraColors.headerContainer,
                            titleContentColor = LeafTheme.extraColors.onHeaderContainer,
                        ),
                        title = {
                            Text(
                                text = when (activeTab) {
                                    MainTab.CHATS -> stringResource(R.string.app_name)
                                    MainTab.UPDATES -> "Updates"
                                    MainTab.COMMUNITIES -> "Communities"
                                    MainTab.CALLS -> "Calls"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        actions = {
                            IconButton(onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    cameraStatusPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = "Camera")
                            }
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("profile_settings_button"),
                            ) {
                                LeafAvatar(
                                    name = account.displayName,
                                    photoUrl = account.photoUrl,
                                    size = 30.dp,
                                )
                            }
                            Box {
                                IconButton(onClick = { showTopMenu = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                                }
                                DropdownMenu(
                                    expanded = showTopMenu,
                                    onDismissRequest = { showTopMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("New chat") },
                                        onClick = { showTopMenu = false; showNewChatDialog = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Locked chats") },
                                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                        onClick = { showTopMenu = false; showLockedVault = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                        onClick = { showTopMenu = false; showSettings = true },
                                    )
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = LeafTheme.extraColors.navIndicator,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (activeTab == MainTab.CHATS) {
                        FloatingActionButton(
                            onClick = { showNewChatDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("new_chat_fab"),
                        ) {
                            Icon(Icons.Filled.AddComment, contentDescription = "New chat")
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isWideScreen) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }

                    val listModifier = if (isWideScreen && activeTab == MainTab.CHATS) {
                        Modifier.width(360.dp).fillMaxHeight()
                    } else {
                        Modifier.weight(1f).fillMaxHeight()
                    }

                    Box(modifier = listModifier) {
                        when (activeTab) {
                            MainTab.CHATS -> ChatsTabScreen(
                                currentUserId = viewModel.currentUserId,
                                chatItems = chatItems,
                                selectedChatId = selectedChatId,
                                filter = filter,
                                searchQuery = searchQuery,
                                secretCodeRevealed = secretRevealed,
                                hideLockedNotifications = account.hideLockedNotifications,
                                onFilterChange = { viewModel.setChatFilter(it) },
                                onSearchChange = { viewModel.setSearchQuery(it) },
                                onChatClick = { viewModel.selectChat(it.chat.id) },
                                onOpenLockedVault = { showLockedVault = true },
                                onStartSelfNotes = { viewModel.openSelfNotesChat {} },
                                onTogglePin = { id, v -> viewModel.toggleChatPref(id, "pinned", v) },
                                onToggleMute = { id, v -> viewModel.toggleChatPref(id, "muted", v) },
                                onToggleArchive = { id, v -> viewModel.toggleChatPref(id, "archived", v) },
                                onToggleLock = { id, v -> viewModel.toggleChatPref(id, "locked", v) },
                                onDeleteChat = { id -> viewModel.deleteChat(id) },
                            )
                            MainTab.UPDATES -> UpdatesTabScreen(
                                currentUserId = viewModel.currentUserId,
                                myName = account.displayName,
                                myPhotoUrl = account.photoUrl,
                                updatesState = updatesState,
                                onPostTextStatus = { caption, bg -> viewModel.postTextStatus(caption, bg) },
                                onPostImageStatus = { caption, uri -> viewModel.postImageStatus(caption, uri) },
                                onMarkViewed = { viewModel.markUpdateViewed(it) },
                                onDeleteUpdate = { viewModel.deleteUpdate(it) },
                            )
                            MainTab.COMMUNITIES -> CommunitiesTabScreen(
                                currentUserId = viewModel.currentUserId,
                                communitiesState = communitiesState,
                                onCreateCommunity = { n, d, e, a -> viewModel.createCommunity(n, d, e, a) },
                                onToggleJoin = { viewModel.toggleJoinCommunity(it) },
                            )
                            MainTab.CALLS -> CallsTabScreen(
                                callsState = callsState,
                                onRedial = { call ->
                                    activeCall = ActiveCallState(
                                        peerId = call.peerId,
                                        peerName = call.peerName,
                                        peerPhotoUrl = call.peerPhotoUrl,
                                        callType = call.resolvedCallType(),
                                    )
                                },
                                onDeleteCall = { id -> viewModel.deleteCall(id) },
                            )
                        }
                    }

                    if (isWideScreen && activeTab == MainTab.CHATS) {
                        VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            if (selectedChatItem != null) {
                                ChatDetailScreen(
                                    chatItem = selectedChatItem,
                                    messages = activeMessages,
                                    currentUserId = viewModel.currentUserId,
                                    isDarkTheme = isDarkTheme,
                                    showBackButton = false,
                                    onBack = { viewModel.selectChat(null) },
                                    onSendMessage = { type, body, mediaUrl, label, dur, reply ->
                                        viewModel.sendMessage(selectedChatItem.chat, type, body, mediaUrl, label, dur, reply)
                                    },
                                    onEditMessage = { id, body -> viewModel.editMessage(selectedChatItem.chat.id, id, body) },
                                    onDeleteMessage = { id -> viewModel.deleteMessage(selectedChatItem.chat.id, id) },
                                    onReactMessage = { msg, emoji -> viewModel.reactToMessage(selectedChatItem.chat.id, msg, emoji) },
                                    onToggleStar = { msg -> viewModel.toggleStar(selectedChatItem.chat.id, msg) },
                                    onTogglePin = { msg -> viewModel.togglePinMessage(selectedChatItem.chat, msg) },
                                    onForwardRequest = { msg -> forwardCandidate = msg },
                                    onMarkRead = { msgs -> viewModel.markRead(selectedChatItem.chat.id, msgs) },
                                    onTypingChange = { typing -> viewModel.setTyping(selectedChatItem.chat, typing) },
                                    onToggleMute = { viewModel.toggleChatPref(selectedChatItem.chat.id, "muted", !selectedChatItem.pref.muted) },
                                    onToggleLock = {
                                        val locking = !selectedChatItem.pref.locked
                                        viewModel.toggleChatPref(selectedChatItem.chat.id, "locked", locking)
                                        if (locking) viewModel.selectChat(null)
                                    },
                                    onStartCall = { type ->
                                        activeCall = ActiveCallState(
                                            peerId = selectedChatItem.chat.peerUid(viewModel.currentUserId),
                                            peerName = selectedChatItem.displayTitle,
                                            peerPhotoUrl = selectedChatItem.displayPhotoUrl,
                                            callType = type,
                                        )
                                    },
                                    onToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                )
                            } else {
                                LeafEmptyState(
                                    icon = Icons.Filled.Chat,
                                    title = "LeafChat for Tablet & Desktop",
                                    subtitle = "Select a conversation from the list to view messages.",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        NewChatDialog(
            currentUserId = viewModel.currentUserId,
            profiles = profiles,
            onStartSelfNotes = { viewModel.openSelfNotesChat {} },
            onSelectPeer = { peer -> viewModel.openOrCreateDirectChat(peer) {} },
            onCreateGroup = { title, desc, members -> viewModel.createGroup(title, desc, members) {} },
            onDismiss = { showNewChatDialog = false },
        )
    }

    forwardCandidate?.let { msg ->
        ForwardMessageDialog(
            chats = chatItems,
            onSelectChat = { target -> viewModel.forwardMessage(target.chat, msg) },
            onDismiss = { forwardCandidate = null },
        )
    }

    activeCall?.let { call ->
        ActiveCallDialog(
            peerName = call.peerName,
            peerPhotoUrl = call.peerPhotoUrl,
            callType = call.callType,
            onEndCall = { durationSec ->
                viewModel.logCall(
                    peerId = call.peerId,
                    peerName = call.peerName,
                    peerPhotoUrl = call.peerPhotoUrl,
                    callType = call.callType,
                    direction = CallDirection.OUTGOING,
                    durationSec = durationSec,
                )
                activeCall = null
            },
        )
    }
}
