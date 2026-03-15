package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleYear() {
    ask(
        field = toField(
            property = VehicleBuilder::year,
            entityName = "vehicle",
            name = "year of manufacture",
            setValue = { builder: VehicleBuilder, value: Int? -> builder.copy(year = value) },
            isNullOrBlank = { it == null }
        ),
        default = 1,
    ).validateWith(
        Validator.parsing("Must be a valid year between 1900 and 2030") {
            it.toIntOrNull()?.takeIf { n -> n in 1900..2030 }
        }
    ).resolveWith()
}
