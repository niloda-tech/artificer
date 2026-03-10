package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Lens
import com.niloda.Validator
import com.niloda.ask
import com.niloda.pet.PetBuilder

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetAge() {
    ask(
        entityName = "pet",
        lens = Lens(
            name = "age in years as a whole number",
            from = { it.age },
            set = { builder, value -> builder.copy(age = value) }
        ),
        default = 1,
        isNullOrBlank = { it == null },
        validator = Validator.parsing("Must be a non-negative integer") {
            it.toIntOrNull()?.takeIf { n -> n >= 0 }
        },
    )
}
