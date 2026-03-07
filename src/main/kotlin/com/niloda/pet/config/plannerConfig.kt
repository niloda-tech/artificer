package com.niloda.pet.config

import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.google.GoogleModels

fun plannerConfig(maxIterations: Int): AIAgentConfig =
    AIAgentConfig(
        prompt = prompt("pet-intake-goap") {
            system("You are a goal-oriented pet intake planner.")
        },
        model = GoogleModels.Gemini2_5FlashLite,
        maxAgentIterations = maxIterations
    )