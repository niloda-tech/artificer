package com.niloda.pet.config

import ai.koog.prompt.executor.clients.google.GoogleModels

fun modelFor(properties: AppProperties) = when (properties.model.lowercase()) {
    "gemini-2.5-flash", "gemini2_5flashlite" -> GoogleModels.Gemini2_5FlashLite
    else -> GoogleModels.Gemini2_5FlashLite
}