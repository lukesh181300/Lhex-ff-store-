package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.ChatSenderRole
import com.example.data.ChatThread
import com.example.data.ChatUserRole
import com.example.data.UiState
import com.example.data.formatRelativeDate
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.ErrorVaultBanner
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldSecondary

@Composable
fun ChatInboxScreen(
    threadsState: UiState<List<ChatThread>>,
    isAdmin: Boolean,
    onOpenThread: (ChatThread) -> Unit,
    onStartSupportChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAdmin) "All Chats" else "Admin Chat",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isAdmin) "Talk with buyers and sellers in real time."
                    else "Ask the Lhex ff store admin about approvals or deals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isAdmin) {
                Button(
                    onClick = onStartSupportChat,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlamePrimary,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("start_support_chat_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Chat", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        ChatThreadListContent(
            threadsState = threadsState,
            isAdmin = isAdmin,
            onOpenThread = onOpenThread,
            onStartSupportChat = onStartSupportChat,
        )
    }
}

@Composable
fun ChatThreadListContent(
    threadsState: UiState<List<ChatThread>>,
    isAdmin: Boolean,
    onOpenThread: (ChatThread) -> Unit,
    onStartSupportChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    when (threadsState) {
        is UiState.Loading -> Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        is UiState.Error -> ErrorVaultBanner(message = threadsState.message, modifier = modifier)
        is UiState.Success -> {
            val threads = threadsState.data
            if (threads.isEmpty()) {
                EmptyVaultState(
                    icon = Icons.Filled.ChatBubble,
                    title = if (isAdmin) "No Conversations Yet" else "Start a Chat with Admin",
                    subtitle = if (isAdmin) {
                        "Buyer and seller conversations will appear here. You can also message a seller directly from Pending Approvals."
                    } else {
                        "Need help approving your ID or buying safely? Chat directly with the store admin."
                    },
                    actionLabel = if (!isAdmin && onStartSupportChat != null) "Chat with Admin" else null,
                    onAction = onStartSupportChat,
                    modifier = modifier.padding(top = 12.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = modifier.fillMaxSize(),
                ) {
                    items(threads, key = { it.id }) { thread ->
                        ChatThreadCard(
                            thread = thread,
                            isAdmin = isAdmin,
                            onClick = { onOpenThread(thread) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadCard(
    thread: ChatThread,
    isAdmin: Boolean,
    onClick: () -> Unit,
) {
    val roleBg = when (thread.parsedUserRole) {
        ChatUserRole.SELLER -> GoldContainer
        ChatUserRole.BUYER -> CyanContainer
        ChatUserRole.SUPPORT -> MaterialTheme.colorScheme.primaryContainer
    }
    val roleFg = when (thread.parsedUserRole) {
        ChatUserRole.SELLER -> GoldSecondary
        ChatUserRole.BUYER -> CyanTertiary
        ChatUserRole.SUPPORT -> FlamePrimary
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("chat_thread_${thread.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(roleBg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isAdmin) Icons.Filled.ChatBubble else Icons.Filled.SupportAgent,
                    contentDescription = null,
                    tint = roleFg,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (isAdmin) thread.userName else "Lhex Admin",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isAdmin) {
                            Surface(
                                color = roleBg,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = thread.parsedUserRole.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = roleFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "Verified Admin",
                                tint = CyanTertiary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = formatRelativeDate(thread.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = thread.listingTitle.ifBlank { "Store Support" },
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (thread.lastMessage.isBlank()) "Tap to start chatting…" else thread.lastMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ChatRoomScreen(
    thread: ChatThread,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
) {
    BackHandler(onBack = onBack)

    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messageList = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messageList.size) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(messageList.lastIndex)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (isAdmin) "${thread.userName} (${thread.parsedUserRole.label})"
                                else "Lhex Admin",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!isAdmin) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "Admin",
                                    tint = CyanTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = thread.listingTitle.ifBlank { "Store Support" },
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 1000) draft = it },
                        placeholder = {
                            Text(
                                if (isAdmin) "Reply as Admin…" else "Message Admin…",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedBorderColor = FlamePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                    )
                    Button(
                        onClick = {
                            val text = draft.trim()
                            if (text.isNotEmpty()) {
                                onSendMessage(text) { draft = "" }
                            }
                        },
                        enabled = !isBusy && draft.trim().isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlamePrimary,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("chat_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        when (messagesState) {
            is UiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is UiState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
            ) {
                ErrorVaultBanner(message = messagesState.message)
            }
            is UiState.Success -> {
                if (messageList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isAdmin) {
                                "Send a message to start coordinating with ${thread.userName}."
                            } else {
                                "Say hi to Lhex Admin! Ask about listing approval, ID verification, or escrow."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        items(messageList, key = { it.id }) { msg ->
                            ChatBubble(
                                message = msg,
                                isMine = msg.senderId == currentUserId,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isMine: Boolean,
) {
    val isFromAdmin = message.parsedSenderRole == ChatSenderRole.ADMIN
    val bubbleColor = when {
        isMine -> FlamePrimary.copy(alpha = 0.92f)
        isFromAdmin -> CyanContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = when {
        isMine -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp,
            ),
            border = if (!isMine && isFromAdmin) BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.45f)) else null,
            modifier = Modifier.widthIn(max = 290.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = message.senderName.ifBlank { if (isFromAdmin) "Lhex Admin" else "Trader" },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.85f)
                        else if (isFromAdmin) CyanTertiary
                        else GoldSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = formatRelativeDate(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                )
            }
        }
    }
}
