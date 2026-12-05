// :feature:calendar — Calendar tab: Hijri + Gregorian month grid, Islamic events and the monthly timetable
// (FR-CAL). Built in Phase 4; until then the tab shows a short "coming soon" note.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.calendar"
}
