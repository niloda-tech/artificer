package com.niloda.scaffold

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands

class ScaffoldCli : CliktCommand(name = "scaffold-cli") {
    override fun run() = Unit
}

fun main(args: Array<String>) {
    ScaffoldCli()
        .subcommands(ScaffoldCommand(), InitSpecCommand())
        .main(args)
}
