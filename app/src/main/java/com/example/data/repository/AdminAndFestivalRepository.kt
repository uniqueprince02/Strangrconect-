package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AdminAuditLog
import com.example.data.model.FestivalThemeConfig
import com.example.data.model.SafetyReport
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

class AdminAndFestivalRepository(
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

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAPPED_ADMIN_EMAIL
    }

    fun observeFestivalThemeConfig(): Flow<FestivalThemeConfig?> =
        db.collection("appConfig").document("festivalTheme")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(FestivalThemeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }

    suspend fun saveFestivalThemeConfig(config: FestivalThemeConfig): Result<Unit> {
        val path = "appConfig/festivalTheme"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email ?: ""
            val docRef = db.collection("appConfig").document("festivalTheme")
            val existing = docRef.get().await()
            val payload = mapOf(
                "enabled" to config.enabled,
                "mode" to config.mode,
                "selectedFestivalId" to config.selectedFestivalId.take(60),
                "scheduleStartIso" to config.scheduleStartIso.take(32),
                "scheduleEndIso" to config.scheduleEndIso.take(32),
                "timezone" to config.timezone.ifBlank { "Asia/Kolkata" }.take(40),
                "animationIntensity" to config.animationIntensity,
                "decorationDensity" to config.decorationDensity,
                "soundEnabled" to config.soundEnabled,
                "soundVolume" to config.soundVolume.coerceIn(0.0, 1.0),
                "prideEnabled" to config.prideEnabled,
                "customPrimaryHex" to config.customPrimaryHex.take(12),
                "customSecondaryHex" to config.customSecondaryHex.take(12),
                "customAccentHex" to config.customAccentHex.take(12),
                "customBgHex" to config.customBgHex.take(12),
                "customCardHex" to config.customCardHex.take(12),
                "customIncomingBubbleHex" to config.customIncomingBubbleHex.take(12),
                "customOutgoingBubbleHex" to config.customOutgoingBubbleHex.take(12),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            logAdminAction(
                uid = uid,
                email = email,
                action = "save_festival_theme",
                summary = "Enabled=${config.enabled}, Mode=${config.mode}, Festival=${config.selectedFestivalId.ifBlank { "auto" }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetUserId: String,
        targetLabel: String,
        contextType: String,
        contextId: String,
        reason: String
    ): Result<Unit> {
        val cleanReason = reason.trim()
        if (cleanReason.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter at least 3 characters for the report reason."))
        }
        val docRef = db.collection("reports").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "reporterId" to uid,
                "targetUserId" to targetUserId.take(128),
                "targetLabel" to targetLabel.ifBlank { "User" }.take(80),
                "contextType" to contextType.take(40),
                "contextId" to contextId.take(128),
                "reason" to cleanReason.take(300),
                "status" to "open",
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeReports(userId: String, isAdmin: Boolean): Flow<List<SafetyReport>> {
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", userId)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun resolveReport(reportId: String, status: String, note: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email ?: ""
            db.collection("reports").document(reportId)
                .update(
                    mapOf(
                        "status" to status,
                        "resolutionNote" to note.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logAdminAction(uid, email, "moderate_report", "Report $reportId marked $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> =
        db.collection("adminAuditLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    private suspend fun logAdminAction(uid: String, email: String, action: String, summary: String) {
        val logRef = db.collection("adminAuditLogs").document()
        logRef.set(
            mapOf(
                "adminUid" to uid,
                "adminEmail" to email.take(120),
                "action" to action.take(80),
                "summary" to summary.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "uniqueprince0002@gmail.com"
    }
}
