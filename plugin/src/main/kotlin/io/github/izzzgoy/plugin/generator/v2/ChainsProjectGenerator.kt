package io.github.izzzgoy.plugin.generator.v2

import com.ndmatrix.core.event.EventChain
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.asClassName
import io.github.izzzgoy.plugin.models.v2.ProjectDataModel
import org.gradle.api.logging.Logger
import org.jetbrains.kotlin.util.capitalizeDecapitalize.decapitalizeAsciiOnly
import kotlin.coroutines.CoroutineContext

class ChainsProjectGenerator(
    private val logger: Logger
) : ProjectGenerator {
    override fun generate(projectDataModel: ProjectDataModel, packageName: String): List<FileSpec> {
        logger.info("Chains Generation: Start!")
        val localPackage = "$packageName.chains"
        println(
            findConnectedComponents(
                projectDataModel.eventsWorkspaces.map { it.edges }.flatten().toSet()
            )
        )

        return findConnectedComponents(
            projectDataModel.eventsWorkspaces.map { it.edges }.flatten().toSet()
        ).map { nodes: Set<String> ->
            val trigger = nodes.first()
            FileSpec.builder(
                localPackage,
                generateClassName(trigger + "Chain")
            ).addType(
                TypeSpec.classBuilder(
                    generateClassName(trigger + "Chain")
                )
                    .superclass(
                        EventChain::class.asClassName().parameterizedBy(
                            ClassName(
                                "$packageName.handlers." + trigger + "Handler",
                                trigger + "Event"
                            )
                        )
                    )
                    .primaryConstructor(
                        FunSpec.constructorBuilder()
                            .addParameter("isDebug", Boolean::class)
                            .addParameter("coroutineContext", CoroutineContext::class)
                            .addParameters(
                                nodes.map {
                                    val node = projectDataModel.eventsWorkspaces.map {
                                        it.nodes
                                    }.flatten().first { m -> m.name == it }
                                    println("watched node: ${node.name}")

                                    ParameterSpec
                                        .builder(
                                            generateClassName(node.name).decapitalizeAsciiOnly(),
                                            if (node.parameter == null) {
                                                ClassName(
                                                    "$packageName.handlers",
                                                    generateClassName(node.name) + "Handler"
                                                )
                                            } else {
                                                ClassName(
                                                    "$packageName.params",
                                                    generateClassName(node.parameter!!) + "Parameter"
                                                )
                                            }
                                        ).build()
                                }
                            )
                            .build()
                    )
                    .addSuperclassConstructorParameter("isDebug = isDebug")
                    .addSuperclassConstructorParameter("coroutineContext = coroutineContext")
                    .addSuperclassConstructorParameter("intentsHandlers = listOf(${
                        projectDataModel.eventsWorkspaces.map {
                            it.nodes
                        }.flatten().filter {
                            it.parameter != null && it.name in nodes
                        }.distinctBy {
                            it.parameter
                        }.joinToString {
                            generateClassName(it.name).decapitalizeAsciiOnly()
                        }
                    })")
                    .addSuperclassConstructorParameter("eventsSender = listOf(${
                        projectDataModel.eventsWorkspaces.map {
                            it.nodes
                        }.flatten().filter {
                            it.parameter == null && it.name in nodes
                        }.distinctBy { 
                            it.name
                        }.joinToString {
                            generateClassName(it.name).decapitalizeAsciiOnly()
                        }
                    })")
                    .addModifiers(KModifier.ABSTRACT)
                    .build()
            )
                .build()
        }
    }
}

private fun findConnectedComponents(edges: Set<Pair<String, String>>): List<Set<String>> {
    val graph = mutableMapOf<String, MutableSet<String>>()

    // Строим граф (adjacency list)
    edges.forEach { (from, to) ->
        graph.getOrPut(from) { mutableSetOf() }.add(to)
        graph.getOrPut(to) { mutableSetOf() }.add(from) // Для неориентированного графа
    }

    val visited = mutableSetOf<String>()
    val components = mutableListOf<Set<String>>()

    // Обходим все узлы графа
    graph.keys.forEach { node ->
        if (node !in visited) {
            val component = mutableSetOf<String>()
            dfs(node, graph, visited, component)
            components.add(component)
        }
    }

    return components
}

private fun dfs(
    node: String,
    graph: Map<String, Set<String>>,
    visited: MutableSet<String>,
    component: MutableSet<String>
) {
    visited.add(node)
    component.add(node)

    graph[node]?.forEach { neighbor ->
        if (neighbor !in visited) {
            dfs(neighbor, graph, visited, component)
        }
    }
}