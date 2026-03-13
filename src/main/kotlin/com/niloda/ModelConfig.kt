package com.niloda

import ai.koog.prompt.executor.clients.anthropic.AnthropicModels
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.llm.LLModel
import com.niloda.config.AppProperties

data class ModelConfig(
    val planner: LLModel,
    val formatter: LLModel,
    val validator: LLModel,
    val clarifier: LLModel
)

fun resolveModel(provider: String, modelName: String): LLModel =
    when (provider.lowercase()) {
        "anthropic" -> when (modelName.lowercase()) {
            "haiku" -> AnthropicModels.Haiku_4_5
            "sonnet" -> AnthropicModels.Sonnet_4_5
            "opus" -> AnthropicModels.Opus_4_5
            else -> error("Unknown Anthropic model: $modelName")
        }
        "google" -> when (modelName.lowercase()) {
            "gemini-flash", "gemini-2.5-flash" -> GoogleModels.Gemini2_5Flash
            "gemini-flash-lite", "gemini-2.5-flash-lite" -> GoogleModels.Gemini2_5FlashLite
            "gemini-pro", "gemini-2.5-pro" -> GoogleModels.Gemini2_5Pro
            else -> error("Unknown Google model: $modelName")
        }
        else -> error("Unknown provider: $provider")
    }

fun modelConfigFor(properties: AppProperties): ModelConfig {
    val provider = properties.provider
    return ModelConfig(
        planner = resolveModel(provider, properties.plannerModel),
        formatter = resolveModel(provider, properties.formatterModel),
        validator = resolveModel(provider, properties.validatorModel),
        clarifier = resolveModel(provider, properties.clarifierModel)
    )
}
