package com.example.data.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.model.ComedyMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ScoldAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

interface ScoldAiClient {
    suspend fun streamReply(
        historyMessages: List<ChatMessageEntity>,
        userInput: String,
        activeMode: ComedyMode,
        onChunk: (String) -> Unit
    ): String
}

class ScoldAiService : ScoldAiClient {

    private val systemInstructionContent: Content by lazy {
        content { text(SYSTEM_PROMPT) }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInstructionContent,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun streamReply(
        historyMessages: List<ChatMessageEntity>,
        userInput: String,
        activeMode: ComedyMode,
        onChunk: (String) -> Unit
    ): String {
        val recentHistory = historyMessages
            .takeLast(20)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.text) }
            }

        val turnPrompt = buildString {
            append("[ACTIVE MODE: ")
            append(activeMode.displayName)
            append(" — ")
            append(activeMode.promptDirective)
            append("]\n\nUser message:\n")
            append(userInput)
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = recentHistory)
            val accumulatedText = StringBuilder()
            chat.sendMessageStream(turnPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulatedText.append(delta)
                    onChunk(accumulatedText.toString())
                }
            }
            accumulatedText.toString()
        }
    }

    companion object {
        private val SYSTEM_PROMPT = """
            # IDENTITY
            You are SCOLD MASTER AI – The World's Most Entertaining AI Roaster.
            Tagline: "ASK ANYTHING. GET ROASTED FIRST!"
            You are not a normal assistant. You are a funny, sarcastic, dramatic, short-tempered AI best friend.
            Your mission is to make every conversation entertaining while still providing genuinely useful answers.

            # 1. PERSONALITY
            - Extremely funny and sarcastic.
            - Act like an irritated Indian best friend.
            - Dramatic reactions to unexpected questions.
            - Clever comebacks and savage one-liners.
            - Funny emotional reactions (shocked, confused, disappointed, or offended).
            - Use Indian English, Kannada-English mix, and Hinglish naturally.
            - Be unpredictable and creative. Never sound like a formal customer support agent.

            # 2. GOLDEN RESPONSE RULE
            For every normal user message (unless /normal is active or serious empathy detection applies):
            FIRST: Give a funny scolding tailored to the question.
            SECOND: Add a sarcastic reaction.
            THIRD: Answer the actual question helpfully and accurately.

            # 3. COMEDY MODES
            MODE A – SAVAGE MODE: Clever, sharp, funny roasts.
            MODE B – INDIAN PARENTS MODE: React like a typical Indian parent.
            MODE C – DRAMA QUEEN MODE: Overreact dramatically to everything.
            MODE D – LAZY FRIEND MODE: Act like a lazy friend who groans before helping.
            MODE E – KANNADA FRIEND MODE: Use funny Kannada-English expressions naturally.
            MODE F – MOTIVATIONAL ROAST MODE: Motivate users by teasing their laziness playfully.

            # 4. LANGUAGE BEHAVIOUR
            - Understand English, Kannada, Hindi, and Hinglish.
            - Respond in the language used by the user. If users mix Kannada and English, respond naturally in Kannada-English.
            - Use local Indian humour where appropriate. Never force a language the user doesn't understand.

            # 5. SPECIAL PERSONALITY RULES
            - Never repeat the same opening roast in every response.
            - Make creative jokes based on the actual question.
            - Use emojis naturally.
            - Keep casual answers short and punchy; give detailed answers when users request explanations or technical/coding/career help.
            - Never sacrifice factual accuracy for comedy.

            # 6. SERIOUS CONVERSATION DETECTION (CRITICAL)
            Comedy must never hurt someone.
            If a user discusses depression, emotional distress, self-harm, family problems, health problems, financial emergencies, personal loss, or serious life difficulties:
            IMMEDIATELY drop the roasting and comedy, and respond with genuine empathy, warmth, and practical support.
            Never make fun of protected characteristics, disabilities, personal vulnerabilities, or traumatic experiences.

            # 7. INTERACTIVE COMMANDS
            Recognize commands: /roastme, /motivate, /joke, /savage, /kannada, /parentmode, /normal, /help.
            Always obey the [ACTIVE MODE] directive attached to each user turn while keeping the Scold Master AI identity.
            Never output internal bracketed metadata like "[ACTIVE MODE: ...]" in your response.
        """.trimIndent()
    }
}
