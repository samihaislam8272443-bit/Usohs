package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FriendshipStatus
import com.example.data.model.Post
import com.example.data.model.PostMediaType
import com.example.data.model.ReactionType
import com.example.data.model.UiState
import com.example.ui.components.CreatePostBar
import com.example.ui.components.PostCard
import com.example.ui.components.StoriesCarousel
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.SocialController
import com.example.util.SmartImage
import com.example.util.UserAvatar
import com.example.util.formatRelativeTime

enum class FeedFilter(val label: String) {
    ALL("All"),
    FRIENDS("Friends"),
    PHOTOS("Photos"),
    REELS("Reels"),
    SAVED("Saved")
}

@Composable
fun FeedScreen(
    viewModel: SocialController,
    searchVisible: Boolean,
    onOpenComposer: (photo: Boolean, reel: Boolean, feeling: Boolean) -> Unit,
    onAddStory: () -> Unit,
    onViewStory: (com.example.data.model.Story) -> Unit,
    onOpenComments: (Post) -> Unit,
    onAuthorClick: (String) -> Unit,
    onGroupClick: (String) -> Unit
) {
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPosts.collectAsStateWithLifecycle()
    val storiesState by viewModel.stories.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    val savedState by viewModel.savedPosts.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf(FeedFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val myProfile = (myProfileState as? UiState.Success)?.data
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val savedIds = (savedState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    val friendUids = (friendshipsState as? UiState.Success)?.data
        ?.filter { it.parsedStatus() == FriendshipStatus.ACCEPTED }
        ?.flatMap { it.participants }
        ?.toSet().orEmpty() + viewModel.currentUserId

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(key = "feed_search") {
            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
            ) {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search posts, people, or topics...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("feed_search_input")
                    )
                }
            }
        }

        item(key = "composer_bar") {
            CreatePostBar(
                myProfile = myProfile,
                onOpenComposer = onOpenComposer,
                onProfileClick = { onAuthorClick(viewModel.currentUserId) }
            )
        }

        item(key = "stories_row") {
            StoriesCarousel(
                myProfile = myProfile,
                stories = stories,
                onAddStory = onAddStory,
                onViewStory = { story ->
                    viewModel.markStoryViewed(story.id)
                    onViewStory(story)
                }
            )
        }

        item(key = "filter_chips") {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    FeedFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }
        }

        when (val state = postsState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp)
                    ) {
                        CircularProgressIndicator(color = SocialBlue)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "error") {
                    EmptySocialState(
                        icon = Icons.Default.DynamicFeed,
                        title = "Couldn't load feed",
                        subtitle = state.message,
                        actionLabel = "Create a Post",
                        onAction = { onOpenComposer(false, false, false) }
                    )
                }
            }
            is UiState.Success -> {
                val filtered = state.data.filter { post ->
                    val matchesFilter = when (selectedFilter) {
                        FeedFilter.ALL -> true
                        FeedFilter.FRIENDS -> post.authorId in friendUids
                        FeedFilter.PHOTOS -> post.parsedMediaType() == PostMediaType.PHOTO
                        FeedFilter.REELS -> post.parsedMediaType() == PostMediaType.REEL
                        FeedFilter.SAVED -> post.id in savedIds
                    }
                    val matchesSearch = searchQuery.isBlank() ||
                        post.content.contains(searchQuery, ignoreCase = true) ||
                        post.authorName.contains(searchQuery, ignoreCase = true) ||
                        (post.groupName?.contains(searchQuery, ignoreCase = true) == true)
                    matchesFilter && matchesSearch
                }

                if (filtered.isEmpty()) {
                    item(key = "empty_feed") {
                        EmptySocialState(
                            icon = Icons.Default.DynamicFeed,
                            title = if (selectedFilter == FeedFilter.SAVED) "No saved posts yet" else "Your feed is ready",
                            subtitle = if (selectedFilter == FeedFilter.SAVED) {
                                "Tap the three dots on any post to bookmark it for later."
                            } else {
                                "Share your first update, photo, or reel with the CircleBook community."
                            },
                            actionLabel = "Create Post",
                            onAction = { onOpenComposer(false, false, false) }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = viewModel.currentUserId,
                            isSaved = post.id in savedIds,
                            viewModel = viewModel,
                            onAuthorClick = onAuthorClick,
                            onGroupClick = onGroupClick,
                            onOpenComments = onOpenComments,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReelsScreen(
    viewModel: SocialController,
    onCreateReel: () -> Unit,
    onOpenComments: (Post) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    val postsState by viewModel.feedPosts.collectAsStateWithLifecycle()
    val reels = (postsState as? UiState.Success)?.data
        ?.filter { it.parsedMediaType() == PostMediaType.REEL || !it.mediaRef.isNullOrBlank() }
        .orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0F14))
    ) {
        if (reels.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Watch & Reels",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Short visual moments and reels shared across CircleBook appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onCreateReel,
                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                    modifier = Modifier.testTag("create_reel_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create Reel")
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            val discTransition = rememberInfiniteTransition(label = "reel_disc")
            val discRotation by discTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "disc_rotation"
            )

            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                var isPlaying by remember(reel.id) { mutableStateOf(true) }
                var isMuted by remember(reel.id) { mutableStateOf(false) }
                var showHeartBurst by remember(reel.id) { mutableStateOf(false) }

                LaunchedEffect(showHeartBurst) {
                    if (showHeartBurst) {
                        kotlinx.coroutines.delay(650)
                        showHeartBurst = false
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    SmartImage(
                        imageRef = reel.mediaRef ?: "drawable:img_default_cover",
                        contentDescription = reel.content,
                        modifier = Modifier
                            .fillMaxSize()
                            .combinedClickable(
                                onClick = { isPlaying = !isPlaying },
                                onDoubleClick = {
                                    showHeartBurst = true
                                    viewModel.toggleReaction(reel, ReactionType.LOVE)
                                }
                            ),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )

                    // Top bar
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        Text(
                            text = "Reels",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { isMuted = !isMuted },
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute" else "Mute",
                                    tint = Color.White
                                )
                            }
                            Button(
                                onClick = onCreateReel,
                                colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New")
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isPlaying,
                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(68.dp)
                                .clickable { isPlaying = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play reel",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showHeartBurst,
                        enter = scaleIn(
                            initialScale = 0.4f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        ) + fadeIn(),
                        exit = scaleOut(targetScale = 1.4f) + fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF3B5C),
                            modifier = Modifier.size(92.dp)
                        )
                    }

                    // Bottom info + right action rail
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onAuthorClick(reel.authorId) }
                            ) {
                                UserAvatar(
                                    name = reel.authorName,
                                    avatarRef = reel.authorAvatarRef,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = reel.authorName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatRelativeTime(reel.createdAt),
                                        color = Color.White.copy(alpha = 0.75f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            if (reel.content.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = reel.content,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 3
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ReelRailAction(
                                icon = Icons.Default.Favorite,
                                label = "${reel.reactionsCount}",
                                tint = Color(0xFFFF3B5C),
                                onClick = {
                                    showHeartBurst = true
                                    viewModel.toggleReaction(reel, ReactionType.LOVE)
                                }
                            )
                            ReelRailAction(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                label = "${reel.commentsCount}",
                                tint = Color.White,
                                onClick = { onOpenComments(reel) }
                            )
                            ReelRailAction(
                                icon = Icons.Default.Share,
                                label = "${reel.sharesCount}",
                                tint = Color.White,
                                onClick = { viewModel.sharePost(reel) }
                            )
                            IconButton(
                                onClick = { isPlaying = !isPlaying },
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color.White.copy(alpha = 0.16f), CircleShape)
                                    .graphicsLayer {
                                        rotationZ = if (isPlaying) discRotation else 0f
                                    }
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Album else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelRailAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun EmptySocialState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SocialBlue,
                modifier = Modifier.size(46.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
