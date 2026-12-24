package com.example.data.repository

import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.FavoriteRoastEntity
import com.example.data.local.ScoldMasterDao
import com.example.model.ComedyMode
import kotlinx.coroutines.flow.Flow

class ChatRepository(private val dao: ScoldMasterDao) {

    val sessionsFlow: Flow<List<ChatSessionEntity>> = dao.observeAllSessions()
    val favoritesFlow: Flow<List<FavoriteRoastEntity>> = dao.observeAllFavorites()

    fun observeSession(sessionId: Long): Flow<ChatSessionEntity?> =
        dao.observeSessionById(sessionId)

    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForSession(sessionId)

    suspend fun getOrCreateInitialSession(): Long {
        val latest = dao.getLatestSession()
        if (latest != null) return latest.id
        return createNewSession(mode = ComedyMode.AUTO)
    }

    suspend fun createNewSession(
        title: String = "Fresh Roast Session",
        mode: ComedyMode = ComedyMode.AUTO
    ): Long {
        val now = System.currentTimeMillis()
        val sessionId = dao.insertSession(
            ChatSessionEntity(
                title = title,
                activeModeName = mode.name,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = "model",
                text = WELCOME_MESSAGE,
                modeName = mode.name,
                timestamp = now
            )
        )
        return sessionId
    }

    suspend fun getMessagesSnapshot(sessionId: Long): List<ChatMessageEntity> =
        dao.getMessagesForSession(sessionId)

    suspend fun addMessage(
        sessionId: Long,
        role: String,
        text: String,
        mode: ComedyMode
    ): Long {
        val now = System.currentTimeMillis()
        val msgId = dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = role,
                text = text,
                modeName = mode.name,
                timestamp = now
            )
        )
        dao.touchSession(sessionId, now)
        return msgId
    }

    suspend fun updateSessionTitleIfDefault(sessionId: Long, firstPrompt: String) {
        val messages = dao.getMessagesForSession(sessionId)
        val userCount = messages.count { it.role == "user" }
        if (userCount <= 1) {
            val cleaned = firstPrompt.trim().replace("\n", " ")
            val shortTitle = if (cleaned.length > 34) cleaned.take(34) + "..." else cleaned
            if (shortTitle.isNotBlank()) {
                dao.updateSessionTitle(sessionId, shortTitle, System.currentTimeMillis())
            }
        }
    }

    suspend fun updateSessionMode(sessionId: Long, mode: ComedyMode) {
        dao.updateSessionMode(sessionId, mode.name, System.currentTimeMillis())
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun toggleBookmark(
        message: ChatMessageEntity,
        precedingUserPrompt: String
    ) {
        val newBookmarked = !message.isBookmarked
        dao.updateMessageBookmark(message.id, newBookmarked)
        if (newBookmarked) {
            val existing = dao.getFavoriteByMessageId(message.id)
            if (existing == null) {
                dao.insertFavorite(
                    FavoriteRoastEntity(
                        messageId = message.id,
                        userPrompt = precedingUserPrompt.ifBlank { "Asked Scold Master AI" },
                        roastResponse = message.text,
                        modeName = message.modeName
                    )
                )
            }
        } else {
            dao.deleteFavoriteByMessageId(message.id)
        }
    }

    suspend fun removeFavorite(favorite: FavoriteRoastEntity) {
        dao.deleteFavoriteById(favorite.id)
        dao.updateMessageBookmark(favorite.messageId, false)
    }

    companion object {
        const val WELCOME_MESSAGE =
            "🚨 WARNING: HUMAN DETECTED! 🚨\n\n" +
                "OH NO! WHO INVITED YOU HERE?\n\n" +
                "Welcome to SCOLD MASTER AI.\n\n" +
                "I can answer your questions, solve your problems and destroy your confidence (just kidding 😂).\n\n" +
                "Ask me anything.\n\n" +
                "BUT REMEMBER...\n\n" +
                "YOU ASK. I ROAST. THEN I ANSWER! 🔥"
    }
}
