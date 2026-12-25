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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class ListingDraft(
    val title: String,
    val ffUid: String,
    val level: Long,
    val evoGunsCount: Long,
    val bundlesCount: Long,
    val diamondsCount: Long,
    val likesCount: Long,
    val kdRatio: Double,
    val primeHighlights: List<String>,
    val bindMethod: BindMethod,
    val priceAmount: Double,
    val currency: CurrencyCode,
    val description: String,
    val artTheme: ArtTheme,
)

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logAndRethrow(
        expectedUid: String,
        operation: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- PROFILE ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureAndUpsertProfile(
        displayName: String,
        email: String?,
        inGameUid: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanName = displayName.trim().take(60).ifBlank { "Trader" }
            val cleanUid = inGameUid.trim().take(20)
            val cleanEmail = email?.trim()?.take(120).orEmpty()

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "inGameUid" to cleanUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanEmail.isNotEmpty()) {
                    updateMap["email"] = cleanEmail
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "inGameUid" to cleanUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanEmail.isNotEmpty()) {
                    createMap["email"] = cleanEmail
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN ROLE ---

    fun observeIsAdmin(userId: String, authEmail: String?): Flow<Boolean> = flow {
        val emailMatch = authEmail?.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) == true
        if (emailMatch) {
            emit(true)
            return@flow
        }
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(false)
                }
        )
    }

    // --- LISTINGS ---

    fun observeAvailableListings(currentUserId: String): Flow<List<AccountListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("status", ListingStatus.AVAILABLE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AccountListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, path)
        )
    }

    fun observePendingListings(adminUserId: String): Flow<List<AccountListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("status", ListingStatus.PENDING_APPROVAL.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AccountListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(adminUserId, OperationType.LIST, path)
        )
    }

    fun observeMyListings(userId: String): Flow<List<AccountListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AccountListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun createListing(
        draft: ListingDraft,
        sellerName: String,
        isAdmin: Boolean,
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            validateDraft(draft)
            val safeSellerName = sellerName.trim().take(60).ifBlank { "Trader" }
            val initialStatus = if (isAdmin) ListingStatus.AVAILABLE else ListingStatus.PENDING_APPROVAL
            val docRef = db.collection("listings").document()
            docPath = docRef.path
            val payload = mapOf(
                "sellerId" to uid,
                "sellerName" to safeSellerName,
                "title" to draft.title.trim(),
                "ffUid" to draft.ffUid.trim(),
                "level" to draft.level,
                "evoGunsCount" to draft.evoGunsCount,
                "bundlesCount" to draft.bundlesCount,
                "diamondsCount" to draft.diamondsCount,
                "likesCount" to draft.likesCount,
                "kdRatio" to draft.kdRatio,
                "primeHighlights" to draft.primeHighlights.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8),
                "bindMethod" to draft.bindMethod.name,
                "priceAmount" to draft.priceAmount,
                "currency" to draft.currency.name,
                "description" to draft.description.trim().take(600),
                "artTheme" to draft.artTheme.name,
                "status" to initialStatus.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun adminReviewListing(
        listingId: String,
        newStatus: ListingStatus,
        adminNote: String,
    ): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("listings").document(listingId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resubmitListingForApproval(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            db.collection("listings").document(listingId)
                .update(
                    mapOf(
                        "status" to ListingStatus.PENDING_APPROVAL.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListing(
        listingId: String,
        draft: ListingDraft,
        sellerName: String,
    ): Result<Unit> {
        var docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            validateDraft(draft)
            val safeSellerName = sellerName.trim().take(60).ifBlank { "Trader" }
            val docRef = db.collection("listings").document(listingId)
            docPath = docRef.path
            val updatePayload = mapOf(
                "sellerName" to safeSellerName,
                "title" to draft.title.trim(),
                "ffUid" to draft.ffUid.trim(),
                "level" to draft.level,
                "evoGunsCount" to draft.evoGunsCount,
                "bundlesCount" to draft.bundlesCount,
                "diamondsCount" to draft.diamondsCount,
                "likesCount" to draft.likesCount,
                "kdRatio" to draft.kdRatio,
                "primeHighlights" to draft.primeHighlights.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8),
                "bindMethod" to draft.bindMethod.name,
                "priceAmount" to draft.priceAmount,
                "currency" to draft.currency.name,
                "description" to draft.description.trim().take(600),
                "artTheme" to draft.artTheme.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updatePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            db.collection("listings").document(listingId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- BOOKMARKS ---

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookmarkItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun toggleBookmark(listing: AccountListing, currentlyBookmarked: Boolean): Result<Boolean> {
        var docPath = "users/unauthenticated/bookmarks/${listing.id}"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID cannot be blank." }
            val ref = db.collection("users").document(uid)
                .collection("bookmarks").document(listing.id)
            docPath = ref.path
            if (currentlyBookmarked) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "listingId" to listing.id,
                    "title" to listing.title.take(80).ifBlank { "Free Fire ID" },
                    "priceAmount" to listing.priceAmount.coerceIn(0.01, 1_000_000.0),
                    "currency" to listing.parsedCurrency.name,
                    "artTheme" to listing.parsedArt.name,
                    "level" to listing.level.coerceIn(1L, 100L),
                    "sellerName" to listing.sellerName.take(60).ifBlank { "Trader" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(listingId: String): Result<Unit> {
        var docPath = "users/unauthenticated/bookmarks/$listingId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("bookmarks").document(listingId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- OFFERS ---

    fun observeAllOffers(userId: String): Flow<Pair<List<PurchaseOffer>, List<PurchaseOffer>>> {
        val sentFlow = db.collection("offers")
            .whereEqualTo("buyerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PurchaseOffer::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrow(userId, OperationType.LIST, "offers")

        val receivedFlow = db.collection("offers")
            .whereEqualTo("sellerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PurchaseOffer::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrow(userId, OperationType.LIST, "offers")

        return combine(sentFlow, receivedFlow) { sent, received -> sent to received }
    }

    suspend fun submitOffer(
        listing: AccountListing,
        buyerName: String,
        offerAmount: Double,
        message: String,
    ): Result<Unit> {
        var docPath = "offers"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID cannot be blank." }
            require(listing.sellerId != uid) { "You cannot make an offer on your own listing." }
            require(offerAmount > 0.0 && offerAmount <= 1_000_000.0) { "Offer amount must be between 0 and 1,000,000." }
            val safeBuyerName = buyerName.trim().take(60).ifBlank { "Buyer" }
            val docRef = db.collection("offers").document()
            docPath = docRef.path
            val payload = mapOf(
                "listingId" to listing.id,
                "listingTitle" to listing.title.take(80).ifBlank { "Free Fire ID" },
                "listingArtTheme" to listing.parsedArt.name,
                "buyerId" to uid,
                "buyerName" to safeBuyerName,
                "sellerId" to listing.sellerId,
                "sellerName" to listing.sellerName.take(60).ifBlank { "Seller" },
                "offerAmount" to offerAmount,
                "currency" to listing.parsedCurrency.name,
                "message" to message.trim().take(300),
                "status" to OfferStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateOfferStatus(offerId: String, newStatus: OfferStatus): Result<Unit> {
        val docPath = "offers/$offerId"
        return try {
            requireUserId()
            require(offerId.isNotBlank()) { "Offer ID cannot be blank." }
            db.collection("offers").document(offerId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN CHAT THREADS & MESSAGES ---

    fun observeMyChatThreads(userId: String): Flow<List<ChatThread>> = flow {
        val path = "chatThreads"
        emitAll(
            db.collection("chatThreads")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllChatThreadsForAdmin(adminUserId: String): Flow<List<ChatThread>> = flow {
        val path = "chatThreads"
        emitAll(
            db.collection("chatThreads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(adminUserId, OperationType.LIST, path)
        )
    }

    fun observeChatMessages(
        threadId: String,
        currentUserId: String,
        isAdmin: Boolean,
    ): Flow<List<ChatMessage>> = flow {
        val path = "chatThreads/$threadId/messages"
        val query = if (isAdmin) {
            db.collection("chatThreads").document(threadId).collection("messages")
        } else {
            db.collection("chatThreads").document(threadId).collection("messages")
                .whereEqualTo("threadUserId", currentUserId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(currentUserId, OperationType.LIST, path)
        )
    }

    suspend fun openOrCreateChatThread(
        participantUserId: String,
        participantName: String,
        userRole: ChatUserRole,
        listingId: String,
        listingTitle: String,
        senderIsAdmin: Boolean,
    ): Result<ChatThread> {
        val threadId = buildChatThreadId(participantUserId, listingId)
        val docPath = "chatThreads/$threadId"
        var opType = OperationType.GET
        return try {
            val uid = requireUserId()
            val ref = db.collection("chatThreads").document(threadId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    ChatThread::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            opType = OperationType.CREATE
            val safeName = participantName.trim().take(60).ifBlank { "Trader" }
            val safeListingTitle = listingTitle.trim().take(80).ifBlank { "Store Support" }
            val senderRole = if (senderIsAdmin) ChatSenderRole.ADMIN else ChatSenderRole.USER
            val payload = mapOf(
                "userId" to participantUserId,
                "userName" to safeName,
                "userRole" to userRole.name,
                "listingId" to listingId.take(128),
                "listingTitle" to safeListingTitle,
                "lastMessage" to "",
                "lastSenderId" to uid,
                "lastSenderRole" to senderRole.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(
                ChatThread(
                    id = threadId,
                    userId = participantUserId,
                    userName = safeName,
                    userRole = userRole.name,
                    listingId = listingId.take(128),
                    listingTitle = safeListingTitle,
                    lastMessage = "",
                    lastSenderId = uid,
                    lastSenderRole = senderRole.name,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        thread: ChatThread,
        senderName: String,
        senderIsAdmin: Boolean,
        text: String,
    ): Result<Unit> {
        val cleanText = text.trim()
        val threadPath = "chatThreads/${thread.id}"
        return try {
            val uid = requireUserId()
            require(thread.id.isNotBlank()) { "Chat thread ID cannot be blank." }
            require(cleanText.length in 1..1000) { "Message must be between 1 and 1,000 characters." }
            val senderRole = if (senderIsAdmin) ChatSenderRole.ADMIN else ChatSenderRole.USER
            val safeSenderName = if (senderIsAdmin) "Lhex Admin" else senderName.trim().take(60).ifBlank { "Trader" }
            val threadRef = db.collection("chatThreads").document(thread.id)
            val msgRef = threadRef.collection("messages").document()

            val msgPayload = mapOf(
                "threadUserId" to thread.userId,
                "senderId" to uid,
                "senderName" to safeSenderName,
                "senderRole" to senderRole.name,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val previewPayload = mutableMapOf<String, Any>(
                "lastMessage" to cleanText.take(300),
                "lastSenderId" to uid,
                "lastSenderRole" to senderRole.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!senderIsAdmin && senderName.isNotBlank()) {
                previewPayload["userName"] = senderName.trim().take(60)
            }
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(threadRef, previewPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$threadPath/messages")
            Result.failure(e)
        }
    }

    private fun validateDraft(draft: ListingDraft) {
        val title = draft.title.trim()
        require(title.length in 3..80) { "Title must be 3 to 80 characters." }
        val uid = draft.ffUid.trim()
        require(uid.matches(Regex("^[a-zA-Z0-9]{5,16}$"))) { "FF UID must be 5 to 16 letters or digits." }
        require(draft.level in 1L..100L) { "Level must be between 1 and 100." }
        require(draft.evoGunsCount in 0L..100L) { "Evo guns count must be 0 to 100." }
        require(draft.bundlesCount in 0L..1000L) { "Bundles count must be 0 to 1,000." }
        require(draft.diamondsCount in 0L..1_000_000L) { "Diamonds must be 0 to 1,000,000." }
        require(draft.likesCount in 0L..10_000_000L) { "Likes must be 0 to 10,000,000." }
        require(draft.kdRatio in 0.0..50.0) { "K/D ratio must be 0 to 50." }
        require(draft.priceAmount > 0.0 && draft.priceAmount <= 1_000_000.0) { "Price must be greater than 0." }
        require(draft.description.trim().length <= 600) { "Description must be under 600 characters." }
    }
}
