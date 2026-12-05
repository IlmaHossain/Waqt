// :core:location — GPS (Fused Location, with LocationManager fallback), reverse geocoding
// and the bundled offline city search. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
}

android {
    namespace = "com.aimers.waqt.core.location"
}

dependencies {
    implementation(project(":core:domain"))
}
