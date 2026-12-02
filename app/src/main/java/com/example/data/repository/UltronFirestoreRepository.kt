package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AssistantTask
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UserMemory
import com.example.data.model.UserProfile
import com.example.data.model.WebSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UltronFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun conversationsCol(uid: String) = userDoc(uid).collection("conversations")
    private fun messagesCol(uid: String, convId: String) =
        conversationsCol(uid).document(convId).collection("messages")
    private fun memoriesCol(uid: String) = userDoc(uid).collection("memories")
    private fun tasksCol(uid: String) = userDoc(uid).collection("assistantTasks")

    // --- USER PROFILE ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Commander" }.take(100)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "memoryEnabled" to false,
                    "voiceGender" to "female",
                    "speechSpeed" to 1.0,
                    "languageCode" to "en-US",
                    "themeMode" to "obsidian",
                    "autoTalkBack" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String? = null,
        memoryEnabled: Boolean? = null,
        voiceGender: String? = null,
        speechSpeed: Double? = null,
        languageCode: String? = null,
        themeMode: String? = null,
        autoTalkBack: Boolean? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.trim()?.takeIf { it.isNotEmpty() }?.let {
                updates["displayName"] = it.take(100)
            }
            memoryEnabled?.let { updates["memoryEnabled"] = it }
            voiceGender?.takeIf { it in listOf("female", "male", "default") }?.let {
                updates["voiceGender"] = it
            }
            speechSpeed?.let { updates["speechSpeed"] = it.coerceIn(0.5, 2.0) }
            languageCode?.trim()?.takeIf { it.length in 2..16 }?.let {
                updates["languageCode"] = it
            }
            themeMode?.takeIf { it in listOf("obsidian", "nebula", "midnight") }?.let {
                updates["themeMode"] = it
            }
            autoTalkBack?.let { updates["autoTalkBack"] = it }

            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS ---

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            conversationsCol(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createConversation(title: String, mode: String): Result<String> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            val safeMode = mode.takeIf { it in listOf("chat", "voice", "search", "code") } ?: "chat"
            val safeTitle = title.trim().ifBlank { "New ULTRON Chat" }.take(160)
            val docRef = conversationsCol(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "mode" to safeMode,
                "lastMessagePreview" to "",
                "messageCount" to 0L,
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameConversation(conversationId: String, newTitle: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank())
            val safeTitle = newTitle.trim().ifBlank { "Untitled Chat" }.take(160)
            val docRef = conversationsCol(uid).document(conversationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to safeTitle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinConversation(conversationId: String, pinned: Boolean): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val docRef = conversationsCol(uid).document(conversationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationPreview(
        conversationId: String,
        preview: String,
        messageCount: Long,
        newTitleIfFirst: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val docRef = conversationsCol(uid).document(conversationId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "lastMessagePreview" to preview.trim().take(300),
                "messageCount" to messageCount.coerceIn(0L, 100000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!newTitleIfFirst.isNullOrBlank()) {
                updates["title"] = newTitleIfFirst.trim().take(160)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = conversationsCol(uid).document(conversationId)
            path = convRef.path
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllConversations(): Result<Unit> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations"
            val convs = conversationsCol(uid).get().await()
            for (conv in convs.documents) {
                val msgs = conv.reference.collection("messages").get().await()
                for (m in msgs.documents) {
                    m.reference.delete().await()
                }
                conv.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- MESSAGES ---

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            messagesCol(userId, conversationId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMessage(
        conversationId: String,
        role: String,
        content: String,
        mode: String,
        sources: List<WebSource> = emptyList(),
        codeLanguage: String = "",
        actionSummary: String = ""
    ): Result<String> {
        var path = "users/unauthenticated/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val safeRole = if (role == "user") "user" else "assistant"
            val safeMode = mode.takeIf { it in listOf("chat", "voice", "search", "code") } ?: "chat"
            val safeContent = content.trim().ifBlank { "…" }.take(30000)
            val docRef = messagesCol(uid, conversationId).document()
            path = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to safeRole,
                "content" to safeContent,
                "mode" to safeMode,
                "reaction" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (sources.isNotEmpty()) {
                payload["sources"] = sources.take(15).map {
                    mapOf("title" to it.title.take(200), "url" to it.url.take(500))
                }
            }
            if (codeLanguage.isNotBlank()) {
                payload["codeLanguage"] = codeLanguage.take(32)
            }
            if (actionSummary.isNotBlank()) {
                payload["actionSummary"] = actionSummary.take(300)
            }

            @Suppress("UNCHECKED_CAST")
            docRef.set(payload.filterValues { it != null } as Map<String, Any>).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageReaction(
        conversationId: String,
        messageId: String,
        reaction: String
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val docRef = messagesCol(uid, conversationId).document(messageId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "reaction" to reaction.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAssistantMessageContent(
        conversationId: String,
        messageId: String,
        newContent: String
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val docRef = messagesCol(uid, conversationId).document(messageId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "content" to newContent.trim().ifBlank { "…" }.take(30000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- OPT-IN MEMORIES ---

    fun observeMemories(userId: String): Flow<List<UserMemory>> = flow {
        val path = "users/$userId/memories"
        emitAll(
            memoriesCol(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserMemory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(category: String, content: String): Result<Unit> {
        var path = "users/unauthenticated/memories"
        return try {
            val uid = requireUserId()
            val safeCategory = category.takeIf {
                it in listOf("preference", "profile", "work", "routine", "custom")
            } ?: "preference"
            val safeContent = content.trim().take(500)
            require(safeContent.isNotEmpty()) { "Memory content cannot be empty." }
            val docRef = memoriesCol(uid).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "category" to safeCategory,
                    "content" to safeContent,
                    "approved" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(memoryId: String, category: String, content: String): Result<Unit> {
        var path = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val safeCategory = category.takeIf {
                it in listOf("preference", "profile", "work", "routine", "custom")
            } ?: "preference"
            val safeContent = content.trim().take(500)
            require(safeContent.isNotEmpty()) { "Memory content cannot be empty." }
            val docRef = memoriesCol(uid).document(memoryId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "category" to safeCategory,
                    "content" to safeContent,
                    "approved" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = memoriesCol(uid).document(memoryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllMemories(): Result<Unit> {
        var path = "users/unauthenticated/memories"
        return try {
            val uid = requireUserId()
            path = "users/$uid/memories"
            val docs = memoriesCol(uid).get().await()
            for (d in docs.documents) {
                d.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PERSONAL ASSISTANT TASKS & REMINDERS ---

    fun observeTasks(userId: String): Flow<List<AssistantTask>> = flow {
        val path = "users/$userId/assistantTasks"
        emitAll(
            tasksCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssistantTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addAssistantTask(
        title: String,
        notes: String = "",
        category: String = "task",
        dueLabel: String = ""
    ): Result<Unit> {
        var path = "users/unauthenticated/assistantTasks"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(200)
            require(safeTitle.isNotEmpty()) { "Task title cannot be empty." }
            val safeCategory = category.takeIf {
                it in listOf("task", "reminder", "note", "routine")
            } ?: "task"
            val docRef = tasksCol(uid).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "notes" to notes.trim().take(500),
                    "category" to safeCategory,
                    "dueLabel" to dueLabel.trim().take(80),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var path = "users/unauthenticated/assistantTasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = tasksCol(uid).document(taskId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users/unauthenticated/assistantTasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = tasksCol(uid).document(taskId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
