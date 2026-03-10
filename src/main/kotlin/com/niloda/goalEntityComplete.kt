package com.niloda

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.builder.Buildable

context(planner: GOAPPlannerBuilder<B>)
fun <B:Buildable<*, B>> goalEntityComplete(
    entityName: String,
) {
    planner
        .goal(
            name = "$entityName record complete",
            description = "$entityName has all required fields collected",
            condition = { it: B-> it.isComplete() },
        )
}
