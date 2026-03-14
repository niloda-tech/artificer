package com.niloda.scaffold

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class InitSpecCommand : CliktCommand(name = "init-spec") {

    private val sourceFile by argument(help = "Path to a .kts file containing a data class")
    private val outputFile by argument(help = "Path for the output JSON spec")

    private val json = Json { prettyPrint = true }

    override fun run() {
        val source = File(sourceFile)
        if (!source.exists()) {
            echo("Source file not found: ${source.absolutePath}", err = true)
            throw com.github.ajalt.clikt.core.Abort()
        }

        val text = source.readText()

        val classNameMatch = Regex("""data\s+class\s+(\w+)\s*\(""").find(text)
            ?: run {
                echo("No data class found in $sourceFile", err = true)
                throw com.github.ajalt.clikt.core.Abort()
            }
        val className = classNameMatch.groupValues[1]
        val label = className.replaceFirstChar { it.lowercase() }

        val fieldRegex = Regex("""val\s+(\w+)\s*:\s*([^,)]+)""")
        val parsedFields = fieldRegex.findAll(text).map { match ->
            val name = match.groupValues[1].trim()
            val type = match.groupValues[2].trim()
            name to type
        }.toList()

        val fields = parsedFields.map { (name, type) ->
            val (validatorKind, default) = when {
                type == "Int" || type == "Long" -> "parsing" to "0"
                type == "Double" || type == "Float" -> "parsing" to "0.0"
                else -> "requireNonBlank" to "\"set\""
            }

            val validator = if (validatorKind == "parsing") {
                val parseExpr = when (type) {
                    "Int" -> "it.toIntOrNull()"
                    "Long" -> "it.toLongOrNull()"
                    "Double" -> "it.toDoubleOrNull()"
                    "Float" -> "it.toFloatOrNull()"
                    else -> "it.toIntOrNull()"
                }
                ValidatorSpec(
                    kind = validatorKind,
                    errorReason = "Must be a valid ${type.lowercase()}",
                    parseExpression = parseExpr
                )
            } else {
                ValidatorSpec(kind = validatorKind)
            }

            FieldSpec(
                name = name,
                type = type,
                fieldLabel = name,
                default = default,
                validator = validator
            )
        }

        val exampleFields = parsedFields.take(2).joinToString(" or ") { it.first }

        val spec = IntakeSpec(
            entity = EntitySpec(
                name = className,
                label = label,
                pkg = "com.niloda.$label",
                systemPrompt = "You are a goal-oriented $label intake planner.",
                agentName = "$label-goap-processor",
                propertiesFile = "$label-processor.properties",
                analyzeInstruction = "Analyze the 'Current $label state'. If specific details (like $exampleFields) are present, use them to make the question more personal and dynamic.",
                clarifyingInstruction = "The user's previous answer was invalid. Rephrase the question to clarify what kind of answer is expected, using the current $label state for context."
            ),
            fields = fields,
            cli = CliSpec(intakeName = "$className intake")
        )

        val out = File(outputFile)
        out.parentFile?.mkdirs()
        out.writeText(json.encodeToString(spec) + "\n")

        echo("Generated spec: ${out.path}")
        echo("  Entity: $className (${parsedFields.size} fields)")
        echo("  Fields: ${parsedFields.joinToString(", ") { it.first }}")
    }
}
