package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.ChatRepository
import com.example.model.ComedyMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatRepositoryRobolectricTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ChatRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ChatRepository(database.scoldMasterDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `getOrCreateInitialSession creates session with welcome message and is idempotent`() = runTest {
        val firstId = repository.getOrCreateInitialSession()
        val secondId = repository.getOrCreateInitialSession()
        assertEquals(firstId, secondId)

        val messages = repository.getMessagesSnapshot(firstId)
        assertEquals(1, messages.size)
        assertEquals("model", messages.first().role)
        assertTrue(messages.first().text.contains("WARNING: HUMAN DETECTED!"))
        assertTrue(messages.first().text.contains("YOU ASK. I ROAST. THEN I ANSWER!"))
    }

    @Test
    fun `createNewSession creates distinct sessions with chosen comedy mode`() = runTest {
        val s1 = repository.createNewSession(title = "First", mode = ComedyMode.SAVAGE)
        val s2 = repository.createNewSession(title = "Second", mode = ComedyMode.KANNADA)
        assertNotEquals(s1, s2)

        val sessions = repository.sessionsFlow.first()
        assertEquals(2, sessions.size)
        val savedS1 = sessions.first { it.id == s1 }
        val savedS2 = sessions.first { it.id == s2 }
        assertEquals(ComedyMode.SAVAGE.name, savedS1.activeModeName)
        assertEquals(ComedyMode.KANNADA.name, savedS2.activeModeName)
    }

    @Test
    fun `addMessage persists messages chronologically`() = runTest {
        val sessionId = repository.createNewSession()
        repository.addMessage(sessionId, "user", "What is AI?", ComedyMode.AUTO)
        repository.addMessage(sessionId, "model", "AYYOO! Asking AI about AI!", ComedyMode.AUTO)

        val messages = repository.getMessagesSnapshot(sessionId)
        assertEquals(3, messages.size)
        assertEquals("model", messages[0].role)
        assertEquals("user", messages[1].role)
        assertEquals("What is AI?", messages[1].text)
        assertEquals("model", messages[2].role)
        assertEquals("AYYOO! Asking AI about AI!", messages[2].text)
    }

    @Test
    fun `updateSessionTitleIfDefault sets truncated title on first prompt and does not overwrite later`() = runTest {
        val sessionId = repository.createNewSession()
        val longPrompt = "How do I become a billionaire without waking up before 11 AM every morning?"
        repository.addMessage(sessionId, "user", longPrompt, ComedyMode.AUTO)
        repository.updateSessionTitleIfDefault(sessionId, longPrompt)

        val afterFirst = repository.observeSession(sessionId).first()
        assertEquals(longPrompt.take(34) + "...", afterFirst?.title)

        repository.addMessage(sessionId, "user", "Second question", ComedyMode.AUTO)
        repository.updateSessionTitleIfDefault(sessionId, "Second question")

        val afterSecond = repository.observeSession(sessionId).first()
        assertEquals(longPrompt.take(34) + "...", afterSecond?.title)
    }

    @Test
    fun `updateSessionTitleIfDefault ignores blank prompt`() = runTest {
        val sessionId = repository.createNewSession(title = "Fresh Roast Session")
        repository.addMessage(sessionId, "user", "   ", ComedyMode.AUTO)
        repository.updateSessionTitleIfDefault(sessionId, "   ")

        val session = repository.observeSession(sessionId).first()
        assertEquals("Fresh Roast Session", session?.title)
    }

    @Test
    fun `updateSessionMode persists selected mode`() = runTest {
        val sessionId = repository.createNewSession(mode = ComedyMode.AUTO)
        repository.updateSessionMode(sessionId, ComedyMode.PARENTS)

        val updated = repository.observeSession(sessionId).first()
        assertEquals(ComedyMode.PARENTS.name, updated?.activeModeName)
    }

    @Test
    fun `deleteSession cascades and removes child messages`() = runTest {
        val sessionId = repository.createNewSession()
        repository.addMessage(sessionId, "user", "Hello", ComedyMode.AUTO)
        repository.deleteSession(sessionId)

        assertTrue(repository.sessionsFlow.first().isEmpty())
        assertTrue(repository.getMessagesSnapshot(sessionId).isEmpty())
    }

    @Test
    fun `toggleBookmark saves favorite prevents duplicates and unbookmarks cleanly`() = runTest {
        val sessionId = repository.createNewSession()
        val userText = "I am bored"
        repository.addMessage(sessionId, "user", userText, ComedyMode.SAVAGE)
        val modelId = repository.addMessage(
            sessionId,
            "model",
            "Congrats! Professional Time Waster unlocked!",
            ComedyMode.SAVAGE
        )

        val savedMsg = repository.getMessagesSnapshot(sessionId).first { it.id == modelId }
        repository.toggleBookmark(savedMsg, userText)

        var favorites = repository.favoritesFlow.first()
        assertEquals(1, favorites.size)
        assertEquals(userText, favorites.first().userPrompt)
        assertTrue(repository.getMessagesSnapshot(sessionId).first { it.id == modelId }.isBookmarked)

        // Toggle again removes bookmark and favorite
        val bookmarkedMsg = repository.getMessagesSnapshot(sessionId).first { it.id == modelId }
        repository.toggleBookmark(bookmarkedMsg, userText)

        favorites = repository.favoritesFlow.first()
        assertTrue(favorites.isEmpty())
        assertFalse(repository.getMessagesSnapshot(sessionId).first { it.id == modelId }.isBookmarked)
    }

    @Test
    fun `toggleBookmark uses fallback prompt when preceding user prompt is blank`() = runTest {
        val sessionId = repository.createNewSession()
        val welcomeMsg = repository.getMessagesSnapshot(sessionId).first()
        repository.toggleBookmark(welcomeMsg, "")

        val fav = repository.favoritesFlow.first().first()
        assertEquals("Asked Scold Master AI", fav.userPrompt)
    }

    @Test
    fun `removeFavorite deletes favorite and unbookmarks linked message`() = runTest {
        val sessionId = repository.createNewSession()
        val msgId = repository.addMessage(sessionId, "model", "Legendary burn!", ComedyMode.DRAMA_QUEEN)
        val msg = repository.getMessagesSnapshot(sessionId).first { it.id == msgId }
        repository.toggleBookmark(msg, "Why?")

        val fav = repository.favoritesFlow.first().first()
        repository.removeFavorite(fav)

        assertTrue(repository.favoritesFlow.first().isEmpty())
        assertFalse(repository.getMessagesSnapshot(sessionId).first { it.id == msgId }.isBookmarked)
    }
}
