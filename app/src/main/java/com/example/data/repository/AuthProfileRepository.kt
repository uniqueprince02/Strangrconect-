package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.PublicProfile
import com.example.data.model.UserPrivateProfile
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

class AuthProfileRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observePrivateProfile(userId: String): Flow<UserPrivateProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserPrivateProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeSearchableProfiles(): Flow<List<PublicProfile>> =
        db.collection("publicProfiles")
            .whereEqualTo("searchable", true)
            .limit(40)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun ensureUserProfile(userId: String, fallbackDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("publicProfiles").document(uid)
            val existingUser = userRef.get().await()
            val existingPublic = publicRef.get().await()
            val cleanName = fallbackDisplayName.trim().ifBlank { "Strangr Guest" }.take(40)
            val palette = listOf("#7768EE", "#9E8BFF", "#8B5CF6", "#EC4899", "#0EA5E9", "#10B981")
            val chosenColor = palette[kotlin.math.abs(uid.hashCode()) % palette.size]

            val batch = db.batch()
            if (!existingUser.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "anonymousId" to "",
                    "displayName" to cleanName,
                    "bio" to "",
                    "ageGroup" to "18-24",
                    "gender" to "Prefer not to say",
                    "avatarColorHex" to chosenColor,
                    "showLastSeen" to true,
                    "searchable" to true,
                    "notificationsEnabled" to true,
                    "soundEffectsEnabled" to false,
                    "reducedMotion" to false,
                    "tourCompleted" to false,
                    "blockedUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(userRef, privatePayload)
            }
            if (!existingPublic.exists()) {
                val publicPayload = mapOf(
                    "userId" to uid,
                    "anonymousId" to "",
                    "displayName" to cleanName,
                    "bio" to "",
                    "ageGroup" to "18-24",
                    "gender" to "Prefer not to say",
                    "avatarColorHex" to chosenColor,
                    "online" to true,
                    "searchable" to true,
                    "showLastSeen" to true,
                    "friendCount" to 0L,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(publicRef, publicPayload)
            } else {
                batch.update(
                    publicRef,
                    mapOf(
                        "online" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkAnonymousIdAvailable(rawId: String): Result<Boolean> {
        val trimmed = rawId.trim()
        if (!ANONYMOUS_ID_REGEX.matches(trimmed)) {
            return Result.failure(IllegalArgumentException("Use 3–24 letters, numbers, or underscores only (no spaces or special characters)."))
        }
        val key = trimmed.lowercase()
        return try {
            requireUserId()
            val snap = db.collection("usernames").document(key).get().await()
            val available = !snap.exists() || snap.getString("userId") == auth.currentUser?.uid
            Result.success(available)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$key")
            Result.failure(e)
        }
    }

    suspend fun saveAnonymousId(
        userId: String,
        rawAnonymousId: String,
        previousAnonymousId: String
    ): Result<Unit> {
        val trimmed = rawAnonymousId.trim()
        if (!ANONYMOUS_ID_REGEX.matches(trimmed)) {
            return Result.failure(IllegalArgumentException("Anonymous ID must be 3–24 characters using letters, numbers, or underscores only."))
        }
        val lower = trimmed.lowercase()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val usernameRef = db.collection("usernames").document(lower)
            val existing = usernameRef.get().await()
            if (existing.exists() && existing.getString("userId") != uid) {
                return Result.failure(IllegalStateException("That Anonymous ID is already taken."))
            }
            val batch = db.batch()
            if (previousAnonymousId.isNotBlank() && previousAnonymousId.lowercase() != lower) {
                batch.delete(db.collection("usernames").document(previousAnonymousId.lowercase()))
            }
            if (!existing.exists()) {
                batch.set(
                    usernameRef,
                    mapOf(
                        "userId" to uid,
                        "anonymousId" to trimmed,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "anonymousId" to trimmed,
                    "displayName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(uid),
                mapOf(
                    "anonymousId" to trimmed,
                    "displayName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "usernames/$lower")
            Result.failure(e)
        }
    }

    suspend fun updateProfileAndSettings(
        userId: String,
        displayName: String,
        bio: String,
        ageGroup: String,
        gender: String,
        showLastSeen: Boolean,
        searchable: Boolean,
        notificationsEnabled: Boolean,
        soundEffectsEnabled: Boolean,
        reducedMotion: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write blocked." }
            val cleanName = displayName.trim().ifBlank { "Strangr User" }.take(40)
            val cleanBio = bio.trim().take(200)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "ageGroup" to ageGroup.take(20),
                    "gender" to gender.take(24),
                    "showLastSeen" to showLastSeen,
                    "searchable" to searchable,
                    "notificationsEnabled" to notificationsEnabled,
                    "soundEffectsEnabled" to soundEffectsEnabled,
                    "reducedMotion" to reducedMotion,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(uid),
                mapOf(
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "ageGroup" to ageGroup.take(20),
                    "gender" to gender.take(24),
                    "showLastSeen" to showLastSeen,
                    "searchable" to searchable,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markTourCompleted(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .update(mapOf("tourCompleted" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockOrUnblockUser(userId: String, currentBlocked: List<String>, targetUid: String, block: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updated = if (block) {
                (currentBlocked + targetUid).distinct().take(100)
            } else {
                currentBlocked.filterNot { it == targetUid }
            }
            db.collection("users").document(uid)
                .update(mapOf("blockedUserIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveProfileByAnonymousId(rawId: String): Result<PublicProfile?> {
        val cleaned = rawId.trim().removePrefix("strangr://user/").trim()
        if (!ANONYMOUS_ID_REGEX.matches(cleaned)) {
            return Result.failure(IllegalArgumentException("Invalid Anonymous ID format."))
        }
        val key = cleaned.lowercase()
        return try {
            requireUserId()
            val usernameSnap = db.collection("usernames").document(key).get().await()
            val targetUid = usernameSnap.getString("userId") ?: return Result.success(null)
            val profileSnap = db.collection("publicProfiles").document(targetUid).get().await()
            val profile = profileSnap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$key")
            Result.failure(e)
        }
    }

    companion object {
        val ANONYMOUS_ID_REGEX = Regex("^[a-zA-Z0-9_]{3,24}$")
    }
}
