// :core:datastore — Proto DataStore for user settings: language, calculation method,
// madhab, Hijri offset, theme, location, silent/DND playback. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
}

android {
    namespace = "com.aimers.waqt.core.datastore"
}

dependencies {
    implementation(project(":core:domain"))
}
