package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // 1. Community Posts
    fun observePublishedPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("moderationStatus", "published")
                .snapshots()
                .map { snap -> snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "posts")
                    }
                    throw error
                }
        )
    }

    suspend fun createPost(
        authorName: String,
        village: String,
        category: String,
        content: String,
        officialAnnouncement: Boolean = false,
        pinned: Boolean = false
    ): Result<Unit> {
        var docPath = "posts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("posts").document()
            docPath = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().take(100).ifEmpty { "Resident" },
                "village" to village.trim().take(80),
                "category" to category.trim().take(60),
                "content" to content.trim().take(2000),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "moderationStatus" to "published",
                "officialAnnouncement" to officialAnnouncement,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun likePost(post: CommunityPost): Result<Unit> {
        var docPath = "posts/${post.id}"
        return try {
            requireUserId()
            val docRef = db.collection("posts").document(post.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "likesCount" to (post.likesCount + 1L),
                    "commentsCount" to post.commentsCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var docPath = "posts/$postId"
        return try {
            requireUserId()
            val docRef = db.collection("posts").document(postId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .snapshots()
                .map { snap -> snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addComment(post: CommunityPost, authorName: String, text: String): Result<Unit> {
        var docPath = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val commentRef = db.collection("posts").document(post.id).collection("comments").document()
            docPath = commentRef.path
            val payload = mapOf(
                "postId" to post.id,
                "authorId" to uid,
                "authorName" to authorName.trim().take(100).ifEmpty { "Resident" },
                "text" to text.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
            commentRef.set(payload).await()
            if (!post.sampleRecord) {
                db.collection("posts").document(post.id).update(
                    mapOf(
                        "likesCount" to post.likesCount,
                        "commentsCount" to (post.commentsCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // 2. Text Chat Threads & Messages
    fun observeMyChatThreads(uid: String): Flow<List<ChatThread>> = flow {
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "chats")
                    }
                    throw error
                }
        )
    }

    fun observePublicGroupChats(): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chats")
                .whereEqualTo("publicGroup", true)
                .snapshots()
                .map { snap -> snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "chats")
                    }
                    throw error
                }
        )
    }

    suspend fun createChatThread(
        name: String,
        description: String,
        village: String,
        groupChat: Boolean,
        publicGroup: Boolean,
        creatorName: String
    ): Result<String> {
        var docPath = "chats"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("chats").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to name.trim().take(100),
                "description" to description.trim().take(300),
                "village" to village.trim().take(80),
                "groupChat" to groupChat,
                "publicGroup" to publicGroup,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "lastMessageText" to "Group created by $creatorName",
                "lastSenderName" to creatorName.trim().take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinPublicGroup(thread: ChatThread): Result<Unit> {
        var docPath = "chats/${thread.id}"
        return try {
            val uid = requireUserId()
            if (uid in thread.memberUids) return Result.success(Unit)
            val updatedMembers = (thread.memberUids + uid).distinct().take(50)
            val docRef = db.collection("chats").document(thread.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "name" to thread.name,
                    "description" to thread.description,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeThreadMessages(threadId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "chats/$threadId/messages"
        emitAll(
            db.collection("chats").document(threadId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendTextMessage(thread: ChatThread, senderName: String, text: String): Result<Unit> {
        var docPath = "chats/${thread.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty" }
            val msgRef = db.collection("chats").document(thread.id).collection("messages").document()
            docPath = msgRef.path
            val activeMembers = if (uid in thread.memberUids) thread.memberUids else (thread.memberUids + uid).take(50)
            val payload = mapOf(
                "threadId" to thread.id,
                "senderId" to uid,
                "senderName" to senderName.trim().take(100).ifEmpty { "Resident" },
                "memberUids" to activeMembers,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()
            db.collection("chats").document(thread.id).update(
                mapOf(
                    "lastMessageText" to cleanText.take(500),
                    "lastSenderName" to senderName.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // 3. Agriculture Mandi Prices, Notices, Services, Reports
    fun observeMandiPrices(village: String): Flow<List<MandiPrice>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("mandi_prices")
                .whereEqualTo("village", village)
                .snapshots()
                .map { snap -> snap.toObjects(MandiPrice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "mandi_prices")
                    }
                    throw error
                }
        )
    }

    suspend fun submitMandiPrice(
        contributorName: String,
        commodity: String,
        marketName: String,
        village: String,
        priceInr: Double,
        unit: String,
        sourceLabel: String
    ): Result<Unit> {
        var docPath = "mandi_prices"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("mandi_prices").document()
            docPath = docRef.path
            val payload = mapOf(
                "contributorId" to uid,
                "contributorName" to contributorName.trim().take(100),
                "commodity" to commodity.trim().take(80),
                "marketName" to marketName.trim().take(100),
                "village" to village.trim().take(80),
                "priceInr" to priceInr.coerceIn(1.0, 500000.0),
                "unit" to unit.trim().take(30),
                "sourceLabel" to sourceLabel.trim().take(120),
                "verifiedEntry" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeNotices(village: String): Flow<List<LocalNotice>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notices")
                .whereEqualTo("village", village)
                .snapshots()
                .map { snap -> snap.toObjects(LocalNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "notices")
                    }
                    throw error
                }
        )
    }

    suspend fun publishNotice(
        authorName: String,
        title: String,
        body: String,
        category: String,
        village: String,
        priority: String,
        expiryDateText: String
    ): Result<Unit> {
        var docPath = "notices"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("notices").document()
            docPath = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().take(100),
                "title" to title.trim().take(150),
                "body" to body.trim().take(2000),
                "category" to category.trim().take(60),
                "village" to village.trim().take(80),
                "priority" to priority,
                "expiryDateText" to expiryDateText.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeVerifiedServices(): Flow<List<ServiceListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("services")
                .whereEqualTo("verificationStatus", "verified")
                .snapshots()
                .map { snap -> snap.toObjects(ServiceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "services")
                    }
                    throw error
                }
        )
    }

    suspend fun submitServiceListing(
        name: String,
        category: String,
        description: String,
        village: String,
        address: String,
        publicPhone: String,
        openingHours: String,
        isAdminOrMod: Boolean
    ): Result<Unit> {
        var docPath = "services"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("services").document()
            docPath = docRef.path
            val payload = mapOf(
                "providerId" to uid,
                "name" to name.trim().take(100),
                "category" to category.trim().take(60),
                "description" to description.trim().take(500),
                "village" to village.trim().take(80),
                "address" to address.trim().take(300),
                "publicPhone" to publicPhone.trim().take(25),
                "contactConsent" to true,
                "openingHours" to openingHours.trim().take(100),
                "verificationStatus" to if (isAdminOrMod) "verified" else "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyReports(reporterId: String): Flow<List<IssueReport>> = flow {
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", reporterId)
                .snapshots()
                .map { snap -> snap.toObjects(IssueReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == reporterId) {
                        handleFirestoreError(ex, OperationType.LIST, "reports")
                    }
                    throw error
                }
        )
    }

    suspend fun submitReport(
        reporterName: String,
        reportType: String,
        targetType: String,
        targetId: String,
        category: String,
        village: String,
        description: String,
        locationText: String
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("reports").document()
            docPath = docRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to reporterName.trim().take(100),
                "reportType" to reportType,
                "targetType" to targetType.trim().take(60),
                "targetId" to targetId.trim().take(128),
                "category" to category.trim().take(60),
                "village" to village.trim().take(80),
                "description" to description.trim().take(1000),
                "locationText" to locationText.trim().take(200),
                "status" to "open",
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
