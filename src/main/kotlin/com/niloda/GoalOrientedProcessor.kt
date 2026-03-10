package com.niloda

import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.ext.tool.AskUser
import ai.koog.agents.planner.AIAgentPlannerStrategy
import ai.koog.agents.planner.PlannerAIAgent
import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel

open class GoalOrientedProcessor<B>(
    val promptExecutor: PromptExecutor,
    val model: LLModel,
    private val maxIterations: Int,
    private val agentName: String,
    private val questionFormatterAgent: QuestionFormatterAgent<B>,
    private val plannerFactory: (GoalOrientedProcessor<B>) -> GOAPPlanner<B>,
    private val agentConfigFactory: (Int) -> AIAgentConfig,
    val clarificationAgent: ClarificationAgent<B>
) {

    suspend fun run(initialState: B): B {
        val planner = plannerFactory(this)
        val strategy = AIAgentPlannerStrategy(
            name = agentName,
            planner = planner
        )

        val plannerAgent = PlannerAIAgent(
            promptExecutor = promptExecutor,
            agentConfig = agentConfigFactory(maxIterations),
            strategy = strategy
        )

        return plannerAgent.run(initialState)
    }

    suspend fun ask(fieldName: String, currentState: B): String {
        val question = questionFormatterAgent.formatQuestion(fieldName, currentState)
        return AskUser.execute(AskUser.Args(question)).trim()
    }

//    suspend fun validateResponse(answer: String, validationPrompt: String, currentState: B): String? {
//        return responseValidator.validate(answer, validationPrompt, currentState)
//    }

}