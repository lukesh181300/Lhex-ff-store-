package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CurrencyCode(val symbol: String) {
    USD("$"),
    INR("₹"),
    BRL("R$"),
    EUR("€");

    companion object {
        fun safeParse(raw: String?): CurrencyCode =
            entries.firstOrNull { it.name == raw } ?: USD
    }
}

enum class BindMethod(val label: String) {
    GOOGLE("Google"),
    FACEBOOK("Facebook"),
    VK("VK"),
    APPLE("Apple ID"),
    TWITTER("X / Twitter");

    companion object {
        fun safeParse(raw: String?): BindMethod =
            entries.firstOrNull { it.name == raw } ?: GOOGLE
    }
}

enum class ArtTheme(val label: String, @param:DrawableRes val drawableRes: Int) {
    GRANDMASTER("Grandmaster Flame", R.drawable.img_tier_grandmaster),
    RARE("Cyber Assassin", R.drawable.img_tier_rare),
    ARSENAL("Dragon Arsenal", R.drawable.img_tier_arsenal);

    companion object {
        fun safeParse(raw: String?): ArtTheme =
            entries.firstOrNull { it.name == raw } ?: GRANDMASTER
    }
}

enum class ListingStatus(val label: String) {
    PENDING_APPROVAL("Pending Approval"),
    AVAILABLE("Available"),
    REJECTED("Rejected"),
    RESERVED("Reserved"),
    SOLD("Sold");

    companion object {
        fun safeParse(raw: String?): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_APPROVAL
    }
}

enum class OfferStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    WITHDRAWN("Withdrawn");

    companion object {
        fun safeParse(raw: String?): OfferStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ChatUserRole(val label: String) {
    BUYER("Buyer"),
    SELLER("Seller"),
    SUPPORT("Support");

    companion object {
        fun safeParse(raw: String?): ChatUserRole =
            entries.firstOrNull { it.name == raw } ?: SUPPORT
    }
}

enum class ChatSenderRole {
    ADMIN,
    USER;

    companion object {
        fun safeParse(raw: String?): ChatSenderRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val inGameUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AccountListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val ffUid: String = "",
    val level: Long = 1L,
    val evoGunsCount: Long = 0L,
    val bundlesCount: Long = 0L,
    val diamondsCount: Long = 0L,
    val likesCount: Long = 0L,
    val kdRatio: Double = 0.0,
    val primeHighlights: List<String> = emptyList(),
    val bindMethod: String = BindMethod.GOOGLE.name,
    val priceAmount: Double = 0.0,
    val currency: String = CurrencyCode.USD.name,
    val description: String = "",
    val artTheme: String = ArtTheme.GRANDMASTER.name,
    val status: String = ListingStatus.PENDING_APPROVAL.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCurrency: CurrencyCode get() = CurrencyCode.safeParse(currency)
    val parsedBind: BindMethod get() = BindMethod.safeParse(bindMethod)
    val parsedArt: ArtTheme get() = ArtTheme.safeParse(artTheme)
    val parsedStatus: ListingStatus get() = ListingStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val priceAmount: Double = 0.0,
    val currency: String = CurrencyCode.USD.name,
    val artTheme: String = ArtTheme.GRANDMASTER.name,
    val level: Long = 1L,
    val sellerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val parsedCurrency: CurrencyCode get() = CurrencyCode.safeParse(currency)
    val parsedArt: ArtTheme get() = ArtTheme.safeParse(artTheme)
}

@Keep
@IgnoreExtraProperties
data class PurchaseOffer(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingArtTheme: String = ArtTheme.GRANDMASTER.name,
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val offerAmount: Double = 0.0,
    val currency: String = CurrencyCode.USD.name,
    val message: String = "",
    val status: String = OfferStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCurrency: CurrencyCode get() = CurrencyCode.safeParse(currency)
    val parsedArt: ArtTheme get() = ArtTheme.safeParse(listingArtTheme)
    val parsedStatus: OfferStatus get() = OfferStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = ChatUserRole.SUPPORT.name,
    val listingId: String = "",
    val listingTitle: String = "",
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val lastSenderRole: String = ChatSenderRole.USER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedUserRole: ChatUserRole get() = ChatUserRole.safeParse(userRole)
    val parsedLastSenderRole: ChatSenderRole get() = ChatSenderRole.safeParse(lastSenderRole)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val threadUserId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = ChatSenderRole.USER.name,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val parsedSenderRole: ChatSenderRole get() = ChatSenderRole.safeParse(senderRole)
}

const val ADMIN_BOOTSTRAP_EMAIL = "kavinkavin289@gmail.com"

fun buildChatThreadId(userId: String, listingId: String): String {
    val safeUser = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(48)
    val safeListing = listingId.ifBlank { "general" }
        .replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        .take(64)
    return "${safeUser}_${safeListing}"
}

fun formatPrice(amount: Double, currency: CurrencyCode): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        minimumFractionDigits = 0
    }
    return "${currency.symbol}${formatter.format(amount)}"
}

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}

fun formatRelativeDate(timestamp: Timestamp?): String {
    val date: Date = (timestamp ?: Timestamp.now()).toDate()
    val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.US).format(date)
    }
}

fun maskUid(uid: String): String {
    if (uid.length <= 4) return uid
    return uid.take(3) + "••••" + uid.takeLast(2)
}
