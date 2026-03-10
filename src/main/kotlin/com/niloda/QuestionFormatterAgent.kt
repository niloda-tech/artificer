package com.niloda

import ai.koog.agents.core.agent.AIAgentService
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel

class QuestionFormatterAgent<T>(
    promptExecutor: PromptExecutor,
    model: LLModel,
    analyzeInstruction: String,
    private val entityLabel: String
) {
    private val agentService = AIAgentService.Companion(
        promptExecutor = promptExecutor,
        systemPrompt = """
            You are a CLI prompt formatter.
            Rewrite the requested field prompt into one short, friendly, direct question.
            $analyzeInstruction
            Return only the final question text.
        """.trimIndent(),
        llmModel = model
    )

    suspend fun formatQuestion(
        field: String,
        currentState: T,
        additionalContext: String = ""
    ): String {
        return agentService.createAgentAndRun(
            """
            Field needed: $field
            Current $entityLabel state: $currentState
            ${if(additionalContext.isNotBlank()) "Additional context: $additionalContext" else ""}
            Base prompt: Please provide the ${entityLabel}'s $field.
            """.trimIndent()
        ).trim().ifBlank { "Please provide the ${entityLabel}'s $field." }
    }
}