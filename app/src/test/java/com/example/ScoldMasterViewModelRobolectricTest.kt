package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.ScoldAiClient
import com.example.data.local.AppDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.repository.ChatRepository
import com.example.model.ComedyMode
import com.example.ui.viewmodel.AiTurnState
import com.example.ui.viewmodel.ScoldMasterViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScoldMasterViewModelRobolectricTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var app: Application
    private lateinit var database: AppDatabase
    private lateinit var repository: ChatRepository
    private lateinit var fakeAi: FakeScoldAiClient
    private lateinit var viewModel: ScoldMasterViewModel

    private class FakeScoldAiClient : ScoldAiClient {
        var callCount = 0
        var lastPrompt: String? = null
        var lastMode: ComedyMode? = null
        var lastHistory: List<ChatMessageEntity> = emptyList()
        var handler: suspend (
            history: List<ChatMessageEntity>,
            userInput: String,
            mode: ComedyMode,
            onChunk: (String) -> Unit
        ) -> String = { _, _, _, onChunk ->
            onChunk("AYYOO! ")
            onChunk("AYYOO! Here is your roasted answer.")
            "AYYOO! Here is your roasted answer."
        }

        override suspend fun streamReply(
            historyMessages: List<ChatMessageEntity>,
            userInput: String,
            activeMode: ComedyMode,
            onChunk: (String) -> Unit
        ): String {
            callCount++
            lastPrompt = userInput
            lastMode = activeMode
            lastHistory = historyMessages
            return handler(historyMessages, userInput, activeMode, onChunk)
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        app = context as Application
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = ChatRepository(database.scoldMasterDao())
        fakeAi = FakeScoldAiClient()
        viewModel = ScoldMasterViewModel(app, repository, fakeAi)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `blank or whitespace input is ignored`() = runTest {
        advanceUntilIdle()
        val sessionId = viewModel.activeSessionId.value!!
        viewModel.sendUserInput("   \n\t  ")
        advanceUntilIdle()

        assertEquals(0, fakeAi.callCount)
        assertEquals(1, repository.getMessagesSnapshot(sessionId).size) // Only welcome message
    }

    @Test
    fun `help command returns local manual without calling AI`() = runTest {
        advanceUntilIdle()
        val sessionId = viewModel.activeSessionId.value!!
        viewModel.sendUserInput("/help")
        advanceUntilIdle()

        assertEquals(0, fakeAi.callCount)
        val messages = repository.getMessagesSnapshot(sessionId)
        assertEquals(3, messages.size)
        assertEquals("/help", messages[1].text)
        val manual = messages[2].text
        listOf("/roastme", "/motivate", "/joke", "/savage", "/kannada", "/parentmode", "/normal", "/help")
            .forEach { cmd -> assertTrue("Manual missing $cmd", manual.contains(cmd)) }
    }

    @Test
    fun `standalone mode slash commands switch mode and post local confirmation`() = runTest {
        advanceUntilIdle()
        val sessionId = viewModel.activeSessionId.value!!
        val cases = listOf(
            "/savage" to ComedyMode.SAVAGE,
            "/kannada" to ComedyMode.KANNADA,
            "/parentmode" to ComedyMode.PARENTS,
            "/normal" to ComedyMode.NORMAL
        )

        cases.forEach { (cmd, expectedMode) ->
            viewModel.sendUserInput(cmd)
            advanceUntilIdle()
            assertEquals(expectedMode.name, repository.observeSession(sessionId).first()?.activeModeName)
        }
        assertEquals(0, fakeAi.callCount)
    }

    @Test
    fun `mode slash command with inline question switches mode and sends stripped question`() = runTest {
        advanceUntilIdle()
        val sessionId = viewModel.activeSessionId.value!!
        viewModel.sendUserInput("/kannada Where to eat dosa?")
        advanceUntilIdle()

        assertEquals(ComedyMode.KANNADA.name, repository.observeSession(sessionId).first()?.activeModeName)
        assertEquals(1, fakeAi.callCount)
        assertEquals(ComedyMode.KANNADA, fakeAi.lastMode)
        assertEquals("Where to eat dosa?", fakeAi.lastPrompt)
    }

    @Test
    fun `roastme switches out of NORMAL mode to SAVAGE`() = runTest {
        advanceUntilIdle()
        viewModel.setComedyMode(ComedyMode.NORMAL)
        advanceUntilIdle()
        val collector = launch { viewModel.activeSession.collect {} }
        advanceUntilIdle()

        viewModel.sendUserInput("/roastme")
        advanceUntilIdle()

        assertEquals(1, fakeAi.callCount)
        assertEquals(ComedyMode.SAVAGE, fakeAi.lastMode)
        assertTrue(fakeAi.lastPrompt!!.contains("/roastme"))
        collector.cancel()
    }

    @Test
    fun `motivate always sends in MOTIVATIONAL mode`() = runTest {
        advanceUntilIdle()
        viewModel.sendUserInput("/motivate")
        advanceUntilIdle()

        assertEquals(1, fakeAi.callCount)
        assertEquals(ComedyMode.MOTIVATIONAL, fakeAi.lastMode)
        assertTrue(fakeAi.lastPrompt!!.contains("/motivate"))
    }

    @Test
    fun `joke switches out of NORMAL mode to AUTO`() = runTest {
        advanceUntilIdle()
        val collector = launch { viewModel.activeSession.collect {} }
        viewModel.setComedyMode(ComedyMode.NORMAL)
        advanceUntilIdle()

        viewModel.sendUserInput("/joke")
        advanceUntilIdle()

        assertEquals(1, fakeAi.callCount)
        assertEquals(ComedyMode.AUTO, fakeAi.lastMode)
        assertTrue(fakeAi.lastPrompt!!.contains("/joke"))
        collector.cancel()
    }

    @Test
    fun `normal streaming message updates state saves reply and sets session title`() = runTest {
        advanceUntilIdle()
        val sessionId = viewModel.activeSessionId.value!!
        val startStreamingGate = CompletableDeferred<Unit>()
        val finishStreamingGate = CompletableDeferred<Unit>()
        fakeAi.handler = { _, _, _, onChunk ->
            startStreamingGate.await()
            onChunk("AYYOO! ")
            finishStreamingGate.await()
            onChunk("AYYOO! Here is your roasted answer.")
            "AYYOO! Here is your roasted answer."
        }

        viewModel.sendUserInput("What is Kotlin?")
        testScheduler.runCurrent()
        assertEquals(AiTurnState.Loading, viewModel.aiTurnState.value)

        startStreamingGate.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(AiTurnState.Streaming("AYYOO! "), viewModel.aiTurnState.value)

        finishStreamingGate.complete(Unit)
        advanceUntilIdle()
        assertEquals(AiTurnState.Idle, viewModel.aiTurnState.value)

        val messages = repository.getMessagesSnapshot(sessionId)
        assertEquals(3, messages.size)
        assertEquals("What is Kotlin?", messages[1].text)
        assertEquals("AYYOO! Here is your roasted answer.", messages[2].text)
        assertEquals("What is Kotlin?", repository.observeSession(sessionId).first()?.title)
    }

    @Test
    fun `concurrent send is ignored while streaming`() = runTest {
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        fakeAi.handler = { _, _, _, onChunk ->
            onChunk("Cooking...")
            gate.await()
            "Done!"
        }

        viewModel.sendUserInput("First question")
        testScheduler.runCurrent()
        viewModel.sendUserInput("Second question while busy")
        testScheduler.runCurrent()

        assertEquals(1, fakeAi.callCount)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(AiTurnState.Idle, viewModel.aiTurnState.value)
    }

    @Test
    fun `empty AI response sets error state`() = runTest {
        advanceUntilIdle()
        fakeAi.handler = { _, _, _, _ -> "   " }

        viewModel.sendUserInput("Say nothing")
        advanceUntilIdle()

        val state = viewModel.aiTurnState.value
        assertTrue(state is AiTurnState.Error)
        assertTrue((state as AiTurnState.Error).message.contains("empty"))
    }

    @Test
    fun `AI failure sets error state and retry recovers without duplicating user message`() = runTest {
        advanceUntilIdle()
        val sessionId = viewModel.activeSessionId.value!!
        fakeAi.handler = { _, _, _, _ -> throw RuntimeException("Server overloaded") }

        viewModel.sendUserInput("Help me debug")
        advanceUntilIdle()

        val error = viewModel.aiTurnState.value as AiTurnState.Error
        assertEquals("Server overloaded", error.message)
        assertEquals("Help me debug", error.failedPrompt)
        assertEquals(2, repository.getMessagesSnapshot(sessionId).size) // Welcome + 1 user message

        // Now retry succeeds without adding a duplicate user message
        fakeAi.handler = { _, _, _, onChunk ->
            onChunk("Fixed it!")
            "Fixed it!"
        }
        viewModel.retryFailedPrompt()
        advanceUntilIdle()

        assertEquals(AiTurnState.Idle, viewModel.aiTurnState.value)
        val messages = repository.getMessagesSnapshot(sessionId)
        assertEquals(3, messages.size)
        assertEquals(1, messages.count { it.role == "user" })
        assertEquals("Fixed it!", messages.last().text)
    }

    @Test
    fun `dismissError clears error back to Idle`() = runTest {
        advanceUntilIdle()
        fakeAi.handler = { _, _, _, _ -> throw RuntimeException("Boom") }
        viewModel.sendUserInput("Trigger error")
        advanceUntilIdle()
        assertTrue(viewModel.aiTurnState.value is AiTurnState.Error)

        viewModel.dismissError()
        assertEquals(AiTurnState.Idle, viewModel.aiTurnState.value)
    }

    @Test
    fun `session management create select and delete active session`() = runTest {
        advanceUntilIdle()
        val firstId = viewModel.activeSessionId.value!!

        viewModel.startNewSession(ComedyMode.PARENTS)
        advanceUntilIdle()
        val secondId = viewModel.activeSessionId.value!!
        assertTrue(secondId != firstId)

        viewModel.selectSession(firstId)
        advanceUntilIdle()
        assertEquals(firstId, viewModel.activeSessionId.value)

        viewModel.deleteSession(firstId)
        advanceUntilIdle()
        assertEquals(secondId, viewModel.activeSessionId.value)

        // Deleting the last remaining session creates a fresh fallback session
        viewModel.deleteSession(secondId)
        advanceUntilIdle()
        val replacementId = viewModel.activeSessionId.value
        assertNotNull(replacementId)
        assertTrue(replacementId != firstId && replacementId != secondId)
    }

    @Test
    fun `bookmarking and Roast Card preview flows work end to end`() = runTest {
        advanceUntilIdle()
        val msgJob = launch { viewModel.messages.collect {} }
        val favJob = launch { viewModel.favorites.collect {} }

        viewModel.sendUserInput("Should I skip gym?")
        advanceUntilIdle()

        val aiMessage = viewModel.messages.value.last()
        viewModel.toggleBookmark(aiMessage)
        advanceUntilIdle()

        assertEquals(1, viewModel.favorites.value.size)
        val fav = viewModel.favorites.value.first()
        assertEquals("Should I skip gym?", fav.userPrompt)

        viewModel.openRoastCardForMessage(aiMessage)
        assertEquals("Should I skip gym?", viewModel.roastCardPreview.value?.userPrompt)
        assertEquals(aiMessage.text, viewModel.roastCardPreview.value?.roastResponse)

        viewModel.dismissRoastCardPreview()
        assertNull(viewModel.roastCardPreview.value)

        viewModel.openRoastCardForFavorite(fav)
        assertNotNull(viewModel.roastCardPreview.value)
        viewModel.dismissRoastCardPreview()

        viewModel.removeFavorite(fav)
        advanceUntilIdle()
        assertTrue(viewModel.favorites.value.isEmpty())

        msgJob.cancel()
        favJob.cancel()
    }
}
