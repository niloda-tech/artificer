package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetBreed(weights: ActionWeights? = null) {
    ask(
        field = Field(
            entityName = "pet",
            name = "breed",
            getValue = { it.breed },
            setValue = { builder, value -> builder.copy(breed = value) }
        ),
        default = "set",
        weights = weights,
    ).validateWith(
        Validator.fromPrompt(
            promptExecutor = processor.promptExecutor,
            model = processor.models.validator,
            validationPrompt = """
                The user is describing a pet whose species is already known from context.
                Determine if the user's response is a recognized or plausible breed for that species.
                For example: "Golden Retriever" is valid for a dog, "Siamese" is valid for a cat,
                "Thoroughbred" is valid for a horse, and "Betta" is valid for a fish.
                Accept common breed names, mixed-breed descriptions (e.g. "Lab mix"), and
                well-known variations. Reject responses that are clearly not a breed name
                (e.g. random words, colors, numbers, or names of other animal species).
            """.trimIndent()
        )
    ).resolveByClarifying()
}
