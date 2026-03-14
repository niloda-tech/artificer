package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.model.PetBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetName() {
    ask(
        field = Field(
            entityName = "pet",
            name = "name",
            getValue = { it.name },
            setValue = { builder, value ->
                builder.copy(name = value)
            }
        ),
        default = "set",
    ).validateWith(Validator.requireNonBlank())
        .resolveByClarifying()
}
