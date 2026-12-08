// :core:location — the phone's approximate position (coarse permission only, FR-LOC-01) and
// its compass (rotation-vector sensor + magnetic declination, FR-QIB-02/05).
// Uses Google's Fused Location Provider when Play services is present and falls back to
// Android's LocationManager otherwise. No background location (NFR-09). Naming the place
// and finding its time zone is done offline from the city index, not by a geocoder.

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.hilt)
}

android {
    namespace = "com.aimers.waqt.core.location"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.core)
}
