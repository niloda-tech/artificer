package com.niloda.vehicle

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import com.niloda.GoalOrientedProcessor
import com.niloda.vehicle.complete.vehicleComplete
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.vehicle.questions.*
import kotlin.reflect.typeOf

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    fun planner(processor: GoalOrientedProcessor<VehicleBuilder>): GOAPPlanner<VehicleBuilder> =
        goap(typeOf<VehicleBuilder>()) {
            with(processor) {
                askVehicleMake()
                askVehicleModel()
                askVehicleYear()
                askVehicleColor()
                askVehicleVin()
                vehicleComplete()
            }
        }

}
