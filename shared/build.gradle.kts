// Copyright (c) 2026 Arthur Golubtsov <goldartt@gmail.com>
// Copyright (c) 2026 Eugene Molotkov
// Repository: https://github.com/goldarte/mavlink-joystick

import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    "androidRuntimeClasspath"(libs.compose.uiTooling)
}

compose {
    resources {
        packageOfResClass = "com.goldarte.mavlinkjoystick.shared"
        generateResClass = auto
    }
}

val localTests = tasks.register("localTests") {
    group = "verification"
    description = "Runs common and Android host tests before local application builds."
    dependsOn("testAndroidHostTest")
}

tasks.withType<Test>().configureEach {
    if (name == "testAndroidHostTest") {
        doNotTrackState("Local application builds must run the tests every time.")
    }
}

kotlin {
    android {
        namespace = "com.goldarte.mavlinkjoystick.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "MavlinkJoystick"
            isStatic = true
            linkTaskProvider.configure {
                dependsOn(localTests)
            }
        }
    }

    sourceSets {
        val androidMain by getting {
            dependencies {
                implementation(libs.android.mavlink)
            }
        }

        val commonMain by getting {
            dependencies {
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.material3)
                implementation(libs.compose.ui)
                implementation(libs.compose.components.resources)
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.compose.material.icons)

                implementation(libs.androidx.lifecycle.viewmodelCompose)
                implementation(libs.androidx.lifecycle.runtimeCompose)

                implementation(libs.koin.core)
                implementation(libs.koin.compose.viewmodel)

                implementation(libs.navigation3.ui)
                implementation(libs.navigation3.lifecycle.viewmodel)

                implementation(libs.kotlin.serialization.core)

                implementation(libs.datastore)
                implementation(libs.datastore.preferences)
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}
