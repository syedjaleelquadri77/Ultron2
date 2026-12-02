package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppSection(val route: String, val label: String) {
    HOME("home", "Home"),
    CHAT("chat", "AI Chat"),
    VOICE("voice", "Voice"),
    IMAGE_GEN("image_gen", "Generate Image"),
    WEB_SEARCH("web_search", "Web Search"),
    CODE_ASSISTANT("code_assistant", "Code Assistant"),
    HISTORY("history", "History"),
    SETTINGS("settings", "Settings")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val memoryEnabled: Boolean = false,
    val voiceGender: String = "female",
    val speechSpeed: Double = 1.0,
    val languageCode: String = "en-US",
    val themeMode: String = "obsidian",
    val autoTalkBack: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New ULTRON Chat",
    val mode: String = "chat",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebSource(
    val title: String = "",
    val url: String = ""
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "assistant",
    val content: String = "",
    val mode: String = "chat",
    val reaction: String = "",
    val sources: List<WebSource> = emptyList(),
    val codeLanguage: String = "",
    val actionSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "preference",
    val content: String = "",
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssistantTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = "task",
    val dueLabel: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeneratedImageItem(
    val id: String,
    val prompt: String,
    val aspectRatio: String,
    val filePath: String,
    val createdAtMillis: Long
)

enum class CodeLanguage(val label: String, val extension: String) {
    PYTHON("Python", "py"),
    JAVA("Java", "java"),
    KOTLIN("Kotlin", "kt"),
    JAVASCRIPT("JavaScript", "js"),
    HTML("HTML", "html"),
    CSS("CSS", "css")
}

enum class CodeActionMode(val label: String) {
    GENERATE("Generate"),
    EXPLAIN("Explain Line-by-Line"),
    DEBUG("Debug & Improve")
}

enum class AssistantLanguage(val code: String, val label: String) {
    ENGLISH_US("en-US", "English (US)"),
    ENGLISH_UK("en-GB", "English (UK)"),
    SPANISH("es-ES", "Español"),
    FRENCH("fr-FR", "Français"),
    GERMAN("de-DE", "Deutsch"),
    HINDI("hi-IN", "हिन्दी"),
    ARABIC("ar-SA", "العربية"),
    JAPANESE("ja-JP", "日本語")
}

data class VoiceAssistantReply(
    val spokenReply: String,
    val actionType: String = "none",
    val actionTitle: String = "",
    val actionDetail: String = "",
    val actionDueLabel: String = "",
    val actionHour: Int? = null,
    val actionMinute: Int? = null,
    val actionSeconds: Int? = null,
    val targetSection: String? = null,
    val suggestedMemory: String? = null
)

data class GroundedSearchResult(
    val explanation: String,
    val verifiedSources: List<WebSource>,
    val searchQueries: List<String>,
    val groundingVerified: Boolean
)
