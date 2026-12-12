package com.example.data.repository

import android.util.Log
import com.example.core.utils.OperationType
import com.example.core.utils.handleFirestoreError
import com.example.core.utils.unwrapFirestoreError
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.GET, path)
                }
                throw root
            }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "LocateBD User").take(80)
                val email = (user.email ?: "user@locatebd.app").take(150)
                val payload = mapOf(
                    "userId" to user.uid,
                    "fullName" to displayName,
                    "email" to email,
                    "photoUrl" to (user.photoUrl?.toString()?.take(500)),
                    "preferredLanguage" to AppLanguage.ENGLISH.code,
                    "themeMode" to ThemeMode.DARK.name,
                    "biometricEnabled" to false,
                    "notificationsEnabled" to true,
                    "callScreeningEnabled" to false,
                    "role" to "USER",
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        fullName: String,
        phoneNumber: String,
        photoUrl: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = auth.currentUser?.uid ?: error("Authentication required.")
            check(uid == userId) { "Cannot update another user's profile." }
            val trimmedName = fullName.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Full name cannot be empty." }
            val trimmedPhone = phoneNumber.trim().take(20)

            val updates = mutableMapOf<String, Any>(
                "fullName" to trimmedName,
                "phoneNumber" to trimmedPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                updates["photoUrl"] = photoUrl.take(500)
            }
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        preferredLanguage: String? = null,
        themeMode: String? = null,
        biometricEnabled: Boolean? = null,
        notificationsEnabled: Boolean? = null,
        callScreeningEnabled: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = auth.currentUser?.uid ?: error("Authentication required.")
            check(uid == userId) { "Cannot update another user's preferences." }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            preferredLanguage?.let { updates["preferredLanguage"] = it }
            themeMode?.let { updates["themeMode"] = it }
            biometricEnabled?.let { updates["biometricEnabled"] = it }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            callScreeningEnabled?.let { updates["callScreeningEnabled"] = it }

            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = auth.currentUser?.uid ?: error("Authentication required.")
            check(uid == userId) { "Cannot delete another user's account." }
            db.collection("users").document(userId).delete().await()
            Log.i("AuthRepository", "Deleted user profile document for $userId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "armantshirtdesign@gmail.com"
    }
}
