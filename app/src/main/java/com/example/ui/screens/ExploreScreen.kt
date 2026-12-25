package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccountListing
import com.example.data.UiState
import com.example.ui.ExploreFilterState
import com.example.ui.ListingSort
import com.example.ui.components.AccountListingCard
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.ErrorVaultBanner
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.GoldSecondary

@Composable
fun ExploreScreen(
    listingsState: UiState<List<AccountListing>>,
    bookmarkedIds: Set<String>,
    currentUserId: String,
    filterState: ExploreFilterState,
    onQueryChange: (String) -> Unit,
    onSelectSort: (ListingSort) -> Unit,
    onToggleSavedOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenListing: (AccountListing) -> Unit,
    onToggleBookmark: (AccountListing, Boolean) -> Unit,
    onCreateListing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allListings = (listingsState as? UiState.Success)?.data.orEmpty()
    val filteredListings by remember(allListings, filterState, bookmarkedIds) {
        derivedStateOf {
            val q = filterState.query.trim().lowercase()
            val filtered = allListings.filter { item ->
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.ffUid.lowercase().contains(q) ||
                    item.sellerName.lowercase().contains(q) ||
                    item.primeHighlights.any { it.lowercase().contains(q) }
                val matchesSaved = !filterState.onlySaved || item.id in bookmarkedIds
                matchesQuery && matchesSaved
            }
            when (filterState.sort) {
                ListingSort.NEWEST -> filtered.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                ListingSort.PRICE_LOW -> filtered.sortedBy { it.priceAmount }
                ListingSort.PRICE_HIGH -> filtered.sortedByDescending { it.priceAmount }
                ListingSort.HIGHEST_LEVEL -> filtered.sortedByDescending { it.level }
            }
        }
    }

    val hasActiveFilters = filterState.query.isNotBlank() || filterState.onlySaved

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        val headerContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Hero Spotlight Banner
                HeroMarketplaceBanner(
                    liveCount = allListings.size,
                    savedCount = bookmarkedIds.size,
                    onSellClick = onCreateListing,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Search bar + Sort button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                "Search skins, seller, UID…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("explore_search_input"),
                    )

                    var sortMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(52.dp)
                                .clickable { sortMenuOpen = true }
                                .testTag("explore_sort_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SwapVert,
                                    contentDescription = "Sort listings",
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false },
                        ) {
                            ListingSort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (filterState.sort == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (filterState.sort == option) FlamePrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    onClick = {
                                        onSelectSort(option)
                                        sortMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter chip row: Saved
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = filterState.onlySaved,
                        onClick = onToggleSavedOnly,
                        label = { Text("Saved") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (filterState.onlySaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = GoldSecondary,
                        ),
                        modifier = Modifier.testTag("filter_chip_saved"),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Results header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${filteredListings.size} ${if (filteredListings.size == 1) "ACCOUNT" else "ACCOUNTS"} • ${filterState.sort.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hasActiveFilters) {
                        TextButton(onClick = onClearFilters) {
                            Text("Reset", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        if (isWide) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 310.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { headerContent() }

                when (listingsState) {
                    is UiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is UiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorVaultBanner(message = listingsState.message)
                    }
                    is UiState.Success -> {
                        if (filteredListings.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                EmptyExplorePlaceholder(
                                    hasActiveFilters = hasActiveFilters,
                                    onClearFilters = onClearFilters,
                                    onCreateListing = onCreateListing,
                                )
                            }
                        } else {
                            items(filteredListings, key = { it.id }) { listing ->
                                AccountListingCard(
                                    listing = listing,
                                    isBookmarked = listing.id in bookmarkedIds,
                                    isOwner = listing.sellerId == currentUserId,
                                    onClick = { onOpenListing(listing) },
                                    onToggleBookmark = { onToggleBookmark(listing, listing.id in bookmarkedIds) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { headerContent() }

                when (listingsState) {
                    is UiState.Loading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is UiState.Error -> item {
                        ErrorVaultBanner(message = listingsState.message)
                    }
                    is UiState.Success -> {
                        if (filteredListings.isEmpty()) {
                            item {
                                EmptyExplorePlaceholder(
                                    hasActiveFilters = hasActiveFilters,
                                    onClearFilters = onClearFilters,
                                    onCreateListing = onCreateListing,
                                )
                            }
                        } else {
                            items(filteredListings, key = { it.id }) { listing ->
                                AccountListingCard(
                                    listing = listing,
                                    isBookmarked = listing.id in bookmarkedIds,
                                    isOwner = listing.sellerId == currentUserId,
                                    onClick = { onOpenListing(listing) },
                                    onToggleBookmark = { onToggleBookmark(listing, listing.id in bookmarkedIds) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMarketplaceBanner(
    liveCount: Int,
    savedCount: Int,
    onSellClick: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_vault) else null
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, FlamePrimary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_hero_vault,
                contentDescription = "Lhex ff store banner",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xE80B0D12),
                            0.62f to Color(0xB80B0D12),
                            1.0f to Color(0x330B0D12),
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = FlamePrimary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, FlamePrimary.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = "$liveCount LIVE IDS",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlamePrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = GoldSecondary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "$savedCount SAVED",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Drop Your Vault",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Sell rare bundles & Evo gun accounts fast.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D8E6),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSellClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlamePrimary,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_sell_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sell ID", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyExplorePlaceholder(
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onCreateListing: () -> Unit,
) {
    if (hasActiveFilters) {
        EmptyVaultState(
            icon = Icons.Filled.Search,
            title = "No Matching IDs",
            subtitle = "Try broadening your search keywords or clearing your active filter.",
            actionLabel = "Clear Filters",
            onAction = onClearFilters,
        )
    } else {
        EmptyVaultState(
            icon = Icons.Filled.Storefront,
            title = stringResource(R.string.empty_explore_title),
            subtitle = stringResource(R.string.empty_explore_subtitle),
            actionLabel = stringResource(R.string.action_list_id),
            onAction = onCreateListing,
        )
    }
}
