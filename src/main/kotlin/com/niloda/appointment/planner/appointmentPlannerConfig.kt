package com.niloda.appointment.planner

import ai.koog.prompt.llm.LLModel
import com.niloda.plannerConfig

fun appointmentPlannerConfig(model: LLModel, maxIterations: Int) =
    plannerConfig(
        entityName = "appointment",
        systemPrompt = "You are a goal-oriented appointment intake planner.",
        maxIterations = maxIterations,
        model = model
    )
