package com.niloda.ask

import ai.koog.agents.core.agent.context.AIAgentFunctionalContext
import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import arrow.core.Either
import com.niloda.ActionOutcome
import com.niloda.ActionWeights
import com.niloda.Clarify
import com.niloda.Field
import com.niloda.GoalOrientedProcessor
import com.niloda.ResolutionStrategy
import com.niloda.Validator
import com.niloda.builder.Buildable

class Ask<B : Buildable<T, B>, T, V>(
    val field: Field<B, V>,
    val default: V,
    val actionName: String,
    val planner: GOAPPlannerBuilder<B>,
    val processor: GoalOrientedProcessor<B>,
    val weights: ActionWeights?,
) {
    inner class ValidateWith {

        fun validateWith(validator: Validator<V>): Resolvable =
            Resolvable(validator)

        inner class Resolvable(val validator: Validator<V>) {
            fun resolveByClarifying(
                markUnresolvable: (B, String) -> B = { state, fieldName -> state.unresolvable(fieldName) },
                strategy: ResolutionStrategy<B, V> = Clarify(
                    maxIterations = 3,
                    processor = processor,
                    validator = validator,
                    markUnresolvable = markUnresolvable,
                    field = field
                )
            ) = resolveWith(strategy)

            fun resolveWith(strategy: ResolutionStrategy<B, V>) {
                implementAction(
                    execute = createExecute(strategy)
                )
            }

            fun createExecute(strategy: ResolutionStrategy<B, V>): suspend (AIAgentFunctionalContext, B) -> B {

                val weights: ActionWeights? = weights
                val processor: GoalOrientedProcessor<B> = processor
                val validator: Validator<V> = validator
                val field: Field<B, V> = field
                val actionName: String = actionName

                return { _, currentState ->

                    val blocked = weights != null && weights.weightFor(actionName) == Double.MAX_VALUE

                    val (outcome, newState) = if (blocked) {
                        ActionOutcome.UNRESOLVABLE to currentState.unresolvable(field.name)
                    } else {
                        val response = processor.ask(field.name, currentState)
                        val result = validator.validate(response, field.name)
                        when (result) {
                            is Either.Left -> {
                                val resolved = strategy.resolve(result.value, response, currentState, field.name)
                                val resolvedOutcome = if (field.isNullOrBlank(field.getValue(resolved)))
                                    ActionOutcome.UNRESOLVABLE else ActionOutcome.CLARIFICATION
                                resolvedOutcome to resolved
                            }

                            is Either.Right ->
                                ActionOutcome.SUCCESS to field.on(currentState).withValue(result.value)
                        }
                    }

                    weights?.recordOutcome(actionName, outcome)
                    newState
                }
            }

            private fun implementAction(execute: suspend (AIAgentFunctionalContext, B) -> B) {

                planner.action(
                    name = actionName,
                    precondition = { builder -> field.isNullOrBlank(field.getValue(builder)) },
                    belief = { builder -> field.on(builder).withValue(default) },
                    cost = { _ -> weights?.weightFor(actionName) ?: 1.0 },
                    execute = execute
                )
            }
        }
    }
}

context(planner: GOAPPlannerBuilder<B>, processor: GoalOrientedProcessor<B>)
fun <B : Buildable<T, B>, T, V> ask(
    field: Field<B, V>,
    default: V,
    actionName: String = "Ask for ${field.entityName} ${field.name}",
    weights: ActionWeights? = null,
): Ask<B, T, V>.ValidateWith =
    Ask(
        field = field,
        default = default,
        actionName = actionName,
        processor = processor,
        planner = planner,
        weights = weights,
    ).ValidateWith()
