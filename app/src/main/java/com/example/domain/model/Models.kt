package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা")
}

enum class RiskLevel(val labelEn: String, val labelBn: String) {
    NO_REPORTS("No Reports Found", "কোনো রিপোর্ট পাওয়া যায়নি"),
    LOW_RISK("Low Risk", "কম ঝুঁকি"),
    MODERATE_RISK("Moderate Risk", "মাঝারি ঝুঁকি"),
    HIGH_RISK("High Risk", "উচ্চ ঝুঁকি"),
    UNDER_REVIEW("Under Review", "পর্যালোচনাধীন");

    companion object {
        fun fromRaw(raw: String?): RiskLevel =
            entries.firstOrNull { it.name == raw } ?: NO_REPORTS
    }
}

enum class ReportCategory(val labelEn: String, val labelBn: String) {
    BUSINESS("Business", "ব্যবসা"),
    CUSTOMER_SUPPORT("Customer Support", "কাস্টমার সাপোর্ট"),
    DELIVERY("Delivery", "ডেলিভারি"),
    TELEMARKETING("Telemarketing", "টেলিমার্কেটিং"),
    SUSPECTED_SCAM("Suspected Scam", "সন্দেহভাজন স্ক্যাম"),
    FRAUD_ATTEMPT("Fraud Attempt", "প্রতারণার চেষ্টা"),
    UNKNOWN("Unknown", "অজানা"),
    OTHER("Other", "অন্যান্য");

    companion object {
        fun fromRaw(raw: String?): ReportCategory =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class ReportModerationStatus {
    PENDING, APPROVED, REJECTED, INACCURATE_FLAGGED;

    companion object {
        fun fromRaw(raw: String?): ReportModerationStatus =
            entries.firstOrNull { it.name == raw } ?: APPROVED
    }
}

enum class InvitationStatus {
    PENDING, ACCEPTED, REJECTED, EXPIRED, REVOKED;

    companion object {
        fun fromRaw(raw: String?): InvitationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SessionStatus {
    ACTIVE, STOPPED, REVOKED, EXPIRED;

    companion object {
        fun fromRaw(raw: String?): SessionStatus =
            entries.firstOrNull { it.name == raw } ?: STOPPED
    }
}

enum class NotificationCategory {
    INVITATION_NEW,
    INVITATION_ACCEPTED,
    INVITATION_REJECTED,
    SHARING_STARTED,
    SHARING_STOPPED,
    SESSION_EXPIRED,
    MODERATION_UPDATE,
    SECURITY_ALERT;

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SECURITY_ALERT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val photoUrl: String = "",
    val preferredLanguage: String = "en",
    val themeMode: String = "DARK",
    val biometricEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val callScreeningEnabled: Boolean = false,
    val role: String = "USER",
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LookupHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val normalizedNumber: String = "",
    val originalOperator: String = "",
    val riskLevel: String = RiskLevel.NO_REPORTS.name,
    val callerLabel: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallerReport(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val normalizedNumber: String = "",
    val category: String = ReportCategory.UNKNOWN.name,
    val callerLabel: String = "",
    val description: String = "",
    val evidenceNote: String = "",
    val moderationStatus: String = ReportModerationStatus.APPROVED.name,
    val upvotes: Long = 0L,
    val downvotes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerifiedBusiness(
    @DocumentId val id: String = "",
    val normalizedNumber: String = "",
    val businessName: String = "",
    val category: String = "",
    val publicAddress: String = "",
    val division: String = "",
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LocationInvitation(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val recipientPhone: String = "",
    val recipientId: String = "",
    val inviteTokenHash: String = "",
    val purposeNote: String = "",
    val durationMinutes: Long = 30L,
    val status: String = InvitationStatus.PENDING.name,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LocationSession(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val viewerId: String = "",
    val viewerName: String = "",
    val invitationId: String = "",
    val status: String = SessionStatus.ACTIVE.name,
    val durationMinutes: Long = 30L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Double = 0.0,
    val hasLocationFix: Boolean = false,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val lastLocationAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.SECURITY_ALERT.name,
    val relatedId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class BangladeshDivision(
    val nameEn: String,
    val nameBn: String,
    val latitude: Double,
    val longitude: Double,
    val regionCode: String
)

object BangladeshGeography {
    val divisions: List<BangladeshDivision> = listOf(
        BangladeshDivision("Dhaka", "ঢাকা", 23.8103, 90.4125, "DHK"),
        BangladeshDivision("Chattogram", "চট্টগ্রাম", 22.3569, 91.7832, "CTG"),
        BangladeshDivision("Sylhet", "সিলেট", 24.8949, 91.8687, "SYL"),
        BangladeshDivision("Rajshahi", "রাজশাহী", 24.3745, 88.6042, "RAJ"),
        BangladeshDivision("Khulna", "খুলনা", 22.8456, 89.5403, "KHL"),
        BangladeshDivision("Barishal", "বরিশাল", 22.7010, 90.3535, "BAR"),
        BangladeshDivision("Rangpur", "রংপুর", 25.7439, 89.2752, "RNG"),
        BangladeshDivision("Mymensingh", "ময়মনসিংহ", 24.7471, 90.4203, "MYM")
    )
}
