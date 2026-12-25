package com.universal.autoreply.adapters.ai

import com.universal.autoreply.core.model.AIConfig
import com.universal.autoreply.core.model.AIResult
import com.universal.autoreply.core.model.ChatTurn
import com.universal.autoreply.core.model.IncomingMessage
import com.universal.autoreply.core.ports.AIProviderAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Adaptador compatible con OpenAI, Groq, OpenRouter, DeepSeek, Ollama y servidores compatibles.
 */
class OpenAICompatibleAdapter : AIProviderAdapter {

    override suspend fun generateReply(
        config: AIConfig,
        history: List<ChatTurn>,
        incoming: IncomingMessage
    ): AIResult = withContext(Dispatchers.IO) {
        val endpoint = config.baseUrl.trimEnd('/') + "/chat/completions"

        val messagesArray = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt))
            }
            history.forEach { turn ->
                put(JSONObject().put("role", turn.role).put("content", turn.content))
            }
            put(
                JSONObject()
                    .put("role", "user")
                    .put("content", "${incoming.senderName}: ${incoming.text}")
            )
        }

        val payload = JSONObject().apply {
            put("model", config.model)
            put("messages", messagesArray)
            put("temperature", config.temperature)
            put("max_tokens", config.maxTokens)
        }

        executeRequest(endpoint, payload.toString(), config)
    }

    override suspend fun testConnection(config: AIConfig): AIResult {
        val dummy = IncomingMessage(
            channelId = "test",
            conversationId = "test",
            senderName = "Prueba",
            text = "Responde únicamente con: Conexión exitosa."
        )
        return generateReply(config, emptyList(), dummy)
    }

    private fun executeRequest(endpoint: String, body: String, config: AIConfig): AIResult {
        return runCatching {
            val response = HttpHelper.postJson(
                urlString = endpoint,
                jsonBody = body,
                headers = mapOf("Authorization" to "Bearer ${config.apiKey.trim()}"),
                timeoutSeconds = config.timeoutSeconds
            )
            if (response.code !in 200..299) {
                return AIResult.Error("HTTP ${response.code}: ${response.body.take(180)}")
            }
            val root = JSONObject(response.body)
            val content = root
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
            if (content.isBlank()) AIResult.Error("Respuesta vacía de la API") else AIResult.Success(content)
        }.getOrElse { ex ->
            AIResult.Error(ex.message ?: "Error de red desconocido")
        }
    }
}
