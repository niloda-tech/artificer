package com.niloda.appointment.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import com.niloda.appointment.model.AppointmentBuilder

context(planner: GOAPPlannerBuilder<AppointmentBuilder>)
fun appointmentComplete() {
    goalEntityComplete("Appointment")
}
