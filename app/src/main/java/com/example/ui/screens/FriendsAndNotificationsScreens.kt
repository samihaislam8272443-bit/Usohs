package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Friendship
import com.example.data.model.FriendshipStatus
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ReactionLove
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.SocialController
import com.example.util.UserAvatar
import com.example.util.formatRelativeTime

@Composable
fun FriendsScreen(
    viewModel: SocialController,
    onProfileClick: (String) -> Unit,
    onOpenProfileSearch: () -> Unit = {},
    onMessageClick: (PublicProfile) -> Unit
) {
    val profilesState by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }

    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val myUid = viewModel.currentUserId

    val incomingRequests = friendships.filter {
        it.parsedStatus() == FriendshipStatus.PENDING && it.recipientId == myUid
    }
    val acceptedFriendships = friendships.filter {
        it.parsedStatus() == FriendshipStatus.ACCEPTED
    }
    val connectedUids = friendships.flatMap { it.participants }.toSet() + myUid
    val normalizedQuery = search.trim().removePrefix("@")
    val suggestions = profiles.filter {
        it.userId !in connectedUids &&
            (normalizedQuery.isBlank() ||
                it.displayName.contains(normalizedQuery, ignoreCase = true) ||
                it.effectiveUsername().contains(normalizedQuery, ignoreCase = true))
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(key = "friends_header") {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Friends",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onOpenProfileSearch,
                            modifier = Modifier.testTag("friends_open_profile_search")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Find Profiles", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search people on UFERA...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_search_input")
                    )
                }
            }
        }

        if (incomingRequests.isNotEmpty()) {
            item(key = "req_header") {
                SectionLabel("Friend Requests (${incomingRequests.size})")
            }
            items(incomingRequests, key = { "req_${it.id}" }) { req ->
                FriendRequestCard(
                    friendship = req,
                    onProfileClick = { onProfileClick(req.requesterId) },
                    onAccept = { viewModel.acceptFriendRequest(req) },
                    onDecline = { viewModel.removeFriendship(req) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (acceptedFriendships.isNotEmpty()) {
            item(key = "friends_list_header") {
                SectionLabel("Your Friends (${acceptedFriendships.size})")
            }
            items(acceptedFriendships, key = { "fr_${it.id}" }) { fr ->
                val isRequester = fr.requesterId == myUid
                val friendId = if (isRequester) fr.recipientId else fr.requesterId
                val friendName = if (isRequester) fr.recipientName else fr.requesterName
                val friendAvatar = if (isRequester) fr.recipientAvatarRef else fr.requesterAvatarRef
                val friendProfile = profiles.firstOrNull { it.userId == friendId } ?: PublicProfile(
                    userId = friendId,
                    displayName = friendName,
                    avatarRef = friendAvatar
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProfileClick(friendId) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        UserAvatar(
                            name = friendName,
                            avatarRef = friendAvatar,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = friendName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Friends",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onMessageClick(friendProfile) },
                            colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Message")
                        }
                    }
                }
            }
        }

        item(key = "suggestions_header") {
            SectionLabel("People You May Know")
        }

        if (profilesState is UiState.Loading) {
            item(key = "friends_loading") {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
                    CircularProgressIndicator(color = SocialBlue)
                }
            }
        } else if (suggestions.isEmpty()) {
            item(key = "no_suggestions") {
                EmptySocialState(
                    icon = Icons.Default.People,
                    title = "No new people right now",
                    subtitle = "As more people join CircleBook with Google Sign-In, they will appear here so you can connect."
                )
            }
        } else {
            items(suggestions, key = { "sug_${it.userId}" }) { person ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProfileClick(person.userId) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        UserAvatar(
                            name = person.displayName,
                            avatarRef = person.avatarRef,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = person.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (person.bio.isNotBlank()) {
                                Text(
                                    text = person.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.sendFriendRequest(person) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Friend")
                                }
                                OutlinedButton(
                                    onClick = { onMessageClick(person) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Message")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendRequestCard(
    friendship: Friendship,
    onProfileClick: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onProfileClick() }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            UserAvatar(
                name = friendship.requesterName,
                avatarRef = friendship.requesterAvatarRef,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friendship.requesterName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sent ${formatRelativeTime(friendship.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirm")
                    }
                    OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete")
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    viewModel: SocialController,
    onNotificationClick: (NotificationItem) -> Unit
) {
    val state by viewModel.notifications.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(key = "notif_header") {
            val items = (state as? UiState.Success)?.data.orEmpty()
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (items.any { !it.seen }) {
                        TextButton(onClick = { viewModel.markAllNotificationsSeen(items) }) {
                            Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark all read")
                        }
                    }
                }
            }
        }

        when (val s = state) {
            is UiState.Loading -> {
                item(key = "notif_loading") {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
                        CircularProgressIndicator(color = SocialBlue)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "notif_error") {
                    EmptySocialState(
                        icon = Icons.Default.Notifications,
                        title = "Couldn't load notifications",
                        subtitle = s.message
                    )
                }
            }
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    item(key = "notif_empty") {
                        EmptySocialState(
                            icon = Icons.Default.Notifications,
                            title = "You're all caught up",
                            subtitle = "Reactions, comments, friend requests, and messages will notify you here in real time."
                        )
                    }
                } else {
                    items(s.data, key = { it.id }) { notif ->
                        val bg by animateColorAsState(
                            targetValue = if (notif.seen) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            },
                            animationSpec = tween(320),
                            label = "notif_bg"
                        )
                        val dotPulse = rememberInfiniteTransition(label = "notif_dot_pulse")
                        val dotScale by dotPulse.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.25f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "dot_scale"
                        )
                        val (badgeIcon, badgeColor) = when (notif.parsedType()) {
                            NotificationType.REACTION -> Icons.Default.Favorite to ReactionLove
                            NotificationType.COMMENT -> Icons.Default.ChatBubble to OnlineGreen
                            NotificationType.FRIEND_REQUEST, NotificationType.FRIEND_ACCEPT -> Icons.Default.PersonAdd to SocialBlue
                            NotificationType.MESSAGE -> Icons.AutoMirrored.Filled.Chat to SocialBlue
                            NotificationType.SHARE -> Icons.Default.Share to Color(0xFF8E2DE2)
                        }
                        Surface(
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.seen) viewModel.markNotificationSeen(notif.id)
                                        onNotificationClick(notif)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.size(54.dp)) {
                                    UserAvatar(
                                        name = notif.actorName,
                                        avatarRef = notif.actorAvatarRef,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = badgeColor,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .align(Alignment.BottomEnd)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = badgeIcon,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (notif.seen) FontWeight.Normal else FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formatRelativeTime(notif.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (notif.seen) MaterialTheme.colorScheme.onSurfaceVariant else SocialBlue
                                    )
                                }
                                if (!notif.seen) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .graphicsLayer {
                                                scaleX = dotScale
                                                scaleY = dotScale
                                            }
                                            .clip(CircleShape)
                                            .background(SocialBlue)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
    )
}
