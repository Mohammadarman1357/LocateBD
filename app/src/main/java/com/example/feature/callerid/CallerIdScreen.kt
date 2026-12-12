package com.example.feature.callerid

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.theme.LocalLocateBdColors
import com.example.data.demo.DemoDataProvider
import com.example.domain.model.CallerReport
import com.example.domain.model.ReportCategory
import com.example.domain.model.UiState
import com.example.domain.phone.BangladeshPhoneIntelligence
import com.example.ui.components.BangladeshPhoneSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocateBdCard
import com.example.ui.components.RiskLevelBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallerIdScreen(
    reportsState: UiState<List<CallerReport>>,
    initialTab: Int = 0,
    prefillReportNumber: String = "",
    callScreeningEnabled: Boolean,
    demoModeEnabled: Boolean,
    isBangla: Boolean,
    onToggleCallScreening: (Boolean) -> Unit,
    onSubmitReport: (number: String, category: ReportCategory, label: String, desc: String, evidence: String) -> Unit,
    onVoteReport: (reportId: String, voteType: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedCategoryFilter by remember { mutableStateOf<ReportCategory?>(null) }
    var showReportDialog by remember(prefillReportNumber) {
        mutableStateOf(prefillReportNumber.isNotBlank())
    }
    var spamCheckQuery by remember { mutableStateOf("") }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            val held = rm?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) ?: false
            onToggleCallScreening(held)
        }
    }

    val allReports = ((reportsState as? UiState.Success)?.data.orEmpty()).let { live ->
        if (demoModeEnabled && live.isEmpty()) DemoDataProvider.demoReports else live
    }

    val filteredReports = if (selectedCategoryFilter == null) {
        allReports
    } else {
        allReports.filter { it.category == selectedCategoryFilter?.name }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showReportDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("open_report_dialog_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Submit caller report")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(if (isBangla) "কমিউনিটি রিপোর্ট" else "Community Reports") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(if (isBangla) "স্প্যাম যাচাই" else "Spam Checker") }
                    )
                }

                if (selectedTab == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Voluntary CallScreeningService Card
                        item {
                            LocateBdCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PhoneInTalk,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = if (isBangla) "অ্যান্ড্রয়েড কল স্ক্রিনিং" else "Android Call Screening",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                        Switch(
                                            checked = callScreeningEnabled,
                                            onCheckedChange = { enable ->
                                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                    val rm = context.getSystemService(RoleManager::class.java)
                                                    if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                                                        roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                                                    } else {
                                                        onToggleCallScreening(true)
                                                    }
                                                } else {
                                                    onToggleCallScreening(enable)
                                                }
                                            },
                                            modifier = Modifier.testTag("call_screening_switch")
                                        )
                                    }
                                    Text(
                                        text = if (isBangla)
                                            "সক্রিয় করলে কেবল অনুমোদিত CallScreeningService API-এর মাধ্যমে ইনকামিং কলার তথ্য দেখাবে। কখনো কন্টাক্ট বা কল লগ আপলোড করা হয় না।"
                                        else
                                            "Uses Android's official CallScreeningService API when you voluntarily opt in. Never collects private contacts or call logs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Category Filter Chips
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategoryFilter == null,
                                    onClick = { selectedCategoryFilter = null },
                                    label = { Text(if (isBangla) "সব" else "All") }
                                )
                                ReportCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategoryFilter == cat,
                                        onClick = {
                                            selectedCategoryFilter =
                                                if (selectedCategoryFilter == cat) null else cat
                                        },
                                        label = { Text(if (isBangla) cat.labelBn else cat.labelEn) }
                                    )
                                }
                            }
                        }

                        if (filteredReports.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Shield,
                                    title = if (isBangla) "কোনো রিপোর্ট পাওয়া যায়নি" else "No reports in this category",
                                    description = if (isBangla)
                                        "নতুন কল রিপোর্ট যোগ করতে নিচের + বাটনে ট্যাপ করুন।"
                                    else
                                        "Tap + to report an unwanted telemarketer, scam, or verified delivery caller."
                                )
                            }
                        } else {
                            items(filteredReports, key = { it.id }) { report ->
                                CallerReportCard(
                                    report = report,
                                    isBangla = isBangla,
                                    onVote = { vote -> onVoteReport(report.id, vote) }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                } else {
                    // Dedicated Spam Checker Tab
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = if (isBangla) "স্প্যাম ঝুঁকি যাচাই" else "Spam Risk Check",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        item {
                            BangladeshPhoneSearchBar(
                                query = spamCheckQuery,
                                onQueryChange = { spamCheckQuery = it },
                                onSearch = {},
                                isBangla = isBangla
                            )
                        }
                        val normalized = BangladeshPhoneIntelligence.normalizeToE164(spamCheckQuery)
                        if (spamCheckQuery.isNotBlank() && normalized != null) {
                            val matchingReports = allReports.filter { it.normalizedNumber == normalized }
                            val risk = BangladeshPhoneIntelligence.assessRisk(matchingReports)
                            item {
                                LocateBdCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = normalized,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        RiskLevelBadge(riskLevel = risk.level, isBangla = isBangla)
                                        Text(
                                            text = risk.basisExplanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Text(
                                                text = "Total: ${risk.totalReports}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text(
                                                text = "Spam: ${risk.spamReports}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ext.dangerRed
                                            )
                                            Text(
                                                text = "Helpful/Biz: ${risk.positiveReports}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ext.safeGreen
                                            )
                                        }
                                        Button(
                                            onClick = { showReportDialog = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(if (isBangla) "এই নম্বরে রিপোর্ট করুন" else "Report This Number")
                                        }
                                    }
                                }
                            }
                        } else if (spamCheckQuery.isNotBlank()) {
                            item {
                                Text(
                                    text = "Enter a valid 11-digit Bangladeshi number (013–019) to inspect spam risk.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        SubmitReportDialog(
            initialNumber = prefillReportNumber.ifBlank { spamCheckQuery },
            isBangla = isBangla,
            onDismiss = { showReportDialog = false },
            onSubmit = { num, cat, label, desc, ev ->
                onSubmitReport(num, cat, label, desc, ev)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun CallerReportCard(
    report: CallerReport,
    isBangla: Boolean,
    onVote: (String) -> Unit
) {
    val ext = LocalLocateBdColors.current
    val cat = ReportCategory.fromRaw(report.category)
    val isDemo = report.id.startsWith("demo_")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = report.callerLabel,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isBangla) cat.labelBn else cat.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = report.normalizedNumber,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = report.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isDemo) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = { onVote("UP") }) {
                        Icon(
                            Icons.Filled.ThumbUp,
                            contentDescription = "Upvote report",
                            tint = ext.safeGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text("${report.upvotes}", style = MaterialTheme.typography.labelMedium)

                    IconButton(onClick = { onVote("DOWN") }) {
                        Icon(
                            Icons.Filled.ThumbDown,
                            contentDescription = "Downvote report",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text("${report.downvotes}", style = MaterialTheme.typography.labelMedium)

                    Spacer(Modifier.weight(1f))

                    TextButton(onClick = { onVote("FLAG_INACCURATE") }) {
                        Icon(
                            Icons.Filled.Flag,
                            contentDescription = "Flag inaccurate",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(if (isBangla) "ভুল তথ্য" else "Flag Inaccurate")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubmitReportDialog(
    initialNumber: String,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, ReportCategory, String, String, String) -> Unit
) {
    var number by remember { mutableStateOf(initialNumber) }
    var category by remember { mutableStateOf(ReportCategory.SUSPECTED_SCAM) }
    var callerLabel by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var evidence by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBangla) "কলার রিপোর্ট জমা দিন" else "Report Unknown Caller") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Bangladesh Number (+8801...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_number_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(if (isBangla) cat.labelBn else cat.labelEn) }
                        )
                    }
                }
                OutlinedTextField(
                    value = callerLabel,
                    onValueChange = { callerLabel = it },
                    label = { Text("Caller Label / Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_label_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What happened?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_description_input")
                )
                OutlinedTextField(
                    value = evidence,
                    onValueChange = { evidence = it },
                    label = { Text("Optional context / evidence") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = BangladeshPhoneIntelligence.normalizeToE164(number)
                    when {
                        normalized == null -> errorMsg = "Enter a valid Bangladeshi mobile number."
                        callerLabel.trim().isEmpty() -> errorMsg = "Caller label is required."
                        description.trim().length < 3 -> errorMsg = "Description must be at least 3 characters."
                        else -> onSubmit(normalized, category, callerLabel, description, evidence)
                    }
                },
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text(if (isBangla) "জমা দিন" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}
