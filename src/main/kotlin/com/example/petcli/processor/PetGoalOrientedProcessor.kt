package com.example.petcli.processor

import ai.koog.agents.planner.AIAgentPlannerStrategy
import ai.koog.agents.planner.PlannerAIAgent
import ai.koog.prompt.executor.model.PromptExecutor
import com.example.petcli.agent.AskUserAgent
import com.example.petcli.agent.QuestionFormatterAgent
import com.example.petcli.config.PlannerFactories
import com.example.petcli.model.Pet

class PetGoalOrientedProcessor(
    private val promptExecutor: PromptExecutor,
    private val model: ai.koog.prompt.llm.LLModel,
    private val maxIterations: Int,
    private val agentName: String
) {
    private val questionFormatterAgent = QuestionFormatterAgent(promptExecutor, model)
    private val askUserAgent = AskUserAgent(promptExecutor, model)

    suspend fun run(initialState: Pet = Pet()): Pet {
        val planner = PlannerFactories.planner(this)
        val strategy = AIAgentPlannerStrategy(
            name = agentName,
            planner = planner
        )

        val plannerAgent = PlannerAIAgent(
            promptExecutor = promptExecutor,
            agentConfig = PlannerFactories.plannerConfig(maxIterations),
            strategy = strategy
        )

        return plannerAgent.run(initialState)
    }

    suspend fun askNonBlankField(field: String, currentPet: Pet): String {
        while (true) {
            val question = questionFormatterAgent.formatQuestion(field, currentPet)
            val answer = askUserAgent.ask(question).trim()
            if (answer.isNotBlank()) return answer
        }
    }

    suspend fun askAge(currentPet: Pet): Int {
        while (true) {
            val question = questionFormatterAgent.formatQuestion("age in years as a whole number", currentPet)
            val answer = askUserAgent.ask(question).trim()
            val parsed = answer.toIntOrNull()
            if (parsed != null && parsed >= 0) return parsed
        }
    }
}
