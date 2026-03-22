package com.niloda.vehicle.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<VehicleBuilder>, processor: GoalOrientedProcessor<VehicleBuilder>)
fun askVehicleModel(weights: ActionWeights? = null) {
    ask(
        field = toField(
            property = VehicleBuilder::model,
            entityName = "vehicle",
            setValue = { builder: VehicleBuilder, value: String? -> builder.copy(model = value) }
        ),
        default = "set",
    ).validateWith(
        Validator.requireNonBlank()
    ).resolveWith(weights = weights)
}
