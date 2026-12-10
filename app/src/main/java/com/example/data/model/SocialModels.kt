package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReactionType(val emoji: String, val label: String) {
    LIKE("👍", "Like"),
    LOVE("❤️", "Love"),
    CARE("🤗", "Care"),
    HAHA("😂", "Haha"),
    WOW("😮", "Wow"),
    SAD("😢", "Sad"),
    ANGRY("😡", "Angry");

    companion object {
        fun fromRaw(raw: String?): ReactionType =
            entries.firstOrNull { it.name == raw } ?: LIKE
    }
}

enum class PostMediaType {
    NONE, PHOTO, REEL, BACKGROUND;

    companion object {
        fun fromRaw(raw: String?): PostMediaType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class PostVisibility(val label: String) {
    PUBLIC("Public"),
    FRIENDS("Friends"),
    ONLY_ME("Only Me");

    companion object {
        fun fromRaw(raw: String?): PostVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class FriendshipStatus {
    PENDING, ACCEPTED;

    companion object {
        fun fromRaw(raw: String?): FriendshipStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ListingStatus(val label: String) {
    AVAILABLE("Available"),
    PENDING("Pending"),
    SOLD("Sold");

    companion object {
        fun fromRaw(raw: String?): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class NotificationType {
    REACTION, COMMENT, FRIEND_REQUEST, FRIEND_ACCEPT, MESSAGE, SHARE;

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: REACTION
    }
}

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uid: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val name: String = "",
    val nameLowercase: String = "",
    val username: String = "",
    val bio: String = "",
    val darkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarRef: String = "",
    val coverRef: String = "",
    val workplace: String = "",
    val city: String = "",
    val relationship: String = "",
    val friendsCount: Long = 0L,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveUsername(): String {
        val explicit = username.trim().removePrefix("@").lowercase()
        if (explicit.isNotBlank()) return explicit
        val slug = displayName.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), ".")
            .trim('.')
        return slug.ifBlank { userId.take(12).lowercase() }
    }
}

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarRef: String = "",
    val content: String = "",
    val mediaRef: String? = null,
    val mediaType: String = PostMediaType.NONE.name,
    val bgGradientKey: String? = null,
    val feeling: String? = null,
    val locationTag: String? = null,
    val groupId: String? = null,
    val groupName: String? = null,
    val visibility: String = PostVisibility.PUBLIC.name,
    val reactionsCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMediaType(): PostMediaType = PostMediaType.fromRaw(mediaType)
    fun parsedVisibility(): PostVisibility = PostVisibility.fromRaw(visibility)
}

@Keep
@IgnoreExtraProperties
data class PostReaction(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val userName: String = "",
    val reactionType: String = ReactionType.LIKE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): ReactionType = ReactionType.fromRaw(reactionType)
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarRef: String = "",
    val text: String = "",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarRef: String = "",
    val caption: String = "",
    val mediaRef: String? = null,
    val bgColorKey: String = "ocean",
    val visibility: String = "PUBLIC",
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterAvatarRef: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val recipientAvatarRef: String = "",
    val participants: List<String> = emptyList(),
    val status: String = FriendshipStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): FriendshipStatus = FriendshipStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SocialGroup(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Community",
    val coverRef: String = "",
    val visibility: String = "PUBLIC",
    val membersCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMember(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userAvatarRef: String = "",
    val role: String = "MEMBER",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerAvatarRef: String = "",
    val title: String = "",
    val description: String = "",
    val priceUsd: Double = 0.0,
    val category: String = "Electronics",
    val condition: String = "Like New",
    val location: String = "",
    val imageRef: String? = null,
    val status: String = ListingStatus.AVAILABLE.name,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): ListingStatus = ListingStatus.fromRaw(status)
}

enum class ChatMessageType {
    TEXT, IMAGE, REACTION;

    companion object {
        fun fromRaw(raw: String?): ChatMessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class MessageDeliveryStatus(val label: String) {
    SENDING("Sending"),
    SENT("Sent"),
    DELIVERED("Delivered"),
    READ("Seen");

    companion object {
        fun fromRaw(raw: String?): MessageDeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: SENT
    }
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val userAId: String = "",
    val userAName: String = "",
    val userAAvatarRef: String = "",
    val userBId: String = "",
    val userBName: String = "",
    val userBAvatarRef: String = "",
    val lastMessageText: String = "",
    val lastMessageType: String = ChatMessageType.TEXT.name,
    val lastSenderId: String = "",
    val unreadCountA: Long = 0L,
    val unreadCountB: Long = 0L,
    val typingUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun unreadCountFor(uid: String): Int = when (uid) {
        userAId -> unreadCountA.toInt().coerceAtLeast(0)
        userBId -> unreadCountB.toInt().coerceAtLeast(0)
        else -> 0
    }

    fun otherUserId(uid: String): String = if (userAId == uid) userBId else userAId
    fun otherUserName(uid: String): String = if (userAId == uid) userBName else userAName
    fun otherUserAvatar(uid: String): String = if (userAId == uid) userBAvatarRef else userAAvatarRef
    fun isOtherTyping(uid: String): Boolean = typingUserIds.any { it != uid }
    fun parsedLastMessageType(): ChatMessageType = ChatMessageType.fromRaw(lastMessageType)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val mediaRef: String? = null,
    val attachmentName: String? = null,
    val messageType: String = ChatMessageType.TEXT.name,
    val status: String = MessageDeliveryStatus.SENT.name,
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun parsedMessageType(): ChatMessageType = ChatMessageType.fromRaw(messageType)
    fun parsedStatus(): MessageDeliveryStatus = MessageDeliveryStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorAvatarRef: String = "",
    val type: String = NotificationType.REACTION.name,
    val title: String = "",
    val targetId: String? = null,
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): NotificationType = NotificationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class SavedPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val authorName: String = "",
    val contentPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
