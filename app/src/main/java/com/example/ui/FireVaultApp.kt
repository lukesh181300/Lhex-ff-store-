package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccountListing
import com.example.data.ChatUserRole
import com.example.data.MarketplaceRepository
import com.example.data.OfferStatus
import com.example.data.UiState
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ChatInboxScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.OffersScreen
import com.example.ui.screens.SellListingScreen
import com.example.ui.screens.VaultProfileScreen
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.GoldSecondary
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class VaultTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    EXPLORE("Explore", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_explore"),
    OFFERS("Offers", Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer, "nav_offers"),
    CHAT("Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
    VAULT("Vault", Icons.Filled.Person, Icons.Outlined.Person, "nav_vault"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FireVaultApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MarketplaceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = MarketplaceRepository(db),
                    currentUserId = currentUserId,
                    authDisplayName = userDisplayName,
                    authEmail = userEmail,
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val availableListingsState by viewModel.availableListings.collectAsStateWithLifecycle()
    val pendingListingsState by viewModel.pendingListings.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListings.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarks.collectAsStateWithLifecycle()
    val offersState by viewModel.offers.collectAsStateWithLifecycle()
    val profileState by viewModel.profile.collectAsStateWithLifecycle()
    val chatThreadsState by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeThread by viewModel.activeThread.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessages.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val visibleTabs = remember(isAdmin) {
        if (isAdmin) {
            listOf(VaultTab.EXPLORE, VaultTab.OFFERS, VaultTab.ADMIN, VaultTab.VAULT)
        } else {
            listOf(VaultTab.EXPLORE, VaultTab.OFFERS, VaultTab.CHAT, VaultTab.VAULT)
        }
    }

    var activeTab by remember { mutableStateOf(VaultTab.EXPLORE) }
    var selectedListingId by remember { mutableStateOf<String?>(null) }
    var showSellScreen by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<AccountListing?>(null) }

    val availableList = (availableListingsState as? UiState.Success)?.data.orEmpty()
    val pendingList = (pendingListingsState as? UiState.Success)?.data.orEmpty()
    val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
    val bookmarksList = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = remember(bookmarksList) { bookmarksList.map { it.listingId }.toSet() }
    val pendingIncomingOffersCount = remember(offersState) {
        (offersState as? UiState.Success)?.data?.second
            ?.count { it.parsedStatus == OfferStatus.PENDING } ?: 0
    }
    val pendingApprovalsCount = pendingList.size

    val selectedListing = remember(selectedListingId, availableList, pendingList, myList) {
        val id = selectedListingId ?: return@remember null
        myList.firstOrNull { it.id == id }
            ?: pendingList.firstOrNull { it.id == id }
            ?: availableList.firstOrNull { it.id == id }
    }

    // Active real-time Chat Room overlay takes priority so users can jump straight in from Detail / Offers / Admin
    val currentChat = activeThread
    if (currentChat != null) {
        ChatRoomScreen(
            thread = currentChat,
            messagesState = activeMessagesState,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onBack = { viewModel.closeActiveChat() },
            onSendMessage = { text, done -> viewModel.sendChatMessage(text, done) },
        )
        return
    }

    // Full-screen Sell / Edit overlay
    if (showSellScreen) {
        SellListingScreen(
            existingListing = editingListing,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onBack = {
                showSellScreen = false
                editingListing = null
            },
            onSubmit = { draft ->
                viewModel.createOrUpdateListing(
                    editingListingId = editingListing?.id,
                    draft = draft,
                    onSuccess = {
                        showSellScreen = false
                        editingListing = null
                    },
                )
            },
        )
        return
    }

    // Full-screen Listing Detail overlay
    if (selectedListing != null) {
        ListingDetailScreen(
            listing = selectedListing,
            isBookmarked = selectedListing.id in bookmarkedIds,
            isOwner = selectedListing.sellerId == currentUserId,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onBack = { selectedListingId = null },
            onToggleBookmark = {
                viewModel.toggleBookmark(selectedListing, selectedListing.id in bookmarkedIds)
            },
            onEdit = {
                editingListing = selectedListing
                showSellScreen = true
            },
            onChangeStatus = { status ->
                viewModel.updateListingStatus(selectedListing.id, status)
            },
            onAdminApprove = {
                viewModel.adminApproveListing(selectedListing.id, "Approved by Lhex Admin.")
            },
            onAdminReject = { note ->
                viewModel.adminRejectListing(selectedListing.id, note)
            },
            onResubmit = {
                viewModel.resubmitListing(selectedListing.id)
            },
            onChatAction = {
                if (isAdmin) {
                    viewModel.startChatWithParticipant(
                        participantUserId = selectedListing.sellerId,
                        participantName = selectedListing.sellerName,
                        userRole = ChatUserRole.SELLER,
                        listingId = selectedListing.id,
                        listingTitle = selectedListing.title,
                    )
                } else {
                    val role = if (selectedListing.sellerId == currentUserId) ChatUserRole.SELLER else ChatUserRole.BUYER
                    viewModel.startChatWithParticipant(
                        participantUserId = currentUserId,
                        participantName = viewModel.effectiveDisplayName,
                        userRole = role,
                        listingId = selectedListing.id,
                        listingTitle = selectedListing.title,
                    )
                }
            },
            onDelete = {
                viewModel.deleteListing(selectedListing.id) {
                    selectedListingId = null
                }
            },
            onSubmitOffer = { amount, message, done ->
                viewModel.submitOffer(selectedListing, amount, message, done)
            },
            onCopiedUid = {
                scope.launch { snackbarHostState.showSnackbar("Free Fire UID copied!") }
            },
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val logoPreview = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.ic_lhex_logo)
                            } else {
                                null
                            }
                            AsyncImage(
                                model = R.drawable.ic_lhex_logo,
                                contentDescription = stringResource(R.string.app_name),
                                placeholder = logoPreview,
                                error = logoPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "LHEX FF STORE",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            if (isAdmin) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "ADMIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    },
                )
            },
            floatingActionButton = {
                if (activeTab == VaultTab.EXPLORE || activeTab == VaultTab.VAULT) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingListing = null
                            showSellScreen = true
                        },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.action_list_id), fontWeight = FontWeight.Bold) },
                        containerColor = FlamePrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                        modifier = Modifier.testTag("fab_list_id"),
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingOffers = pendingIncomingOffersCount,
                                        pendingApprovals = pendingApprovalsCount,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FlamePrimary,
                                    selectedTextColor = FlamePrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        visibleTabs.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingOffers = pendingIncomingOffersCount,
                                        pendingApprovals = pendingApprovalsCount,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("${tab.tag}_rail"),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        VaultTab.EXPLORE -> ExploreScreen(
                            listingsState = availableListingsState,
                            bookmarkedIds = bookmarkedIds,
                            currentUserId = currentUserId,
                            filterState = filterState,
                            onQueryChange = viewModel::updateQuery,
                            onSelectSort = viewModel::selectSort,
                            onToggleSavedOnly = viewModel::toggleOnlySaved,
                            onClearFilters = viewModel::clearFilters,
                            onOpenListing = { selectedListingId = it.id },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onCreateListing = {
                                editingListing = null
                                showSellScreen = true
                            },
                        )

                        VaultTab.OFFERS -> OffersScreen(
                            offersState = offersState,
                            isBusy = isBusy,
                            isAdmin = isAdmin,
                            onRespondOffer = viewModel::respondToOffer,
                            onChatAdminAboutOffer = { offer, isIncoming ->
                                viewModel.startChatWithParticipant(
                                    participantUserId = currentUserId,
                                    participantName = viewModel.effectiveDisplayName,
                                    userRole = if (isIncoming) ChatUserRole.SELLER else ChatUserRole.BUYER,
                                    listingId = offer.listingId,
                                    listingTitle = offer.listingTitle,
                                )
                            },
                        )

                        VaultTab.CHAT -> ChatInboxScreen(
                            threadsState = chatThreadsState,
                            isAdmin = false,
                            onOpenThread = viewModel::openChatThread,
                            onStartSupportChat = {
                                viewModel.startChatWithParticipant(
                                    participantUserId = currentUserId,
                                    participantName = viewModel.effectiveDisplayName,
                                    userRole = ChatUserRole.SUPPORT,
                                    listingId = "",
                                    listingTitle = "Store Support",
                                )
                            },
                        )

                        VaultTab.ADMIN -> AdminDashboardScreen(
                            pendingListingsState = pendingListingsState,
                            chatThreadsState = chatThreadsState,
                            isBusy = isBusy,
                            onOpenListing = { selectedListingId = it.id },
                            onApproveListing = viewModel::adminApproveListing,
                            onRejectListing = viewModel::adminRejectListing,
                            onChatSeller = { listing ->
                                viewModel.startChatWithParticipant(
                                    participantUserId = listing.sellerId,
                                    participantName = listing.sellerName,
                                    userRole = ChatUserRole.SELLER,
                                    listingId = listing.id,
                                    listingTitle = listing.title,
                                )
                            },
                            onOpenThread = viewModel::openChatThread,
                        )

                        VaultTab.VAULT -> VaultProfileScreen(
                            displayName = userDisplayName,
                            email = userEmail,
                            profileState = profileState,
                            myListingsState = myListingsState,
                            bookmarksState = bookmarksState,
                            isBusy = isBusy,
                            onSaveProfile = viewModel::saveProfile,
                            onOpenListing = { selectedListingId = it.id },
                            onOpenBookmarkById = { id ->
                                val found = myList.firstOrNull { it.id == id }
                                    ?: availableList.firstOrNull { it.id == id }
                                if (found != null) {
                                    selectedListingId = found.id
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("This listing is no longer available.")
                                    }
                                }
                            },
                            onRemoveBookmark = viewModel::removeBookmark,
                            onCreateListing = {
                                editingListing = null
                                showSellScreen = true
                            },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: VaultTab,
    selected: Boolean,
    pendingOffers: Int,
    pendingApprovals: Int,
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val badgeCount = when (tab) {
        VaultTab.OFFERS -> pendingOffers
        VaultTab.ADMIN -> pendingApprovals
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (tab == VaultTab.ADMIN) GoldSecondary else FlamePrimary,
                    contentColor = if (tab == VaultTab.ADMIN) Color(0xFF1A1200) else Color.White,
                ) {
                    Text(badgeCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
