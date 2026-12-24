package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.model.ComedyMode
import com.example.model.SlashCommand
import com.example.ui.components.ComicModePill
import com.example.ui.components.ComicPanelCard
import com.example.ui.components.SlashCommandPalette
import com.example.ui.components.halftoneComicBackground
import com.example.ui.theme.LocalComicColors
import com.example.ui.viewmodel.AiTurnState

private val STARTER_PROMPTS = listOf(
    "What is AI?",
    "I am bored",
    "How to become rich?",
    "/roastme",
    "/kannada",
    "/help"
)

@Composable
fun RoastChatScreen(
    messages: List<ChatMessageEntity>,
    activeMode: ComedyMode,
    aiTurnState: AiTurnState,
    onSendMessage: (String) -> Unit,
    onSelectMode: (ComedyMode) -> Unit,
    onStartNewChat: () -> Unit,
    onToggleBookmark: (ChatMessageEntity) -> Unit,
    onShareCard: (ChatMessageEntity) -> Unit,
    onRetryError: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var showCommandPalette by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val comicColors = LocalComicColors.current
    val isBusy = aiTurnState is AiTurnState.Loading || aiTurnState is AiTurnState.Streaming

    // Auto-open slash command palette when user types '/'
    LaunchedEffect(inputText) {
        showCommandPalette = inputText.startsWith("/")
    }

    // Scroll to bottom when new messages, streaming chunks, or error cards appear
    val streamingLength = (aiTurnState as? AiTurnState.Streaming)?.partialText?.length ?: 0
    val hasStatusBubble = aiTurnState is AiTurnState.Loading ||
        aiTurnState is AiTurnState.Streaming ||
        aiTurnState is AiTurnState.Error
    LaunchedEffect(messages.size, streamingLength, hasStatusBubble) {
        val totalItems = 1 + messages.size + if (hasStatusBubble) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .halftoneComicBackground()
    ) {
        // Top Comic Masthead Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .border(
                    width = 2.dp,
                    color = comicColors.inkBorder
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_scold_mascot_1796654808640),
                        contentDescription = "Scold Master AI Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(2.dp, comicColors.inkBorder, CircleShape)
                    )
                    Column {
                        Text(
                            text = "SCOLD MASTER AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "ASK ANYTHING. GET ROASTED FIRST!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onStartNewChat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondary)
                        .border(2.dp, comicColors.inkBorder, RoundedCornerShape(12.dp))
                        .testTag("new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddComment,
                        contentDescription = "Start new chat",
                        tint = MaterialTheme.colorScheme.onSecondary
                    )
                }
            }
        }

        // Comedy Mode Switcher Strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ComedyMode.entries) { mode ->
                ComicModePill(
                    mode = mode,
                    selected = mode == activeMode,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                )
            }
        }

        // Main Chat Feed
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Mascot Comic Panel at top of thread
                item(key = "hero_banner") {
                    HeroComicStripHeader(
                        onStarterClick = { prompt ->
                            if (!isBusy) onSendMessage(prompt)
                        }
                    )
                }

                items(
                    items = messages,
                    key = { it.id }
                ) { msg ->
                    if (msg.role == "user") {
                        UserSpeechBubble(text = msg.text)
                    } else {
                        AiSpeechBubble(
                            message = msg,
                            onToggleBookmark = { onToggleBookmark(msg) },
                            onShareCard = { onShareCard(msg) }
                        )
                    }
                }

                if (aiTurnState is AiTurnState.Loading) {
                    item(key = "loading_bubble") {
                        RoastingLoadingBubble()
                    }
                }

                if (aiTurnState is AiTurnState.Streaming) {
                    item(key = "streaming_bubble") {
                        StreamingAiBubble(
                            text = aiTurnState.partialText,
                            mode = activeMode
                        )
                    }
                }

                if (aiTurnState is AiTurnState.Error) {
                    item(key = "error_bubble") {
                        ErrorComicCard(
                            message = aiTurnState.message,
                            onRetry = onRetryError,
                            onDismiss = onDismissError
                        )
                    }
                }
            }
        }

        // Slash Command Autocomplete Palette
        SlashCommandPalette(
            visible = showCommandPalette,
            filterQuery = inputText,
            onCommandSelected = { cmd ->
                showCommandPalette = false
                if (cmd == SlashCommand.HELP ||
                    cmd == SlashCommand.ROAST_ME ||
                    cmd == SlashCommand.MOTIVATE ||
                    cmd == SlashCommand.JOKE ||
                    cmd == SlashCommand.SAVAGE ||
                    cmd == SlashCommand.KANNADA ||
                    cmd == SlashCommand.PARENT_MODE ||
                    cmd == SlashCommand.NORMAL
                ) {
                    inputText = ""
                    onSendMessage(cmd.command)
                }
            },
            onDismiss = { showCommandPalette = false }
        )

        // Bottom Comic Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(width = 2.dp, color = comicColors.inkBorder)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (showCommandPalette) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(2.dp, comicColors.inkBorder, RoundedCornerShape(12.dp))
                    .clickable { showCommandPalette = !showCommandPalette }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("slash_command_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "/",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = "Ask anything or type /help...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (!isBusy && inputText.isNotBlank()) {
                            val toSend = inputText
                            inputText = ""
                            showCommandPalette = false
                            onSendMessage(toSend)
                        }
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = comicColors.inkBorder,
                    unfocusedBorderColor = comicColors.inkBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input")
            )

            Button(
                onClick = {
                    if (!isBusy && inputText.isNotBlank()) {
                        val toSend = inputText
                        inputText = ""
                        showCommandPalette = false
                        onSendMessage(toSend)
                    }
                },
                enabled = !isBusy && inputText.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, comicColors.inkBorder),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message"
                )
            }
        }
    }
}

