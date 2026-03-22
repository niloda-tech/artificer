package com.niloda.ask

import ai.koog.agents.core.agent.context.AIAgentFunctionalContext
import arrow.core.Either
import com.niloda.ActionOutcome
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.ResolutionStrategy
import com.niloda.Validator
import com.niloda.builder.Buildable

context(validatedAsk: AskBuilder<B, T, V>, processor: GoalOrientedProcessor<B>)
fun <B: Buildable<T, B>, T, V>ResolutionStrategy<B, V>.executor(
    validator: Validator<V>,
    weights: ActionWeights?
) = ActionExecutor { _: AIAgentFunctionalContext, b: B ->
    with(validatedAsk) {
        val blocked = weights != null && weights.weightFor(actionName) == Double.MAX_VALUE
        val (outcome, newState) = if (blocked) {
            ActionOutcome.UNRESOLVABLE to b.unresolvable(field.name)
        } else {
            val response = processor.ask(field.name, b)
            val result = validator.validate(response, field.name)
            when (result) {
                is Either.Left -> {
                    val resolved = resolve(result.value, response, b, field.name)
                    val resolvedOutcome = if (field.isNullOrBlank(field.getValue(resolved)))
                        ActionOutcome.UNRESOLVABLE else ActionOutcome.CLARIFICATION
                    resolvedOutcome to resolved
                }

                is Either.Right ->
                    ActionOutcome.SUCCESS to field.on(b).withValue(result.value)
            }
        }
        weights?.recordOutcome(actionName, outcome)
        newState
    }
}