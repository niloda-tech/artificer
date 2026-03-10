package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.Lens
import com.niloda.InvalidResponse
import com.niloda.Validator
import com.niloda.ask

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>, raise: Raise<InvalidResponse>)
fun askPetSpecies() {
    ask(
        entityName = "pet",
        lens = Lens(
            name = "species",
            from = { it.species },
            set = { builder, value -> builder.copy(species = value) }
        ),
        default = "set",
        validator = Validator.oneOf(
            setOf(
                "Horse",
                "Cat",
                "Dog",
                "Fish"
            )
        )
    )
}
