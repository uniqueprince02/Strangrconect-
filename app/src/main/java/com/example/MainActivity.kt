package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.UiState
import com.example.data.preferences.ThemeMode
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AppTourDialog
import com.example.ui.components.SaveAccountDialog
import com.example.ui.components.StrangrGlassBackground
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyQrCodeScreen
import com.example.ui.screens.PrivateGroupChatScreen
import com.example.ui.screens.RandomChatScreen
import com.example.ui.screens.ScanQrScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TopicRoomScreen
import com.example.ui.theme.LocalStrangrGlass
import com.example.ui.theme.StrangrConnectTheme
import com.example.ui.viewmodel.StrangrViewModel
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val CHATS = "chats"
    const val GROUPS = "groups"
    const val SETTINGS = "settings"
    const val RANDOM_CHAT = "random_chat/{chatId}"
    const val DIRECT_CHAT = "direct_chat/{chatId}/{friendId}"
    const val TOPIC_ROOM = "topic_room/{roomId}"
    const val PRIVATE_GROUP = "private_group/{groupId}"
    const val MY_QR = "my_qr"
    const val SCAN_QR = "scan_qr"
    const val ADMIN_PANEL = "admin_panel"

    fun randomChat(chatId: String) = "random_chat/$chatId"
    fun directChat(chatId: String, friendId: String) = "direct_chat/$chatId/$friendId"
    fun topicRoom(roomId: String) = "topic_room/$roomId"
    fun privateGroup(groupId: String) = "private_group/$groupId"
}

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)

        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            if (currentUser == null) {
                StrangrConnectTheme {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            } else {
                val uid = currentUser!!.uid
                key(uid) {
                    val vm: StrangrViewModel = viewModel(
                        key = uid,
                        factory = StrangrViewModel.factory(uid)
                    )
                    StrangrConnectApp(viewModel = vm)
                }
            }
        }
    }
}

