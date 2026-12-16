// :feature:qibla — Qibla tab (FR-QIB-01…05): the "Kaaba guide", a large Kaaba that moves around a plain circle,
// alignment within ±3° with a vibration, bearing, distance to Makkah and a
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
