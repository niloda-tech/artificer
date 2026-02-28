package com.example.petcli.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.ext.tool.AskUser
import ai.koog.prompt.executor.model.PromptExecutor

class AskUserAgent(
    private val promptExecutor: PromptExecutor,
    private val model: ai.koog.prompt.llm.LLModel
) {
    suspend fun ask(question: String): String {
        val agent = AIAgent(
            promptExecutor = promptExecutor,
            systemPrompt = """
                You are an input collection agent.
                Always call the __ask_user__ tool exactly once using the provided message.
                Return only the user's exact response text.
            """.trimIndent(),
            llmModel = model,
            toolRegistry = ToolRegistry {
                tool(AskUser)
            }
        )

        return agent.run("Ask this exact question to the user: $question").trim()
    }
}
