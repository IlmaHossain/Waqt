// :feature:qibla — Qibla tab: compass, bearing and distance to Makkah. (Empty until Phase 4.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.feature.qibla"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
