package com.niloda.pet

import arrow.core.raise.Raise
import com.niloda.AppProperties
import com.niloda.InvalidResponse

interface PetIntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: PetBuilder = PetBuilder()): Pet

    companion object {
        fun fromConfig(): PetIntakeService {
            val properties = AppProperties.load()
            return GoalDrivenPetIntakeService(properties)
        }
    }
}