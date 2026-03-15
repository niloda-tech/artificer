package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField
import com.niloda.pet.model.PetBuilder

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetAge() {
    ask(
        field =
            toField(
                property = PetBuilder::age,
                entityName = "pet",
                setValue = { builder: PetBuilder, value: Int? ->
                    builder.copy(age = value)
                }
            ),

        default = 1,
    ).validateWith(
        Validator.parsing("Must be a non-negative integer") {
            it.toIntOrNull()?.takeIf { n -> n >= 0 }
        }
    ).resolveWith()
}
