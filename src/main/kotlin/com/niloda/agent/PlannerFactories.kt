package com.niloda.agent

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.InvalidResponse
import com.niloda.agent.complete.agentComplete
import com.niloda.agent.questions.askAgentName
import com.niloda.agent.questions.askAgentPurpose
import com.niloda.agent.questions.askAgentTools
import kotlin.reflect.typeOf
import com.niloda.agent.model.AgentBuilder

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    context(raise: Raise<InvalidResponse>)
    fun planner(processor: GoalOrientedProcessor<AgentBuilder>): GOAPPlanner<AgentBuilder> =
        goap(typeOf<AgentBuilder>()) {
            with(processor) {
                askAgentName()
                askAgentPurpose()
                askAgentTools()
                agentComplete()
            }
        }

}
