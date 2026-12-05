// Convention plugin `waqt.hilt`: adds Hilt dependency injection (with KSP code generation)
// to an Android module. Apply it to :app, data/platform modules that provide bindings,
// and (through waqt.android.feature) every feature module.

import com.aimers.waqt.buildlogic.lib
import com.aimers.waqt.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")
        dependencies {
            add("implementation", libs.lib("hilt-android"))
            add("ksp", libs.lib("hilt-compiler"))
        }
    }
}
