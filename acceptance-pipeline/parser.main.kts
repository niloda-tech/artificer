@file:DependsOn("com.google.code.gson:gson:2.11.0")

import com.google.gson.GsonBuilder
import java.io.File

// ---------------------------------------------------------------------------
// GWT Spec Parser -- reads .gwt files from specs/ and emits JSON IR
// ---------------------------------------------------------------------------

data class Directive(
    val keyword: String, // GIVEN, WHEN, THEN, AND
    val resolvedKeyword: String, // AND resolved to its parent keyword
    val text: String,
    val line: Int
)

data class Scenario(
    val name: String,
    val sourceFile: String,
    val startLine: Int,
    val givens: List<DirectiveIR>,
    val whens: List<DirectiveIR>,
    val thens: List<DirectiveIR>
)

data class DirectiveIR(
    val text: String,
    val line: Int,
    val params: Map<String, String> = emptyMap()
)

data class Feature(
    val name: String,
    val description: String,
    val sourceFile: String,
    val scenarios: List<Scenario>
)

fun parseGwtFile(file: File): Feature {
    val lines = file.readLines()
    var featureName = ""
    var featureDescription = ""
    val scenarios = mutableListOf<Scenario>()

    var currentScenarioName: String? = null
    var currentScenarioStartLine = 0
    val currentDirectives = mutableListOf<Directive>()
    var inDescription = false

    for ((index, rawLine) in lines.withIndex()) {
        val lineNum = index + 1
        val line = rawLine.trim()

        when {
            line.startsWith("Feature:") -> {
                featureName = line.removePrefix("Feature:").trim()
                inDescription = true
            }

            line.startsWith("Scenario:") -> {
                inDescription = false
                // Flush previous scenario
                if (currentScenarioName != null) {
                    scenarios.add(buildScenario(currentScenarioName, file.name, currentScenarioStartLine, currentDirectives))
                    currentDirectives.clear()
                }
                currentScenarioName = line.removePrefix("Scenario:").trim()
                currentScenarioStartLine = lineNum
            }

            line.startsWith("GIVEN ") || line.startsWith("WHEN ") ||
            line.startsWith("THEN ") || line.startsWith("AND ") -> {
                inDescription = false
                val keyword = line.substringBefore(" ")
                val text = line.substringAfter(" ").trim()
                currentDirectives.add(Directive(keyword, keyword, text, lineNum))
            }

            inDescription && line.isNotEmpty() -> {
                featureDescription += (if (featureDescription.isEmpty()) "" else " ") + line
            }
        }
    }

    // Flush last scenario
    if (currentScenarioName != null) {
        scenarios.add(buildScenario(currentScenarioName, file.name, currentScenarioStartLine, currentDirectives))
    }

    return Feature(featureName, featureDescription, file.name, scenarios)
}

fun buildScenario(name: String, sourceFile: String, startLine: Int, directives: List<Directive>): Scenario {
    // Resolve AND keywords to their parent
    val resolved = mutableListOf<Directive>()
    var lastKeyword = "GIVEN"
    for (d in directives) {
        if (d.keyword == "AND") {
            resolved.add(d.copy(resolvedKeyword = lastKeyword))
        } else {
            lastKeyword = d.keyword
            resolved.add(d)
        }
    }

    val givens = resolved.filter { it.resolvedKeyword == "GIVEN" }.map { toIR(it) }
    val whens = resolved.filter { it.resolvedKeyword == "WHEN" }.map { toIR(it) }
    val thens = resolved.filter { it.resolvedKeyword == "THEN" }.map { toIR(it) }

    return Scenario(name, sourceFile, startLine, givens, whens, thens)
}

