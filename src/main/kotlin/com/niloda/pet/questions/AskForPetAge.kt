package com.niloda.pet.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.pet.model.PetBuilder

context(builder: GOAPPlannerBuilder<PetBuilder>, processor: GoalOrientedProcessor<PetBuilder>)
fun askPetAge() {
    ask(
        field = Field(
            entityName = "pet",
            name = "age in years as a whole number",
            getValue = { it.age },
            setValue = { builder, value -> builder.copy(age = value) },
            isNullOrBlank = { it == null }
        ),
        default = 1,
    ).validateWith(
        Validator.parsing("Must be a non-negative integer") {
            it.toIntOrNull()?.takeIf { n -> n >= 0 }
        }
    ).resolveByClarifying()
}
