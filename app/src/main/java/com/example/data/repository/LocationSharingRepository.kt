package com.example.data.repository

import com.example.core.security.SecurityUtils
import com.example.core.utils.OperationType
import com.example.core.utils.handleFirestoreError
import com.example.core.utils.unwrapFirestoreError
import com.example.domain.model.InvitationStatus
import com.example.domain.model.LocationInvitation
import com.example.domain.model.LocationSession
import com.example.domain.model.SessionStatus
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

class LocationSharingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    fun observeSentInvitations(userId: String): Flow<List<LocationInvitation>> {
        val path = "locationInvitations"
        return db.collection(path)
            .whereEqualTo("requesterId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LocationInvitation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    fun observeReceivedInvitations(userId: String): Flow<List<LocationInvitation>> {
        val path = "locationInvitations"
        return db.collection(path)
            .whereEqualTo("recipientId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LocationInvitation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    fun observeMySharedSessions(userId: String): Flow<List<LocationSession>> {
        val path = "locationSessions"
        return db.collection(path)
            .whereEqualTo("ownerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LocationSession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    fun observeSharedWithMeSessions(userId: String): Flow<List<LocationSession>> {
        val path = "locationSessions"
        return db.collection(path)
            .whereEqualTo("viewerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LocationSession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    suspend fun createInvitation(
        recipientRawPhone: String,
        durationMinutes: Int,
        purposeNote: String
    ): Result<LocationInvitation> {
        val path = "locationInvitations"
        return try {
            val user = auth.currentUser ?: error("Google Sign-In required.")
            val normalized = BangladeshPhoneIntelligence.normalizeToE164(recipientRawPhone)
                ?: throw IllegalArgumentException("Enter a valid Bangladesh phone number (+8801XXXXXXXXX).")
            require(durationMinutes in 5..1440) { "Duration must be between 5 minutes and 24 hours." }

            val tokenId = SecurityUtils.generateSecureInviteToken(20)
            val tokenHash = SecurityUtils.sha256Hex(tokenId)
            val expiresAtMillis = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            val requesterName = (user.displayName?.takeIf { it.isNotBlank() } ?: "LocateBD User").take(80)
            val cleanNote = purposeNote.trim().take(200)

            val docRef = db.collection(path).document(tokenId)
            val payload = mapOf(
                "requesterId" to user.uid,
                "requesterName" to requesterName,
                "recipientPhone" to normalized,
                "inviteTokenHash" to tokenHash,
                "purposeNote" to cleanNote.takeIf { it.isNotEmpty() },
                "durationMinutes" to durationMinutes.toLong(),
                "status" to InvitationStatus.PENDING.name,
                "expiresAtMillis" to expiresAtMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            val created = LocationInvitation(
                id = tokenId,
                requesterId = user.uid,
                requesterName = requesterName,
                recipientPhone = normalized,
                inviteTokenHash = tokenHash,
                purposeNote = cleanNote,
                durationMinutes = durationMinutes.toLong(),
                status = InvitationStatus.PENDING.name,
                expiresAtMillis = expiresAtMillis
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun getInvitationByToken(rawInput: String): Result<LocationInvitation> {
        val tokenId = rawInput.trim()
            .removePrefix("locatebd://invite/")
            .substringBefore("?")
            .trim()
        val path = "locationInvitations/$tokenId"
        return try {
            requireUserId()
            require(tokenId.length >= 12) { "Invitation code must be at least 12 characters." }
            val snap = db.collection("locationInvitations").document(tokenId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Invitation not found or has been deleted."))
            }
            val inv = snap.toObject(
                LocationInvitation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Unable to read invitation."))

            if (inv.expiresAtMillis in 1 until System.currentTimeMillis() &&
                inv.status == InvitationStatus.PENDING.name
            ) {
                return Result.failure(IllegalStateException("This invitation link has expired."))
            }
            Result.success(inv)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Explicit recipient consent: marks invitation ACCEPTED and creates an authorized ACTIVE session.
     * Note: GPS sharing only begins once recipient grants Android location permission and starts the service.
     */
    suspend fun acceptInvitationAndCreateSession(invitation: LocationInvitation): Result<LocationSession> {
        val invPath = "locationInvitations/${invitation.id}"
        return try {
            val user = auth.currentUser ?: error("Google Sign-In required.")
            require(invitation.status == InvitationStatus.PENDING.name) {
                "Invitation is no longer pending."
            }
            if (invitation.expiresAtMillis in 1 until System.currentTimeMillis()) {
                return Result.failure(IllegalStateException("Invitation has expired."))
            }

            val ownerName = (user.displayName?.takeIf { it.isNotBlank() } ?: "LocateBD User").take(80)
            db.collection("locationInvitations").document(invitation.id).update(
                mapOf(
                    "recipientId" to user.uid,
                    "status" to InvitationStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val sessionId = SecurityUtils.generateSecureInviteToken(20)
            val expiresAtMillis = System.currentTimeMillis() + (invitation.durationMinutes * 60_000L)
            val sessionRef = db.collection("locationSessions").document(sessionId)
            sessionRef.set(
                mapOf(
                    "ownerId" to user.uid,
                    "ownerName" to ownerName,
                    "viewerId" to invitation.requesterId,
                    "viewerName" to invitation.requesterName.take(80),
                    "invitationId" to invitation.id,
                    "status" to SessionStatus.ACTIVE.name,
                    "durationMinutes" to invitation.durationMinutes,
                    "latitude" to 0.0,
                    "longitude" to 0.0,
                    "accuracyMeters" to 0.0,
                    "hasLocationFix" to false,
                    "expiresAtMillis" to expiresAtMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val session = LocationSession(
                id = sessionId,
                ownerId = user.uid,
                ownerName = ownerName,
                viewerId = invitation.requesterId,
                viewerName = invitation.requesterName,
                invitationId = invitation.id,
                status = SessionStatus.ACTIVE.name,
                durationMinutes = invitation.durationMinutes,
                latitude = 0.0,
                longitude = 0.0,
                accuracyMeters = 0.0,
                hasLocationFix = false,
                expiresAtMillis = expiresAtMillis
            )
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, invPath)
            Result.failure(e)
        }
    }

    suspend fun rejectInvitation(invitationId: String): Result<Unit> {
        val path = "locationInvitations/$invitationId"
        return try {
            val uid = requireUserId()
            db.collection("locationInvitations").document(invitationId).update(
                mapOf(
                    "recipientId" to uid,
                    "status" to InvitationStatus.REJECTED.name,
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

    suspend fun cancelPendingInvitation(invitationId: String): Result<Unit> {
        val path = "locationInvitations/$invitationId"
        return try {
            requireUserId()
            db.collection("locationInvitations").document(invitationId).update(
                mapOf(
                    "status" to InvitationStatus.REVOKED.name,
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

    suspend fun pushLiveLocation(
        sessionId: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double
    ): Result<Unit> {
        val path = "locationSessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("locationSessions").document(sessionId)
            val snap = ref.get().await()
            val status = snap.getString("status")
            val ownerId = snap.getString("ownerId")
            val expiresAt = snap.getLong("expiresAtMillis") ?: 0L

            if (ownerId != uid || status != SessionStatus.ACTIVE.name) {
                return Result.failure(IllegalStateException("Session is no longer active."))
            }
            if (expiresAt in 1 until System.currentTimeMillis()) {
                stopOrRevokeSession(sessionId, SessionStatus.EXPIRED)
                return Result.failure(IllegalStateException("Session has expired."))
            }

            ref.update(
                mapOf(
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "accuracyMeters" to accuracyMeters.coerceIn(0.0, 50000.0),
                    "hasLocationFix" to true,
                    "lastLocationAt" to FieldValue.serverTimestamp(),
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

    suspend fun stopOrRevokeSession(sessionId: String, newStatus: SessionStatus): Result<Unit> {
        val path = "locationSessions/$sessionId"
        return try {
            requireUserId()
            require(newStatus in listOf(SessionStatus.STOPPED, SessionStatus.REVOKED, SessionStatus.EXPIRED))
            db.collection("locationSessions").document(sessionId).update(
                mapOf(
                    "status" to newStatus.name,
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

    suspend fun deleteSessionRecord(sessionId: String): Result<Unit> {
        val path = "locationSessions/$sessionId"
        return try {
            requireUserId()
            db.collection("locationSessions").document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
