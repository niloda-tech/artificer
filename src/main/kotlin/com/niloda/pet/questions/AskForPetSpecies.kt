package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetSpecies(weights: ActionWeights? = null) {
    ask(
        field = Field(
            entityName = "pet",
            name = "species",
            getValue = { it.species },
            setValue = { builder, value -> builder.copy(species = value) }
        ),
        default = "set",
        weights = weights,
    ).validateWith(
        Validator.oneOf(
            setOf(
                "Horse",
                "Cat",
                "Dog",
                "Fish"
            )
        )
    ).resolveByClarifying()
}
