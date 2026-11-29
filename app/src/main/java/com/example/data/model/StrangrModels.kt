package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserPrivateProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val anonymousId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val ageGroup: String = "18-24",
    val gender: String = "Prefer not to say",
    val avatarColorHex: String = "#7768EE",
    val showLastSeen: Boolean = true,
    val searchable: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val tourCompleted: Boolean = false,
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasSavedAccount: Boolean get() = anonymousId.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val anonymousId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val ageGroup: String = "18-24",
    val gender: String = "Prefer not to say",
    val avatarColorHex: String = "#7768EE",
    val online: Boolean = true,
    val searchable: Boolean = true,
    val showLastSeen: Boolean = true,
    val friendCount: Long = 0L,
    val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConnectedFriend(
    @DocumentId val id: String = "",
    val friendUserId: String = "",
    val friendAnonymousId: String = "",
    val friendDisplayName: String = "",
    val nickname: String = "",
    val tag: String = "",
    val avatarColorHex: String = "#7768EE",
    val unreadCount: Long = 0L,
    val lastMessagePreview: String = "",
    val lastMessageAt: Timestamp? = null,
    val chatId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUserId: String = "",
    val toUserId: String = "",
    val fromAnonymousId: String = "",
    val fromDisplayName: String = "",
    val toAnonymousId: String = "",
    val toDisplayName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectChat(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val callStatus: String = "idle",
    val callType: String = "none",
    val callInitiatorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val mediaLabel: String = "",
    val durationSec: Long = 0L,
    val replyToId: String = "",
    val replyPreview: String = "",
    val reactionEmoji: String = "",
    val clearedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RandomQueueEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val gender: String = "Any",
    val preferredGender: String = "Any",
    val topicFilter: String = "General",
    val status: String = "waiting",
    val matchedChatId: String = "",
    val matchedPartnerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RandomChat(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val topicFilter: String = "General",
    val status: String = "active",
    val endedBy: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopicRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "General",
    val memberCount: Long = 1L,
    val createdBy: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopicMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderAlias: String = "",
    val text: String = "",
    val messageType: String = "text",
    val mediaLabel: String = "",
    val durationSec: Long = 0L,
    val replyToId: String = "",
    val replyPreview: String = "",
    val reactionEmoji: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val makerId: String = "",
    val adminUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val inviteCode: String = "",
    val adminsOnlyMessaging: Boolean = false,
    val disappearingHours: Long = 0L,
    val mutedByUids: List<String> = emptyList(),
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMember(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val anonymousId: String = "",
    val displayName: String = "",
    val role: String = "member",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val mediaLabel: String = "",
    val durationSec: Long = 0L,
    val replyToId: String = "",
    val replyPreview: String = "",
    val reactionEmoji: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupInvite(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val groupDescription: String = "",
    val fromUserId: String = "",
    val fromAnonymousId: String = "",
    val toUserId: String = "",
    val toAnonymousId: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetUserId: String = "",
    val targetLabel: String = "",
    val contextType: String = "",
    val contextId: String = "",
    val reason: String = "",
    val status: String = "open",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FestivalThemeConfig(
    @DocumentId val id: String = "",
    val enabled: Boolean = false,
    val mode: String = "auto",
    val selectedFestivalId: String = "",
    val scheduleStartIso: String = "",
    val scheduleEndIso: String = "",
    val timezone: String = "Asia/Kolkata",
    val animationIntensity: String = "medium",
    val decorationDensity: String = "balanced",
    val soundEnabled: Boolean = false,
    val soundVolume: Double = 0.4,
    val prideEnabled: Boolean = false,
    val customPrimaryHex: String = "",
    val customSecondaryHex: String = "",
    val customAccentHex: String = "",
    val customBgHex: String = "",
    val customCardHex: String = "",
    val customIncomingBubbleHex: String = "",
    val customOutgoingBubbleHex: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
