// :feature:reminder — the per-prayer reminder editor (window bar, four triggers, time wheel
// limited to the window, sound, early heads-up, silent override; FR-ADH-01…05, FR-ADH-17), the
// sound picker with previews (FR-ADH-06…08) and the "Adhan & reminders" list.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.reminder"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
