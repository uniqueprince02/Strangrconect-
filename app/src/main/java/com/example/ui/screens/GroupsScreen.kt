package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FriendRequest
import com.example.data.model.GroupInvite
import com.example.data.model.PrivateGroup
import com.example.data.model.TopicRoom
import com.example.data.model.UiState
import com.example.data.model.UserPrivateProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveAccountLockCard

@Composable
fun GroupsScreen(
    currentUserId: String,
    profile: UserPrivateProfile?,
    initialTab: Int = 0,
    topicRoomsState: UiState<List<TopicRoom>>,
    privateGroupsState: UiState<List<PrivateGroup>>,
    friendRequests: List<FriendRequest>,
    groupInvites: List<GroupInvite>,
    onOpenTopicRoom: (TopicRoom) -> Unit,
    onCreateTopicRoom: (title: String, desc: String, category: String) -> Unit,
    onOpenPrivateGroup: (PrivateGroup) -> Unit,
    onCreatePrivateGroup: (name: String, desc: String, disappearingHours: Long) -> Unit,
    onAcceptFriendRequest: (FriendRequest) -> Unit,
    onDeclineFriendRequest: (String) -> Unit,
    onCancelFriendRequest: (String) -> Unit,
    onAcceptGroupInvite: (GroupInvite) -> Unit,
    onRejectGroupInvite: (String) -> Unit,
    onOpenSaveAccount: () -> Unit,
    onFallbackToHome: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showInvitationsDialog by remember { mutableStateOf(false) }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    val pendingFriends = friendRequests.filter { it.toUserId == currentUserId && it.status == "pending" }
    val pendingInvites = groupInvites.filter { it.toUserId == currentUserId && it.status == "pending" }
    val totalPending = pendingFriends.size + pendingInvites.size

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

    if (showCreateRoomDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Community") }
        AlertDialog(
            onDismissRequest = { showCreateRoomDialog = false },
            title = { Text("Create Topic Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Room Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTopicRoom(title, desc, category)
                        showCreateRoomDialog = false
                    },
                    enabled = title.trim().length >= 2 && desc.trim().length >= 2
                ) { Text("Create Room") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRoomDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateGroupDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var disappearingHours by remember { mutableLongStateOf(0L) }
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("Create Private Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_group_name_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Disappearing Messages", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0L to "Off", 24L to "24h", 168L to "7d").forEach { (hrs, label) ->
                            FilterChip(
                                selected = disappearingHours == hrs,
                                onClick = { disappearingHours = hrs },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePrivateGroup(name, desc, disappearingHours)
                        showCreateGroupDialog = false
                    },
                    enabled = name.trim().length >= 2,
                    modifier = Modifier.testTag("confirm_create_group_button")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text("Cancel") }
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
            // Header with Invitation Bell
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Groups",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = { showInvitationsDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("groups_invitation_bell")
                    ) {
                        BadgedBox(
                            badge = {
                                if (totalPending > 0) {
                                    Badge { Text(totalPending.toString()) }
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

            // ONLY Topic Rooms & Private Groups
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tab_topic_rooms")
                    ) {
                        Text("Topic Rooms")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tab_private_groups")
                    ) {
                        Text("Private Groups")
                    }
                }
            }

            if (selectedTab == 0) {
                // TOPIC ROOMS TAB
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Topic Room messages automatically expire after 7 days.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = { showCreateRoomDialog = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Room")
                            }
                        }
                    }
                }

                when (topicRoomsState) {
                    is UiState.Loading -> item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Loading Topic Rooms...")
                            }
                        }
                    }
                    is UiState.Error -> item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(topicRoomsState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    is UiState.Success -> {
                        val rooms = topicRoomsState.data
                        if (rooms.isEmpty()) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No topic rooms yet. Create one above to get started!")
                                }
                            }
                        } else {
                            items(rooms, key = { it.id }) { room ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenTopicRoom(room) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AvatarBadge(label = room.title, colorHex = "#7768EE")
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(room.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = room.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "${room.category} • ${room.memberCount} members",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // PRIVATE GROUPS TAB
                if (profile == null || !profile.hasSavedAccount) {
                    item {
                        SaveAccountLockCard(
                            featureName = "Private Groups",
                            onSaveAccount = onOpenSaveAccount,
                            onMaybeLater = onFallbackToHome
                        )
                    }
                } else {
                    item {
                        Button(
                            onClick = { showCreateGroupDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_private_group_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Create Private Group")
                        }
                    }

                    if (pendingInvites.isNotEmpty()) {
                        item {
                            Text("Pending Group Invitations", style = MaterialTheme.typography.titleMedium)
                        }
                        items(pendingInvites, key = { it.id }) { invite ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(invite.groupName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Invited by @${invite.fromAnonymousId.ifBlank { "member" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onAcceptGroupInvite(invite) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) { Text("Accept") }
                                    OutlinedButton(
                                        onClick = { onRejectGroupInvite(invite.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }

                    when (privateGroupsState) {
                        is UiState.Loading -> item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Loading Private Groups...")
                                }
                            }
                        }
                        is UiState.Error -> item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(privateGroupsState.message, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        is UiState.Success -> {
                            val groups = privateGroupsState.data
                            if (groups.isEmpty()) {
                                item {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "No private groups yet. Create one above or accept an invitation to start a WhatsApp-style group chat.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                items(groups, key = { it.id }) { group ->
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onOpenPrivateGroup(group) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            AvatarBadge(label = group.name, colorHex = "#5647C9")
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = group.lastMessage.ifBlank { "${group.memberUids.size} members" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Text(
                                                    text = "${group.memberUids.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }
}
