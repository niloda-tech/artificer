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
fun askPetColor() {
    ask(
        entityName = "pet",
        lens = Lens(
            name = "color",
            from = { it.color },
            set = { builder, value -> builder.copy(color = value) }
        ),
        default = "set",
        validator = Validator.oneOf(
            setOf(
                "White",
                "Orange",
                "Tabby",
                "Black"
            )
        )
    )
}
