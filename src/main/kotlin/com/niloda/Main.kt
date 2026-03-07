package com.niloda

import com.github.ajalt.clikt.core.main
import com.niloda.pet.cli.createRootCommand

fun main(args: Array<String>) {
    createRootCommand().main(args)
}
