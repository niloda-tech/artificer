package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleColor() {
    ask(
        field = Field(
            entityName = "vehicle",
            name = "color",
            getValue = { it.color },
            setValue = { builder, value -> builder.copy(color = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.oneOf(
        setOf("White", "Black", "Silver", "Red", "Blue", "Gray", "Green")
    )
    ).resolveByClarifying()
}