@Composable
private fun HeroComicStripHeader(
    onStarterClick: (String) -> Unit
) {
    val comicColors = LocalComicColors.current
    ComicPanelCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        shadowOffset = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_scold_mascot_1796654808640),
                    contentDescription = "Scold Master Comic Hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, comicColors.inkBorder, RoundedCornerShape(14.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .border(1.5.dp, comicColors.inkBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ISSUE #1",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Text(
                            text = "ROAST WITH LOVE",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        text = "Dare to ask a question? Pick a quick prompt or type anything below!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(STARTER_PROMPTS) { prompt ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, comicColors.inkBorder, RoundedCornerShape(10.dp))
                            .clickable { onStarterClick(prompt) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("starter_${prompt.replace(" ", "_").lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserSpeechBubble(text: String) {
    val comicColors = LocalComicColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        ComicPanelCard(
            modifier = Modifier.widthIn(max = 320.dp),
            containerColor = comicColors.bubbleUser,
            shadowOffset = 3.dp,
            cornerRadius = 16.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = "YOU",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun AiSpeechBubble(
    message: ChatMessageEntity,
    onToggleBookmark: () -> Unit,
    onShareCard: () -> Unit
) {
    val context = LocalContext.current
    val comicColors = LocalComicColors.current
    val mode = ComedyMode.fromName(message.modeName)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        ComicPanelCard(
            modifier = Modifier.widthIn(max = 520.dp),
            containerColor = comicColors.bubbleAi,
            shadowOffset = 4.dp,
            cornerRadius = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "SCOLD MASTER",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .border(1.2.dp, comicColors.inkBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = mode.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Action Row: Bookmark, Share Card, Copy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (message.isBookmarked) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(1.5.dp, comicColors.inkBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleBookmark)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("bookmark_msg_${message.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (message.isBookmarked) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (message.isBookmarked) "Remove favorite roast" else "Save favorite roast",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (message.isBookmarked) "Saved" else "Save",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.5.dp, comicColors.inkBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onShareCard)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("share_card_msg_${message.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share as Roast Card",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Share Card",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Scold Master AI", message.text))
                            Toast.makeText(context, "Roast copied!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_msg_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy response text",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoastingLoadingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        ComicPanelCard(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            shadowOffset = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "COOKING A FRESH ROAST...",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun StreamingAiBubble(text: String, mode: ComedyMode) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        ComicPanelCard(
            modifier = Modifier.widthIn(max = 520.dp),
            containerColor = LocalComicColors.current.bubbleAi,
            shadowOffset = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SCOLD MASTER (${mode.badgeLabel})...",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ErrorComicCard(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val comicColors = LocalComicColors.current
    ComicPanelCard(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        shadowOffset = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Error",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "AYYOO! BRAIN FREEZE!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    border = BorderStroke(1.5.dp, comicColors.inkBorder),
                    modifier = Modifier.testTag("retry_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Roast")
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.5.dp, comicColors.inkBorder)
                ) {
                    Text("Dismiss")
                }
            }
        }
    }
}
