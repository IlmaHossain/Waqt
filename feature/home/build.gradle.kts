// :feature:home — Times tab: next-prayer hero with countdown ring and today's prayer
// list with bell toggles. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.feature.home"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
