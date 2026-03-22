package com.niloda

import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import arrow.core.Either
import arrow.core.left
import arrow.core.right

fun interface Validator<P> {
    suspend fun validate(userResponse: String?, fieldName: String): Either<InvalidResponse, P>

    companion object {

        /** Raises if the response is null or blank; returns the trimmed string as-is. */
        fun requireNonBlank(): Validator<String> =
            Validator { userResponse, fieldName ->
                val trimmed = userResponse?.trim()
                if (trimmed.isNullOrBlank()) InvalidResponse(fieldName, "Response is required").left()
                else trimmed.right()
            }

        /** Parses the response with [parse]; returns error with [errorReason] if parsing returns null. */
        fun <P> parsing(
            errorReason: String = "Invalid format",
            parse: (String) -> P?
        ): Validator<P> =
            Validator { userResponse, fieldName ->
                if (userResponse.isNullOrBlank()) InvalidResponse(fieldName, "Response is required").left()
                else parse(userResponse)?.right() ?: InvalidResponse(fieldName, errorReason).left()
            }

        /** Validates the non-null response against [predicate]; returns error with [errorReason] on failure. */
        fun matching(
            errorReason: String = "Invalid value",
            predicate: (String) -> Boolean
        ): Validator<String> =
            Validator { userResponse, fieldName ->
                if (userResponse.isNullOrBlank()) InvalidResponse(fieldName, "Response is required").left()
                else if (!predicate(userResponse)) InvalidResponse(fieldName, errorReason).left()
                else userResponse.right()
            }

        /** Accepts only values present in [allowed] (case-insensitive). */
        fun oneOf(
            allowed: Set<String>,
            ignoreCase: Boolean = true
        ): Validator<String> {
            val normalized = if (ignoreCase) allowed.map { it.lowercase() }.toSet() else allowed
            return matching(errorReason = "Must be one of: ${allowed.joinToString()}") { response ->
                val candidate = if (ignoreCase) response.lowercase() else response
                candidate in normalized
            }
        }

        /** Validates the response using an LLM with a custom validation prompt. */
        fun fromPrompt(
            promptExecutor: PromptExecutor,
            model: LLModel,
            validationPrompt: String
        ): Validator<String> {
            val agent = ResponseValidatorAgent(promptExecutor, model)
            return Validator { userResponse, fieldName ->
                when (val result = agent.validate(userResponse, validationPrompt)) {
                    is ValidatedResponse.Accepted -> result.value.right()
                    is ValidatedResponse.Null -> InvalidResponse(fieldName, "Response is required").left()
                    is ValidatedResponse.ClarifyingQuestion -> InvalidResponse(fieldName, result.value).left()
                }
            }
        }
    }
}
