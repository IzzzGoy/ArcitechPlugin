package io.github.izzzgoy.plugin.generator.v2

import com.ndmatrix.core.event.Message
import com.ndmatrix.core.parameter.ParameterHolder
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.asClassName
import io.github.izzzgoy.plugin.models.v2.ProjectDataModel
import io.github.izzzgoy.plugin.utils.castType
import io.github.izzzgoy.plugin.utils.extractValueParameter
import org.gradle.api.logging.Logger
import org.jetbrains.kotlin.utils.addToStdlib.butIf
import java.util.Locale
import javax.inject.Inject

open class ParameterProjectGenerator @Inject constructor(
    private val logger: Logger
) : ProjectGenerator {
    override fun generate(projectDataModel: ProjectDataModel, packageName: String): List<FileSpec> {
        logger.info("Parameters Generation: Start!")
        val localPackageName = "$packageName.params"
        return projectDataModel.parametersWorkspaces.map { paramsModel ->
            val projections = paramsModel.edges.map { it.second }.toSet()
            val params = paramsModel.nodes.filter { it.name !in projections }
            params.map { parameter ->
                logger.info("Parameters Generation: process ${parameter.name}")
                FileSpec.builder(
                    fileName = generateClassName(parameter) + "Parameter",
                    packageName = localPackageName
                ).also { logger.info("Parameters Generation: Point!") }
                    .addType(
                        TypeSpec.classBuilder(
                            name = generateClassName(parameter) + "Parameter",
                        )
                            .addKdoc(parameter.description)
                            .primaryConstructor(
                                FunSpec.constructorBuilder()
                                    .addParameter(
                                        extractValueParameter(parameter, localPackageName)
                                    )
                                    .build()
                            )
                            .addModifiers(KModifier.ABSTRACT)
                            .superclass(
                                ParameterHolder::class.asClassName()
                                    .parameterizedBy(
                                        ClassName(
                                            localPackageName,
                                            "${
                                                generateClassName(parameter)
                                            }Parameter.${
                                                generateClassName(parameter)
                                            }Intents"
                                        ),
                                        if (parameter.args.size == 1) {
                                            val arg = parameter.args.first()
                                            parseClassName(arg.type).asClassName()
                                        } else {
                                            ClassName(
                                                "$localPackageName." + generateClassName(parameter) + "Parameter",
                                                generateClassName(parameter) + "Value"
                                            )
                                        }
                                    )
                            )
                            .addSuperclassConstructorParameter("initialValue = initialValue")
                            .addSuperclassConstructorParameter(
                                "messageType = ${
                                    generateClassName(parameter)
                                }Parameter.${
                                    generateClassName(parameter)
                                }Intents::class"
                            )
                            .also { logger.info("Parameters Generation: create intents for ${parameter.name}") }
                            .addType(
                                TypeSpec.interfaceBuilder(
                                    name = generateClassName(parameter) + "Intents"
                                )
                                    .addSuperinterface(Message.Intent::class)
                                    .addTypes(
                                        projectDataModel.eventsWorkspaces.flatMap {
                                            it.nodes.filter { it.parameter == parameter.name }
                                        }.map {
                                            logger.info("Parameters Generation: create intent ${it.name}")
                                            if (it.args.isEmpty()) {
                                                TypeSpec.objectBuilder(
                                                    name = it
                                                        .name
                                                        .replace(" ", "")
                                                        .replaceFirstChar {
                                                            if (it.isLowerCase()) it.titlecase(
                                                                Locale.getDefault()
                                                            ) else it.toString()
                                                        }
                                                )
                                            } else {
                                                TypeSpec.classBuilder(
                                                    name = it
                                                        .name
                                                        .replace(" ", "")
                                                        .replaceFirstChar {
                                                            if (it.isLowerCase()) it.titlecase(
                                                                Locale.getDefault()
                                                            ) else it.toString()
                                                        }
                                                ).primaryConstructor(
                                                    FunSpec.constructorBuilder()
                                                        .addParameters(
                                                            it.args.map { arg ->
                                                                ParameterSpec.builder(
                                                                    name = arg.name,
                                                                    type = castType(
                                                                        type = arg.type.toString()
                                                                            .lowercase()
                                                                    ).copy(nullable = arg.nullable)
                                                                ).build()
                                                            }
                                                        ).build()
                                                ).addProperties(
                                                    it.args.map { arg ->
                                                        PropertySpec
                                                            .builder(
                                                                name = arg.name,
                                                                type = castType(
                                                                    arg.type.toString().lowercase()
                                                                ).copy(nullable = arg.nullable)
                                                            )
                                                            .initializer(arg.name)
                                                            .build()
                                                    }
                                                )
                                            }
                                                .addKdoc(it.description)
                                                .addSuperinterface(
                                                    ClassName(
                                                        packageName = "",
                                                        generateClassName(parameter) + "Intents"
                                                    )
                                                )
                                                .addModifiers(KModifier.DATA)
                                                .build()
                                        }
                                    )
                                    .build()
                            )
                            .butIf(parameter.args.size > 1) {
                                it.addType(
                                    TypeSpec.classBuilder(
                                        generateClassName(parameter) + "Value"
                                    )
                                        .addModifiers(KModifier.DATA)
                                        .primaryConstructor(
                                            FunSpec.constructorBuilder()
                                                .addParameters(
                                                    parameter.args.map { arg ->
                                                        ParameterSpec.builder(
                                                            name = arg.name,
                                                            type = castType(
                                                                type = arg.type.toString()
                                                                    .lowercase()
                                                            ).copy(nullable = arg.nullable)
                                                        ).build()
                                                    }
                                                ).build()
                                        ).addProperties(
                                            parameter.args.map { arg ->
                                                PropertySpec
                                                    .builder(
                                                        name = arg.name,
                                                        type = castType(
                                                            arg.type.toString().lowercase()
                                                        ).copy(nullable = arg.nullable)
                                                    )
                                                    .initializer(arg.name)
                                                    .build()
                                            }
                                        )
                                        .build()
                                )
                            }
                            .build()
                    )
                    .build()
            }
        }.flatten()
    }


}

