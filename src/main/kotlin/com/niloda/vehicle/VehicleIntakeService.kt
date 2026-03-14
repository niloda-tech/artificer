package com.niloda.vehicle

import arrow.core.raise.Raise
import com.niloda.config.AppProperties
import com.niloda.InvalidResponse
import com.niloda.vehicle.model.Vehicle
import com.niloda.vehicle.model.VehicleBuilder

interface VehicleIntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: VehicleBuilder = VehicleBuilder()): Vehicle

    companion object {
        fun fromConfig(): VehicleIntakeService {
            val properties = AppProperties.load("vehicle-processor.properties")
            return GoalDrivenVehicleIntakeService(properties)
        }
    }
}
