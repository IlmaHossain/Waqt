// :feature:qibla — Qibla tab: compass, bearing and distance to Makkah (FR-QIB). Built in Phase 4; until then
// the tab shows a short "coming soon" note.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.qibla"
}
