package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.datastore.AppPreferences
import com.example.core.theme.LocateBDTheme
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiState
import com.example.feature.admin.AdminViewModel
import com.example.feature.admin.AdminWorkspaceScreen
import com.example.feature.authentication.AuthScreen
import com.example.feature.authentication.BiometricUnlockGate
import com.example.feature.authentication.signOutUser
import com.example.feature.callerid.CallerIdScreen
import com.example.feature.home.HomeScreen
import com.example.feature.location.LocationScreen
import com.example.feature.lookup.LookupScreen
import com.example.feature.main.LocateBdViewModel
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.onboarding.SplashScreen
import com.example.feature.profile.AppSettingsScreen
import com.example.feature.profile.HelpAboutScreen
import com.example.feature.profile.NotificationsScreen
import com.example.feature.profile.PrivacyCenterScreen
import com.example.feature.profile.ProfileScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object LocateBdRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_LOOKUP = "lookup"
    const val ROUTE_CALLER_ID = "caller_id"
    const val ROUTE_LOCATION = "location"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_PRIVACY = "privacy"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_HELP_ABOUT = "help_about"
    const val ROUTE_ADMIN = "admin"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : FragmentActivity() {

    private var pendingInviteDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractInviteToken(intent)?.let { pendingInviteDeepLink = it }

        setContent {
            val app = applicationContext as LocateBDApplication
            val prefs by app.container.preferencesManager.preferences
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            val isBangla = prefs.language == AppLanguage.BANGLA

            LocateBDTheme(themeMode = prefs.themeMode, isBangla = isBangla) {
                LocateBdRoot(
                    app = app,
                    prefs = prefs,
                    pendingInviteToken = pendingInviteDeepLink,
                    onConsumeInviteToken = { pendingInviteDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractInviteToken(intent)?.let { pendingInviteDeepLink = it }
    }

    private fun extractInviteToken(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme == "locatebd" && data.host == "invite") {
            return data.lastPathSegment?.takeIf { it.isNotBlank() }
        }
        return null
    }
}

@Composable
private fun LocateBdRoot(
    app: LocateBDApplication,
    prefs: AppPreferences,
    pendingInviteToken: String?,
    onConsumeInviteToken: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var biometricUnlocked by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                biometricUnlocked = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        showSplash -> {
            SplashScreen(onSplashFinished = { showSplash = false })
        }
        !prefs.onboardingCompleted -> {
            OnboardingScreen(
                onFinishOnboarding = {
                    scope.launch { app.container.preferencesManager.setOnboardingCompleted(true) }
                }
            )
        }
        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    biometricUnlocked = true
                }
            )
        }
        prefs.biometricLockEnabled && !biometricUnlocked -> {
            BiometricUnlockGate(
                onUnlocked = { biometricUnlocked = true },
                onSignOutFallback = {
                    signOutUser(credentialManager, scope)
                }
            )
        }
        else -> {
            val user = currentUser!!
            val uid = user.uid
            key(uid) {
                val viewModel: LocateBdViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val application = checkNotNull(this[APPLICATION_KEY]) as LocateBDApplication
                            val c = application.container
                            LocateBdViewModel(
                                currentUserId = uid,
                                authRepository = c.authRepository,
                                lookupRepository = c.lookupAndCallerRepository,
                                locationRepository = c.locationSharingRepository,
                                notificationRepository = c.notificationRepository,
                                preferencesManager = c.preferencesManager,
                                networkMonitor = c.networkMonitor
                            )
                        }
                    }
                )
                val isAdmin = remember(user) { app.container.authRepository.isBootstrappedAdmin(user) }
                LocateBdAuthenticatedApp(
                    currentUserId = uid,
                    isAdmin = isAdmin,
                    viewModel = viewModel,
                    prefs = prefs,
                    pendingInviteToken = pendingInviteToken,
                    onConsumeInviteToken = onConsumeInviteToken,
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )
            }
        }
    }
}

