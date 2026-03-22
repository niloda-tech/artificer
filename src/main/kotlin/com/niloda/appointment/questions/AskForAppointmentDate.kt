package com.niloda.appointment.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.appointment.model.AppointmentBuilder
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<AppointmentBuilder>, processor: GoalOrientedProcessor<AppointmentBuilder>)
fun askAppointmentDate(weights: ActionWeights? = null) {
    ask(
        field =
            toField(
                property = AppointmentBuilder::date,
                entityName = "appointment",
                setValue = { builder: AppointmentBuilder, value: String? ->
                    builder.copy(date = value)
                }
            ),
        default = "set",
    ).validateWith(
        Validator.matching("Date must be in YYYY-MM-DD format") { response -> Regex("""\d{4}-\d{2}-\d{2}""").matches(response.trim()) }
    ).resolveWith(weights = weights)
}
