package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.AuthScreen
import com.example.data.model.FriendshipStatus
import com.example.data.model.NotificationType
import com.example.data.model.Post
import com.example.data.model.PostVisibility
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.data.remote.SocialRepository
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.CreatePostDialog
import com.example.ui.components.CreateStoryDialog
import com.example.ui.components.StoryViewerDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ConversationsScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.MenuHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSearchScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.DemoSocialViewModel
import com.example.ui.viewmodel.ProfileGateState
import com.example.ui.viewmodel.SocialController
import com.example.ui.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val FEED = "feed"
    const val FRIENDS = "friends"
    const val REELS = "reels"
    const val MARKETPLACE = "marketplace"
    const val GROUPS = "groups"
    const val NOTIFICATIONS = "notifications"
    const val MENU = "menu"
    const val CHATS = "chats"
    const val PROFILE_SEARCH = "profile_search"
    const val CHAT_DETAIL = "chat/{conversationId}"
    const val PROFILE_DETAIL = "profile/{userId}"
    const val GROUP_DETAIL = "group/{groupId}"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryTabs = listOf(
    TopTab(Routes.FEED, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopTab(Routes.FRIENDS, "Friends", Icons.Filled.People, Icons.Outlined.People),
    TopTab(Routes.REELS, "Reels", Icons.Filled.Movie, Icons.Outlined.Movie),
    TopTab(Routes.MARKETPLACE, "Market", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    TopTab(Routes.NOTIFICATIONS, "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    TopTab(Routes.MENU, "Menu", Icons.Filled.Menu, Icons.Outlined.Menu)
)

@Composable
fun AppNavigation(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val authPrefs = remember(context) { com.example.data.prefs.AuthPreferences(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by remember { mutableStateOf(false) }
    var demoDisplayName by remember { mutableStateOf("Alex Morgan") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser?.uid) {
        val signedInUser = currentUser
        if (signedInUser != null) {
            isDemoMode = false
            authPrefs.saveSignedInAccount(
                displayName = signedInUser.displayName.orEmpty().ifBlank {
                    signedInUser.email?.substringBefore("@")
                        ?: signedInUser.phoneNumber.orEmpty()
                },
                email = signedInUser.email.orEmpty().ifBlank { signedInUser.phoneNumber.orEmpty() },
                photoUrl = signedInUser.photoUrl?.toString().orEmpty()
            )
        }
    }

    val user = currentUser
    val sessionKey = when {
        user != null -> "auth_${user.uid}"
        isDemoMode -> "demo"
        else -> "signed_out"
    }

    AnimatedContent(
        targetState = sessionKey,
        transitionSpec = {
            (fadeIn(tween(380)) +
                scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)) +
                slideInVertically(tween(360)) { it / 18 }) togetherWith
                fadeOut(tween(240))
        },
        label = "app_entry_transition"
    ) { state ->
        when {
            state.startsWith("auth_") && user != null -> {
                key(user.uid) {
                    val vm: SocialViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                SocialViewModel(SocialRepository(db), user.uid)
                            }
                        }
                    )
                    val credentialManager = remember(context) { androidx.credentials.CredentialManager.create(context) }
                    val gateScope = rememberCoroutineScope()
                    LaunchedEffect(user.uid) {
                        vm.bootstrapUser(user)
                    }
                    val profileGate by vm.profileGate.collectAsStateWithLifecycle()

                    AnimatedContent(
                        targetState = profileGate,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                        label = "profile_gate_transition"
                    ) { gate ->
                        when (gate) {
                            ProfileGateState.Checking -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        androidx.compose.material3.CircularProgressIndicator(color = SocialBlue)
                                        Text(
                                            text = "Setting up your UFERA workspace...",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            is ProfileGateState.NeedsSetup -> {
                                ProfileSetupScreen(
                                    phoneNumber = gate.phoneNumber,
                                    isSubmitting = gate.isSubmitting,
                                    errorMessage = gate.errorMessage,
                                    onSubmit = { name, username, bio ->
                                        vm.submitProfileSetup(name, username, bio)
                                    },
                                    onSignOut = {
                                        com.example.auth.signOut(credentialManager, gateScope)
                                    }
                                )
                            }
                            is ProfileGateState.Error -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(24.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Couldn't verify your profile",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = gate.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        androidx.compose.material3.Button(
                                            onClick = { vm.bootstrapUser(user) }
                                        ) {
                                            Text("Retry")
                                        }
                                        TextButton(
                                            onClick = {
                                                com.example.auth.signOut(credentialManager, gateScope)
                                            }
                                        ) {
                                            Text("Sign Out")
                                        }
                                    }
                                }
                            }
                            ProfileGateState.Ready -> {
                                CircleBookMainShell(
                                    viewModel = vm,
                                    isDarkTheme = isDarkTheme,
                                    onToggleDarkTheme = onToggleDarkTheme
                                )
                            }
                        }
                    }
                }
            }
            state == "demo" -> {
                key("demo") {
                    val demoVm: DemoSocialViewModel = viewModel()
                    LaunchedEffect(demoDisplayName) {
                        demoVm.applyDemoUserName(demoDisplayName)
                    }
                    CircleBookMainShell(
                        viewModel = demoVm,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onExitDemo = { isDemoMode = false }
                    )
                }
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onEnterDemo = { customName ->
                        demoDisplayName = customName.trim().ifBlank { "Alex Morgan" }
                        isDemoMode = true
                    }
                )
            }
        }
    }
}

