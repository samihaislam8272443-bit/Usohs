package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.data.model.Conversation
import com.example.data.model.FriendshipStatus
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.PostCard
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.SocialController
import com.example.util.ImageUtils
import com.example.util.SmartImage
import com.example.util.UserAvatar
import com.example.util.formatRelativeTime
import kotlinx.coroutines.launch

@Composable
fun ConversationsScreen(
    viewModel: SocialController,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val convosState by viewModel.conversations.collectAsStateWithLifecycle()
    val peopleState by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val myUid = viewModel.currentUserId

    val conversations = (convosState as? UiState.Success)?.data.orEmpty()
    val people = (peopleState as? UiState.Success)?.data.orEmpty().filter { it.userId != myUid }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Chats",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (people.isNotEmpty()) {
                item(key = "active_people") {
                    val onlinePulse = rememberInfiniteTransition(label = "online_dot_pulse")
                    val dotScale by onlinePulse.animateFloat(
                        initialValue = 0.85f,
                        targetValue = 1.2f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "online_scale"
                    )
                    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(people, key = { it.userId }) { p ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(64.dp)
                                        .animateItem()
                                        .clickable {
                                            viewModel.openConversationWith(p) { convoId ->
                                                onOpenChat(convoId)
                                            }
                                        }
                                ) {
                                    Box {
                                        UserAvatar(
                                            name = p.displayName,
                                            avatarRef = p.avatarRef,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .graphicsLayer {
                                                    scaleX = dotScale
                                                    scaleY = dotScale
                                                }
                                                .clip(CircleShape)
                                                .background(OnlineGreen)
                                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                .align(Alignment.BottomEnd)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = p.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (convosState is UiState.Loading) {
                item {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
                        CircularProgressIndicator(color = SocialBlue)
                    }
                }
            } else if (conversations.isEmpty()) {
                item {
                    EmptySocialState(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "No messages yet",
                        subtitle = "Tap anyone above or tap Message on a friend's profile or Marketplace listing to start a chat."
                    )
                }
            } else {
                items(conversations, key = { it.id }) { convo ->
                    val otherIsB = convo.userAId == myUid
                    val otherName = if (otherIsB) convo.userBName else convo.userAName
                    val otherAvatar = if (otherIsB) convo.userBAvatarRef else convo.userAAvatarRef

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clickable { onOpenChat(convo.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            UserAvatar(
                                name = otherName,
                                avatarRef = otherAvatar,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = otherName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatRelativeTime(convo.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = convo.lastMessageText.ifBlank { "Say hello!" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
fun ChatScreen(
    conversationId: String,
    viewModel: SocialController,
    onBack: () -> Unit,
    onProfileClick: (String) -> Unit
) {
    val convosState by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.observeMessages(conversationId).collectAsStateWithLifecycle(initialValue = emptyList())
    val convo = (convosState as? UiState.Success)?.data?.firstOrNull { it.id == conversationId }
    val myUid = viewModel.currentUserId
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val otherIsB = convo?.userAId == myUid
    val otherId = if (otherIsB) convo?.userBId else convo?.userAId
    val otherName = if (otherIsB) convo?.userBName else convo?.userAName
    val otherAvatar = if (otherIsB) convo?.userBAvatarRef else convo?.userAAvatarRef

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                UserAvatar(
                    name = otherName ?: "Chat",
                    avatarRef = otherAvatar,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { if (!otherId.isNullOrBlank()) onProfileClick(otherId) }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.clickable { if (!otherId.isNullOrBlank()) onProfileClick(otherId) }) {
                    Text(
                        text = otherName ?: "Conversation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Active on CircleBook",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnlineGreen
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == myUid
                Row(
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Surface(
                        color = if (isMine) SocialBlue else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        ),
                        modifier = Modifier.padding(
                            start = if (isMine) 56.dp else 0.dp,
                            end = if (isMine) 0.dp else 56.dp
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text(
                                text = msg.text,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = formatRelativeTime(msg.createdAt),
                                color = if (isMine) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (convo != null && input.isNotBlank()) {
                            viewModel.sendMessage(convo, input)
                            input = ""
                        }
                    },
                    modifier = Modifier.testTag("send_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = SocialBlue
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    targetUserId: String,
    viewModel: SocialController,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenComments: (Post) -> Unit,
    onGroupClick: (String) -> Unit,
    onMessageUser: (PublicProfile) -> Unit
) {
    val isMe = targetUserId == viewModel.currentUserId
    val profile by viewModel.observeProfile(targetUserId).collectAsStateWithLifecycle(initialValue = null)
    val userPosts by viewModel.observeUserPosts(targetUserId).collectAsStateWithLifecycle(initialValue = emptyList())
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    val savedState by viewModel.savedPosts.collectAsStateWithLifecycle()

    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val savedIds = (savedState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    val existingFriendship = friendships.firstOrNull { targetUserId in it.participants && it.requesterId != it.recipientId }
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(key = "profile_header") {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                        SmartImage(
                            imageRef = profile?.coverRef?.ifBlank { "drawable:img_default_cover" } ?: "drawable:img_default_cover",
                            contentDescription = "Cover banner",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp),
                            contentScale = ContentScale.Crop
                        )
                        if (showBack) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                    .align(Alignment.TopStart)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                        }
                        UserAvatar(
                            name = profile?.displayName ?: "User",
                            avatarRef = profile?.avatarRef,
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .size(104.dp)
                                .clip(CircleShape)
                                .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .align(Alignment.BottomStart)
                        )
                    }

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = profile?.displayName ?: "CircleBook Member",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (!profile?.bio.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = profile?.bio ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${profile?.friendsCount ?: 0} friends • ${userPosts.size} posts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (isMe) {
                            Button(
                                onClick = { showEditDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Edit Profile")
                            }
                        } else if (profile != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when {
                                    existingFriendship == null -> {
                                        Button(
                                            onClick = { viewModel.sendFriendRequest(profile!!) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add Friend")
                                        }
                                    }
                                    existingFriendship.parsedStatus() == FriendshipStatus.PENDING -> {
                                        OutlinedButton(
                                            onClick = { viewModel.removeFriendship(existingFriendship) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (existingFriendship.recipientId == viewModel.currentUserId) "Decline" else "Requested")
                                        }
                                    }
                                    else -> {
                                        OutlinedButton(
                                            onClick = { viewModel.removeFriendship(existingFriendship) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Friends ✓")
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onMessageUser(profile!!) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Message")
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!profile?.workplace.isNullOrBlank()) {
                                AboutRow(Icons.Default.Work, "Works at ${profile?.workplace}")
                            }
                            if (!profile?.city.isNullOrBlank()) {
                                AboutRow(Icons.Default.Home, "Lives in ${profile?.city}")
                            }
                            if (!profile?.relationship.isNullOrBlank()) {
                                AboutRow(Icons.Default.Favorite, profile?.relationship ?: "")
                            }
                        }
                    }
                }
            }
        }

        if (userPosts.isEmpty()) {
            item {
                EmptySocialState(
                    icon = Icons.Default.CameraAlt,
                    title = "No posts on timeline yet",
                    subtitle = if (isMe) "Posts you share will appear on your timeline." else "No public posts shared yet."
                )
            }
        } else {
            items(userPosts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    currentUserId = viewModel.currentUserId,
                    isSaved = post.id in savedIds,
                    viewModel = viewModel,
                    onAuthorClick = {},
                    onGroupClick = onGroupClick,
                    onOpenComments = onOpenComments,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile!!,
            onDismiss = { showEditDialog = false },
            onSave = { name, bio, work, city, rel, av, cov ->
                viewModel.updateProfile(name, bio, work, city, rel, av, cov)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun AboutRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EditProfileDialog(
    profile: PublicProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(profile.displayName) }
    var bio by remember { mutableStateOf(profile.bio) }
    var work by remember { mutableStateOf(profile.workplace) }
    var city by remember { mutableStateOf(profile.city) }
    var relationship by remember { mutableStateOf(profile.relationship) }
    var newAvatar by remember { mutableStateOf<String?>(null) }
    var newCover by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { newAvatar = ImageUtils.encodeUriToDataUri(context, uri) }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { newCover = ImageUtils.encodeUriToDataUri(context, uri) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, minLines = 2)
                OutlinedTextField(value = work, onValueChange = { work = it }, label = { Text("Workplace") }, singleLine = true)
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Current City") }, singleLine = true)
                OutlinedTextField(value = relationship, onValueChange = { relationship = it }, label = { Text("Relationship Status") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (newAvatar == null) "Avatar" else "Avatar ✓")
                    }
                    OutlinedButton(
                        onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (newCover == null) "Cover" else "Cover ✓")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, bio, work, city, relationship, newAvatar, newCover) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SocialBlue)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MenuHubScreen(
    viewModel: SocialController,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenReels: () -> Unit,
    onOpenChats: () -> Unit,
    onExitDemo: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val savedState by viewModel.savedPosts.collectAsStateWithLifecycle()
    val myProfile = (myProfileState as? UiState.Success)?.data
    val savedCount = (savedState as? UiState.Success)?.data?.size ?: 0
    var showTiles by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showTiles = true
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
            .animateContentSize()
    ) {
        Text(
            text = "Menu",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        AnimatedVisibility(
            visible = showTiles,
            enter = fadeIn(tween(260)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            )
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenProfile() }
                    .testTag("menu_profile_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    UserAvatar(
                        name = myProfile?.displayName ?: "You",
                        avatarRef = myProfile?.avatarRef,
                        modifier = Modifier.size(50.dp).clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = myProfile?.displayName ?: "CircleBook Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "View your profile & timeline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showTiles,
            enter = fadeIn(tween(340)) + slideInVertically(tween(320)) { it / 6 }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTile(Icons.Default.People, "Friends", SocialBlue, Modifier.weight(1f), onOpenFriends)
                    MenuTile(Icons.Default.Group, "Groups", Color(0xFF1877F2), Modifier.weight(1f), onOpenGroups)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTile(Icons.Default.Storefront, "Marketplace", OnlineGreen, Modifier.weight(1f), onOpenMarketplace)
                    MenuTile(Icons.Default.Movie, "Reels", Color(0xFFF3425F), Modifier.weight(1f), onOpenReels)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTile(Icons.AutoMirrored.Filled.Chat, "Messenger", Color(0xFF00B2FF), Modifier.weight(1f), onOpenChats)
                    MenuTile(Icons.Default.Bookmark, "Saved ($savedCount)", Color(0xFF8E2DE2), Modifier.weight(1f), onOpenProfile)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = SocialBlue)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Dark Mode", style = MaterialTheme.typography.titleMedium)
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = onToggleDarkTheme,
                    modifier = Modifier.testTag("dark_mode_switch")
                )
            }
        }

        val firebaseUser = remember(viewModel.currentUserId, viewModel.isDemoMode) {
            if (viewModel.isDemoMode) null else Firebase.auth.currentUser
        }
        var showLogoutConfirm by remember { mutableStateOf(false) }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = if (viewModel.isDemoMode) SocialBlue else OnlineGreen
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (viewModel.isDemoMode) "Demo Preview Session" else "Signed in with Google",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (viewModel.isDemoMode) {
                                "Local interactive preview • No password used"
                            } else {
                                firebaseUser?.email?.takeIf { it.isNotBlank() } ?: "Cloud Sync Active"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!viewModel.isDemoMode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { signOut(credentialManager, scope) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = SocialBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Switch Google Account", color = SocialBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                if (viewModel.isDemoMode) onExitDemo() else showLogoutConfirm = true
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sign_out_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = if (viewModel.isDemoMode) SocialBlue else MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (viewModel.isDemoMode) "Exit Demo & Sign In" else "Log Out",
                color = if (viewModel.isDemoMode) SocialBlue else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }

        if (showLogoutConfirm) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirm = false },
                title = { Text("Log out of CircleBook?", fontWeight = FontWeight.Bold) },
                text = { Text("You can sign back in with one tap using your Google account.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showLogoutConfirm = false
                            signOut(credentialManager, scope)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Log Out")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun MenuTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
