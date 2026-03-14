package com.niloda.scaffold

fun String.toPascalCase(): String =
    split("_", "-", " ").joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }

fun String.toCamelCase(): String =
    toPascalCase().replaceFirstChar(Char::lowercaseChar)

fun packageToPath(pkg: String): String = pkg.replace('.', '/')
