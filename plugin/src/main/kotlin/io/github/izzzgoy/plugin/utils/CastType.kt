package io.github.izzzgoy.plugin.utils

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.asClassName
import io.github.izzzgoy.plugin.generator.v2.generateClassName
import io.github.izzzgoy.plugin.models.v2.ParameterDataModel

fun castType(type: String) = when (type) {
    "integer" -> Int::class.asClassName()
    "string" -> String::class.asClassName()
    "boolean" -> Boolean::class.asClassName()
    "double" -> Double::class.asClassName()
    "long" -> Long::class.asClassName()
    else -> {
        val meta = type.split('.')
        ClassName(meta.dropLast(1).joinToString("."), meta.last())
    }
}

fun extractValueParameter(
    parameter: ParameterDataModel,
    localPackageName: String,
    name: String? = null,
): ParameterSpec = if (parameter.args.size == 1) {
    val arg = parameter.args.first()
    ParameterSpec.Companion.builder(
        name = name ?: "initialValue",
        type = castType(
            type = arg.type.toString()
                .lowercase()
        ).copy(nullable = arg.nullable)
    ).build()
} else {
    ParameterSpec.Companion.builder(
        name = "initialValue",
        ClassName(
            "$localPackageName." + generateClassName(parameter) + "Parameter",
            generateClassName(parameter) + "Value"
        )
    ).build()
}