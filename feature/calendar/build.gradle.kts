// :feature:calendar — Calendar tab (Calendar.png, FR-CAL-01…06): Hijri + Gregorian month grid,
// the selected day with a link to its prayer times, and upcoming Islamic events.

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.calendar"
}
