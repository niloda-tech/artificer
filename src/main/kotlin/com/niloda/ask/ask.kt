package com.niloda.ask

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import arrow.core.Either
import com.niloda.Clarify
import com.niloda.Field
import com.niloda.GoalOrientedProcessor
import com.niloda.ResolutionStrategy
import com.niloda.Validator
import com.niloda.pet.builder.Buildable

class Ask<B : Buildable<T, B>, T, V>(
    val field: Field<B, V>,
    val default: V,
    val actionName: String,
    val planner: GOAPPlannerBuilder<B>,
    val processor: GoalOrientedProcessor<B>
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

            fun resolveWith(
                strategy: ResolutionStrategy<B, V>
            ) {
                planner.action(
                    name = actionName,
                    precondition = { builder -> field.isNullOrBlank(field.getValue(builder)) },
                    belief = { builder -> field.on(builder).withValue(default) },
                ) { _, currentState ->
                    val response = processor.ask(field.name, currentState)
                    val result = validator.validate(response, field.name)
                    when (result) {
                        is Either.Left -> strategy.resolve(result.value, response, currentState, field.name)
                        is Either.Right -> field.on(currentState).withValue(result.value)
                    }
                }
            }
        }
    }
}

context(planner: GOAPPlannerBuilder<B>, processor: GoalOrientedProcessor<B>)
fun <B : Buildable<T, B>, T, V> ask(
    field: Field<B, V>,
    default: V,
    actionName: String = "Ask for ${field.entityName} ${field.name}",
): Ask<B, T, V>.ValidateWith =
    Ask(
        field = field,
        default = default,
        actionName = actionName,
        processor = processor,
        planner = planner
    ).ValidateWith()
