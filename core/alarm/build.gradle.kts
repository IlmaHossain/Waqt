// :core:alarm — the adhan engine on Android: books exact alarms (AlarmManager), receives them,
// plays the adhan in a foreground service on the alarm stream (Media3), shows the full-screen
// alert, reschedules after boot/time/zone/package changes and daily (WorkManager), and reads the
// phone's reliability status (FR-ADH-06…17, FR-REL-01…05).

plugins {
    alias(libs.plugins.waqt.android.library)
    alias(libs.plugins.waqt.android.compose)
    alias(libs.plugins.waqt.hilt)
}

android {
    namespace = "com.aimers.waqt.core.alarm"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.work.runtime)

    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
