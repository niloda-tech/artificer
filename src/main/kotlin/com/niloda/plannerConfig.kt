package com.niloda

import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.google.GoogleModels

fun plannerConfig(
    entityName: String,
    systemPrompt: String,
    maxIterations: Int,
): AIAgentConfig =
    AIAgentConfig(
        prompt = prompt("$entityName-intake-goap") {
            system(systemPrompt)
        },
        model =  GoogleModels.Gemini2_5FlashLite,
        maxAgentIterations = maxIterations
    )
