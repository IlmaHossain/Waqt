// :core:data — repository implementations. Combines :core:database, :core:datastore and
// :core:location behind the repository interfaces declared in :core:domain, and maps
// storage types to domain types. (Empty until Phase 2.)

plugins {
    alias(libs.plugins.waqt.android.library)
}

android {
    namespace = "com.aimers.waqt.core.data"
}

dependencies {
    implementation(project(":core:domain"))
}
