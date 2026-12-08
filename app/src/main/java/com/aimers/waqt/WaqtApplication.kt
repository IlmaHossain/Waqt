// Application class. @HiltAndroidApp makes it the root of Hilt's dependency graph; on start it
// launches the scheduling observer that keeps the next adhan alarms booked (FR-ADH-13/14).

package com.aimers.waqt

import android.app.Application
import com.aimers.waqt.core.alarm.SchedulingObserver
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class WaqtApplication : Application() {

    @Inject lateinit var schedulingObserver: SchedulingObserver

    override fun onCreate() {
        super.onCreate()
        // Creates notification channels and rebooks alarms whenever their inputs change.
        schedulingObserver.start()
    }
}
