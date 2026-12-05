// :app — the installable Android app. Holds the Application, MainActivity and (from
// Phase 2) the navigation graph and Hilt setup. It wires the core and feature modules
// together; it should contain little logic of its own.

plugins {
    alias(libs.plugins.waqt.android.application)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt"

    defaultConfig {
        applicationId = "com.aimers.waqt"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
