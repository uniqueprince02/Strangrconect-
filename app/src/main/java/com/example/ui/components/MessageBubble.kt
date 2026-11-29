package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStrangrGlass
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageBubble(
    senderName: String,
    text: String,
    messageType: String,
    mediaLabel: String,
    durationSec: Long,
    replyPreview: String,
    reactionEmoji: String,
    timestamp: Timestamp?,
    isMine: Boolean,
    showSenderName: Boolean = true,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onReport: (() -> Unit)? = null
) {
    val glass = LocalStrangrGlass.current
    var showMenu by remember { mutableStateOf(false) }

    val bubbleColor = if (isMine) glass.outgoingBubble else glass.incomingBubble
    val textColor = if (isMine) glass.outgoingText else glass.incomingText
    val subColor = textColor.copy(alpha = 0.74f)
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Box {
            Column(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(shape)
                    .background(bubbleColor)
                    .combinedClickable(
                        onClick = { showMenu = true },
                        onLongClick = { showMenu = true }
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isMine && showSenderName && senderName.isNotBlank()) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (replyPreview.isNotBlank()) {
                    Surface(
                        color = textColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = replyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                when (messageType) {
                    "voice" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = textColor, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Voice message • ${durationSec}s",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                    "image" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = textColor, modifier = Modifier.size(20.dp))
                            Text(
                                text = mediaLabel.ifBlank { "Photo attachment" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor
                            )
                        }
                    }
                    "file" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = textColor, modifier = Modifier.size(20.dp))
                            Text(
                                text = mediaLabel.ifBlank { "File attachment" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (reactionEmoji.isNotBlank()) {
                        Text(text = reactionEmoji, style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = formatBubbleTime(timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor
                    )
                }
            }

            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("❤️", "😂", "🔥", "👍", "😮").forEach { emoji ->
                                Text(
                                    text = emoji,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {
                                            showMenu = false
                                            onReact(emoji)
                                        }
                                    )
                                )
                            }
                        }
                    },
                    onClick = { showMenu = false }
                )
                DropdownMenuItem(
                    text = { Text("Reply") },
                    onClick = {
                        showMenu = false
                        onReply()
                    }
                )
                if (!isMine && onReport != null) {
                    DropdownMenuItem(
                        text = { Text("Report Message") },
                        onClick = {
                            showMenu = false
                            onReport()
                        }
                    )
                }
            }
        }
    }
}

fun formatBubbleTime(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
}
