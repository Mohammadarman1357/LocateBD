package com.example.data.demo

import com.example.domain.model.CallerReport
import com.example.domain.model.LocationInvitation
import com.example.domain.model.LocationSession
import com.example.domain.model.ReportCategory
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.SessionStatus
import com.example.domain.model.VerifiedBusiness

/**
 * Isolated demonstration dataset for previewing LocateBD features.
 * Every record is explicitly labeled [DEMO] and never mixed with production Firestore records.
 */
object DemoDataProvider {

    val demoBusinesses: List<VerifiedBusiness> = listOf(
        VerifiedBusiness(
            id = "demo_biz_1",
            normalizedNumber = "+8801711000999",
            businessName = "[DEMO] Dhaka Metro Parcel Express",
            category = "Courier & Delivery",
            publicAddress = "House 14, Road 6, Dhanmondi, Dhaka 1205",
            division = "Dhaka",
            verified = true
        ),
        VerifiedBusiness(
            id = "demo_biz_2",
            normalizedNumber = "+8801819000888",
            businessName = "[DEMO] Chattogram Port Logistics Desk",
            category = "Logistics & Freight",
            publicAddress = "Agrabad Commercial Area, Chattogram 4100",
            division = "Chattogram",
            verified = true
        ),
        VerifiedBusiness(
            id = "demo_biz_3",
            normalizedNumber = "+8801550000162",
            businessName = "[DEMO] Citizen Helpline Support Desk",
            category = "Public Information",
            publicAddress = "Sher-e-Bangla Nagar, Dhaka 1207",
            division = "Dhaka",
            verified = true
        )
    )

    val demoReports: List<CallerReport> = listOf(
        CallerReport(
            id = "demo_rep_1",
            authorId = "demo_community",
            authorName = "Community Contributor",
            normalizedNumber = "+8801912345678",
            category = ReportCategory.FRAUD_ATTEMPT.name,
            callerLabel = "[DEMO] Fake Mobile Wallet Verification",
            description = "[DEMO] Caller claimed account verification and requested a 6-digit PIN/OTP.",
            evidenceNote = "Sample training report for Demo Mode",
            moderationStatus = ReportModerationStatus.APPROVED.name,
            upvotes = 24,
            downvotes = 1
        ),
        CallerReport(
            id = "demo_rep_2",
            authorId = "demo_community",
            authorName = "Community Contributor",
            normalizedNumber = "+8801678901234",
            category = ReportCategory.TELEMARKETING.name,
            callerLabel = "[DEMO] Unsolicited Promo Offer",
            description = "[DEMO] Repeated automated promotional offers during evening hours.",
            evidenceNote = "",
            moderationStatus = ReportModerationStatus.APPROVED.name,
            upvotes = 9,
            downvotes = 2
        ),
        CallerReport(
            id = "demo_rep_3",
            authorId = "demo_community",
            authorName = "Community Contributor",
            normalizedNumber = "+8801711000999",
            category = ReportCategory.DELIVERY.name,
            callerLabel = "[DEMO] Parcel Delivery Rider",
            description = "[DEMO] Legitimate parcel drop-off confirmation call in Dhanmondi.",
            evidenceNote = "",
            moderationStatus = ReportModerationStatus.APPROVED.name,
            upvotes = 17,
            downvotes = 0
        )
    )

    fun demoActiveSession(nowMillis: Long = System.currentTimeMillis()): LocationSession =
        LocationSession(
            id = "demo_session_dhaka",
            ownerId = "demo_owner",
            ownerName = "[DEMO] Simulated Trusted Contact",
            viewerId = "demo_viewer",
            viewerName = "You (Demo Preview)",
            invitationId = "demo_invite_dhaka_01",
            status = SessionStatus.ACTIVE.name,
            durationMinutes = 30L,
            latitude = 23.7937,
            longitude = 90.4066,
            accuracyMeters = 18.0,
            hasLocationFix = true,
            expiresAtMillis = nowMillis + 30 * 60 * 1000L
        )

    fun demoPendingInvitation(nowMillis: Long = System.currentTimeMillis()): LocationInvitation =
        LocationInvitation(
            id = "demo_invite_sample_1",
            requesterId = "demo_requester",
            requesterName = "[DEMO] Nusrat Jahan",
            recipientPhone = "+8801712345678",
            inviteTokenHash = "demo_hash",
            purposeNote = "[DEMO] Meeting pickup near Banani Road 11",
            durationMinutes = 30L,
            status = "PENDING",
            expiresAtMillis = nowMillis + 15 * 60 * 1000L
        )
}
