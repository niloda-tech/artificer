package com.niloda.scaffold.generators

import com.niloda.scaffold.FieldSpec
import com.niloda.scaffold.IntakeSpec
import com.niloda.scaffold.toPascalCase

fun generateQuestionFile(spec: IntakeSpec, field: FieldSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    val funcName = "ask${e.name}${field.name.toPascalCase()}"
    val isList = field.type.startsWith("List<")

    val isNullOrBlankParam = if (isList) {
        ",\n                isNullOrBlank = { it.isNullOrEmpty() }"
    } else if (field.isNullOrBlank != null) {
        ",\n                isNullOrBlank = ${field.isNullOrBlank}"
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
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.Validator
import com.niloda.ask.ask
import com.niloda.ask.toField

context(builder: GOAPPlannerBuilder<${builderName}>, processor: GoalOrientedProcessor<${builderName}>)
fun $funcName(weights: ActionWeights? = null) {
    ask(
        field =
            toField(
                property = ${builderName}::${field.name},
                entityName = "${e.label}",
                setValue = { builder: ${builderName}, value: ${field.type}? ->
                    builder.copy(${field.name} = value)
                }$isNullOrBlankParam
            ),
        default = $defaultLiteral,
    ).validateWith(
        $validatorCode
    ).resolveWith(weights = weights)
}
""".trimIndent() + "\n"
}
