package com.niloda.pet.builder.processor

import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.*

class BuilderProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val symbols = resolver.getSymbolsWithAnnotation(TARGET_ANNOTATION_NAME)
            .filterIsInstance<KSClassDeclaration>()
            .toList()

        symbols.forEach { classDeclaration ->
            when (classDeclaration.classKind) {
                ClassKind.INTERFACE -> generateInterfaceBuilderFile(classDeclaration, resolver)
                ClassKind.CLASS -> generateBuilderFile(classDeclaration)
                else -> logger.error(
                    "@Builder can only target classes and interfaces",
                    classDeclaration
                )
            }
        }

        return emptyList()
    }

    private fun generateInterfaceBuilderFile(
        interfaceDeclaration: KSClassDeclaration,
        resolver: Resolver
    ) {
        val typeParams = interfaceDeclaration.typeParameters
        if (typeParams.isEmpty()) {
            logger.error(
                "@Builder on an interface requires a type parameter naming the target class",
                interfaceDeclaration
            )
            return
        }

        val targetSimpleName = typeParams[0].name.asString()
        val packageName = interfaceDeclaration.packageName.asString()
        val interfaceName = interfaceDeclaration.simpleName.asString()

        val targetDeclaration = resolver.getClassDeclarationByName(
            resolver.getKSNameFromString(
                if (packageName.isBlank()) targetSimpleName else "$packageName.$targetSimpleName"
            )
        )

        if (targetDeclaration == null) {
            logger.error(
                "Could not resolve target class '$targetSimpleName' for interface $interfaceName",
                interfaceDeclaration
            )
            return
        }

        val fields = extractFields(targetDeclaration)
        if (fields.isEmpty()) {
            logger.warn(
                "No properties found for $targetSimpleName; skipping builder generation",
                interfaceDeclaration
            )
            return
        }

        val builderClassName = "${targetSimpleName}Builder"
        val file = codeGenerator.createNewFile(
            Dependencies(true, interfaceDeclaration.containingFile!!, targetDeclaration.containingFile!!),
            packageName,
            builderClassName
        )
        file.write(
            buildInterfaceKotlinFile(packageName, targetSimpleName, interfaceName, builderClassName, fields)
                .toByteArray()
        )
        file.close()
    }

    private fun generateBuilderFile(classDeclaration: KSClassDeclaration) {
        val packageName = classDeclaration.packageName.asString()
        val targetClassName = classDeclaration.simpleName.asString()
        val builderClassName = "${targetClassName}Builder"
        val fields = extractFields(classDeclaration)

        if (fields.isEmpty()) {
            logger.warn(
                "No properties found for $targetClassName; skipping builder generation",
                classDeclaration
            )
            return
        }

        val file = codeGenerator.createNewFile(
            Dependencies(true, classDeclaration.containingFile!!),
            packageName,
            builderClassName
        )
        file.write(
            buildKotlinFile(packageName, targetClassName, builderClassName, fields).toByteArray()
        )
        file.close()
    }

    private fun extractFields(classDeclaration: KSClassDeclaration): List<PropertySpec> {
        val constructor = classDeclaration.primaryConstructor ?: return emptyList()
        return constructor.parameters.mapNotNull { param ->
            val name = param.name?.asString() ?: return@mapNotNull null
            val type = param.type.resolve()
            val kotlinType = renderType(type)
            val nullable = type.isMarkedNullable
            val sourceType = if (nullable) "$kotlinType?" else kotlinType
            PropertySpec(
                name = name,
                sourceType = sourceType,
                builderFieldType = if (nullable) sourceType else "$sourceType?",
                required = !nullable
            )
        }
    }

    private fun renderType(type: KSType): String {
        val base = type.declaration.qualifiedName?.asString()?.let { qualifiedToSimple(it) }
            ?: type.toString()
        val args = type.arguments
        if (args.isEmpty()) return base
        val renderedArgs = args.joinToString(", ") { arg ->
            val variance = when (arg.variance) {
                Variance.STAR -> return@joinToString "*"
                Variance.INVARIANT -> ""
                Variance.COVARIANT -> "out "
                Variance.CONTRAVARIANT -> "in "
            }
            val argType = arg.type?.resolve() ?: return@joinToString "*"
            val nullable = if (argType.isMarkedNullable) "?" else ""
            "$variance${renderType(argType)}$nullable"
        }
        return "$base<$renderedArgs>"
    }

    private fun qualifiedToSimple(qualifiedName: String): String {
        return when (qualifiedName) {
            "kotlin.Byte" -> "Byte"
            "kotlin.Short" -> "Short"
            "kotlin.Int" -> "Int"
            "kotlin.Long" -> "Long"
            "kotlin.Float" -> "Float"
            "kotlin.Double" -> "Double"
            "kotlin.Boolean" -> "Boolean"
            "kotlin.Char" -> "Char"
            "kotlin.String" -> "String"
            else -> qualifiedName
        }
    }

    private fun buildKotlinFile(
        packageName: String,
        targetClassName: String,
        builderClassName: String,
        fields: List<PropertySpec>
    ): String {
        val packageBlock = if (packageName.isBlank()) "" else "package $packageName\n\n"

        val constructorParams = fields.joinToString(",\n") { field ->
            "    val ${field.name}: ${field.builderFieldType} = null"
        }

        val setterFunctionsBlock = fields.joinToString("\n\n") { field ->
            "    fun ${field.name}(${field.name}: ${field.sourceType}) = copy(${field.name} = ${field.name})"
        }

        val buildAssignments = fields.joinToString(",\n") { field ->
            val value = if (field.required) {
                """checkNotNull(${field.name}) { "${field.name} is required" }"""
            } else {
                field.name
            }
            "            ${field.name} = $value"
        }

        val toBuilderArgs = fields.joinToString(",\n") { field ->
            "    ${field.name} = this@toBuilder.${field.name}"
        }

        val requiredFields = fields.filter { it.required }
        val isCompleteBody = if (requiredFields.isEmpty()) {
            "true"
        } else {
            requiredFields.joinToString(" && ") { "(${it.name} != null || \"${it.name}\" in unresolvableFields)" }
        }

        return buildString {
            append(packageBlock)
            append("import com.niloda.builder.Buildable\n\n")
            append("data class $builderClassName(\n")
            append(constructorParams)
            append(",\n    val unresolvableFields: List<String> = emptyList()")
            append("\n) : Buildable<$targetClassName, $builderClassName> {\n")
            append(setterFunctionsBlock)
            append("\n\n")
            append("    override fun unresolvable(fieldName: String) = copy(unresolvableFields = unresolvableFields + fieldName)\n\n")
            append("    override fun isComplete(): Boolean = $isCompleteBody\n\n")
            append("    override fun build(): $targetClassName {\n")
            append("        return $targetClassName(\n")
            append(buildAssignments)
            append("\n")
            append("        )\n")
            append("    }\n")
            append("}\n\n")
            append("fun $targetClassName.toBuilder(): $builderClassName = $builderClassName(\n")
            append(toBuilderArgs)
            append("\n)\n")
        }
    }

    private fun buildInterfaceKotlinFile(
        packageName: String,
        targetClassName: String,
        interfaceName: String,
        builderClassName: String,
        fields: List<PropertySpec>
    ): String {
        val packageBlock = if (packageName.isBlank()) "" else "package $packageName\n\n"

        val constructorParams = fields.joinToString(",\n") { field ->
            "    val ${field.name}: ${field.builderFieldType} = null"
        }

        val setterFunctionsBlock = fields.joinToString("\n\n") { field ->
            "    fun ${field.name}(${field.name}: ${field.sourceType}) = copy(${field.name} = ${field.name})"
        }

        val buildAssignments = fields.joinToString(",\n") { field ->
            val value = if (field.required) {
                """${field.name} ?: throw IllegalArgumentException("${field.name} is required")"""
            } else {
                field.name
            }
            "            ${field.name} = $value"
        }

        val toBuilderArgs = fields.joinToString(",\n") { field ->
            "    ${field.name} = this@toBuilder.${field.name}"
        }

        val requiredFields = fields.filter { it.required }
        val isCompleteBody = if (requiredFields.isEmpty()) {
            "true"
        } else {
            requiredFields.joinToString(" && ") { "(${it.name} != null || \"${it.name}\" in unresolvableFields)" }
        }

        return buildString {
            append(packageBlock)
            append("import com.niloda.pet.builder.Buildable\n\n")
            append("data class $builderClassName(\n")
            append(constructorParams)
            append(",\n    val unresolvableFields: List<String> = emptyList()")
            append("\n) : $interfaceName<$targetClassName>, Buildable<$targetClassName> {\n")
            append(setterFunctionsBlock)
            append("\n\n")
            append("    fun unresolvable(fieldName: String) = copy(unresolvableFields = unresolvableFields + fieldName)\n\n")
            append("    override fun isComplete(): Boolean = $isCompleteBody\n\n")
            append("    override fun build(): $targetClassName {\n")
            append("        return $targetClassName(\n")
            append(buildAssignments)
            append("\n")
            append("        )\n")
            append("    }\n")
            append("}\n\n")
            append("fun build$targetClassName(init: $builderClassName.() -> Unit): $targetClassName =\n")
            append("    $builderClassName().apply(init).build()\n\n")
            append("fun $targetClassName.toBuilder(): $builderClassName = $builderClassName(\n")
            append(toBuilderArgs)
            append("\n)\n")
        }
    }

    private data class PropertySpec(
        val name: String,
        val sourceType: String,
        val builderFieldType: String,
        val required: Boolean
    )

    companion object {
        const val TARGET_ANNOTATION_NAME = "com.niloda.builder.Builder"
    }
}

class BuilderProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
        return BuilderProcessor(environment.codeGenerator, environment.logger)
    }
}
