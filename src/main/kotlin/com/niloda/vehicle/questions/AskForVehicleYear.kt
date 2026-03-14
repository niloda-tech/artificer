package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleYear() {
    ask(
        field = Field(
            entityName = "vehicle",
            name = "year of manufacture",
            getValue = { it.year },
            setValue = { builder, value -> builder.copy(year = value) },
            isNullOrBlank = { it == null }
        ),
        default = 1,
    ).validateWith(
        Validator.parsing("Must be a valid year between 1900 and 2030") {
            it.toIntOrNull()?.takeIf { n -> n in 1900..2030 }
        }
    ).resolveByClarifying()
}
