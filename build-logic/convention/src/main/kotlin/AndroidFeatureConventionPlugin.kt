// Convention plugin `waqt.android.feature` for :feature:* modules (one screen area each).
// Bundles everything a feature needs: Android library + Compose + Hilt, type-safe
// navigation routes (kotlinx-serialization), and the core modules features may use.
// Features talk to :core:domain use cases only, never to data modules (CLAUDE.md).

import com.aimers.waqt.buildlogic.lib
import com.aimers.waqt.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("waqt.android.library")
        pluginManager.apply("waqt.android.compose")
        pluginManager.apply("waqt.hilt")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        dependencies {
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:ui"))

            add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-hilt-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-navigation-compose"))
            add("implementation", libs.lib("kotlinx-serialization-json"))

            add("testImplementation", libs.lib("kotlinx-coroutines-test"))
            add("testImplementation", libs.lib("turbine"))
        }
    }
}
