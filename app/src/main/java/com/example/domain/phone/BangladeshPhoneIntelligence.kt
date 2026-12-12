package com.example.domain.phone

import com.example.domain.model.CallerReport
import com.example.domain.model.ReportCategory
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.RiskLevel

data class OperatorAllocation(
    val prefix: String,
    val originalOperator: String,
    val shortCode: String,
    val networkTechnology: String
)

data class PhoneNumberAnalysis(
    val rawInput: String,
    val isValid: Boolean,
    val normalizedE164: String,
    val formattedNational: String,
    val formattedInternational: String,
    val localNumber: String,
    val prefix: String,
    val countryName: String,
    val countryCode: String,
    val originalOperator: String,
    val currentOperatorStatus: String,
    val mnpNotice: String,
    val numberingType: String,
    val validationError: String? = null
)

data class RiskAssessment(
    val level: RiskLevel,
    val confidencePercent: Int,
    val basisExplanation: String,
    val totalReports: Int,
    val spamReports: Int,
    val positiveReports: Int
)

object BangladeshPhoneIntelligence {

    val operatorAllocations: Map<String, OperatorAllocation> = mapOf(
        "013" to OperatorAllocation("013", "Grameenphone", "GP", "4G LTE / 5G Ready"),
        "017" to OperatorAllocation("017", "Grameenphone", "GP", "4G LTE / 5G Ready"),
        "014" to OperatorAllocation("014", "Banglalink", "BL", "4G LTE"),
        "019" to OperatorAllocation("019", "Banglalink", "BL", "4G LTE"),
        "016" to OperatorAllocation("016", "Robi / Airtel", "AT", "4G LTE"),
        "018" to OperatorAllocation("018", "Robi", "RB", "4G LTE"),
        "015" to OperatorAllocation("015", "Teletalk", "TT", "State Telecom (4G)")
    )

    private val bdMobileRegex = Regex("^01[3-9]\\d{8}$")

    /**
     * Normalizes Bangladeshi mobile numbers from +8801XXXXXXXXX, 8801XXXXXXXXX,
     * 01XXXXXXXXX, or formatted inputs with spaces/dashes into E.164 (+8801XXXXXXXXX).
     */
    fun normalizeToE164(input: String): String? {
        val cleaned = input.trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")

        val local = when {
            cleaned.startsWith("+880") -> "0" + cleaned.removePrefix("+880")
            cleaned.startsWith("880") && cleaned.length == 13 -> "0" + cleaned.removePrefix("880")
            cleaned.startsWith("01") -> cleaned
            cleaned.startsWith("1") && cleaned.length == 10 -> "0$cleaned"
            else -> return null
        }

        return if (bdMobileRegex.matches(local)) "+88$local" else null
    }

    /**
     * Converts any valid or partial Bangladeshi input into a visual display format (+880 1XXX-XXXXXX).
     */
    fun formatInputPreview(digitsOnly: String): String {
        val stripped = digitsOnly.filter { it.isDigit() }
        val local = when {
            stripped.startsWith("880") -> stripped.removePrefix("880")
            stripped.startsWith("0") -> stripped.removePrefix("0")
            else -> stripped
        }.take(10)

        return if (local.length <= 4) {
            local
        } else {
            "${local.take(4)}-${local.drop(4)}"
        }
    }

    fun analyze(input: String): PhoneNumberAnalysis {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return PhoneNumberAnalysis(
                rawInput = input,
                isValid = false,
                normalizedE164 = "",
                formattedNational = "",
                formattedInternational = "",
                localNumber = "",
                prefix = "",
                countryName = "Bangladesh",
                countryCode = "+880",
                originalOperator = "Unknown",
                currentOperatorStatus = "Unknown",
                mnpNotice = "",
                numberingType = "Bangladesh Mobile",
                validationError = "Enter a Bangladeshi mobile number (e.g., 017XXXXXXXX or +88017XXXXXXXX)."
            )
        }

        val normalized = normalizeToE164(trimmed)
        if (normalized == null) {
            return PhoneNumberAnalysis(
                rawInput = input,
                isValid = false,
                normalizedE164 = "",
                formattedNational = "",
                formattedInternational = "",
                localNumber = "",
                prefix = "",
                countryName = "Bangladesh",
                countryCode = "+880",
                originalOperator = "Unknown",
                currentOperatorStatus = "Unknown",
                mnpNotice = "",
                numberingType = "Invalid Format",
                validationError = "Invalid Bangladeshi mobile number. Valid prefixes are 013–019 with 11 local digits."
            )
        }

        val local = "0" + normalized.removePrefix("+880")
        val prefix = local.take(3)
        val allocation = operatorAllocations[prefix]
        val formattedNational = "${local.take(5)}-${local.drop(5)}"
        val formattedInternational = "+880 ${local.substring(1, 5)}-${local.drop(5)}"

