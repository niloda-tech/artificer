package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleMake() {
    ask(
        field = Field(
            entityName = "vehicle",
            name = "make",
            getValue = { it.make },
            setValue = { builder, value -> builder.copy(make = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.requireNonBlank()
    ).resolveByClarifying()
}
