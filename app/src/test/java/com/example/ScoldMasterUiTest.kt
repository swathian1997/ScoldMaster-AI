package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.FavoriteRoastEntity
import com.example.data.repository.ChatRepository
import com.example.model.ComedyMode
import com.example.ui.components.RoastCardStudioSheet
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.HallOfBurnsScreen
import com.example.ui.screens.RoastChatScreen
import com.example.ui.theme.ScoldMasterTheme
import com.example.ui.viewmodel.AiTurnState
import com.example.ui.viewmodel.RoastCardPreviewData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class ScoldMasterUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleWelcomeMessage(id: Long = 1L) = ChatMessageEntity(
        id = id,
        sessionId = 1L,
        role = "model",
        text = ChatRepository.WELCOME_MESSAGE,
        modeName = ComedyMode.AUTO.name
    )

    @Test
    fun `RoastChatScreen renders welcome state and enables send only with text`() {
        var sentMessage: String? = null
        composeTestRule.setContent {
            ScoldMasterTheme {
                RoastChatScreen(
                    messages = listOf(sampleWelcomeMessage()),
                    activeMode = ComedyMode.AUTO,
                    aiTurnState = AiTurnState.Idle,
                    onSendMessage = { sentMessage = it },
                    onSelectMode = {},
                    onStartNewChat = {},
                    onToggleBookmark = {},
                    onShareCard = {},
                    onRetryError = {},
                    onDismissError = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("SCOLD MASTER AI").assertIsDisplayed()
        composeTestRule.onNodeWithText("ASK ANYTHING. GET ROASTED FIRST!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("send_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("chat_input").performTextInput("What is AI?")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("send_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("send_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("What is AI?", sentMessage)
    }

    @Test
    fun `RoastChatScreen slash command palette opens filters and executes command`() {
        var sentCommand: String? = null
        composeTestRule.setContent {
            ScoldMasterTheme {
                RoastChatScreen(
                    messages = listOf(sampleWelcomeMessage()),
                    activeMode = ComedyMode.AUTO,
                    aiTurnState = AiTurnState.Idle,
                    onSendMessage = { sentCommand = it },
                    onSelectMode = {},
                    onStartNewChat = {},
                    onToggleBookmark = {},
                    onShareCard = {},
                    onRetryError = {},
                    onDismissError = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("slash_command_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cmd_kannada").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("cmd_help").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("cmd_kannada").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("/kannada", sentCommand)
    }

    @Test
    fun `RoastChatScreen mode chip selection and bookmark share callbacks work`() {
        var selectedMode: ComedyMode? = null
        var bookmarkedId: Long? = null
        var sharedId: Long? = null
        val aiMsg = sampleWelcomeMessage(id = 42L)

        composeTestRule.setContent {
            ScoldMasterTheme {
                RoastChatScreen(
                    messages = listOf(aiMsg),
                    activeMode = ComedyMode.AUTO,
                    aiTurnState = AiTurnState.Idle,
                    onSendMessage = {},
                    onSelectMode = { selectedMode = it },
                    onStartNewChat = {},
                    onToggleBookmark = { bookmarkedId = it.id },
                    onShareCard = { sharedId = it.id },
                    onRetryError = {},
                    onDismissError = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mode_chip_savage").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("bookmark_msg_42").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("share_card_msg_42").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(ComedyMode.SAVAGE, selectedMode)
        assertEquals(42L, bookmarkedId)
        assertEquals(42L, sharedId)
    }

    @Test
    fun `RoastChatScreen shows error card and triggers retry`() {
        var retried = false
        composeTestRule.setContent {
            ScoldMasterTheme {
                RoastChatScreen(
                    messages = listOf(sampleWelcomeMessage()),
                    activeMode = ComedyMode.AUTO,
                    aiTurnState = AiTurnState.Error("Timeout hit", "Hi"),
                    onSendMessage = {},
                    onSelectMode = {},
                    onStartNewChat = {},
                    onToggleBookmark = {},
                    onShareCard = {},
                    onRetryError = { retried = true },
                    onDismissError = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AYYOO! BRAIN FREEZE!").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_ai_button").performScrollTo().performClick()
        assertTrue(retried)
    }

    @Test
    fun `RoastChatScreen displays streaming bubble`() {
        composeTestRule.setContent {
            ScoldMasterTheme {
                RoastChatScreen(
                    messages = listOf(sampleWelcomeMessage()),
                    activeMode = ComedyMode.PARENTS,
                    aiTurnState = AiTurnState.Streaming("Sharmaji's son already knows!"),
                    onSendMessage = {},
                    onSelectMode = {},
                    onStartNewChat = {},
                    onToggleBookmark = {},
                    onShareCard = {},
                    onRetryError = {},
                    onDismissError = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sharmaji's son already knows!").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `ChatHistoryScreen handles empty and populated states`() {
        var selectedSessionId: Long? = null
        var deletedSessionId: Long? = null
        var created = false

        val sessions = listOf(
            ChatSessionEntity(id = 10L, title = "Exam Roast", activeModeName = ComedyMode.PARENTS.name),
            ChatSessionEntity(id = 11L, title = "Coding Help", activeModeName = ComedyMode.SAVAGE.name)
        )

        composeTestRule.setContent {
            ScoldMasterTheme {
                ChatHistoryScreen(
                    sessions = sessions,
                    activeSessionId = 10L,
                    onSelectSession = { selectedSessionId = it },
                    onCreateSession = { created = true },
                    onDeleteSession = { deletedSessionId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ROAST ARCHIVES").assertIsDisplayed()
        composeTestRule.onNodeWithText("ACTIVE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("session_card_11").performClick()
        composeTestRule.onNodeWithTag("delete_session_11").performClick()
        composeTestRule.onNodeWithTag("history_new_chat_button").performClick()

        assertEquals(11L, selectedSessionId)
        assertEquals(11L, deletedSessionId)
        assertTrue(created)
    }

    @Test
    fun `ChatHistoryScreen empty state renders prompt`() {
        composeTestRule.setContent {
            ScoldMasterTheme {
                ChatHistoryScreen(
                    sessions = emptyList(),
                    activeSessionId = null,
                    onSelectSession = {},
                    onCreateSession = {},
                    onDeleteSession = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NO CHATS YET!").assertIsDisplayed()
    }

    @Test
    fun `HallOfBurnsScreen filters favorites shares and deletes`() {
        var sharedFavId: Long? = null
        var removedFavId: Long? = null
        val favorites = listOf(
            FavoriteRoastEntity(
                id = 1L,
                messageId = 101L,
                userPrompt = "I am lazy",
                roastResponse = "Olympic gold medal in napping!",
                modeName = ComedyMode.MOTIVATIONAL.name
            ),
            FavoriteRoastEntity(
                id = 2L,
                messageId = 102L,
                userPrompt = "En guru",
                roastResponse = "Swalpa adjust maadi macha!",
                modeName = ComedyMode.KANNADA.name
            )
        )

        composeTestRule.setContent {
            ScoldMasterTheme {
                HallOfBurnsScreen(
                    favorites = favorites,
                    onShareCard = { sharedFavId = it.id },
                    onRemoveFavorite = { removedFavId = it.id }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("HALL OF BURNS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Olympic gold medal in napping!").assertIsDisplayed()
        composeTestRule.onNodeWithText("Swalpa adjust maadi macha!").assertIsDisplayed()

        // Scroll horizontally to Kannada Friend chip if offscreen and filter
        composeTestRule.onNodeWithText("Kannada Friend").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Swalpa adjust maadi macha!").assertIsDisplayed()

        composeTestRule.onNodeWithTag("share_fav_2").performClick()
        composeTestRule.onNodeWithTag("delete_fav_2").performClick()
        assertEquals(2L, sharedFavId)
        assertEquals(2L, removedFavId)

        // Reset filter
        composeTestRule.onNodeWithTag("filter_all_favorites").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Olympic gold medal in napping!").assertIsDisplayed()
    }

    @Test
    fun `HallOfBurnsScreen empty state displays tip`() {
        composeTestRule.setContent {
            ScoldMasterTheme {
                HallOfBurnsScreen(
                    favorites = emptyList(),
                    onShareCard = {},
                    onRemoveFavorite = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NO SAVED ROASTS YET!").assertIsDisplayed()
    }

    @Test
    fun `RoastCardStudioSheet renders preview and switches frame colors`() {
        composeTestRule.setContent {
            ScoldMasterTheme {
                RoastCardStudioSheet(
                    previewData = RoastCardPreviewData(
                        userPrompt = "Can I skip homework?",
                        roastResponse = "Sure, skip straight to summer school! 😂",
                        mode = ComedyMode.SAVAGE
                    ),
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ROAST CARD STUDIO").assertIsDisplayed()
        composeTestRule.onNodeWithText("Can I skip homework?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sure, skip straight to summer school! 😂").assertIsDisplayed()

        composeTestRule.onNodeWithTag("card_style_comic_gold").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("card_style_cobalt_pop").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("card_style_roast_red").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("share_card_image_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_card_text_button").performScrollTo().assertIsDisplayed()
    }
}
