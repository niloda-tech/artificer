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
fun askPetName() {
    ask(
        entityName = "pet",
        lens = Lens(
            name = "name",
            from = { it.name },
            set = { builder, value ->
                builder.copy(name = value)
            }
        ),
        default = "set",
        validator = Validator.requireNonBlank()
    )
}
