package com.niloda.appointment

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import com.niloda.appointment.model.Appointment
import com.niloda.appointment.model.AppointmentBuilder
import com.niloda.appointment.planner.appointmentPlannerConfig

class GoalDrivenAppointmentIntakeService(private val properties: AppProperties) : AppointmentIntakeService {

    context(raise: Raise<InvalidResponse>)
    override suspend fun runIntake(initialState: AppointmentBuilder): Appointment {

        val promptExecutor = KoogExecutors.executorFor(properties.provider, properties.apiKey)
        val models = modelConfigFor(properties)
        val entityLabel = "appointment"
        val processor = GoalOrientedProcessor(
            promptExecutor = promptExecutor,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName,
            questionFormatterAgent = QuestionFormatterAgent(
                promptExecutor = promptExecutor,
                model = models.formatter,
                analyzeInstruction = "Analyze the 'Current appointment state'. If specific details (like patient name or doctor) are present, use them to make the question more personal and dynamic.",
                entityLabel = entityLabel
            ),
            plannerFactory = { PlannerFactories.planner(it) },
            agentConfigFactory = { appointmentPlannerConfig(model = models.planner, maxIterations = it) },
            models = models,
            clarificationAgent = ClarificationAgent(
                promptExecutor = promptExecutor,
                model = models.clarifier,
                clarifyingInstruction = "The user's previous answer was invalid. Rephrase the question to clarify what kind of answer is expected, using the current appointment state for context.",
                entityLabel = entityLabel
            )
        )

        return processor.run(initialState).build()
    }
}
