package com.niloda.pet.agentdriven

import ai.koog.agents.core.agent.AIAgentService
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import com.niloda.pet.Pet
import com.niloda.pet.PetBuilder

class QuestionFormatterAgent(
    promptExecutor: PromptExecutor,
    model: LLModel
) {
    private val agentService = AIAgentService.Companion(
        promptExecutor = promptExecutor,
        systemPrompt = """
            You are a CLI prompt formatter.
            Rewrite the requested field prompt into one short, friendly, direct question.
            Analyze the 'Current pet state'. If specific details (like name or type) are present, use them to make the question more personal and dynamic.
            Return only the final question text.
        """.trimIndent(),
        llmModel = model
    )

    suspend fun formatQuestion(field: String, currentPet: PetBuilder): String {
        return agentService.createAgentAndRun(
            """
            Field needed: $field
            Current pet state: $currentPet
            Base prompt: Please provide the pet's $field.
            """.trimIndent()
        ).trim().ifBlank { "Please provide the pet's $field." }
    }
}