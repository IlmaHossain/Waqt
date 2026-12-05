// Shared Android settings (compileSdk, minSdk, targetSdk, Java 17) used by the
// application and library convention plugins. Values come from the version catalog.

package com.aimers.waqt.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project

private val javaVersion = JavaVersion.VERSION_17

/**
 * Shared Android settings. AGP 9 compiles Kotlin itself (built-in Kotlin), so the
 * `org.jetbrains.kotlin.android` plugin is never applied.
 */
internal fun Project.configureAndroidApplication(extension: ApplicationExtension) = with(extension) {
    compileSdk = libs.version("compileSdk").toInt()
    defaultConfig {
        minSdk = libs.version("minSdk").toInt()
        targetSdk = libs.version("targetSdk").toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
}

internal fun Project.configureAndroidLibrary(extension: LibraryExtension) = with(extension) {
    compileSdk = libs.version("compileSdk").toInt()
    defaultConfig {
        minSdk = libs.version("minSdk").toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
}
