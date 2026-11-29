package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ConnectedFriend
import com.example.data.model.FriendRequest
import com.example.data.model.GroupInvite
import com.example.data.model.GroupMember
import com.example.data.model.GroupMessage
import com.example.data.model.PrivateGroup
import com.example.data.model.PublicProfile
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GroupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    // --- CONNECTED USERS & FRIEND REQUESTS ---

    fun observeConnectedFriends(userId: String): Flow<List<ConnectedFriend>> =
        db.collection("users").document(userId).collection("friends")
            .snapshots()
            .map { snap ->
                snap.toObjects(ConnectedFriend::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
            }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequest>> =
        db.collection("friendRequests")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    suspend fun sendFriendRequest(
        fromUserId: String,
        fromAnonymousId: String,
        fromDisplayName: String,
        target: PublicProfile
    ): Result<Unit> {
        val reqId = "${fromUserId}_${target.userId}"
        val path = "friendRequests/$reqId"
        return try {
            val uid = requireUserId()
            check(uid == fromUserId)
            if (target.userId == uid) {
                return Result.failure(IllegalArgumentException("You cannot send a friend request to yourself."))
            }
            val existing = db.collection("friendRequests").document(reqId).get().await()
            if (existing.exists()) {
                if (existing.getString("status") == "pending") {
                    return Result.failure(IllegalStateException("Friend request already sent."))
                }
                db.collection("friendRequests").document(reqId).delete().await()
            }
            db.collection("friendRequests").document(reqId).set(
                mapOf(
                    "fromUserId" to uid,
                    "toUserId" to target.userId,
                    "fromAnonymousId" to fromAnonymousId.take(24),
                    "fromDisplayName" to fromDisplayName.ifBlank { "Strangr User" }.take(40),
                    "toAnonymousId" to target.anonymousId.take(24),
                    "toDisplayName" to target.displayName.ifBlank { "Strangr User" }.take(40),
                    "participantUids" to listOf(uid, target.userId),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelFriendRequest(requestId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friendRequests").document(requestId).update(
                mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friendRequests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun declineFriendRequest(requestId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friendRequests").document(requestId).update(
                mapOf("status" to "declined", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friendRequests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        request: FriendRequest,
        myAvatarColorHex: String
    ): Result<Unit> {
        val path = "friendRequests/${request.id}"
        return try {
            val uid = requireUserId()
            check(uid == request.toUserId)
            val fromUid = request.fromUserId
            val chatId = if (fromUid < uid) "${fromUid}_${uid}" else "${uid}_${fromUid}"

            val batch = db.batch()
            batch.update(
                db.collection("friendRequests").document(request.id),
                mapOf("status" to "accepted", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("users").document(uid).collection("friends").document(fromUid),
                mapOf(
                    "friendUserId" to fromUid,
                    "friendAnonymousId" to request.fromAnonymousId.take(24),
                    "friendDisplayName" to request.fromDisplayName.ifBlank { "Friend" }.take(40),
                    "nickname" to "",
                    "tag" to "",
                    "avatarColorHex" to "#7768EE",
                    "unreadCount" to 0L,
                    "lastMessagePreview" to "",
                    "chatId" to chatId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(fromUid).collection("friends").document(uid),
                mapOf(
                    "friendUserId" to uid,
                    "friendAnonymousId" to request.toAnonymousId.take(24),
                    "friendDisplayName" to request.toDisplayName.ifBlank { "Friend" }.take(40),
                    "nickname" to "",
                    "tag" to "",
                    "avatarColorHex" to myAvatarColorHex.ifBlank { "#9E8BFF" }.take(12),
                    "unreadCount" to 0L,
                    "lastMessagePreview" to "",
                    "chatId" to chatId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val directRef = db.collection("directChats").document(chatId)
            val existingDirect = directRef.get().await()
            if (!existingDirect.exists()) {
                batch.set(
                    directRef,
                    mapOf(
                        "participantUids" to listOf(fromUid, uid).sorted(),
                        "lastMessage" to "",
                        "lastSenderId" to "",
                        "callStatus" to "idle",
                        "callType" to "none",
                        "callInitiatorId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            // Also update own public friendCount cleanly
            val myCount = db.collection("users").document(uid).collection("friends").get().await().size().toLong()
            db.collection("publicProfiles").document(uid).update(
                mapOf("friendCount" to myCount, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFriendNicknameAndTag(
        userId: String,
        friendUserId: String,
        nickname: String,
        tag: String
    ): Result<Unit> {
        val path = "users/$userId/friends/$friendUserId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("friends").document(friendUserId)
                .update(
                    mapOf(
                        "nickname" to nickname.trim().take(40),
                        "tag" to tag.trim().take(24),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearFriendUnread(userId: String, friendUserId: String): Result<Unit> {
        val path = "users/$userId/friends/$friendUserId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("friends").document(friendUserId)
                .update(mapOf("unreadCount" to 0L, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRIVATE GROUPS ---

    fun observePrivateGroups(userId: String): Flow<List<PrivateGroup>> =
        db.collection("privateGroups")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PrivateGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observePrivateGroup(groupId: String): Flow<PrivateGroup?> =
        db.collection("privateGroups").document(groupId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(PrivateGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    fun observeGroupInvites(userId: String): Flow<List<GroupInvite>> =
        db.collection("groupInvites")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(GroupInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observeGroupMembers(groupId: String, userId: String): Flow<List<GroupMember>> =
        db.collection("privateGroups").document(groupId).collection("members")
            .snapshots()
            .map { snap ->
                snap.toObjects(GroupMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeGroupMessages(groupId: String, userId: String): Flow<List<GroupMessage>> =
        db.collection("privateGroups").document(groupId).collection("messages")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    suspend fun createPrivateGroup(
        name: String,
        description: String,
        makerAnonymousId: String,
        makerDisplayName: String,
        disappearingHours: Long
    ): Result<String> {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Group name must be at least 2 characters."))
        }
        val groupRef = db.collection("privateGroups").document()
        val groupId = groupRef.id
        return try {
            val uid = requireUserId()
            val inviteCode = UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
            val batch = db.batch()
            batch.set(
                groupRef,
                mapOf(
                    "name" to cleanName.take(60),
                    "description" to description.trim().take(240),
                    "makerId" to uid,
                    "adminUids" to listOf(uid),
                    "memberUids" to listOf(uid),
                    "inviteCode" to inviteCode,
                    "adminsOnlyMessaging" to false,
                    "disappearingHours" to disappearingHours.coerceIn(0L, 720L),
                    "mutedByUids" to emptyList<String>(),
                    "lastMessage" to "Group created",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                groupRef.collection("members").document(uid),
                mapOf(
                    "groupId" to groupId,
                    "userId" to uid,
                    "anonymousId" to makerAnonymousId.take(24),
                    "displayName" to makerDisplayName.ifBlank { "Maker" }.take(40),
                    "role" to "maker",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(groupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, groupRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupInvite(
        group: PrivateGroup,
        fromAnonymousId: String,
        targetUser: PublicProfile
    ): Result<Unit> {
        val inviteId = "${group.id}_${targetUser.userId}"
        val path = "groupInvites/$inviteId"
        return try {
            val uid = requireUserId()
            if (targetUser.userId in group.memberUids) {
                return Result.failure(IllegalStateException("User is already a member of this group."))
            }
            val existing = db.collection("groupInvites").document(inviteId).get().await()
            if (existing.exists()) {
                if (existing.getString("status") == "pending") {
                    return Result.failure(IllegalStateException("Invitation already pending for this user."))
                }
                db.collection("groupInvites").document(inviteId).delete().await()
            }
            db.collection("groupInvites").document(inviteId).set(
                mapOf(
                    "groupId" to group.id,
                    "groupName" to group.name.take(60),
                    "groupDescription" to group.description.take(240),
                    "fromUserId" to uid,
                    "fromAnonymousId" to fromAnonymousId.take(24),
                    "toUserId" to targetUser.userId,
                    "toAnonymousId" to targetUser.anonymousId.take(24),
                    "participantUids" to listOf(uid, targetUser.userId),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptGroupInvite(
        invite: GroupInvite,
        myAnonymousId: String,
        myDisplayName: String
    ): Result<Unit> {
        val path = "groupInvites/${invite.id}"
        return try {
            val uid = requireUserId()
            check(uid == invite.toUserId)
            val groupRef = db.collection("privateGroups").document(invite.groupId)
            val groupSnap = groupRef.get().await()
            val currentMembers = (groupSnap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val updatedMembers = (currentMembers + uid).distinct().take(50)

            val batch = db.batch()
            batch.update(
                db.collection("groupInvites").document(invite.id),
                mapOf("status" to "accepted", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                groupRef,
                mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                groupRef.collection("members").document(uid),
                mapOf(
                    "groupId" to invite.groupId,
                    "userId" to uid,
                    "anonymousId" to myAnonymousId.take(24),
                    "displayName" to myDisplayName.ifBlank { myAnonymousId }.take(40),
                    "role" to "member",
                    "memberUids" to updatedMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectGroupInvite(inviteId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("groupInvites").document(inviteId).update(
                mapOf("status" to "rejected", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "groupInvites/$inviteId")
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(
        group: PrivateGroup,
        senderName: String,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ): Result<Unit> {
        val msgRef = db.collection("privateGroups").document(group.id).collection("messages").document()
        return try {
            val uid = requireUserId()
            if (group.adminsOnlyMessaging && uid !in group.adminUids) {
                return Result.failure(IllegalStateException("Only group admins can send messages right now."))
            }
            val preview = when (messageType) {
                "voice" -> "Voice message (${durationSec}s)"
                "image" -> "Photo: ${mediaLabel.ifBlank { "Image" }}"
                "file" -> "File: ${mediaLabel.ifBlank { "Attachment" }}"
                else -> text.trim()
            }.take(300)

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "groupId" to group.id,
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { "Member" }.take(40),
                    "memberUids" to group.memberUids,
                    "text" to text.trim().take(2000),
                    "messageType" to messageType,
                    "mediaLabel" to mediaLabel.take(240),
                    "durationSec" to durationSec.coerceIn(0L, 3600L),
                    "replyToId" to replyToId.take(128),
                    "replyPreview" to replyPreview.take(200),
                    "reactionEmoji" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("privateGroups").document(group.id),
                mapOf("lastMessage" to preview, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToGroupMessage(groupId: String, messageId: String, emoji: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("privateGroups").document(groupId)
                .collection("messages").document(messageId)
                .update(mapOf("reactionEmoji" to emoji.take(16), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateGroups/$groupId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun toggleGroupMute(group: PrivateGroup, userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updated = if (uid in group.mutedByUids) {
                group.mutedByUids.filterNot { it == uid }
            } else {
                (group.mutedByUids + uid).distinct().take(50)
            }
            db.collection("privateGroups").document(group.id)
                .update(mapOf("mutedByUids" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateGroups/${group.id}")
            Result.failure(e)
        }
    }

    suspend fun updateGroupDetailsAndPermissions(
        groupId: String,
        name: String,
        description: String,
        adminsOnlyMessaging: Boolean,
        disappearingHours: Long
    ): Result<Unit> {
        return try {
            requireUserId()
            db.collection("privateGroups").document(groupId).update(
                mapOf(
                    "name" to name.trim().take(60),
                    "description" to description.trim().take(240),
                    "adminsOnlyMessaging" to adminsOnlyMessaging,
                    "disappearingHours" to disappearingHours.coerceIn(0L, 720L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateGroups/$groupId")
            Result.failure(e)
        }
    }

    suspend fun toggleMemberAdmin(group: PrivateGroup, targetUid: String): Result<Unit> {
        return try {
            requireUserId()
            if (targetUid == group.makerId) {
                return Result.failure(IllegalArgumentException("Maker role cannot be modified."))
            }
            val isCurrentlyAdmin = targetUid in group.adminUids
            val newAdmins = if (isCurrentlyAdmin) {
                group.adminUids.filterNot { it == targetUid }
            } else {
                (group.adminUids + targetUid).distinct().take(20)
            }
            val newRole = if (isCurrentlyAdmin) "member" else "admin"
            val batch = db.batch()
            batch.update(
                db.collection("privateGroups").document(group.id),
                mapOf("adminUids" to newAdmins, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("privateGroups").document(group.id).collection("members").document(targetUid),
                mapOf("role" to newRole, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateGroups/${group.id}")
            Result.failure(e)
        }
    }

    suspend fun removeGroupMember(group: PrivateGroup, targetUid: String): Result<Unit> {
        return try {
            requireUserId()
            if (targetUid == group.makerId) {
                return Result.failure(IllegalArgumentException("Group maker cannot be removed."))
            }
            val newMembers = group.memberUids.filterNot { it == targetUid }
            val newAdmins = group.adminUids.filterNot { it == targetUid }
            val batch = db.batch()
            batch.update(
                db.collection("privateGroups").document(group.id),
                mapOf(
                    "memberUids" to newMembers,
                    "adminUids" to newAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(db.collection("privateGroups").document(group.id).collection("members").document(targetUid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateGroups/${group.id}")
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(group: PrivateGroup, userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (uid == group.makerId) {
                db.collection("privateGroups").document(group.id).delete().await()
            } else {
                val newMembers = group.memberUids.filterNot { it == uid }
                val newAdmins = group.adminUids.filterNot { it == uid }
                val batch = db.batch()
                batch.update(
                    db.collection("privateGroups").document(group.id),
                    mapOf(
                        "memberUids" to newMembers,
                        "adminUids" to newAdmins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(db.collection("privateGroups").document(group.id).collection("members").document(uid))
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateGroups/${group.id}")
            Result.failure(e)
        }
    }
}
