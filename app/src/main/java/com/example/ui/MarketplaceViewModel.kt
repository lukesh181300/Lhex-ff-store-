package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountListing
import com.example.data.BookmarkItem
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatUserRole
import com.example.data.ListingDraft
import com.example.data.ListingStatus
import com.example.data.MarketplaceRepository
import com.example.data.OfferStatus
import com.example.data.PurchaseOffer
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ListingSort(val label: String) {
    NEWEST("Newest"),
    PRICE_LOW("Price: Low"),
    PRICE_HIGH("Price: High"),
    HIGHEST_LEVEL("Top Level"),
}

data class ExploreFilterState(
    val query: String = "",
    val sort: ListingSort = ListingSort.NEWEST,
    val onlySaved: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    val currentUserId: String,
    private val authDisplayName: String,
    private val authEmail: String?,
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error in $tag", root)
                emit(UiState.Error(friendlyErrorMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId, authEmail)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = authEmail?.equals(com.example.data.ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) == true,
        )

    val availableListings: StateFlow<UiState<List<AccountListing>>> =
        repository.observeAvailableListings(currentUserId)
            .toUiStateFlow("availableListings", "Unable to load marketplace listings.")

    val pendingListings: StateFlow<UiState<List<AccountListing>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observePendingListings(currentUserId)
            else flowOf(emptyList())
        }.toUiStateFlow("pendingListings", "Unable to load pending approvals.")

    val myListings: StateFlow<UiState<List<AccountListing>>> =
        repository.observeMyListings(currentUserId)
            .toUiStateFlow("myListings", "Unable to load your listings.")

    val bookmarks: StateFlow<UiState<List<BookmarkItem>>> =
        repository.observeBookmarks(currentUserId)
            .toUiStateFlow("bookmarks", "Unable to load saved accounts.")

    val offers: StateFlow<UiState<Pair<List<PurchaseOffer>, List<PurchaseOffer>>>> =
        repository.observeAllOffers(currentUserId)
            .toUiStateFlow("offers", "Unable to load offers.")

    val profile: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiStateFlow("profile", "Unable to load your profile.")

    val chatThreads: StateFlow<UiState<List<ChatThread>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllChatThreadsForAdmin(currentUserId)
            else repository.observeMyChatThreads(currentUserId)
        }.toUiStateFlow("chatThreads", "Unable to load chat conversations.")

    private val _activeThread = MutableStateFlow<ChatThread?>(null)
    val activeThread: StateFlow<ChatThread?> = _activeThread.asStateFlow()

    val activeMessages: StateFlow<UiState<List<ChatMessage>>> =
        combine(_activeThread, isAdmin) { thread, admin -> thread to admin }
            .flatMapLatest { (thread, admin) ->
                if (thread == null) flowOf(emptyList())
                else repository.observeChatMessages(thread.id, currentUserId, admin)
            }.toUiStateFlow("activeMessages", "Unable to load chat messages.")

    private val _filterState = MutableStateFlow(ExploreFilterState())
    val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val effectiveDisplayName: String
        get() {
            val loaded = (profile.value as? UiState.Success)?.data?.displayName
            return loaded?.takeIf { it.isNotBlank() }
                ?: authDisplayName.takeIf { it.isNotBlank() }
                ?: "Trader"
        }

    fun updateQuery(query: String) = _filterState.update { it.copy(query = query) }
    fun selectSort(sort: ListingSort) = _filterState.update { it.copy(sort = sort) }
    fun toggleOnlySaved() = _filterState.update { it.copy(onlySaved = !it.onlySaved) }
    fun clearFilters() {
        _filterState.value = ExploreFilterState()
    }

    fun saveProfile(displayName: String, inGameUid: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.ensureAndUpsertProfile(
                displayName = displayName,
                email = authEmail,
                inGameUid = inGameUid,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Profile updated.") },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not update profile.")) }
            )
        }
    }

    fun createOrUpdateListing(
        editingListingId: String?,
        draft: ListingDraft,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val name = effectiveDisplayName
            val adminNow = isAdmin.value
            val result = if (editingListingId.isNullOrBlank()) {
                repository.createListing(draft, name, isAdmin = adminNow).map { Unit }
            } else {
                repository.updateListing(editingListingId, draft, name)
            }
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit(
                        when {
                            !editingListingId.isNullOrBlank() -> "Listing updated."
                            adminNow -> "Listing published live on Lhex ff store!"
                            else -> "Submitted for admin approval!"
                        }
                    )
                    onSuccess()
                },
                onFailure = {
                    _messages.tryEmit(
                        it.message?.takeIf { m -> !m.contains("PERMISSION_DENIED") }
                            ?: friendlyErrorMessage(it, "Failed to save listing.")
                    )
                }
            )
        }
    }

    fun adminApproveListing(listingId: String, note: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminReviewListing(listingId, ListingStatus.AVAILABLE, note)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Listing approved and now live!") },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not approve listing.")) }
            )
        }
    }

    fun adminRejectListing(listingId: String, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminReviewListing(listingId, ListingStatus.REJECTED, note)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Listing rejected.") },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not reject listing.")) }
            )
        }
    }

    fun resubmitListing(listingId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.resubmitListingForApproval(listingId)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Resubmitted for admin approval!") },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not resubmit listing.")) }
            )
        }
    }

    fun updateListingStatus(listingId: String, status: ListingStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateListingStatus(listingId, status)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Listing marked ${status.label}.") },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not update listing status.")) }
            )
        }
    }

    fun deleteListing(listingId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteListing(listingId)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Listing removed.")
                    onDeleted()
                },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not delete listing.")) }
            )
        }
    }

    fun toggleBookmark(listing: AccountListing, isBookmarked: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleBookmark(listing, isBookmarked)
            result.fold(
                onSuccess = { added ->
                    _messages.tryEmit(if (added) "Saved to Vault bookmarks." else "Removed from bookmarks.")
                },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not update bookmark.")) }
            )
        }
    }

    fun removeBookmark(listingId: String) {
        viewModelScope.launch {
            val result = repository.removeBookmark(listingId)
            result.onFailure {
                _messages.tryEmit(friendlyErrorMessage(it, "Could not remove bookmark."))
            }
        }
    }

    fun submitOffer(
        listing: AccountListing,
        amount: Double,
        message: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitOffer(
                listing = listing,
                buyerName = effectiveDisplayName,
                offerAmount = amount,
                message = message,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Offer sent to ${listing.sellerName}!")
                    onSuccess()
                },
                onFailure = {
                    _messages.tryEmit(
                        it.message?.takeIf { m -> !m.contains("PERMISSION_DENIED") }
                            ?: friendlyErrorMessage(it, "Could not send offer.")
                    )
                }
            )
        }
    }

    fun respondToOffer(offerId: String, newStatus: OfferStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateOfferStatus(offerId, newStatus)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Offer ${newStatus.label.lowercase()}.") },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not update offer.")) }
            )
        }
    }

    // --- CHAT ---

    fun openChatThread(thread: ChatThread) {
        _activeThread.value = thread
    }

    fun closeActiveChat() {
        _activeThread.value = null
    }

    fun startChatWithParticipant(
        participantUserId: String,
        participantName: String,
        userRole: ChatUserRole,
        listingId: String = "",
        listingTitle: String = "Store Support",
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.openOrCreateChatThread(
                participantUserId = participantUserId,
                participantName = participantName,
                userRole = userRole,
                listingId = listingId,
                listingTitle = listingTitle,
                senderIsAdmin = isAdmin.value,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { thread -> _activeThread.value = thread },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Could not open chat.")) }
            )
        }
    }

    fun sendChatMessage(text: String, onSent: () -> Unit = {}) {
        val thread = _activeThread.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sendChatMessage(
                thread = thread,
                senderName = effectiveDisplayName,
                senderIsAdmin = isAdmin.value,
                text = clean,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { onSent() },
                onFailure = { _messages.tryEmit(friendlyErrorMessage(it, "Message failed to send.")) }
            )
        }
    }

    companion object {
        private const val TAG = "MarketplaceVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
