// :feature:settings — Settings tab and its sub-screens: offline city search (FR-LOC-02), method
// picker with custom angles and high-latitude rule (FR-PT-02, FR-PT-04), manual adjustments
// (FR-PT-05), madhab, language, Hijri offset and appearance (FR-SET-01…03). The reliability
// checklist and diagnostics (FR-REL) join in Phase 3.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.settings"
}