fun toIR(d: Directive): DirectiveIR {
    val params = mutableMapOf<String, String>()

    // Extract quoted string parameters
    val quotedPattern = Regex("\"([^\"]*)\"")
    val quotes = quotedPattern.findAll(d.text).toList()
    quotes.forEachIndexed { i, match ->
        params["quoted_${i}"] = match.groupValues[1]
    }

    // Extract numeric parameters
    val numericPattern = Regex("\\b(\\d+)\\b")
    val numbers = numericPattern.findAll(d.text).toList()
    numbers.forEachIndexed { i, match ->
        params["number_${i}"] = match.groupValues[1]
    }

    // Detect field references
    val fieldPattern = Regex("pet's (\\w+)")
    fieldPattern.find(d.text)?.let {
        params["field"] = it.groupValues[1]
    }

    // Detect "name", "species", "breed", "color", "age" as standalone field refs
    // Use word-boundary regex to avoid false matches (e.g. "the agent" matching "the age")
    val fieldKeywords = listOf("name", "species", "breed", "color", "age")
    for (kw in fieldKeywords) {
        val wordBoundary = Regex("\\bthe $kw\\b|\\babout the $kw\\b")
        if (wordBoundary.containsMatchIn(d.text)) {
            params["field"] = kw
        }
    }

    // Classify directive type
    val text = d.text.lowercase()
    val type = when {
        text.contains("intake process has started") && text.contains("no pet information") -> "intake_started_empty"
        text.contains("intake process has started") -> "intake_started"
        text.contains("agent begins the intake") -> "begin_intake"
        text.contains("agent asks for") && d.resolvedKeyword == "THEN" -> "assert_asks_field"
        text.contains("has asked for") -> "field_asked"
        text.contains("has asked a clarifying question") -> "clarifying_asked"
        text.contains("user responds with") -> "user_responds"
        text.contains("user provides name") -> "user_provides_all"
        text.contains("is recorded") -> "assert_recorded"
        text.contains("asks a clarifying question") -> "assert_clarifies"
        text.contains("complete pet record") -> "assert_complete_record"
        text.contains("question references") -> "assert_question_references"
        text.contains("consecutive invalid responses") -> "repeated_invalid"
        text.contains("evaluates the field") -> "evaluate_field"
        text.contains("marked as unresolvable") && text.contains("without asking") -> "assert_unresolvable_no_ask"
        text.contains("marked as unresolvable") -> "assert_unresolvable"
        text.contains("rephrases the question") -> "assert_rephrases"
        text.contains("invalid value") -> "responds_invalid"
        text.contains("pet's name is") || text.contains("pet's species is") -> "field_preset"
        // --- ask-builder directives ---
        text.contains("field has no value") -> "field_empty"
        text.contains("field already has a value") -> "field_has_value"
        text.contains("resolution strategy is clarification") -> "strategy_clarification"
        text.contains("action weight is the maximum cost") -> "weight_max"
        text.contains("action weights have been configured") && !text.contains("no ") -> "weights_configured"
        text.contains("no action weights have been configured") -> "weights_none"
        text.contains("user provides a valid response") -> "user_provides_valid"
        text.contains("user provides an invalid response") -> "user_provides_invalid"
        text.contains("clarification yields a valid value") -> "clarification_succeeds"
        text.contains("clarification fails to produce") -> "clarification_fails"
        text.contains("action is evaluated") -> "action_evaluated"
        text.contains("planner evaluates the action") && text.contains("precondition") -> "evaluate_precondition"
        text.contains("planner evaluates the action") && text.contains("cost") -> "evaluate_cost"
        text.contains("field is set to the validated value") -> "assert_field_set"
        text.contains("field is set to the clarified value") -> "assert_field_clarified"
        text.contains("outcome is recorded as a success") -> "assert_outcome_success"
        text.contains("outcome is recorded as a clarification") -> "assert_outcome_clarification"
        text.contains("outcome is recorded as unresolvable") -> "assert_outcome_unresolvable"
        text.contains("resolution strategy is invoked") -> "assert_strategy_invoked"
        text.contains("resolved state is returned") -> "assert_resolved_state"
        text.contains("action is not eligible to run") -> "assert_not_eligible"
        text.contains("cost matches the configured weight") -> "assert_cost_matches_weight"
        text.contains("cost is 1.0") -> "assert_cost_default"
        else -> "unknown"
    }
    params["type"] = type

    // Parse user_provides_all: name "Luna", species "Cat", breed "Siamese", color "White", and age 3
    if (type == "user_provides_all") {
        val allPattern = Regex("""name "([^"]*)".*species "([^"]*)".*breed "([^"]*)".*color "([^"]*)".*age (\d+)""")
        allPattern.find(d.text)?.let { m ->
            params["name"] = m.groupValues[1]
            params["species"] = m.groupValues[2]
            params["breed"] = m.groupValues[3]
            params["color"] = m.groupValues[4]
            params["age"] = m.groupValues[5]
        }
    }

    return DirectiveIR(d.text, d.line, params)
}

// ---------------------------------------------------------------------------
// Main
// ---------------------------------------------------------------------------

val specsDir = File(args.getOrElse(0) { "specs" })
val outputDir = File(args.getOrElse(1) { "acceptance-pipeline/ir" })
outputDir.mkdirs()

val gson = GsonBuilder().setPrettyPrinting().create()

val gwtFiles = specsDir.listFiles { f -> f.extension == "gwt" } ?: emptyArray()
if (gwtFiles.isEmpty()) {
    System.err.println("ERROR: No .gwt files found in ${specsDir.absolutePath}")
    System.exit(1)
}

for (file in gwtFiles.sortedBy { it.name }) {
    val feature = parseGwtFile(file)
    val outputFile = File(outputDir, file.nameWithoutExtension + ".json")
    outputFile.writeText(gson.toJson(feature))
    println("Parsed ${file.name} -> ${outputFile.name} (${feature.scenarios.size} scenarios)")
}

println("Parser complete: ${gwtFiles.size} spec files processed.")
