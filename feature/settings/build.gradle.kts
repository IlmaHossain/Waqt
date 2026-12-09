// :feature:settings — Settings tab and its sub-screens: offline city search (FR-LOC-02), method
// picker with custom angles and high-latitude rule (FR-PT-02, FR-PT-04), manual adjustments
// (FR-PT-05), madhab, language, Hijri offset and appearance (FR-SET-01…03). The reliability
// checklist and diagnostics (FR-REL) join in Phase 3.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.settings"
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
