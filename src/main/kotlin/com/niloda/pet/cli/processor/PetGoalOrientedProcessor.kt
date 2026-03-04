package com.niloda.pet.cli.processor

import ai.koog.agents.ext.tool.AskUser
import ai.koog.agents.planner.AIAgentPlannerStrategy
import ai.koog.agents.planner.PlannerAIAgent
import ai.koog.prompt.executor.model.PromptExecutor
import com.niloda.pet.agentdriven.QuestionFormatterAgent
import com.niloda.pet.config.PlannerFactories
import com.niloda.pet.Pet

class PetGoalOrientedProcessor(
    private val promptExecutor: PromptExecutor,
    private val model: ai.koog.prompt.llm.LLModel,
    private val maxIterations: Int,
    private val agentName: String
) {
    private val questionFormatterAgent = QuestionFormatterAgent(promptExecutor, model)

    suspend fun run(initialState: Pet = Pet.builder().build()): Pet {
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
            val answer = AskUser.execute(AskUser.Args(question)).trim()
            if (answer.isNotBlank()) return answer
        }
    }

    suspend fun askAge(currentPet: Pet): Int {
        while (true) {
            val question = questionFormatterAgent.formatQuestion("age in years as a whole number", currentPet)
            val answer = AskUser.execute(AskUser.Args(question)).trim()
            val parsed = answer.toIntOrNull()
            if (parsed != null && parsed >= 0) return parsed
        }
    }
}
