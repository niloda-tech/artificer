package com.niloda

import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.llm.LLModel

fun plannerConfig(
    entityName: String,
    systemPrompt: String,
    maxIterations: Int,
    model: LLModel,
): AIAgentConfig =
    AIAgentConfig(
        prompt = prompt("$entityName-intake-goap") {
            system(systemPrompt)
        },
        model = model,
        maxAgentIterations = maxIterations
    )
