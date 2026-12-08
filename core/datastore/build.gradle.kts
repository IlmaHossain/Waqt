// :core:datastore — typed DataStore for user settings and the current location (SRS §6).
// Stored as protobuf bytes via kotlinx-serialization-protobuf, which gives Proto DataStore's
// format without needing the protobuf Gradle plugin/codegen.

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.aimers.waqt.core.datastore"
}

dependencies {
    api(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.protobuf)

    testImplementation(libs.kotlinx.coroutines.test)
}
