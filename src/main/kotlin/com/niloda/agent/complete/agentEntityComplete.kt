package com.niloda.agent.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import com.niloda.agent.model.AgentBuilder

context(planner: GOAPPlannerBuilder<AgentBuilder>)
fun agentComplete() {
    goalEntityComplete("Agent")
}
