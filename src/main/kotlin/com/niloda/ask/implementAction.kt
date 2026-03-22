package com.niloda.ask

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.ActionWeights
import com.niloda.builder.Buildable

context(askBuilder: AskBuilder<B, T, V>)
fun <B : Buildable<T, B>, T, V> implementAction(
    execute: ActionExecutor<B>,
    planner: GOAPPlannerBuilder<B>,
    weights: ActionWeights?
) {
    with(askBuilder) {
        planner.action(
            name = actionName,
            precondition = { builder -> field.isNullOrBlank(field.getValue(builder)) },
            belief = { builder -> field.on(builder).withValue(default) },
            cost = { _ -> weights?.weightFor(actionName) ?: 1.0 },
            execute = execute::execute
        )
    }
}