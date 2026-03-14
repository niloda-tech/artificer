package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetColor() {
    ask(
        field = Field(
            entityName = "pet",
            name = "color",
            getValue = { it.color },
            setValue = { builder, value -> builder.copy(color = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.oneOf(
            setOf(
                "White",
                "Orange",
                "Tabby",
                "Black"
            )
        )
    ).resolveByClarifying()
}
