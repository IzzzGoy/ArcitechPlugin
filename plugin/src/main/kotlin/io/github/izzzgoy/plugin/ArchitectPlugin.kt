package io.github.izzzgoy.plugin

import io.github.izzzgoy.plugin.generator.EventChainGenerator
import io.github.izzzgoy.plugin.generator.EventGenerator
import io.github.izzzgoy.plugin.generator.ParameterGenerator
import io.github.izzzgoy.plugin.generator.ProjectionGenerator
import io.github.izzzgoy.plugin.generator.TypesGenerator
import io.github.izzzgoy.plugin.generator.v2.ChainsProjectGenerator
import io.github.izzzgoy.plugin.generator.v2.HandlersProjectGenerator
import io.github.izzzgoy.plugin.generator.v2.ParameterProjectGenerator
import io.github.izzzgoy.plugin.generator.v2.ProjectGenerator
import io.github.izzzgoy.plugin.generator.v2.ProjectionProjectGenerator
import io.github.izzzgoy.plugin.models.ConfigSchema
import io.github.izzzgoy.plugin.models.v2.ProjectDataModel
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.internal.extensions.core.debug
import org.gradle.kotlin.dsl.newInstance
import org.jetbrains.kotlin.konan.file.File
import kotlin.script.experimental.api.ResultValue
import kotlin.script.experimental.api.ResultWithDiagnostics
import kotlin.script.experimental.host.FileScriptSource
import kotlin.script.experimental.host.toScriptSource


abstract class GenerateExtension {
    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val enableExperimental: Property<Boolean>
}

@Suppress("Unused")
class ArchitectPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("architect", GenerateExtension::class.java)

        project.tasks.register("generate", GenerateTask::class.java) {
            project.logger.debug { "ddasdasdasdasdas" }
            this.packageName.set(extension.packageName)
            this.enableExperimental.set(extension.enableExperimental)
            this.configDirectory.set(
                listOf(
                    kotlin.runCatching {
                        project.layout.projectDirectory.asFile.let {
                            if (java.io.File(it, "src/commonMain/config").exists()) {
                                project.layout.projectDirectory.dir("src/commonMain/config")
                            } else null
                        }
                    }.getOrNull(),
                    kotlin.runCatching {
                        project.layout.projectDirectory.asFile.let {
                            if (java.io.File(it, "src/main/config").exists()) {
                                project.layout.projectDirectory.dir("src/main/config")
                            } else null
                        }
                    }.getOrNull(),
                ).first { it != null }
            )
            this.generatedOutputDir.set(
                project.layout.buildDirectory.dir("generated/architect")
            )
        }
    }
}

abstract class GenerateTask : DefaultTask() {

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val enableExperimental: Property<Boolean>

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val configDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val generatedOutputDir: DirectoryProperty

    @OptIn(ExperimentalSerializationApi::class)
    @TaskAction
    fun generateFiles() {


        val generators: List<ProjectGenerator> = listOf(
            ParameterProjectGenerator(logger),
            ProjectionProjectGenerator(logger),
            HandlersProjectGenerator(logger),
            ChainsProjectGenerator(logger),
        )

        val configFolder = configDirectory.get().asFile
        generatedOutputDir.get().asFile.deleteRecursively()
        logger.debug("Experimental enabled: ${enableExperimental.get()}")
        if (enableExperimental.getOrElse(false)) {
            configFolder.listFiles()?.filter { it.extension == "json" }
                ?.forEach { configSchema ->
                    val decodedModel =
                        Json.decodeFromStream<ProjectDataModel>(configSchema.inputStream())
                    val outputDir = generatedOutputDir.get().asFile.toPath()
                    generators
                        .forEach { generator ->
                            generator.generate(
                                decodedModel,
                                packageName.get() + ".${
                                    configSchema.name.lowercase().removeSuffix(".json")
                                }"
                            ).forEach {
                                it.writeTo(outputDir)
                            }
                        }
                }
        } else {
            run {
                configFolder.listFiles()?.filter { it.extension == "json" }
                    ?.onEach { configSchema ->

                        val decodedSchema =
                            Json.decodeFromStream<ConfigSchema>(configSchema.inputStream())
                        val outputDir = generatedOutputDir.get().asFile.toPath()
                        listOf(
                            ParameterGenerator(),
                            TypesGenerator(),
                            ProjectionGenerator(),
                            EventGenerator(),
                            EventChainGenerator(),
                        ).forEach { generator ->
                            generator.generate(
                                decodedSchema,
                                packageName.get() + ".${
                                    configSchema.name.lowercase().removeSuffix(".json")
                                }"
                            ).forEach {
                                it.writeTo(outputDir)
                            }
                        }
                    }
            }
        }
    }
}



