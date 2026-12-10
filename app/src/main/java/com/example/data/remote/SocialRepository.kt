package com.example.data.remote

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.wrapFirestoreErrors(
        op: OperationType,
        path: String,
        uid: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- User Bootstrap & Profile ---
    suspend fun syncUserSessionAndNeedsProfileSetup(user: FirebaseUser): Result<Boolean> {
        val uid = user.uid
        return try {
            val phone = (user.phoneNumber ?: "").trim().take(32)
            val email = (user.email ?: "").trim().take(160)
            val providerName = (user.displayName ?: "").trim().take(80)

            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()

            if (!privateSnap.exists()) {
                val initialName = if (phone.isBlank() && providerName.isNotBlank()) providerName else ""
                val initialLower = initialName.lowercase()
                val initialUsername = if (initialName.isNotBlank()) {
                    (user.email?.substringBefore("@") ?: initialName)
                        .trim()
                        .lowercase()
                        .replace(Regex("[^a-z0-9._]"), ".")
                        .trim('.')
                        .take(40)
                        .ifBlank { uid.take(12).lowercase() }
                } else {
                    ""
                }
                val initialBio = if (initialName.isNotBlank()) "Sharing moments on UFERA" else ""

                val payload = mapOf(
                    "userId" to uid,
                    "uid" to uid,
                    "phoneNumber" to phone,
                    "email" to email,
                    "name" to initialName,
                    "nameLowercase" to initialLower,
                    "username" to initialUsername,
                    "bio" to initialBio,
                    "darkTheme" to false,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(payload).await()

                if (initialName.isNotBlank() && !publicSnap.exists()) {
                    createDefaultPublicProfile(
                        uid = uid,
                        displayName = initialName,
                        username = initialUsername,
                        bio = initialBio,
                        avatarRef = (user.photoUrl?.toString() ?: "").take(65536)
                    )
                }
                return Result.success(initialName.isBlank())
            }

            // Existing users/{uid} document: ensure uid and phoneNumber are saved
            val updates = mutableMapOf<String, Any>(
                "uid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank() && privateSnap.getString("phoneNumber").orEmpty() != phone) {
                updates["phoneNumber"] = phone
            }
            if (email.isNotBlank() && privateSnap.getString("email").orEmpty().isBlank()) {
                updates["email"] = email
            }

            var storedName = privateSnap.getString("name").orEmpty().trim()
            val storedUsername = privateSnap.getString("username").orEmpty().trim()
            val storedBio = privateSnap.getString("bio").orEmpty().trim()

            // Preserve compatibility if an older non-phone profile already had displayName in public_profiles
            if (storedName.isBlank() && phone.isBlank() && publicSnap.exists()) {
                val legacyName = publicSnap.getString("displayName").orEmpty().trim().take(80)
                if (legacyName.isNotBlank()) {
                    storedName = legacyName
                    updates["name"] = legacyName
                    updates["nameLowercase"] = legacyName.lowercase()
                }
            }

            privateRef.update(updates).await()

            if (storedName.isNotBlank() && !publicSnap.exists()) {
                val fallbackUsername = storedUsername.ifBlank {
                    storedName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').take(40)
                        .ifBlank { uid.take(12).lowercase() }
                }
                createDefaultPublicProfile(
                    uid = uid,
                    displayName = storedName,
                    username = fallbackUsername,
                    bio = storedBio.ifBlank { "Sharing moments on UFERA" },
                    avatarRef = (user.photoUrl?.toString() ?: "").take(65536)
                )
            }

            Result.success(storedName.isBlank())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun createDefaultPublicProfile(
        uid: String,
        displayName: String,
        username: String,
        bio: String,
        avatarRef: String
    ) {
        val payload = mapOf(
            "userId" to uid,
            "displayName" to displayName.take(80),
            "username" to username.take(40),
            "bio" to bio.take(300),
            "avatarRef" to avatarRef.take(65536),
            "coverRef" to "drawable:img_default_cover",
            "workplace" to "",
            "city" to "",
            "relationship" to "",
            "friendsCount" to 0L,
            "discoverable" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("public_profiles").document(uid).set(payload).await()
    }

    suspend fun completeProfileSetup(
        name: String,
        username: String,
        bio: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in"))
        return try {
            val user = auth.currentUser
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Name cannot be empty" }
            val cleanNameLower = cleanName.lowercase().take(80)
            val cleanUsername = username.trim().removePrefix("@").lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
                .take(40)
                .ifBlank {
                    cleanNameLower.replace(Regex("[^a-z0-9]+"), ".").trim('.').take(40)
                        .ifBlank { uid.take(12).lowercase() }
                }
            val cleanBio = bio.trim().take(300)
            val phone = (user?.phoneNumber ?: "").trim().take(32)
            val email = (user?.email ?: "").trim().take(160)

            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            if (privateSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "uid" to uid,
                    "name" to cleanName,
                    "nameLowercase" to cleanNameLower,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (phone.isNotBlank()) updates["phoneNumber"] = phone
                privateRef.update(updates).await()
            } else {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "uid" to uid,
                        "phoneNumber" to phone,
                        "email" to email,
                        "name" to cleanName,
                        "nameLowercase" to cleanNameLower,
                        "username" to cleanUsername,
                        "bio" to cleanBio,
                        "darkTheme" to false,
                        "notificationsEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            if (publicSnap.exists()) {
                publicRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "username" to cleanUsername,
                        "bio" to cleanBio,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                createDefaultPublicProfile(
                    uid = uid,
                    displayName = cleanName,
                    username = cleanUsername,
                    bio = cleanBio,
                    avatarRef = (user?.photoUrl?.toString() ?: "").take(65536)
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observePublicProfile(userId: String): Flow<PublicProfile?> = flow {
        val uid = requireUserId()
        val path = "public_profiles/$userId"
        emitAll(
            db.collection("public_profiles").document(userId)
                .snapshots()
                .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeDiscoverableProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("discoverable", true)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun updatePublicProfile(
        displayName: String,
        bio: String,
        workplace: String,
        city: String,
        relationship: String,
        avatarRef: String?,
        coverRef: String?,
        username: String = ""
    ): Result<Unit> {
        var path = "public_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
            val cleanBio = bio.trim().take(300)
            val cleanUsername = username.trim().removePrefix("@").lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
                .take(40)

            val ref = db.collection("public_profiles").document(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to cleanBio,
                "workplace" to workplace.trim().take(100),
                "city" to city.trim().take(100),
                "relationship" to relationship.trim().take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUsername.isNotBlank()) {
                updates["username"] = cleanUsername
            }
            if (!avatarRef.isNullOrBlank()) {
                updates["avatarRef"] = avatarRef.take(65536)
            }
            if (!coverRef.isNullOrBlank()) {
                updates["coverRef"] = coverRef.take(65536)
            }
            ref.update(updates).await()

            val privateRef = db.collection("users").document(uid)
            if (privateRef.get().await().exists()) {
                val userUpdates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "nameLowercase" to cleanName.lowercase().take(80),
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUsername.isNotBlank()) {
                    userUpdates["username"] = cleanUsername
                }
                privateRef.update(userUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Posts & Feed ---
    fun observePublicFeed(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", PostVisibility.PUBLIC.name)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeUserPosts(targetUserId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        val query = if (targetUserId == uid) {
            db.collection("posts").whereEqualTo("authorId", uid).limit(60)
        } else {
            db.collection("posts")
                .whereEqualTo("visibility", PostVisibility.PUBLIC.name)
                .limit(80)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.authorId == targetUserId }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun createPost(
        myProfile: PublicProfile,
        content: String,
        mediaRef: String?,
        mediaType: PostMediaType,
        bgGradientKey: String?,
        feeling: String?,
        locationTag: String?,
        groupId: String?,
        groupName: String?,
        visibility: PostVisibility
    ): Result<Unit> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim().take(2000)
            require(cleanContent.isNotEmpty() || !mediaRef.isNullOrBlank()) {
                "Post must contain text or media"
            }
            val docRef = db.collection("posts").document()
            path = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to myProfile.displayName.ifBlank { "CircleBook User" }.take(80),
                "authorAvatarRef" to myProfile.avatarRef.take(65536),
                "content" to cleanContent,
                "mediaRef" to mediaRef?.takeIf { it.isNotBlank() }?.take(65536),
                "mediaType" to mediaType.name,
                "bgGradientKey" to bgGradientKey?.takeIf { it.isNotBlank() }?.take(32),
                "feeling" to feeling?.trim()?.takeIf { it.isNotBlank() }?.take(60),
                "locationTag" to locationTag?.trim()?.takeIf { it.isNotBlank() }?.take(100),
                "groupId" to groupId?.takeIf { it.isNotBlank() }?.take(128),
                "groupName" to groupName?.takeIf { it.isNotBlank() }?.take(100),
                "visibility" to visibility.name,
                "reactionsCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var path = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            val ref = db.collection("posts").document(postId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sharePost(post: Post, myProfile: PublicProfile): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val sharedText = buildString {
                append("Shared from ${post.authorName}")
                if (post.content.isNotBlank()) {
                    append(":\n\"")
                    append(post.content.take(1500))
                    append("\"")
                }
            }.take(2000)

            val newPostRef = db.collection("posts").document()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to myProfile.displayName.ifBlank { "CircleBook User" }.take(80),
                "authorAvatarRef" to myProfile.avatarRef.take(65536),
                "content" to sharedText,
                "mediaRef" to post.mediaRef?.takeIf { it.isNotBlank() }?.take(65536),
                "mediaType" to if (!post.mediaRef.isNullOrBlank()) PostMediaType.PHOTO.name else PostMediaType.NONE.name,
                "visibility" to PostVisibility.PUBLIC.name,
                "reactionsCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            newPostRef.set(payload).await()

            val origRef = db.collection("posts").document(post.id)
            path = origRef.path
            origRef.update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (post.authorId != uid) {
                createNotification(
                    recipientId = post.authorId,
                    myProfile = myProfile,
                    type = NotificationType.SHARE,
                    title = "${myProfile.displayName} shared your post",
                    targetId = post.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Reactions & Comments ---
    fun observeReactions(postId: String): Flow<List<PostReaction>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/reactions"
        emitAll(
            db.collection("posts").document(postId).collection("reactions")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostReaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun toggleReaction(
        post: Post,
        reactionType: ReactionType,
        myProfile: PublicProfile
    ): Result<Unit> {
        var path = "posts/${post.id}/reactions"
        return try {
            val uid = requireUserId()
            val reactionRef = db.collection("posts").document(post.id)
                .collection("reactions").document(uid)
            path = reactionRef.path
            val existingSnap = reactionRef.get().await()
            val postRef = db.collection("posts").document(post.id)

            if (existingSnap.exists()) {
                val existingType = existingSnap.getString("reactionType")
                if (existingType == reactionType.name) {
                    reactionRef.delete().await()
                    if (post.reactionsCount > 0L) {
                        postRef.update(
                            mapOf(
                                "reactionsCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } else {
                    reactionRef.update(
                        mapOf(
                            "reactionType" to reactionType.name,
                            "userName" to myProfile.displayName.ifBlank { "User" }.take(80),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                reactionRef.set(
                    mapOf(
                        "postId" to post.id,
                        "userId" to uid,
                        "userName" to myProfile.displayName.ifBlank { "User" }.take(80),
                        "reactionType" to reactionType.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                postRef.update(
                    mapOf(
                        "reactionsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (post.authorId != uid) {
                    createNotification(
                        recipientId = post.authorId,
                        myProfile = myProfile,
                        type = NotificationType.REACTION,
                        title = "${myProfile.displayName} reacted ${reactionType.emoji} to your post",
                        targetId = post.id
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun addComment(
        post: Post,
        text: String,
        myProfile: PublicProfile
    ): Result<Unit> {
        var path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            val commentRef = db.collection("posts").document(post.id)
                .collection("comments").document()
            path = commentRef.path
            commentRef.set(
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to myProfile.displayName.ifBlank { "User" }.take(80),
                    "authorAvatarRef" to myProfile.avatarRef.take(65536),
                    "text" to cleanText,
                    "likesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (post.authorId != uid) {
                createNotification(
                    recipientId = post.authorId,
                    myProfile = myProfile,
                    type = NotificationType.COMMENT,
                    title = "${myProfile.displayName} commented: \"${cleanText.take(40)}\"",
                    targetId = post.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Stories ---
    fun observeStories(): Flow<List<Story>> = flow {
        val uid = requireUserId()
        val path = "stories"
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun createStory(
        myProfile: PublicProfile,
        caption: String,
        mediaRef: String?,
        bgColorKey: String
    ): Result<Unit> {
        var path = "stories"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(300)
            require(cleanCaption.isNotEmpty() || !mediaRef.isNullOrBlank()) {
                "Story needs a caption or photo"
            }
            val docRef = db.collection("stories").document()
            path = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to myProfile.displayName.ifBlank { "User" }.take(80),
                "authorAvatarRef" to myProfile.avatarRef.take(65536),
                "caption" to cleanCaption,
                "mediaRef" to mediaRef?.takeIf { it.isNotBlank() }?.take(65536),
                "bgColorKey" to bgColorKey.ifBlank { "ocean" }.take(32),
                "visibility" to "PUBLIC",
                "viewsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).update(
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Friendships ---
    fun friendshipDocId(uidA: String, uidB: String): String =
        if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

    fun observeFriendships(userId: String): Flow<List<Friendship>> = flow {
        val uid = requireUserId()
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("participants", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun sendFriendRequest(
        target: PublicProfile,
        myProfile: PublicProfile
    ): Result<Unit> {
        val uid = requireUserId()
        val docId = friendshipDocId(uid, target.userId)
        val path = "friendships/$docId"
        return try {
            require(target.userId != uid)
            val ref = db.collection("friendships").document(docId)
            if (ref.get().await().exists()) return Result.success(Unit)
            val participants = listOf(uid, target.userId).sorted()
            ref.set(
                mapOf(
                    "requesterId" to uid,
                    "requesterName" to myProfile.displayName.ifBlank { "User" }.take(80),
                    "requesterAvatarRef" to myProfile.avatarRef.take(65536),
                    "recipientId" to target.userId,
                    "recipientName" to target.displayName.ifBlank { "User" }.take(80),
                    "recipientAvatarRef" to target.avatarRef.take(65536),
                    "participants" to participants,
                    "status" to FriendshipStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotification(
                recipientId = target.userId,
                myProfile = myProfile,
                type = NotificationType.FRIEND_REQUEST,
                title = "${myProfile.displayName} sent you a friend request",
                targetId = uid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        friendship: Friendship,
        myProfile: PublicProfile
    ): Result<Unit> {
        val path = "friendships/${friendship.id}"
        return try {
            val uid = requireUserId()
            require(friendship.recipientId == uid)
            db.collection("friendships").document(friendship.id).update(
                mapOf(
                    "status" to FriendshipStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "friendsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_profiles").document(friendship.requesterId).update(
                mapOf(
                    "friendsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotification(
                recipientId = friendship.requesterId,
                myProfile = myProfile,
                type = NotificationType.FRIEND_ACCEPT,
                title = "${myProfile.displayName} accepted your friend request",
                targetId = uid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(friendship: Friendship): Result<Unit> {
        val path = "friendships/${friendship.id}"
        return try {
            requireUserId()
            db.collection("friendships").document(friendship.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Groups ---
    fun observeGroups(): Flow<List<SocialGroup>> = flow {
        val uid = requireUserId()
        val path = "groups"
        emitAll(
            db.collection("groups")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.membersCount }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeGroupMembers(groupId: String): Flow<List<GroupMember>> = flow {
        val uid = requireUserId()
        val path = "groups/$groupId/members"
        emitAll(
            db.collection("groups").document(groupId).collection("members")
                .whereEqualTo("groupId", groupId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun createGroup(
        myProfile: PublicProfile,
        name: String,
        description: String,
        category: String,
        coverRef: String?
    ): Result<String> {
        var path = "groups"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.length >= 2) { "Group name must be at least 2 characters" }
            val groupRef = db.collection("groups").document()
            path = groupRef.path
            groupRef.set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to myProfile.displayName.ifBlank { "User" }.take(80),
                    "name" to cleanName,
                    "description" to description.trim().take(500),
                    "category" to category.trim().ifBlank { "Community" }.take(40),
                    "coverRef" to (coverRef?.takeIf { it.isNotBlank() } ?: "drawable:img_default_cover").take(65536),
                    "visibility" to "PUBLIC",
                    "membersCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            groupRef.collection("members").document(uid).set(
                mapOf(
                    "groupId" to groupRef.id,
                    "userId" to uid,
                    "userName" to myProfile.displayName.ifBlank { "User" }.take(80),
                    "userAvatarRef" to myProfile.avatarRef.take(65536),
                    "role" to "ADMIN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(groupRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroup(group: SocialGroup, myProfile: PublicProfile): Result<Unit> {
        val uid = requireUserId()
        val path = "groups/${group.id}/members/$uid"
        return try {
            val memberRef = db.collection("groups").document(group.id)
                .collection("members").document(uid)
            if (memberRef.get().await().exists()) return Result.success(Unit)
            memberRef.set(
                mapOf(
                    "groupId" to group.id,
                    "userId" to uid,
                    "userName" to myProfile.displayName.ifBlank { "User" }.take(80),
                    "userAvatarRef" to myProfile.avatarRef.take(65536),
                    "role" to "MEMBER",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("groups").document(group.id).update(
                mapOf(
                    "membersCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(group: SocialGroup): Result<Unit> {
        val uid = requireUserId()
        val path = "groups/${group.id}/members/$uid"
        return try {
            val memberRef = db.collection("groups").document(group.id)
                .collection("members").document(uid)
            if (!memberRef.get().await().exists()) return Result.success(Unit)
            memberRef.delete().await()
            if (group.membersCount > 0L) {
                db.collection("groups").document(group.id).update(
                    mapOf(
                        "membersCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Marketplace ---
    fun observeMarketplaceListings(): Flow<List<MarketplaceListing>> = flow {
        val uid = requireUserId()
        val path = "marketplace_listings"
        emitAll(
            db.collection("marketplace_listings")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun createListing(
        myProfile: PublicProfile,
        title: String,
        description: String,
        priceUsd: Double,
        category: String,
        condition: String,
        location: String,
        imageRef: String?
    ): Result<Unit> {
        var path = "marketplace_listings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters" }
            require(priceUsd >= 0.0) { "Price must be zero or positive" }
            val docRef = db.collection("marketplace_listings").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "sellerId" to uid,
                    "sellerName" to myProfile.displayName.ifBlank { "Seller" }.take(80),
                    "sellerAvatarRef" to myProfile.avatarRef.take(65536),
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "priceUsd" to priceUsd,
                    "category" to category.trim().ifBlank { "Electronics" }.take(40),
                    "condition" to condition.trim().ifBlank { "Like New" }.take(40),
                    "location" to location.trim().ifBlank { "Nearby" }.take(80),
                    "imageRef" to (imageRef?.takeIf { it.isNotBlank() } ?: "drawable:img_market_showcase").take(65536),
                    "status" to ListingStatus.AVAILABLE.name,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markListingSold(listingId: String): Result<Unit> {
        val path = "marketplace_listings/$listingId"
        return try {
            requireUserId()
            db.collection("marketplace_listings").document(listingId).update(
                mapOf(
                    "status" to ListingStatus.SOLD.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "marketplace_listings/$listingId"
        return try {
            requireUserId()
            db.collection("marketplace_listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Messenger (Conversations & Messages) ---
    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun getOrCreateConversation(
        otherProfile: PublicProfile,
        myProfile: PublicProfile,
        initialMessage: String = ""
    ): Result<String> {
        val uid = requireUserId()
        val convoId = friendshipDocId(uid, otherProfile.userId)
        val path = "conversations/$convoId"
        return try {
            require(otherProfile.userId != uid)
            val convoRef = db.collection("conversations").document(convoId)
            val snap = convoRef.get().await()
            if (!snap.exists()) {
                val sorted = listOf(myProfile, otherProfile).sortedBy { it.userId }
                val a = sorted[0]
                val b = sorted[1]
                val hasInitial = initialMessage.isNotBlank()
                val unreadA = if (hasInitial && a.userId != uid) 1L else 0L
                val unreadB = if (hasInitial && b.userId != uid) 1L else 0L
                convoRef.set(
                    mapOf(
                        "participantIds" to listOf(a.userId, b.userId),
                        "userAId" to a.userId,
                        "userAName" to a.displayName.ifBlank { "User" }.take(80),
                        "userAAvatarRef" to a.avatarRef.take(65536),
                        "userBId" to b.userId,
                        "userBName" to b.displayName.ifBlank { "User" }.take(80),
                        "userBAvatarRef" to b.avatarRef.take(65536),
                        "lastMessageText" to initialMessage.trim().take(500),
                        "lastMessageType" to ChatMessageType.TEXT.name,
                        "lastSenderId" to uid,
                        "unreadCountA" to unreadA,
                        "unreadCountB" to unreadB,
                        "typingUserIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (hasInitial) {
                    convoRef.collection("messages").document().set(
                        mapOf(
                            "conversationId" to convoId,
                            "senderId" to uid,
                            "senderName" to myProfile.displayName.ifBlank { "User" }.take(80),
                            "text" to initialMessage.trim().take(1000),
                            "messageType" to ChatMessageType.TEXT.name,
                            "status" to MessageDeliveryStatus.SENT.name,
                            "participantIds" to listOf(a.userId, b.userId),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(convoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        text: String,
        myProfile: PublicProfile,
        mediaRef: String? = null,
        attachmentName: String? = null,
        messageType: ChatMessageType = ChatMessageType.TEXT
    ): Result<Unit> {
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            val cleanMedia = mediaRef?.takeIf { it.isNotBlank() }?.take(65536)
            val cleanAttachment = attachmentName?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            require(cleanText.isNotEmpty() || cleanMedia != null) { "Message cannot be empty" }

            val resolvedType = when {
                cleanMedia != null && messageType == ChatMessageType.TEXT -> ChatMessageType.IMAGE
                else -> messageType
            }

            val convoRef = db.collection("conversations").document(conversation.id)
            val messagePayload = mapOf(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderName" to myProfile.displayName.ifBlank { "User" }.take(80),
                "text" to cleanText,
                "mediaRef" to cleanMedia,
                "attachmentName" to cleanAttachment,
                "messageType" to resolvedType.name,
                "status" to MessageDeliveryStatus.SENT.name,
                "participantIds" to conversation.participantIds,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            convoRef.collection("messages").document().set(messagePayload).await()

            val preview = cleanText.ifBlank { "📷 Sent a photo" }.take(500)
            val convoUpdates = mutableMapOf<String, Any>(
                "lastMessageText" to preview,
                "lastMessageType" to resolvedType.name,
                "lastSenderId" to uid,
                "typingUserIds" to FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (uid == conversation.userAId) {
                convoUpdates["unreadCountB"] = FieldValue.increment(1L)
                convoUpdates["unreadCountA"] = 0L
            } else if (uid == conversation.userBId) {
                convoUpdates["unreadCountA"] = FieldValue.increment(1L)
                convoUpdates["unreadCountB"] = 0L
            }
            convoRef.update(convoUpdates).await()

            val recipientId = conversation.participantIds.firstOrNull { it != uid }
            if (recipientId != null) {
                createNotification(
                    recipientId = recipientId,
                    myProfile = myProfile,
                    type = NotificationType.MESSAGE,
                    title = "${myProfile.displayName}: ${preview.take(50)}",
                    targetId = conversation.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(
        conversation: Conversation,
        messages: List<ChatMessage>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            val myUnread = conversation.unreadCountFor(uid)
            if (myUnread > 0) {
                val field = if (uid == conversation.userAId) "unreadCountA" else "unreadCountB"
                db.collection("conversations").document(conversation.id).update(
                    mapOf(
                        field to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val unreadIncoming = messages.filter {
                it.senderId != uid && it.parsedStatus() != MessageDeliveryStatus.READ && it.id.isNotBlank()
            }
            unreadIncoming.forEach { msg ->
                runCatching {
                    db.collection("conversations").document(conversation.id)
                        .collection("messages").document(msg.id)
                        .update("status", MessageDeliveryStatus.READ.name)
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTyping(conversationId: String, isTyping: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "conversations/$conversationId"
        return try {
            val update = if (isTyping) {
                FieldValue.arrayUnion(uid)
            } else {
                FieldValue.arrayRemove(uid)
            }
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "typingUserIds" to update,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Notifications & Saved Posts ---
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    private suspend fun createNotification(
        recipientId: String,
        myProfile: PublicProfile,
        type: NotificationType,
        title: String,
        targetId: String?
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (recipientId == uid) return
        val notifRef = db.collection("users").document(recipientId)
            .collection("notifications").document()
        val payload = mapOf(
            "recipientId" to recipientId,
            "actorId" to uid,
            "actorName" to myProfile.displayName.ifBlank { "User" }.take(80),
            "actorAvatarRef" to myProfile.avatarRef.take(65536),
            "type" to type.name,
            "title" to title.take(200),
            "targetId" to targetId?.take(128),
            "seen" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        runCatching { notifRef.set(payload).await() }
    }

    suspend fun markNotificationSeen(notificationId: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "seen" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsSeen(items: List<NotificationItem>): Result<Unit> {
        val uid = requireUserId()
        return try {
            items.filter { !it.seen }.forEach { item ->
                db.collection("users").document(uid)
                    .collection("notifications").document(item.id)
                    .update(
                        mapOf(
                            "seen" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    fun observeSavedPosts(userId: String): Flow<List<SavedPost>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/saved_posts"
        emitAll(
            db.collection("users").document(userId).collection("saved_posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun toggleSavePost(post: Post, isCurrentlySaved: Boolean): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/saved_posts/${post.id}"
        return try {
            val ref = db.collection("users").document(uid)
                .collection("saved_posts").document(post.id)
            if (isCurrentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "authorName" to post.authorName.ifBlank { "User" }.take(80),
                        "contentPreview" to post.content.take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
