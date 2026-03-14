package com.niloda.scaffold

fun generateModel(spec: IntakeSpec): String {
    val e = spec.entity
    val fields = spec.fields.joinToString(",\n    ") { "val ${it.name}: ${it.type}" }
    return """
package ${e.pkg}.model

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
package ${e.pkg}

import arrow.core.raise.Raise
import com.niloda.config.AppProperties
import com.niloda.InvalidResponse
import ${e.pkg}.model.${e.name}
import ${e.pkg}.model.${e.name}Builder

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
package ${e.pkg}

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import ${e.pkg}.model.${e.name}
import ${e.pkg}.model.${e.name}Builder
import ${e.pkg}.planner.${e.label}PlannerConfig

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
package ${e.pkg}.planner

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
        "import ${e.pkg}.questions.ask${e.name}${it.name.toPascalCase()}"
    }
    val questionCalls = spec.fields.joinToString("\n                ") {
        "ask${e.name}${it.name.toPascalCase()}()"
    }
    return """
package ${e.pkg}

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.InvalidResponse
import ${e.pkg}.complete.${e.label}Complete
$questionImports
import kotlin.reflect.typeOf
import ${e.pkg}.model.${e.name}Builder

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
    val isList = field.type.startsWith("List<")

    val isNullOrBlankParam = if (isList) {
        ",\n            isNullOrBlank = { it.isNullOrEmpty() }"
    } else if (field.isNullOrBlank != null) {
        ",\n            isNullOrBlank = ${field.isNullOrBlank}"
    } else ""

    val defaultLiteral = if (isList) "emptyList()" else field.default

    val validatorCode = if (isList) {
        """Validator.parsing("Must provide at least one value") {
            it.split(",").map(String::trim).filter(String::isNotBlank).ifEmpty { null }
        }"""
    } else when (field.validator.kind) {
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
package ${e.pkg}.questions

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import ${e.pkg}.model.${builderName}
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
package ${e.pkg}.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import ${e.pkg}.model.${builderName}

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
