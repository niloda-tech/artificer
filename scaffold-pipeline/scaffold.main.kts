@file:DependsOn("com.google.code.gson:gson:2.11.0")

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

// ── Data Model ──────────────────────────────────────────────────────────────

data class IntakeSpec(
    val entity: EntitySpec,
    val fields: List<FieldSpec>,
    val cli: CliSpec
)

data class EntitySpec(
    val name: String,
    val label: String,
    val `package`: String,
    val systemPrompt: String,
    val agentName: String,
    val propertiesFile: String,
    val analyzeInstruction: String,
    val clarifyingInstruction: String
)

data class FieldSpec(
    val name: String,
    val type: String,
    val fieldLabel: String,
    val default: String,
    val validator: ValidatorSpec,
    val isNullOrBlank: String? = null
)

data class ValidatorSpec(
    val kind: String,
    val values: List<String>? = null,
    val errorReason: String? = null,
    val parseExpression: String? = null,
    val predicate: String? = null,
    val validationPrompt: String? = null
)

data class CliSpec(
    val intakeName: String
)

// ── Helpers ─────────────────────────────────────────────────────────────────

fun String.toPascalCase(): String =
    split("_", "-", " ").joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }

fun String.toCamelCase(): String =
    toPascalCase().replaceFirstChar(Char::lowercaseChar)

fun packageToPath(pkg: String): String = pkg.replace('.', '/')

// ── Template Functions ──────────────────────────────────────────────────────

fun generateModel(spec: IntakeSpec): String {
    val e = spec.entity
    val fields = spec.fields.joinToString(",\n    ") { "val ${it.name}: ${it.type}" }
    return """
package ${e.`package`}.model

import com.niloda.builder.Builder

@Builder
data class ${e.name}(
    $fields
)
""".trimIndent() + "\n"
}

fun generateIntakeService(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    return """
package ${e.`package`}

import arrow.core.raise.Raise
import com.niloda.config.AppProperties
import com.niloda.InvalidResponse
import ${e.`package`}.model.${e.name}
import ${e.`package`}.model.${e.name}Builder

interface ${e.name}IntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: ${builderName} = ${builderName}()): ${e.name}

    companion object {
        fun fromConfig(): ${e.name}IntakeService {
            val properties = AppProperties.load("${e.propertiesFile}")
            return GoalDriven${e.name}IntakeService(properties)
        }
    }
}
""".trimIndent() + "\n"
}

fun generateGoalDrivenIntakeService(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    return """
package ${e.`package`}

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import ${e.`package`}.model.${e.name}
import ${e.`package`}.model.${e.name}Builder
import ${e.`package`}.planner.${e.label}PlannerConfig

class GoalDriven${e.name}IntakeService(private val properties: AppProperties) : ${e.name}IntakeService {

    context(raise: Raise<InvalidResponse>)
    override suspend fun runIntake(initialState: ${builderName}): ${e.name} {

        val promptExecutor = KoogExecutors.executorFor(properties.provider, properties.apiKey)
        val models = modelConfigFor(properties)
        val entityLabel = "${e.label}"
        val processor = GoalOrientedProcessor(
            promptExecutor = promptExecutor,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName,
            questionFormatterAgent = QuestionFormatterAgent(
                promptExecutor = promptExecutor,
                model = models.formatter,
                analyzeInstruction = "${e.analyzeInstruction}",
                entityLabel = entityLabel
            ),
            plannerFactory = { PlannerFactories.planner(it) },
            agentConfigFactory = { ${e.label}PlannerConfig(model = models.planner, maxIterations = it) },
            models = models,
            clarificationAgent = ClarificationAgent(
                promptExecutor = promptExecutor,
                model = models.clarifier,
                clarifyingInstruction = "${e.clarifyingInstruction}",
                entityLabel = entityLabel
            )
        )

        return processor.run(initialState).build()
    }
}
""".trimIndent() + "\n"
}

fun generatePlannerConfig(spec: IntakeSpec): String {
    val e = spec.entity
    return """
package ${e.`package`}.planner

import ai.koog.prompt.llm.LLModel
import com.niloda.plannerConfig

fun ${e.label}PlannerConfig(model: LLModel, maxIterations: Int) =
    plannerConfig(
        entityName = "${e.label}",
        systemPrompt = "${e.systemPrompt}",
        maxIterations = maxIterations,
        model = model
    )
""".trimIndent() + "\n"
}

fun generatePlannerFactories(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    val questionImports = spec.fields.joinToString("\n") {
        "import ${e.`package`}.questions.ask${e.name}${it.name.toPascalCase()}"
    }
    val questionCalls = spec.fields.joinToString("\n                ") {
        "ask${e.name}${it.name.toPascalCase()}()"
    }
    return """
package ${e.`package`}

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.InvalidResponse
import ${e.`package`}.complete.${e.label}Complete
$questionImports
import kotlin.reflect.typeOf
import ${e.`package`}.model.${e.name}Builder

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    context(raise: Raise<InvalidResponse>)
    fun planner(processor: GoalOrientedProcessor<${builderName}>): GOAPPlanner<${builderName}> =
        goap(typeOf<${builderName}>()) {
            with(processor) {
                $questionCalls
                ${e.label}Complete()
            }
        }

}
""".trimIndent() + "\n"
}

