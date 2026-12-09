// :core:database — Room databases. `waqt.db` holds user data (reminder rules; later saved
// cities); `alarm.db` holds alarm bookkeeping and the adhan log (excluded from backup). `cities.db` is the read-only offline city index,
// shipped prepackaged in assets/ and replaced wholesale on app updates. Schema JSON is
// exported to schemas/ and used by tools/build_city_db.py to generate the asset.

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.room)
    alias(libs.plugins.waqt.hilt)
}

android {
    namespace = "com.aimers.waqt.core.database"
    testOptions.unitTests.isIncludeAndroidResources = true
}

// Exported schemas are test assets, so MigrationTestHelper can open the old versions. Configured
// through the new DSL type: under AGP 9 the `android { sourceSets }` accessor fails a cast.
extensions.configure<com.android.build.api.dsl.LibraryExtension> {
    sourceSets
        .getByName("test")
        .assets.directories
        .add("$projectDir/schemas")
}

dependencies {
    implementation(project(":core:domain"))

    // Robolectric runs on JUnit 4; the vintage engine lets JUnit 5's platform run those tests.
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
}
