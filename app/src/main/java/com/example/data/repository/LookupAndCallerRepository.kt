package com.example.data.repository

import com.example.core.utils.OperationType
import com.example.core.utils.handleFirestoreError
import com.example.core.utils.unwrapFirestoreError
import com.example.data.local.CachedCallerDao
import com.example.data.local.CachedCallerEntity
import com.example.data.local.CachedLookupDao
import com.example.data.local.CachedLookupEntity
import com.example.domain.model.CallerReport
import com.example.domain.model.LookupHistoryEntry
import com.example.domain.model.ReportCategory
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.VerifiedBusiness
import com.example.domain.phone.BangladeshPhoneIntelligence
import com.example.domain.phone.PhoneNumberAnalysis
import com.example.domain.phone.RiskAssessment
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

data class NumberLookupResult(
    val analysis: PhoneNumberAnalysis,
    val verifiedBusiness: VerifiedBusiness?,
    val reports: List<CallerReport>,
    val riskAssessment: RiskAssessment,
    val isFavorite: Boolean,
    val fromOfflineCache: Boolean = false
)

class LookupAndCallerRepository(
    private val db: FirebaseFirestore,
    private val cachedLookupDao: CachedLookupDao,
    private val cachedCallerDao: CachedCallerDao,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    fun observeLookupHistory(userId: String): Flow<List<LookupHistoryEntry>> {
        val path = "users/$userId/lookupHistory"
        return db.collection("users").document(userId).collection("lookupHistory")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LookupHistoryEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    fun observeCachedLookupsOffline(): Flow<List<CachedLookupEntity>> =
        cachedLookupDao.observeRecentLookups()

    fun observeApprovedReports(): Flow<List<CallerReport>> {
        val path = "callerReports"
        return db.collection(path)
            .whereEqualTo("moderationStatus", ReportModerationStatus.APPROVED.name)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CallerReport::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    fun observeVerifiedBusinesses(): Flow<List<VerifiedBusiness>> {
        val path = "verifiedBusinesses"
        return db.collection(path)
            .whereEqualTo("verified", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VerifiedBusiness::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    suspend fun lookupNumber(
        rawInput: String,
        saveToHistory: Boolean = true
    ): Result<NumberLookupResult> {
        val analysis = BangladeshPhoneIntelligence.analyze(rawInput)
        if (!analysis.isValid) {
            return Result.failure(IllegalArgumentException(analysis.validationError ?: "Invalid number"))
        }
        val normalized = analysis.normalizedE164
        val docKey = normalized.removePrefix("+")

        return try {
            val uid = requireUserId()
            val businessSnap = db.collection("verifiedBusinesses")
                .whereEqualTo("verified", true)
                .whereEqualTo("normalizedNumber", normalized)
                .get()
                .await()
            val business = businessSnap.toObjects(
                VerifiedBusiness::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).firstOrNull()

            val reportsSnap = db.collection("callerReports")
                .whereEqualTo("moderationStatus", ReportModerationStatus.APPROVED.name)
                .whereEqualTo("normalizedNumber", normalized)
                .get()
                .await()
            val reports = reportsSnap.toObjects(
                CallerReport::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.upvotes - it.downvotes }

            val risk = BangladeshPhoneIntelligence.assessRisk(reports)
            val historyDocRef = db.collection("users").document(uid)
                .collection("lookupHistory").document(docKey)
            val existingHistory = historyDocRef.get().await()
            val isFavorite = existingHistory.getBoolean("favorite") ?: false
            val topLabel = business?.businessName
                ?: reports.firstOrNull()?.callerLabel
                ?: analysis.originalOperator

            if (saveToHistory) {
                val now = FieldValue.serverTimestamp()
                if (existingHistory.exists()) {
                    historyDocRef.update(
                        mapOf(
                            "originalOperator" to analysis.originalOperator,
                            "riskLevel" to risk.level.name,
                            "callerLabel" to topLabel.take(80),
                            "updatedAt" to now
                        )
                    ).await()
                } else {
                    historyDocRef.set(
                        mapOf(
                            "userId" to uid,
                            "normalizedNumber" to normalized,
                            "originalOperator" to analysis.originalOperator,
                            "riskLevel" to risk.level.name,
                            "callerLabel" to topLabel.take(80),
                            "favorite" to false,
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                    ).await()
                }
            }

            // Cache public summary locally in Room for offline resilience & CallScreeningService
            val nowMs = System.currentTimeMillis()
            cachedLookupDao.upsertLookup(
                CachedLookupEntity(
                    normalizedNumber = normalized,
                    originalOperator = analysis.originalOperator,
                    riskLevel = risk.level.name,
                    callerLabel = topLabel,
                    favorite = isFavorite,
                    updatedAtMillis = nowMs,
                    expiresAtMillis = nowMs + 7 * 24 * 60 * 60 * 1000L
                )
            )
            cachedCallerDao.upsertCaller(
                CachedCallerEntity(
                    normalizedNumber = normalized,
                    callerLabel = topLabel,
                    category = business?.category ?: reports.firstOrNull()?.category ?: ReportCategory.UNKNOWN.name,
                    reportCount = reports.size,
                    spamCount = risk.spamReports,
                    riskLevel = risk.level.name,
                    isVerifiedBusiness = business != null,
                    cachedAtMillis = nowMs
                )
            )

            Result.success(
                NumberLookupResult(
                    analysis = analysis,
                    verifiedBusiness = business,
                    reports = reports,
                    riskAssessment = risk,
                    isFavorite = isFavorite,
                    fromOfflineCache = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "lookup/$normalized")
            // Fallback to Room cache if offline
            val cachedCaller = cachedCallerDao.getCaller(normalized)
            if (cachedCaller != null) {
                val fallbackAssessment = BangladeshPhoneIntelligence.assessRisk(emptyList()).copy(
                    level = com.example.domain.model.RiskLevel.fromRaw(cachedCaller.riskLevel),
                    totalReports = cachedCaller.reportCount,
                    spamReports = cachedCaller.spamCount,
                    basisExplanation = "Showing locally cached public intelligence while offline."
                )
                Result.success(
                    NumberLookupResult(
                        analysis = analysis,
                        verifiedBusiness = null,
                        reports = emptyList(),
                        riskAssessment = fallbackAssessment,
                        isFavorite = false,
                        fromOfflineCache = true
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun toggleFavorite(
        normalizedNumber: String,
        originalOperator: String,
        riskLevel: String,
        callerLabel: String,
        favorite: Boolean
    ): Result<Unit> {
        val docKey = normalizedNumber.removePrefix("+")
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/lookupHistory/$docKey"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("lookupHistory").document(docKey)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "normalizedNumber" to normalizedNumber,
                        "originalOperator" to originalOperator.take(60),
                        "riskLevel" to riskLevel,
                        "callerLabel" to callerLabel.take(80),
                        "favorite" to favorite,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHistoryEntry(lookupId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/lookupHistory/$lookupId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("lookupHistory").document(lookupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearLocalCaches() {
        cachedLookupDao.clearAll()
        cachedCallerDao.clearAll()
    }

    suspend fun submitCallerReport(
        rawNumber: String,
        category: ReportCategory,
        callerLabel: String,
        description: String,
        evidenceNote: String
    ): Result<Unit> {
        val path = "callerReports"
        return try {
            val user = auth.currentUser ?: error("Google Sign-In required.")
            val normalized = BangladeshPhoneIntelligence.normalizeToE164(rawNumber)
                ?: throw IllegalArgumentException("Enter a valid Bangladesh mobile number.")
            val cleanLabel = callerLabel.trim().take(80)
            val cleanDesc = description.trim().take(500)
            require(cleanLabel.isNotEmpty()) { "Caller label is required." }
            require(cleanDesc.length >= 3) { "Description must be at least 3 characters." }

            val docRef = db.collection(path).document()
            val payload = mapOf(
                "authorId" to user.uid,
                "authorName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Verified User").take(80),
                "normalizedNumber" to normalized,
                "category" to category.name,
                "callerLabel" to cleanLabel,
                "description" to cleanDesc,
                "evidenceNote" to evidenceNote.trim().takeIf { it.isNotEmpty() }?.take(300),
                "moderationStatus" to ReportModerationStatus.APPROVED.name,
                "upvotes" to 0L,
                "downvotes" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun voteOrFlagReport(reportId: String, voteType: String): Result<Unit> {
        val path = "callerReports/$reportId"
        return try {
            val uid = requireUserId()
            require(voteType in listOf("UP", "DOWN", "FLAG_INACCURATE"))
            val voteRef = db.collection("callerReports").document(reportId)
                .collection("votes").document(uid)
            val existingVote = voteRef.get().await()
            if (existingVote.exists()) {
                return Result.failure(IllegalStateException("You already submitted feedback on this report."))
            }

            voteRef.set(
                mapOf(
                    "voterId" to uid,
                    "voteType" to voteType,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val reportUpdates = when (voteType) {
                "UP" -> mapOf(
                    "upvotes" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                "DOWN" -> mapOf(
                    "downvotes" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                else -> mapOf(
                    "moderationStatus" to ReportModerationStatus.INACCURATE_FLAGGED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("callerReports").document(reportId).update(reportUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
