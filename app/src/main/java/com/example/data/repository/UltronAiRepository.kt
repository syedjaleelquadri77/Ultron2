package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.CodeActionMode
import com.example.data.model.CodeLanguage
import com.example.data.model.GroundedSearchResult
import com.example.data.model.UserMemory
import com.example.data.model.VoiceAssistantReply
import com.example.data.model.WebSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "UltronAiRepo"
private const val GENERAL_MODEL = "gemini-3.8-flash"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

class UltronAiRepository {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(modelName = GENERAL_MODEL)
    }

    private val searchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GENERAL_MODEL,
            tools = listOf(Tool.googleSearch())
        )
    }

    private val voiceAssistantSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "spokenReply" to Schema.string(
                    description = "Natural, warm, concise personal-assistant reply meant to be spoken aloud by ULTRON."
                ),
                "actionType" to Schema.enumeration(
                    values = listOf(
                        "none",
                        "create_task",
                        "create_reminder",
                        "create_note",
                        "set_alarm",
                        "set_timer",
                        "create_calendar_event",
                        "open_maps",
                        "draft_email",
                        "navigate",
                        "web_search",
                        "generate_image",
                        "generate_code"
                    ),
                    description = "The personal assistant action to execute based on the user's voice request."
                ),
                "actionTitle" to Schema.string(
                    description = "Title, search query, image prompt, map destination, or email subject if an action applies."
                ),
                "actionDetail" to Schema.string(
                    description = "Extra detail such as notes, email body, or recipient if applicable."
                ),
                "actionDueLabel" to Schema.string(
                    description = "Human-readable time/date label for reminders or tasks, e.g. 'Today 6:00 PM'."
                ),
                "actionHour" to Schema.integer(
                    description = "24-hour clock hour (0-23) when actionType is set_alarm."
                ),
                "actionMinute" to Schema.integer(
                    description = "Minute (0-59) when actionType is set_alarm."
                ),
                "actionSeconds" to Schema.integer(
                    description = "Duration in seconds when actionType is set_timer."
                ),
                "targetSection" to Schema.enumeration(
                    values = listOf("home", "chat", "voice", "image_gen", "web_search", "code_assistant", "history", "settings"),
                    description = "Target app screen when actionType is navigate."
                ),
                "suggestedMemory" to Schema.string(
                    description = "Optional non-sensitive user preference to ask user permission before saving, or empty string."
                )
            ),
            optionalProperties = listOf(
                "actionTitle",
                "actionDetail",
                "actionDueLabel",
                "actionHour",
                "actionMinute",
                "actionSeconds",
                "targetSection",
                "suggestedMemory"
            )
        )
    }

    private val voiceAssistantModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GENERAL_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = voiceAssistantSchema
            }
        )
    }

    private fun buildSystemPrefix(
        memories: List<UserMemory>,
        memoryEnabled: Boolean,
        languageCode: String,
        extraGuidance: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("You are ULTRON, a sharp, helpful, futuristic native Android personal AI assistant.")
        sb.appendLine("Respond in the language matching locale '$languageCode' unless the user explicitly asks for another language.")
        sb.appendLine("Use clear Markdown formatting (headings, bullet lists, fenced code blocks with language tags) when helpful.")
        if (memoryEnabled && memories.isNotEmpty()) {
            sb.appendLine("User-approved personal preferences (respect these silently without exposing private details unnecessarily):")
            memories.take(15).forEach { mem ->
                sb.appendLine("- [${mem.category}] ${mem.content}")
            }
        }
        if (extraGuidance.isNotBlank()) {
            sb.appendLine(extraGuidance)
        }
        return sb.toString()
    }

    // FEATURE 1: Streaming Conversational Chat
    fun streamChatReply(
        history: List<ChatMessage>,
        userPrompt: String,
        memories: List<UserMemory>,
        memoryEnabled: Boolean,
        languageCode: String
    ): Flow<String> = flow {
        val systemPrefix = buildSystemPrefix(
            memories = memories,
            memoryEnabled = memoryEnabled,
            languageCode = languageCode,
            extraGuidance = "Be conversational, accurate, concise yet thorough. Never fabricate real-time web browsing results in standard chat."
        )

        val transcript = StringBuilder()
        transcript.appendLine(systemPrefix)
        transcript.appendLine("--- Conversation History ---")
        history.takeLast(12).forEach { msg ->
            val speaker = if (msg.role == "user") "User" else "ULTRON"
            transcript.appendLine("$speaker: ${msg.content}")
        }
        transcript.appendLine("User: $userPrompt")
        transcript.appendLine("ULTRON:")

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chatModel.generateContentStream(transcript.toString()).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("ULTRON received an empty response from Gemini.")
        }
    }

    // FEATURE 2 (ADVANCED PERSONAL ASSISTANT): Voice Command & Talk-Back Structured Reasoning
    suspend fun processVoiceAssistantCommand(
        spokenText: String,
        recentVoiceHistory: List<ChatMessage>,
        memories: List<UserMemory>,
        memoryEnabled: Boolean,
        activeTaskTitles: List<String>,
        languageCode: String
    ): Result<VoiceAssistantReply> {
        return try {
            val prompt = buildString {
                appendLine(
                    buildSystemPrefix(
                        memories = memories,
                        memoryEnabled = memoryEnabled,
                        languageCode = languageCode,
                        extraGuidance = """
                            You are operating in HANDS-FREE VOICE PERSONAL ASSISTANT mode.
                            Your spokenReply will be spoken aloud via Android Text-to-Speech, so keep it natural, crisp, and free of markdown symbols or raw code.
                            Analyze the user's spoken request and choose the right actionType:
                            - create_task / create_reminder / create_note: when the user asks to remember a task, add a reminder, to-do, or take a note.
                            - set_alarm: when the user asks to set an alarm (populate actionHour 0-23, actionMinute 0-59, actionTitle).
                            - set_timer: when the user asks to set a countdown timer (populate actionSeconds, actionTitle).
                            - create_calendar_event: when the user asks to schedule a meeting/event on their calendar.
                            - open_maps: when the user asks for directions, navigation, or nearby places.
                            - draft_email: when the user asks to write/send an email.
                            - navigate: when the user asks to open a section of ULTRON (home, chat, voice, image_gen, web_search, code_assistant, history, settings).
                            - web_search: when the user asks to search the live web / latest news / current prices / weather.
                            - generate_image: when the user asks to draw, create, or generate an image.
                            - generate_code: when the user asks to write or debug code.
                            - none: for general conversation, daily advice, math, explanations, or summarizing their current tasks.
                            NEVER store sensitive personal data (passwords, credit cards, SSN, private medical IDs) in suggestedMemory.
                        """.trimIndent()
                    )
                )
                if (activeTaskTitles.isNotEmpty()) {
                    appendLine("Current open user tasks/reminders: ${activeTaskTitles.take(10).joinToString("; ")}")
                }
                if (recentVoiceHistory.isNotEmpty()) {
                    appendLine("Recent voice exchanges:")
                    recentVoiceHistory.takeLast(6).forEach { m ->
                        appendLine("${if (m.role == "user") "User" else "ULTRON"}: ${m.content}")
                    }
                }
                appendLine("User voice command: $spokenText")
            }

            val response = withTimeout(45_000L) {
                voiceAssistantModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("Voice assistant returned an empty response."))
            val json = JSONObject(rawJson)
            val reply = VoiceAssistantReply(
                spokenReply = json.optString("spokenReply", "I'm here. How can I help you next?"),
                actionType = json.optString("actionType", "none"),
                actionTitle = json.optString("actionTitle", ""),
                actionDetail = json.optString("actionDetail", ""),
                actionDueLabel = json.optString("actionDueLabel", ""),
                actionHour = if (json.has("actionHour") && !json.isNull("actionHour")) json.optInt("actionHour") else null,
                actionMinute = if (json.has("actionMinute") && !json.isNull("actionMinute")) json.optInt("actionMinute") else null,
                actionSeconds = if (json.has("actionSeconds") && !json.isNull("actionSeconds")) json.optInt("actionSeconds") else null,
                targetSection = json.optString("targetSection", "").ifBlank { null },
                suggestedMemory = json.optString("suggestedMemory", "").ifBlank { null }
            )
            Result.success(reply)
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Voice assistant timed out", e)
            Result.failure(Exception("ULTRON voice processing timed out. Please try speaking again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Voice assistant failed", e)
            Result.failure(e)
        }
    }

    // FEATURE 3: Gemini Image Generation ("Nano Banana 2.1")
    suspend fun generateImage(prompt: String, aspectRatioLabel: String): Result<Bitmap> {
        return try {
            val ratio = when (aspectRatioLabel) {
                "16:9" -> AspectRatio.LANDSCAPE_16x9
                "9:16" -> AspectRatio.PORTRAIT_9x16
                "4:3" -> AspectRatio.LANDSCAPE_4x3
                else -> AspectRatio.SQUARE_1x1
            }
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(ratio)
                    .build()
            }
            val imageModel = Firebase.ai.generativeModel(
                modelName = IMAGE_MODEL,
                generationConfig = config
            )
            val bitmap = withTimeout(60_000L) {
                val response = imageModel.generateContent(prompt.trim())
                response.candidates.firstOrNull()
                    ?.content?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(
                    IllegalStateException(
                        "No image was returned by Gemini ($IMAGE_MODEL). Try a different prompt or verify your Firebase Blaze plan image quota."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Image generation timed out", e)
            Result.failure(Exception("Image generation timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Image generation failed", e)
            val msg = e.localizedMessage ?: "Image generation failed."
            val friendly = when {
                msg.contains("quota", ignoreCase = true) || msg.contains("billing", ignoreCase = true) || msg.contains("429") ->
                    "Image generation quota or Firebase Blaze billing limit reached: $msg"
                msg.contains("403") ->
                    "Access denied (HTTP 403). Verify Firebase AI Logic App Check attestation and Blaze billing for $IMAGE_MODEL."
                else -> msg
            }
            Result.failure(Exception(friendly, e))
        }
    }

    // FEATURE 4: Grounded Web Search via Tool.googleSearch()
    suspend fun performWebSearch(
        query: String,
        languageCode: String
    ): Result<GroundedSearchResult> {
        return try {
            val prompt = """
                Answer the following web search query using live Google Search grounding.
                Respond in locale '$languageCode'.
                Provide a clear, structured AI-synthesized explanation based strictly on the retrieved web sources.
                If live search results are sparse or unavailable, explicitly state that instead of inventing facts.
                Query: $query
            """.trimIndent()

            val response = withTimeout(60_000L) {
                searchModel.generateContent(prompt)
            }
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) {
                return Result.failure(IllegalStateException("Web search returned an empty response."))
            }

            val groundingMeta = response.candidates.firstOrNull()?.groundingMetadata
            val verifiedSources = groundingMeta?.groundingChunks
                ?.mapNotNull { chunk ->
                    val web = chunk.web
                    val uri = web?.uri?.trim().orEmpty()
                    if (uri.isNotBlank()) {
                        val title = web?.title?.trim().orEmpty().ifBlank { uri }
                        WebSource(title = title, url = uri)
                    } else null
                }
                ?.distinctBy { it.url }
                .orEmpty()

            val executedQueries = groundingMeta?.webSearchQueries.orEmpty()

            Result.success(
                GroundedSearchResult(
                    explanation = text,
                    verifiedSources = verifiedSources,
                    searchQueries = executedQueries,
                    groundingVerified = verifiedSources.isNotEmpty()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Web search timed out", e)
            Result.failure(Exception("Web search timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Web search failed", e)
            Result.failure(
                Exception(
                    "Live web search grounding is currently unavailable: ${e.localizedMessage ?: "Unknown error"}",
                    e
                )
            )
        }
    }

    // FEATURE 6: Code Assistant (Generate, Explain Line-by-Line, Debug & Improve)
    fun streamCodeAssistance(
        language: CodeLanguage,
        mode: CodeActionMode,
        prompt: String,
        existingCode: String,
        languageCode: String
    ): Flow<String> = flow {
        val instruction = when (mode) {
            CodeActionMode.GENERATE -> """
                Generate clean, production-quality ${language.label} code for the user's request.
                Wrap the full code inside a fenced markdown block labeled ```${language.extension}.
                Follow the code block with a concise section explaining how it works and key edge cases.
                NEVER tell the user you executed the code.
            """.trimIndent()

            CodeActionMode.EXPLAIN -> """
                Explain the following ${language.label} code LINE BY LINE clearly.
                First include the code in a ```${language.extension} block, then provide a numbered line-by-line breakdown and time/space complexity summary.
            """.trimIndent()

            CodeActionMode.DEBUG -> """
                Analyze the following ${language.label} code for bugs, security risks, and performance improvements.
                List each issue found, explain why it happens, and provide the corrected code in a ```${language.extension} block.
                Never execute untrusted code automatically.
            """.trimIndent()
        }

        val fullPrompt = buildString {
            appendLine("You are ULTRON Code Assistant. Respond in locale '$languageCode'.")
            appendLine(instruction)
            if (prompt.isNotBlank()) {
                appendLine("User Request: $prompt")
            }
            if (existingCode.isNotBlank()) {
                appendLine("Source Code (${language.label}):")
                appendLine("```${language.extension}")
                appendLine(existingCode)
                appendLine("```")
            }
        }

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chatModel.generateContentStream(fullPrompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Code Assistant returned an empty response.")
        }
    }
}
