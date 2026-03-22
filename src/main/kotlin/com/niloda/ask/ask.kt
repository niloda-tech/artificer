package com.niloda.ask

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.*
import com.niloda.builder.Buildable

data class AskBuilder<B : Buildable<T, B>, T, V>(
    val field: Field<B, T, V>,
    val default: V,
    val actionName: String,
) {
    fun validateWith(validator: Validator<V>): ValidatedAskBuilder<B, T, V> =
        ValidatedAskBuilder(this, validator)
}

data class ValidatedAskBuilder<B : Buildable<T, B>, T, V>(
    val askBuilder: AskBuilder<B, T, V>,
    val validator: Validator<V>,
) {

    context(processor: GoalOrientedProcessor<B>, planner: GOAPPlannerBuilder<B>)
    fun resolveWith(
        weights: ActionWeights? = null,
        markUnresolvable: (B, String) -> B = { state, fieldName -> state.unresolvable(fieldName) },
        strategy: (ValidatedAskBuilder<B,T,V>)->ResolutionStrategy<B, V> = {
            clarify(markUnresolvable)
        }
    ) {
        with(askBuilder) {
            implementAction(
                planner = planner,
                weights = weights,
                execute = strategy(this@ValidatedAskBuilder).executor(validator, weights)
            )
        }
    }

}

fun <B : Buildable<T, B>, T, V> ask(
    field: Field<B, T, V>,
    default: V,
    actionName: String = "Ask for ${field.entityName} ${field.name}",
): AskBuilder<B, T, V> =
    AskBuilder(
        field = field,
        default = default,
        actionName = actionName,
    )

