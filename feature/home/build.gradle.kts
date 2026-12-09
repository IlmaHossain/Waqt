// :feature:home — Times tab: next-prayer hero with countdown ring, Gregorian and Hijri
// dates, and today's prayer list with an adhan bell per prayer (FR-HOME-01…05).
// Also the monthly timetable (MonthlyTable.png, FR-HOME-06).

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.home"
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