        return PhoneNumberAnalysis(
            rawInput = input,
            isValid = true,
            normalizedE164 = normalized,
            formattedNational = formattedNational,
            formattedInternational = formattedInternational,
            localNumber = local,
            prefix = prefix,
            countryName = "Bangladesh",
            countryCode = "+880",
            originalOperator = allocation?.originalOperator ?: "Unknown Bangladesh Carrier",
            currentOperatorStatus = "Unknown (MNP Supported — requires live carrier HLR/MNP verification)",
            mnpNotice = "Bangladesh supports Mobile Number Portability (MNP). The $prefix prefix reflects the original BTRC allocation, not guaranteed proof of the current carrier.",
            numberingType = "Mobile (${allocation?.networkTechnology ?: "GSM/LTE"})",
            validationError = null
        )
    }

    /**
     * Computes risk level transparently from community reports without ever treating
     * zero reports as proof of safety.
     */
    fun assessRisk(reports: List<CallerReport>): RiskAssessment {
        if (reports.isEmpty()) {
            return RiskAssessment(
                level = RiskLevel.NO_REPORTS,
                confidencePercent = 0,
                basisExplanation = "No community reports found for this number yet. Absence of reports does not guarantee the caller is safe.",
                totalReports = 0,
                spamReports = 0,
                positiveReports = 0
            )
        }

        val flaggedCount = reports.count { it.moderationStatus == ReportModerationStatus.INACCURATE_FLAGGED.name }
        val activeReports = reports.filter { it.moderationStatus != ReportModerationStatus.REJECTED.name }

        if (activeReports.isNotEmpty() && flaggedCount >= activeReports.size) {
            return RiskAssessment(
                level = RiskLevel.UNDER_REVIEW,
                confidencePercent = 35,
                basisExplanation = "Existing reports have been flagged for inaccuracy and are currently under moderator review.",
                totalReports = activeReports.size,
                spamReports = 0,
                positiveReports = 0
            )
        }

        val spamCategories = setOf(
            ReportCategory.SUSPECTED_SCAM.name,
            ReportCategory.FRAUD_ATTEMPT.name,
            ReportCategory.TELEMARKETING.name
        )
        val positiveCategories = setOf(
            ReportCategory.BUSINESS.name,
            ReportCategory.CUSTOMER_SUPPORT.name,
            ReportCategory.DELIVERY.name
        )

        var spamWeight = 0L
        var positiveWeight = 0L
        var spamCount = 0
        var positiveCount = 0

        for (report in activeReports) {
            val netScore = (1 + report.upvotes - report.downvotes).coerceAtLeast(1)
            when {
                report.category == ReportCategory.FRAUD_ATTEMPT.name -> {
                    spamWeight += netScore * 3
                    spamCount++
                }
                report.category == ReportCategory.SUSPECTED_SCAM.name -> {
                    spamWeight += netScore * 2
                    spamCount++
                }
                report.category in spamCategories -> {
                    spamWeight += netScore
                    spamCount++
                }
                report.category in positiveCategories -> {
                    positiveWeight += netScore
                    positiveCount++
                }
            }
        }

        return when {
            spamWeight >= 6 || reports.any { it.category == ReportCategory.FRAUD_ATTEMPT.name && (it.upvotes - it.downvotes) >= 1 } -> {
                RiskAssessment(
                    level = RiskLevel.HIGH_RISK,
                    confidencePercent = (72 + (spamCount * 5)).coerceAtMost(96),
                    basisExplanation = "Classified High Risk based on $spamCount community scam/fraud report(s) and community verification votes.",
                    totalReports = activeReports.size,
                    spamReports = spamCount,
                    positiveReports = positiveCount
                )
            }
            spamWeight >= 2 -> {
                RiskAssessment(
                    level = RiskLevel.MODERATE_RISK,
                    confidencePercent = (50 + (spamCount * 6)).coerceAtMost(78),
                    basisExplanation = "Classified Moderate Risk due to $spamCount telemarketing or suspicious activity report(s).",
                    totalReports = activeReports.size,
                    spamReports = spamCount,
                    positiveReports = positiveCount
                )
            }
            positiveWeight > spamWeight -> {
                RiskAssessment(
                    level = RiskLevel.LOW_RISK,
                    confidencePercent = (60 + (positiveCount * 6)).coerceAtMost(92),
                    basisExplanation = "Community reports identify this number primarily as a business, delivery, or support contact ($positiveCount report(s)). Always verify sensitive requests independently.",
                    totalReports = activeReports.size,
                    spamReports = spamCount,
                    positiveReports = positiveCount
                )
            }
            else -> {
                RiskAssessment(
                    level = RiskLevel.UNDER_REVIEW,
                    confidencePercent = 40,
                    basisExplanation = "Mixed or uncategorized community reports ($activeReports.size). Exercise normal caution.",
                    totalReports = activeReports.size,
                    spamReports = spamCount,
                    positiveReports = positiveCount
                )
            }
        }
    }
}
