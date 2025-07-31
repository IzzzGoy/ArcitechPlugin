package io.github.izzzgoy.plugin.generator.v2

import com.squareup.kotlinpoet.FileSpec
import io.github.izzzgoy.plugin.models.v2.ProjectDataModel

interface ProjectGenerator {
    fun generate(projectDataModel: ProjectDataModel, packageName: String): List<FileSpec>
}