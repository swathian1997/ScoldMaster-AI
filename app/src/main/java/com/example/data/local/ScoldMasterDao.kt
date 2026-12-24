package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScoldMasterDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeAllSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSessionById(sessionId: Long): Flow<ChatSessionEntity?>

    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestSession(): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: Long, title: String, updatedAt: Long)

    @Query("UPDATE chat_sessions SET activeModeName = :modeName, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun updateSessionMode(sessionId: Long, modeName: String, updatedAt: Long)

    @Query("UPDATE chat_sessions SET updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun touchSession(sessionId: Long, updatedAt: Long)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForSession(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessagesForSession(sessionId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET isBookmarked = :bookmarked WHERE id = :messageId")
    suspend fun updateMessageBookmark(messageId: Long, bookmarked: Boolean)

    @Query("SELECT * FROM favorite_roasts ORDER BY savedAt DESC")
    fun observeAllFavorites(): Flow<List<FavoriteRoastEntity>>

    @Query("SELECT * FROM favorite_roasts WHERE messageId = :messageId LIMIT 1")
    suspend fun getFavoriteByMessageId(messageId: Long): FavoriteRoastEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteRoastEntity): Long

    @Query("DELETE FROM favorite_roasts WHERE messageId = :messageId")
    suspend fun deleteFavoriteByMessageId(messageId: Long)

    @Query("DELETE FROM favorite_roasts WHERE id = :favoriteId")
    suspend fun deleteFavoriteById(favoriteId: Long)
}
