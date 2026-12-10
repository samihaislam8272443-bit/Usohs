package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FriendshipStatus
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.SocialController
import com.example.util.UserAvatar

@Composable
fun ProfileSearchScreen(
    viewModel: SocialController,
    onBack: () -> Unit,
    onProfileClick: (String) -> Unit
) {
    val profilesState by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val friendIds = (friendshipsState as? UiState.Success)?.data
        ?.filter { it.parsedStatus() == FriendshipStatus.ACCEPTED }
        ?.flatMap { it.participants }
        ?.toSet().orEmpty()

    val normalizedQuery = query.trim().removePrefix("@")
    val filteredProfiles = remember(allProfiles, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            allProfiles
        } else {
            allProfiles.filter { person ->
                person.displayName.contains(normalizedQuery, ignoreCase = true) ||
                    person.effectiveUsername().contains(normalizedQuery, ignoreCase = true)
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
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("profile_search_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name or @username...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search profiles",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = query.isNotEmpty(),
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut()
                        ) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("profile_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SocialBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                        .testTag("profile_search_input")
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (val state = profilesState) {
                is UiState.Loading -> {
                    item(key = "search_loading") {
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
                    item(key = "search_error") {
                        EmptySocialState(
                            icon = Icons.Default.PersonSearch,
                            title = "Couldn't load profiles",
                            subtitle = state.message
                        )
                    }
                }

                is UiState.Success -> {
                    if (allProfiles.isEmpty()) {
                        item(key = "search_empty_directory") {
                            EmptySocialState(
                                icon = Icons.Default.PersonSearch,
                                title = "No profiles to explore yet",
                                subtitle = "As more people join UFERA, you can search them here by name or @username."
                            )
                        }
                    } else if (filteredProfiles.isEmpty()) {
                        item(key = "search_no_results") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp)
                                    .testTag("profile_search_no_results")
                            ) {
                                EmptySocialState(
                                    icon = Icons.Default.PersonSearch,
                                    title = "No matching profiles",
                                    subtitle = "No UFERA accounts matched \"$query\" by name or @username."
                                )
                                OutlinedButton(
                                    onClick = { query = "" },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SocialBlue),
                                    modifier = Modifier.testTag("clear_search_results_button")
                                ) {
                                    Text("Clear Search", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        item(key = "search_section_header") {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (normalizedQuery.isBlank()) {
                                        "People on UFERA"
                                    } else {
                                        "Results (${filteredProfiles.size})"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (normalizedQuery.isBlank()) {
                                    Text(
                                        text = "Name or @username",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        items(filteredProfiles, key = { it.userId }) { person ->
                            ProfileSearchResultRow(
                                profile = person,
                                isMe = person.userId == viewModel.currentUserId,
                                isFriend = person.userId != viewModel.currentUserId && person.userId in friendIds,
                                onClick = { onProfileClick(person.userId) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSearchResultRow(
    profile: PublicProfile,
    isMe: Boolean,
    isFriend: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_profile_item_${profile.userId}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            UserAvatar(
                name = profile.displayName,
                avatarRef = profile.avatarRef,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isMe || isFriend) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isMe) SocialBlue.copy(alpha = 0.14f) else OnlineGreen.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isMe) "You" else "Friend",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMe) SocialBlue else OnlineGreen,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "@${profile.effectiveUsername()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SocialBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOf(profile.city, profile.bio)
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty()
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open ${profile.displayName}'s profile",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
