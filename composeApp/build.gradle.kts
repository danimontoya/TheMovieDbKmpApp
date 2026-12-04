import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {

    android {
        namespace = "org.danieh.tmdb.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        androidResources {
            enable = true
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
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

        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(projects.database)
            implementation(libs.roomRuntime)
            implementation(libs.sqlite.bundled)
            implementation(libs.ktor.client.darwin)
        }
        commonMain.dependencies {
            implementation(projects.domain)
            implementation(projects.network)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.navigation.compose.jetbrains)
            implementation(libs.androidx.navigationevent.compose.jetbrains)
            implementation(libs.arrow.core)
            implementation(libs.arrow.fx)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(libs.compose.material.icons)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.logging)

        }
        commonTest.dependencies {
            implementation(libs.compose.uiTest)
            implementation(libs.kotlin.test)
        }
        desktopMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.okhttp)
        }
        desktopTest.dependencies {
            implementation(libs.compose.testJunitDesktop)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

abstract class PrintKmpProjectDependenciesTask : DefaultTask() {

    @get:Input
    abstract val output: ListProperty<String>

    @TaskAction
    fun printDeps() {
        println("TheMovieDbKmpApp Project Dependencies:")
        output.get().forEach { println(it) }
    }
}

tasks.register<PrintKmpProjectDependenciesTask>("printKmpProjectDependencies") {
    val lines = mutableListOf<String>()

    project.configurations
        .filter { it.name.endsWith("MainImplementation") }
        .forEach { config ->
            val projectDependencies = config.dependencies.filterIsInstance<ProjectDependency>()
            if (projectDependencies.isNotEmpty()) {
                lines += "Configuration: ${config.name}"
                lines += projectDependencies.map {
                    "  - project: ${it.path}"
                }
            }
        }

    output.set(lines)
}
