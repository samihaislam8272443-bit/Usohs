package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.GroupMember
import com.example.data.model.MarketplaceListing
import com.example.data.model.NotificationItem
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PostMediaType
import com.example.data.model.PostReaction
import com.example.data.model.PostVisibility
import com.example.data.model.PublicProfile
import com.example.data.model.ReactionType
import com.example.data.model.SavedPost
import com.example.data.model.SocialGroup
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.data.remote.SocialRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileGateState {
    data object Checking : ProfileGateState
    data class NeedsSetup(
        val phoneNumber: String,
        val isSubmitting: Boolean = false,
        val errorMessage: String? = null
    ) : ProfileGateState
    data object Ready : ProfileGateState
    data class Error(val message: String) : ProfileGateState
}

class SocialViewModel(
    private val repo: SocialRepository,
    override val currentUserId: String
) : ViewModel(), SocialController {

    override val isDemoMode: Boolean = false

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    override val events: SharedFlow<String> = _events.asSharedFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    override val myProfile: StateFlow<UiState<PublicProfile?>> =
        repo.observePublicProfile(currentUserId).toUiState("profile")

    override val discoverableProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repo.observeDiscoverableProfiles().toUiState("people")

    override val feedPosts: StateFlow<UiState<List<Post>>> =
        repo.observePublicFeed().toUiState("feed")

    override val stories: StateFlow<UiState<List<Story>>> =
        repo.observeStories().toUiState("stories")

    override val friendships: StateFlow<UiState<List<Friendship>>> =
        repo.observeFriendships(currentUserId).toUiState("friendships")

    override val groups: StateFlow<UiState<List<SocialGroup>>> =
        repo.observeGroups().toUiState("groups")

    override val marketplaceListings: StateFlow<UiState<List<MarketplaceListing>>> =
        repo.observeMarketplaceListings().toUiState("marketplace")

    override val conversations: StateFlow<UiState<List<Conversation>>> =
        repo.observeConversations(currentUserId).toUiState("conversations")

    override val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repo.observeNotifications(currentUserId).toUiState("notifications")

    override val savedPosts: StateFlow<UiState<List<SavedPost>>> =
        repo.observeSavedPosts(currentUserId).toUiState("saved posts")

    private val _profileGate = MutableStateFlow<ProfileGateState>(ProfileGateState.Checking)
    val profileGate: StateFlow<ProfileGateState> = _profileGate.asStateFlow()

    fun bootstrapUser(user: FirebaseUser) {
        if (_profileGate.value is ProfileGateState.Ready) return
        _profileGate.value = ProfileGateState.Checking
        viewModelScope.launch {
            repo.syncUserSessionAndNeedsProfileSetup(user)
                .onSuccess { needsSetup ->
                    _profileGate.value = if (needsSetup) {
                        ProfileGateState.NeedsSetup(phoneNumber = user.phoneNumber.orEmpty())
                    } else {
                        ProfileGateState.Ready
                    }
                }
                .onFailure { err ->
                    Log.w(TAG, "Profile bootstrap failed", err)
                    _profileGate.value = ProfileGateState.Error(
                        err.localizedMessage ?: "Couldn't load your UFERA profile."
                    )
                }
        }
    }

    fun submitProfileSetup(name: String, username: String, bio: String) {
        val currentGate = _profileGate.value as? ProfileGateState.NeedsSetup ?: return
        _profileGate.value = currentGate.copy(isSubmitting = true, errorMessage = null)
        viewModelScope.launch {
            repo.completeProfileSetup(name, username, bio)
                .onSuccess {
                    _profileGate.value = ProfileGateState.Ready
                    _events.tryEmit("Welcome to UFERA!")
                }
                .onFailure { err ->
                    _profileGate.value = currentGate.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to save profile. Please try again."
                    )
                }
        }
    }

    override fun observeProfile(userId: String): Flow<PublicProfile?> =
        repo.observePublicProfile(userId)

    override fun observeUserPosts(targetUserId: String): Flow<List<Post>> =
        repo.observeUserPosts(targetUserId)

    override fun observeReactions(postId: String): Flow<List<PostReaction>> =
        repo.observeReactions(postId)

    override fun observeComments(postId: String): Flow<List<PostComment>> =
        repo.observeComments(postId)

    override fun observeGroupMembers(groupId: String): Flow<List<GroupMember>> =
        repo.observeGroupMembers(groupId)

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        repo.observeMessages(conversationId, currentUserId)

    private fun currentProfileOrFallback(): PublicProfile =
        (myProfile.value as? UiState.Success)?.data ?: PublicProfile(
            userId = currentUserId,
            displayName = "CircleBook User"
        )

    private suspend fun <T> runAction(successMsg: String? = null, block: suspend () -> Result<T>): Result<T> {
        val result = block()
        result.onSuccess {
            if (!successMsg.isNullOrBlank()) _events.tryEmit(successMsg)
        }.onFailure { err ->
            _events.tryEmit(err.localizedMessage ?: "Action failed")
        }
        return result
    }

    override fun updateProfile(
        displayName: String,
        bio: String,
        workplace: String,
        city: String,
        relationship: String,
        avatarRef: String?,
        coverRef: String?,
        username: String
    ) {
        viewModelScope.launch {
            runAction("Profile updated") {
                repo.updatePublicProfile(displayName, bio, workplace, city, relationship, avatarRef, coverRef, username)
            }
        }
    }

    override fun createPost(
        content: String,
        mediaRef: String?,
        mediaType: PostMediaType,
        bgGradientKey: String?,
        feeling: String?,
        locationTag: String?,
        groupId: String?,
        groupName: String?,
        visibility: PostVisibility
    ) {
        viewModelScope.launch {
            runAction("Post published") {
                repo.createPost(
                    myProfile = currentProfileOrFallback(),
                    content = content,
                    mediaRef = mediaRef,
                    mediaType = mediaType,
                    bgGradientKey = bgGradientKey,
                    feeling = feeling,
                    locationTag = locationTag,
                    groupId = groupId,
                    groupName = groupName,
                    visibility = visibility
                )
            }
        }
    }

    override fun deletePost(postId: String) {
        viewModelScope.launch {
            runAction("Post deleted") { repo.deletePost(postId) }
        }
    }

    override fun toggleReaction(post: Post, reactionType: ReactionType) {
        viewModelScope.launch {
            runAction { repo.toggleReaction(post, reactionType, currentProfileOrFallback()) }
        }
    }

    override fun addComment(post: Post, text: String) {
        viewModelScope.launch {
            runAction { repo.addComment(post, text, currentProfileOrFallback()) }
        }
    }

    override fun sharePost(post: Post) {
        viewModelScope.launch {
            runAction("Shared to your feed") { repo.sharePost(post, currentProfileOrFallback()) }
        }
    }

    override fun toggleSavePost(post: Post, isCurrentlySaved: Boolean) {
        viewModelScope.launch {
            val msg = if (isCurrentlySaved) "Removed from saved" else "Post saved"
            runAction(msg) { repo.toggleSavePost(post, isCurrentlySaved) }
        }
    }

    override fun createStory(caption: String, mediaRef: String?, bgColorKey: String) {
        viewModelScope.launch {
            runAction("Story shared") {
                repo.createStory(currentProfileOrFallback(), caption, mediaRef, bgColorKey)
            }
        }
    }

    override fun markStoryViewed(storyId: String) {
        viewModelScope.launch {
            repo.markStoryViewed(storyId)
        }
    }

    override fun sendFriendRequest(target: PublicProfile) {
        viewModelScope.launch {
            runAction("Friend request sent") {
                repo.sendFriendRequest(target, currentProfileOrFallback())
            }
        }
    }

    override fun acceptFriendRequest(friendship: Friendship) {
        viewModelScope.launch {
            runAction("Friend request accepted") {
                repo.acceptFriendRequest(friendship, currentProfileOrFallback())
            }
        }
    }

    override fun removeFriendship(friendship: Friendship) {
        viewModelScope.launch {
            runAction("Updated friends") { repo.removeFriendship(friendship) }
        }
    }

    override fun createGroup(
        name: String,
        description: String,
        category: String,
        coverRef: String?,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = runAction("Group created") {
                repo.createGroup(currentProfileOrFallback(), name, description, category, coverRef)
            }
            res.onSuccess { onCreated(it) }
        }
    }

    override fun joinGroup(group: SocialGroup) {
        viewModelScope.launch {
            runAction("Joined ${group.name}") { repo.joinGroup(group, currentProfileOrFallback()) }
        }
    }

    override fun leaveGroup(group: SocialGroup) {
        viewModelScope.launch {
            runAction("Left ${group.name}") { repo.leaveGroup(group) }
        }
    }

    override fun createListing(
        title: String,
        description: String,
        priceUsd: Double,
        category: String,
        condition: String,
        location: String,
        imageRef: String?
    ) {
        viewModelScope.launch {
            runAction("Listing posted") {
                repo.createListing(
                    myProfile = currentProfileOrFallback(),
                    title = title,
                    description = description,
                    priceUsd = priceUsd,
                    category = category,
                    condition = condition,
                    location = location,
                    imageRef = imageRef
                )
            }
        }
    }

    override fun markListingSold(listingId: String) {
        viewModelScope.launch {
            runAction("Marked as sold") { repo.markListingSold(listingId) }
        }
    }

    override fun deleteListing(listingId: String) {
        viewModelScope.launch {
            runAction("Listing removed") { repo.deleteListing(listingId) }
        }
    }

    override fun openConversationWith(
        otherProfile: PublicProfile,
        initialMessage: String,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = runAction {
                repo.getOrCreateConversation(otherProfile, currentProfileOrFallback(), initialMessage)
            }
            res.onSuccess { onReady(it) }
        }
    }

    override fun sendMessage(
        conversation: Conversation,
        text: String,
        mediaRef: String?,
        attachmentName: String?,
        messageType: ChatMessageType
    ) {
        viewModelScope.launch {
            runAction {
                repo.sendMessage(
                    conversation = conversation,
                    text = text,
                    myProfile = currentProfileOrFallback(),
                    mediaRef = mediaRef,
                    attachmentName = attachmentName,
                    messageType = messageType
                )
            }
        }
    }

    override fun markConversationRead(conversation: Conversation, messages: List<ChatMessage>) {
        viewModelScope.launch {
            repo.markConversationRead(conversation, messages)
        }
    }

    override fun setTyping(conversationId: String, isTyping: Boolean) {
        viewModelScope.launch {
            repo.setTyping(conversationId, isTyping)
        }
    }

    override fun markNotificationSeen(notificationId: String) {
        viewModelScope.launch {
            repo.markNotificationSeen(notificationId)
        }
    }

    override fun markAllNotificationsSeen(items: List<NotificationItem>) {
        viewModelScope.launch {
            runAction("All notifications read") { repo.markAllNotificationsSeen(items) }
        }
    }

    private companion object {
        const val TAG = "SocialVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
