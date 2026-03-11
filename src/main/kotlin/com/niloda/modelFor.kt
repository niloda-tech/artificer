package com.niloda

import ai.koog.prompt.executor.clients.anthropic.AnthropicModels

fun modelFor(properties: AppProperties) =
//    when (properties.model.lowercase()) {
//    "haiku", -> AnthropicModels.Haiku_4_5
    AnthropicModels.Haiku_4_5
//    "gemini-2.5-flash", "gemini2_5flashlite" -> GoogleModels.Gemini2_5FlashLite
//    else -> GoogleModels.Gemini2_5FlashLite
//}