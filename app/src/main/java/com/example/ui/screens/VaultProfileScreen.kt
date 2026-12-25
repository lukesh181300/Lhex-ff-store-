package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountListing
import com.example.data.BookmarkItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatPrice
import com.example.ui.components.AccountListingCard
import com.example.ui.components.ArtThemeBanner
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.ErrorVaultBanner
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.GoldSecondary

@Composable
fun VaultProfileScreen(
    displayName: String,
    email: String?,
    profileState: UiState<UserProfile?>,
    myListingsState: UiState<List<AccountListing>>,
    bookmarksState: UiState<List<BookmarkItem>>,
    isBusy: Boolean,
    onSaveProfile: (String, String) -> Unit,
    onOpenListing: (AccountListing) -> Unit,
    onOpenBookmarkById: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onCreateListing: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data
    val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()

    var showEditProfileDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Profile Header Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, FlamePrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = FlamePrimary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.takeIf { it.isNotBlank() } ?: displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!profile?.inGameUid.isNullOrBlank()) {
                                Text(
                                    text = "UID: ${profile.inGameUid}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldSecondary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit trader profile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VaultCounterPill(
                            count = myListings.size.toString(),
                            label = "My IDs",
                            tint = FlamePrimary,
                            modifier = Modifier.weight(1f),
                        )
                        VaultCounterPill(
                            count = bookmarks.size.toString(),
                            label = "Saved",
                            tint = GoldSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }
        }

        // My Listings section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "MY LISTINGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onCreateListing,
                    modifier = Modifier.testTag("vault_list_id_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("List ID", color = FlamePrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (myListingsState) {
            is UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is UiState.Error -> item {
                ErrorVaultBanner(message = myListingsState.message)
            }
            is UiState.Success -> {
                if (myListings.isEmpty()) {
                    item {
                        EmptyVaultState(
                            icon = Icons.Filled.Storefront,
                            title = stringResource(R.string.empty_my_listings_title),
                            subtitle = stringResource(R.string.empty_my_listings_subtitle),
                            actionLabel = stringResource(R.string.action_list_id),
                            onAction = onCreateListing,
                        )
                    }
                } else {
                    items(myListings, key = { "mine_${it.id}" }) { listing ->
                        AccountListingCard(
                            listing = listing,
                            isBookmarked = false,
                            isOwner = true,
                            onClick = { onOpenListing(listing) },
                            onToggleBookmark = {},
                        )
                    }
                }
            }
        }

        // Saved Bookmarks section
        item {
            Text(
                text = "SAVED BOOKMARKS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        when (bookmarksState) {
            is UiState.Loading -> item {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
            is UiState.Error -> item {
                ErrorVaultBanner(message = bookmarksState.message)
            }
            is UiState.Success -> {
                if (bookmarks.isEmpty()) {
                    item {
                        EmptyVaultState(
                            icon = Icons.Filled.Bookmark,
                            title = stringResource(R.string.empty_bookmarks_title),
                            subtitle = stringResource(R.string.empty_bookmarks_subtitle),
                        )
                    }
                } else {
                    items(bookmarks, key = { "bm_${it.id}" }) { bm ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBookmarkById(bm.listingId) }
                                .testTag("bookmark_row_${bm.listingId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ArtThemeBanner(
                                    artTheme = bm.parsedArt,
                                    contentDescription = bm.title,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bm.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "LVL ${bm.level} • ${bm.sellerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatPrice(bm.priceAmount, bm.parsedCurrency),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldSecondary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveBookmark(bm.listingId) },
                                    modifier = Modifier.testTag("remove_bookmark_${bm.listingId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove bookmark",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialName = profile?.displayName?.takeIf { it.isNotBlank() } ?: displayName,
            initialUid = profile?.inGameUid.orEmpty(),
            isBusy = isBusy,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, uid ->
                onSaveProfile(name, uid)
                showEditProfileDialog = false
            },
        )
    }
}

@Composable
private fun VaultCounterPill(
    count: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.headlineSmall,
                color = tint,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialUid: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var uid by remember { mutableStateOf(initialUid) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Trader Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { if (it.length <= 20) uid = it.filter(Char::isLetterOrDigit) },
                    label = { Text("Your Free Fire UID (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim().ifBlank { initialName }, uid.trim()) },
                enabled = !isBusy,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
