package com.niloda.scaffold

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.option
import com.niloda.scaffold.generators.*
import kotlinx.serialization.json.Json
import java.io.File

class ScaffoldCommand : CliktCommand(name = "scaffold") {

    private val specFile by argument(help = "Path to the JSON spec file")
    private val outputRoot by argument(help = "Output root directory for generated sources").optional()
    private val outputPathOption by option("--output-path", "-o", help = "Output root directory (overrides positional arg)")

    override fun run() {
        val spec = File(specFile)
        val resolvedOutput = outputPathOption ?: outputRoot
            ?: throw UsageError("Provide output path via --output-path or as second argument")
        val output = File(resolvedOutput)
        val resourceRoot = output.parentFile.resolve("resources")

        if (!spec.exists()) {
            echo("Spec file not found: ${spec.absolutePath}", err = true)
            throw com.github.ajalt.clikt.core.Abort()
        }

        val json = Json { ignoreUnknownKeys = true }
        val intakeSpec = json.decodeFromString<IntakeSpec>(spec.readText())
        val e = intakeSpec.entity
        val pkgPath = packageToPath(e.pkg)

        val generated = mutableListOf<String>()

        fun writeFile(relativePath: String, content: String, root: File = output) {
            val file = root.resolve(relativePath)
            file.parentFile.mkdirs()
            file.writeText(content)
            generated.add(file.path)
        }

        writeFile("$pkgPath/model/${e.name}.kt", generateModel(intakeSpec))
        writeFile("$pkgPath/${e.name}IntakeService.kt", generateIntakeService(intakeSpec))
        writeFile("$pkgPath/GoalDriven${e.name}IntakeService.kt", generateGoalDrivenIntakeService(intakeSpec))
        writeFile("$pkgPath/planner/${e.label}PlannerConfig.kt", generatePlannerConfig(intakeSpec))
        writeFile("$pkgPath/PlannerFactories.kt", generatePlannerFactories(intakeSpec))

        for (field in intakeSpec.fields) {
            val fileName = "AskFor${e.name}${field.name.toPascalCase()}.kt"
            writeFile("$pkgPath/questions/$fileName", generateQuestionFile(intakeSpec, field))
        }

        writeFile("$pkgPath/complete/${e.label}EntityComplete.kt", generateEntityComplete(intakeSpec))
        writeFile("${e.propertiesFile}", generateProperties(intakeSpec), root = resourceRoot)

        echo("Generated ${generated.size} files:")
        generated.forEach { echo("  $it") }
        echo()
        echo("── Main.kt wiring snippet ────────────────────────────────────────")
        echo("""
    RunProcessorCommand(
        intakeName = "${intakeSpec.cli.intakeName}",
        service = {
            either<InvalidResponse, ${e.name}> { ${e.name}IntakeService.fromConfig().runIntake() }
                .getOrElse { e -> throw IllegalStateException("Validation failed for ${'$'}{e.fieldName}: ${'$'}{e.reason}") }
        }
    )
""".trimIndent())
        echo("──────────────────────────────────────────────────────────────────")
    }
}
