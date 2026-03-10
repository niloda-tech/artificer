package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Lens
import com.niloda.Validator
import com.niloda.ask

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetBreed() {
    ask(
        entityName = "pet",
        lens = Lens(
            name = "breed",
            from = { it.breed },
            set = { builder, value -> builder.copy(breed = value) }
        ),
        default = "set",
        validator = Validator.matching{ it == "Cat" },

    )
}
