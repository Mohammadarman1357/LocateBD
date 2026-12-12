package com.example.feature.location

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.theme.LocalLocateBdColors
import com.example.data.demo.DemoDataProvider
import com.example.domain.model.LocationInvitation
import com.example.domain.model.LocationSession
import com.example.domain.model.SessionStatus
import com.example.domain.model.UiState
import com.example.domain.phone.BangladeshPhoneIntelligence
import com.example.ui.components.BangladeshInteractiveMap
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocateBdCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LocationScreen(
    currentUserId: String,
    mySharedSessions: List<LocationSession>,
    sharedWithMeSessions: List<LocationSession>,
    sentInvitations: List<LocationInvitation>,
    receivedInvitations: List<LocationInvitation>,
    lastCreatedInvitation: LocationInvitation?,
    inspectedInvitationState: UiState<LocationInvitation>?,
    isOnline: Boolean,
    demoModeEnabled: Boolean,
    reducedMotion: Boolean,
    isBangla: Boolean,
    onCreateInvitation: (phone: String, durationMin: Int, purpose: String) -> Unit,
    onDismissCreatedInvitation: () -> Unit,
    onInspectInvitationCode: (String) -> Unit,
    onDismissInspectedInvitation: () -> Unit,
    onApproveAndStartSharing: (LocationInvitation) -> Unit,
    onRejectInvitation: (String) -> Unit,
    onCancelPendingInvitation: (String) -> Unit,
    onStopOrRevokeSession: (LocationSession, revoke: Boolean) -> Unit,
    onDeleteSessionHistory: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSessionForMap by remember { mutableStateOf<LocationSession?>(null) }
    var isFullscreenMap by remember { mutableStateOf(false) }
    var showCreateInviteDialog by remember { mutableStateOf(false) }
    var showOpenCodeDialog by remember { mutableStateOf(false) }
    var pendingConsentInvitation by remember { mutableStateOf<LocationInvitation?>(null) }
    var permissionDeniedRationale by remember { mutableStateOf<String?>(null) }

    val activeMine = mySharedSessions.filter { it.status == SessionStatus.ACTIVE.name }
    val activeSharedWithMe = sharedWithMeSessions.filter { it.status == SessionStatus.ACTIVE.name }
    val allActive = (activeSharedWithMe + activeMine).let { live ->
        if (demoModeEnabled && live.isEmpty()) listOf(DemoDataProvider.demoActiveSession()) else live
    }
    val focusedSession = selectedSessionForMap?.takeIf { s -> allActive.any { it.id == s.id } }
        ?: allActive.firstOrNull()

    val historySessions = (mySharedSessions + sharedWithMeSessions)
        .filter { it.status != SessionStatus.ACTIVE.name }
        .distinctBy { it.id }

    val pendingInvites = sentInvitations.filter { it.status == "PENDING" }
        .let { live -> if (demoModeEnabled && live.isEmpty()) listOf(DemoDataProvider.demoPendingInvitation()) else live }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val inv = pendingConsentInvitation
        pendingConsentInvitation = null
        if ((fine || coarse) && inv != null) {
            onApproveAndStartSharing(inv)
        } else {
            permissionDeniedRationale =
                "Location permission was denied. LocateBD never collects GPS without your explicit permission."
        }
    }

    fun requestPermissionsAndStartSharing(invitation: LocationInvitation) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            onApproveAndStartSharing(invitation)
        } else {
            pendingConsentInvitation = invitation
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            locationPermissionLauncher.launch(perms)
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Action Header
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { showCreateInviteDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_location_invite_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.location_create_invite), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showOpenCodeDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_invite_code_button")
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.location_open_invite), maxLines = 1)
                    }
                }
            }

            // Interactive Live Bangladesh Map
            item {
                BangladeshInteractiveMap(
                    activeSession = focusedSession,
                    isOnline = isOnline,
                    isBangla = isBangla,
                    isFullscreen = false,
                    reducedMotion = reducedMotion,
                    onToggleFullscreen = { isFullscreenMap = true },
                    modifier = Modifier.height(270.dp)
                )
            }

            // Dashboard Tabs
            item {
                val tabs = listOf(
                    if (isBangla) "সক্রিয় (${allActive.size})" else "Active (${allActive.size})",
                    if (isBangla) "অপেক্ষমান (${pendingInvites.size})" else "Pending (${pendingInvites.size})",
                    if (isBangla) "আমি শেয়ার করছি (${activeMine.size})" else "I Share (${activeMine.size})",
                    if (isBangla) "আমার সাথে (${activeSharedWithMe.size})" else "Shared With Me (${activeSharedWithMe.size})",
                    if (isBangla) "ইতিহাস (${historySessions.size})" else "History (${historySessions.size})"
                )
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (allActive.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.LocationOn,
                                title = if (isBangla) "কোনো সক্রিয় লোকেশন সেশন নেই" else "No active location sessions",
                                description = if (isBangla)
                                    "কেবল স্পষ্ট সম্মতির পর সেশন শুরু হলে এখানে দেখাবে।"
                                else
                                    "Send a consent invitation or open an invite code from a trusted contact to start."
                            )
                        }
                    } else {
                        items(allActive, key = { it.id }) { session ->
                            LocationSessionCard(
                                session = session,
                                isOwner = session.ownerId == currentUserId,
                                isSelected = focusedSession?.id == session.id,
                                isBangla = isBangla,
                                onSelectOnMap = { selectedSessionForMap = session },
                                onStopOrRevoke = { revoke -> onStopOrRevokeSession(session, revoke) }
                            )
                        }
                    }
                }
                1 -> {
                    if (pendingInvites.isEmpty() && receivedInvitations.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Link,
                                title = if (isBangla) "কোনো অপেক্ষমান আমন্ত্রণ নেই" else "No pending invitations",
                                description = "Requests awaiting recipient consent appear here."
                            )
                        }
                    } else {
                        items(pendingInvites, key = { it.id }) { inv ->
                            LocateBdCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "To: ${inv.recipientPhone}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${inv.durationMinutes} min",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (inv.purposeNote.isNotBlank()) {
                                        Text(
                                            text = inv.purposeNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!inv.id.startsWith("demo_")) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val link = "locatebd://invite/${inv.id}"
                                                    clipboard.setText(AnnotatedString(link))
                                                    onShowMessage("Invite link copied")
                                                }
                                            ) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Copy Link")
                                            }
                                            TextButton(onClick = { onCancelPendingInvitation(inv.id) }) {
                                                Text("Revoke Invite", color = ext.dangerRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (activeMine.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Lock,
                                title = "You are not sharing GPS",
                                description = "Your device GPS is currently idle and private."
                            )
                        }
                    } else {
                        items(activeMine, key = { it.id }) { session ->
                            LocationSessionCard(
                                session = session,
                                isOwner = true,
                                isSelected = focusedSession?.id == session.id,
                                isBangla = isBangla,
                                onSelectOnMap = { selectedSessionForMap = session },
                                onStopOrRevoke = { revoke -> onStopOrRevokeSession(session, revoke) }
                            )
                        }
                    }
                }
                3 -> {
                    if (activeSharedWithMe.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.LocationOn,
                                title = "No locations shared with you",
                                description = "Accepted requests from trusted contacts appear here."
                            )
                        }
                    } else {
                        items(activeSharedWithMe, key = { it.id }) { session ->
                            LocationSessionCard(
                                session = session,
                                isOwner = false,
                                isSelected = focusedSession?.id == session.id,
                                isBangla = isBangla,
                                onSelectOnMap = { selectedSessionForMap = session },
                                onStopOrRevoke = { revoke -> onStopOrRevokeSession(session, revoke) }
                            )
                        }
                    }
                }
                else -> {
                    if (historySessions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.History,
                                title = "No session history",
                                description = "Expired, stopped, and revoked sessions are listed here."
                            )
                        }
                    } else {
                        items(historySessions, key = { it.id }) { session ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (session.ownerId == currentUserId)
                                                "Shared with ${session.viewerName}"
                                            else
                                                "Shared by ${session.ownerName}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Status: ${session.status} • ${session.durationMinutes} min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSessionHistory(session.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete history")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen interactive map modal
    if (isFullscreenMap) {
        Dialog(
            onDismissRequest = { isFullscreenMap = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                BangladeshInteractiveMap(
                    activeSession = focusedSession,
                    isOnline = isOnline,
                    isBangla = isBangla,
                    isFullscreen = true,
                    reducedMotion = reducedMotion,
                    onToggleFullscreen = { isFullscreenMap = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Create Invitation Dialog
    if (showCreateInviteDialog) {
        CreateInvitationDialog(
            isBangla = isBangla,
            onDismiss = { showCreateInviteDialog = false },
            onCreate = { phone, duration, note ->
                onCreateInvitation(phone, duration, note)
                showCreateInviteDialog = false
            }
        )
    }

    // Share newly created secure invitation link
    if (lastCreatedInvitation != null) {
        val link = "locatebd://invite/${lastCreatedInvitation.id}"
        AlertDialog(
            onDismissRequest = onDismissCreatedInvitation,
            title = { Text("Secure Invitation Ready") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Recipient: ${lastCreatedInvitation.recipientPhone}\nDuration: ${lastCreatedInvitation.durationMinutes} min\n\n" +
                            "Sharing begins ONLY after the recipient opens this link and explicitly approves consent."
                    )
                    Surface(
                        color = ext.secondarySurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = link,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "LocateBD Location Request from ${lastCreatedInvitation.requesterName} (${lastCreatedInvitation.durationMinutes} min).\nReview and approve or reject here: $link\nCode: ${lastCreatedInvitation.id}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Send Invitation Link"))
                    }
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Share Link")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(lastCreatedInvitation.id))
                            onShowMessage("Invite code copied")
                        }
                    ) {
                        Text("Copy Code")
                    }
                    TextButton(onClick = onDismissCreatedInvitation) { Text("Done") }
                }
            }
        )
    }

    // Open / Paste Invite Code Dialog
    if (showOpenCodeDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showOpenCodeDialog = false },
            title = { Text(stringResource(R.string.location_open_invite)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste the LocateBD invitation link or 20-character token sent to you.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Invite Code or Link") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOpenCodeDialog = false
                        onInspectInvitationCode(codeInput)
                    },
                    modifier = Modifier.testTag("inspect_invite_button")
                ) {
                    Text("Review Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOpenCodeDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Explicit Consent Review Dialog
    when (inspectedInvitationState) {
        is UiState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismissInspectedInvitation,
                title = { Text("Verifying Invitation...") },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text("Checking cryptographically signed token...")
                    }
                },
                confirmButton = {}
            )
        }
        is UiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissInspectedInvitation,
                title = { Text("Invitation Unavailable") },
                text = { Text(inspectedInvitationState.message) },
                confirmButton = {
                    TextButton(onClick = onDismissInspectedInvitation) { Text("Close") }
                }
            )
        }
        is UiState.Success -> {
            val inv = inspectedInvitationState.data
            AlertDialog(
                onDismissRequest = onDismissInspectedInvitation,
                title = { Text("Location Sharing Request") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${inv.requesterName} is requesting live GPS sharing for ${inv.durationMinutes} minutes.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (inv.purposeNote.isNotBlank()) {
                            Text(
                                text = "Note: ${inv.purposeNote}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Surface(
                            color = ext.safeGreen.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ext.safeGreen.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = stringResource(R.string.location_consent_notice),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { requestPermissionsAndStartSharing(inv) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.safeGreen,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("approve_location_consent_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.location_accept_share))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { onRejectInvitation(inv.id) },
                        modifier = Modifier.testTag("reject_location_consent_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(stringResource(R.string.location_reject), color = ext.dangerRed)
                    }
                }
            )
        }
        null -> {}
    }

    if (!permissionDeniedRationale.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { permissionDeniedRationale = null },
            title = { Text("Location Permission Required") },
            text = { Text(permissionDeniedRationale.orEmpty()) },
            confirmButton = {
                TextButton(onClick = { permissionDeniedRationale = null }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun LocationSessionCard(
    session: LocationSession,
    isOwner: Boolean,
    isSelected: Boolean,
    isBangla: Boolean,
    onSelectOnMap: () -> Unit,
    onStopOrRevoke: (Boolean) -> Unit
) {
    val ext = LocalLocateBdColors.current
    val isDemo = session.id.startsWith("demo_")
    val remainingMin = ((session.expiresAtMillis - System.currentTimeMillis()) / 60_000L)
        .coerceAtLeast(0L)
    val sdf = SimpleDateFormat("HH:mm", Locale.US)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else ext.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelectOnMap)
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
                    text = if (isOwner) "Sharing with ${session.viewerName}" else "From ${session.ownerName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ext.safeGreen.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${remainingMin}m left",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.safeGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (session.hasLocationFix) {
                    "GPS: ${"%.4f".format(session.latitude)}, ${"%.4f".format(session.longitude)} (±${session.accuracyMeters.toInt()}m) • Expires ${sdf.format(Date(session.expiresAtMillis))}"
                } else {
                    "Waiting for initial GPS fix... Expires ${sdf.format(Date(session.expiresAtMillis))}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isDemo) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onSelectOnMap,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isBangla) "ম্যাপে দেখুন" else "Focus Map")
                    }
                    Button(
                        onClick = { onStopOrRevoke(isOwner) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.dangerRed,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("revoke_session_button_${session.id}")
                    ) {
                        Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(stringResource(R.string.location_stop_revoke))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateInvitationDialog(
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, Int, String) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var duration by remember { mutableIntStateOf(30) }
    var customDurationText by remember { mutableStateOf("") }
    var isCustom by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.location_create_invite)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Recipient Bangladesh Phone (+8801...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_phone_input")
                )
                Text(
                    text = if (isBangla) "শেয়ারিং সময়কাল" else "Sharing Duration",
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15 to "15m", 30 to "30m", 60 to "1h", 240 to "4h").forEach { (mins, label) ->
                        FilterChip(
                            selected = !isCustom && duration == mins,
                            onClick = {
                                isCustom = false
                                duration = mins
                            },
                            label = { Text(label) }
                        )
                    }
                    FilterChip(
                        selected = isCustom,
                        onClick = { isCustom = true },
                        label = { Text("Custom") }
                    )
                }
                if (isCustom) {
                    OutlinedTextField(
                        value = customDurationText,
                        onValueChange = { customDurationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Minutes (5–1440)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Purpose (e.g. Safe commute pickup)") },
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
                    val normalized = BangladeshPhoneIntelligence.normalizeToE164(phone)
                    val finalMinutes = if (isCustom) customDurationText.toIntOrNull() ?: 0 else duration
                    when {
                        normalized == null -> errorMsg = "Enter a valid Bangladeshi phone number."
                        finalMinutes !in 5..1440 -> errorMsg = "Duration must be between 5 and 1440 minutes."
                        else -> onCreate(normalized, finalMinutes, note)
                    }
                },
                modifier = Modifier.testTag("confirm_create_invite_button")
            ) {
                Text("Create Invite")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
