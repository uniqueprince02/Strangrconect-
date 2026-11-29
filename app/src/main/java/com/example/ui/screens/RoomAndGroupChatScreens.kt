package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GroupMember
import com.example.data.model.GroupMessage
import com.example.data.model.PrivateGroup
import com.example.data.model.PublicProfile
import com.example.data.model.TopicMessage
import com.example.data.model.TopicRoom
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.GlassCard
import com.example.ui.components.MessageComposer
import com.example.ui.components.ReportDialog
import com.example.ui.theme.DangerRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicRoomScreen(
    currentUserId: String,
    room: TopicRoom?,
    messages: List<TopicMessage>,
    onJoinOrLeave: (roomId: String, delta: Long) -> Unit,
    onSendMessage: (roomId: String, text: String, type: String, mediaLabel: String, durationSec: Long, replyToId: String, replyPreview: String) -> Unit,
    onReactMessage: (roomId: String, messageId: String, emoji: String) -> Unit,
    onReportMessage: (targetUid: String, label: String, reason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val roomId = room?.id
    val listState = rememberLazyListState()
    var replyTarget by remember { mutableStateOf<TopicMessage?>(null) }
    var reportTarget by remember { mutableStateOf<TopicMessage?>(null) }

    DisposableEffect(roomId) {
        if (roomId != null) onJoinOrLeave(roomId, 1L)
        onDispose {
            if (roomId != null) onJoinOrLeave(roomId, -1L)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    reportTarget?.let { target ->
        ReportDialog(
            targetLabel = target.senderAlias,
            onSubmit = { reason ->
                onReportMessage(target.senderId, target.senderAlias, reason)
                reportTarget = null
            },
            onDismiss = { reportTarget = null }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(room?.title ?: "Topic Room", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${room?.category ?: "Community"} • 7-day auto-expiry",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        senderName = msg.senderAlias,
                        text = msg.text,
                        messageType = msg.messageType,
                        mediaLabel = msg.mediaLabel,
                        durationSec = msg.durationSec,
                        replyPreview = msg.replyPreview,
                        reactionEmoji = msg.reactionEmoji,
                        timestamp = msg.createdAt,
                        isMine = msg.senderId == currentUserId,
                        showSenderName = true,
                        onReply = { replyTarget = msg },
                        onReact = { emoji -> room?.let { onReactMessage(it.id, msg.id, emoji) } },
                        onReport = if (msg.senderId != currentUserId) {
                            { reportTarget = msg }
                        } else null
                    )
                }
            }

            if (room != null) {
                MessageComposer(
                    replyPreview = replyTarget?.text?.ifBlank { replyTarget?.mediaLabel },
                    onClearReply = { replyTarget = null },
                    onSendText = { txt ->
                        val r = replyTarget
                        onSendMessage(room.id, txt, "text", "", 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendAttachment = { type, label ->
                        val r = replyTarget
                        onSendMessage(room.id, "", type, label, 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendVoice = { sec, path ->
                        val r = replyTarget
                        onSendMessage(room.id, "", "voice", path, sec, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateGroupChatScreen(
    currentUserId: String,
    group: PrivateGroup?,
    members: List<GroupMember>,
    messages: List<GroupMessage>,
    searchableProfiles: List<PublicProfile>,
    onSendMessage: (group: PrivateGroup, text: String, type: String, mediaLabel: String, durationSec: Long, replyToId: String, replyPreview: String) -> Unit,
    onReactMessage: (groupId: String, messageId: String, emoji: String) -> Unit,
    onSendInvite: (group: PrivateGroup, target: PublicProfile) -> Unit,
    onToggleMute: (group: PrivateGroup) -> Unit,
    onUpdateDetails: (groupId: String, name: String, desc: String, adminsOnly: Boolean, disappearingHours: Long) -> Unit,
    onToggleAdmin: (group: PrivateGroup, targetUid: String) -> Unit,
    onRemoveMember: (group: PrivateGroup, targetUid: String) -> Unit,
    onLeaveGroup: (group: PrivateGroup) -> Unit,
    onReportMessage: (targetUid: String, label: String, reason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var replyTarget by remember { mutableStateOf<GroupMessage?>(null) }
    var showGroupInfo by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<GroupMessage?>(null) }

    val isAdmin = group != null && currentUserId in group.adminUids
    val isMuted = group != null && currentUserId in group.mutedByUids
    val canMessage = group != null && (!group.adminsOnlyMessaging || isAdmin)

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    reportTarget?.let { target ->
        ReportDialog(
            targetLabel = target.senderName,
            onSubmit = { reason ->
                onReportMessage(target.senderId, target.senderName, reason)
                reportTarget = null
            },
            onDismiss = { reportTarget = null }
        )
    }

    if (showInviteDialog && group != null) {
        var search by remember { mutableStateOf("") }
        val candidates = searchableProfiles.filter {
            it.userId != currentUserId &&
                it.userId !in group.memberUids &&
                it.anonymousId.isNotBlank() &&
                (search.isBlank() || it.anonymousId.contains(search, ignoreCase = true) || it.displayName.contains(search, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("Invite to ${group.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search Anonymous ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(220.dp)
                    ) {
                        if (candidates.isEmpty()) {
                            item {
                                Text("No eligible users found.", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            items(candidates, key = { it.userId }) { person ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("@${person.anonymousId}", style = MaterialTheme.typography.bodyMedium)
                                    Button(onClick = { onSendInvite(group, person) }) {
                                        Text("Invite")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Done") }
            }
        )
    }

    if (showGroupInfo && group != null) {
        GroupInfoDialog(
            currentUserId = currentUserId,
            group = group,
            members = members,
            messages = messages,
            isAdmin = isAdmin,
            isMuted = isMuted,
            onOpenInvite = {
                showGroupInfo = false
                showInviteDialog = true
            },
            onShareInviteCode = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Join my Strangr Connect Private Group '${group.name}' (Code: ${group.inviteCode})")
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Group Invite"))
            },
            onToggleMute = { onToggleMute(group) },
            onUpdateDetails = { name, desc, adminsOnly, hours ->
                onUpdateDetails(group.id, name, desc, adminsOnly, hours)
            },
            onToggleAdmin = { uid -> onToggleAdmin(group, uid) },
            onRemoveMember = { uid -> onRemoveMember(group, uid) },
            onLeaveGroup = {
                showGroupInfo = false
                onLeaveGroup(group)
            },
            onDismiss = { showGroupInfo = false }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.clickable { showGroupInfo = true }
                    ) {
                        AvatarBadge(label = group?.name ?: "Group", colorHex = "#5647C9", size = 38.dp)
                        Column {
                            Text(
                                text = group?.name ?: "Private Group",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${group?.memberUids?.size ?: members.size} members • Tap for Group Info",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = { showInviteDialog = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = "Invite member", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(
                        onClick = { showGroupInfo = true },
                        modifier = Modifier.size(48.dp).testTag("group_info_button")
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = "Group info", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        senderName = msg.senderName,
                        text = msg.text,
                        messageType = msg.messageType,
                        mediaLabel = msg.mediaLabel,
                        durationSec = msg.durationSec,
                        replyPreview = msg.replyPreview,
                        reactionEmoji = msg.reactionEmoji,
                        timestamp = msg.createdAt,
                        isMine = msg.senderId == currentUserId,
                        showSenderName = true,
                        onReply = { replyTarget = msg },
                        onReact = { emoji -> group?.let { onReactMessage(it.id, msg.id, emoji) } },
                        onReport = if (msg.senderId != currentUserId) {
                            { reportTarget = msg }
                        } else null
                    )
                }
            }

            if (group != null) {
                MessageComposer(
                    enabled = canMessage,
                    disabledMessage = "Only group admins can send messages right now.",
                    replyPreview = replyTarget?.text?.ifBlank { replyTarget?.mediaLabel },
                    onClearReply = { replyTarget = null },
                    onSendText = { txt ->
                        val r = replyTarget
                        onSendMessage(group, txt, "text", "", 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendAttachment = { type, label ->
                        val r = replyTarget
                        onSendMessage(group, "", type, label, 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendVoice = { sec, path ->
                        val r = replyTarget
                        onSendMessage(group, "", "voice", path, sec, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }
    }
}

@Composable
private fun GroupInfoDialog(
    currentUserId: String,
    group: PrivateGroup,
    members: List<GroupMember>,
    messages: List<GroupMessage>,
    isAdmin: Boolean,
    isMuted: Boolean,
    onOpenInvite: () -> Unit,
    onShareInviteCode: () -> Unit,
    onToggleMute: () -> Unit,
    onUpdateDetails: (name: String, desc: String, adminsOnly: Boolean, disappearingHours: Long) -> Unit,
    onToggleAdmin: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var editName by remember(group) { mutableStateOf(group.name) }
    var editDesc by remember(group) { mutableStateOf(group.description) }
    var adminsOnly by remember(group) { mutableStateOf(group.adminsOnlyMessaging) }
    var disappearingHours by remember(group) { mutableLongStateOf(group.disappearingHours) }
    var confirmExit by remember { mutableStateOf(false) }

    val mediaItems = messages.filter { it.messageType == "image" || it.messageType == "file" || it.messageType == "voice" }
    val linkItems = messages.filter { it.text.contains("http://", ignoreCase = true) || it.text.contains("https://", ignoreCase = true) }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(if (group.makerId == currentUserId) "Delete Group?" else "Exit Group?") },
            text = {
                Text(
                    if (group.makerId == currentUserId) {
                        "As the group maker, leaving deletes '${group.name}' for all members."
                    } else {
                        "Leave '${group.name}'? You'll need a new invite to rejoin."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmExit = false
                        onLeaveGroup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRose)
                ) { Text(if (group.makerId == currentUserId) "Delete Group" else "Exit Group") }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text("Cancel") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Group Info") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Overview") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Members (${members.size})") })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Shared") })
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(310.dp).fillMaxWidth()
                ) {
                    when (tab) {
                        0 -> {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onToggleMute, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = if (isMuted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text(if (isMuted) "Unmute" else "Mute")
                                    }
                                    OutlinedButton(onClick = onShareInviteCode, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text(group.inviteCode.ifBlank { "Invite" })
                                    }
                                }
                            }
                            if (isAdmin) {
                                item {
                                    Button(onClick = onOpenInvite, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Invite Friend / Anonymous ID")
                                    }
                                }
                                item {
                                    OutlinedTextField(
                                        value = editName,
                                        onValueChange = { editName = it },
                                        label = { Text("Group Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                item {
                                    OutlinedTextField(
                                        value = editDesc,
                                        onValueChange = { editDesc = it },
                                        label = { Text("Description") },
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Admins-Only Messaging", style = MaterialTheme.typography.bodyMedium)
                                        Switch(checked = adminsOnly, onCheckedChange = { adminsOnly = it })
                                    }
                                }
                                item {
                                    Text("Disappearing Timer", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(0L to "Off", 24L to "24h", 168L to "7d").forEach { (hrs, lbl) ->
                                            FilterChip(
                                                selected = disappearingHours == hrs,
                                                onClick = { disappearingHours = hrs },
                                                label = { Text(lbl) }
                                            )
                                        }
                                    }
                                }
                                item {
                                    Button(
                                        onClick = { onUpdateDetails(editName, editDesc, adminsOnly, disappearingHours) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save Group Settings")
                                    }
                                }
                            } else {
                                item {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(group.name, style = MaterialTheme.typography.titleMedium)
                                        if (group.description.isNotBlank()) {
                                            Text(group.description, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = { confirmExit = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = DangerRose)
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(if (group.makerId == currentUserId) "Delete Group" else "Exit Group", color = DangerRose)
                                }
                            }
                        }
                        1 -> {
                            items(members, key = { it.userId }) { member ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${member.role.uppercase()} • @${member.anonymousId.ifBlank { "member" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isAdmin && member.userId != group.makerId && member.userId != currentUserId) {
                                        Row {
                                            IconButton(onClick = { onToggleAdmin(member.userId) }) {
                                                Icon(
                                                    Icons.Rounded.AdminPanelSettings,
                                                    contentDescription = "Toggle admin",
                                                    tint = if (member.role == "admin") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onRemoveMember(member.userId) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Remove member", tint = DangerRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            if (mediaItems.isEmpty() && linkItems.isEmpty()) {
                                item {
                                    Text("No shared media, voice notes, files, or links yet.", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                if (mediaItems.isNotEmpty()) {
                                    item { Text("Media & Files (${mediaItems.size})", style = MaterialTheme.typography.labelLarge) }
                                    items(mediaItems, key = { it.id }) { m ->
                                        Text("• [${m.messageType}] ${m.mediaLabel.ifBlank { "${m.durationSec}s voice note" }}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (linkItems.isNotEmpty()) {
                                    item { Text("Links (${linkItems.size})", style = MaterialTheme.typography.labelLarge) }
                                    items(linkItems, key = { "lnk_${it.id}" }) { l ->
                                        Text("• ${l.text}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        }
    )
}
