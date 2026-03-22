package com.niloda.appointment

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import arrow.core.raise.Raise
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.InvalidResponse
import com.niloda.appointment.complete.appointmentComplete
import com.niloda.appointment.model.AppointmentBuilder
import com.niloda.appointment.questions.*
import kotlin.reflect.typeOf

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    context(raise: Raise<InvalidResponse>)
    fun planner(processor: GoalOrientedProcessor<AppointmentBuilder>): GOAPPlanner<AppointmentBuilder> {
        val weights = ActionWeights()

        return goap(typeOf<AppointmentBuilder>()) {
            with(processor) {
                askAppointmentPatientName(weights)
                askAppointmentDoctorName(weights)
                askAppointmentDate(weights)
                askAppointmentTime(weights)
                askAppointmentReason(weights)
                appointmentComplete()
            }
        }
    }

}
