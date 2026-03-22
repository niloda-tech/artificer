package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleColor() {
    ask(
        field = toField(
            property = VehicleBuilder::color,
            entityName = "vehicle",
            setValue = { builder: VehicleBuilder, value: String? -> builder.copy(color = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.oneOf(
        setOf("White", "Black", "Silver", "Red", "Blue", "Gray", "Green")
    )
    ).resolveWith()
}
