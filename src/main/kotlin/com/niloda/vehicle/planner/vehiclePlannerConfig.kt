package com.niloda.vehicle.planner

import ai.koog.prompt.llm.LLModel
import com.niloda.plannerConfig

fun vehiclePlannerConfig(model: LLModel, maxIterations: Int) =
    plannerConfig(
        entityName = "vehicle",
        systemPrompt = "You are a goal-oriented vehicle intake planner.",
        maxIterations = maxIterations,
        model = model
    )
