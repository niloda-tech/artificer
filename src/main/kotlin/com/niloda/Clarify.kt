package com.niloda

import com.niloda.pet.builder.Buildable

class Clarify<B, T, P>(
    val maxIterations: Int = 1,
    val processor: GoalOrientedProcessor<B>,
    val validator: Validator<P>,
    val markUnresolvable: (B, String) -> B,
    val lens: Lens<B, P>,
) : ResolutionStrategy<B, P>
        where B : Buildable<T, B> {

    override suspend fun resolve(
        invalidResponse: InvalidResponse,
        userResponse: String?,
        currentState: B,
        fieldName: String
    ): B {
        var iteration = 1
        var currentInvalidResponse: InvalidResponse = invalidResponse
        while (iteration <= maxIterations) {
            println("Iteration: $iteration")
            val clarifiedResponse = processor.clarificationAgent
                .clarify(
                    invalidResponse = currentInvalidResponse,
                    fieldName = fieldName,
                    currentState = currentState
                )
            val secondResponse = validator.validate(clarifiedResponse, fieldName)
            secondResponse
                .fold(
                    ifLeft = { error -> currentInvalidResponse = error },
                    ifRight = { return lens.on(currentState).with(it) }
                )
            iteration++
        }
        return markUnresolvable(currentState, fieldName)
    }

}