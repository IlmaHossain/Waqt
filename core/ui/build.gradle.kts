// :core:ui — shared presentation code that knows about domain types: the English/Bangla
// formatter (Bangla digits ০–৯, day-part words, dates, Hijri months, FR-LANG-02/03), shared
// strings such as prayer names, and small composables used by several features.

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.core.ui"
}

dependencies {
    api(project(":core:domain"))
    api(project(":core:designsystem"))
}