fun generateQuestionFile(spec: IntakeSpec, field: FieldSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    val funcName = "ask${e.name}${field.name.toPascalCase()}"

    val isNullOrBlankParam = if (field.isNullOrBlank != null) {
        ",\n            isNullOrBlank = ${field.isNullOrBlank}"
    } else ""

    val defaultLiteral = field.default

    val validatorCode = when (field.validator.kind) {
        "requireNonBlank" -> "Validator.requireNonBlank()"
        "oneOf" -> {
            val vals = field.validator.values!!.joinToString("\", \"", "\"", "\"")
            "Validator.oneOf(\n        setOf($vals)\n    )"
        }
        "parsing" -> {
            val reason = field.validator.errorReason ?: "Invalid format"
            val expr = field.validator.parseExpression ?: "it.toIntOrNull()"
            "Validator.parsing(\"$reason\") {\n            $expr\n        }"
        }
        "matching" -> {
            val reason = field.validator.errorReason ?: "Invalid value"
            val pred = field.validator.predicate ?: "{ true }"
            "Validator.matching(\"$reason\") $pred"
        }
        "fromPrompt" -> {
            val prompt = field.validator.validationPrompt ?: ""
            // Indent the prompt nicely
            val indentedPrompt = prompt.trimIndent().lines().joinToString("\n                ")
            """Validator.fromPrompt(
            promptExecutor = processor.promptExecutor,
            model = processor.models.validator,
            validationPrompt = ${"\"\"\""}
                $indentedPrompt
            ${"\"\"\"" }.trimIndent()
        )"""
        }
        else -> error("Unknown validator kind: ${field.validator.kind}")
    }

    return """
package ${e.`package`}.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import ${e.`package`}.model.${builderName}
import com.niloda.GoalOrientedProcessor
import com.niloda.Field
import com.niloda.Validator
import com.niloda.ask.ask

context(builder: GOAPPlannerBuilder<${builderName}>, processor: GoalOrientedProcessor<${builderName}>)
fun $funcName() {
    ask(
        field = Field(
            entityName = "${e.label}",
            name = "${field.fieldLabel}",
            getValue = { it.${field.name} },
            setValue = { builder, value -> builder.copy(${field.name} = value) }$isNullOrBlankParam
        ),
        default = $defaultLiteral,
    ).validateWith(
        $validatorCode
    ).resolveByClarifying()
}
""".trimIndent() + "\n"
}

fun generateEntityComplete(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    return """
package ${e.`package`}.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import ${e.`package`}.model.${builderName}

context(planner: GOAPPlannerBuilder<${builderName}>)
fun ${e.label}Complete() {
    goalEntityComplete("${e.name}")
}
""".trimIndent() + "\n"
}

fun generateProperties(spec: IntakeSpec): String {
    val e = spec.entity
    return """
processor.provider=anthropic
processor.model.planner=haiku
processor.model.formatter=haiku
processor.model.validator=haiku
processor.model.clarifier=haiku
processor.maxIterations=40
processor.agentName=${e.agentName}
""".trimIndent() + "\n"
}

// ── Main ────────────────────────────────────────────────────────────────────

if (args.size < 2) {
    System.err.println("Usage: kotlin scaffold.main.kts <spec.json> <output-root>")
    System.err.println("  e.g. kotlin scaffold.main.kts specs/vehicle.json src/main/kotlin")
    kotlin.system.exitProcess(1)
}

val specFile = File(args[0])
val outputRoot = File(args[1])
val resourceRoot = File(args[1]).parentFile.resolve("resources")

if (!specFile.exists()) {
    System.err.println("Spec file not found: ${specFile.absolutePath}")
    kotlin.system.exitProcess(1)
}

val gson = Gson()
val spec = gson.fromJson(specFile.readText(), IntakeSpec::class.java)
val e = spec.entity
val pkgPath = packageToPath(e.`package`)

val generated = mutableListOf<String>()

fun writeFile(relativePath: String, content: String, root: File = outputRoot) {
    val file = root.resolve(relativePath)
    file.parentFile.mkdirs()
    file.writeText(content)
    generated.add(file.path)
}

// 1. Model
writeFile("$pkgPath/model/${e.name}.kt", generateModel(spec))

// 2. IntakeService
writeFile("$pkgPath/${e.name}IntakeService.kt", generateIntakeService(spec))

// 3. GoalDrivenIntakeService
writeFile("$pkgPath/GoalDriven${e.name}IntakeService.kt", generateGoalDrivenIntakeService(spec))

// 4. PlannerConfig
writeFile("$pkgPath/planner/${e.label}PlannerConfig.kt", generatePlannerConfig(spec))

// 5. PlannerFactories
writeFile("$pkgPath/PlannerFactories.kt", generatePlannerFactories(spec))

// 6. Question files (one per field)
for (field in spec.fields) {
    val fileName = "AskFor${e.name}${field.name.toPascalCase()}.kt"
    writeFile("$pkgPath/questions/$fileName", generateQuestionFile(spec, field))
}

// 7. Entity complete
writeFile("$pkgPath/complete/${e.label}EntityComplete.kt", generateEntityComplete(spec))

// 8. Properties file
writeFile("${e.propertiesFile}", generateProperties(spec), root = resourceRoot)

println("Generated ${generated.size} files:")
generated.forEach { println("  $it") }
println()
println("── Main.kt wiring snippet ────────────────────────────────────────")
println("""
    RunProcessorCommand(
        intakeName = "${spec.cli.intakeName}",
        service = {
            either<InvalidResponse, ${e.name}> { ${e.name}IntakeService.fromConfig().runIntake() }
                .getOrElse { e -> throw IllegalStateException("Validation failed for ${'$'}{e.fieldName}: ${'$'}{e.reason}") }
        }
    )
""".trimIndent())
println("──────────────────────────────────────────────────────────────────")
