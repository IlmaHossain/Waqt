// :feature:settings — Settings tab: location, method, madhab, language, theme, sounds,
// reliability checklist and diagnostics. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.feature.settings"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
