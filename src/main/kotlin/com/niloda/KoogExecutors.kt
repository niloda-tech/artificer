package com.niloda

import ai.koog.prompt.executor.llms.all.simpleAnthropicExecutor
import ai.koog.prompt.executor.llms.all.simpleGoogleAIExecutor
import ai.koog.prompt.executor.llms.all.simpleOllamaAIExecutor
import ai.koog.prompt.executor.model.PromptExecutor

object KoogExecutors {

    fun executorFor(provider: String, apiKey: String): PromptExecutor =
        when (provider.lowercase()) {
            "anthropic" -> simpleAnthropicExecutor(apiKey)
            "google" -> simpleGoogleAIExecutor(apiKey)
            "ollama" -> simpleOllamaAIExecutor()
            else -> error("Unknown provider: $provider")
        }
}