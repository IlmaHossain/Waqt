// :feature:calendar — Calendar tab (Calendar.png, FR-CAL-01…06): Hijri + Gregorian month grid,
// the selected day with a link to its prayer times, and upcoming Islamic events.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.calendar"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    // Compose UI tests run on the JVM with Robolectric, so `./gradlew test` covers them.
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
