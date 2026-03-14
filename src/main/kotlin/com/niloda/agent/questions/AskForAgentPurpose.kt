package com.niloda.agent.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.agent.model.AgentBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<AgentBuilder>, processor: GoalOrientedProcessor<AgentBuilder>)
fun askAgentPurpose() {
    ask(
        field = Field(
            entityName = "agent",
            name = "purpose",
            getValue = { it.purpose },
            setValue = { builder, value -> builder.copy(purpose = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.requireNonBlank()
    ).resolveByClarifying()
}
