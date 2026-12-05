// :core:data — repository implementations. Combines :core:datastore (settings, location)
// and :core:database (reminder rules, city index) behind the repository interfaces declared
// in :core:domain, maps storage types to domain types, and binds everything with Hilt.

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.hilt)
}

android {
    namespace = "com.aimers.waqt.core.data"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(libs.androidx.appcompat)

    testImplementation(libs.kotlinx.coroutines.test)
}
