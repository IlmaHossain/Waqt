// Convention plugin `waqt.android.library`, used by every Android module except :app
// (core data/platform modules and all feature modules). Shared SDK levels, Java 17, JUnit 5.

import com.aimers.waqt.buildlogic.configureAndroidLibrary
import com.aimers.waqt.buildlogic.configureJUnit5
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> { configureAndroidLibrary(this) }
        configureJUnit5()
    }
}
