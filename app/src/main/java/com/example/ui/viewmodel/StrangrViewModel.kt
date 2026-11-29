package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.festival.FestivalCatalog
import com.example.data.model.AdminAuditLog
import com.example.data.model.ChatMessage
import com.example.data.model.ConnectedFriend
import com.example.data.model.DirectChat
import com.example.data.model.FestivalThemeConfig
import com.example.data.model.FriendRequest
import com.example.data.model.GroupInvite
import com.example.data.model.GroupMember
import com.example.data.model.GroupMessage
import com.example.data.model.PrivateGroup
import com.example.data.model.PublicProfile
import com.example.data.model.RandomChat
import com.example.data.model.RandomQueueEntry
import com.example.data.model.SafetyReport
import com.example.data.model.TopicMessage
import com.example.data.model.TopicRoom
import com.example.data.model.UiState
import com.example.data.model.UserPrivateProfile
import com.example.data.preferences.DevicePreferencesRepository
import com.example.data.preferences.LocalDevicePrefs
import com.example.data.preferences.ThemeMode
import com.example.data.repository.AdminAndFestivalRepository
import com.example.data.repository.AuthProfileRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.GroupRepository
import com.example.ui.theme.ActiveFestivalTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class StrangrViewModel(
    private val currentUserId: String,
    private val authProfileRepo: AuthProfileRepository,
    private val chatRepo: ChatRepository,
    private val groupRepo: GroupRepository,
    private val adminRepo: AdminAndFestivalRepository,
    private val prefsRepo: DevicePreferencesRepository
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _previewFestivalId = MutableStateFlow<String?>(null)
    val previewFestivalId = _previewFestivalId.asStateFlow()

    val isAdmin: Boolean = adminRepo.isCurrentUserAdmin()

    val devicePrefs: StateFlow<LocalDevicePrefs> = prefsRepo.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LocalDevicePrefs())

    val profileState: StateFlow<UiState<UserPrivateProfile?>> = authProfileRepo
        .observePrivateProfile(currentUserId)
        .toUiStateFlow("observePrivateProfile")

    val searchableProfiles: StateFlow<List<PublicProfile>> = authProfileRepo
        .observeSearchableProfiles()
        .catch { unwrapAndLog("observeSearchableProfiles", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val randomQueueEntry: StateFlow<RandomQueueEntry?> = chatRepo
        .observeRandomQueueEntry(currentUserId)
        .catch { unwrapAndLog("observeRandomQueue", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val randomHistory: StateFlow<List<RandomChat>> = chatRepo
        .observeMyRandomChats(currentUserId)
        .catch { unwrapAndLog("observeRandomChats", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val topicRoomsState: StateFlow<UiState<List<TopicRoom>>> = chatRepo
        .observeTopicRooms()
        .toUiStateFlow("observeTopicRooms")

    val connectedFriendsState: StateFlow<UiState<List<ConnectedFriend>>> = groupRepo
        .observeConnectedFriends(currentUserId)
        .toUiStateFlow("observeConnectedFriends")

    val friendRequests: StateFlow<List<FriendRequest>> = groupRepo
        .observeFriendRequests(currentUserId)
        .catch { unwrapAndLog("observeFriendRequests", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val privateGroupsState: StateFlow<UiState<List<PrivateGroup>>> = groupRepo
        .observePrivateGroups(currentUserId)
        .toUiStateFlow("observePrivateGroups")

    val groupInvites: StateFlow<List<GroupInvite>> = groupRepo
        .observeGroupInvites(currentUserId)
        .catch { unwrapAndLog("observeGroupInvites", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val festivalConfig: StateFlow<FestivalThemeConfig?> = adminRepo
        .observeFestivalThemeConfig()
        .catch { unwrapAndLog("observeFestivalConfig", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeFestivalTheme: StateFlow<ActiveFestivalTheme?> = combine(
        festivalConfig,
        _previewFestivalId
    ) { config, previewId ->
        FestivalCatalog.resolveActiveFestival(config, previewId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val reports: StateFlow<List<SafetyReport>> = adminRepo
        .observeReports(currentUserId, isAdmin)
        .catch { unwrapAndLog("observeReports", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val auditLogs: StateFlow<List<AdminAuditLog>> = if (isAdmin) {
        adminRepo.observeAuditLogs()
            .catch { unwrapAndLog("observeAuditLogs", it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow<List<AdminAuditLog>>(emptyList()).asStateFlow()
    }

    // Active conversation selectors
    private val _activeRandomChatId = MutableStateFlow<String?>(null)
    val activeRandomChat: StateFlow<RandomChat?> = _activeRandomChatId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else chatRepo.observeRandomChat(id)
        }
        .catch { unwrapAndLog("observeRandomChat", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeRandomMessages: StateFlow<List<ChatMessage>> = _activeRandomChatId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else chatRepo.observeRandomMessages(id, currentUserId)
        }
        .catch { unwrapAndLog("observeRandomMessages", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _activeTopicRoomId = MutableStateFlow<String?>(null)
    val activeTopicMessages: StateFlow<List<TopicMessage>> = _activeTopicRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else chatRepo.observeTopicMessages(id)
        }
        .catch { unwrapAndLog("observeTopicMessages", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _activeDirectChatId = MutableStateFlow<String?>(null)
    val activeDirectChat: StateFlow<DirectChat?> = _activeDirectChatId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else chatRepo.observeDirectChat(id)
        }
        .catch { unwrapAndLog("observeDirectChat", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeDirectMessages: StateFlow<List<ChatMessage>> = _activeDirectChatId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else chatRepo.observeDirectMessages(id, currentUserId)
        }
        .catch { unwrapAndLog("observeDirectMessages", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _activeGroupId = MutableStateFlow<String?>(null)
    val activePrivateGroup: StateFlow<PrivateGroup?> = _activeGroupId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else groupRepo.observePrivateGroup(id)
        }
        .catch { unwrapAndLog("observePrivateGroup", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeGroupMembers: StateFlow<List<GroupMember>> = _activeGroupId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else groupRepo.observeGroupMembers(id, currentUserId)
        }
        .catch { unwrapAndLog("observeGroupMembers", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeGroupMessages: StateFlow<List<GroupMessage>> = _activeGroupId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else groupRepo.observeGroupMessages(id, currentUserId)
        }
        .catch { unwrapAndLog("observeGroupMessages", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            val fallbackName = Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Strangr Guest"
            authProfileRepo.ensureUserProfile(currentUserId, fallbackName)
            chatRepo.ensureDefaultTopicRooms(currentUserId)
        }
    }

    fun uid(): String = currentUserId

    private fun currentProfileOrNull(): UserPrivateProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun myAlias(): String {
        val p = currentProfileOrNull()
        return p?.anonymousId?.takeIf { it.isNotBlank() }
            ?: p?.displayName?.takeIf { it.isNotBlank() }
            ?: "Guest_${currentUserId.take(5)}"
    }

    fun selectRandomChat(chatId: String?) { _activeRandomChatId.value = chatId }
    fun selectTopicRoom(roomId: String?) { _activeTopicRoomId.value = roomId }
    fun selectDirectChat(chatId: String?) { _activeDirectChatId.value = chatId }
    fun selectPrivateGroup(groupId: String?) { _activeGroupId.value = groupId }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun completeTour() {
        viewModelScope.launch {
            prefsRepo.setTourDismissed(true)
            authProfileRepo.markTourCompleted(currentUserId)
        }
    }

    fun setPreviewFestival(festivalId: String?) {
        _previewFestivalId.value = festivalId
    }

    suspend fun checkAnonymousIdAvailable(rawId: String): Result<Boolean> =
        authProfileRepo.checkAnonymousIdAvailable(rawId)

    fun saveAnonymousId(rawId: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            val prev = currentProfileOrNull()?.anonymousId ?: ""
            authProfileRepo.saveAnonymousId(currentUserId, rawId, prev)
                .onSuccess {
                    _toastEvents.tryEmit("Account saved as @$rawId")
                    onSaved()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save Anonymous ID") }
        }
    }

    fun updateSettingsAndProfile(
        displayName: String,
        bio: String,
        ageGroup: String,
        gender: String,
        showLastSeen: Boolean,
        searchable: Boolean,
        notificationsEnabled: Boolean,
        soundEffectsEnabled: Boolean,
        reducedMotion: Boolean
    ) {
        viewModelScope.launch {
            authProfileRepo.updateProfileAndSettings(
                currentUserId, displayName, bio, ageGroup, gender,
                showLastSeen, searchable, notificationsEnabled, soundEffectsEnabled, reducedMotion
            ).onSuccess {
                _toastEvents.tryEmit("Settings saved")
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Failed to update settings")
            }
        }
    }

    fun startRandomMatch(preferredGender: String, topicFilter: String) {
        viewModelScope.launch {
            val p = currentProfileOrNull()
            chatRepo.startRandomMatch(
                userId = currentUserId,
                alias = myAlias(),
                gender = p?.gender ?: "Any",
                preferredGender = preferredGender,
                topicFilter = topicFilter,
                blockedIds = p?.blockedUserIds ?: emptyList()
            ).onSuccess { chatId ->
                if (chatId != null) {
                    _activeRandomChatId.value = chatId
                }
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Matchmaking error")
            }
        }
    }

    fun cancelRandomSearch() {
        viewModelScope.launch { chatRepo.cancelRandomQueue(currentUserId) }
    }

    fun endRandomChat(chatId: String) {
        viewModelScope.launch {
            chatRepo.endRandomChat(chatId)
            _activeRandomChatId.value = null
        }
    }

    fun clearRandomHistory(chatId: String) {
        viewModelScope.launch {
            chatRepo.clearRandomChatHistory(currentUserId, chatId)
                .onSuccess { _toastEvents.tryEmit("Random chat cleared") }
        }
    }

    fun sendRandomMessage(
        chat: RandomChat,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ) {
        viewModelScope.launch {
            chatRepo.sendRandomMessage(
                chat.id, chat.participantUids, myAlias(), text,
                messageType, mediaLabel, durationSec, replyToId, replyPreview
            )
        }
    }

    fun createTopicRoom(title: String, description: String, category: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            chatRepo.createTopicRoom(title, description, category)
                .onSuccess { onCreated(it) }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Could not create room") }
        }
    }

    fun joinOrLeaveTopicRoom(roomId: String, delta: Long) {
        viewModelScope.launch { chatRepo.updateTopicRoomMemberCount(roomId, delta) }
    }

    fun sendTopicMessage(
        roomId: String,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ) {
        viewModelScope.launch {
            chatRepo.sendTopicMessage(
                roomId, myAlias(), text, messageType, mediaLabel, durationSec, replyToId, replyPreview
            )
        }
    }

    fun reactToTopicMessage(roomId: String, messageId: String, emoji: String) {
        viewModelScope.launch { chatRepo.reactToTopicMessage(roomId, messageId, emoji) }
    }

    fun sendFriendRequest(target: PublicProfile) {
        viewModelScope.launch {
            val p = currentProfileOrNull()
            groupRepo.sendFriendRequest(
                fromUserId = currentUserId,
                fromAnonymousId = p?.anonymousId ?: "",
                fromDisplayName = myAlias(),
                target = target
            ).onSuccess {
                _toastEvents.tryEmit("Friend request sent")
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Failed to send request")
            }
        }
    }

    fun cancelFriendRequest(requestId: String) {
        viewModelScope.launch { groupRepo.cancelFriendRequest(requestId) }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            val color = currentProfileOrNull()?.avatarColorHex ?: "#7768EE"
            groupRepo.acceptFriendRequest(request, color)
                .onSuccess { _toastEvents.tryEmit("Connected with ${request.fromDisplayName}") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to accept request") }
        }
    }

    fun declineFriendRequest(requestId: String) {
        viewModelScope.launch { groupRepo.declineFriendRequest(requestId) }
    }

    fun updateFriendMeta(friendUserId: String, nickname: String, tag: String) {
        viewModelScope.launch {
            groupRepo.updateFriendNicknameAndTag(currentUserId, friendUserId, nickname, tag)
                .onSuccess { _toastEvents.tryEmit("Updated contact details") }
        }
    }

    fun clearFriendUnread(friendUserId: String) {
        viewModelScope.launch { groupRepo.clearFriendUnread(currentUserId, friendUserId) }
    }

    fun sendDirectMessage(
        chat: DirectChat,
        friendUserId: String,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ) {
        viewModelScope.launch {
            chatRepo.sendDirectMessage(
                chat.id, chat.participantUids, friendUserId, myAlias(),
                text, messageType, mediaLabel, durationSec, replyToId, replyPreview
            )
        }
    }

    fun reactToDirectMessage(chatId: String, messageId: String, emoji: String) {
        viewModelScope.launch { chatRepo.reactToDirectMessage(chatId, messageId, emoji) }
    }

    fun clearDirectChatHistory(chatId: String) {
        viewModelScope.launch {
            chatRepo.clearDirectChatForUser(chatId, currentUserId)
                .onSuccess { _toastEvents.tryEmit("Chat history cleared") }
        }
    }

    fun updateDirectCallState(chatId: String, status: String, type: String) {
        viewModelScope.launch {
            chatRepo.updateDirectCallState(chatId, status, type, currentUserId)
        }
    }

    fun createPrivateGroup(name: String, description: String, disappearingHours: Long, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val p = currentProfileOrNull()
            groupRepo.createPrivateGroup(
                name = name,
                description = description,
                makerAnonymousId = p?.anonymousId ?: "",
                makerDisplayName = myAlias(),
                disappearingHours = disappearingHours
            ).onSuccess {
                _toastEvents.tryEmit("Group created")
                onCreated(it)
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Failed to create group")
            }
        }
    }

    fun sendGroupInvite(group: PrivateGroup, targetUser: PublicProfile) {
        viewModelScope.launch {
            val p = currentProfileOrNull()
            groupRepo.sendGroupInvite(group, p?.anonymousId ?: myAlias(), targetUser)
                .onSuccess { _toastEvents.tryEmit("Invitation sent to ${targetUser.displayName}") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Could not invite user") }
        }
    }

    fun acceptGroupInvite(invite: GroupInvite) {
        viewModelScope.launch {
            val p = currentProfileOrNull()
            groupRepo.acceptGroupInvite(invite, p?.anonymousId ?: "", myAlias())
                .onSuccess { _toastEvents.tryEmit("Joined ${invite.groupName}") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to join group") }
        }
    }

    fun rejectGroupInvite(inviteId: String) {
        viewModelScope.launch { groupRepo.rejectGroupInvite(inviteId) }
    }

    fun sendGroupMessage(
        group: PrivateGroup,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ) {
        viewModelScope.launch {
            groupRepo.sendGroupMessage(
                group, myAlias(), text, messageType, mediaLabel, durationSec, replyToId, replyPreview
            ).onFailure { _toastEvents.tryEmit(it.message ?: "Failed to send message") }
        }
    }

    fun reactToGroupMessage(groupId: String, messageId: String, emoji: String) {
        viewModelScope.launch { groupRepo.reactToGroupMessage(groupId, messageId, emoji) }
    }

    fun toggleGroupMute(group: PrivateGroup) {
        viewModelScope.launch { groupRepo.toggleGroupMute(group, currentUserId) }
    }

    fun updateGroupDetails(groupId: String, name: String, description: String, adminsOnly: Boolean, disappearingHours: Long) {
        viewModelScope.launch {
            groupRepo.updateGroupDetailsAndPermissions(groupId, name, description, adminsOnly, disappearingHours)
                .onSuccess { _toastEvents.tryEmit("Group settings saved") }
        }
    }

    fun toggleGroupAdmin(group: PrivateGroup, targetUid: String) {
        viewModelScope.launch {
            groupRepo.toggleMemberAdmin(group, targetUid)
                .onFailure { _toastEvents.tryEmit(it.message ?: "Action failed") }
        }
    }

    fun removeGroupMember(group: PrivateGroup, targetUid: String) {
        viewModelScope.launch {
            groupRepo.removeGroupMember(group, targetUid)
                .onSuccess { _toastEvents.tryEmit("Member removed") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Cannot remove member") }
        }
    }

    fun leaveGroup(group: PrivateGroup, onLeft: () -> Unit) {
        viewModelScope.launch {
            groupRepo.leaveGroup(group, currentUserId)
                .onSuccess {
                    _toastEvents.tryEmit("Left group")
                    onLeft()
                }
        }
    }

    fun blockUser(targetUid: String) {
        viewModelScope.launch {
            val current = currentProfileOrNull()?.blockedUserIds ?: emptyList()
            authProfileRepo.blockOrUnblockUser(currentUserId, current, targetUid, true)
                .onSuccess { _toastEvents.tryEmit("User blocked") }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            val current = currentProfileOrNull()?.blockedUserIds ?: emptyList()
            authProfileRepo.blockOrUnblockUser(currentUserId, current, targetUid, false)
                .onSuccess { _toastEvents.tryEmit("User unblocked") }
        }
    }

    fun submitReport(targetUserId: String, targetLabel: String, contextType: String, contextId: String, reason: String) {
        viewModelScope.launch {
            adminRepo.submitReport(targetUserId, targetLabel, contextType, contextId, reason)
                .onSuccess { _toastEvents.tryEmit("Report submitted for moderation") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to submit report") }
        }
    }

    fun resolveReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            adminRepo.resolveReport(reportId, status, note)
                .onSuccess { _toastEvents.tryEmit("Report updated") }
        }
    }

    fun saveFestivalThemeConfig(config: FestivalThemeConfig) {
        viewModelScope.launch {
            adminRepo.saveFestivalThemeConfig(config)
                .onSuccess {
                    _previewFestivalId.value = null
                    _toastEvents.tryEmit("Festival theme saved globally")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save theme") }
        }
    }

    suspend fun resolveQrAnonymousId(scannedValue: String): Result<PublicProfile?> =
        authProfileRepo.resolveProfileByAnonymousId(scannedValue)

    private fun <T> Flow<T>.toUiStateFlow(opName: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error in $opName", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load data"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun unwrapAndLog(opName: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error in $opName", firestoreError ?: error)
    }

    companion object {
        private const val TAG = "StrangrVM"
        private const val STOP_TIMEOUT_MS = 5000L

        fun factory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StrangrViewModel(
                    currentUserId = currentUserId,
                    authProfileRepo = AuthProfileRepository(db),
                    chatRepo = ChatRepository(db),
                    groupRepo = GroupRepository(db),
                    adminRepo = AdminAndFestivalRepository(db),
                    prefsRepo = DevicePreferencesRepository(app)
                )
            }
        }
    }
}
