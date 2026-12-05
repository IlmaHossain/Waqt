// :core:common — small pure-Kotlin helpers shared by many modules: coroutine dispatcher
// qualifiers and a Result wrapper for flows. No Android code and no app logic.

plugins {
    alias(libs.plugins.waqt.jvm.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(libs.javax.inject)
}
