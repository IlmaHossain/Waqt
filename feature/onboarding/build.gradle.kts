// :feature:onboarding — first-run flow: language, location, method/madhab and the
// permission explainers. Talks only to use cases. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.feature.onboarding"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
