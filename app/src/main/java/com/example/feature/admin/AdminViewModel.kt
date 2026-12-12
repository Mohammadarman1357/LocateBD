package com.example.feature.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.utils.unwrapFirestoreError
import com.example.data.repository.AdminRepository
import com.example.domain.model.AdminAuditLog
import com.example.domain.model.CallerReport
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    val allReports: StateFlow<UiState<List<CallerReport>>> = adminRepository.observeAllReportsForModeration()
        .map<List<CallerReport>, UiState<List<CallerReport>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Admin reports error", root)
            emit(UiState.Error(root.message ?: "Admin access required"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allUsers: StateFlow<UiState<List<UserProfile>>> = adminRepository.observeAllUsers()
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Admin users error", root)
            emit(UiState.Error(root.message ?: "Admin access required"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val auditLogs: StateFlow<List<AdminAuditLog>> = adminRepository.observeAuditLogs()
        .catch { err ->
            Log.w(TAG, "Admin audit logs error", unwrapFirestoreError(err))
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun moderateReport(reportId: String, status: ReportModerationStatus) {
        viewModelScope.launch {
            adminRepository.moderateReport(reportId, status).fold(
                onSuccess = { _statusMessage.value = "Report marked ${status.name}" },
                onFailure = { _statusMessage.value = it.message ?: "Moderation failed" }
            )
        }
    }

    fun toggleUserSuspension(user: UserProfile) {
        val next = if (user.accountStatus == "SUSPENDED") "ACTIVE" else "SUSPENDED"
        viewModelScope.launch {
            adminRepository.setUserAccountStatus(user.userId, next).fold(
                onSuccess = { _statusMessage.value = "${user.fullName} set to $next" },
                onFailure = { _statusMessage.value = it.message ?: "Failed to update user" }
            )
        }
    }

    fun addVerifiedBusiness(
        rawNumber: String,
        businessName: String,
        category: String,
        publicAddress: String,
        division: String
    ) {
        viewModelScope.launch {
            adminRepository.addVerifiedBusiness(
                rawNumber, businessName, category, publicAddress, division
            ).fold(
                onSuccess = { _statusMessage.value = "Verified business added to directory" },
                onFailure = { _statusMessage.value = it.message ?: "Failed to add business" }
            )
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    companion object {
        private const val TAG = "AdminViewModel"
    }
}
