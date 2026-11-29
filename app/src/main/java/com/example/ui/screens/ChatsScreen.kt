package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectedFriend
import com.example.data.model.FriendRequest
import com.example.data.model.GroupInvite
import com.example.data.model.PublicProfile
import com.example.data.model.RandomChat
import com.example.data.model.RandomQueueEntry
import com.example.data.model.UiState
import com.example.data.model.UserPrivateProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveAccountLockCard
import com.example.ui.components.formatBubbleTime
import com.example.ui.components.formatFriendCount

@Composable
fun ChatsScreen(
    currentUserId: String,
    profile: UserPrivateProfile?,
    initialTab: Int = 0,
    randomQueueEntry: RandomQueueEntry?,
    randomHistory: List<RandomChat>,
    friendsState: UiState<List<ConnectedFriend>>,
    searchableProfiles: List<PublicProfile>,
    friendRequests: List<FriendRequest>,
    groupInvites: List<GroupInvite>,
    onStartRandomMatch: (preferredGender: String, topicFilter: String) -> Unit,
    onCancelRandomSearch: () -> Unit,
    onOpenRandomChat: (String) -> Unit,
    onClearRandomHistory: (String) -> Unit,
    onOpenDirectChat: (ConnectedFriend) -> Unit,
    onSendFriendRequest: (PublicProfile) -> Unit,
    onCancelFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (FriendRequest) -> Unit,
    onDeclineFriendRequest: (String) -> Unit,
    onAcceptGroupInvite: (GroupInvite) -> Unit,
    onRejectGroupInvite: (String) -> Unit,
    onUpdateFriendMeta: (friendUserId: String, nickname: String, tag: String) -> Unit,
    onOpenSaveAccount: () -> Unit,
    onOpenScanQr: () -> Unit,
    onFallbackToHome: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showInvitationsDialog by remember { mutableStateOf(false) }
    var showSpecificFilters by remember { mutableStateOf(false) }
    var preferredGender by remember { mutableStateOf("Any") }
    var topicFilter by remember { mutableStateOf("General") }
    var confirmClearChatId by remember { mutableStateOf<String?>(null) }
    var editingFriend by remember { mutableStateOf<ConnectedFriend?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var filterAge by remember { mutableStateOf("Any") }
    var filterGender by remember { mutableStateOf("Any") }

    val incomingFriendReqs = friendRequests.filter { it.toUserId == currentUserId && it.status == "pending" }
    val incomingGroupInvs = groupInvites.filter { it.toUserId == currentUserId && it.status == "pending" }
    val pendingBellCount = incomingFriendReqs.size + incomingGroupInvs.size

    if (showInvitationsDialog) {
        InvitationsSheetDialog(
            currentUserId = currentUserId,
            friendRequests = friendRequests,
            groupInvites = groupInvites,
            onAcceptFriend = onAcceptFriendRequest,
            onDeclineFriend = onDeclineFriendRequest,
            onCancelFriend = onCancelFriendRequest,
            onAcceptGroup = onAcceptGroupInvite,
            onRejectGroup = onRejectGroupInvite,
            onDismiss = { showInvitationsDialog = false }
        )
    }

    if (showSpecificFilters) {
        AlertDialog(
            onDismissRequest = { showSpecificFilters = false },
            title = { Text("Find Someone Specific") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Preferred Gender", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Any", "Female", "Male", "Non-binary").forEach { g ->
                            FilterChip(
                                selected = preferredGender == g,
                                onClick = { preferredGender = g },
                                label = { Text(g) }
                            )
                        }
                    }
                    Text("Conversation Topic", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("General", "Tech", "Music", "Late Night").forEach { t ->
                            FilterChip(
                                selected = topicFilter == t,
                                onClick = { topicFilter = t },
                                label = { Text(t) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showSpecificFilters = false
                    onStartRandomMatch(preferredGender, topicFilter)
                }) {
                    Text("Match Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpecificFilters = false }) { Text("Cancel") }
            }
        )
    }

    confirmClearChatId?.let { chatId ->
        AlertDialog(
            onDismissRequest = { confirmClearChatId = null },
            title = { Text("Clear Random Chat") },
            text = { Text("Delete this random chat from your 24-hour history?") },
            confirmButton = {
                Button(onClick = {
                    onClearRandomHistory(chatId)
                    confirmClearChatId = null
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearChatId = null }) { Text("Cancel") }
            }
        )
    }

    editingFriend?.let { friend ->
        var nickname by remember(friend) { mutableStateOf(friend.nickname) }
        var tag by remember(friend) { mutableStateOf(friend.tag) }
        AlertDialog(
            onDismissRequest = { editingFriend = null },
            title = { Text("Edit ${friend.friendDisplayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("Custom Nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text("Tag (e.g. College, Music)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFriendMeta(friend.friendUserId, nickname, tag)
                    editingFriend = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingFriend = null }) { Text("Cancel") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with Scan QR + Invitation Bell
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Chats",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenScanQr,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chats_scan_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = stringResource(R.string.cd_scan_qr),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showInvitationsDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chats_invitation_bell")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (pendingBellCount > 0) {
                                        Badge { Text(pendingBellCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = stringResource(R.string.cd_invitations),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // ONLY Random Chat & Connected Users
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tab_random_chat")
                    ) {
                        Text("Random Chat")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tab_connected_users")
                    ) {
                        Text("Connected Users")
                    }
                }
            }

            if (selectedTab == 0) {
                // RANDOM CHAT TAB
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        val isWaiting = randomQueueEntry?.status == "waiting"
                        val isMatched = randomQueueEntry?.status == "matched" && !randomQueueEntry.matchedChatId.isNullOrBlank()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isMatched -> "Match Found!"
                                        isWaiting -> "Searching for a Stranger..."
                                        else -> "Ready to Connect"
                                    },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Filter: $topicFilter • Partner: $preferredGender",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        when {
                            isMatched -> {
                                Button(
                                    onClick = { onOpenRandomChat(randomQueueEntry.matchedChatId) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Open Active Match")
                                }
                            }
                            isWaiting -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    Text("Waiting in live queue...", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = onCancelRandomSearch) {
                                        Text("Cancel")
                                    }
                                }
                            }
                            else -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onStartRandomMatch(preferredGender, topicFilter) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("start_random_match_button")
                                    ) {
                                        Text("Start Matching")
                                    }
                                    OutlinedButton(
                                        onClick = { showSpecificFilters = true },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Filters")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "24-Hour Random Chat History",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (randomHistory.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No random chats in the last 24 hours. Tap Start Matching above to connect with someone new.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(randomHistory, key = { it.id }) { chat ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenRandomChat(chat.id) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Anonymous Partner • ${chat.topicFilter}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Status: ${chat.status.replaceFirstChar { it.uppercase() }} • ${formatBubbleTime(chat.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { confirmClearChatId = chat.id }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history")
                                }
                            }
                        }
                    }
                }
            } else {
                // CONNECTED USERS TAB
                if (profile == null || !profile.hasSavedAccount) {
                    item {
                        SaveAccountLockCard(
                            featureName = "Connected Users",
                            onSaveAccount = onOpenSaveAccount,
                            onMaybeLater = onFallbackToHome
                        )
                    }
                } else {
                    // Friend list header + count badge (1-5, then 5+)
                    val friends = (friendsState as? UiState.Success)?.data ?: emptyList()
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Connected Friends",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${formatFriendCount(friends.size)} connected",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    when (friendsState) {
                        is UiState.Loading -> item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Loading connections...")
                                }
                            }
                        }
                        is UiState.Error -> item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(friendsState.message, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        is UiState.Success -> {
                            if (friends.isEmpty()) {
                                item {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "No connected users yet. Search people below or scan their QR code to send a friend request.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                items(friends, key = { it.friendUserId }) { friend ->
                                    val publicInfo = searchableProfiles.firstOrNull { it.userId == friend.friendUserId }
                                    val label = friend.nickname.ifBlank { friend.friendDisplayName }
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onOpenDirectChat(friend) }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            AvatarBadge(
                                                label = label,
                                                colorHex = friend.avatarColorHex,
                                                showOnlineDot = true,
                                                online = publicInfo?.online ?: false
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    if (friend.tag.isNotBlank()) {
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                                            shape = RoundedCornerShape(8.dp)
                                                        ) {
                                                            Text(
                                                                text = friend.tag,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                val statusLine = when {
                                                    friend.lastMessagePreview.isNotBlank() -> friend.lastMessagePreview
                                                    publicInfo?.online == true -> "Online now"
                                                    publicInfo?.showLastSeen == true && publicInfo.lastSeenAt != null ->
                                                        "Last seen ${formatBubbleTime(publicInfo.lastSeenAt)}"
                                                    else -> "@${friend.friendAnonymousId}"
                                                }
                                                Text(
                                                    text = statusLine,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            if (friend.unreadCount > 0L) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                            IconButton(onClick = { editingFriend = friend }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit nickname or tag")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Discover & Search Users (name, age, gender)
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Discover & Add Friends",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                label = { Text("Search by Anonymous ID or name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Any", "18-24", "25-34", "35+").forEach { a ->
                                    FilterChip(selected = filterAge == a, onClick = { filterAge = a }, label = { Text(a) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Any", "Female", "Male", "Non-binary").forEach { g ->
                                    FilterChip(selected = filterGender == g, onClick = { filterGender = g }, label = { Text(g) })
                                }
                            }
                        }
                    }

                    val blocked = profile.blockedUserIds
                    val friendIds = friends.map { it.friendUserId }.toSet()
                    val filteredPeople = searchableProfiles.filter { p ->
                        p.userId != currentUserId &&
                            p.userId !in blocked &&
                            p.userId !in friendIds &&
                            p.anonymousId.isNotBlank() &&
                            (searchQuery.isBlank() ||
                                p.anonymousId.contains(searchQuery, ignoreCase = true) ||
                                p.displayName.contains(searchQuery, ignoreCase = true)) &&
                            (filterAge == "Any" || p.ageGroup == filterAge) &&
                            (filterGender == "Any" || p.gender.equals(filterGender, ignoreCase = true))
                    }

                    if (filteredPeople.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No matching users right now. Try adjusting filters or scan a friend's QR code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredPeople, key = { it.userId }) { person ->
                            val outgoingReq = friendRequests.firstOrNull {
                                it.fromUserId == currentUserId && it.toUserId == person.userId && it.status == "pending"
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AvatarBadge(label = person.displayName, colorHex = person.avatarColorHex)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("@${person.anonymousId}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${person.ageGroup} • ${person.gender}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (outgoingReq != null) {
                                        OutlinedButton(onClick = { onCancelFriendRequest(outgoingReq.id) }) {
                                            Text("Request sent")
                                        }
                                    } else {
                                        Button(onClick = { onSendFriendRequest(person) }) {
                                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Add Friend")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InvitationsSheetDialog(
    currentUserId: String,
    friendRequests: List<FriendRequest>,
    groupInvites: List<GroupInvite>,
    onAcceptFriend: (FriendRequest) -> Unit,
    onDeclineFriend: (String) -> Unit,
    onCancelFriend: (String) -> Unit,
    onAcceptGroup: (GroupInvite) -> Unit,
    onRejectGroup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val incomingFriends = friendRequests.filter { it.toUserId == currentUserId && it.status == "pending" }
    val outgoingFriends = friendRequests.filter { it.fromUserId == currentUserId && it.status == "pending" }
    val incomingGroups = groupInvites.filter { it.toUserId == currentUserId && it.status == "pending" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invitations & Requests") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (incomingFriends.isEmpty() && outgoingFriends.isEmpty() && incomingGroups.isEmpty()) {
                    item {
                        Text(
                            text = "No pending friend requests or group invitations.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (incomingFriends.isNotEmpty()) {
                    item { Text("Friend Requests", style = MaterialTheme.typography.labelLarge) }
                    items(incomingFriends, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${req.fromDisplayName} (@${req.fromAnonymousId.ifBlank { "user" }})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onAcceptFriend(req) }, modifier = Modifier.weight(1f)) {
                                        Text("Accept")
                                    }
                                    OutlinedButton(onClick = { onDeclineFriend(req.id) }, modifier = Modifier.weight(1f)) {
                                        Text("Decline")
                                    }
                                }
                            }
                        }
                    }
                }

                if (incomingGroups.isNotEmpty()) {
                    item { Text("Group Invitations", style = MaterialTheme.typography.labelLarge) }
                    items(incomingGroups, key = { it.id }) { inv ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(inv.groupName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Invited by @${inv.fromAnonymousId.ifBlank { "member" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onAcceptGroup(inv) }, modifier = Modifier.weight(1f)) {
                                        Text("Accept")
                                    }
                                    OutlinedButton(onClick = { onRejectGroup(inv.id) }, modifier = Modifier.weight(1f)) {
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                    }
                }

                if (outgoingFriends.isNotEmpty()) {
                    item { Text("Sent Requests", style = MaterialTheme.typography.labelLarge) }
                    items(outgoingFriends, key = { it.id }) { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(req.toDisplayName, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onCancelFriend(req.id) }) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}
