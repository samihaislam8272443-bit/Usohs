package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessageType
import com.example.data.model.Conversation
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.SocialController
import com.example.util.UserAvatar
import com.example.util.formatRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    viewModel: SocialController,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val convosState by viewModel.conversations.collectAsStateWithLifecycle()
    val peopleState by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val myUid = viewModel.currentUserId

    var searchQuery by remember { mutableStateOf("") }
    var showNewMessageSheet by remember { mutableStateOf(false) }

    val conversations = (convosState as? UiState.Success)?.data.orEmpty()
    val people = (peopleState as? UiState.Success)?.data.orEmpty().filter { it.userId != myUid }
    val profileById = remember(people) { people.associateBy { it.userId } }

    val totalUnread = remember(conversations, myUid) {
        conversations.sumOf { it.unreadCountFor(myUid) }
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredPeople = remember(people, normalizedQuery) {
        if (normalizedQuery.isBlank()) people
        else people.filter {
            it.displayName.lowercase().contains(normalizedQuery) ||
                it.effectiveUsername().lowercase().contains(normalizedQuery)
        }
    }
    val filteredConversations = remember(conversations, normalizedQuery, myUid, profileById) {
        if (normalizedQuery.isBlank()) {
            conversations
        } else {
            conversations.filter { convo ->
                val otherId = convo.otherUserId(myUid)
                val otherName = convo.otherUserName(myUid).lowercase()
                val username = profileById[otherId]?.effectiveUsername()?.lowercase().orEmpty()
                val preview = convo.lastMessageText.lowercase()
                otherName.contains(normalizedQuery) ||
                    username.contains(normalizedQuery) ||
                    preview.contains(normalizedQuery)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Messages",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (totalUnread > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = SocialBlue.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "$totalUnread unread",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SocialBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(40.dp)
                            .testTag("new_message_button")
                    ) {
                        IconButton(onClick = { showNewMessageSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "New message",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                MessengerSearchPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search conversations or people",
                    inputTestTag = "messenger_search_input",
                    clearTestTag = "messenger_search_clear",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            if (filteredPeople.isNotEmpty()) {
                item(key = "active_users_strip") {
                    ActiveUsersStrip(
                        people = filteredPeople,
                        onUserClick = { person ->
                            viewModel.openConversationWith(person) { convoId ->
                                onOpenChat(convoId)
                            }
                        }
                    )
                }
            }

            when (convosState) {
                is UiState.Loading -> {
                    item(key = "loading_state") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = SocialBlue)
                                Text(
                                    text = "Loading conversations...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "error_state") {
                        EmptySocialState(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = "Couldn't load messages",
                            subtitle = (convosState as UiState.Error).message
                        )
                    }
                }
                is UiState.Success -> {
                    if (conversations.isEmpty()) {
                        item(key = "empty_conversations") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 20.dp)
                            ) {
                                EmptySocialState(
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    title = "No messages yet",
                                    subtitle = "Tap an active friend above or start a new chat to message anyone on UFERA."
                                )
                                Button(
                                    onClick = { showNewMessageSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start a Conversation", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (filteredConversations.isEmpty()) {
                        item(key = "empty_search") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 24.dp)
                            ) {
                                EmptySocialState(
                                    icon = Icons.Default.Search,
                                    title = "No matching chats",
                                    subtitle = "No conversations matched \"$searchQuery\"."
                                )
                                TextButton(onClick = { searchQuery = "" }) {
                                    Text("Clear search", color = SocialBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        item(key = "chats_section_header") {
                            Text(
                                text = if (normalizedQuery.isBlank()) "Recent Chats" else "Search Results",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                        items(filteredConversations, key = { it.id }) { convo ->
                            ConversationRow(
                                conversation = convo,
                                currentUserId = myUid,
                                onClick = { onOpenChat(convo.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewMessageSheet) {
        NewMessageSheet(
            people = people,
            onDismiss = { showNewMessageSheet = false },
            onSelectPerson = { person ->
                showNewMessageSheet = false
                viewModel.openConversationWith(person) { convoId ->
                    onOpenChat(convoId)
                }
            }
        )
    }
}

@Composable
private fun MessengerSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    inputTestTag: String,
    clearTestTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.height(44.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(SocialBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(inputTestTag)
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(120))
            ) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag(clearTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveUsersStrip(
    people: List<PublicProfile>,
    onUserClick: (PublicProfile) -> Unit
) {
    val onlinePulse = rememberInfiniteTransition(label = "online_dot_pulse")
    val dotScale by onlinePulse.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "online_scale"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(people, key = { it.userId }) { person ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onUserClick(person) }
                            .padding(vertical = 4.dp)
                            .testTag("active_user_${person.userId}")
                    ) {
                        Box {
                            UserAvatar(
                                name = person.displayName,
                                avatarRef = person.avatarRef,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(OnlineGreen)
                                    .border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = person.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    currentUserId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val otherName = conversation.otherUserName(currentUserId)
    val otherAvatar = conversation.otherUserAvatar(currentUserId)
    val unreadCount = conversation.unreadCountFor(currentUserId)
    val isUnread = unreadCount > 0
    val isTyping = conversation.isOtherTyping(currentUserId)
    val isLastMine = conversation.lastSenderId == currentUserId

    val previewText = when {
        isTyping -> "Typing..."
        conversation.parsedLastMessageType() == ChatMessageType.IMAGE -> {
            val caption = conversation.lastMessageText.trim()
            val prefix = if (isLastMine) "You: " else ""
            if (caption.isBlank() || caption == "Sent a photo") "${prefix}Sent a photo"
            else "${prefix}Photo: $caption"
        }
        conversation.lastMessageText.isBlank() -> "Say hello!"
        isLastMine -> "You: ${conversation.lastMessageText}"
        else -> conversation.lastMessageText
    }

    Surface(
        color = if (isUnread) {
            SocialBlue.copy(alpha = 0.05f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("conversation_row_${conversation.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box {
                UserAvatar(
                    name = otherName,
                    avatarRef = otherAvatar,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(OnlineGreen)
                        .border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .align(Alignment.BottomEnd)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = otherName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isUnread) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(conversation.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnread) SocialBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!isTyping && conversation.parsedLastMessageType() == ChatMessageType.IMAGE) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = if (isTyping) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = when {
                                isTyping -> FontWeight.SemiBold
                                isUnread -> FontWeight.Bold
                                else -> FontWeight.Normal
                            },
                            color = when {
                                isTyping -> OnlineGreen
                                isUnread -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isUnread) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            color = SocialBlue,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
private fun NewMessageSheet(
    people: List<PublicProfile>,
    onDismiss: () -> Unit,
    onSelectPerson: (PublicProfile) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickerQuery by remember { mutableStateOf("") }
    val filtered = remember(people, pickerQuery) {
        val q = pickerQuery.trim().lowercase()
        if (q.isBlank()) people
        else people.filter {
            it.displayName.lowercase().contains(q) ||
                it.effectiveUsername().lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "New Message",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            MessengerSearchPill(
                query = pickerQuery,
                onQueryChange = { pickerQuery = it },
                placeholder = "Type a name or @username",
                inputTestTag = "new_chat_search_input",
                clearTestTag = "new_chat_search_clear",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Text(
                    text = "No matching people found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    items(filtered, key = { it.userId }) { person ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPerson(person) }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Box {
                                UserAvatar(
                                    name = person.displayName,
                                    avatarRef = person.avatarRef,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(OnlineGreen)
                                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = person.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "@${person.effectiveUsername()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
