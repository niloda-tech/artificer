package com.niloda.agent.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.agent.model.AgentBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<AgentBuilder>, processor: GoalOrientedProcessor<AgentBuilder>)
fun askAgentTools() {
    ask(
        field = Field(
            entityName = "agent",
            name = "tools",
            getValue = { it.tools },
            setValue = { builder, value -> builder.copy(tools = value) },
            isNullOrBlank = { it.isNullOrEmpty() }
        ),
        default = emptyList(),
    ).validateWith(
        Validator.parsing("Must provide at least one value") {
            it.split(",").map(String::trim).filter(String::isNotBlank).ifEmpty { null }
        }
    ).resolveByClarifying()
}
