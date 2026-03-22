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

    // Detect field references (pet's X or vehicle's X or appointment's X)
    val fieldPattern = Regex("(?:pet|vehicle|appointment)'s (\\w+)")
    fieldPattern.find(d.text)?.let {
        params["field"] = it.groupValues[1]
    }

    // Detect standalone field refs for pet, vehicle, and appointment fields
    // Use word-boundary regex to avoid false matches (e.g. "the agent" matching "the age")
    val fieldKeywords = listOf("name", "species", "breed", "color", "age", "make", "model", "year", "vin", "patientName", "doctorName", "date", "time", "reason")
    for (kw in fieldKeywords) {
        val wordBoundary = Regex("\\bthe $kw\\b|\\babout the $kw\\b")
        if (wordBoundary.containsMatchIn(d.text)) {
            params["field"] = kw
        }
    }

    // --- Scaffold-specific parameter extraction ---
    val originalText = d.text

    // Entity name from "entity \"Appointment\""
    val entityNamePattern = Regex("""entity "([^"]+)"""")
    entityNamePattern.find(originalText)?.let {
        params["entity_name"] = it.groupValues[1]
    }

    // Field list from "with fields X, Y, Z"
    val fieldListPattern = Regex("""with fields (.+)$""")
    fieldListPattern.find(originalText)?.let {
        params["field_list"] = it.groupValues[1].trim()
        params["field_count"] = it.groupValues[1].split(",").map { f -> f.trim() }.size.toString()
    }

    // Validator kind + field from "a requireNonBlank validator for X"
    val validatorPattern = Regex("""a (requireNonBlank|oneOf|matching) validator for (\w+)""")
    validatorPattern.find(originalText)?.let {
        params["validator_kind"] = it.groupValues[1]
        params["validator_field"] = it.groupValues[2]
    }

    // oneOf values from "with values V1, V2, ..."
    val oneOfValuesPattern = Regex("""with values (.+)$""")
    oneOfValuesPattern.find(originalText)?.let {
        params["oneof_values"] = it.groupValues[1].trim()
    }

    // Builder field values from "populated with field \"val\", ..."
    val populateWithPattern = Regex("""populated with (.+)$""")
    populateWithPattern.find(originalText)?.let {
        params["populate_values"] = it.groupValues[1].trim()
        // Parse individual field=value pairs: fieldName "value"
        val fieldValuePattern = Regex("""(\w+) "([^"]*)"=""")
        val fieldValues = Regex("""(\w+)\s+"([^"]*)"""").findAll(it.groupValues[1])
        for (fv in fieldValues) {
            params["field_${fv.groupValues[1]}"] = fv.groupValues[2]
        }
    }

    // Field accessor: "sets X to \"Y\" on"
    val fieldAccessorSetPattern = Regex("""field accessor sets (\w+) to "([^"]*)" on""")
    fieldAccessorSetPattern.find(originalText)?.let {
        params["accessor_field"] = it.groupValues[1]
        params["accessor_value"] = it.groupValues[2]
    }

    // Field accessor read: "reads \"Y\" from"
    val fieldAccessorReadPattern = Regex("""field accessor reads "([^"]*)" from""")
    fieldAccessorReadPattern.find(originalText)?.let {
        params["accessor_read_value"] = it.groupValues[1]
    }

    // "validation succeeds with \"X\""
    val validationSucceedsPattern = Regex("""validation succeeds with "([^"]*)"=""")
    validationSucceedsPattern.find(originalText) // already captured as quoted_0

    // "validation fails for X"
    val validationFailsForPattern = Regex("""validation fails for (\w+)""")
    validationFailsForPattern.find(originalText)?.let {
        params["fail_field"] = it.groupValues[1]
    }

    // "validated with \"X\""
    val validatedWithPattern = Regex("""validated with "([^"]*)"=""")
    validatedWithPattern.find(originalText) // already captured as quoted_0

    // Classify directive type
    val text = d.text.lowercase()
    val type = when {
        // --- Scaffold directives ---
        text.contains("scaffold spec defines entity") -> "scaffold_defines_entity"
        text.contains("scaffold generated") && text.contains("entity") && !text.contains("validator") -> "scaffold_generated_entity"
        text.contains("scaffold generates the model") -> "scaffold_generates_model"
        text.contains("scaffold generated a requirenonblank validator") -> "scaffold_generated_validator"
        text.contains("scaffold generated a oneof validator") -> "scaffold_generated_validator"
        text.contains("scaffold generated a matching validator") -> "scaffold_generated_validator"
        text.contains("model has") && text.contains("fields") -> "assert_model_field_count"
        text.contains("all builder fields are null") -> "assert_all_fields_null"
        text.contains("builder reports complete") -> "assert_builder_complete"
        text.contains("built entity has matching field values") -> "assert_entity_matches"
        text.contains("new builder is created") -> "create_empty_builder"
        text.contains("all builder fields are populated") -> "populate_all_fields"
        text.contains("builder is populated with") -> "populate_builder_with"
        text.contains("validated with") -> "validate_with"
        text.contains("validation succeeds") -> "assert_validation_succeeds"
        text.contains("validation fails") -> "assert_validation_fails"
        text.contains("field accessor sets") -> "field_accessor_set"
        text.contains("field accessor reads") -> "assert_field_accessor_read"
        text.contains("field is marked unresolvable") -> "mark_unresolvable"
        text.contains("unresolvable fields contain") -> "assert_unresolvable_contains"
        // --- Existing directives ---
        text.contains("intake process has started") && text.contains("no pet information") -> "intake_started_empty"
        text.contains("intake process has started") && text.contains("no vehicle information") -> "intake_started_empty"
        text.contains("intake process has started") && text.contains("no appointment information") -> "intake_started_empty"
        text.contains("intake process has started") -> "intake_started"
        text.contains("agent begins the intake") -> "begin_intake"
        text.contains("agent asks for") && d.resolvedKeyword == "THEN" -> "assert_asks_field"
        text.contains("has asked for") -> "field_asked"
        text.contains("has asked a clarifying question") -> "clarifying_asked"
        text.contains("user responds with") -> "user_responds"
        text.contains("user provides name") -> "user_provides_all"
        text.contains("user provides make") -> "user_provides_all"
        text.contains("user provides patientname") -> "user_provides_all"
        text.contains("is recorded") -> "assert_recorded"
        text.contains("asks a clarifying question") -> "assert_clarifies"
        text.contains("complete pet record") -> "assert_complete_record"
        text.contains("complete vehicle record") -> "assert_complete_record"
        text.contains("complete appointment record") -> "assert_complete_record"
        text.contains("question references") -> "assert_question_references"
        text.contains("consecutive invalid responses") -> "repeated_invalid"
        text.contains("evaluates the field") -> "evaluate_field"
        text.contains("marked as unresolvable") && text.contains("without asking") -> "assert_unresolvable_no_ask"
        text.contains("marked as unresolvable") -> "assert_unresolvable"
        text.contains("rephrases the question") -> "assert_rephrases"
        text.contains("invalid value") -> "responds_invalid"
        text.contains("pet's name is") || text.contains("pet's species is") -> "field_preset"
        text.contains("vehicle's make is") -> "field_preset"
        text.contains("appointment's patientname is") -> "field_preset"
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

    // Parse user_provides_all for pet: name "Luna", species "Cat", breed "Siamese", color "White", and age 3
    if (type == "user_provides_all") {
        val petAllPattern = Regex("""name "([^"]*)".*species "([^"]*)".*breed "([^"]*)".*color "([^"]*)".*age (\d+)""")
        petAllPattern.find(d.text)?.let { m ->
            params["entity"] = "pet"
            params["name"] = m.groupValues[1]
            params["species"] = m.groupValues[2]
            params["breed"] = m.groupValues[3]
            params["color"] = m.groupValues[4]
            params["age"] = m.groupValues[5]
        }
        // Parse user_provides_all for vehicle: make "Toyota", model "Camry", year 2020, color "Black", and VIN "1HGBH41JXMN109186"
        val vehicleAllPattern = Regex("""make "([^"]*)".*model "([^"]*)".*year (\d+).*color "([^"]*)".*VIN "([^"]*)"""")
        vehicleAllPattern.find(d.text)?.let { m ->
            params["entity"] = "vehicle"
            params["make"] = m.groupValues[1]
            params["model"] = m.groupValues[2]
            params["year"] = m.groupValues[3]
            params["color"] = m.groupValues[4]
            params["vin"] = m.groupValues[5]
        }
        // Parse user_provides_all for appointment: patientName "X", doctorName "Y", date "Z", time "T", and reason "R"
        val appointmentAllPattern = Regex("""patientName "([^"]*)".*doctorName "([^"]*)".*date "([^"]*)".*time "([^"]*)".*reason "([^"]*)"""")
        appointmentAllPattern.find(d.text)?.let { m ->
            params["entity"] = "appointment"
            params["patientName"] = m.groupValues[1]
            params["doctorName"] = m.groupValues[2]
            params["date"] = m.groupValues[3]
            params["time"] = m.groupValues[4]
            params["reason"] = m.groupValues[5]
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
