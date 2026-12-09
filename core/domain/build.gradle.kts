// :core:domain — the heart of the app and the innermost layer. Entities, repository
// interfaces (ports) and use cases, including prayer-time maths. Pure Kotlin/JVM: no
// android.*, no Compose, no Room (see CLAUDE.md). Every other module may depend on it;
// it depends on no other project module.

plugins {
    alias(libs.plugins.waqt.jvm.library)
}

dependencies {
    // Compile-time only, for @Keep on enums used as navigation arguments (no android.* classes).
    compileOnly(libs.androidx.annotation)
    implementation(libs.adhan2)
    api(libs.kotlinx.coroutines.core)
    api(libs.javax.inject)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
