// Convention plugin `waqt.jvm.library` for pure Kotlin modules with no Android code
// (:core:domain, :core:common). These run their tests on the plain JVM, so they are fast.

import com.aimers.waqt.buildlogic.configureJUnit5
import com.aimers.waqt.buildlogic.libs
import com.aimers.waqt.buildlogic.version
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** Pure Kotlin/JVM module (no Android). Used by :core:domain and :core:common. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        val jvmTarget = libs.version("jvmTarget")
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.toVersion(jvmTarget)
            targetCompatibility = JavaVersion.toVersion(jvmTarget)
        }
        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions.jvmTarget.set(JvmTarget.fromTarget(jvmTarget))
        }
        configureJUnit5()
    }
}
