package io.github.izzzgoy.plugin.generator.v2

import io.github.izzzgoy.plugin.models.v2.ParameterDataModel
import java.util.Locale

fun generateClassName(paraneter: ParameterDataModel) = paraneter
    .name
    .replace(" ", "")
    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

fun generateClassName(paraneter: String) = paraneter
    .replace(" ", "")
    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }