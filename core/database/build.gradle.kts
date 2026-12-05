// :core:database — Room database (waqt.db): reminder rules, saved cities, offline city
// index, alarm bookkeeping and the adhan log. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
}

android {
    namespace = "com.aimers.waqt.core.database"
}

dependencies {
    implementation(project(":core:domain"))
}
