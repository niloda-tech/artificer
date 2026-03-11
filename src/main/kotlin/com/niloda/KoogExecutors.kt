package com.niloda

import ai.koog.prompt.executor.llms.all.simpleAnthropicExecutor
import ai.koog.prompt.executor.llms.all.simpleGoogleAIExecutor
import ai.koog.prompt.executor.model.PromptExecutor

object KoogExecutors {
    fun googleExecutor(apiKey: String): PromptExecutor =
        simpleGoogleAIExecutor(apiKey)

    fun anthropicExecutor(apiKey: String): PromptExecutor =
        simpleAnthropicExecutor(apiKey)
}