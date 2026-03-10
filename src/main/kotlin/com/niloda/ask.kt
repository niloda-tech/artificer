package com.niloda

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.builder.Buildable

context(planner: GOAPPlannerBuilder<B>, processor: GoalOrientedProcessor<B>)
fun <B, T, P> ask(
    entityName: String,
    lens: Lens<B, P>,
    default: P,
    actionName: String = "Ask for $entityName ${lens.name}",
    isNullOrBlank: (P?) -> Boolean = { it?.toString().isNullOrBlank() },
    validator: Validator<P>,
    markUnresolvable: (B, String) -> B = { state, fieldName-> state.unresolvable(fieldName) },
    resolutionStrategy: ResolutionStrategy<B, P> = Clarify(
        maxIterations = 3,
        processor = processor,
        validator =validator,
        markUnresolvable = markUnresolvable,
        lens = lens
    ),
) where B: Buildable<T, B> {
    planner.action(
        name = actionName,
        precondition = { isNullOrBlank(lens.from(it)) },
        belief = { lens.on(it).with(default) },
    ) { _, currentBuilderState ->
        val userResponse = processor
            .ask(lens.name, currentBuilderState)
        validator.validate(userResponse, lens.name)
            .fold(
                ifLeft = { error ->
                    resolutionStrategy
                        .resolve(
                            error = error,
                            userResponse = userResponse,
                            currentState = currentBuilderState,
                            fieldName = lens.name
                        )
                },
                ifRight = {
                    lens
                        .on(currentBuilderState)
                        .with(it)
                }
            )
    }
}

