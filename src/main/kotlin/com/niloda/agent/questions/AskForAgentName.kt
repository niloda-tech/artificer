package com.niloda.agent.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.agent.model.AgentBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<AgentBuilder>, processor: GoalOrientedProcessor<AgentBuilder>)
fun askAgentName() {
    ask(
        field = Field(
            entityName = "agent",
            name = "name",
            getValue = { it.name },
            setValue = { builder, value -> builder.copy(name = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.requireNonBlank()
    ).resolveByClarifying()
}
