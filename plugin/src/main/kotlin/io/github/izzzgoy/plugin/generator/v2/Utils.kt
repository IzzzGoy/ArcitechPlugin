package io.github.izzzgoy.plugin.generator.v2

import io.github.izzzgoy.plugin.models.v2.ArgumentDataType
import io.github.izzzgoy.plugin.models.v2.ParameterDataModel
import java.util.Locale

fun generateClassName(paraneter: ParameterDataModel) = paraneter
    .name
    .replace(" ", "")
    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

fun generateClassName(paraneter: String) = paraneter
    .replace(" ", "")
    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

fun parseClassName(type: ArgumentDataType) = when (type) {
    ArgumentDataType.INT -> Int::class
    ArgumentDataType.LONG -> Long::class
    ArgumentDataType.FLOAT -> Float::class
    ArgumentDataType.DOUBLE -> Double::class
    ArgumentDataType.BOOLEAN -> Boolean::class
    ArgumentDataType.STRING -> String::class
    ArgumentDataType.CHAR -> Char::class
    ArgumentDataType.BYTE -> Byte::class
    ArgumentDataType.SHORT -> Short::class
}