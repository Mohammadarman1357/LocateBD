package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.theme.LocalLocateBdColors
import com.example.data.demo.DemoDataProvider
import com.example.domain.model.CallerReport
import com.example.domain.model.LocationInvitation
import com.example.domain.model.LocationSession
import com.example.domain.model.LookupHistoryEntry
import com.example.domain.model.ReportCategory
import com.example.domain.model.RiskLevel
import com.example.domain.model.SessionStatus
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiState
import com.example.domain.model.UserNotification
import com.example.domain.model.UserProfile
import com.example.ui.components.BangladeshPhoneSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocateBdCard
import com.example.ui.components.RiskLevelBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBannerRow

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    lookupHistoryState: UiState<List<LookupHistoryEntry>>,
    reportsState: UiState<List<CallerReport>>,
    mySharedSessions: List<LocationSession>,
    sharedWithMeSessions: List<LocationSession>,
    sentInvitations: List<LocationInvitation>,
    notifications: List<UserNotification>,
    isOnline: Boolean,
    demoModeEnabled: Boolean,
    isBangla: Boolean,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onQuickLookup: () -> Unit,
    onQuickCallerId: () -> Unit,
    onQuickSpamCheck: () -> Unit,
    onQuickShareLocation: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    val unreadCount = notifications.count { !it.read }
    val activeSessions = (mySharedSessions + sharedWithMeSessions)
        .filter { it.status == SessionStatus.ACTIVE.name }
        .let { list ->
            if (demoModeEnabled && list.isEmpty()) listOf(DemoDataProvider.demoActiveSession()) else list
        }
    val pendingInvitations = sentInvitations.filter { it.status == "PENDING" }
        .let { list ->
            if (demoModeEnabled && list.isEmpty()) listOf(DemoDataProvider.demoPendingInvitation()) else list
        }
    val recentHistory = (lookupHistoryState as? UiState.Success)?.data.orEmpty()
    val recentReports = ((reportsState as? UiState.Success)?.data.orEmpty()).let { list ->
        if (demoModeEnabled && list.isEmpty()) DemoDataProvider.demoReports else list
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "LocateBD",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = "LocateBD",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val firstName = userProfile?.fullName?.split(" ")?.firstOrNull().orEmpty()
                            Text(
                                text = if (isBangla)
                                    "স্বাগতম${if (firstName.isNotBlank()) ", $firstName" else ""}"
                                else
                                    "Hello${if (firstName.isNotBlank()) ", $firstName" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("home_theme_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Brightness6,
                                contentDescription = "Switch theme (${themeMode.name})"
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable(onClick = onOpenProfile)
                                .testTag("home_profile_avatar")
                        ) {
                            if (!userProfile?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userProfile.photoUrl,
                                    contentDescription = "Profile Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Text(
                                        text = (userProfile?.fullName?.firstOrNull() ?: 'L').uppercase(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Status banners (Offline & Demo Mode)
            if (!isOnline || demoModeEnabled) {
                item {
                    StatusBannerRow(
                        isOnline = isOnline,
                        demoModeEnabled = demoModeEnabled,
                        isBangla = isBangla
                    )
                }
            }

            // Main +880 Phone Search
            item {
                BangladeshPhoneSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = { onSearchSubmit(searchQuery) },
                    isBangla = isBangla
                )
            }

            // 4 Quick Actions Grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickActionTile(
                            icon = Icons.Filled.Search,
                            label = stringResource(R.string.quick_lookup),
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onQuickLookup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_lookup")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.PhoneInTalk,
                            label = stringResource(R.string.quick_caller_id),
                            accent = ext.reviewViolet,
                            onClick = onQuickCallerId,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_caller_id")
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickActionTile(
                            icon = Icons.Filled.ReportProblem,
                            label = stringResource(R.string.quick_spam_check),
                            accent = ext.warningAmber,
                            onClick = onQuickSpamCheck,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_spam_check")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.LocationOn,
                            label = stringResource(R.string.quick_share_location),
                            accent = ext.safeGreen,
                            onClick = onQuickShareLocation,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_share_location")
                        )
                    }
                }
            }

            // Live Location Sessions & Pending Invitations Summary
            item {
                SectionHeader(
                    title = if (isBangla) "লাইভ লোকেশন শেয়ারিং" else "Live Location Sharing",
                    subtitle = if (isBangla) "সম্মতিভিত্তিক রিয়েল-টাইম সেশন" else "Consent-based real-time sessions",
                    actionLabel = if (isBangla) "ম্যাপ দেখুন" else "Open Map",
                    onActionClick = onQuickShareLocation
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DashboardStatCard(
                        value = activeSessions.size.toString(),
                        label = if (isBangla) "সক্রিয় সেশন" else "Active Sessions",
                        tint = ext.safeGreen,
                        onClick = onQuickShareLocation,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        value = pendingInvitations.size.toString(),
                        label = if (isBangla) "অপেক্ষমান আমন্ত্রণ" else "Pending Invites",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onQuickShareLocation,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Recent Lookups Carousel
            item {
                SectionHeader(
                    title = if (isBangla) "সাম্প্রতিক নম্বর অনুসন্ধান" else "Recently Analyzed Numbers",
                    actionLabel = if (isBangla) "সব দেখুন" else "View All",
                    onActionClick = onQuickLookup
                )
            }

            if (recentHistory.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Search,
                        title = if (isBangla) "এখনো কোনো অনুসন্ধান নেই" else "No recent lookups yet",
                        description = if (isBangla)
                            "উপরে একটি বাংলাদেশি নম্বর (+880 1XXX) লিখে অপারেটর এবং ঝুঁকি বিশ্লেষণ দেখুন।"
                        else
                            "Enter any Bangladeshi mobile number above to check its original operator allocation and community reports."
                    )
                }
            } else {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentHistory.take(8), key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier
                                    .width(220.dp)
                                    .clickable { onSearchSubmit(entry.normalizedNumber) }
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = entry.normalizedNumber,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${entry.callerLabel.ifBlank { entry.originalOperator }} • ${entry.originalOperator}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    RiskLevelBadge(
                                        riskLevel = RiskLevel.fromRaw(entry.riskLevel),
                                        isBangla = isBangla
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Community Safety Reports
            item {
                SectionHeader(
                    title = if (isBangla) "কমিউনিটি নিরাপত্তা রিপোর্ট" else "Community Safety Reports",
                    actionLabel = if (isBangla) "রিপোর্ট করুন" else "Report Call",
                    onActionClick = onQuickCallerId
                )
            }

            if (recentReports.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.ReportProblem,
                        title = if (isBangla) "কমিউনিটি রিপোর্ট খালি" else "No community reports yet",
                        description = if (isBangla)
                            "অজানা বা স্প্যাম কল রিপোর্ট করে বাংলাদেশি ব্যবহারকারীদের নিরাপদ রাখুন।"
                        else
                            "Help protect others across Bangladesh by reporting unwanted telemarketing or scam calls."
                    )
                }
            } else {
                items(recentReports.take(3), key = { it.id }) { report ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSearchSubmit(report.normalizedNumber) }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = report.callerLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val cat = ReportCategory.fromRaw(report.category)
                                Text(
                                    text = if (isBangla) cat.labelBn else cat.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = report.normalizedNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = report.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // How Consent Location Sharing & Privacy Work
            item {
                LocateBdCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = ext.safeGreen
                            )
                            Text(
                                text = if (isBangla) "কিভাবে সম্মতিভিত্তিক লোকেশন শেয়ারিং কাজ করে" else "How Consent-Based Sharing Works",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (isBangla)
                                "১. রিকোয়েস্টার নিরাপদ আমন্ত্রণ লিংক পাঠান।\n২. প্রাপক স্পষ্টভাবে অনুমোদন করলে তবেই GPS অনুমতি চাওয়া হয়।\n৩. যেকোনো সময় ১ ট্যাপে অ্যাক্সেস বাতিল করা যায়।"
                            else
                                "1. Requester generates a cryptographically signed invitation.\n2. Recipient explicitly reviews and approves before GPS permission is requested.\n3. Access expires automatically or stops instantly on revocation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        androidx.compose.material3.TextButton(
                            onClick = onOpenPrivacyCenter,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = if (isBangla) "প্রাইভেসি ও নিরাপত্তা কেন্দ্র দেখুন →" else "Review Privacy & Security Center →"
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier
            .height(84.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardStatCard(
    value: String,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
