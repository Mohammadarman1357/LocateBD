package com.example.feature.main

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.AppPreferences
import com.example.core.datastore.PreferencesManager
import com.example.core.network.NetworkMonitor
import com.example.core.utils.unwrapFirestoreError
import com.example.data.demo.DemoDataProvider
import com.example.data.local.CachedLookupEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.LocationSharingRepository
import com.example.data.repository.LookupAndCallerRepository
import com.example.data.repository.NotificationRepository
import com.example.data.repository.NumberLookupResult
import com.example.domain.model.AppLanguage
import com.example.domain.model.CallerReport
import com.example.domain.model.LocationInvitation
import com.example.domain.model.LocationSession
import com.example.domain.model.LookupHistoryEntry
import com.example.domain.model.NotificationCategory
import com.example.domain.model.ReportCategory
import com.example.domain.model.SessionStatus
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiState
import com.example.domain.model.UserNotification
import com.example.domain.model.UserProfile
import com.example.domain.model.VerifiedBusiness
import com.example.service.location.LiveLocationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LocateBdViewModel(
    private val currentUserId: String,
    private val authRepository: AuthRepository,
    private val lookupRepository: LookupAndCallerRepository,
    private val locationRepository: LocationSharingRepository,
    private val notificationRepository: NotificationRepository,
    private val preferencesManager: PreferencesManager,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesManager.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnlineState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val userProfile: StateFlow<UiState<UserProfile?>> = authRepository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val lookupHistory: StateFlow<UiState<List<LookupHistoryEntry>>> = lookupRepository.observeLookupHistory(currentUserId)
        .map<List<LookupHistoryEntry>, UiState<List<LookupHistoryEntry>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing lookup history", root)
            emit(UiState.Error(root.message ?: "Failed to load history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val offlineCachedLookups: StateFlow<List<CachedLookupEntity>> = lookupRepository.observeCachedLookupsOffline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val approvedReports: StateFlow<UiState<List<CallerReport>>> = lookupRepository.observeApprovedReports()
        .map<List<CallerReport>, UiState<List<CallerReport>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing reports", root)
            emit(UiState.Error(root.message ?: "Failed to load reports"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val verifiedBusinesses: StateFlow<List<VerifiedBusiness>> = lookupRepository.observeVerifiedBusinesses()
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing businesses", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sentInvitations: StateFlow<List<LocationInvitation>> = locationRepository.observeSentInvitations(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing sent invitations", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val receivedInvitations: StateFlow<List<LocationInvitation>> = locationRepository.observeReceivedInvitations(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing received invitations", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySharedSessions: StateFlow<List<LocationSession>> = locationRepository.observeMySharedSessions(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing my shared sessions", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sharedWithMeSessions: StateFlow<List<LocationSession>> = locationRepository.observeSharedWithMeSessions(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing shared with me sessions", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<UserNotification>> = notificationRepository.observeNotifications(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing notifications", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _searchInput = MutableStateFlow("")
    val searchInput: StateFlow<String> = _searchInput.asStateFlow()

    private val _lookupState = MutableStateFlow<UiState<NumberLookupResult>?>(null)
    val lookupState: StateFlow<UiState<NumberLookupResult>?> = _lookupState.asStateFlow()

    private val _inspectedInvitation = MutableStateFlow<UiState<LocationInvitation>?>(null)
    val inspectedInvitation: StateFlow<UiState<LocationInvitation>?> = _inspectedInvitation.asStateFlow()

    private val _lastCreatedInvitation = MutableStateFlow<LocationInvitation?>(null)
    val lastCreatedInvitation: StateFlow<LocationInvitation?> = _lastCreatedInvitation.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser()?.let { user ->
                authRepository.ensureUserProfile(user)
            }
        }
    }

    fun updateSearchInput(value: String) {
        _searchInput.value = value
    }

    fun analyzeNumber(rawInput: String = _searchInput.value) {
        _searchInput.value = rawInput
        viewModelScope.launch {
            _lookupState.value = UiState.Loading
            val res = lookupRepository.lookupNumber(rawInput, saveToHistory = true)
            res.fold(
                onSuccess = { result ->
                    if (preferences.value.demoModeEnabled && result.reports.isEmpty() && result.verifiedBusiness == null) {
                        val demoBiz = DemoDataProvider.demoBusinesses.firstOrNull {
                            it.normalizedNumber == result.analysis.normalizedE164
                        }
                        val demoReps = DemoDataProvider.demoReports.filter {
                            it.normalizedNumber == result.analysis.normalizedE164
                        }
                        val mergedRisk = if (demoReps.isNotEmpty()) {
                            com.example.domain.phone.BangladeshPhoneIntelligence.assessRisk(demoReps)
                        } else {
                            result.riskAssessment
                        }
                        _lookupState.value = UiState.Success(
                            result.copy(
                                verifiedBusiness = demoBiz,
                                reports = demoReps,
                                riskAssessment = mergedRisk
                            )
                        )
                    } else {
                        _lookupState.value = UiState.Success(result)
                    }
                },
                onFailure = { err ->
                    _lookupState.value = UiState.Error(err.message ?: "Lookup failed")
                }
            )
        }
    }

    fun toggleFavorite(result: NumberLookupResult) {
        viewModelScope.launch {
            val nextFav = !result.isFavorite
            val label = result.verifiedBusiness?.businessName
                ?: result.reports.firstOrNull()?.callerLabel
                ?: result.analysis.originalOperator
            val res = lookupRepository.toggleFavorite(
                normalizedNumber = result.analysis.normalizedE164,
                originalOperator = result.analysis.originalOperator,
                riskLevel = result.riskAssessment.level.name,
                callerLabel = label,
                favorite = nextFav
            )
            res.fold(
                onSuccess = {
                    _lookupState.value = UiState.Success(result.copy(isFavorite = nextFav))
                    _snackbarMessage.value = if (nextFav) "Saved to favorites" else "Removed from favorites"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Could not update favorite"
                }
            )
        }
    }

    fun deleteLookupHistory(id: String) {
        viewModelScope.launch {
            lookupRepository.deleteHistoryEntry(id).onFailure {
                _snackbarMessage.value = it.message ?: "Failed to delete history"
            }
        }
    }

    fun submitCallerReport(
        rawNumber: String,
        category: ReportCategory,
        callerLabel: String,
        description: String,
        evidenceNote: String
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = lookupRepository.submitCallerReport(
                rawNumber = rawNumber,
                category = category,
                callerLabel = callerLabel,
                description = description,
                evidenceNote = evidenceNote
            )
            _isActionBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = "Caller report published to community index."
                    notificationRepository.logNotification(
                        title = "Caller report submitted",
                        body = "Your report for $callerLabel has been added.",
                        category = NotificationCategory.MODERATION_UPDATE
                    )
                    if (_searchInput.value.isNotBlank()) {
                        analyzeNumber(_searchInput.value)
                    }
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Failed to submit report"
                }
            )
        }
    }

    fun voteOrFlagReport(reportId: String, voteType: String) {
        viewModelScope.launch {
            lookupRepository.voteOrFlagReport(reportId, voteType).fold(
                onSuccess = {
                    _snackbarMessage.value = when (voteType) {
                        "UP" -> "Upvoted report"
                        "DOWN" -> "Downvoted report"
                        else -> "Flagged for moderator review"
                    }
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Feedback could not be recorded"
                }
            )
        }
    }

    fun createLocationInvitation(
        recipientPhone: String,
        durationMinutes: Int,
        purposeNote: String
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = locationRepository.createInvitation(recipientPhone, durationMinutes, purposeNote)
            _isActionBusy.value = false
            res.fold(
                onSuccess = { inv ->
                    _lastCreatedInvitation.value = inv
                    _snackbarMessage.value = "Consent invitation created. Share the secure link with the recipient."
                    notificationRepository.logNotification(
                        title = "Location invitation created",
                        body = "Waiting for explicit recipient approval for $durationMinutes min.",
                        category = NotificationCategory.INVITATION_NEW,
                        relatedId = inv.id
                    )
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Failed to create invitation"
                }
            )
        }
    }

    fun clearLastCreatedInvitation() {
        _lastCreatedInvitation.value = null
    }

    fun inspectInvitationCode(codeOrLink: String) {
        viewModelScope.launch {
            _inspectedInvitation.value = UiState.Loading
            locationRepository.getInvitationByToken(codeOrLink).fold(
                onSuccess = { inv -> _inspectedInvitation.value = UiState.Success(inv) },
                onFailure = { err -> _inspectedInvitation.value = UiState.Error(err.message ?: "Invalid invitation") }
            )
        }
    }

    fun clearInspectedInvitation() {
        _inspectedInvitation.value = null
    }

    fun approveInvitationAndStartService(
        context: Context,
        invitation: LocationInvitation,
        onSessionStarted: (LocationSession) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = locationRepository.acceptInvitationAndCreateSession(invitation)
            _isActionBusy.value = false
            res.fold(
                onSuccess = { session ->
                    _inspectedInvitation.value = null
                    LiveLocationService.startSharing(
                        context = context,
                        sessionId = session.id,
                        expiresAtMillis = session.expiresAtMillis,
                        viewerName = session.viewerName
                    )
                    notificationRepository.logNotification(
                        title = "Live location sharing started",
                        body = "Approved sharing with ${session.viewerName} for ${session.durationMinutes} min.",
                        category = NotificationCategory.SHARING_STARTED,
                        relatedId = session.id
                    )
                    _snackbarMessage.value = "Live GPS sharing active with ${session.viewerName}."
                    onSessionStarted(session)
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Could not start location sharing"
                }
            )
        }
    }

    fun rejectInvitation(invitationId: String) {
        viewModelScope.launch {
            locationRepository.rejectInvitation(invitationId).fold(
                onSuccess = {
                    _inspectedInvitation.value = null
                    _snackbarMessage.value = "Invitation rejected."
                    notificationRepository.logNotification(
                        title = "Location invitation rejected",
                        body = "You declined a location-sharing request.",
                        category = NotificationCategory.INVITATION_REJECTED,
                        relatedId = invitationId
                    )
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Failed to reject invitation"
                }
            )
        }
    }

    fun cancelPendingInvitation(invitationId: String) {
        viewModelScope.launch {
            locationRepository.cancelPendingInvitation(invitationId).onFailure {
                _snackbarMessage.value = it.message ?: "Could not cancel invitation"
            }
        }
    }

    fun stopOrRevokeSession(context: Context, session: LocationSession, revoke: Boolean) {
        viewModelScope.launch {
            if (session.ownerId == currentUserId) {
                LiveLocationService.stopSharing(context, session.id)
            }
            val status = if (revoke) SessionStatus.REVOKED else SessionStatus.STOPPED
            locationRepository.stopOrRevokeSession(session.id, status).fold(
                onSuccess = {
                    _snackbarMessage.value = if (revoke) "Sharing access revoked immediately." else "Session stopped."
                    notificationRepository.logNotification(
                        title = "Location sharing ended",
                        body = "Session with ${if (session.ownerId == currentUserId) session.viewerName else session.ownerName} was ended.",
                        category = NotificationCategory.SHARING_STOPPED,
                        relatedId = session.id
                    )
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.message ?: "Failed to stop session"
                }
            )
        }
    }

    fun revokeAllActiveSharing(context: Context) {
        viewModelScope.launch {
            val activeMine = mySharedSessions.value.filter { it.status == SessionStatus.ACTIVE.name }
            activeMine.forEach { session ->
                LiveLocationService.stopSharing(context, session.id)
                locationRepository.stopOrRevokeSession(session.id, SessionStatus.REVOKED)
            }
            _snackbarMessage.value = "Revoked ${activeMine.size} active sharing session(s)."
        }
    }

    fun deleteSessionHistory(sessionId: String) {
        viewModelScope.launch {
            locationRepository.deleteSessionRecord(sessionId).onFailure {
                _snackbarMessage.value = it.message ?: "Could not delete session record"
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { notificationRepository.markAsRead(id) }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch { notificationRepository.deleteNotification(id) }
    }

    fun updateProfile(fullName: String, phoneNumber: String, photoUrl: String? = null) {
        viewModelScope.launch {
            authRepository.updateProfile(currentUserId, fullName, phoneNumber, photoUrl).fold(
                onSuccess = { _snackbarMessage.value = "Profile updated" },
                onFailure = { _snackbarMessage.value = it.message ?: "Failed to update profile" }
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
            authRepository.updatePreferences(currentUserId, themeMode = mode.name)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(language)
            authRepository.updatePreferences(currentUserId, preferredLanguage = language.code)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setBiometricLockEnabled(enabled)
            authRepository.updatePreferences(currentUserId, biometricEnabled = enabled)
        }
    }

    fun setCallScreeningEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setCallScreeningEnabled(enabled)
            authRepository.updatePreferences(currentUserId, callScreeningEnabled = enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            authRepository.updatePreferences(currentUserId, notificationsEnabled = enabled)
        }
    }

    fun setDemoModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDemoModeEnabled(enabled)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setReducedMotion(enabled)
        }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            lookupRepository.clearLocalCaches()
            _snackbarMessage.value = "Local offline cache cleared."
        }
    }

    fun buildPersonalDataExportJson(): String {
        val profile = (userProfile.value as? UiState.Success)?.data
        val history = (lookupHistory.value as? UiState.Success)?.data.orEmpty()
        return buildString {
            appendLine("{")
            appendLine("  \"app\": \"LocateBD\",")
            appendLine("  \"userId\": \"${profile?.userId ?: currentUserId}\",")
            appendLine("  \"fullName\": \"${profile?.fullName.orEmpty()}\",")
            appendLine("  \"email\": \"${profile?.email.orEmpty()}\",")
            appendLine("  \"phoneNumber\": \"${profile?.phoneNumber.orEmpty()}\",")
            appendLine("  \"lookupHistoryCount\": ${history.size},")
            appendLine("  \"mySharedSessionsCount\": ${mySharedSessions.value.size},")
            appendLine("  \"sharedWithMeCount\": ${sharedWithMeSessions.value.size}")
            appendLine("}")
        }
    }

    fun deleteAccountAndSignOut(onDeleted: () -> Unit) {
        viewModelScope.launch {
            lookupRepository.clearLocalCaches()
            authRepository.deleteAccountData(currentUserId).fold(
                onSuccess = { onDeleted() },
                onFailure = { _snackbarMessage.value = it.message ?: "Failed to delete account data" }
            )
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    companion object {
        private const val TAG = "LocateBdViewModel"
    }
}
