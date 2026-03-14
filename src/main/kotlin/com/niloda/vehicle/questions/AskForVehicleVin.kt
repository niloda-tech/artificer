package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleVin() {
    ask(
        field = Field(
            entityName = "vehicle",
            name = "VIN (Vehicle Identification Number)",
            getValue = { it.vin },
            setValue = { builder, value -> builder.copy(vin = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.matching("VIN must be exactly 17 characters") { response -> response.trim().length == 17 }
    ).resolveByClarifying()
}
