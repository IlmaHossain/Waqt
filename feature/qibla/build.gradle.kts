// :feature:qibla — Qibla tab (Qibla.png, FR-QIB-01…05): live compass dial with the Kaaba marker,
// alignment within ±3° with a haptic tick, bearing, distance to Makkah, sensor accuracy and a
// calibration prompt. Without a compass it shows the bearing in words (FR-QIB-06 map is not built).

plugins {
    alias(libs.plugins.waqt.android.feature)
}

android {
    namespace = "com.aimers.waqt.feature.qibla"
}
