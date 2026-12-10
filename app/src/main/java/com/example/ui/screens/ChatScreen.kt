package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.UiState
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SocialBlue
import com.example.ui.theme.SocialBlueDark
import com.example.ui.viewmodel.SocialController
import com.example.util.ImageUtils
import com.example.util.SmartImage
import com.example.util.UserAvatar
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val quickReactions = listOf("👍", "❤️", "😂", "😮", "🔥")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String,
    viewModel: SocialController,
    onBack: () -> Unit,
    onProfileClick: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val convosState by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.observeMessages(conversationId).collectAsStateWithLifecycle(initialValue = emptyList())
    val convo = (convosState as? UiState.Success)?.data?.firstOrNull { it.id == conversationId }
    val myUid = viewModel.currentUserId

    var input by remember { mutableStateOf("") }
    var pendingMediaRef by remember { mutableStateOf<String?>(null) }
    var pendingMediaName by remember { mutableStateOf<String?>(null) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var previewMediaRef by remember { mutableStateOf<String?>(null) }
    var activeCallType by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = ImageUtils.encodeUriToDataUri(context, uri)
                if (!encoded.isNullOrBlank()) {
                    pendingMediaRef = encoded
                    pendingMediaName = "photo_${System.currentTimeMillis() % 10000}.jpg"
                }
            }
        }
    }

    val otherId = convo?.otherUserId(myUid).orEmpty()
    val otherName = convo?.otherUserName(myUid).orEmpty().ifBlank { "Conversation" }
    val otherAvatar = convo?.otherUserAvatar(myUid).orEmpty()
    val isOtherTyping = convo?.isOtherTyping(myUid) == true

    LaunchedEffect(convo?.id, messages.size, convo?.unreadCountFor(myUid)) {
        if (convo != null) {
            viewModel.markConversationRead(convo, messages)
        }
    }

    LaunchedEffect(messages.size, isOtherTyping) {
        val totalItems = messages.size + if (isOtherTyping) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    DisposableEffect(conversationId) {
        onDispose {
            viewModel.setTyping(conversationId, false)
        }
    }

    val lastSentMessageId = remember(messages, myUid) {
        messages.lastOrNull { it.senderId == myUid }?.id
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = otherId.isNotBlank()) { onProfileClick(otherId) }
                        .padding(vertical = 2.dp, horizontal = 4.dp)
                ) {
                    Box {
                        UserAvatar(
                            name = otherName,
                            avatarRef = otherAvatar,
                            modifier = Modifier
                                .size(40.dp)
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
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = otherName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOtherTyping) "Typing..." else "Active now",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = if (isOtherTyping) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = FontWeight.Medium,
                            color = if (isOtherTyping) SocialBlue else OnlineGreen
                        )
                    }
                }

                IconButton(
                    onClick = { activeCallType = "Voice Call" },
                    modifier = Modifier.testTag("chat_voice_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Voice call",
                        tint = SocialBlue
                    )
                }
                IconButton(
                    onClick = { activeCallType = "Video Call" },
                    modifier = Modifier.testTag("chat_video_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Video call",
                        tint = SocialBlue
                    )
                }
                IconButton(
                    onClick = { showInfoSheet = true },
                    modifier = Modifier.testTag("chat_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Chat info",
                        tint = SocialBlue
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                item(key = "chat_empty_header") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp)
                    ) {
                        UserAvatar(
                            name = otherName,
                            avatarRef = otherAvatar,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = otherName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "You're connected on UFERA Messenger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Hey!", "How's it going?", "👋").forEach { starter ->
                                Surface(
                                    color = SocialBlue.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.clickable {
                                        if (convo != null) {
                                            viewModel.sendMessage(
                                                conversation = convo,
                                                text = starter,
                                                messageType = if (starter == "👋") ChatMessageType.REACTION else ChatMessageType.TEXT
                                            )
                                        }
                                    }
                                ) {
                                    Text(
                                        text = starter,
                                        color = SocialBlue,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                    val isMine = msg.senderId == myUid
                    val prevSame = index > 0 && messages[index - 1].senderId == msg.senderId
                    val nextSame = index < messages.lastIndex && messages[index + 1].senderId == msg.senderId
                    val isLatestMine = msg.id == lastSentMessageId

                    ChatMessageBubbleRow(
                        message = msg,
                        isMine = isMine,
                        otherName = otherName,
                        otherAvatar = otherAvatar,
                        showAvatar = !isMine && !nextSame,
                        groupedWithPrevious = prevSame,
                        groupedWithNext = nextSame,
                        showDetailedStatus = isMine && isLatestMine,
                        onMediaClick = { ref -> previewMediaRef = ref },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            if (isOtherTyping) {
                item(key = "typing_indicator") {
                    TypingIndicatorRow(
                        otherName = otherName,
                        otherAvatar = otherAvatar
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = pendingMediaRef != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            SmartImage(
                                imageRef = pendingMediaRef,
                                contentDescription = "Attachment preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo ready to send",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = pendingMediaName ?: "image_attachment.jpg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                pendingMediaRef = null
                                pendingMediaName = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove attachment"
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = { showAttachmentSheet = true },
                    modifier = Modifier.testTag("chat_attach_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = "Add attachment",
                        tint = SocialBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Pick photo",
                        tint = SocialBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        if (input.isEmpty()) {
                            Text(
                                text = "Message...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { updated ->
                                input = updated
                                viewModel.setTyping(conversationId, updated.isNotBlank())
                            },
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(SocialBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                val canSendTextOrMedia = input.isNotBlank() || pendingMediaRef != null
                AnimatedContent(
                    targetState = canSendTextOrMedia,
                    transitionSpec = {
                        (scaleIn(tween(150)) + fadeIn(tween(150))) togetherWith
                            (scaleOut(tween(120)) + fadeOut(tween(120)))
                    },
                    label = "send_or_react"
                ) { isSendMode ->
                    if (isSendMode) {
                        Surface(
                            color = SocialBlue,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("send_chat_button")
                        ) {
                            IconButton(
                                onClick = {
                                    if (convo != null) {
                                        val isMedia = pendingMediaRef != null
                                        viewModel.sendMessage(
                                            conversation = convo,
                                            text = input.trim(),
                                            mediaRef = pendingMediaRef,
                                            attachmentName = pendingMediaName,
                                            messageType = if (isMedia) ChatMessageType.IMAGE else ChatMessageType.TEXT
                                        )
                                        input = ""
                                        pendingMediaRef = null
                                        pendingMediaName = null
                                        viewModel.setTyping(conversationId, false)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                if (convo != null) {
                                    viewModel.sendMessage(
                                        conversation = convo,
                                        text = "👍",
                                        messageType = ChatMessageType.REACTION
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("send_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbUp,
                                contentDescription = "Send quick thumbs up",
                                tint = SocialBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAttachmentSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Share in Chat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickReactions.forEach { emoji ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    showAttachmentSheet = false
                                    if (convo != null) {
                                        viewModel.sendMessage(
                                            conversation = convo,
                                            text = emoji,
                                            messageType = ChatMessageType.REACTION
                                        )
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachmentSheet = false
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                ) {
                    Surface(
                        color = SocialBlue.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = SocialBlue)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Photo Library",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick an image from your device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachmentSheet = false
                            pendingMediaRef = "drawable:img_feed_showcase"
                            pendingMediaName = "weekend_snapshot.jpg"
                        }
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                ) {
                    Surface(
                        color = OnlineGreen.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = OnlineGreen)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Attach Sample Snapshot",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Preview a photo attachment right away",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showInfoSheet) {
        val sharedMedia = remember(messages) {
            messages.mapNotNull { it.mediaRef }.filter { it.isNotBlank() }
        }
        val infoSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = infoSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                UserAvatar(
                    name = otherName,
                    avatarRef = otherAvatar,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = otherName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isOtherTyping) "Typing..." else "Active on UFERA",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnlineGreen,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (otherId.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            showInfoSheet = false
                            onProfileClick(otherId)
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Profile", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Shared Media (${sharedMedia.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (sharedMedia.isEmpty()) {
                    Text(
                        text = "No photos shared in this conversation yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sharedMedia) { ref ->
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showInfoSheet = false
                                        previewMediaRef = ref
                                    }
                            ) {
                                SmartImage(
                                    imageRef = ref,
                                    contentDescription = "Shared photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    previewMediaRef?.let { ref ->
        Dialog(
            onDismissRequest = { previewMediaRef = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { previewMediaRef = null }
            ) {
                SmartImage(
                    imageRef = ref,
                    contentDescription = "Full media preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .align(Alignment.Center)
                )
                IconButton(
                    onClick = { previewMediaRef = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
            }
        }
    }

    activeCallType?.let { callKind ->
        ActiveCallDialog(
            callType = callKind,
            recipientName = otherName,
            recipientAvatar = otherAvatar,
            onEndCall = { activeCallType = null }
        )
    }
}

@Composable
private fun ChatMessageBubbleRow(
    message: ChatMessage,
    isMine: Boolean,
    otherName: String,
    otherAvatar: String,
    showAvatar: Boolean,
    groupedWithPrevious: Boolean,
    groupedWithNext: Boolean,
    showDetailedStatus: Boolean,
    onMediaClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val msgType = message.parsedMessageType()
    val deliveryStatus = message.parsedStatus()
    val isReactionOnly = msgType == ChatMessageType.REACTION &&
        message.mediaRef.isNullOrBlank() &&
        message.text.trim().length <= 4

    val bubbleShape = RoundedCornerShape(
        topStart = if (!isMine && groupedWithPrevious) 6.dp else 18.dp,
        topEnd = if (isMine && groupedWithPrevious) 6.dp else 18.dp,
        bottomStart = if (!isMine && groupedWithNext) 6.dp else 18.dp,
        bottomEnd = if (isMine && groupedWithNext) 6.dp else 18.dp
    )

    Column(
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = if (groupedWithPrevious) 1.dp else 4.dp,
                bottom = if (groupedWithNext) 1.dp else 2.dp
            )
    ) {
        Row(
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!isMine) {
                if (showAvatar) {
                    UserAvatar(
                        name = otherName,
                        avatarRef = otherAvatar,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Spacer(modifier = Modifier.width(28.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            if (isReactionOnly) {
                Column(
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Text(
                        text = message.text.trim(),
                        fontSize = 36.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatClockTime(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isMine) {
                            DeliveryStatusIcon(
                                status = deliveryStatus,
                                tint = if (deliveryStatus == MessageDeliveryStatus.READ) {
                                    SocialBlue
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            } else {
                val bubbleModifier = Modifier
                    .widthIn(max = 285.dp)
                    .clip(bubbleShape)
                    .let { base ->
                        if (isMine) {
                            base.background(
                                Brush.linearGradient(listOf(SocialBlue, SocialBlueDark))
                            )
                        } else {
                            base.background(MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }

                Box(modifier = bubbleModifier) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = if (!message.mediaRef.isNullOrBlank()) 8.dp else 14.dp,
                            vertical = if (!message.mediaRef.isNullOrBlank()) 8.dp else 9.dp
                        )
                    ) {
                        if (!message.mediaRef.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 210.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onMediaClick(message.mediaRef) }
                            ) {
                                SmartImage(
                                    imageRef = message.mediaRef,
                                    contentDescription = message.attachmentName ?: "Photo attachment",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            if (!message.attachmentName.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = message.attachmentName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            if (message.text.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(
                                    horizontal = if (!message.mediaRef.isNullOrBlank()) 4.dp else 0.dp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.padding(
                                horizontal = if (!message.mediaRef.isNullOrBlank()) 4.dp else 0.dp
                            )
                        ) {
                            Text(
                                text = formatClockTime(message.createdAt),
                                color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (isMine) {
                                Spacer(modifier = Modifier.width(4.dp))
                                DeliveryStatusIcon(
                                    status = deliveryStatus,
                                    tint = if (deliveryStatus == MessageDeliveryStatus.READ) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.78f)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showDetailedStatus && deliveryStatus == MessageDeliveryStatus.READ) {
            Text(
                text = "Seen",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun DeliveryStatusIcon(
    status: MessageDeliveryStatus,
    tint: Color
) {
    val icon = when (status) {
        MessageDeliveryStatus.SENDING -> Icons.Default.Schedule
        MessageDeliveryStatus.SENT -> Icons.Default.Done
        MessageDeliveryStatus.DELIVERED,
        MessageDeliveryStatus.READ -> Icons.Default.DoneAll
    }
    Icon(
        imageVector = icon,
        contentDescription = status.label,
        tint = tint,
        modifier = Modifier.size(14.dp)
    )
}

@Composable
private fun TypingIndicatorRow(
    otherName: String,
    otherAvatar: String
) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dotOffsets = listOf(0, 180, 360).map { delayMs ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -5f,
            animationSpec = infiniteRepeatable(
                animation = tween(420, delayMillis = delayMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_$delayMs"
        )
    }

    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        UserAvatar(
            name = otherName,
            avatarRef = otherAvatar,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                dotOffsets.forEach { offsetState ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer { translationY = offsetState.value }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveCallDialog(
    callType: String,
    recipientName: String,
    recipientAvatar: String,
    onEndCall: () -> Unit
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(false) }
    var cameraOff by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val statusText = if (elapsedSeconds < 2) {
        "Connecting $callType..."
    } else {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        String.format(Locale.getDefault(), "%02d:%02d • Connected", mins, secs)
    }

    Dialog(
        onDismissRequest = onEndCall,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF101828),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 36.dp)
            ) {
                Text(
                    text = "UFERA $callType",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.72f),
                    fontWeight = FontWeight.SemiBold
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    UserAvatar(
                        name = recipientName,
                        avatarRef = recipientAvatar,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = recipientName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnlineGreen
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (muted) Color.White else Color.White.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        IconButton(onClick = { muted = !muted }) {
                            Icon(
                                imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = if (muted) "Unmute" else "Mute",
                                tint = if (muted) Color.Black else Color.White
                            )
                        }
                    }

                    if (callType == "Video Call") {
                        Surface(
                            color = if (cameraOff) Color.White else Color.White.copy(alpha = 0.16f),
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp)
                        ) {
                            IconButton(onClick = { cameraOff = !cameraOff }) {
                                Icon(
                                    imageVector = if (cameraOff) Icons.Default.VideocamOff else Icons.Default.Videocam,
                                    contentDescription = if (cameraOff) "Enable camera" else "Disable camera",
                                    tint = if (cameraOff) Color.Black else Color.White
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onEndCall,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(62.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "End call",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatClockTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(timestamp.toDate())
}
