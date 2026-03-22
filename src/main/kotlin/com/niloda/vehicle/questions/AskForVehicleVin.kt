package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleVin() {
    ask(
        field = toField(
            property = VehicleBuilder::vin,
            entityName = "vehicle",
            name = "VIN (Vehicle Identification Number)",
            setValue = { builder: VehicleBuilder, value: String? -> builder.copy(vin = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.matching("VIN must be exactly 17 characters") { response -> response.trim().length == 17 }
    ).resolveWith()
}
