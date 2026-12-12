package com.example

import com.example.core.security.SecurityUtils
import com.example.domain.model.CallerReport
import com.example.domain.model.ReportCategory
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.RiskLevel
import com.example.domain.phone.BangladeshPhoneIntelligence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BangladeshPhoneIntelligenceTest {

    @Test
    fun `normalizes valid Bangladesh number formats`() {
        val local = BangladeshPhoneIntelligence.analyze("01712-345 678")
        val intlPlus = BangladeshPhoneIntelligence.analyze("+8801712345678")
        val intlNoPlus = BangladeshPhoneIntelligence.analyze("8801712345678")

        assertTrue(local.isValid)
        assertTrue(intlPlus.isValid)
        assertTrue(intlNoPlus.isValid)
        assertEquals("+8801712345678", local.normalizedE164)
        assertEquals("+8801712345678", intlPlus.normalizedE164)
        assertEquals("+8801712345678", intlNoPlus.normalizedE164)
        assertEquals("01712-345678", local.formattedNational)
        assertEquals("017", local.prefix)
        assertEquals("Grameenphone", local.originalOperator)
        assertTrue(local.mnpNotice.contains("MNP"))
    }

    @Test
    fun `maps all Bangladesh mobile operator prefixes accurately`() {
        assertEquals("Grameenphone", BangladeshPhoneIntelligence.analyze("01311223344").originalOperator)
        assertEquals("Banglalink", BangladeshPhoneIntelligence.analyze("01411223344").originalOperator)
        assertEquals("Teletalk", BangladeshPhoneIntelligence.analyze("01511223344").originalOperator)
        assertEquals("Robi / Airtel", BangladeshPhoneIntelligence.analyze("01611223344").originalOperator)
        assertEquals("Grameenphone", BangladeshPhoneIntelligence.analyze("01711223344").originalOperator)
        assertEquals("Robi", BangladeshPhoneIntelligence.analyze("01811223344").originalOperator)
        assertEquals("Banglalink", BangladeshPhoneIntelligence.analyze("01911223344").originalOperator)
    }

    @Test
    fun `rejects invalid or non-BD numbers`() {
        val short = BangladeshPhoneIntelligence.analyze("0171234")
        val wrongPrefix = BangladeshPhoneIntelligence.analyze("01212345678")
        val foreign = BangladeshPhoneIntelligence.analyze("+14155551234")

        assertFalse(short.isValid)
        assertFalse(wrongPrefix.isValid)
        assertFalse(foreign.isValid)
    }

    @Test
    fun `computes transparent risk level from community reports`() {
        val noReports = BangladeshPhoneIntelligence.assessRisk(emptyList())
        assertEquals(RiskLevel.NO_REPORTS, noReports.level)

        val highRisk = BangladeshPhoneIntelligence.assessRisk(
            listOf(
                CallerReport(
                    id = "r1",
                    normalizedNumber = "+8801712345678",
                    category = ReportCategory.FRAUD_ATTEMPT.name,
                    upvotes = 4L,
                    downvotes = 0L
                )
            )
        )
        assertEquals(RiskLevel.HIGH_RISK, highRisk.level)

        val lowRiskBusiness = BangladeshPhoneIntelligence.assessRisk(
            listOf(
                CallerReport(
                    id = "r2",
                    normalizedNumber = "+8801712345678",
                    category = ReportCategory.BUSINESS.name,
                    upvotes = 2L,
                    downvotes = 0L
                )
            )
        )
        assertEquals(RiskLevel.LOW_RISK, lowRiskBusiness.level)

        val flaggedReview = BangladeshPhoneIntelligence.assessRisk(
            listOf(
                CallerReport(
                    id = "r3",
                    normalizedNumber = "+8801712345678",
                    category = ReportCategory.SUSPECTED_SCAM.name,
                    moderationStatus = ReportModerationStatus.INACCURATE_FLAGGED.name
                )
            )
        )
        assertEquals(RiskLevel.UNDER_REVIEW, flaggedReview.level)
    }

    @Test
    fun `generates cryptographically strong unique invite tokens`() {
        val tokenA = SecurityUtils.generateSecureInviteToken()
        val tokenB = SecurityUtils.generateSecureInviteToken()

        assertTrue(tokenA.length >= 20)
        assertNotEquals(tokenA, tokenB)
        assertEquals(64, SecurityUtils.sha256Hex(tokenA).length)
    }
}
