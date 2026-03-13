@file:Suppress("unused")

package com.niloda

import com.niloda.config.AppProperties

@Deprecated("Use modelConfigFor() instead", replaceWith = ReplaceWith("modelConfigFor(properties)"))
fun modelFor(properties: AppProperties): Nothing =
    error("modelFor() is removed. Use modelConfigFor(properties) instead.")
