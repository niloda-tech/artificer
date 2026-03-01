package com.niloda.pet.cli

import com.niloda.pet.cli.cli.createRootCommand
import com.github.ajalt.clikt.core.main

fun main(args: Array<String>) {
    createRootCommand().main(args)
}
