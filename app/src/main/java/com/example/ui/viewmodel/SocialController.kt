package com.example.ui.viewmodel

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface SocialController {
    val currentUserId: String
    val isDemoMode: Boolean
    val events: SharedFlow<String>
    val myProfile: StateFlow<UiState<PublicProfile?>>
    val discoverableProfiles: StateFlow<UiState<List<PublicProfile>>>
    val feedPosts: StateFlow<UiState<List<Post>>>
    val stories: StateFlow<UiState<List<Story>>>
    val friendships: StateFlow<UiState<List<Friendship>>>
    val groups: StateFlow<UiState<List<SocialGroup>>>
    val marketplaceListings: StateFlow<UiState<List<MarketplaceListing>>>
    val conversations: StateFlow<UiState<List<Conversation>>>
    val notifications: StateFlow<UiState<List<NotificationItem>>>
    val savedPosts: StateFlow<UiState<List<SavedPost>>>

    fun observeProfile(userId: String): Flow<PublicProfile?>
    fun observeUserPosts(targetUserId: String): Flow<List<Post>>
    fun observeReactions(postId: String): Flow<List<PostReaction>>
    fun observeComments(postId: String): Flow<List<PostComment>>
    fun observeGroupMembers(groupId: String): Flow<List<GroupMember>>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>

    fun updateProfile(
        displayName: String,
        bio: String,
        workplace: String,
        city: String,
        relationship: String,
        avatarRef: String?,
        coverRef: String?,
        username: String = ""
    )

    fun createPost(
        content: String,
        mediaRef: String?,
        mediaType: PostMediaType,
        bgGradientKey: String?,
        feeling: String?,
        locationTag: String?,
        groupId: String? = null,
        groupName: String? = null,
        visibility: PostVisibility = PostVisibility.PUBLIC
    )

    fun deletePost(postId: String)
    fun toggleReaction(post: Post, reactionType: ReactionType)
    fun addComment(post: Post, text: String)
    fun sharePost(post: Post)
    fun toggleSavePost(post: Post, isCurrentlySaved: Boolean)
    fun createStory(caption: String, mediaRef: String?, bgColorKey: String)
    fun markStoryViewed(storyId: String)
    fun sendFriendRequest(target: PublicProfile)
    fun acceptFriendRequest(friendship: Friendship)
    fun removeFriendship(friendship: Friendship)

    fun createGroup(
        name: String,
        description: String,
        category: String,
        coverRef: String?,
        onCreated: (String) -> Unit = {}
    )

    fun joinGroup(group: SocialGroup)
    fun leaveGroup(group: SocialGroup)

    fun createListing(
        title: String,
        description: String,
        priceUsd: Double,
        category: String,
        condition: String,
        location: String,
        imageRef: String?
    )

    fun markListingSold(listingId: String)
    fun deleteListing(listingId: String)

    fun openConversationWith(
        otherProfile: PublicProfile,
        initialMessage: String = "",
        onReady: (String) -> Unit
    )

    fun sendMessage(
        conversation: Conversation,
        text: String,
        mediaRef: String? = null,
        attachmentName: String? = null,
        messageType: ChatMessageType = ChatMessageType.TEXT
    )
    fun markConversationRead(conversation: Conversation, messages: List<ChatMessage>)
    fun setTyping(conversationId: String, isTyping: Boolean)
    fun markNotificationSeen(notificationId: String)
    fun markAllNotificationsSeen(items: List<NotificationItem>)
}
