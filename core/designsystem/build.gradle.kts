// :core:designsystem — the Compose theme built from docs/design/tokens.md (colours, type,
// shapes, spacing, bundled fonts) plus shared UI components. Every screen uses it, so
// the app looks consistent and tokens are never copied as raw hex values.

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
}

android {
    namespace = "com.aimers.waqt.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.graphics)
}
