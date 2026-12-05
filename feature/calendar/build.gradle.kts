// :feature:calendar — Calendar tab: Hijri + Gregorian month grid, Islamic events and the
// monthly timetable. (Empty until Phase 4.)

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.feature.calendar"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
}
