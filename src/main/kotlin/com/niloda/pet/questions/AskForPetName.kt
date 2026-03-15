package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetName() {
    ask(
        field = toField(
            property = PetBuilder::name,
            entityName = "pet",
            setValue = { builder: PetBuilder, value: String? ->
                builder.copy(name = value)
            }
        ),
        default = "set",
    ).validateWith(Validator.requireNonBlank())
        .resolveWith()
}

