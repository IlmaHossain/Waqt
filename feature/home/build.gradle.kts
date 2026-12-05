// :feature:home — Times tab: next-prayer hero with countdown ring, Gregorian and Hijri
// dates, and today's prayer list with an adhan bell per prayer (FR-HOME-01…05).
// The monthly timetable (FR-HOME-06) joins this module in Phase 4.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.home"
}
