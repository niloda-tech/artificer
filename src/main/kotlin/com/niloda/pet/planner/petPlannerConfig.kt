package com.niloda.pet.planner

import ai.koog.prompt.llm.LLModel
import com.niloda.plannerConfig

fun petPlannerConfig(model: LLModel, maxIterations: Int) =
    plannerConfig(
        entityName = "pet",
        systemPrompt = "You are a goal-oriented pet intake planner.",
        maxIterations = maxIterations,
        model = model
    )