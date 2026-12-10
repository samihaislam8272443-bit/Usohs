package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    targetUserId: String,
    viewModel: SocialController,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenComments: (Post) -> Unit,
    onGroupClick: (String) -> Unit,
    onMessageUser: (PublicProfile) -> Unit,
    onSearchProfiles: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val isMe = targetUserId == viewModel.currentUserId
    val profile by viewModel.observeProfile(targetUserId).collectAsStateWithLifecycle(initialValue = null)
    val userPosts by viewModel.observeUserPosts(targetUserId).collectAsStateWithLifecycle(initialValue = emptyList())
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    val savedState by viewModel.savedPosts.collectAsStateWithLifecycle()

    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val savedIds = (savedState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    val existingFriendship = friendships.firstOrNull { targetUserId in it.participants && it.requesterId != it.recipientId }
    var showEditDialog by remember { mutableStateOf(false) }
    var showProfileMenuSheet by remember { mutableStateOf(false) }

    val resolvedUsername = profile?.effectiveUsername()?.ifBlank { targetUserId } ?: targetUserId
    val profileLink = "https://ufera.app/u/$resolvedUsername"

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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                    ) {
                        SmartImage(
                            imageRef = profile?.coverRef?.ifBlank { "drawable:img_default_cover" } ?: "drawable:img_default_cover",
                            contentDescription = "Cover photo banner",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .testTag("profile_cover_banner"),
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
                            name = profile?.displayName ?: "UFERA Member",
                            avatarRef = profile?.avatarRef,
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .size(112.dp)
                                .clip(CircleShape)
                                .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .align(Alignment.BottomStart)
                                .testTag("profile_avatar")
                        )
                    }

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = profile?.displayName ?: "UFERA Member",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("profile_display_name")
                        )
                        Text(
                            text = "@$resolvedUsername",
                            style = MaterialTheme.typography.labelLarge,
                            color = SocialBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("profile_username")
                        )
                        if (!profile?.bio.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = profile?.bio ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("profile_bio")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${profile?.friendsCount ?: 0} friends • ${userPosts.size} posts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isMe) {
                                Button(
                                    onClick = { showEditDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Edit Profile", fontWeight = FontWeight.Bold)
                                }
                            } else if (profile != null) {
                                when {
                                    existingFriendship == null -> {
                                        Button(
                                            onClick = { viewModel.sendFriendRequest(profile!!) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add Friend")
                                        }
                                    }
                                    existingFriendship.parsedStatus() == FriendshipStatus.PENDING -> {
                                        OutlinedButton(
                                            onClick = { viewModel.removeFriendship(existingFriendship) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(if (existingFriendship.recipientId == viewModel.currentUserId) "Decline" else "Requested")
                                        }
                                    }
                                    else -> {
                                        OutlinedButton(
                                            onClick = { viewModel.removeFriendship(existingFriendship) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text("Friends ✓")
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onMessageUser(profile!!) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Message")
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            OutlinedButton(
                                onClick = { showProfileMenuSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "More profile options"
                                )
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

    if (showProfileMenuSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showProfileMenuSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    UserAvatar(
                        name = profile?.displayName ?: "UFERA",
                        avatarRef = profile?.avatarRef,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "Profile Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = profileLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider()
                Spacer(modifier = Modifier.height(6.dp))

                ProfileSheetActionRow(
                    icon = Icons.Default.ContentCopy,
                    title = "Copy Profile Link",
                    subtitle = profileLink,
                    tag = "copy_profile_link_option",
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("UFERA Profile Link", profileLink))
                        showProfileMenuSheet = false
                        onShowMessage("Profile link copied to clipboard")
                        Toast.makeText(context, "Profile link copied", Toast.LENGTH_SHORT).show()
                    }
                )

                if (isMe) {
                    ProfileSheetActionRow(
                        icon = Icons.Default.Edit,
                        title = "Edit Profile",
                        subtitle = "Update name, @username, bio, photo, and cover",
                        tag = "sheet_edit_profile_option",
                        onClick = {
                            showProfileMenuSheet = false
                            showEditDialog = true
                        }
                    )
                } else if (profile != null) {
                    ProfileSheetActionRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "Message ${profile?.displayName}",
                        subtitle = "Start a direct conversation",
                        tag = "sheet_message_user_option",
                        onClick = {
                            showProfileMenuSheet = false
                            onMessageUser(profile!!)
                        }
                    )
                }

                ProfileSheetActionRow(
                    icon = Icons.Default.PersonSearch,
                    title = "Search Profiles",
                    subtitle = "Find friends by name or @username",
                    tag = "sheet_search_profiles_option",
                    onClick = {
                        showProfileMenuSheet = false
                        onSearchProfiles()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile!!,
            onDismiss = { showEditDialog = false },
            onSave = { name, uname, bio, work, city, rel, av, cov ->
                viewModel.updateProfile(name, bio, work, city, rel, av, cov, uname)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun ProfileSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag(tag)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = SocialBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    onSave: (String, String, String, String, String, String, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.effectiveUsername()) }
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
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                    singleLine = true
                )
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
                onClick = { onSave(name, username, bio, work, city, relationship, newAvatar, newCover) },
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
    onOpenProfileSearch: () -> Unit = {},
    onOpenFriends: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenReels: () -> Unit,
    onOpenChats: () -> Unit,
    unreadMessagesCount: Int = 0,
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
                            text = myProfile?.displayName ?: "UFERA Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (myProfile != null) "@${myProfile.effectiveUsername()} • View profile" else "View your profile & timeline",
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
                    MenuTile(Icons.Default.PersonSearch, "Search Profiles", Color(0xFF1877F2), Modifier.weight(1f), onOpenProfileSearch)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTile(Icons.Default.Group, "Groups", Color(0xFF1877F2), Modifier.weight(1f), onOpenGroups)
                    MenuTile(Icons.Default.Storefront, "Marketplace", OnlineGreen, Modifier.weight(1f), onOpenMarketplace)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTile(Icons.Default.Movie, "Reels", Color(0xFFF3425F), Modifier.weight(1f), onOpenReels)
                    val messengerLabel = if (unreadMessagesCount > 0) {
                        "Messenger ($unreadMessagesCount)"
                    } else {
                        "Messenger"
                    }
                    MenuTile(Icons.AutoMirrored.Filled.Chat, messengerLabel, Color(0xFF00B2FF), Modifier.weight(1f), onOpenChats)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTile(Icons.Default.Bookmark, "Saved ($savedCount)", Color(0xFF8E2DE2), Modifier.weight(1f), onOpenProfile)
                    Spacer(modifier = Modifier.weight(1f))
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
                title = { Text("Log out of UFERA?", fontWeight = FontWeight.Bold) },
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
