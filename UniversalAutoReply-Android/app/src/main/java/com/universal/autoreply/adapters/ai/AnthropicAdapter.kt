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
 * Adaptador ligero REST para Anthropic Messages API.
 */
class AnthropicAdapter : AIProviderAdapter {

    override suspend fun generateReply(
        config: AIConfig,
        history: List<ChatTurn>,
        incoming: IncomingMessage
    ): AIResult = withContext(Dispatchers.IO) {
        val endpoint = config.baseUrl.trimEnd('/') + "/messages"

        val messages = JSONArray().apply {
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
            put("max_tokens", config.maxTokens)
            put("temperature", config.temperature)
            if (config.systemPrompt.isNotBlank()) {
                put("system", config.systemPrompt)
            }
            put("messages", messages)
        }

        runCatching {
            val response = HttpHelper.postJson(
                urlString = endpoint,
                jsonBody = payload.toString(),
                headers = mapOf(
                    "x-api-key" to config.apiKey.trim(),
                    "anthropic-version" to "2023-06-01"
                ),
                timeoutSeconds = config.timeoutSeconds
            )
            if (response.code !in 200..299) {
                return@withContext AIResult.Error("HTTP ${response.code}: ${response.body.take(180)}")
            }
            val root = JSONObject(response.body)
            val text = root
                .getJSONArray("content")
                .getJSONObject(0)
                .getString("text")
                .trim()
            if (text.isBlank()) AIResult.Error("Respuesta vacía de Anthropic") else AIResult.Success(text)
        }.getOrElse { ex ->
            AIResult.Error(ex.message ?: "Error al conectar con Anthropic")
        }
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
}
