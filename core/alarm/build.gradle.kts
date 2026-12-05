// :core:alarm — adhan delivery: AlarmManager scheduler, boot/time-change receivers, the
// foreground AdhanPlaybackService and notification channels. (Empty until Phase 3.)

plugins {
    alias(libs.plugins.waqt.android.library)
}

android {
    namespace = "com.aimers.waqt.core.alarm"
}

dependencies {
    implementation(project(":core:domain"))
}
