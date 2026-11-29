package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat
import com.example.data.model.ChatMessage
import com.example.data.model.ConnectedFriend
import com.example.data.model.DirectChat
import com.example.data.model.RandomChat
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.MessageComposer
import com.example.ui.components.ReportDialog
import com.example.ui.theme.DangerRose
import com.example.ui.theme.OnlineMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomChatScreen(
    currentUserId: String,
    chat: RandomChat?,
    messages: List<ChatMessage>,
    onSendMessage: (chat: RandomChat, text: String, type: String, mediaLabel: String, durationSec: Long, replyToId: String, replyPreview: String) -> Unit,
    onEndChat: (String) -> Unit,
    onNextMatch: (String) -> Unit,
    onBlockPartner: (String) -> Unit,
    onReportPartner: (targetUid: String, reason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val listState = rememberLazyListState()
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val partnerUid = chat?.participantUids?.firstOrNull { it != currentUserId } ?: ""
    val isEnded = chat?.status == "ended"

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    if (showReportDialog && chat != null) {
        ReportDialog(
            targetLabel = "Anonymous Partner",
            onSubmit = { reason ->
                onReportPartner(partnerUid, reason)
                showReportDialog = false
            },
            onDismiss = { showReportDialog = false }
        )
    }

    if (showEndConfirm && chat != null) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("End Random Chat?") },
            text = { Text("You can reconnect with someone new right away or keep this thread in your 24-hour history.") },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        onEndChat(chat.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRose)
                ) { Text("End Chat") }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) { Text("Stay") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Anonymous Partner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = when {
                                chat == null -> "Connecting..."
                                isEnded -> "Chat ended"
                                else -> "Topic: ${chat.topicFilter} • 24h history"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isEnded) DangerRose else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (chat != null && !isEnded) {
                        IconButton(
                            onClick = { onNextMatch(chat.id) },
                            modifier = Modifier.size(48.dp).testTag("random_next_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next stranger")
                        }
                        IconButton(
                            onClick = { showEndConfirm = true },
                            modifier = Modifier.size(48.dp).testTag("random_end_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "End chat", tint = DangerRose)
                        }
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            if (partnerUid.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Block Partner") },
                                    leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onBlockPartner(partnerUid)
                                        chat?.let { onEndChat(it.id) }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report Partner") },
                                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showReportDialog = true
                                    }
                                )
                            }
                        }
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
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = "Say hello to your anonymous match! Messages auto-expire after 24 hours.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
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
                        showSenderName = false,
                        onReply = { replyTarget = msg },
                        onReact = {},
                        onReport = if (msg.senderId != currentUserId) {
                            { showReportDialog = true }
                        } else null
                    )
                }
            }

            if (chat != null) {
                MessageComposer(
                    enabled = !isEnded,
                    disabledMessage = "This random chat has ended.",
                    replyPreview = replyTarget?.text?.ifBlank { replyTarget?.mediaLabel },
                    onClearReply = { replyTarget = null },
                    onSendText = { txt ->
                        val r = replyTarget
                        onSendMessage(chat, txt, "text", "", 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendAttachment = { type, label ->
                        val r = replyTarget
                        onSendMessage(chat, "", type, label, 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendVoice = { sec, path ->
                        val r = replyTarget
                        onSendMessage(chat, "", "voice", path, sec, r?.id ?: "", r?.text?.take(80) ?: "")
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
fun DirectChatScreen(
    currentUserId: String,
    friend: ConnectedFriend?,
    friendUserId: String,
    chat: DirectChat?,
    messages: List<ChatMessage>,
    onSendMessage: (chat: DirectChat, friendUid: String, text: String, type: String, mediaLabel: String, durationSec: Long, replyToId: String, replyPreview: String) -> Unit,
    onReactMessage: (chatId: String, messageId: String, emoji: String) -> Unit,
    onClearHistory: (chatId: String) -> Unit,
    onUpdateCallState: (chatId: String, status: String, type: String) -> Unit,
    onBlockFriend: (String) -> Unit,
    onReportFriend: (targetUid: String, label: String, reason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var pendingCallType by remember { mutableStateOf<String?>(null) }

    val displayName = friend?.nickname?.takeIf { it.isNotBlank() }
        ?: friend?.friendDisplayName?.takeIf { it.isNotBlank() }
        ?: "Connected Friend"

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        val type = pendingCallType
        pendingCallType = null
        if (allGranted && type != null && chat != null) {
            onUpdateCallState(chat.id, "ringing", type)
        }
    }

    fun startContextualCall(type: String) {
        if (chat == null) return
        val needed = if (type == "video") {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        val missing = needed.any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            pendingCallType = type
            callPermissionsLauncher.launch(needed)
        } else {
            onUpdateCallState(chat.id, "ringing", type)
        }
    }

    if (showClearConfirm && chat != null) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Chat History?") },
            text = { Text("This hides existing messages on your account only.") },
            confirmButton = {
                Button(onClick = {
                    showClearConfirm = false
                    onClearHistory(chat.id)
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            targetLabel = displayName,
            onSubmit = { reason ->
                onReportFriend(friendUserId, displayName, reason)
                showReportDialog = false
            },
            onDismiss = { showReportDialog = false }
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(
                            label = displayName,
                            colorHex = friend?.avatarColorHex ?: "#7768EE",
                            size = 36.dp
                        )
                        Column {
                            Text(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            friend?.friendAnonymousId?.takeIf { it.isNotBlank() }?.let { anon ->
                                Text(
                                    text = "@$anon",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { startContextualCall("voice") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Call, contentDescription = "Start voice call", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { startContextualCall("video") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Start video call", tint = MaterialTheme.colorScheme.primary)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Chat options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Clear History") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showClearConfirm = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block User") },
                                leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onBlockFriend(friendUserId)
                                    onBack()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Report User") },
                                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showReportDialog = true
                                }
                            )
                        }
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
            if (chat != null && (chat.callStatus == "ringing" || chat.callStatus == "active")) {
                val isIncoming = chat.callInitiatorId != currentUserId
                Surface(
                    color = if (chat.callStatus == "active") OnlineMint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${chat.callType.replaceFirstChar { it.uppercase() }} Call • ${chat.callStatus.replaceFirstChar { it.uppercase() }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isIncoming && chat.callStatus == "ringing") "$displayName is calling..." else "Call signaling live",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isIncoming && chat.callStatus == "ringing") {
                                Button(onClick = { onUpdateCallState(chat.id, "active", chat.callType) }) {
                                    Text("Answer")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = if (isIncoming && chat.callStatus == "ringing") "declined" else "ended"
                                    onUpdateCallState(chat.id, next, "none")
                                }
                            ) {
                                Icon(Icons.Rounded.CallEnd, contentDescription = "End call", tint = DangerRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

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
                        showSenderName = false,
                        onReply = { replyTarget = msg },
                        onReact = { emoji -> chat?.let { onReactMessage(it.id, msg.id, emoji) } },
                        onReport = if (msg.senderId != currentUserId) {
                            { showReportDialog = true }
                        } else null
                    )
                }
            }

            if (chat != null) {
                MessageComposer(
                    replyPreview = replyTarget?.text?.ifBlank { replyTarget?.mediaLabel },
                    onClearReply = { replyTarget = null },
                    onSendText = { txt ->
                        val r = replyTarget
                        onSendMessage(chat, friendUserId, txt, "text", "", 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendAttachment = { type, label ->
                        val r = replyTarget
                        onSendMessage(chat, friendUserId, "", type, label, 0L, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    onSendVoice = { sec, path ->
                        val r = replyTarget
                        onSendMessage(chat, friendUserId, "", "voice", path, sec, r?.id ?: "", r?.text?.take(80) ?: "")
                        replyTarget = null
                    },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }
    }
}