@Composable
private fun StrangrConnectApp(viewModel: StrangrViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val devicePrefs by viewModel.devicePrefs.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val searchableProfiles by viewModel.searchableProfiles.collectAsStateWithLifecycle()
    val randomQueueEntry by viewModel.randomQueueEntry.collectAsStateWithLifecycle()
    val randomHistory by viewModel.randomHistory.collectAsStateWithLifecycle()
    val topicRoomsState by viewModel.topicRoomsState.collectAsStateWithLifecycle()
    val friendsState by viewModel.connectedFriendsState.collectAsStateWithLifecycle()
    val friendRequests by viewModel.friendRequests.collectAsStateWithLifecycle()
    val privateGroupsState by viewModel.privateGroupsState.collectAsStateWithLifecycle()
    val groupInvites by viewModel.groupInvites.collectAsStateWithLifecycle()
    val activeFestivalTheme by viewModel.activeFestivalTheme.collectAsStateWithLifecycle()
    val festivalConfig by viewModel.festivalConfig.collectAsStateWithLifecycle()
    val previewFestivalId by viewModel.previewFestivalId.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

    val activeRandomChat by viewModel.activeRandomChat.collectAsStateWithLifecycle()
    val activeRandomMessages by viewModel.activeRandomMessages.collectAsStateWithLifecycle()
    val activeTopicMessages by viewModel.activeTopicMessages.collectAsStateWithLifecycle()
    val activeDirectChat by viewModel.activeDirectChat.collectAsStateWithLifecycle()
    val activeDirectMessages by viewModel.activeDirectMessages.collectAsStateWithLifecycle()
    val activePrivateGroup by viewModel.activePrivateGroup.collectAsStateWithLifecycle()
    val activeGroupMembers by viewModel.activeGroupMembers.collectAsStateWithLifecycle()
    val activeGroupMessages by viewModel.activeGroupMessages.collectAsStateWithLifecycle()

    var showSaveAccountDialog by remember { mutableStateOf(false) }
    var showTourDialog by remember { mutableStateOf(false) }
    var chatsInitialTab by remember { mutableIntStateOf(0) }
    var groupsInitialTab by remember { mutableIntStateOf(0) }
    var lastAutoNavigatedMatchId by remember { mutableStateOf<String?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Automatically enter newly matched random chat once
    LaunchedEffect(randomQueueEntry?.status, randomQueueEntry?.matchedChatId) {
        val entry = randomQueueEntry
        if (entry?.status == "matched" &&
            entry.matchedChatId.isNotBlank() &&
            entry.matchedChatId != lastAutoNavigatedMatchId
        ) {
            lastAutoNavigatedMatchId = entry.matchedChatId
            viewModel.selectRandomChat(entry.matchedChatId)
            navController.navigate(Routes.randomChat(entry.matchedChatId)) {
                launchSingleTop = true
            }
        }
    }

    val darkTheme = when (devicePrefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val tabs = remember {
        listOf(
            TopLevelTab(Routes.HOME, R.string.nav_home, Icons.Rounded.Home, "nav_home"),
            TopLevelTab(Routes.CHATS, R.string.nav_chats, Icons.Rounded.ChatBubble, "nav_chats"),
            TopLevelTab(Routes.GROUPS, R.string.nav_groups, Icons.Rounded.Groups, "nav_groups"),
            TopLevelTab(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, "nav_settings")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val isTopLevelRoute = tabs.any { it.route == currentRoute }

    // Double-back exit confirmation when at root Home tab; other root tabs go to Home first
    BackHandler(enabled = isTopLevelRoute) {
        if (currentRoute != Routes.HOME) {
            navController.navigate(Routes.HOME) {
                popUpTo(Routes.HOME) { inclusive = false }
                launchSingleTop = true
            }
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs < 2000L) {
                activity?.finish()
            } else {
                lastBackPressMs = now
                scope.launch {
                    snackbarHostState.showSnackbar("Press back again to exit Strangr Connect")
                }
            }
        }
    }

    StrangrConnectTheme(
        darkTheme = darkTheme,
        activeFestival = activeFestivalTheme,
        reducedMotion = profile?.reducedMotion == true
    ) {
        val glass = LocalStrangrGlass.current

        if (showSaveAccountDialog) {
            SaveAccountDialog(
                currentAnonymousId = profile?.anonymousId ?: "",
                onCheckAvailability = { raw -> viewModel.checkAnonymousIdAvailable(raw) },
                onSave = { rawId -> viewModel.saveAnonymousId(rawId) {} },
                onDismiss = { showSaveAccountDialog = false }
            )
        }

        if (showTourDialog) {
            AppTourDialog(
                onComplete = {
                    showTourDialog = false
                    viewModel.completeTour()
                }
            )
        }

        StrangrGlassBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 840.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && isTopLevelRoute) {
                        NavigationRail(
                            containerColor = glass.glassSurface.copy(alpha = 0.88f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = if (isTopLevelRoute) {
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        } else {
                            WindowInsets(0, 0, 0, 0)
                        },
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useRail && isTopLevelRoute) {
                                NavigationBar(
                                    containerColor = glass.glassSurface.copy(alpha = 0.92f),
                                    tonalElevation = 0.dp
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(Routes.HOME) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        profileState = profileState,
                                        onOpenRandomChat = {
                                            chatsInitialTab = 0
                                            navController.navigate(Routes.CHATS) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                            }
                                        },
                                        onOpenTopicRooms = {
                                            groupsInitialTab = 0
                                            navController.navigate(Routes.GROUPS) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                            }
                                        },
                                        onOpenSaveAccount = { showSaveAccountDialog = true },
                                        onStartTour = { showTourDialog = true }
                                    )
                                }

                                composable(Routes.CHATS) {
                                    ChatsScreen(
                                        currentUserId = viewModel.uid(),
                                        profile = profile,
                                        initialTab = chatsInitialTab,
                                        randomQueueEntry = randomQueueEntry,
                                        randomHistory = randomHistory,
                                        friendsState = friendsState,
                                        searchableProfiles = searchableProfiles,
                                        friendRequests = friendRequests,
                                        groupInvites = groupInvites,
                                        onStartRandomMatch = { prefGender, topic ->
                                            viewModel.startRandomMatch(prefGender, topic)
                                        },
                                        onCancelRandomSearch = { viewModel.cancelRandomSearch() },
                                        onOpenRandomChat = { chatId ->
                                            viewModel.selectRandomChat(chatId)
                                            navController.navigate(Routes.randomChat(chatId))
                                        },
                                        onClearRandomHistory = { chatId ->
                                            viewModel.clearRandomHistory(chatId)
                                        },
                                        onOpenDirectChat = { friend ->
                                            viewModel.clearFriendUnread(friend.friendUserId)
                                            viewModel.selectDirectChat(friend.chatId)
                                            navController.navigate(Routes.directChat(friend.chatId, friend.friendUserId))
                                        },
                                        onSendFriendRequest = { target -> viewModel.sendFriendRequest(target) },
                                        onCancelFriendRequest = { reqId -> viewModel.cancelFriendRequest(reqId) },
                                        onAcceptFriendRequest = { req -> viewModel.acceptFriendRequest(req) },
                                        onDeclineFriendRequest = { reqId -> viewModel.declineFriendRequest(reqId) },
                                        onAcceptGroupInvite = { inv -> viewModel.acceptGroupInvite(inv) },
                                        onRejectGroupInvite = { invId -> viewModel.rejectGroupInvite(invId) },
                                        onUpdateFriendMeta = { fUid, nick, tag ->
                                            viewModel.updateFriendMeta(fUid, nick, tag)
                                        },
                                        onOpenSaveAccount = { showSaveAccountDialog = true },
                                        onOpenScanQr = { navController.navigate(Routes.SCAN_QR) },
                                        onFallbackToHome = {
                                            navController.navigate(Routes.HOME) {
                                                popUpTo(Routes.HOME) { inclusive = false }
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }

                                composable(Routes.GROUPS) {
                                    GroupsScreen(
                                        currentUserId = viewModel.uid(),
                                        profile = profile,
                                        initialTab = groupsInitialTab,
                                        topicRoomsState = topicRoomsState,
                                        privateGroupsState = privateGroupsState,
                                        friendRequests = friendRequests,
                                        groupInvites = groupInvites,
                                        onOpenTopicRoom = { room ->
                                            viewModel.selectTopicRoom(room.id)
                                            navController.navigate(Routes.topicRoom(room.id))
                                        },
                                        onCreateTopicRoom = { title, desc, cat ->
                                            viewModel.createTopicRoom(title, desc, cat) { roomId ->
                                                viewModel.selectTopicRoom(roomId)
                                                navController.navigate(Routes.topicRoom(roomId))
                                            }
                                        },
                                        onOpenPrivateGroup = { group ->
                                            viewModel.selectPrivateGroup(group.id)
                                            navController.navigate(Routes.privateGroup(group.id))
                                        },
                                        onCreatePrivateGroup = { name, desc, hrs ->
                                            viewModel.createPrivateGroup(name, desc, hrs) { groupId ->
                                                viewModel.selectPrivateGroup(groupId)
                                                navController.navigate(Routes.privateGroup(groupId))
                                            }
                                        },
                                        onAcceptFriendRequest = { req -> viewModel.acceptFriendRequest(req) },
                                        onDeclineFriendRequest = { reqId -> viewModel.declineFriendRequest(reqId) },
                                        onCancelFriendRequest = { reqId -> viewModel.cancelFriendRequest(reqId) },
                                        onAcceptGroupInvite = { inv -> viewModel.acceptGroupInvite(inv) },
                                        onRejectGroupInvite = { invId -> viewModel.rejectGroupInvite(invId) },
                                        onOpenSaveAccount = { showSaveAccountDialog = true },
                                        onFallbackToHome = {
                                            navController.navigate(Routes.HOME) {
                                                popUpTo(Routes.HOME) { inclusive = false }
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    SettingsScreen(
                                        profile = profile,
                                        themeMode = devicePrefs.themeMode,
                                        isAdmin = viewModel.isAdmin,
                                        reports = reports,
                                        onChangeThemeMode = { mode -> viewModel.setThemeMode(mode) },
                                        onOpenSaveAccount = { showSaveAccountDialog = true },
                                        onOpenMyQr = { navController.navigate(Routes.MY_QR) },
                                        onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) },
                                        onSaveProfileSettings = { name, bio, age, gender, lastSeen, searchable, notif, sound, reduced ->
                                            viewModel.updateSettingsAndProfile(
                                                name, bio, age, gender, lastSeen, searchable, notif, sound, reduced
                                            )
                                        },
                                        onUnblockUser = { targetUid -> viewModel.unblockUser(targetUid) }
                                    )
                                }

                                composable(
                                    route = Routes.RANDOM_CHAT,
                                    arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                                ) { backEntry ->
                                    val chatId = backEntry.arguments?.getString("chatId").orEmpty()
                                    LaunchedEffect(chatId) { viewModel.selectRandomChat(chatId) }
                                    RandomChatScreen(
                                        currentUserId = viewModel.uid(),
                                        chat = activeRandomChat,
                                        messages = activeRandomMessages,
                                        onSendMessage = { c, txt, t, lbl, sec, rId, rPrev ->
                                            viewModel.sendRandomMessage(c, txt, t, lbl, sec, rId, rPrev)
                                        },
                                        onEndChat = { id ->
                                            viewModel.endRandomChat(id)
                                            navController.popBackStack()
                                        },
                                        onNextMatch = { id ->
                                            viewModel.endRandomChat(id)
                                            viewModel.startRandomMatch("Any", activeRandomChat?.topicFilter ?: "General")
                                            navController.popBackStack()
                                        },
                                        onBlockPartner = { pUid -> viewModel.blockUser(pUid) },
                                        onReportPartner = { pUid, reason ->
                                            viewModel.submitReport(pUid, "Anonymous Partner", "random_chat", chatId, reason)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = Routes.DIRECT_CHAT,
                                    arguments = listOf(
                                        navArgument("chatId") { type = NavType.StringType },
                                        navArgument("friendId") { type = NavType.StringType }
                                    )
                                ) { backEntry ->
                                    val chatId = backEntry.arguments?.getString("chatId").orEmpty()
                                    val friendId = backEntry.arguments?.getString("friendId").orEmpty()
                                    LaunchedEffect(chatId) {
                                        viewModel.selectDirectChat(chatId)
                                        if (friendId.isNotBlank()) viewModel.clearFriendUnread(friendId)
                                    }
                                    val friends = (friendsState as? UiState.Success)?.data ?: emptyList()
                                    val friend = friends.firstOrNull { it.friendUserId == friendId }
                                    DirectChatScreen(
                                        currentUserId = viewModel.uid(),
                                        friend = friend,
                                        friendUserId = friendId,
                                        chat = activeDirectChat,
                                        messages = activeDirectMessages,
                                        onSendMessage = { c, fUid, txt, t, lbl, sec, rId, rPrev ->
                                            viewModel.sendDirectMessage(c, fUid, txt, t, lbl, sec, rId, rPrev)
                                        },
                                        onReactMessage = { cId, mId, emoji ->
                                            viewModel.reactToDirectMessage(cId, mId, emoji)
                                        },
                                        onClearHistory = { cId -> viewModel.clearDirectChatHistory(cId) },
                                        onUpdateCallState = { cId, st, tp ->
                                            viewModel.updateDirectCallState(cId, st, tp)
                                        },
                                        onBlockFriend = { fUid -> viewModel.blockUser(fUid) },
                                        onReportFriend = { fUid, lbl, reason ->
                                            viewModel.submitReport(fUid, lbl, "direct_chat", chatId, reason)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = Routes.TOPIC_ROOM,
                                    arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                                ) { backEntry ->
                                    val roomId = backEntry.arguments?.getString("roomId").orEmpty()
                                    LaunchedEffect(roomId) { viewModel.selectTopicRoom(roomId) }
                                    val rooms = (topicRoomsState as? UiState.Success)?.data ?: emptyList()
                                    val room = rooms.firstOrNull { it.id == roomId }
                                    TopicRoomScreen(
                                        currentUserId = viewModel.uid(),
                                        room = room,
                                        messages = activeTopicMessages,
                                        onJoinOrLeave = { id, delta -> viewModel.joinOrLeaveTopicRoom(id, delta) },
                                        onSendMessage = { rId, txt, t, lbl, sec, repId, repPrev ->
                                            viewModel.sendTopicMessage(rId, txt, t, lbl, sec, repId, repPrev)
                                        },
                                        onReactMessage = { rId, mId, emoji ->
                                            viewModel.reactToTopicMessage(rId, mId, emoji)
                                        },
                                        onReportMessage = { tUid, lbl, reason ->
                                            viewModel.submitReport(tUid, lbl, "topic_room", roomId, reason)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = Routes.PRIVATE_GROUP,
                                    arguments = listOf(navArgument("groupId") { type = NavType.StringType })
                                ) { backEntry ->
                                    val groupId = backEntry.arguments?.getString("groupId").orEmpty()
                                    LaunchedEffect(groupId) { viewModel.selectPrivateGroup(groupId) }
                                    PrivateGroupChatScreen(
                                        currentUserId = viewModel.uid(),
                                        group = activePrivateGroup,
                                        members = activeGroupMembers,
                                        messages = activeGroupMessages,
                                        searchableProfiles = searchableProfiles,
                                        onSendMessage = { g, txt, t, lbl, sec, rId, rPrev ->
                                            viewModel.sendGroupMessage(g, txt, t, lbl, sec, rId, rPrev)
                                        },
                                        onReactMessage = { gId, mId, emoji ->
                                            viewModel.reactToGroupMessage(gId, mId, emoji)
                                        },
                                        onSendInvite = { g, target -> viewModel.sendGroupInvite(g, target) },
                                        onToggleMute = { g -> viewModel.toggleGroupMute(g) },
                                        onUpdateDetails = { gId, n, d, ao, hrs ->
                                            viewModel.updateGroupDetails(gId, n, d, ao, hrs)
                                        },
                                        onToggleAdmin = { g, tUid -> viewModel.toggleGroupAdmin(g, tUid) },
                                        onRemoveMember = { g, tUid -> viewModel.removeGroupMember(g, tUid) },
                                        onLeaveGroup = { g ->
                                            viewModel.leaveGroup(g) { navController.popBackStack() }
                                        },
                                        onReportMessage = { tUid, lbl, reason ->
                                            viewModel.submitReport(tUid, lbl, "private_group", groupId, reason)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.MY_QR) {
                                    MyQrCodeScreen(
                                        profile = profile,
                                        onOpenSaveAccount = { showSaveAccountDialog = true },
                                        onOpenScanner = { navController.navigate(Routes.SCAN_QR) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.SCAN_QR) {
                                    ScanQrScreen(
                                        onResolveAnonymousId = { raw -> viewModel.resolveQrAnonymousId(raw) },
                                        onSendFriendRequest = { target -> viewModel.sendFriendRequest(target) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.ADMIN_PANEL) {
                                    AdminPanelScreen(
                                        festivalConfig = festivalConfig,
                                        previewFestivalId = previewFestivalId,
                                        reports = reports,
                                        auditLogs = auditLogs,
                                        onPreviewFestival = { id -> viewModel.setPreviewFestival(id) },
                                        onSaveFestivalConfig = { cfg -> viewModel.saveFestivalThemeConfig(cfg) },
                                        onResolveReport = { rId, st, note ->
                                            viewModel.resolveReport(rId, st, note)
                                        },
                                        onBack = {
                                            viewModel.setPreviewFestival(null)
                                            navController.popBackStack()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
