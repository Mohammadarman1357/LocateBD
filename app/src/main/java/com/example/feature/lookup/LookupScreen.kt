package com.example.feature.lookup

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.theme.LocalLocateBdColors
import com.example.data.local.CachedLookupEntity
import com.example.data.repository.NumberLookupResult
import com.example.domain.model.LookupHistoryEntry
import com.example.domain.model.ReportCategory
import com.example.domain.model.RiskLevel
import com.example.domain.model.UiState
import com.example.ui.components.BangladeshPhoneSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocateBdCard
import com.example.ui.components.RiskLevelBadge
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookupScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onAnalyzeNumber: (String) -> Unit,
    lookupState: UiState<NumberLookupResult>?,
    historyState: UiState<List<LookupHistoryEntry>>,
    offlineCache: List<CachedLookupEntity>,
    isOnline: Boolean,
    isBangla: Boolean,
    onToggleFavorite: (NumberLookupResult) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onReportNumber: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showSourceDialog by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Text(
                    text = if (isBangla) "বাংলাদেশ নম্বর ইন্টেলিজেন্স" else "Bangladesh Number Intelligence",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                BangladeshPhoneSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = { onAnalyzeNumber(searchQuery) },
                    isBangla = isBangla,
                    errorText = (lookupState as? UiState.Error)?.message
                )
            }

            // Sample test format chips for quick entry
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("01711000999", "01912345678", "01819000888", "01550000162").forEach { sample ->
                        AssistChip(
                            onClick = { onAnalyzeNumber(sample) },
                            label = { Text(sample, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            // Lookup Result Card
            when (lookupState) {
                is UiState.Loading -> {
                    item {
                        LocateBdCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text(
                                    text = if (isBangla) "নম্বর বিশ্লেষণ চলছে..." else "Analyzing Bangladesh numbering metadata & community reports...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val res = lookupState.data
                    val analysis = res.analysis
                    item {
                        LocateBdCard {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = analysis.formattedInternational,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${analysis.countryName} (${analysis.countryCode}) • Valid Format",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.safeGreen
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(res) },
                                        modifier = Modifier.testTag("favorite_number_button")
                                    ) {
                                        Icon(
                                            imageVector = if (res.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = "Save favorite",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                RiskLevelBadge(riskLevel = res.riskAssessment.level, isBangla = isBangla)

                                Text(
                                    text = res.riskAssessment.basisExplanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                HorizontalDivider(color = ext.border)

                                // Number Allocation & MNP Notice
                                InfoRow(
                                    icon = Icons.Filled.SimCard,
                                    label = if (isBangla) "মূল অপারেটর বরাদ্দ (${analysis.prefix})" else "Original Allocation (${analysis.prefix})",
                                    value = analysis.originalOperator
                                )
                                InfoRow(
                                    icon = Icons.Filled.Info,
                                    label = if (isBangla) "বর্তমান অপারেটর অবস্থা" else "Current Operator Status",
                                    value = analysis.currentOperatorStatus
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ext.secondarySurface,
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isBangla) stringResource(R.string.mnp_disclaimer) else analysis.mnpNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                HorizontalDivider(color = ext.border)

                                // Caller & Verified Business Information
                                if (res.verifiedBusiness != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ext.safeGreen.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, ext.safeGreen.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Verified,
                                                    contentDescription = "Verified Business",
                                                    tint = ext.safeGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = res.verifiedBusiness.businessName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = "Category: ${res.verifiedBusiness.category}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (res.verifiedBusiness.publicAddress.isNotBlank()) {
                                                InfoRow(
                                                    icon = Icons.Filled.LocationCity,
                                                    label = "Verified Public Address",
                                                    value = "${res.verifiedBusiness.publicAddress} (${res.verifiedBusiness.division})"
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    InfoRow(
                                        icon = Icons.Filled.Business,
                                        label = if (isBangla) "পাবলিক বিজনেস তালিকা" else "Public Business Listing",
                                        value = if (isBangla) "কোনো যাচাইকৃত ব্যবসা তালিকাভুক্ত নেই" else "No verified public business listed"
                                    )
                                }

                                // Legitimate Location Notice (No fabricated GPS!)
                                InfoRow(
                                    icon = Icons.Filled.LocationCity,
                                    label = if (isBangla) "অবস্থান তথ্য" else "Legitimate Location Scope",
                                    value = if (res.verifiedBusiness?.division?.isNotBlank() == true)
                                        "Bangladesh • Public Business Division: ${res.verifiedBusiness.division}"
                                    else
                                        "Bangladesh National Numbering Plan (Private subscriber GPS is never derived from a phone number)"
                                )

                                // Action Buttons
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(analysis.normalizedE164))
                                            onShowMessage("Copied ${analysis.normalizedE164}")
                                        }
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(if (isBangla) "কপি" else "Copy")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val shareText = "LocateBD Public Number Check\nNumber: ${analysis.formattedInternational}\nOriginal Prefix: ${analysis.originalOperator} (MNP supported)\nRisk: ${res.riskAssessment.level.labelEn} (${res.riskAssessment.totalReports} reports)"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Lookup Result"))
                                        }
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(if (isBangla) "শেয়ার" else "Share")
                                    }

                                    OutlinedButton(onClick = { onReportNumber(analysis.normalizedE164) }) {
                                        Icon(Icons.Filled.Report, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(if (isBangla) "রিপোর্ট করুন" else "Report")
                                    }

                                    TextButton(onClick = { showSourceDialog = true }) {
                                        Text(if (isBangla) "তথ্যের উৎস" else "Source Info")
                                    }
                                }
                            }
                        }
                    }

                    if (res.reports.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = if (isBangla) "কমিউনিটি রিপোর্ট (${res.reports.size})" else "Community Reports (${res.reports.size})"
                            )
                        }
                        items(res.reports, key = { it.id }) { rep ->
                            LocateBdCard {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = rep.callerLabel,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        val cat = ReportCategory.fromRaw(rep.category)
                                        Text(
                                            text = if (isBangla) cat.labelBn else cat.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = rep.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Helpful: ${rep.upvotes} • Disputes: ${rep.downvotes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {}
            }

            // Recent / Saved History
            val historyList = (historyState as? UiState.Success)?.data.orEmpty()
            item {
                SectionHeader(
                    title = if (isBangla) "সংরক্ষিত ও সাম্প্রতিক ইতিহাস" else "Saved & Search History",
                    subtitle = if (!isOnline && offlineCache.isNotEmpty()) "Showing offline Room cache" else null
                )
            }

            if (historyList.isEmpty() && offlineCache.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.SimCard,
                        title = if (isBangla) "ইতিহাস খালি" else "No lookup history",
                        description = if (isBangla)
                            "আপনার অনুসন্ধান করা নম্বরগুলো এখানে সংরক্ষিত থাকবে।"
                        else
                            "Analyzed Bangladeshi numbers and saved favorites appear here."
                    )
                }
            } else if (historyList.isNotEmpty()) {
                items(historyList, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAnalyzeNumber(entry.normalizedNumber) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = entry.normalizedNumber,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${entry.callerLabel.ifBlank { entry.originalOperator }} • ${entry.originalOperator}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                RiskLevelBadge(
                                    riskLevel = RiskLevel.fromRaw(entry.riskLevel),
                                    isBangla = isBangla
                                )
                            }
                            IconButton(onClick = { onDeleteHistory(entry.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete history entry",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(offlineCache, key = { it.normalizedNumber }) { cached ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAnalyzeNumber(cached.normalizedNumber) }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(cached.normalizedNumber, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${cached.callerLabel} • ${cached.originalOperator} (Offline Cache)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = { Text("Intelligence Sources & Accuracy") },
            text = {
                Text(
                    "1. Numbering & Prefix Allocation: Derived from Bangladesh Telecommunication Regulatory Commission (BTRC) mobile numbering plan (013–019).\n\n" +
                        "2. MNP Caveat: Because Bangladesh supports Mobile Number Portability, original prefix allocation does not guarantee the current active carrier.\n\n" +
                        "3. Caller Labels & Risk: Aggregated from verified public business listings and community-moderated reports.\n\n" +
                        "4. Location: Never reveals private subscriber GPS or tower data."
                )
            },
            confirmButton = {
                TextButton(onClick = { showSourceDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
