package com.niloda.config

import io.github.cdimascio.dotenv.dotenv
import java.util.Properties

data class AppProperties(
    val apiKey: String,
    val provider: String,
    val plannerModel: String,
    val formatterModel: String,
    val validatorModel: String,
    val clarifierModel: String,
    val maxIterations: Int,
    val agentName: String
) {
    companion object {
        fun load(propertiesFile: String = "pet-processor.properties"): AppProperties {
            val props = Properties()
            val stream = AppProperties::class.java.classLoader
                .getResourceAsStream(propertiesFile)
                ?: error("Missing resource file: $propertiesFile")
            stream.use(props::load)

            val provider = props.getProperty("processor.provider", "anthropic")

            val env = dotenv {
                ignoreIfMalformed = true
                ignoreIfMissing = true
            }

            val apiKey = when (provider.lowercase()) {
                "anthropic" -> env["ANTHROPIC_KEY"]
                    ?: error("ANTHROPIC_KEY is required in .env or environment variables")
                "google" -> env["GOOGLE_API_KEY"]
                    ?: error("GOOGLE_API_KEY is required in .env or environment variables")
                "ollama" -> ""
                else -> error("Unknown provider: $provider")
            }

            val defaultModel = "haiku"

            return AppProperties(
                apiKey = apiKey,
                provider = provider,
                plannerModel = props.getProperty("processor.model.planner", defaultModel),
                formatterModel = props.getProperty("processor.model.formatter", defaultModel),
                validatorModel = props.getProperty("processor.model.validator", defaultModel),
                clarifierModel = props.getProperty("processor.model.clarifier", defaultModel),
                maxIterations = props.getProperty("processor.maxIterations", "40").toInt(),
                agentName = props.getProperty("processor.agentName", "pet-goap-processor")
            )
        }
    }
}