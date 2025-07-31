package io.github.izzzgoy.plugin.generator.v2

import io.github.izzzgoy.plugin.models.v2.ParameterDataModel
import org.gradle.internal.extensions.stdlib.capitalized

fun generateClassName(paraneter: ParameterDataModel) = paraneter
    .name
    .replace(" ", "")
    .capitalized()

fun generateClassName(paraneter: String) = paraneter
    .replace(" ", "")
    .capitalized()