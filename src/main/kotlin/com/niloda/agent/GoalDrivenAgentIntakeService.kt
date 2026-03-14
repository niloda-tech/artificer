package com.niloda.agent

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import com.niloda.agent.model.Agent
import com.niloda.agent.model.AgentBuilder
import com.niloda.agent.planner.agentPlannerConfig

class GoalDrivenAgentIntakeService(private val properties: AppProperties) : AgentIntakeService {

    context(raise: Raise<InvalidResponse>)
    override suspend fun runIntake(initialState: AgentBuilder): Agent {

        val promptExecutor = KoogExecutors.executorFor(properties.provider, properties.apiKey)
        val models = modelConfigFor(properties)
        val entityLabel = "agent"
        val processor = GoalOrientedProcessor(
            promptExecutor = promptExecutor,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName,
            questionFormatterAgent = QuestionFormatterAgent(
                promptExecutor = promptExecutor,
                model = models.formatter,
                analyzeInstruction = "Analyze the 'Current agent state'. If specific details (like name or purpose) are present, use them to make the question more personal and dynamic.",
                entityLabel = entityLabel
            ),
            plannerFactory = { PlannerFactories.planner(it) },
            agentConfigFactory = { agentPlannerConfig(model = models.planner, maxIterations = it) },
            models = models,
            clarificationAgent = ClarificationAgent(
                promptExecutor = promptExecutor,
                model = models.clarifier,
                clarifyingInstruction = "The user's previous answer was invalid. Rephrase the question to clarify what kind of answer is expected, using the current agent state for context.",
                entityLabel = entityLabel
            )
        )

        return processor.run(initialState).build()
    }
}
