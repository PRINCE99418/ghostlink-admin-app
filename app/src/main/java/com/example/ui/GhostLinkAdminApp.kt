package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.OwnerAuthManager
import com.example.data.AdminRepository
import com.example.data.model.AdminTab
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncErrorBanner
import com.example.ui.screens.AccessDeniedScreen
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.OwnerSignInScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.UsersScreen
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestCardElevated
import com.example.ui.theme.ForestHairline
import com.example.ui.theme.GhostEmerald
import com.example.ui.theme.GhostEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnGhostEmerald
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun GhostLinkAdminApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            OwnerAuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    authError = null
                },
                onUnauthenticated = {},
            )
        }
    }

    when {
        currentUser == null -> {
            OwnerSignInScreen(
                isLoading = isSigningIn,
                errorMessage = authError,
                onSignInClick = {
                    isSigningIn = true
                    authError = null
                    OwnerAuthManager.onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isSigningIn = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onAuthError = { msg ->
                            isSigningIn = false
                            authError = msg
                        },
                        onAuthCancelled = {
                            isSigningIn = false
                        },
                    )
                },
            )
        }

        !OwnerAuthManager.isAuthorizedOwner(currentUser) -> {
            AccessDeniedScreen(
                signedInEmail = currentUser?.email,
                isEmailVerified = currentUser?.isEmailVerified == true,
                onSignOutClick = {
                    OwnerAuthManager.signOutOwner(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null },
                    )
                },
            )
        }

        else -> {
            val uid = currentUser!!.uid
            val ownerEmail = currentUser?.email.orEmpty()
            key(uid) {
                val appContext = context.applicationContext
                val vm: AdminViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        addInitializer(AdminViewModel::class) {
                            AdminViewModel(AdminRepository(appContext))
                        }
                    },
                )
                OwnerConsoleScaffold(
                    viewModel = vm,
                    ownerEmail = ownerEmail,
                    onSignOut = {
                        OwnerAuthManager.signOutOwner(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun OwnerConsoleScaffold(
    viewModel: AdminViewModel,
    ownerEmail: String,
    onSignOut: () -> Unit,
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val syncError by viewModel.syncErrorBanner.collectAsStateWithLifecycle()
    val stats by viewModel.overviewStats.collectAsStateWithLifecycle()
    val allPayments by viewModel.paymentRequests.collectAsStateWithLifecycle()
    val filteredPayments by viewModel.filteredPayments.collectAsStateWithLifecycle()
    val paymentFilter by viewModel.paymentFilter.collectAsStateWithLifecycle()
    val paymentSearch by viewModel.paymentSearch.collectAsStateWithLifecycle()
    val allUsers by viewModel.users.collectAsStateWithLifecycle()
    val filteredUsers by viewModel.filteredUsers.collectAsStateWithLifecycle()
    val userFilter by viewModel.userFilter.collectAsStateWithLifecycle()
    val userSearch by viewModel.userSearch.collectAsStateWithLifecycle()
    val trialRegistry by viewModel.trialRegistry.collectAsStateWithLifecycle()
    val paymentConfig by viewModel.paymentConfig.collectAsStateWithLifecycle()
    val busyKeys by viewModel.busyKeys.collectAsStateWithLifecycle()
    val isSavingConfig by viewModel.isSavingConfig.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMsg = stringResource(R.string.copied_to_clipboard)

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ForestCardElevated,
                        contentColor = TextPrimary,
                        actionColor = GhostEmerald,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            },
            topBar = {
                AdminTopBar(
                    ownerEmail = ownerEmail,
                    hasError = !syncError.isNullOrBlank(),
                    onRefresh = viewModel::retrySync,
                    onSignOut = onSignOut,
                )
            },
            bottomBar = {
                if (!useRail) {
                    AdminBottomBar(
                        activeTab = activeTab,
                        pendingCount = stats.pendingPaymentsCount,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    AdminNavRail(
                        activeTab = activeTab,
                        pendingCount = stats.pendingPaymentsCount,
                        onSelectTab = viewModel::selectTab,
                    )
                    VerticalDivider(color = ForestHairline, thickness = 1.dp)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val contentModifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)

                    SyncErrorBanner(
                        errorMessage = syncError,
                        onRetry = viewModel::retrySync,
                        onDismiss = viewModel::dismissSyncErrors,
                        modifier = contentModifier,
                    )

                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab_content",
                        modifier = contentModifier.weight(1f),
                    ) { tab ->
                        when (tab) {
                            AdminTab.OVERVIEW -> OverviewScreen(
                                stats = stats,
                                pendingPayments = allPayments.filter { it.isPending },
                                trialRegistry = trialRegistry,
                                onOpenPayments = { viewModel.selectTab(AdminTab.PAYMENTS) },
                                onOpenUsers = { viewModel.selectTab(AdminTab.USERS) },
                            )

                            AdminTab.PAYMENTS -> PaymentsScreen(
                                allRequests = allPayments,
                                filteredRequests = filteredPayments,
                                filter = paymentFilter,
                                searchQuery = paymentSearch,
                                busyKeys = busyKeys,
                                onFilterChange = viewModel::setPaymentFilter,
                                onSearchChange = viewModel::setPaymentSearch,
                                onApprove = viewModel::approvePayment,
                                onReject = viewModel::rejectPayment,
                                onCopied = { viewModel.notifyMessage(copiedMsg) },
                            )

                            AdminTab.USERS -> UsersScreen(
                                allUsers = allUsers,
                                filteredUsers = filteredUsers,
                                filter = userFilter,
                                searchQuery = userSearch,
                                busyKeys = busyKeys,
                                onFilterChange = viewModel::setUserFilter,
                                onSearchChange = viewModel::setUserSearch,
                                onToggleLock = viewModel::toggleUserLock,
                                onExtend7Days = viewModel::extendUser7Days,
                                onGrantPro = viewModel::grantPro,
                                onToggleBan = viewModel::toggleBanUser,
                                onCopied = { viewModel.notifyMessage(copiedMsg) },
                            )

                            AdminTab.CONFIG -> ConfigScreen(
                                remoteConfig = paymentConfig,
                                isSaving = isSavingConfig,
                                onSaveConfig = { updated -> viewModel.savePaymentConfig(updated) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTopBar(
    ownerEmail: String,
    hasError: Boolean,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    StatusPill(
                        label = if (hasError) "ERROR" else stringResource(R.string.status_live_sync),
                        textColor = if (hasError) StatusDanger else GhostEmerald,
                        containerColor = if (hasError) StatusDangerContainer else GhostEmeraldContainer,
                        showDot = true,
                    )
                }
                Text(
                    text = ownerEmail,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("top_bar_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Retry Firestore sync",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("top_bar_sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        HorizontalDivider(color = ForestHairline, thickness = 1.dp)
    }
}

@Composable
private fun AdminBottomBar(
    activeTab: AdminTab,
    pendingCount: Int,
    onSelectTab: (AdminTab) -> Unit,
) {
    Column(modifier = Modifier.background(ForestCard)) {
        HorizontalDivider(color = ForestHairline, thickness = 1.dp)
        NavigationBar(
            containerColor = ForestCard,
            contentColor = TextPrimary,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = 0.dp,
        ) {
            AdminTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val (selectedIcon, unselectedIcon) = tabIcons(tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        TabIconWithBadge(
                            icon = if (selected) selectedIcon else unselectedIcon,
                            contentDescription = tab.label,
                            badgeCount = if (tab == AdminTab.PAYMENTS) pendingCount else 0,
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GhostEmerald,
                        selectedTextColor = GhostEmerald,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = GhostEmeraldContainer,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AdminNavRail(
    activeTab: AdminTab,
    pendingCount: Int,
    onSelectTab: (AdminTab) -> Unit,
) {
    NavigationRail(
        containerColor = ForestCard,
        contentColor = TextPrimary,
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Spacer(Modifier.size(12.dp))
        AdminTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val (selectedIcon, unselectedIcon) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                icon = {
                    TabIconWithBadge(
                        icon = if (selected) selectedIcon else unselectedIcon,
                        contentDescription = tab.label,
                        badgeCount = if (tab == AdminTab.PAYMENTS) pendingCount else 0,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = GhostEmerald,
                    selectedTextColor = GhostEmerald,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                    indicatorColor = GhostEmeraldContainer,
                ),
            )
            Spacer(Modifier.size(6.dp))
        }
    }
}

@Composable
private fun TabIconWithBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    badgeCount: Int,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = StatusWarning,
                    contentColor = OnGhostEmerald,
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp),
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp),
        )
    }
}

private fun tabIcons(tab: AdminTab) = when (tab) {
    AdminTab.OVERVIEW -> Icons.Filled.Dashboard to Icons.Outlined.Dashboard
    AdminTab.PAYMENTS -> Icons.Filled.Payments to Icons.Outlined.Payments
    AdminTab.USERS -> Icons.Filled.Group to Icons.Outlined.Group
    AdminTab.CONFIG -> Icons.Filled.Tune to Icons.Outlined.Tune
}
