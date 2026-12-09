// :feature:qibla — Qibla tab (Qibla.png, FR-QIB-01…05): live compass dial with the Kaaba marker,
// alignment within ±3° with a haptic tick, bearing, distance to Makkah, sensor accuracy and a
// calibration prompt. Without a compass it shows the bearing in words (FR-QIB-06 map is not built).

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.qibla"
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
