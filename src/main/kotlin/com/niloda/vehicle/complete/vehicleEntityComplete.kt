package com.niloda.vehicle.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import com.niloda.vehicle.model.VehicleBuilder

context(planner: GOAPPlannerBuilder<VehicleBuilder>)
fun vehicleComplete() {
    goalEntityComplete("Vehicle")
}
