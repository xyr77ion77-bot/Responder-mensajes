package com.universal.autoreply.adapters.ai

import com.universal.autoreply.core.model.AIProviderPreset
import com.universal.autoreply.core.ports.AIProviderAdapter

object AIProviderFactory {
    private val openAIAdapter = OpenAICompatibleAdapter()
    private val geminiAdapter = GeminiAdapter()
    private val anthropicAdapter = AnthropicAdapter()

    fun get(preset: AIProviderPreset): AIProviderAdapter = when (preset) {
        AIProviderPreset.OPENAI,
        AIProviderPreset.CUSTOM -> openAIAdapter
        AIProviderPreset.GEMINI -> geminiAdapter
        AIProviderPreset.ANTHROPIC -> anthropicAdapter
    }
}
