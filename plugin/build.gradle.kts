import com.vanniktech.maven.publish.GradlePlugin
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SonatypeHost

plugins {
    `kotlin-dsl`
    `maven-publish`
    `java-gradle-plugin`
    alias(libs.plugins.serialization)
    alias(libs.plugins.kotlin.jvm)
    signing
    id("com.vanniktech.maven.publish") version "0.30.0"
}

group = "io.github.izzzgoy.plugin"
version = "2.0.0-dev02"

kotlin {
    sourceSets {
        java {
            dependencies {
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
                implementation("com.squareup:kotlinpoet:2.1.0")
                implementation("io.github.izzzgoy:ndimmatrix-core:1.0.5")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
                implementation("net.pwall.json:json-kotlin-schema:0.56")

                implementation(libs.scripting.jvm.host)
                implementation(libs.scripting.jvm)
                implementation(libs.scripting.jsr223)
                implementation(libs.scripting.common)
                implementation(libs.scripting.dependencies)
                implementation(libs.scripting.dependencies.maven)
                implementation("org.jetbrains.kotlin:kotlin-script-util:1.3.61")

                implementation(libs.kotlin.compiler.embeddable)

                implementation(projects.models)
            }
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17)) // Downgrade to 17
    }
}



gradlePlugin {
    website.set("https://github.com/IzzzGoy/Arcitech")
    vcsUrl.set("https://github.com/IzzzGoy/Arcitech")
    plugins {
        create("architect") {
            id = "io.github.izzzgoy.plugin"
            implementationClass = "io.github.izzzgoy.plugin.ArchitectPlugin"

            displayName = "N-Dimm matrixes architect plugin"
            description = "Generate more! Write less!"
            tags.set(listOf("ndimmatrix", "architect", "generation"))
        }
    }
}

mavenPublishing {
    configure(
        GradlePlugin(
            javadocJar = JavadocJar.Javadoc(),
            sourcesJar = true,
        )
    )

    publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL)

    signAllPublications()
    coordinates(group.toString(), "architect", version.toString())
    pom {
        name.set("NDM Achitect")
        description.set("Architecture component system")
        url.set("https://github.com/IzzzGoy/Arcitech")

        licenses {
            license {
                name.set("MIT")
                url.set("https://opensource.org/licenses/MIT")
            }
        }
        developers {
            developer {
                id.set("FromGoy")
                name.set("Alexey")
                email.set("xzadmoror@gmail.com")
            }
        }
        scm {
            url.set("https://github.com/IzzzGoy/Arcitech")
        }
    }
}
