package com.niloda.vehicle

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.vehicle.complete.vehicleComplete
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.vehicle.questions.*
import kotlin.reflect.typeOf

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    fun planner(processor: GoalOrientedProcessor<VehicleBuilder>): GOAPPlanner<VehicleBuilder> {
        val weights = ActionWeights()
        weights.dependsOn("Ask for vehicle model", "Ask for vehicle make")

        return goap(typeOf<VehicleBuilder>()) {
            with(processor) {
                askVehicleMake(weights)
                askVehicleModel(weights)
                askVehicleYear()
                askVehicleColor()
                askVehicleVin()
                vehicleComplete()
            }
        }
    }

}
