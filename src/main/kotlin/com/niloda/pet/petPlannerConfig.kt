package com.niloda.pet

import com.niloda.plannerConfig

fun petPlannerConfig(maxIterations: Int) =
    plannerConfig(
        entityName = "pet",
        systemPrompt = "You are a goal-oriented pet intake planner.",
        maxIterations = maxIterations
    )