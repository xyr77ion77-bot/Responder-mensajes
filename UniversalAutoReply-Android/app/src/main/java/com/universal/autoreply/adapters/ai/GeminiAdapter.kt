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
 * Adaptador nativo REST para Google Gemini (sin dependencias pesadas).
 */
class GeminiAdapter : AIProviderAdapter {

    override suspend fun generateReply(
        config: AIConfig,
        history: List<ChatTurn>,
        incoming: IncomingMessage
    ): AIResult = withContext(Dispatchers.IO) {
        val base = config.baseUrl.trimEnd('/')
        val endpoint = "$base/models/${config.model}:generateContent?key=${config.apiKey.trim()}"

        val contents = JSONArray().apply {
            history.forEach { turn ->
                val geminiRole = if (turn.role == "assistant") "model" else "user"
                put(
                    JSONObject()
                        .put("role", geminiRole)
                        .put("parts", JSONArray().put(JSONObject().put("text", turn.content)))
                )
            }
            put(
                JSONObject()
                    .put("role", "user")
                    .put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", "${incoming.senderName}: ${incoming.text}"))
                    )
            )
        }

        val payload = JSONObject().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", config.systemPrompt))
                    )
                )
            }
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", config.temperature)
                    .put("maxOutputTokens", config.maxTokens)
            )
        }

        runCatching {
            val response = HttpHelper.postJson(
                urlString = endpoint,
                jsonBody = payload.toString(),
                headers = emptyMap(),
                timeoutSeconds = config.timeoutSeconds
            )
            if (response.code !in 200..299) {
                return@withContext AIResult.Error("HTTP ${response.code}: ${response.body.take(180)}")
            }
            val root = JSONObject(response.body)
            val text = root
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
            if (text.isBlank()) AIResult.Error("Respuesta vacía de Gemini") else AIResult.Success(text)
        }.getOrElse { ex ->
            AIResult.Error(ex.message ?: "Error al conectar con Gemini")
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
