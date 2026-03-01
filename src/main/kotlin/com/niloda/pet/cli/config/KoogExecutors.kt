package com.niloda.pet.cli.config

import ai.koog.prompt.executor.llms.all.simpleGoogleAIExecutor
import ai.koog.prompt.executor.model.PromptExecutor

object KoogExecutors {
    fun googleExecutor(apiKey: String): PromptExecutor = simpleGoogleAIExecutor(apiKey)
}
