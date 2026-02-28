package com.example.petcli.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.prompt.executor.model.PromptExecutor
import com.example.petcli.model.Pet

class QuestionFormatterAgent(
    private val promptExecutor: PromptExecutor,
    private val model: ai.koog.prompt.llm.LLModel
) {
    suspend fun formatQuestion(field: String, currentPet: Pet): String {
        val agent = AIAgent(
            promptExecutor = promptExecutor,
            systemPrompt = """
                You are a CLI prompt formatter.
                Rewrite the requested field prompt into one short, friendly, direct question.
                Return only the final question text.
            """.trimIndent(),
            llmModel = model
        )

        return agent.run(
            """
            Field needed: $field
            Current pet state: $currentPet
            Base prompt: Please provide the pet's $field.
            """.trimIndent()
        ).trim().ifBlank { "Please provide the pet's $field." }
    }
}
