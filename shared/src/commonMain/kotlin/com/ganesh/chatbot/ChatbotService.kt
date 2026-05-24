package com.ganesh.chatbot

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class IngestRequest(
    val title: String,
    val content: String
)

@Serializable
data class IngestResponse(
    val status: String? = null,
    val chunksCreated: Int? = null,
    val message: String? = null
)

@Serializable
data class ChatRequest(
    val message: String,
    val sessionId: String
)

@Serializable
data class DocumentChunk(
    val id: String? = null,
    val title: String? = null,
    val content: String? = null,
    val text: String? = null,
    val metadata: Map<String, String>? = null
)

@Serializable
data class ChatResponse(
    val response: String? = null,
    val answer: String? = null,
    val text: String? = null,
    val sessionId: String? = null,
    val retrievedChunks: List<DocumentChunk>? = null,
    val sourceChunks: List<DocumentChunk>? = null,
    val metrics: Map<String, String>? = null
) {
    // Helper to get the actual reply text regardless of the backend key used
    val replyText: String
        get() = response ?: answer ?: text ?: "No response received."

    // Helper to get the source chunks regardless of the backend key used
    val chunks: List<DocumentChunk>
        get() = retrievedChunks ?: sourceChunks ?: emptyList()
}

@Serializable
data class ChatMessage(
    val id: String? = null,
    val role: String? = null,
    val sender: String? = null,
    val content: String? = null,
    val message: String? = null,
    val timestamp: String? = null
) {
    val messageText: String
        get() = content ?: message ?: ""

    val actualRole: String
        get() = sender ?: role ?: "USER"
}

class ChatbotService(private val baseUrl: String = "http://localhost:8080") {

    val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                prettyPrint = true
                isLenient = true
            })
        }
    }

    /**
     * POST /api/knowledge/ingest
     * Ingests a new document into the knowledge base.
     */
    suspend fun ingestDocument(title: String, content: String): Result<IngestResponse> {
        return runCatching {
            val response = client.post("$baseUrl/api/knowledge/ingest") {
                contentType(ContentType.Application.Json)
                setBody(IngestRequest(title, content))
            }
            response.body()
        }
    }

    /**
     * POST /api/chat
     * Queries the chatbot using RAG.
     */
    suspend fun queryChatbot(message: String, sessionId: String): Result<ChatResponse> {
        return runCatching {
            val response = client.post("$baseUrl/api/chat") {
                contentType(ContentType.Application.Json)
                setBody(ChatRequest(message, sessionId))
            }
            response.body()
        }
    }

    /**
     * GET /api/knowledge/chunks
     * Fetches all document chunks stored in the knowledge base.
     */
    suspend fun fetchChunks(): Result<List<DocumentChunk>> {
        return runCatching {
            val response = client.get("$baseUrl/api/knowledge/chunks")
            response.body()
        }
    }

    /**
     * GET /api/chat/history?sessionId=...
     * Fetches chat history for the given session.
     */
    suspend fun fetchHistory(sessionId: String): Result<List<ChatMessage>> {
        return runCatching {
            val response = client.get("$baseUrl/api/chat/history") {
                parameter("sessionId", sessionId)
            }
            response.body()
        }
    }

    /**
     * DELETE /api/chat/history?sessionId=...
     * Clears history for the given session.
     */
    suspend fun deleteHistory(sessionId: String): Result<Boolean> {
        return runCatching {
            val response = client.delete("$baseUrl/api/chat/history") {
                parameter("sessionId", sessionId)
            }
            response.status == HttpStatusCode.NoContent || response.status == HttpStatusCode.OK
        }
    }

    fun close() {
        client.close()
    }
}
