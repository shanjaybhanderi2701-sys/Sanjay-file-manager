package com.appblish.filora.buildlogic

import com.android.build.gradle.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Baseline for every Android library module (`core-ui`, `core-database`, `feature-*`).
 * Applies AGP + Kotlin, the shared SDK/Java config, and wires test libraries.
 */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply("com.android.library")
            apply("org.jetbrains.kotlin.android")
        }

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = libs.targetSdkVersion
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            testOptions.targetSdk = libs.targetSdkVersion
            // Robolectric renders real Compose and reads merged Android resources on the JVM
            // (core-ui Roborazzi; feature-module screen-render coverage tests, APP-175).
            // Enabled library-wide so any module can host Robolectric unit tests.
            testOptions.unitTests.isIncludeAndroidResources = true
        }

        dependencies {
            add("testImplementation", libs.findLibrary("junit4").get())
            add("testImplementation", libs.findLibrary("truth").get())
            add("testImplementation", libs.findLibrary("kotlinx-coroutines-test").get())
            add("testImplementation", libs.findLibrary("turbine").get())
            add("testImplementation", libs.findLibrary("mockk").get())

            // Every library module declares `testInstrumentationRunner = AndroidJUnitRunner`
            // above, so every library module must also carry the runner (+ AndroidJUnit4)
            // on its androidTest classpath. Without this, `connectedDebugAndroidTest` fails
            // to instantiate the instrumentation before a single test runs (e.g. core-data,
            // which is a library module but does not apply the Room convention). See APP-150.
            add("androidTestImplementation", libs.findLibrary("androidx-test-ext-junit").get())
            add("androidTestImplementation", libs.findLibrary("androidx-test-runner").get())
        }
    }
}