@Composable
private fun CircleBookMainShell(
    viewModel: SocialController,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onExitDemo: () -> Unit = {}
) {
    val currentUserId = viewModel.currentUserId

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.FEED

    val snackbarHostState = remember { SnackbarHostState() }
    val shellScope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val unreadNotifications = (notificationsState as? UiState.Success)?.data?.count { !it.seen } ?: 0
    val pendingFriendReqs = (friendshipsState as? UiState.Success)?.data?.count {
        it.parsedStatus() == FriendshipStatus.PENDING && it.recipientId == currentUserId
    } ?: 0
    val unreadMessages = (conversationsState as? UiState.Success)?.data?.sumOf {
        it.unreadCountFor(currentUserId)
    } ?: 0

    var searchVisible by remember { mutableStateOf(false) }
    var composerConfig by remember { mutableStateOf<Triple<Boolean, Boolean, Boolean>?>(null) }
    var showStoryCreator by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }

    val isTopTab = currentRoute in primaryTabs.map { it.route }
    val showTopHeader = isTopTab && currentRoute != Routes.REELS

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.FEED) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopTab) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(modifier = Modifier.weight(0.2f))
                    primaryTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val badgeCount = when (tab.route) {
                            Routes.NOTIFICATIONS -> unreadNotifications
                            Routes.FRIENDS -> pendingFriendReqs
                            else -> 0
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                TabIconWithBadge(
                                    icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    label = tab.label,
                                    badgeCount = badgeCount,
                                    selected = selected
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        AnimatedVisibility(
                            visible = showTopHeader,
                            enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                        ) {
                            CircleBookTopBar(
                                onCreateClick = { composerConfig = Triple(false, false, false) },
                                onSearchClick = {
                                    navController.navigate(Routes.PROFILE_SEARCH) {
                                        launchSingleTop = true
                                    }
                                },
                                onMessengerClick = { navController.navigate(Routes.CHATS) },
                                unreadMessagesCount = unreadMessages
                            )
                        }
                        AnimatedVisibility(
                            visible = viewModel.isDemoMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            DemoModeBanner(onExitDemo = onExitDemo)
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && isTopTab) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val badgeCount = when (tab.route) {
                                    Routes.NOTIFICATIONS -> unreadNotifications
                                    Routes.FRIENDS -> pendingFriendReqs
                                    else -> 0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        TabIconWithBadge(
                                            icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            label = tab.label,
                                            badgeCount = badgeCount,
                                            selected = selected
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SocialBlue,
                                        selectedTextColor = SocialBlue,
                                        indicatorColor = SocialBlue.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.testTag("tab_${tab.route}")
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .let { if (!showTopHeader) it.statusBarsPadding() else it }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.FEED,
                    enterTransition = {
                        fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 12 }
                    },
                    exitTransition = {
                        fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 16 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(240)) + slideInHorizontally(tween(260)) { -it / 12 }
                    },
                    popExitTransition = {
                        fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 12 }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(Routes.FEED) {
                        FeedScreen(
                            viewModel = viewModel,
                            searchVisible = searchVisible,
                            onOpenComposer = { p, r, f -> composerConfig = Triple(p, r, f) },
                            onAddStory = { showStoryCreator = true },
                            onViewStory = { activeStory = it },
                            onOpenComments = { activeCommentsPost = it },
                            onAuthorClick = { uid -> navController.navigate("profile/$uid") },
                            onGroupClick = { gid -> navController.navigate("group/$gid") }
                        )
                    }
                    composable(Routes.FRIENDS) {
                        FriendsScreen(
                            viewModel = viewModel,
                            onProfileClick = { uid -> navController.navigate("profile/$uid") },
                            onOpenProfileSearch = {
                                navController.navigate(Routes.PROFILE_SEARCH) {
                                    launchSingleTop = true
                                }
                            },
                            onMessageClick = { profile ->
                                viewModel.openConversationWith(profile) { cid ->
                                    navController.navigate("chat/$cid")
                                }
                            }
                        )
                    }
                    composable(Routes.REELS) {
                        ReelsScreen(
                            viewModel = viewModel,
                            onCreateReel = { composerConfig = Triple(false, true, false) },
                            onOpenComments = { activeCommentsPost = it },
                            onAuthorClick = { uid -> navController.navigate("profile/$uid") }
                        )
                    }
                    composable(Routes.MARKETPLACE) {
                        MarketplaceScreen(
                            viewModel = viewModel,
                            onMessageSeller = { seller, intro ->
                                viewModel.openConversationWith(seller, intro) { cid ->
                                    navController.navigate("chat/$cid")
                                }
                            }
                        )
                    }
                    composable(Routes.GROUPS) {
                        GroupsScreen(
                            viewModel = viewModel,
                            onOpenGroup = { grp -> navController.navigate("group/${grp.id}") }
                        )
                    }
                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            viewModel = viewModel,
                            onNotificationClick = { notif ->
                                when (notif.parsedType()) {
                                    NotificationType.MESSAGE -> {
                                        if (!notif.targetId.isNullOrBlank()) {
                                            navController.navigate("chat/${notif.targetId}")
                                        } else {
                                            navController.navigate(Routes.CHATS)
                                        }
                                    }
                                    NotificationType.FRIEND_REQUEST, NotificationType.FRIEND_ACCEPT -> {
                                        navigateTopTab(Routes.FRIENDS)
                                    }
                                    else -> navigateTopTab(Routes.FEED)
                                }
                            }
                        )
                    }
                    composable(Routes.MENU) {
                        MenuHubScreen(
                            viewModel = viewModel,
                            isDarkTheme = isDarkTheme,
                            onToggleDarkTheme = onToggleDarkTheme,
                            onOpenProfile = { navController.navigate("profile/$currentUserId") },
                            onOpenProfileSearch = {
                                navController.navigate(Routes.PROFILE_SEARCH) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenFriends = { navigateTopTab(Routes.FRIENDS) },
                            onOpenGroups = { navController.navigate(Routes.GROUPS) },
                            onOpenMarketplace = { navigateTopTab(Routes.MARKETPLACE) },
                            onOpenReels = { navigateTopTab(Routes.REELS) },
                            onOpenChats = { navController.navigate(Routes.CHATS) },
                            unreadMessagesCount = unreadMessages,
                            onExitDemo = onExitDemo
                        )
                    }
                    composable(Routes.PROFILE_SEARCH) {
                        ProfileSearchScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onProfileClick = { uid -> navController.navigate("profile/$uid") }
                        )
                    }
                    composable(Routes.CHATS) {
                        ConversationsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenChat = { cid -> navController.navigate("chat/$cid") }
                        )
                    }
                    composable(
                        route = Routes.CHAT_DETAIL,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { entry ->
                        val cid = entry.arguments?.getString("conversationId") ?: return@composable
                        ChatScreen(
                            conversationId = cid,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onProfileClick = { uid -> navController.navigate("profile/$uid") }
                        )
                    }
                    composable(
                        route = Routes.PROFILE_DETAIL,
                        arguments = listOf(navArgument("userId") { type = NavType.StringType })
                    ) { entry ->
                        val uid = entry.arguments?.getString("userId") ?: currentUserId
                        ProfileScreen(
                            targetUserId = uid,
                            viewModel = viewModel,
                            showBack = true,
                            onBack = { navController.popBackStack() },
                            onOpenComments = { activeCommentsPost = it },
                            onGroupClick = { gid -> navController.navigate("group/$gid") },
                            onMessageUser = { targetProfile ->
                                viewModel.openConversationWith(targetProfile) { cid ->
                                    navController.navigate("chat/$cid")
                                }
                            },
                            onSearchProfiles = {
                                navController.navigate(Routes.PROFILE_SEARCH) {
                                    launchSingleTop = true
                                }
                            },
                            onShowMessage = { msg ->
                                shellScope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                    composable(
                        route = Routes.GROUP_DETAIL,
                        arguments = listOf(navArgument("groupId") { type = NavType.StringType })
                    ) { entry ->
                        val gid = entry.arguments?.getString("groupId") ?: return@composable
                        GroupDetailScreen(
                            groupId = gid,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onAuthorClick = { uid -> navController.navigate("profile/$uid") },
                            onOpenComments = { activeCommentsPost = it }
                        )
                    }
                }
            }
        }
    }

    composerConfig?.let { (photo, reel, feeling) ->
        CreatePostDialog(
            initialPhotoMode = photo,
            initialReelMode = reel,
            initialFeelingMode = feeling,
            onDismiss = { composerConfig = null },
            onSubmit = { content, mediaRef, mediaType, bgKey, feelingText, loc, vis ->
                viewModel.createPost(
                    content = content,
                    mediaRef = mediaRef,
                    mediaType = mediaType,
                    bgGradientKey = bgKey,
                    feeling = feelingText,
                    locationTag = loc,
                    visibility = vis
                )
                composerConfig = null
            }
        )
    }

    if (showStoryCreator) {
        CreateStoryDialog(
            onDismiss = { showStoryCreator = false },
            onSubmit = { caption, mediaRef, bgKey ->
                viewModel.createStory(caption, mediaRef, bgKey)
                showStoryCreator = false
            }
        )
    }

    activeStory?.let { story ->
        StoryViewerDialog(
            story = story,
            onDismiss = { activeStory = null }
        )
    }

    activeCommentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            onDismiss = { activeCommentsPost = null },
            onAuthorClick = { uid ->
                activeCommentsPost = null
                navController.navigate("profile/$uid")
            }
        )
    }
}

