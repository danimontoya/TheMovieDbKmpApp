import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.kotlin.serialization)
}

abstract class GenerateTmdbSecretsTask : DefaultTask() {

    @get:Input
    abstract val token: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = outputDir.get().asFile.resolve("org/danieh/tmdb/data/network/TmdbSecrets.kt")
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package org.danieh.tmdb.data.network
            |
            |internal const val TMDB_API_TOKEN: String = "${token.get()}"
            |
            """.trimMargin()
        )
    }
}

val tmdbApiToken: String = run {
    val localProperties = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
    val token = localProperties.getProperty("tmdb.apiToken") ?: System.getenv("TMDB_API_TOKEN") ?: ""
    if (token.isBlank()) {
        logger.warn(
            "⚠️ TMDB API token no configurado. Agregá `tmdb.apiToken=<tu token>` a local.properties " +
                "o la variable de entorno TMDB_API_TOKEN. Las llamadas a la API van a fallar con 401."
        )
    }
    token
}

val generateTmdbSecrets = tasks.register<GenerateTmdbSecretsTask>("generateTmdbSecrets") {
    token.set(tmdbApiToken)
    outputDir.set(layout.buildDirectory.dir("generated/tmdbSecrets"))
}

kotlin {
    android {
        namespace = "org.danieh.tmdb.data.network"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        withHostTestBuilder {
        }

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "networkKit"
        }
    }

    jvm("desktop")

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        val desktopMain = getByName("desktopMain")
        val desktopTest = getByName("desktopTest")

        commonMain {
            kotlin.srcDir(generateTmdbSecrets.map { it.outputDir })
        }

        commonMain.dependencies {
            implementation(projects.domain)
            implementation(libs.arrow.core)
            implementation(libs.kotlin.stdlib)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.utils)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        desktopMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }

        desktopTest.dependencies {
            implementation(projects.domain)
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
