package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.DirectChat
import com.example.data.model.RandomChat
import com.example.data.model.RandomQueueEntry
import com.example.data.model.TopicMessage
import com.example.data.model.TopicRoom
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.util.Date

class ChatRepository(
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

    // --- RANDOM CHAT ---

    fun observeRandomQueueEntry(userId: String): Flow<RandomQueueEntry?> =
        db.collection("randomQueue").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(RandomQueueEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    fun observeMyRandomChats(userId: String): Flow<List<RandomChat>> =
        db.collection("randomChats")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                val now = Date()
                snap.toObjects(RandomChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { chat -> chat.expiresAt?.toDate()?.after(now) != false }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observeRandomChat(chatId: String): Flow<RandomChat?> =
        db.collection("randomChats").document(chatId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(RandomChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    fun observeRandomMessages(chatId: String, userId: String): Flow<List<ChatMessage>> =
        db.collection("randomChats").document(chatId).collection("messages")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filterNot { userId in it.clearedByUids }
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    suspend fun startRandomMatch(
        userId: String,
        alias: String,
        gender: String,
        preferredGender: String,
        topicFilter: String,
        blockedIds: List<String>
    ): Result<String?> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val candidatesSnap = db.collection("randomQueue")
                .whereEqualTo("status", "waiting")
                .limit(15)
                .get()
                .await()

            val matchCandidate = candidatesSnap.toObjects(
                RandomQueueEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).firstOrNull { entry ->
                entry.userId != uid &&
                    entry.userId !in blockedIds &&
                    (preferredGender == "Any" || entry.gender.equals(preferredGender, ignoreCase = true)) &&
                    (entry.preferredGender == "Any" || entry.preferredGender.equals(gender, ignoreCase = true)) &&
                    (topicFilter == "General" || entry.topicFilter == "General" || entry.topicFilter.equals(topicFilter, ignoreCase = true))
            }

            if (matchCandidate != null) {
                val chatRef = db.collection("randomChats").document()
                val chatId = chatRef.id
                val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 3600L * 1000L))
                val batch = db.batch()
                batch.set(
                    chatRef,
                    mapOf(
                        "participantUids" to listOf(uid, matchCandidate.userId),
                        "topicFilter" to topicFilter.take(40),
                        "status" to "active",
                        "endedBy" to "",
                        "expiresAt" to expiresAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("randomQueue").document(matchCandidate.userId),
                    mapOf(
                        "status" to "matched",
                        "matchedChatId" to chatId,
                        "matchedPartnerId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("randomQueue").document(uid),
                    mapOf(
                        "userId" to uid,
                        "alias" to alias.ifBlank { "Stranger" }.take(40),
                        "gender" to gender.take(24),
                        "preferredGender" to preferredGender.take(24),
                        "topicFilter" to topicFilter.take(40),
                        "status" to "matched",
                        "matchedChatId" to chatId,
                        "matchedPartnerId" to matchCandidate.userId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(chatId)
            } else {
                db.collection("randomQueue").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "alias" to alias.ifBlank { "Stranger" }.take(40),
                        "gender" to gender.take(24),
                        "preferredGender" to preferredGender.take(24),
                        "topicFilter" to topicFilter.take(40),
                        "status" to "waiting",
                        "matchedChatId" to "",
                        "matchedPartnerId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "randomQueue/$userId")
            Result.failure(e)
        }
    }

    suspend fun cancelRandomQueue(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("randomQueue").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "randomQueue/$userId")
            Result.failure(e)
        }
    }

    suspend fun endRandomChat(chatId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("randomChats").document(chatId).update(
                mapOf(
                    "status" to "ended",
                    "endedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("randomQueue").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "randomChats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun sendRandomMessage(
        chatId: String,
        participantUids: List<String>,
        senderName: String,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ): Result<Unit> {
        val msgRef = db.collection("randomChats").document(chatId).collection("messages").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Stranger" }.take(40),
                "participantUids" to participantUids,
                "text" to text.trim().take(2000),
                "messageType" to messageType,
                "mediaLabel" to mediaLabel.take(240),
                "durationSec" to durationSec.coerceIn(0L, 3600L),
                "replyToId" to replyToId.take(128),
                "replyPreview" to replyPreview.take(200),
                "reactionEmoji" to "",
                "clearedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearRandomChatHistory(userId: String, chatId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("randomChats").document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "randomChats/$chatId")
            Result.failure(e)
        }
    }

    // --- TOPIC ROOMS ---

    suspend fun ensureDefaultTopicRooms(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val existing = db.collection("topicRooms")
                .whereEqualTo("active", true)
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(Unit)

            val defaults = listOf(
                Triple("late_night_thoughts", "Late Night Thoughts", "Unwind and share honest thoughts after hours. Messages expire after 7 days."),
                Triple("tech_and_builders", "Tech & Builders", "Apps, design systems, startups, and late-night shipping stories."),
                Triple("bengaluru_connect", "Bengaluru & Karnataka", "Local stories, food spots, monsoon vibes, and Namma Bengaluru."),
                Triple("music_and_indie", "Music & Indie", "Discover playlists, indie artists, and concert memories."),
                Triple("creative_corner", "Creative Corner", "Photography, sketching, poetry, and minimalist aesthetics.")
            )
            val batch = db.batch()
            defaults.forEach { (id, title, desc) ->
                val ref = db.collection("topicRooms").document(id)
                batch.set(
                    ref,
                    mapOf(
                        "title" to title,
                        "description" to desc,
                        "category" to "Community",
                        "memberCount" to 1L,
                        "createdBy" to uid,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "topicRooms")
            Result.failure(e)
        }
    }

    fun observeTopicRooms(): Flow<List<TopicRoom>> =
        db.collection("topicRooms")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(TopicRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.memberCount }
            }

    fun observeTopicMessages(roomId: String): Flow<List<TopicMessage>> =
        db.collection("topicRooms").document(roomId).collection("messages")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                val now = Date()
                snap.toObjects(TopicMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { msg -> msg.expiresAt?.toDate()?.after(now) != false }
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    suspend fun createTopicRoom(title: String, description: String, category: String): Result<String> {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        if (cleanTitle.length < 2 || cleanDesc.length < 2) {
            return Result.failure(IllegalArgumentException("Title and description must be at least 2 characters."))
        }
        val docRef = db.collection("topicRooms").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "title" to cleanTitle.take(60),
                    "description" to cleanDesc.take(200),
                    "category" to category.ifBlank { "General" }.take(30),
                    "memberCount" to 1L,
                    "createdBy" to uid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTopicRoomMemberCount(roomId: String, delta: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("topicRooms").document(roomId).update(
                mapOf(
                    "memberCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "topicRooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun sendTopicMessage(
        roomId: String,
        senderAlias: String,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ): Result<Unit> {
        val msgRef = db.collection("topicRooms").document(roomId).collection("messages").document()
        return try {
            val uid = requireUserId()
            val sevenDaysMs = 7L * 24L * 3600L * 1000L
            msgRef.set(
                mapOf(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderAlias" to senderAlias.ifBlank { "Stranger" }.take(40),
                    "text" to text.trim().take(2000),
                    "messageType" to messageType,
                    "mediaLabel" to mediaLabel.take(240),
                    "durationSec" to durationSec.coerceIn(0L, 3600L),
                    "replyToId" to replyToId.take(128),
                    "replyPreview" to replyPreview.take(200),
                    "reactionEmoji" to "",
                    "expiresAt" to Timestamp(Date(System.currentTimeMillis() + sevenDaysMs)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToTopicMessage(roomId: String, messageId: String, emoji: String): Result<Unit> {
        val path = "topicRooms/$roomId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("topicRooms").document(roomId)
                .collection("messages").document(messageId)
                .update(mapOf("reactionEmoji" to emoji.take(16), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DIRECT CHATS & CALL STATE ---

    fun observeDirectChat(chatId: String): Flow<DirectChat?> =
        db.collection("directChats").document(chatId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(DirectChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    fun observeDirectMessages(chatId: String, userId: String): Flow<List<ChatMessage>> =
        db.collection("directChats").document(chatId).collection("messages")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filterNot { userId in it.clearedByUids }
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    suspend fun sendDirectMessage(
        chatId: String,
        participantUids: List<String>,
        friendUserId: String,
        senderName: String,
        text: String,
        messageType: String = "text",
        mediaLabel: String = "",
        durationSec: Long = 0L,
        replyToId: String = "",
        replyPreview: String = ""
    ): Result<Unit> {
        val msgRef = db.collection("directChats").document(chatId).collection("messages").document()
        return try {
            val uid = requireUserId()
            val preview = when (messageType) {
                "voice" -> "Voice message (${durationSec}s)"
                "image" -> "Photo: ${mediaLabel.ifBlank { "Image" }}"
                "file" -> "File: ${mediaLabel.ifBlank { "Attachment" }}"
                else -> text.trim()
            }.take(200)

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { "Friend" }.take(40),
                    "participantUids" to participantUids,
                    "text" to text.trim().take(2000),
                    "messageType" to messageType,
                    "mediaLabel" to mediaLabel.take(240),
                    "durationSec" to durationSec.coerceIn(0L, 3600L),
                    "replyToId" to replyToId.take(128),
                    "replyPreview" to replyPreview.take(200),
                    "reactionEmoji" to "",
                    "clearedByUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("directChats").document(chatId),
                mapOf(
                    "lastMessage" to preview,
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid).collection("friends").document(friendUserId),
                mapOf(
                    "lastMessagePreview" to preview,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(friendUserId).collection("friends").document(uid),
                mapOf(
                    "unreadCount" to FieldValue.increment(1L),
                    "lastMessagePreview" to preview,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToDirectMessage(chatId: String, messageId: String, emoji: String): Result<Unit> {
        val path = "directChats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("directChats").document(chatId).collection("messages").document(messageId)
                .update(mapOf("reactionEmoji" to emoji.take(16), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearDirectChatForUser(chatId: String, userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("directChats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val batch = db.batch()
            snap.documents.forEach { doc ->
                val existing = (doc.get("clearedByUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                if (uid !in existing) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "clearedByUids" to (existing + uid).take(2),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "directChats/$chatId/messages")
            Result.failure(e)
        }
    }

    suspend fun updateDirectCallState(
        chatId: String,
        callStatus: String,
        callType: String,
        initiatorId: String
    ): Result<Unit> {
        return try {
            requireUserId()
            db.collection("directChats").document(chatId).update(
                mapOf(
                    "callStatus" to callStatus,
                    "callType" to callType,
                    "callInitiatorId" to initiatorId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "directChats/$chatId")
            Result.failure(e)
        }
    }
}