@Composable
private fun DemoModeBanner(onExitDemo: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("demo_mode_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Demo Mode • Local interactive preview",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(
                onClick = onExitDemo,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("exit_demo_button")
            ) {
                Text(
                    text = "Sign In",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SocialBlue
                )
            }
        }
    }
}

@Composable
private fun CircleBookTopBar(
    onCreateClick: () -> Unit,
    onSearchClick: () -> Unit,
    onMessengerClick: () -> Unit,
    unreadMessagesCount: Int = 0
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = "UFERA",
                style = MaterialTheme.typography.headlineMedium,
                color = SocialBlue,
                fontWeight = FontWeight.ExtraBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopCircleAction(
                    icon = Icons.Default.Add,
                    description = "Create post",
                    tag = "top_create_button",
                    onClick = onCreateClick
                )
                TopCircleAction(
                    icon = Icons.Default.Search,
                    description = "Search",
                    tag = "top_search_button",
                    onClick = onSearchClick
                )
                TopCircleAction(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    description = "Messenger",
                    tag = "top_messenger_button",
                    badgeCount = unreadMessagesCount,
                    onClick = onMessengerClick
                )
            }
        }
    }
}

@Composable
private fun TopCircleAction(
    icon: ImageVector,
    description: String,
    tag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val actionSurface: @Composable () -> Unit = {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .size(40.dp)
                .testTag(tag)
        ) {
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }

    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.error) {
                    Text(if (badgeCount > 9) "9+" else "$badgeCount")
                }
            }
        ) {
            actionSurface()
        }
    } else {
        actionSurface()
    }
}

@Composable
private fun TabIconWithBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    selected: Boolean
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tab_icon_scale"
    )
    val pulseTransition = rememberInfiniteTransition(label = "badge_pulse")
    val badgeScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    modifier = Modifier.graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                    }
                ) {
                    Text(if (badgeCount > 9) "9+" else "$badgeCount")
                }
            },
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
        )
    }
}
