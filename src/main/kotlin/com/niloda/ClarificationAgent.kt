package com.niloda

import ai.koog.agents.ext.tool.AskUser
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel

class ClarificationAgent<B>(
    promptExecutor: PromptExecutor,
    model: LLModel,
    clarifyingInstruction: String,
    entityLabel: String
) {

    private val clarifyingQuestionFormatterAgent = QuestionFormatterAgent<B>(
        promptExecutor = promptExecutor,
        model = model,
        analyzeInstruction = clarifyingInstruction,
        entityLabel = entityLabel
    )

    suspend fun clarify(invalidResponse: InvalidResponse, fieldName: String, currentState: B): String? {
            val clarifyingQuestion = clarifyingQuestionFormatterAgent.formatQuestion(
                field = fieldName,
                currentState = currentState,
                additionalContext = "Invalid Response given: $invalidResponse"
            )
            return AskUser.execute(AskUser.Args(clarifyingQuestion)).trim()
    }
}
