package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountListing
import com.example.data.ListingStatus
import com.example.data.formatCompactCount
import com.example.data.formatPrice
import com.example.data.formatRelativeDate
import com.example.ui.components.ArtThemeBanner
import com.example.ui.components.ListingStatusPill
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusReserved
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    listing: AccountListing,
    isBookmarked: Boolean,
    isOwner: Boolean,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEdit: () -> Unit,
    onChangeStatus: (ListingStatus) -> Unit,
    onAdminApprove: () -> Unit,
    onAdminReject: (String) -> Unit,
    onResubmit: () -> Unit,
    onChatAction: () -> Unit,
    onDelete: () -> Unit,
    onSubmitOffer: (Double, String, () -> Unit) -> Unit,
    onCopiedUid: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showOfferSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ASKING PRICE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatPrice(listing.priceAmount, listing.parsedCurrency),
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (isAdmin && listing.parsedStatus == ListingStatus.PENDING_APPROVAL) {
                        OutlinedButton(
                            onClick = { showRejectDialog = true },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("detail_admin_reject_button"),
                        ) {
                            Text("Reject", color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = onAdminApprove,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusAvailable,
                                contentColor = Color(0xFF04210F),
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("detail_admin_approve_button"),
                        ) {
                            Text("Approve", fontWeight = FontWeight.Bold)
                        }
                    } else if (isOwner) {
                        when (listing.parsedStatus) {
                            ListingStatus.PENDING_APPROVAL -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = "AWAITING APPROVAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                            ListingStatus.REJECTED -> {
                                Button(
                                    onClick = onResubmit,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("resubmit_listing_button"),
                                ) {
                                    Text("Resubmit", fontWeight = FontWeight.Bold)
                                }
                            }
                            ListingStatus.SOLD -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = "SOLD & LOCKED",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    )
                                }
                            }
                            else -> {
                                OutlinedButton(
                                    onClick = {
                                        val next = if (listing.parsedStatus == ListingStatus.AVAILABLE) {
                                            ListingStatus.RESERVED
                                        } else {
                                            ListingStatus.AVAILABLE
                                        }
                                        onChangeStatus(next)
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("toggle_reserve_button"),
                                ) {
                                    Text(
                                        if (listing.parsedStatus == ListingStatus.AVAILABLE) "Reserve" else "Relist",
                                        color = StatusReserved,
                                    )
                                }
                                Button(
                                    onClick = { onChangeStatus(ListingStatus.SOLD) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusAvailable,
                                        contentColor = Color(0xFF04210F),
                                    ),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("mark_sold_button"),
                                ) {
                                    Text("Mark Sold", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { showOfferSheet = true },
                            enabled = !isBusy && listing.parsedStatus == ListingStatus.AVAILABLE,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FlamePrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("make_offer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalOffer,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (listing.parsedStatus == ListingStatus.AVAILABLE) "Make Offer" else "Unavailable",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Full-bleed artwork header with back & action overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
            ) {
                ArtThemeBanner(
                    artTheme = listing.parsedArt,
                    contentDescription = listing.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.55f),
                                0.45f to Color.Transparent,
                                1.0f to MaterialTheme.colorScheme.background,
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                            )
                        }
                    }

                    Row {
                        if (isOwner) {
                            if (listing.parsedStatus != ListingStatus.SOLD) {
                                IconButton(
                                    onClick = onEdit,
                                    modifier = Modifier.testTag("detail_edit_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit listing",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.testTag("detail_delete_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete listing",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("detail_bookmark_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = if (isBookmarked) "Remove bookmark" else "Save account",
                                        tint = if (isBookmarked) GoldSecondary else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ListingStatusPill(listing.parsedStatus)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column {
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = CyanTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = listing.sellerName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "• ${formatRelativeDate(listing.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Admin Note / Approval Feedback Banner
                if (listing.adminNote.isNotBlank() || listing.parsedStatus == ListingStatus.PENDING_APPROVAL) {
                    val isRejected = listing.parsedStatus == ListingStatus.REJECTED
                    Surface(
                        color = if (isRejected) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isRejected) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            else GoldSecondary.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = when (listing.parsedStatus) {
                                    ListingStatus.PENDING_APPROVAL -> "PENDING ADMIN APPROVAL"
                                    ListingStatus.REJECTED -> "REJECTED BY ADMIN"
                                    else -> "ADMIN NOTE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRejected) MaterialTheme.colorScheme.error else GoldSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = listing.adminNote.ifBlank {
                                    "Submitted for review. An admin will approve this listing before buyers can see it."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isRejected) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                // Direct Admin/Seller Chat Action
                if (!(isAdmin && isOwner)) {
                    OutlinedButton(
                        onClick = onChatAction,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_chat_button"),
                    ) {
                        Text(
                            text = if (isAdmin) "Chat with Seller (${listing.sellerName})"
                            else "Chat with Admin",
                            color = CyanTertiary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // FF UID & Copy bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "FREE FIRE UID",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = listing.ffUid,
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanTertiary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Free Fire UID", listing.ffUid))
                                onCopiedUid()
                            },
                            modifier = Modifier.testTag("copy_uid_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy UID",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Stats Grid (2x3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ACCOUNT STATS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            icon = Icons.Filled.MilitaryTech,
                            label = "Level",
                            value = listing.level.toString(),
                            tint = GoldSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            icon = Icons.Filled.Speed,
                            label = "BR K/D",
                            value = String.format(Locale.US, "%.2f", listing.kdRatio),
                            tint = FlamePrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            icon = Icons.Filled.Whatshot,
                            label = "Evo Guns",
                            value = listing.evoGunsCount.toString(),
                            tint = FlamePrimary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            icon = Icons.Filled.Star,
                            label = "Bundles",
                            value = listing.bundlesCount.toString(),
                            tint = GoldSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            icon = Icons.Filled.Diamond,
                            label = "Diamonds",
                            value = formatCompactCount(listing.diamondsCount),
                            tint = CyanTertiary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            icon = Icons.Filled.Favorite,
                            label = "Likes",
                            value = formatCompactCount(listing.likesCount),
                            tint = Color(0xFFFF6B8A),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    StatTile(
                        icon = Icons.Filled.Security,
                        label = "Bind Type",
                        value = listing.parsedBind.label,
                        tint = StatusAvailable,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Rare highlights
                if (listing.primeHighlights.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PRIME VAULT HIGHLIGHTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listing.primeHighlights.forEach { tag ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, FlamePrimary.copy(alpha = 0.35f)),
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Description
                if (listing.description.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SELLER NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = listing.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                // Safety Disclaimer
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = CyanTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Verify the in-game UID profile before transferring funds. Never send passwords in offer messages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showOfferSheet) {
        MakeOfferBottomSheet(
            listing = listing,
            isBusy = isBusy,
            onDismiss = { showOfferSheet = false },
            onSubmit = { amount, message ->
                onSubmitOffer(amount, message) {
                    showOfferSheet = false
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Listing?") },
            text = { Text("This permanently removes \"${listing.title}\" from Lhex ff store.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showRejectDialog) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reject Listing?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Optional note for the seller:", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 300) note = it },
                        label = { Text("Admin note") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRejectDialog = false
                        onAdminReject(note.trim())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Reject")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(tint.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MakeOfferBottomSheet(
    listing: AccountListing,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Double, String) -> Unit,
) {
    var amountText by remember {
        mutableStateOf(
            if (listing.priceAmount % 1.0 == 0.0) listing.priceAmount.toLong().toString()
            else listing.priceAmount.toString()
        )
    }
    var messageText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Send Purchase Offer",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Asking price: ${formatPrice(listing.priceAmount, listing.parsedCurrency)} for ${listing.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                label = { Text("Your Offer (${listing.parsedCurrency.name})") },
                prefix = { Text("${listing.parsedCurrency.symbol} ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = errorText != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offer_amount_input"),
            )

            OutlinedTextField(
                value = messageText,
                onValueChange = { if (it.length <= 300) messageText = it },
                label = { Text("Message to Seller (optional)") },
                placeholder = { Text("e.g. Ready to proceed once UID is confirmed") },
                supportingText = { Text("${messageText.length}/300") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offer_message_input"),
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val amount = amountText.trim().toDoubleOrNull()
                    if (amount == null || amount <= 0.0 || amount > 1_000_000.0) {
                        errorText = "Enter a valid offer amount between 1 and 1,000,000."
                        return@Button
                    }
                    onSubmit(amount, messageText.trim())
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_offer_button"),
            ) {
                Text(if (isBusy) "Sending…" else "Submit Offer", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
