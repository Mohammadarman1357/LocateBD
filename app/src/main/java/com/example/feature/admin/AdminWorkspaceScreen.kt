package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.theme.LocalLocateBdColors
import com.example.domain.model.AdminAuditLog
import com.example.domain.model.CallerReport
import com.example.domain.model.ReportModerationStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.domain.model.VerifiedBusiness
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocateBdCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminWorkspaceScreen(
    reportsState: UiState<List<CallerReport>>,
    usersState: UiState<List<UserProfile>>,
    businesses: List<VerifiedBusiness>,
    auditLogs: List<AdminAuditLog>,
    onModerateReport: (String, ReportModerationStatus) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onAddVerifiedBusiness: (number: String, name: String, category: String, address: String, division: String) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalLocateBdColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddBusinessDialog by remember { mutableStateOf(false) }

    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.admin_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 2) {
                FloatingActionButton(
                    onClick = { showAddBusinessDialog = true },
                    modifier = Modifier.testTag("admin_add_business_fab")
                ) {
                    Icon(Icons.Filled.AddBusiness, contentDescription = "Add Verified Business")
                }
            }
        }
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
                    .widthIn(max = 760.dp)
            ) {
                Surface(
                    color = ext.secondarySurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Zero-Trust Boundary: Admins moderate reports & public listings only. Private GPS coordinates are strictly inaccessible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Overview") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Moderation (${reports.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Businesses (${businesses.size})") })
                    Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Users (${users.size})") })
                    Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Audit Logs (${auditLogs.size})") })
                }

                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    AdminStatTile("Total Reports", reports.size.toString(), Modifier.weight(1f))
                                    AdminStatTile("Flagged Queue", reports.count { it.moderationStatus == "INACCURATE_FLAGGED" }.toString(), Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    AdminStatTile("Registered Users", users.size.toString(), Modifier.weight(1f))
                                    AdminStatTile("Verified Businesses", businesses.size.toString(), Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    1 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (reportsState is UiState.Loading) {
                                item { CircularProgressIndicator() }
                            } else if (reports.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Check,
                                        title = "Moderation queue clear",
                                        description = "No caller reports pending review."
                                    )
                                }
                            } else {
                                items(reports, key = { it.id }) { rep ->
                                    LocateBdCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(rep.callerLabel, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = rep.moderationStatus,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(rep.normalizedNumber, style = MaterialTheme.typography.labelMedium)
                                            Text(rep.description, style = MaterialTheme.typography.bodySmall)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = { onModerateReport(rep.id, ReportModerationStatus.APPROVED) }
                                                ) {
                                                    Icon(Icons.Filled.Check, contentDescription = null)
                                                    Text("Approve")
                                                }
                                                OutlinedButton(
                                                    onClick = { onModerateReport(rep.id, ReportModerationStatus.REJECTED) },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.dangerRed)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = null)
                                                    Text("Reject")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(businesses, key = { it.id }) { biz ->
                                LocateBdCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(biz.businessName, style = MaterialTheme.typography.titleSmall)
                                        Text("${biz.normalizedNumber} • ${biz.category}", style = MaterialTheme.typography.bodySmall)
                                        if (biz.publicAddress.isNotBlank()) {
                                            Text("${biz.publicAddress} (${biz.division})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(72.dp)) }
                        }
                    }
                    3 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(users, key = { it.userId }) { u ->
                                LocateBdCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Status: ${u.accountStatus}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(onClick = { onToggleUserStatus(u) }) {
                                            Icon(Icons.Filled.Block, contentDescription = null)
                                            Text(if (u.accountStatus == "SUSPENDED") "Restore" else "Suspend")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(auditLogs, key = { it.id }) { log ->
                                LocateBdCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(log.action, style = MaterialTheme.typography.titleSmall)
                                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                                        Text("By ${log.adminEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBusinessDialog) {
        var number by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var division by remember { mutableStateOf("Dhaka") }

        AlertDialog(
            onDismissRequest = { showAddBusinessDialog = false },
            title = { Text("Verify Public Business") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Phone (+8801...)") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business Name") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Public Address") }, singleLine = true)
                    OutlinedTextField(value = division, onValueChange = { division = it }, label = { Text("Division (e.g. Dhaka)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddVerifiedBusiness(number, name, category, address, division)
                        showAddBusinessDialog = false
                    }
                ) {
                    Text("Publish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBusinessDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    LocateBdCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
