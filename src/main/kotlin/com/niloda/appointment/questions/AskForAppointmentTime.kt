package com.niloda.appointment.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.appointment.model.AppointmentBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<AppointmentBuilder>, processor: GoalOrientedProcessor<AppointmentBuilder>)
fun askAppointmentTime(weights: ActionWeights? = null) {
    ask(
        field =
            toField(
                property = AppointmentBuilder::time,
                entityName = "appointment",
                setValue = { builder: AppointmentBuilder, value: String? ->
                    builder.copy(time = value)
                }
            ),
        default = "set",
    ).validateWith(
        Validator.oneOf(
        setOf("9:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00")
    )
    ).resolveWith(weights = weights)
}
