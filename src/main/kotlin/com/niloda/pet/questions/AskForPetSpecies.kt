package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetSpecies(weights: ActionWeights? = null) {
    ask(
        field =
            toField(
                property = PetBuilder::species,
                entityName = "pet",
                setValue = { builder: PetBuilder, value: String? ->
                    builder.copy(species = value)
                }
            ),
        default = "set",
    ).validateWith(
        Validator.oneOf(
            setOf(
                "Horse",
                "Cat",
                "Dog",
                "Fish"
            )
        )
    ).resolveWith(weights = weights)
}
