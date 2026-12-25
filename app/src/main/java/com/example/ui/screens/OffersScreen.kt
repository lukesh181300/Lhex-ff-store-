package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OfferStatus
import com.example.data.PurchaseOffer
import com.example.data.UiState
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.ErrorVaultBanner
import com.example.ui.components.OfferCard

@Composable
fun OffersScreen(
    offersState: UiState<Pair<List<PurchaseOffer>, List<PurchaseOffer>>>,
    isBusy: Boolean,
    isAdmin: Boolean,
    onRespondOffer: (String, OfferStatus) -> Unit,
    onChatAdminAboutOffer: (PurchaseOffer, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Received, 1 = Sent

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Live Offers",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Manage incoming bids on your listings and offers you sent.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        val sentList = (offersState as? UiState.Success)?.data?.first.orEmpty()
        val receivedList = (offersState as? UiState.Success)?.data?.second.orEmpty()
        val pendingReceived = receivedList.count { it.parsedStatus == OfferStatus.PENDING }
        val pendingSent = sentList.count { it.parsedStatus == OfferStatus.PENDING }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = {
                    Text(
                        if (pendingReceived > 0) "Received ($pendingReceived)" else "Received (${receivedList.size})"
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("offers_tab_received"),
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = {
                    Text(
                        if (pendingSent > 0) "Sent ($pendingSent)" else "Sent (${sentList.size})"
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.testTag("offers_tab_sent"),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (offersState) {
            is UiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is UiState.Error -> ErrorVaultBanner(message = offersState.message)
            is UiState.Success -> {
                val activeList = if (selectedTab == 0) receivedList else sentList
                if (activeList.isEmpty()) {
                    EmptyVaultState(
                        icon = Icons.Filled.LocalOffer,
                        title = stringResource(R.string.empty_offers_title),
                        subtitle = if (selectedTab == 0) {
                            "When buyers make offers on your Free Fire ID listings, you can accept or decline them here."
                        } else {
                            stringResource(R.string.empty_offers_subtitle)
                        },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(activeList, key = { it.id }) { offer ->
                            OfferCard(
                                offer = offer,
                                isIncoming = selectedTab == 0,
                                isBusy = isBusy,
                                onAccept = { onRespondOffer(offer.id, OfferStatus.ACCEPTED) },
                                onDecline = { onRespondOffer(offer.id, OfferStatus.DECLINED) },
                                onWithdraw = { onRespondOffer(offer.id, OfferStatus.WITHDRAWN) },
                                onChatAdmin = if (!isAdmin) {
                                    { onChatAdminAboutOffer(offer, selectedTab == 0) }
                                } else null,
                            )
                        }
                    }
                }
            }
        }
    }
}
