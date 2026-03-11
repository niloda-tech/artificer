package com.niloda

import io.github.cdimascio.dotenv.dotenv
import java.util.Properties

data class AppProperties(
    val apiKey: String,
    val model: String,
    val maxIterations: Int,
    val agentName: String
) {
    companion object {
        fun load(): AppProperties {
            val props = Properties()
            val stream = AppProperties::class.java.classLoader
                .getResourceAsStream("pet-processor.properties")
                ?: error("Missing resource file: pet-processor.properties")
            stream.use(props::load)

            val env = dotenv {
                ignoreIfMalformed = true
                ignoreIfMissing = true
            }

            val apiKey =
                env["ANTHROPIC_KEY"]
//                env["GOOGLE_API_KEY"]
//                ?: System.getenv("GOOGLE_API_KEY")
//                ?: error("GOOGLE_API_KEY is required in .env or environment variables")

            return AppProperties(
                apiKey = apiKey,
//                model = props.getProperty("processor.model", "gemini-2.5-flash"),
                model = props.getProperty("processor.model", "haiku"),
                maxIterations = props.getProperty("processor.maxIterations", "40").toInt(),
                agentName = props.getProperty("processor.agentName", "pet-goap-processor")
            )
        }
    }
}