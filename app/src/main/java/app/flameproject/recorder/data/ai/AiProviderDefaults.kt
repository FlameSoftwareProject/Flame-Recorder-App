package app.flameproject.recorder.data.ai

import app.flameproject.recorder.data.local.AiProviderType

/**
 * Official endpoint and default model for each supported provider.
 */
object AiProviderDefaults {

    fun baseUrl(provider: AiProviderType): String = when (provider) {
        AiProviderType.GOOGLE -> "https://generativelanguage.googleapis.com/v1beta"
        AiProviderType.OPENAI -> "https://api.openai.com/v1"
        AiProviderType.QWEN -> "https://dashscope.aliyuncs.com/compatible-mode/v1"
        AiProviderType.OPENROUTER -> "https://openrouter.ai/api/v1"
        AiProviderType.CUSTOM -> ""
    }

    fun model(provider: AiProviderType): String = when (provider) {
        AiProviderType.GOOGLE -> "gemini-3.1-flash-lite"
        AiProviderType.OPENAI -> "gpt-4o-mini"
        AiProviderType.QWEN -> "qwen-flash"
        AiProviderType.OPENROUTER -> "google/gemma-4-26b-a4b-it"
        AiProviderType.CUSTOM -> "model-id"
    }
}
