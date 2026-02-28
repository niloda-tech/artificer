package com.example.petcli

import com.example.petcli.cli.createRootCommand
import com.github.ajalt.clikt.core.main

fun main(args: Array<String>) {
    createRootCommand().main(args)
}
