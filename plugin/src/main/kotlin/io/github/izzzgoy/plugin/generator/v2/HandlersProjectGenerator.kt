package io.github.izzzgoy.plugin.generator.v2

import com.ndmatrix.core.event.AbstractEventHandler
import com.ndmatrix.core.event.Message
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
import org.gradle.api.logging.Logger
import org.jetbrains.kotlin.utils.addToStdlib.butIf
import java.util.Locale.getDefault
import kotlin.coroutines.CoroutineContext

class HandlersProjectGenerator(
    private val logger: Logger
) : ProjectGenerator {
    override fun generate(projectDataModel: ProjectDataModel, packageName: String): List<FileSpec> {
        logger.info("Handlers Generation: Start!")
        val localPackageName = "$packageName.handlers"

        return projectDataModel.eventsWorkspaces.map { handlers ->
            handlers.nodes.filter {
                it.parameter == null
            }.map { handler ->

                val deps = projectDataModel.eventsWorkspaces.map {
                    it.edges.filter { it.first == handler.name }.map { it.second }
                }.flatten().map { event ->
                    projectDataModel.eventsWorkspaces.map {
                        it.nodes.filter {
                            event == it.name
                        }.map {
                            if (it.parameter != null) {
                                packageName + ".params." + generateClassName(it.parameter!!) + "Parameter." + generateClassName(
                                    it.parameter!!
                                ) + "Intents." + generateClassName(it.name)
                            } else {
                                packageName + ".handlers." + generateClassName(it.name) + "Handler." + generateClassName(
                                    it.name
                                ) + "Event"
                            }
                        }
                    }.flatten()
                }.flatten()

                FileSpec.builder(
                    ClassName(
                        packageName = localPackageName,
                        generateClassName(handler.name) + "Handler",
                    )
                )
                    .addType(
                        TypeSpec.classBuilder(
                            generateClassName(handler.name) + "Handler",
                        )
                            .addModifiers(KModifier.ABSTRACT)
                            .addKdoc(
                                handler.description.butIf(!handler.description.endsWith('.')) {
                                    handler.description + "."
                                }
                            )
                            .addKdoc(
                                "\n\nMust returns ${
                                    deps.joinToString {
                                        "[${it}]"
                                    }
                                }"
                            )
                            .superclass(
                                AbstractEventHandler::class.asClassName().parameterizedBy(
                                    ClassName(
                                        localPackageName,
                                        generateClassName(handler.name) + "Handler." + generateClassName(
                                            handler.name
                                        ) + "Event"
                                    )
                                )
                            )
                            .primaryConstructor(
                                FunSpec.constructorBuilder()
                                    .addParameter(
                                        ParameterSpec
                                            .builder(
                                                "coroutineContext",
                                                CoroutineContext::class
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .addSuperclassConstructorParameter("coroutineContext = coroutineContext")
                            .addSuperclassConstructorParameter(
                                "messageType = ${
                                    generateClassName(handler.name) + "Handler." + generateClassName(
                                        handler.name
                                    ) + "Event"
                                }::class"
                            )
                            .addType(
                                TypeSpec
                                    .let { builder ->
                                        if (handler.args.isEmpty()) {
                                            builder.objectBuilder(generateClassName(handler.name) + "Event")
                                        } else {
                                            builder.classBuilder(generateClassName(handler.name) + "Event")
                                                .primaryConstructor(
                                                    FunSpec.constructorBuilder()
                                                        .addParameters(
                                                            handler.args.map { arg ->
                                                                ParameterSpec.builder(
                                                                    name = arg.name.replaceFirstChar {
                                                                        it.lowercase(
                                                                            getDefault()
                                                                        )
                                                                    },
                                                                    type = castType(
                                                                        type = arg.type.toString()
                                                                            .lowercase()
                                                                    ).copy(nullable = arg.nullable)
                                                                ).build()
                                                            }
                                                        ).build()
                                                ).addProperties(
                                                    handler.args.map { arg ->
                                                        PropertySpec
                                                            .builder(
                                                                name = arg.name.replaceFirstChar {
                                                                    it.lowercase(
                                                                        getDefault()
                                                                    )
                                                                },
                                                                type = castType(
                                                                    arg.type.toString().lowercase()
                                                                ).copy(nullable = arg.nullable)
                                                            )
                                                            .initializer(arg.name.replaceFirstChar {
                                                                it.lowercase(
                                                                    getDefault()
                                                                )
                                                            })
                                                            .build()
                                                    }
                                                )
                                        }
                                    }
                                    .addModifiers(KModifier.DATA)
                                    .addSuperinterface(Message.Event::class)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            }
        }.flatten()
    }
}