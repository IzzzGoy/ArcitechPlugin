package io.github.izzzgoy.plugin.generator.v2

import com.ndmatrix.core.parameter.Projection
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.asClassName
import io.github.izzzgoy.plugin.models.v2.ProjectDataModel
import io.github.izzzgoy.plugin.utils.castType
import io.github.izzzgoy.plugin.utils.extractValueParameter
import kotlinx.coroutines.flow.StateFlow
import org.gradle.api.logging.Logger
import org.jetbrains.kotlin.util.capitalizeDecapitalize.decapitalizeAsciiOnly
import org.jetbrains.kotlin.utils.addToStdlib.butIf
import kotlin.coroutines.CoroutineContext

class ProjectionProjectGenerator(
    private val logger: Logger,
) : ProjectGenerator {
    override fun generate(projectDataModel: ProjectDataModel, packageName: String): List<FileSpec> {
        logger.info("Parameters Generation: Start!")
        return projectDataModel.parametersWorkspaces.map { paramsModel ->

            val projections = paramsModel.edges.map { it.second }.toSet()
            val params = paramsModel.nodes.filter { it.name in projections }

            val localPackageName = "$packageName.projection"
            params.map { parameter ->
                val deps = paramsModel.edges.filter { it.second == parameter.name }.map { it.first }
                FileSpec.builder(
                    packageName = localPackageName,
                    fileName = generateClassName(parameter) + "Projection",
                )
                    .indent("\t")
                    .addType(
                        TypeSpec.classBuilder(generateClassName(parameter) + "Projection")
                            .addKdoc(parameter.description)
                            .addModifiers(KModifier.ABSTRACT)
                            .superclass(
                                Projection::class.asClassName().parameterizedBy(
                                    if (parameter.args.size == 1) {
                                        val arg = parameter.args.first()
                                        parseClassName(arg.type).asClassName()
                                    } else {
                                        ClassName(
                                            localPackageName,
                                            generateClassName(parameter) + "Projection." + generateClassName(
                                                parameter
                                            ) + "Value"
                                        )
                                    }
                                )
                            )
                            .primaryConstructor(
                                FunSpec.constructorBuilder()
                                    .addParameter(
                                        ParameterSpec.builder(
                                            "coroutineContext",
                                            CoroutineContext::class
                                        ).build(),
                                    )
                                    .addParameter(
                                        if (parameter.args.size == 1) {
                                            extractValueParameter(
                                                parameter,
                                                localPackageName
                                            )
                                        } else {
                                            ParameterSpec.builder(
                                                "initialValue", ClassName(
                                                    localPackageName,
                                                    generateClassName(parameter) + "Projection." + generateClassName(
                                                        parameter
                                                    ) + "Value"
                                                )
                                            ).build()
                                        }
                                    )
                                    .addParameters(
                                        deps.map {

                                            val suffix = if (it in projections) {
                                                ".projection"
                                            } else {
                                                ".params"
                                            }

                                            ParameterSpec.builder(
                                                name = generateClassName(it).decapitalizeAsciiOnly(),
                                                ClassName(
                                                    packageName + suffix,
                                                    generateClassName(it) + if (it in projections) {
                                                        "Projection"
                                                    } else {
                                                        "Parameter"
                                                    }
                                                )
                                            ).build()
                                        }
                                    )
                                    .build()
                            )
                            .addSuperclassConstructorParameter("coroutineContext = coroutineContext")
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
                            .addProperty(
                                PropertySpec.builder(
                                    "flow",
                                    StateFlow::class.asClassName()
                                        .parameterizedBy(
                                            if (parameter.args.size == 1) {
                                                val arg = parameter.args.first()
                                                parseClassName(arg.type).asClassName()
                                            } else {
                                                ClassName(
                                                    localPackageName,
                                                    generateClassName(parameter) + "Projection." + generateClassName(
                                                        parameter
                                                    ) + "Value"
                                                )
                                            }
                                        )
                                )
                                    .addModifiers(KModifier.OVERRIDE)
                                    .initializer(
                                        codeBlock = CodeBlock.builder()
                                            .addStatement(
                                                if (deps.size == 1) {
                                                    val paramName = generateClassName(deps.first())
                                                        .decapitalizeAsciiOnly()
                                                    "${paramName}.flow.%M { t0 ->"
                                                } else {
                                                    val paramNames = deps.map {
                                                        generateClassName(it)
                                                            .decapitalizeAsciiOnly()
                                                    }
                                                    "%M(${paramNames.joinToString { "$it.flow" }}) { ${paramNames.indices.joinToString { "t$it" }} ->"
                                                },
                                                *if (deps.size == 1) {
                                                    arrayOf(
                                                        MemberName(
                                                            "kotlinx.coroutines.flow",
                                                            "map"
                                                        )
                                                    )
                                                } else {
                                                    arrayOf(
                                                        MemberName(
                                                            "kotlinx.coroutines.flow",
                                                            "combine"
                                                        )
                                                    )
                                                }
                                            )
                                            .indent()
                                            .addStatement("transform(${deps.indices.joinToString { "t$it" }})")
                                            .unindent()
                                            .addStatement(
                                                format = "}.%M(",
                                                MemberName(
                                                    packageName = "kotlinx.coroutines.flow",
                                                    simpleName = "stateIn"
                                                ),
                                            )
                                            .indent()
                                            .addStatement(
                                                format = "scope = %M(coroutineContext),",
                                                MemberName(
                                                    "kotlinx.coroutines",
                                                    "CoroutineScope"
                                                ),
                                            )
                                            .addStatement(
                                                format = "started = %M.Eagerly,",
                                                MemberName(
                                                    "kotlinx.coroutines.flow",
                                                    "SharingStarted"
                                                ),
                                            )
                                            .addStatement(
                                                format = "initialValue = initialValue",
                                            )
                                            .unindent()
                                            .addStatement(")")
                                            .build()
                                    )
                                    .build()
                            )
                            .addFunction(
                                FunSpec.builder("transform")
                                    .addModifiers(KModifier.ABSTRACT)
                                    .addParameters(
                                        deps.mapIndexed { index, it ->
                                            val suffix = if (it in projections) {
                                                ".projection"
                                            } else {
                                                ".params"
                                            }
                                            val model =
                                                projectDataModel.parametersWorkspaces.flatMap {
                                                    it.nodes
                                                }.first { dataModel -> dataModel.name == it }

                                            if (model.args.size == 1) {
                                                extractValueParameter(
                                                    model,
                                                    packageName + suffix,
                                                    generateClassName(it).decapitalizeAsciiOnly()
                                                )
                                            } else {
                                                ParameterSpec.builder(
                                                    name = generateClassName(it).decapitalizeAsciiOnly(),
                                                    ClassName(
                                                        packageName + suffix,
                                                        if (it in projections) {
                                                            generateClassName(it) + "Projection."
                                                        } else {
                                                            generateClassName(it) + "Parameter."
                                                        } + generateClassName(it) + "Value"
                                                    )
                                                ).build()
                                            }
                                        }
                                    )
                                    .returns(
                                        if (parameter.args.size == 1) {
                                            val arg = parameter.args.first()
                                            parseClassName(arg.type).asClassName()
                                        } else {
                                            ClassName(
                                                localPackageName,
                                                generateClassName(parameter) + "Projection." + generateClassName(
                                                    parameter
                                                ) + "Value"
                                            )
                                        }
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .build()
            }
        }.flatten()
    }
}