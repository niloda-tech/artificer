package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetColor() {
    ask(
        field = toField(
            property = PetBuilder::color,
            entityName = "pet",
            setValue = { builder: PetBuilder, value: String? ->
                builder.copy(color = value)
            }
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
    ).resolveWith()
}
