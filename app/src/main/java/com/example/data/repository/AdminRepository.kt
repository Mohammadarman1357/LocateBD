package com.example.data.repository

import com.example.core.utils.OperationType
import com.example.core.utils.handleFirestoreError
import com.example.core.utils.unwrapFirestoreError
import com.example.domain.model.AdminAuditLog
import com.example.domain.model.CallerReport
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.UserProfile
import com.example.domain.model.VerifiedBusiness
import com.example.domain.phone.BangladeshPhoneIntelligence
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeAllReportsForModeration(): Flow<List<CallerReport>> {
        val path = "callerReports"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CallerReport::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    fun observeAllUsers(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> {
        val path = "adminAuditLogs"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AdminAuditLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun moderateReport(
        reportId: String,
        newStatus: ReportModerationStatus
    ): Result<Unit> {
        val path = "callerReports/$reportId"
        return try {
            val admin = auth.currentUser ?: error("Admin authentication required.")
            db.collection("callerReports").document(reportId).update(
                mapOf(
                    "moderationStatus" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(admin.uid, admin.email ?: "admin", "MODERATE_REPORT", reportId, "Set status to ${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserAccountStatus(targetUserId: String, newStatus: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val admin = auth.currentUser ?: error("Admin authentication required.")
            require(newStatus in listOf("ACTIVE", "SUSPENDED"))
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(admin.uid, admin.email ?: "admin", "USER_STATUS_$newStatus", targetUserId, "Account status changed to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addVerifiedBusiness(
        rawNumber: String,
        businessName: String,
        category: String,
        publicAddress: String,
        division: String
    ): Result<Unit> {
        val path = "verifiedBusinesses"
        return try {
            val admin = auth.currentUser ?: error("Admin authentication required.")
            val normalized = BangladeshPhoneIntelligence.normalizeToE164(rawNumber)
                ?: throw IllegalArgumentException("Enter a valid Bangladesh phone number.")
            val cleanName = businessName.trim().take(100)
            val cleanCategory = category.trim().take(60)
            require(cleanName.length >= 2 && cleanCategory.length >= 2) {
                "Business name and category are required."
            }
            val docId = normalized.removePrefix("+")
            val payload = mapOf(
                "normalizedNumber" to normalized,
                "businessName" to cleanName,
                "category" to cleanCategory,
                "publicAddress" to publicAddress.trim().takeIf { it.isNotEmpty() }?.take(200),
                "division" to division.trim().takeIf { it.isNotEmpty() }?.take(40),
                "verified" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection(path).document(docId).set(payload).await()
            writeAuditLog(admin.uid, admin.email ?: "admin", "VERIFY_BUSINESS", docId, "Verified business $cleanName ($normalized)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        adminId: String,
        adminEmail: String,
        action: String,
        targetId: String,
        details: String
    ) {
        db.collection("adminAuditLogs").document().set(
            mapOf(
                "adminId" to adminId,
                "adminEmail" to adminEmail.take(150),
                "action" to action.take(80),
                "targetId" to targetId.take(128),
                "details" to details.take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
