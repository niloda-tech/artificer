package com.niloda.appointment.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.appointment.model.AppointmentBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<AppointmentBuilder>, processor: GoalOrientedProcessor<AppointmentBuilder>)
fun askAppointmentPatientName(weights: ActionWeights? = null) {
    ask(
        field =
            toField(
                property = AppointmentBuilder::patientName,
                entityName = "appointment",
                setValue = { builder: AppointmentBuilder, value: String? ->
                    builder.copy(patientName = value)
                }
            ),
        default = "set",
    ).validateWith(
        Validator.requireNonBlank()
    ).resolveWith(weights = weights)
}
