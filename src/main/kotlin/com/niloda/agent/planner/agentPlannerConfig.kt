package com.niloda.agent.planner

import ai.koog.prompt.llm.LLModel
import com.niloda.plannerConfig

fun agentPlannerConfig(model: LLModel, maxIterations: Int) =
    plannerConfig(
        entityName = "agent",
        systemPrompt = "You are a goal-oriented agent intake planner.",
        maxIterations = maxIterations,
        model = model
    )