@Composable
private fun LocateBdAuthenticatedApp(
    currentUserId: String,
    isAdmin: Boolean,
    viewModel: LocateBdViewModel,
    prefs: AppPreferences,
    pendingInviteToken: String?,
    onConsumeInviteToken: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isBangla = prefs.language == AppLanguage.BANGLA
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val userProfile = (userProfileState as? UiState.Success)?.data
    val lookupHistoryState by viewModel.lookupHistory.collectAsStateWithLifecycle()
    val offlineCache by viewModel.offlineCachedLookups.collectAsStateWithLifecycle()
    val approvedReportsState by viewModel.approvedReports.collectAsStateWithLifecycle()
    val verifiedBusinesses by viewModel.verifiedBusinesses.collectAsStateWithLifecycle()
    val sentInvitations by viewModel.sentInvitations.collectAsStateWithLifecycle()
    val receivedInvitations by viewModel.receivedInvitations.collectAsStateWithLifecycle()
    val mySharedSessions by viewModel.mySharedSessions.collectAsStateWithLifecycle()
    val sharedWithMeSessions by viewModel.sharedWithMeSessions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val searchInput by viewModel.searchInput.collectAsStateWithLifecycle()
    val lookupState by viewModel.lookupState.collectAsStateWithLifecycle()
    val lastCreatedInvitation by viewModel.lastCreatedInvitation.collectAsStateWithLifecycle()
    val inspectedInvitation by viewModel.inspectedInvitation.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var callerIdInitialTab by remember { mutableIntStateOf(0) }
    var prefillReportNumber by remember { mutableStateOf("") }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(pendingInviteToken) {
        if (!pendingInviteToken.isNullOrBlank()) {
            viewModel.inspectInvitationCode(pendingInviteToken)
            navController.navigate(LocateBdRoutes.ROUTE_LOCATION) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeInviteToken()
        }
    }

    val navTabs = listOf(
        BottomNavTab(
            LocateBdRoutes.ROUTE_HOME,
            R.string.nav_home,
            Icons.Filled.Home,
            Icons.Outlined.Home,
            "nav_tab_home"
        ),
        BottomNavTab(
            LocateBdRoutes.ROUTE_LOOKUP,
            R.string.nav_lookup,
            Icons.Filled.Search,
            Icons.Outlined.Search,
            "nav_tab_lookup"
        ),
        BottomNavTab(
            LocateBdRoutes.ROUTE_CALLER_ID,
            R.string.nav_caller_id,
            Icons.Filled.PhoneInTalk,
            Icons.Outlined.PhoneInTalk,
            "nav_tab_caller_id"
        ),
        BottomNavTab(
            LocateBdRoutes.ROUTE_LOCATION,
            R.string.nav_location,
            Icons.Filled.LocationOn,
            Icons.Outlined.LocationOn,
            "nav_tab_location"
        ),
        BottomNavTab(
            LocateBdRoutes.ROUTE_PROFILE,
            R.string.nav_profile,
            Icons.Filled.Person,
            Icons.Outlined.Person,
            "nav_tab_profile"
        )
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomOrRail = navTabs.any { it.route == currentRoute }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomOrRail && !useRail) {
                    NavigationBar {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBottomOrRail && useRail) {
                    NavigationRail {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = LocateBdRoutes.ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(LocateBdRoutes.ROUTE_HOME) {
                        HomeScreen(
                            userProfile = userProfile,
                            searchQuery = searchInput,
                            onSearchQueryChange = viewModel::updateSearchInput,
                            onSearchSubmit = { num ->
                                viewModel.analyzeNumber(num)
                                navigateToTab(LocateBdRoutes.ROUTE_LOOKUP)
                            },
                            lookupHistoryState = lookupHistoryState,
                            reportsState = approvedReportsState,
                            mySharedSessions = mySharedSessions,
                            sharedWithMeSessions = sharedWithMeSessions,
                            sentInvitations = sentInvitations,
                            notifications = notifications,
                            isOnline = isOnline,
                            demoModeEnabled = prefs.demoModeEnabled,
                            isBangla = isBangla,
                            themeMode = prefs.themeMode,
                            onToggleTheme = {
                                val next = when (prefs.themeMode) {
                                    ThemeMode.DARK -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.SYSTEM
                                    ThemeMode.SYSTEM -> ThemeMode.DARK
                                }
                                viewModel.setThemeMode(next)
                            },
                            onOpenNotifications = { navController.navigate(LocateBdRoutes.ROUTE_NOTIFICATIONS) },
                            onOpenProfile = { navigateToTab(LocateBdRoutes.ROUTE_PROFILE) },
                            onQuickLookup = { navigateToTab(LocateBdRoutes.ROUTE_LOOKUP) },
                            onQuickCallerId = {
                                callerIdInitialTab = 0
                                navigateToTab(LocateBdRoutes.ROUTE_CALLER_ID)
                            },
                            onQuickSpamCheck = {
                                callerIdInitialTab = 1
                                navigateToTab(LocateBdRoutes.ROUTE_CALLER_ID)
                            },
                            onQuickShareLocation = { navigateToTab(LocateBdRoutes.ROUTE_LOCATION) },
                            onOpenPrivacyCenter = { navController.navigate(LocateBdRoutes.ROUTE_PRIVACY) }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_LOOKUP) {
                        LookupScreen(
                            searchQuery = searchInput,
                            onSearchQueryChange = viewModel::updateSearchInput,
                            onAnalyzeNumber = viewModel::analyzeNumber,
                            lookupState = lookupState,
                            historyState = lookupHistoryState,
                            offlineCache = offlineCache,
                            isOnline = isOnline,
                            isBangla = isBangla,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDeleteHistory = viewModel::deleteLookupHistory,
                            onReportNumber = { normalized ->
                                prefillReportNumber = normalized
                                callerIdInitialTab = 0
                                navigateToTab(LocateBdRoutes.ROUTE_CALLER_ID)
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_CALLER_ID) {
                        CallerIdScreen(
                            reportsState = approvedReportsState,
                            initialTab = callerIdInitialTab,
                            prefillReportNumber = prefillReportNumber,
                            callScreeningEnabled = prefs.callScreeningEnabled,
                            demoModeEnabled = prefs.demoModeEnabled,
                            isBangla = isBangla,
                            onToggleCallScreening = viewModel::setCallScreeningEnabled,
                            onSubmitReport = { num, cat, label, desc, ev ->
                                prefillReportNumber = ""
                                viewModel.submitCallerReport(num, cat, label, desc, ev)
                            },
                            onVoteReport = viewModel::voteOrFlagReport
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_LOCATION) {
                        LocationScreen(
                            currentUserId = currentUserId,
                            mySharedSessions = mySharedSessions,
                            sharedWithMeSessions = sharedWithMeSessions,
                            sentInvitations = sentInvitations,
                            receivedInvitations = receivedInvitations,
                            lastCreatedInvitation = lastCreatedInvitation,
                            inspectedInvitationState = inspectedInvitation,
                            isOnline = isOnline,
                            demoModeEnabled = prefs.demoModeEnabled,
                            reducedMotion = prefs.reducedMotion,
                            isBangla = isBangla,
                            onCreateInvitation = viewModel::createLocationInvitation,
                            onDismissCreatedInvitation = viewModel::clearLastCreatedInvitation,
                            onInspectInvitationCode = viewModel::inspectInvitationCode,
                            onDismissInspectedInvitation = viewModel::clearInspectedInvitation,
                            onApproveAndStartSharing = { inv ->
                                viewModel.approveInvitationAndStartService(context, inv)
                            },
                            onRejectInvitation = viewModel::rejectInvitation,
                            onCancelPendingInvitation = viewModel::cancelPendingInvitation,
                            onStopOrRevokeSession = { session, revoke ->
                                viewModel.stopOrRevokeSession(context, session, revoke)
                            },
                            onDeleteSessionHistory = viewModel::deleteSessionHistory,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_PROFILE) {
                        ProfileScreen(
                            userProfile = userProfile,
                            isAdmin = isAdmin,
                            unreadNotifications = notifications.count { !it.read },
                            isBangla = isBangla,
                            onUpdateProfile = viewModel::updateProfile,
                            onOpenNotifications = { navController.navigate(LocateBdRoutes.ROUTE_NOTIFICATIONS) },
                            onOpenPrivacyCenter = { navController.navigate(LocateBdRoutes.ROUTE_PRIVACY) },
                            onOpenSettings = { navController.navigate(LocateBdRoutes.ROUTE_SETTINGS) },
                            onOpenHelpAbout = { navController.navigate(LocateBdRoutes.ROUTE_HELP_ABOUT) },
                            onOpenAdminWorkspace = { navController.navigate(LocateBdRoutes.ROUTE_ADMIN) },
                            onSignOut = onSignOut
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_NOTIFICATIONS) {
                        BackHandler { navController.popBackStack() }
                        NotificationsScreen(
                            notifications = notifications,
                            isBangla = isBangla,
                            onMarkRead = viewModel::markNotificationRead,
                            onDelete = viewModel::deleteNotification,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_PRIVACY) {
                        BackHandler { navController.popBackStack() }
                        PrivacyCenterScreen(
                            mySharedSessions = mySharedSessions,
                            biometricEnabled = prefs.biometricLockEnabled,
                            notificationsEnabled = userProfile?.notificationsEnabled ?: true,
                            isBangla = isBangla,
                            onToggleBiometric = viewModel::setBiometricEnabled,
                            onToggleNotifications = viewModel::setNotificationsEnabled,
                            onRevokeAllSharing = { viewModel.revokeAllActiveSharing(context) },
                            onClearLocalCache = viewModel::clearLocalCache,
                            onExportPersonalData = viewModel::buildPersonalDataExportJson,
                            onDeleteAccount = {
                                viewModel.deleteAccountAndSignOut(onDeleted = onSignOut)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_SETTINGS) {
                        BackHandler { navController.popBackStack() }
                        AppSettingsScreen(
                            preferences = prefs,
                            isBangla = isBangla,
                            onSelectLanguage = viewModel::setLanguage,
                            onSelectTheme = viewModel::setThemeMode,
                            onToggleDemoMode = viewModel::setDemoModeEnabled,
                            onToggleReducedMotion = viewModel::setReducedMotion,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_HELP_ABOUT) {
                        BackHandler { navController.popBackStack() }
                        HelpAboutScreen(
                            isBangla = isBangla,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LocateBdRoutes.ROUTE_ADMIN) {
                        BackHandler { navController.popBackStack() }
                        val adminViewModel: AdminViewModel = viewModel(
                            key = "admin_$currentUserId",
                            factory = viewModelFactory {
                                initializer {
                                    val application = checkNotNull(this[APPLICATION_KEY]) as LocateBDApplication
                                    AdminViewModel(application.container.adminRepository)
                                }
                            }
                        )
                        val allReports by adminViewModel.allReports.collectAsStateWithLifecycle()
                        val allUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
                        val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
                        val adminStatus by adminViewModel.statusMessage.collectAsStateWithLifecycle()

                        LaunchedEffect(adminStatus) {
                            val msg = adminStatus
                            if (!msg.isNullOrBlank()) {
                                snackbarHostState.showSnackbar(msg)
                                adminViewModel.consumeStatusMessage()
                            }
                        }

                        AdminWorkspaceScreen(
                            reportsState = allReports,
                            usersState = allUsers,
                            businesses = verifiedBusinesses,
                            auditLogs = auditLogs,
                            onModerateReport = adminViewModel::moderateReport,
                            onToggleUserStatus = adminViewModel::toggleUserSuspension,
                            onAddVerifiedBusiness = adminViewModel::addVerifiedBusiness,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
