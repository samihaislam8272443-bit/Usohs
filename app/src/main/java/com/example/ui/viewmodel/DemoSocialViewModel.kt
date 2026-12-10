package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.FriendshipStatus
import com.example.data.model.GroupMember
import com.example.data.model.ListingStatus
import com.example.data.model.MarketplaceListing
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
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
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class DemoSocialViewModel : ViewModel(), SocialController {

    override val currentUserId: String = "demo_alex"
    override val isDemoMode: Boolean = true

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    override val events: SharedFlow<String> = _events.asSharedFlow()

    private fun minsAgo(minutes: Long): Timestamp =
        Timestamp(Date(System.currentTimeMillis() - minutes * 60_000L))

    private val demoMe = PublicProfile(
        userId = currentUserId,
        displayName = "Alex Morgan",
        username = "alex.morgan",
        bio = "Photographer, weekend hiker & Android builder exploring UFERA.",
        avatarRef = "",
        coverRef = "drawable:img_default_cover",
        workplace = "Studio North",
        city = "Seattle, WA",
        relationship = "Exploring the world",
        friendsCount = 2L,
        discoverable = true,
        createdAt = minsAgo(4320),
        updatedAt = minsAgo(30)
    )

    private val maya = PublicProfile(
        userId = "demo_maya",
        displayName = "Maya Chen",
        username = "maya.chen",
        bio = "Coffee enthusiast & street photographer",
        coverRef = "drawable:img_feed_showcase",
        workplace = "Roast & Craft",
        city = "Portland, OR",
        friendsCount = 148L,
        discoverable = true,
        createdAt = minsAgo(8000),
        updatedAt = minsAgo(120)
    )

    private val liam = PublicProfile(
        userId = "demo_liam",
        displayName = "Liam Brooks",
        username = "liam.brooks",
        bio = "Cycling routes & vintage cameras",
        coverRef = "drawable:img_market_showcase",
        workplace = "Cascade Cycles",
        city = "Seattle, WA",
        friendsCount = 96L,
        discoverable = true,
        createdAt = minsAgo(7500),
        updatedAt = minsAgo(90)
    )

    private val sofia = PublicProfile(
        userId = "demo_sofia",
        displayName = "Sofia Alvarez",
        username = "sofia.alvarez",
        bio = "Trail runner, designer & community host",
        coverRef = "drawable:img_default_cover",
        workplace = "Summit Design",
        city = "Denver, CO",
        friendsCount = 214L,
        discoverable = true,
        createdAt = minsAgo(6000),
        updatedAt = minsAgo(60)
    )

    private val noah = PublicProfile(
        userId = "demo_noah",
        displayName = "Noah Patel",
        username = "noah.patel",
        bio = "Indie developer & espresso tinkerer",
        coverRef = "drawable:img_feed_showcase",
        workplace = "Pixel Lab",
        city = "Austin, TX",
        friendsCount = 67L,
        discoverable = true,
        createdAt = minsAgo(5000),
        updatedAt = minsAgo(45)
    )

    private val _myProfile = MutableStateFlow<UiState<PublicProfile?>>(UiState.Success(demoMe))
    override val myProfile: StateFlow<UiState<PublicProfile?>> = _myProfile

    private val _discoverableProfiles = MutableStateFlow<UiState<List<PublicProfile>>>(
        UiState.Success(listOf(demoMe, maya, liam, sofia, noah))
    )
    override val discoverableProfiles: StateFlow<UiState<List<PublicProfile>>> = _discoverableProfiles

    private val _feedPosts = MutableStateFlow<UiState<List<Post>>>(
        UiState.Success(
            listOf(
                Post(
                    id = "demo_post_1",
                    authorId = maya.userId,
                    authorName = maya.displayName,
                    content = "Slow Sunday morning pour-over and editing photos by the window. Nothing beats golden light before the city wakes up!",
                    mediaRef = "drawable:img_feed_showcase",
                    mediaType = PostMediaType.PHOTO.name,
                    feeling = "Feeling inspired",
                    locationTag = "Portland, OR",
                    groupId = "demo_grp_1",
                    groupName = "Weekend Trail & Photo Club",
                    visibility = PostVisibility.PUBLIC.name,
                    reactionsCount = 24L,
                    commentsCount = 2L,
                    sharesCount = 3L,
                    createdAt = minsAgo(18),
                    updatedAt = minsAgo(18)
                ),
                Post(
                    id = "demo_post_2",
                    authorId = sofia.userId,
                    authorName = sofia.displayName,
                    content = "Who's joining Saturday's sunrise ridge hike? Bring a warm thermos and your favorite lens!",
                    mediaType = PostMediaType.BACKGROUND.name,
                    bgGradientKey = "sunset",
                    feeling = "Excited",
                    locationTag = "Mount Rainier",
                    visibility = PostVisibility.PUBLIC.name,
                    reactionsCount = 15L,
                    commentsCount = 1L,
                    sharesCount = 1L,
                    createdAt = minsAgo(95),
                    updatedAt = minsAgo(95)
                ),
                Post(
                    id = "demo_post_3",
                    authorId = liam.userId,
                    authorName = liam.displayName,
                    content = "Alpine lake reflections at sunset — captured this quick vertical reel right as the wind died down.",
                    mediaRef = "drawable:img_default_cover",
                    mediaType = PostMediaType.REEL.name,
                    locationTag = "Cascade Range",
                    visibility = PostVisibility.PUBLIC.name,
                    reactionsCount = 42L,
                    commentsCount = 1L,
                    sharesCount = 5L,
                    createdAt = minsAgo(180),
                    updatedAt = minsAgo(180)
                ),
                Post(
                    id = "demo_post_4",
                    authorId = demoMe.userId,
                    authorName = demoMe.displayName,
                    content = "Just launched a new clean UI build on CircleBook — loving the dark mode and instant reactions!",
                    mediaType = PostMediaType.BACKGROUND.name,
                    bgGradientKey = "ocean",
                    feeling = "Celebrating",
                    locationTag = "Seattle, WA",
                    visibility = PostVisibility.PUBLIC.name,
                    reactionsCount = 19L,
                    commentsCount = 1L,
                    sharesCount = 2L,
                    createdAt = minsAgo(310),
                    updatedAt = minsAgo(310)
                )
            )
        )
    )
    override val feedPosts: StateFlow<UiState<List<Post>>> = _feedPosts

    private val _stories = MutableStateFlow<UiState<List<Story>>>(
        UiState.Success(
            listOf(
                Story(
                    id = "demo_story_1",
                    authorId = maya.userId,
                    authorName = maya.displayName,
                    caption = "Morning espresso ritual",
                    mediaRef = "drawable:img_feed_showcase",
                    bgColorKey = "sunset",
                    viewsCount = 38L,
                    createdAt = minsAgo(40),
                    updatedAt = minsAgo(40)
                ),
                Story(
                    id = "demo_story_2",
                    authorId = liam.userId,
                    authorName = liam.displayName,
                    caption = "Golden hour ridge trail",
                    mediaRef = "drawable:img_default_cover",
                    bgColorKey = "ocean",
                    viewsCount = 64L,
                    createdAt = minsAgo(110),
                    updatedAt = minsAgo(110)
                ),
                Story(
                    id = "demo_story_3",
                    authorId = sofia.userId,
                    authorName = sofia.displayName,
                    caption = "New bike & camera bag ready for summer!",
                    mediaRef = "drawable:img_market_showcase",
                    bgColorKey = "berry",
                    viewsCount = 29L,
                    createdAt = minsAgo(220),
                    updatedAt = minsAgo(220)
                )
            )
        )
    )
    override val stories: StateFlow<UiState<List<Story>>> = _stories

    private val _friendships = MutableStateFlow<UiState<List<Friendship>>>(
        UiState.Success(
            listOf(
                Friendship(
                    id = "demo_fr_req_1",
                    requesterId = noah.userId,
                    requesterName = noah.displayName,
                    recipientId = currentUserId,
                    recipientName = demoMe.displayName,
                    participants = listOf(currentUserId, noah.userId),
                    status = FriendshipStatus.PENDING.name,
                    createdAt = minsAgo(14),
                    updatedAt = minsAgo(14)
                ),
                Friendship(
                    id = "demo_fr_acc_1",
                    requesterId = maya.userId,
                    requesterName = maya.displayName,
                    recipientId = currentUserId,
                    recipientName = demoMe.displayName,
                    participants = listOf(currentUserId, maya.userId),
                    status = FriendshipStatus.ACCEPTED.name,
                    createdAt = minsAgo(2400),
                    updatedAt = minsAgo(2400)
                ),
                Friendship(
                    id = "demo_fr_acc_2",
                    requesterId = currentUserId,
                    requesterName = demoMe.displayName,
                    recipientId = liam.userId,
                    recipientName = liam.displayName,
                    participants = listOf(currentUserId, liam.userId),
                    status = FriendshipStatus.ACCEPTED.name,
                    createdAt = minsAgo(3600),
                    updatedAt = minsAgo(3600)
                )
            )
        )
    )
    override val friendships: StateFlow<UiState<List<Friendship>>> = _friendships

    private val _groups = MutableStateFlow<UiState<List<SocialGroup>>>(
        UiState.Success(
            listOf(
                SocialGroup(
                    id = "demo_grp_1",
                    ownerId = maya.userId,
                    ownerName = maya.displayName,
                    name = "Weekend Trail & Photo Club",
                    description = "Share scenic hikes, coffee stops, and landscape photography tips.",
                    category = "Photography",
                    coverRef = "drawable:img_default_cover",
                    membersCount = 342L,
                    createdAt = minsAgo(10000),
                    updatedAt = minsAgo(60)
                ),
                SocialGroup(
                    id = "demo_grp_2",
                    ownerId = demoMe.userId,
                    ownerName = demoMe.displayName,
                    name = "Android & Compose Builders",
                    description = "Material 3 UI craft, Kotlin architecture, and app showcase threads.",
                    category = "Tech",
                    coverRef = "drawable:img_feed_showcase",
                    membersCount = 189L,
                    createdAt = minsAgo(9000),
                    updatedAt = minsAgo(120)
                )
            )
        )
    )
    override val groups: StateFlow<UiState<List<SocialGroup>>> = _groups

    private val _groupMembers = MutableStateFlow(
        mapOf(
            "demo_grp_1" to listOf(
                GroupMember("m1", "demo_grp_1", maya.userId, maya.displayName, "", "ADMIN"),
                GroupMember("m2", "demo_grp_1", currentUserId, demoMe.displayName, "", "MEMBER")
            ),
            "demo_grp_2" to listOf(
                GroupMember("m3", "demo_grp_2", currentUserId, demoMe.displayName, "", "ADMIN")
            )
        )
    )

    private val _marketplaceListings = MutableStateFlow<UiState<List<MarketplaceListing>>>(
        UiState.Success(
            listOf(
                MarketplaceListing(
                    id = "demo_mkt_1",
                    sellerId = liam.userId,
                    sellerName = liam.displayName,
                    title = "Matte Navy Commuter Bike",
                    description = "Lightweight city frame, tuned gears, includes front rack and lock.",
                    priceUsd = 280.0,
                    category = "Vehicles",
                    condition = "Like New",
                    location = "Seattle, WA",
                    imageRef = "drawable:img_market_showcase",
                    status = ListingStatus.AVAILABLE.name,
                    createdAt = minsAgo(55),
                    updatedAt = minsAgo(55)
                ),
                MarketplaceListing(
                    id = "demo_mkt_2",
                    sellerId = maya.userId,
                    sellerName = maya.displayName,
                    title = "Pour-Over Barista Set",
                    description = "Ceramic dripper, gooseneck kettle, and digital scale in mint shape.",
                    priceUsd = 75.0,
                    category = "Home & Garden",
                    condition = "Good",
                    location = "Portland, OR",
                    imageRef = "drawable:img_feed_showcase",
                    status = ListingStatus.AVAILABLE.name,
                    createdAt = minsAgo(200),
                    updatedAt = minsAgo(200)
                ),
                MarketplaceListing(
                    id = "demo_mkt_3",
                    sellerId = sofia.userId,
                    sellerName = sofia.displayName,
                    title = "Alpine Camping Hammock",
                    description = "Ultralight ripstop nylon hammock with tree-friendly straps.",
                    priceUsd = 48.0,
                    category = "Sports",
                    condition = "New",
                    location = "Denver, CO",
                    imageRef = "drawable:img_default_cover",
                    status = ListingStatus.AVAILABLE.name,
                    createdAt = minsAgo(410),
                    updatedAt = minsAgo(410)
                )
            )
        )
    )
    override val marketplaceListings: StateFlow<UiState<List<MarketplaceListing>>> = _marketplaceListings

    private val _conversations = MutableStateFlow<UiState<List<Conversation>>>(
        UiState.Success(
            listOf(
                Conversation(
                    id = "demo_convo_1",
                    participantIds = listOf(currentUserId, maya.userId),
                    userAId = currentUserId,
                    userAName = demoMe.displayName,
                    userBId = maya.userId,
                    userBName = maya.displayName,
                    lastMessageText = "Just snapped this coffee window light — bringing my lens too!",
                    lastMessageType = ChatMessageType.IMAGE.name,
                    lastSenderId = maya.userId,
                    unreadCountA = 2L,
                    unreadCountB = 0L,
                    createdAt = minsAgo(60),
                    updatedAt = minsAgo(3)
                ),
                Conversation(
                    id = "demo_convo_2",
                    participantIds = listOf(currentUserId, liam.userId),
                    userAId = currentUserId,
                    userAName = demoMe.displayName,
                    userBId = liam.userId,
                    userBName = liam.displayName,
                    lastMessageText = "Just posted the commuter bike on Marketplace!",
                    lastMessageType = ChatMessageType.TEXT.name,
                    lastSenderId = liam.userId,
                    unreadCountA = 0L,
                    unreadCountB = 0L,
                    createdAt = minsAgo(240),
                    updatedAt = minsAgo(48)
                ),
                Conversation(
                    id = "demo_convo_3",
                    participantIds = listOf(currentUserId, sofia.userId),
                    userAId = currentUserId,
                    userAName = demoMe.displayName,
                    userBId = sofia.userId,
                    userBName = sofia.displayName,
                    lastMessageText = "Trailhead meetup is at 6:30 AM sharp on Saturday!",
                    lastMessageType = ChatMessageType.TEXT.name,
                    lastSenderId = sofia.userId,
                    unreadCountA = 1L,
                    unreadCountB = 0L,
                    createdAt = minsAgo(380),
                    updatedAt = minsAgo(19)
                )
            )
        )
    )
    override val conversations: StateFlow<UiState<List<Conversation>>> = _conversations

    private val _messagesByConvo = MutableStateFlow(
        mapOf(
            "demo_convo_1" to listOf(
                ChatMessage(
                    id = "dm1",
                    conversationId = "demo_convo_1",
                    senderId = currentUserId,
                    senderName = demoMe.displayName,
                    text = "Hey Maya! Love your morning latte shot.",
                    messageType = ChatMessageType.TEXT.name,
                    status = MessageDeliveryStatus.READ.name,
                    participantIds = listOf(currentUserId, maya.userId),
                    createdAt = minsAgo(15)
                ),
                ChatMessage(
                    id = "dm2",
                    conversationId = "demo_convo_1",
                    senderId = maya.userId,
                    senderName = maya.displayName,
                    text = "Thanks Alex! Are we still on for the coffee & photo walk?",
                    messageType = ChatMessageType.TEXT.name,
                    status = MessageDeliveryStatus.SENT.name,
                    participantIds = listOf(currentUserId, maya.userId),
                    createdAt = minsAgo(6)
                ),
                ChatMessage(
                    id = "dm2_photo",
                    conversationId = "demo_convo_1",
                    senderId = maya.userId,
                    senderName = maya.displayName,
                    text = "Just snapped this coffee window light — bringing my lens too!",
                    mediaRef = "drawable:img_feed_showcase",
                    attachmentName = "morning_cafe_shot.jpg",
                    messageType = ChatMessageType.IMAGE.name,
                    status = MessageDeliveryStatus.SENT.name,
                    participantIds = listOf(currentUserId, maya.userId),
                    createdAt = minsAgo(3)
                )
            ),
            "demo_convo_2" to listOf(
                ChatMessage(
                    id = "dm3",
                    conversationId = "demo_convo_2",
                    senderId = liam.userId,
                    senderName = liam.displayName,
                    text = "Just posted the commuter bike on Marketplace!",
                    mediaRef = "drawable:img_market_showcase",
                    attachmentName = "commuter_bike.jpg",
                    messageType = ChatMessageType.IMAGE.name,
                    status = MessageDeliveryStatus.READ.name,
                    participantIds = listOf(currentUserId, liam.userId),
                    createdAt = minsAgo(48)
                ),
                ChatMessage(
                    id = "dm4",
                    conversationId = "demo_convo_2",
                    senderId = currentUserId,
                    senderName = demoMe.displayName,
                    text = "Looks clean! Let me know if it's still free this weekend.",
                    messageType = ChatMessageType.TEXT.name,
                    status = MessageDeliveryStatus.READ.name,
                    participantIds = listOf(currentUserId, liam.userId),
                    createdAt = minsAgo(32)
                )
            ),
            "demo_convo_3" to listOf(
                ChatMessage(
                    id = "dm5",
                    conversationId = "demo_convo_3",
                    senderId = sofia.userId,
                    senderName = sofia.displayName,
                    text = "Trailhead meetup is at 6:30 AM sharp on Saturday!",
                    messageType = ChatMessageType.TEXT.name,
                    status = MessageDeliveryStatus.SENT.name,
                    participantIds = listOf(currentUserId, sofia.userId),
                    createdAt = minsAgo(19)
                )
            )
        )
    )

    private val _notifications = MutableStateFlow<UiState<List<NotificationItem>>>(
        UiState.Success(
            listOf(
                NotificationItem(
                    id = "demo_n1",
                    recipientId = currentUserId,
                    actorId = noah.userId,
                    actorName = noah.displayName,
                    type = NotificationType.FRIEND_REQUEST.name,
                    title = "Noah Patel sent you a friend request",
                    targetId = noah.userId,
                    seen = false,
                    createdAt = minsAgo(14),
                    updatedAt = minsAgo(14)
                ),
                NotificationItem(
                    id = "demo_n2",
                    recipientId = currentUserId,
                    actorId = maya.userId,
                    actorName = maya.displayName,
                    type = NotificationType.MESSAGE.name,
                    title = "Maya Chen: Are we still on for the coffee & photo walk?",
                    targetId = "demo_convo_1",
                    seen = false,
                    createdAt = minsAgo(6),
                    updatedAt = minsAgo(6)
                ),
                NotificationItem(
                    id = "demo_n3",
                    recipientId = currentUserId,
                    actorId = liam.userId,
                    actorName = liam.displayName,
                    type = NotificationType.REACTION.name,
                    title = "Liam Brooks reacted ❤️ to your post",
                    targetId = "demo_post_4",
                    seen = true,
                    createdAt = minsAgo(120),
                    updatedAt = minsAgo(120)
                )
            )
        )
    )
    override val notifications: StateFlow<UiState<List<NotificationItem>>> = _notifications

    private val _savedPosts = MutableStateFlow<UiState<List<SavedPost>>>(
        UiState.Success(
            listOf(
                SavedPost(
                    id = "demo_post_1",
                    userId = currentUserId,
                    postId = "demo_post_1",
                    authorName = maya.displayName,
                    contentPreview = "Slow Sunday morning pour-over and editing photos by the window.",
                    createdAt = minsAgo(10)
                )
            )
        )
    )
    override val savedPosts: StateFlow<UiState<List<SavedPost>>> = _savedPosts

    private val _reactionsByPost = MutableStateFlow(
        mapOf(
            "demo_post_1" to listOf(
                PostReaction("r1", "demo_post_1", liam.userId, liam.displayName, ReactionType.LOVE.name),
                PostReaction("r2", "demo_post_1", sofia.userId, sofia.displayName, ReactionType.LIKE.name)
            ),
            "demo_post_3" to listOf(
                PostReaction("r3", "demo_post_3", currentUserId, demoMe.displayName, ReactionType.WOW.name)
            )
        )
    )

    private val _commentsByPost = MutableStateFlow(
        mapOf(
            "demo_post_1" to listOf(
                PostComment("c1", "demo_post_1", liam.userId, liam.displayName, "", "Save a cup for me next weekend!", 3L, minsAgo(12)),
                PostComment("c2", "demo_post_1", sofia.userId, sofia.displayName, "", "That window lighting is dreamy ✨", 2L, minsAgo(5))
            ),
            "demo_post_2" to listOf(
                PostComment("c3", "demo_post_2", maya.userId, maya.displayName, "", "Count me in!", 1L, minsAgo(40))
            ),
            "demo_post_3" to listOf(
                PostComment("c4", "demo_post_3", currentUserId, demoMe.displayName, "", "Incredible mirror reflection!", 1L, minsAgo(130))
            ),
            "demo_post_4" to listOf(
                PostComment("c5", "demo_post_4", noah.userId, noah.displayName, "", "Smooth animations too!", 1L, minsAgo(200))
            )
        )
    )

    private fun currentMe(): PublicProfile =
        (_myProfile.value as? UiState.Success)?.data ?: demoMe

    fun applyDemoUserName(name: String) {
        val clean = name.trim().take(80)
        if (clean.isBlank() || clean == currentMe().displayName) return
        val slug = clean.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').ifBlank { "ufera.user" }
        val updated = currentMe().copy(displayName = clean, username = slug)
        _myProfile.value = UiState.Success(updated)
        val all = (_discoverableProfiles.value as? UiState.Success)?.data.orEmpty()
            .map { if (it.userId == currentUserId) updated else it }
        _discoverableProfiles.value = UiState.Success(all)
        val posts = (_feedPosts.value as? UiState.Success)?.data.orEmpty()
            .map { if (it.authorId == currentUserId) it.copy(authorName = clean) else it }
        _feedPosts.value = UiState.Success(posts)
    }

    override fun observeProfile(userId: String): Flow<PublicProfile?> =
        _discoverableProfiles.map { state ->
            (state as? UiState.Success)?.data?.firstOrNull { it.userId == userId }
        }

    override fun observeUserPosts(targetUserId: String): Flow<List<Post>> =
        _feedPosts.map { state ->
            (state as? UiState.Success)?.data?.filter { it.authorId == targetUserId }.orEmpty()
        }

    override fun observeReactions(postId: String): Flow<List<PostReaction>> =
        _reactionsByPost.map { it[postId].orEmpty() }

    override fun observeComments(postId: String): Flow<List<PostComment>> =
        _commentsByPost.map { it[postId].orEmpty() }

    override fun observeGroupMembers(groupId: String): Flow<List<GroupMember>> =
        _groupMembers.map { it[groupId].orEmpty() }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        _messagesByConvo.map { it[conversationId].orEmpty() }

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
        val current = currentMe()
        val cleanName = displayName.trim().ifBlank { "Alex Morgan" }
        val cleanUsername = username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(40)
            .ifBlank { current.effectiveUsername() }
        val updated = current.copy(
            displayName = cleanName,
            username = cleanUsername,
            bio = bio.trim(),
            workplace = workplace.trim(),
            city = city.trim(),
            relationship = relationship.trim(),
            avatarRef = avatarRef ?: current.avatarRef,
            coverRef = coverRef ?: current.coverRef,
            updatedAt = Timestamp.now()
        )
        _myProfile.value = UiState.Success(updated)
        val all = (_discoverableProfiles.value as? UiState.Success)?.data.orEmpty()
            .map { if (it.userId == currentUserId) updated else it }
        _discoverableProfiles.value = UiState.Success(all)
        _events.tryEmit("Profile updated (Demo)")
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
        val me = currentMe()
        val newPost = Post(
            id = "demo_post_${UUID.randomUUID().toString().take(8)}",
            authorId = me.userId,
            authorName = me.displayName,
            authorAvatarRef = me.avatarRef,
            content = content.trim(),
            mediaRef = mediaRef,
            mediaType = mediaType.name,
            bgGradientKey = bgGradientKey,
            feeling = feeling,
            locationTag = locationTag,
            groupId = groupId,
            groupName = groupName,
            visibility = visibility.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val current = (_feedPosts.value as? UiState.Success)?.data.orEmpty()
        _feedPosts.value = UiState.Success(listOf(newPost) + current)
        _events.tryEmit("Post published (Demo)")
    }

    override fun deletePost(postId: String) {
        val current = (_feedPosts.value as? UiState.Success)?.data.orEmpty()
        _feedPosts.value = UiState.Success(current.filterNot { it.id == postId })
        _events.tryEmit("Post deleted (Demo)")
    }

    override fun toggleReaction(post: Post, reactionType: ReactionType) {
        val list = _reactionsByPost.value[post.id].orEmpty().toMutableList()
        val existingIdx = list.indexOfFirst { it.userId == currentUserId }
        var delta = 0L
        if (existingIdx >= 0) {
            if (list[existingIdx].reactionType == reactionType.name) {
                list.removeAt(existingIdx)
                delta = -1L
            } else {
                list[existingIdx] = list[existingIdx].copy(reactionType = reactionType.name)
            }
        } else {
            list.add(PostReaction("r_${currentUserId}", post.id, currentUserId, currentMe().displayName, reactionType.name))
            delta = 1L
        }
        _reactionsByPost.value = _reactionsByPost.value + (post.id to list)
        if (delta != 0L) {
            val posts = (_feedPosts.value as? UiState.Success)?.data.orEmpty().map {
                if (it.id == post.id) it.copy(reactionsCount = (it.reactionsCount + delta).coerceAtLeast(0L)) else it
            }
            _feedPosts.value = UiState.Success(posts)
        }
    }

    override fun addComment(post: Post, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val me = currentMe()
        val comment = PostComment(
            id = "c_${UUID.randomUUID().toString().take(8)}",
            postId = post.id,
            authorId = me.userId,
            authorName = me.displayName,
            authorAvatarRef = me.avatarRef,
            text = clean,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val existing = _commentsByPost.value[post.id].orEmpty()
        _commentsByPost.value = _commentsByPost.value + (post.id to (existing + comment))
        val posts = (_feedPosts.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == post.id) it.copy(commentsCount = it.commentsCount + 1L) else it
        }
        _feedPosts.value = UiState.Success(posts)
    }

    override fun sharePost(post: Post) {
        val me = currentMe()
        val shared = Post(
            id = "demo_share_${UUID.randomUUID().toString().take(8)}",
            authorId = me.userId,
            authorName = me.displayName,
            authorAvatarRef = me.avatarRef,
            content = "Shared from ${post.authorName}:\n\"${post.content}\"",
            mediaRef = post.mediaRef,
            mediaType = if (!post.mediaRef.isNullOrBlank()) PostMediaType.PHOTO.name else PostMediaType.NONE.name,
            visibility = PostVisibility.PUBLIC.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val posts = (_feedPosts.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == post.id) it.copy(sharesCount = it.sharesCount + 1L) else it
        }
        _feedPosts.value = UiState.Success(listOf(shared) + posts)
        _events.tryEmit("Shared to your feed (Demo)")
    }

    override fun toggleSavePost(post: Post, isCurrentlySaved: Boolean) {
        val saved = (_savedPosts.value as? UiState.Success)?.data.orEmpty()
        _savedPosts.value = if (isCurrentlySaved) {
            UiState.Success(saved.filterNot { it.postId == post.id })
        } else {
            UiState.Success(
                listOf(SavedPost(post.id, currentUserId, post.id, post.authorName, post.content.take(120), Timestamp.now())) + saved
            )
        }
        _events.tryEmit(if (isCurrentlySaved) "Removed from saved" else "Post saved")
    }

    override fun createStory(caption: String, mediaRef: String?, bgColorKey: String) {
        val me = currentMe()
        val story = Story(
            id = "demo_story_${UUID.randomUUID().toString().take(8)}",
            authorId = me.userId,
            authorName = me.displayName,
            authorAvatarRef = me.avatarRef,
            caption = caption.trim(),
            mediaRef = mediaRef,
            bgColorKey = bgColorKey,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val list = (_stories.value as? UiState.Success)?.data.orEmpty()
        _stories.value = UiState.Success(listOf(story) + list)
        _events.tryEmit("Story shared (Demo)")
    }

    override fun markStoryViewed(storyId: String) {
        val list = (_stories.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == storyId) it.copy(viewsCount = it.viewsCount + 1L) else it
        }
        _stories.value = UiState.Success(list)
    }

    override fun sendFriendRequest(target: PublicProfile) {
        val me = currentMe()
        val fr = Friendship(
            id = "demo_fr_${target.userId}",
            requesterId = me.userId,
            requesterName = me.displayName,
            recipientId = target.userId,
            recipientName = target.displayName,
            participants = listOf(me.userId, target.userId),
            status = FriendshipStatus.PENDING.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val list = (_friendships.value as? UiState.Success)?.data.orEmpty()
        _friendships.value = UiState.Success(listOf(fr) + list)
        _events.tryEmit("Friend request sent to ${target.displayName}")
    }

    override fun acceptFriendRequest(friendship: Friendship) {
        val list = (_friendships.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == friendship.id) it.copy(status = FriendshipStatus.ACCEPTED.name) else it
        }
        _friendships.value = UiState.Success(list)
        val me = currentMe()
        _myProfile.value = UiState.Success(me.copy(friendsCount = me.friendsCount + 1L))
        _events.tryEmit("Friend request accepted")
    }

    override fun removeFriendship(friendship: Friendship) {
        val list = (_friendships.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == friendship.id }
        _friendships.value = UiState.Success(list)
        _events.tryEmit("Updated friends")
    }

    override fun createGroup(
        name: String,
        description: String,
        category: String,
        coverRef: String?,
        onCreated: (String) -> Unit
    ) {
        val me = currentMe()
        val gid = "demo_grp_${UUID.randomUUID().toString().take(8)}"
        val grp = SocialGroup(
            id = gid,
            ownerId = me.userId,
            ownerName = me.displayName,
            name = name.trim(),
            description = description.trim(),
            category = category,
            coverRef = coverRef ?: "drawable:img_default_cover",
            membersCount = 1L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val list = (_groups.value as? UiState.Success)?.data.orEmpty()
        _groups.value = UiState.Success(listOf(grp) + list)
        _groupMembers.value = _groupMembers.value + (gid to listOf(
            GroupMember("gm_${me.userId}", gid, me.userId, me.displayName, me.avatarRef, "ADMIN")
        ))
        _events.tryEmit("Group created (Demo)")
        onCreated(gid)
    }

    override fun joinGroup(group: SocialGroup) {
        val me = currentMe()
        val currentMembers = _groupMembers.value[group.id].orEmpty()
        if (currentMembers.any { it.userId == currentUserId }) return
        _groupMembers.value = _groupMembers.value + (group.id to (currentMembers + GroupMember(
            "gm_${currentUserId}", group.id, currentUserId, me.displayName, me.avatarRef, "MEMBER"
        )))
        val list = (_groups.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == group.id) it.copy(membersCount = it.membersCount + 1L) else it
        }
        _groups.value = UiState.Success(list)
        _events.tryEmit("Joined ${group.name}")
    }

    override fun leaveGroup(group: SocialGroup) {
        val currentMembers = _groupMembers.value[group.id].orEmpty().filterNot { it.userId == currentUserId }
        _groupMembers.value = _groupMembers.value + (group.id to currentMembers)
        val list = (_groups.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == group.id) it.copy(membersCount = (it.membersCount - 1L).coerceAtLeast(0L)) else it
        }
        _groups.value = UiState.Success(list)
        _events.tryEmit("Left ${group.name}")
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
        val me = currentMe()
        val listing = MarketplaceListing(
            id = "demo_mkt_${UUID.randomUUID().toString().take(8)}",
            sellerId = me.userId,
            sellerName = me.displayName,
            sellerAvatarRef = me.avatarRef,
            title = title.trim(),
            description = description.trim(),
            priceUsd = priceUsd,
            category = category,
            condition = condition,
            location = location.trim(),
            imageRef = imageRef ?: "drawable:img_market_showcase",
            status = ListingStatus.AVAILABLE.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val list = (_marketplaceListings.value as? UiState.Success)?.data.orEmpty()
        _marketplaceListings.value = UiState.Success(listOf(listing) + list)
        _events.tryEmit("Listing posted (Demo)")
    }

    override fun markListingSold(listingId: String) {
        val list = (_marketplaceListings.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == listingId) it.copy(status = ListingStatus.SOLD.name) else it
        }
        _marketplaceListings.value = UiState.Success(list)
        _events.tryEmit("Marked as sold")
    }

    override fun deleteListing(listingId: String) {
        val list = (_marketplaceListings.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == listingId }
        _marketplaceListings.value = UiState.Success(list)
        _events.tryEmit("Listing removed")
    }

    override fun openConversationWith(
        otherProfile: PublicProfile,
        initialMessage: String,
        onReady: (String) -> Unit
    ) {
        val existing = (_conversations.value as? UiState.Success)?.data.orEmpty()
            .firstOrNull { otherProfile.userId in it.participantIds }
        if (existing != null) {
            if (initialMessage.isNotBlank()) sendMessage(existing, initialMessage)
            onReady(existing.id)
            return
        }
        val me = currentMe()
        val cid = "demo_convo_${otherProfile.userId}"
        val newConvo = Conversation(
            id = cid,
            participantIds = listOf(currentUserId, otherProfile.userId),
            userAId = currentUserId,
            userAName = me.displayName,
            userAAvatarRef = me.avatarRef,
            userBId = otherProfile.userId,
            userBName = otherProfile.displayName,
            userBAvatarRef = otherProfile.avatarRef,
            lastMessageText = initialMessage.trim(),
            lastMessageType = ChatMessageType.TEXT.name,
            lastSenderId = currentUserId,
            unreadCountA = 0L,
            unreadCountB = if (initialMessage.isNotBlank()) 1L else 0L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val convos = (_conversations.value as? UiState.Success)?.data.orEmpty()
        _conversations.value = UiState.Success(listOf(newConvo) + convos)
        if (initialMessage.isNotBlank()) {
            val msg = ChatMessage(
                id = "dm_${UUID.randomUUID().toString().take(8)}",
                conversationId = cid,
                senderId = currentUserId,
                senderName = me.displayName,
                text = initialMessage.trim(),
                messageType = ChatMessageType.TEXT.name,
                status = MessageDeliveryStatus.SENT.name,
                participantIds = newConvo.participantIds,
                createdAt = Timestamp.now()
            )
            _messagesByConvo.value = _messagesByConvo.value + (cid to listOf(msg))
        }
        onReady(cid)
    }

    override fun sendMessage(
        conversation: Conversation,
        text: String,
        mediaRef: String?,
        attachmentName: String?,
        messageType: ChatMessageType
    ) {
        val clean = text.trim()
        val cleanMedia = mediaRef?.takeIf { it.isNotBlank() }
        if (clean.isEmpty() && cleanMedia == null) return
        val resolvedType = if (cleanMedia != null && messageType == ChatMessageType.TEXT) {
            ChatMessageType.IMAGE
        } else messageType
        val me = currentMe()
        val msgId = "dm_${UUID.randomUUID().toString().take(8)}"
        val msg = ChatMessage(
            id = msgId,
            conversationId = conversation.id,
            senderId = currentUserId,
            senderName = me.displayName,
            text = clean,
            mediaRef = cleanMedia,
            attachmentName = attachmentName,
            messageType = resolvedType.name,
            status = MessageDeliveryStatus.SENT.name,
            participantIds = conversation.participantIds,
            createdAt = Timestamp.now()
        )
        val existingMsgs = _messagesByConvo.value[conversation.id].orEmpty()
        _messagesByConvo.value = _messagesByConvo.value + (conversation.id to (existingMsgs + msg))

        val preview = clean.ifBlank { "📷 Sent a photo" }
        val otherUid = conversation.otherUserId(currentUserId)
        val otherName = conversation.otherUserName(currentUserId)
        val convos = (_conversations.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == conversation.id) {
                it.copy(
                    lastMessageText = preview,
                    lastMessageType = resolvedType.name,
                    lastSenderId = currentUserId,
                    unreadCountA = 0L,
                    typingUserIds = it.typingUserIds - currentUserId,
                    updatedAt = Timestamp.now()
                )
            } else it
        }.sortedByDescending { it.updatedAt ?: it.createdAt }
        _conversations.value = UiState.Success(convos)

        viewModelScope.launch {
            delay(350)
            updateDemoMessageStatus(conversation.id, msgId, MessageDeliveryStatus.DELIVERED)
            delay(300)
            setDemoRemoteTyping(conversation.id, otherUid, true)
            updateDemoMessageStatus(conversation.id, msgId, MessageDeliveryStatus.READ)
            delay(950)
            setDemoRemoteTyping(conversation.id, otherUid, false)
            val replyText = when {
                resolvedType == ChatMessageType.REACTION -> "🙌 Back at you!"
                cleanMedia != null -> "Awesome photo! Thanks for sharing 📸"
                clean.contains("?", ignoreCase = true) -> "Sounds good! Let's do it on UFERA."
                else -> "Got it — see you soon! ✨"
            }
            val reply = ChatMessage(
                id = "dm_reply_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversation.id,
                senderId = otherUid,
                senderName = otherName,
                text = replyText,
                messageType = ChatMessageType.TEXT.name,
                status = MessageDeliveryStatus.SENT.name,
                participantIds = conversation.participantIds,
                createdAt = Timestamp.now()
            )
            val latest = _messagesByConvo.value[conversation.id].orEmpty()
            _messagesByConvo.value = _messagesByConvo.value + (conversation.id to (latest + reply))
            val updatedList = (_conversations.value as? UiState.Success)?.data.orEmpty().map {
                if (it.id == conversation.id) {
                    it.copy(
                        lastMessageText = replyText,
                        lastMessageType = ChatMessageType.TEXT.name,
                        lastSenderId = otherUid,
                        unreadCountA = if (it.userAId == currentUserId) it.unreadCountA + 1L else it.unreadCountA,
                        unreadCountB = if (it.userBId == currentUserId) it.unreadCountB + 1L else it.unreadCountB,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }.sortedByDescending { it.updatedAt ?: it.createdAt }
            _conversations.value = UiState.Success(updatedList)
        }
    }

    private fun updateDemoMessageStatus(
        conversationId: String,
        messageId: String,
        status: MessageDeliveryStatus
    ) {
        val current = _messagesByConvo.value[conversationId].orEmpty()
        _messagesByConvo.value = _messagesByConvo.value + (
            conversationId to current.map {
                if (it.id == messageId) it.copy(status = status.name) else it
            }
        )
    }

    private fun setDemoRemoteTyping(conversationId: String, userId: String, typing: Boolean) {
        val list = (_conversations.value as? UiState.Success)?.data.orEmpty().map { convo ->
            if (convo.id == conversationId) {
                val updatedTyping = if (typing) {
                    (convo.typingUserIds + userId).distinct()
                } else {
                    convo.typingUserIds - userId
                }
                convo.copy(typingUserIds = updatedTyping)
            } else convo
        }
        _conversations.value = UiState.Success(list)
    }

    override fun markConversationRead(conversation: Conversation, messages: List<ChatMessage>) {
        val list = (_conversations.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == conversation.id) {
                if (it.userAId == currentUserId) it.copy(unreadCountA = 0L)
                else it.copy(unreadCountB = 0L)
            } else it
        }
        _conversations.value = UiState.Success(list)

        val currentMsgs = _messagesByConvo.value[conversation.id].orEmpty()
        val updatedMsgs = currentMsgs.map { msg ->
            if (msg.senderId != currentUserId && msg.parsedStatus() != MessageDeliveryStatus.READ) {
                msg.copy(status = MessageDeliveryStatus.READ.name)
            } else msg
        }
        _messagesByConvo.value = _messagesByConvo.value + (conversation.id to updatedMsgs)
    }

    override fun setTyping(conversationId: String, isTyping: Boolean) {
        setDemoRemoteTyping(conversationId, currentUserId, isTyping)
    }

    override fun markNotificationSeen(notificationId: String) {
        val list = (_notifications.value as? UiState.Success)?.data.orEmpty().map {
            if (it.id == notificationId) it.copy(seen = true) else it
        }
        _notifications.value = UiState.Success(list)
    }

    override fun markAllNotificationsSeen(items: List<NotificationItem>) {
        val list = (_notifications.value as? UiState.Success)?.data.orEmpty().map { it.copy(seen = true) }
        _notifications.value = UiState.Success(list)
        _events.tryEmit("All notifications read")
    }
}
