//package com.niloda
//
//import ai.koog.agents.core.agent.AIAgentService
//import ai.koog.prompt.executor.model.PromptExecutor
//import ai.koog.prompt.llm.LLModel
//
//class ResponseValidatorAgent(
//    promptExecutor: PromptExecutor,
//    model: LLModel,
//) {
//    private val agentService = AIAgentService.Companion(
//        promptExecutor = promptExecutor,
//        systemPrompt = """
//            You are a response validator.
//            Given a user's response and validation criteria, determine if the response is valid.
//            Reply with exactly "VALID" if the response passes validation.
//            Otherwise, reply with a short clarifying question to help the user provide a valid response.
//        """.trimIndent(),
//        llmModel = model
//    )
//
//    suspend fun validate(invalidResposne: String?, fieldValidationPrompt: String): ValidatedResponse {
//        val result = agentService.createAgentAndRun(
//            """
//            Validation criteria: $fieldValidationPrompt
//            User response: $response
//            """.trimIndent()
//        ).trim()
//
//        return when {
//            response != null && result.equals("VALID", ignoreCase = true) ->
//                ValidatedResponse.Accepted(response)
//            response == null ->
//                ValidatedResponse.Null
//            else ->
//                ValidatedResponse.ClarifyingQuestion(result)
//        }
//    }
//}
//
//sealed interface ValidatedResponse {
//    data class Accepted(val value: String) : ValidatedResponse
//    data object Null: ValidatedResponse
//    data class ClarifyingQuestion(val value: String) : ValidatedResponse
//}
