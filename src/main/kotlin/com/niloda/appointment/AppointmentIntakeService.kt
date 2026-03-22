package com.niloda.appointment

import arrow.core.raise.Raise
import com.niloda.config.AppProperties
import com.niloda.InvalidResponse
import com.niloda.appointment.model.Appointment
import com.niloda.appointment.model.AppointmentBuilder

interface AppointmentIntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: AppointmentBuilder = AppointmentBuilder()): Appointment

    companion object {
        fun fromConfig(): AppointmentIntakeService {
            val properties = AppProperties.load("appointment-processor.properties")
            return GoalDrivenAppointmentIntakeService(properties)
        }
    }
}
