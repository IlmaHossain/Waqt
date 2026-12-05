// :core:ui — shared composables and formatters that know about domain types, e.g. the
// English/Bangla time and digit formatter (০–৯, ভোর/সকাল …). (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.core.ui"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
