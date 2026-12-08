// :feature:onboarding — first-run setup in three steps: language → location → method and
// madhab with a live preview (FR-ONB-01…04, FR-ONB-06). Permission explainers (FR-ONB-05)
// join the flow in Phase 3 with the alarm engine.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.onboarding"
}
