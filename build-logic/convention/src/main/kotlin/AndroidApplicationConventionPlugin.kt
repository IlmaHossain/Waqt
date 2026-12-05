// Convention plugin `waqt.android.application`, used only by :app.
// Applies the Android application plugin with shared SDK levels, Java 17 and JUnit 5.

import com.aimers.waqt.buildlogic.configureAndroidApplication
import com.aimers.waqt.buildlogic.configureJUnit5
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        extensions.configure<ApplicationExtension> { configureAndroidApplication(this) }
        configureJUnit5()
    }
}
