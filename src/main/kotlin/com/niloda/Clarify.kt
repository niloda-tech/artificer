package com.niloda

import com.niloda.pet.builder.Buildable

class Clarify<B: Buildable<T, B>, T, V>(
    val maxIterations: Int = 1,
    val processor: GoalOrientedProcessor<B>,
    val validator: Validator<V>,
    val markUnresolvable: (B, String) -> B,
    val field: Field<B, V>,
) : ResolutionStrategy<B, V> {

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
                    ifRight = { return field.on(currentState).withValue(it) }
                )
            iteration++
        }
        return markUnresolvable(currentState, fieldName)
    }

}