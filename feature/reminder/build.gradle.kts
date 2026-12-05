// :feature:reminder — per-prayer reminder editor bottom sheet (at start / after start /
// exact time / before end) with the window bar. (Empty until Phase 3.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.feature.reminder"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
