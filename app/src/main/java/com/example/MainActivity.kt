package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.model.UserProfile
import com.example.data.repository.UserProfileLookup
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.NotificationsSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AnalyticsTrackerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatorOnboardingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProfileSupportScreen
import com.example.ui.screens.PromoteAndDiscoverScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.InstaGrowTheme
import com.example.ui.viewmodel.InstaGrowViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomDestinations = listOf(
    NavDestination("dashboard", R.string.nav_dashboard, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination("promote", R.string.nav_discover, Icons.Rounded.Campaign, Icons.Outlined.Campaign),
    NavDestination("tracker", R.string.nav_analytics, Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    NavDestination("wallet", R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavDestination("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InstaGrowTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (!autoSignInChecked && user == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            AuthenticatedRoot(
                currentUserId = user.uid,
                defaultDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "creator",
                onSignOut = {
                    signOutUser(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    currentUserId: String,
    defaultDisplayName: String,
    onSignOut: () -> Unit
) {
    val viewModel: InstaGrowViewModel = viewModel(
        key = currentUserId,
        factory = InstaGrowViewModel.factory(currentUserId)
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = profileState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Loading your creator studio...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    when (val lookup = state.data) {
                        UserProfileLookup.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        UserProfileLookup.NotCreated -> {
                            CreatorOnboardingScreen(
                                defaultDisplayName = defaultDisplayName,
                                isBusy = isBusy,
                                onCreateProfile = { username, handle, niche, followers, refCode ->
                                    viewModel.createProfile(username, handle, niche, followers, refCode)
                                }
                            )
                        }
                        is UserProfileLookup.Found -> {
                            MainAppShell(
                                profile = lookup.profile,
                                viewModel = viewModel,
                                isBusy = isBusy,
                            onShowFeedback = { msg ->
                                    feedbackScope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppShell(
    profile: UserProfile,
    viewModel: InstaGrowViewModel,
    isBusy: Boolean,
    onShowFeedback: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val tasksState by viewModel.rewardTasksState.collectAsStateWithLifecycle()
    val txState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val myPromosState by viewModel.myPromotionsState.collectAsStateWithLifecycle()
    val communityPromosState by viewModel.communityPromotionsState.collectAsStateWithLifecycle()
    val featuredState by viewModel.featuredListingsState.collectAsStateWithLifecycle()
    val ticketsState by viewModel.myTicketsState.collectAsStateWithLifecycle()

    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminPromosState by viewModel.adminPromotionsState.collectAsStateWithLifecycle()
    val adminFeaturedState by viewModel.adminFeaturedState.collectAsStateWithLifecycle()
    val adminTicketsState by viewModel.adminTicketsState.collectAsStateWithLifecycle()
    val adminTasksState by viewModel.adminRewardTasksState.collectAsStateWithLifecycle()

    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val unreadCount = notifications.count { !it.read }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    if (currentRoute == "admin" && isAdmin) {
        AdminDashboardScreen(
            users = (adminUsersState as? UiState.Success)?.data ?: emptyList(),
            promotions = (adminPromosState as? UiState.Success)?.data ?: emptyList(),
            featuredListings = (adminFeaturedState as? UiState.Success)?.data ?: emptyList(),
            tickets = (adminTicketsState as? UiState.Success)?.data ?: emptyList(),
            rewardTasks = (adminTasksState as? UiState.Success)?.data ?: emptyList(),
            isBusy = isBusy,
            onAdjustUserCoins = { u, delta, reason -> viewModel.adminAdjustCoins(u, delta, reason) },
            onToggleUserStatus = { u -> viewModel.adminToggleUserStatus(u) },
            onUpdatePromotionStatus = { id, status -> viewModel.adminUpdatePromotionStatus(id, status) },
            onUpdateFeaturedStatus = { id, status -> viewModel.adminUpdateFeaturedStatus(id, status) },
            onReplyTicket = { t, st, reply -> viewModel.adminReplySupportTicket(t, st, reply) },
            onCreateRewardTask = { title, desc, coins, cat -> viewModel.adminCreateRewardTask(title, desc, coins, cat) },
            onToggleRewardTask = { task -> viewModel.adminToggleRewardTask(task) },
            onBack = { navController.popBackStack() }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "InstaGrow Coins",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        CoinBalancePill(
                            coins = profile.coinsBalance,
                            onClick = {
                                navController.navigate("wallet") { launchSingleTop = true }
                            }
                        )
                        if (isAdmin) {
                            IconButton(
                                onClick = {
                                    navController.navigate("admin") { launchSingleTop = true }
                                },
                                modifier = Modifier.testTag("topbar_admin_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = stringResource(R.string.cd_admin_console),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("topbar_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                        bottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo("dashboard") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.height(12.dp))
                        bottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo("dashboard") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "dashboard",
                    modifier = Modifier.weight(1f)
                ) {
                    composable("dashboard") {
                        DashboardScreen(
                            profile = profile,
                            tasks = (tasksState as? UiState.Success)?.data ?: emptyList(),
                            myPromotions = (myPromosState as? UiState.Success)?.data ?: emptyList(),
                            isBusy = isBusy,
                            onClaimDailyReward = { viewModel.claimDailyReward(profile) },
                            onCompleteActivity = { task -> viewModel.completeActivity(profile, task) },
                            onApplyReferralCode = { code -> viewModel.applyReferralCode(profile, code) },
                            onNavigateToPromote = {
                                navController.navigate("promote") { launchSingleTop = true }
                            },
                            onNavigateToTracker = {
                                navController.navigate("tracker") { launchSingleTop = true }
                            },
                            onNavigateToWallet = {
                                navController.navigate("wallet") { launchSingleTop = true }
                            },
                            onShowToast = onShowFeedback
                        )
                    }
                    composable("promote") {
                        PromoteAndDiscoverScreen(
                            profile = profile,
                            featuredListings = (featuredState as? UiState.Success)?.data ?: emptyList(),
                            communityPromotions = (communityPromosState as? UiState.Success)?.data ?: emptyList(),
                            myPromotions = (myPromosState as? UiState.Success)?.data ?: emptyList(),
                            isBusy = isBusy,
                            onLaunchPromotion = { name, goal, cost, reach ->
                                viewModel.launchPromotion(profile, name, goal, cost, reach)
                            },
                            onTogglePromotionStatus = { promo -> viewModel.togglePromotionStatus(promo) },
                            onSupportPromotion = { promoId -> viewModel.supportCommunityPromotion(promoId) },
                            onLaunchFeaturedListing = { tierKey, bio, cost ->
                                viewModel.launchFeaturedListing(profile, tierKey, bio, cost)
                            },
                            onVisitFeaturedProfile = { listingId -> viewModel.recordFeaturedVisit(listingId) }
                        )
                    }
                    composable("tracker") {
                        AnalyticsTrackerScreen(
                            profile = profile,
                            snapshots = (analyticsState as? UiState.Success)?.data ?: emptyList(),
                            isBusy = isBusy,
                            onLogSnapshot = { followers, likes, views, label ->
                                viewModel.logAnalyticsSnapshot(followers, likes, views, label)
                            }
                        )
                    }
                    composable("wallet") {
                        WalletScreen(
                            profile = profile,
                            transactions = (txState as? UiState.Success)?.data ?: emptyList()
                        )
                    }
                    composable("profile") {
                        ProfileSupportScreen(
                            profile = profile,
                            isAdmin = isAdmin,
                            unreadAlertsCount = unreadCount,
                            myTickets = (ticketsState as? UiState.Success)?.data ?: emptyList(),
                            isBusy = isBusy,
                            onUpdateProfile = { u, h, n -> viewModel.updateProfile(u, h, n) },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenAdminDashboard = {
                                navController.navigate("admin") { launchSingleTop = true }
                            },
                            onSubmitTicket = { sub, cat, msg ->
                                viewModel.submitSupportTicket(profile.username, sub, cat, msg)
                            },
                            onSignOut = onSignOut
                        )
                    }
                    composable("admin") {
                        AdminDashboardScreen(
                            users = (adminUsersState as? UiState.Success)?.data ?: emptyList(),
                            promotions = (adminPromosState as? UiState.Success)?.data ?: emptyList(),
                            featuredListings = (adminFeaturedState as? UiState.Success)?.data ?: emptyList(),
                            tickets = (adminTicketsState as? UiState.Success)?.data ?: emptyList(),
                            rewardTasks = (adminTasksState as? UiState.Success)?.data ?: emptyList(),
                            isBusy = isBusy,
                            onAdjustUserCoins = { u, delta, reason -> viewModel.adminAdjustCoins(u, delta, reason) },
                            onToggleUserStatus = { u -> viewModel.adminToggleUserStatus(u) },
                            onUpdatePromotionStatus = { id, status -> viewModel.adminUpdatePromotionStatus(id, status) },
                            onUpdateFeaturedStatus = { id, status -> viewModel.adminUpdateFeaturedStatus(id, status) },
                            onReplyTicket = { t, st, reply -> viewModel.adminReplySupportTicket(t, st, reply) },
                            onCreateRewardTask = { title, desc, coins, cat -> viewModel.adminCreateRewardTask(title, desc, coins, cat) },
                            onToggleRewardTask = { task -> viewModel.adminToggleRewardTask(task) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            onDismiss = { showNotificationsSheet = false },
            onMarkRead = { id -> viewModel.markNotificationRead(id) },
            onMarkAllRead = { viewModel.markAllNotificationsRead(notifications) }
        )
    }
}
