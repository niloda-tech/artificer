#!/usr/bin/env kotlin

import java.io.File

val specsDir = File("specs")
val filter = args.firstOrNull()

val gwtFiles = specsDir.listFiles { f -> f.extension == "gwt" }
    ?.filter { filter == null || it.nameWithoutExtension.contains(filter, ignoreCase = true) }
    ?.sorted()
    ?: emptyList()

if (gwtFiles.isEmpty()) {
    println("No .gwt files found" + if (filter != null) " matching '$filter'" else "")
    kotlin.system.exitProcess(1)
}

fun scenarioIcon(name: String): String {
    val lower = name.lowercase()
    return when {
        lower.contains("after clarification") || lower.startsWith("agent clarifies") -> "🔄"
        lower.startsWith("agent rejects") || lower.startsWith("agent gives up") -> "❌"
        lower.startsWith("agent accepts") || lower.startsWith("agent asks") ||
            lower.startsWith("agent collects") || lower.startsWith("agent personalizes") -> "✅"
        else -> "📋"
    }
}

fun formatGwtLine(line: String): String {
    val trimmed = line.trim()
    val keyword = listOf("GIVEN", "WHEN", "THEN", "AND").firstOrNull { trimmed.startsWith("$it ") }
        ?: return trimmed

    var rest = trimmed.removePrefix(keyword).trimStart()

    // Wrap bare trailing numbers in backticks FIRST (e.g. "age 5" -> "age `5`")
    // Only match numbers NOT inside quotes
    rest = rest.replace(Regex("""(?<!")(\b\d+\b)(?!")""")) { "`${it.groupValues[1]}`" }

    // Wrap quoted values in backticks
    rest = rest.replace(Regex("""(?<!`)("(?:[^"\\]|\\.)*")(?!`)""")) { "`${it.groupValues[1]}`" }

    return "**$keyword** $rest  "
}

val generated = mutableListOf<String>()

for (gwtFile in gwtFiles) {
    val lines = gwtFile.readLines()
    val output = StringBuilder()
    var inDescription = false
    var firstScenario = true
    var hasDescription = false

    for (line in lines) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("Feature:") -> {
                output.appendLine("# $trimmed")
                output.appendLine()
                inDescription = true
            }
            inDescription && trimmed.startsWith("Scenario:") -> {
                inDescription = false
                if (hasDescription) output.appendLine()
                output.appendLine("---")
                output.appendLine()
                val name = trimmed.removePrefix("Scenario:").trim()
                output.appendLine("### ${scenarioIcon(name)} $name")
                output.appendLine()
                firstScenario = false
            }
            inDescription && trimmed.isNotEmpty() -> {
                output.appendLine("> $trimmed")
                hasDescription = true
            }
            !inDescription && trimmed.startsWith("Scenario:") -> {
                if (!firstScenario) {
                    output.appendLine()
                    output.appendLine("---")
                    output.appendLine()
                }
                val name = trimmed.removePrefix("Scenario:").trim()
                output.appendLine("### ${scenarioIcon(name)} $name")
                output.appendLine()
                firstScenario = false
            }
            trimmed.startsWith("GIVEN ") || trimmed.startsWith("WHEN ") ||
                trimmed.startsWith("THEN ") || trimmed.startsWith("AND ") -> {
                output.appendLine(formatGwtLine(trimmed))
            }
            // skip blank lines / other lines
        }
    }

    val outFile = File(specsDir, "preview/${gwtFile.nameWithoutExtension}.md")
    outFile.writeText(output.toString().trimEnd() + "\n")
    generated.add(outFile.name)
    println("Generated: ${outFile.path}")
}

println("\n${generated.size} file(s) generated: ${generated.joinToString(", ")}")