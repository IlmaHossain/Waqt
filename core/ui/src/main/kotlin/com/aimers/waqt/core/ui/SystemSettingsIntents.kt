// Opens the phone settings screens that make the adhan reliable (FR-REL-01, FR-REL-02,
// FR-ADH-16, FR-ONB-05): notifications, exact alarms, full-screen alerts, battery and the
// maker-specific autostart screens. Every launch falls back to the app's details screen.

package com.aimers.waqt.core.ui

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

object SystemSettingsIntents {
    fun openNotificationSettings(context: Context) =
        launch(
            context,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )

    /** Android 12+ "Alarms & reminders". Earlier versions don't need it. */
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            launch(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri(context)))
        }
    }

    /** Android 14+ "Full-screen notifications". */
    fun openFullScreenSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            launch(context, Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri(context)))
        } else {
            openAppDetails(context)
        }
    }

    /**
     * Opens the battery-optimisation list so the user can choose "No restrictions". The direct
     * exemption request (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) is avoided because Google Play
     * restricts it to a few app categories.
     */
    fun openBatterySettings(context: Context) =
        launch(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))

    /** Tries the known autostart screens for this phone's maker, newest first (FR-REL-02). */
    fun openAutostartSettings(context: Context) {
        val maker = Build.MANUFACTURER.lowercase()
        val candidates =
            AUTOSTART_SCREENS.entries
                .firstOrNull { (brands, _) ->
                    brands.any(maker::contains)
                }?.value
                .orEmpty()
        for (component in candidates) {
            val intent = Intent().setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, intent)) return
        }
        openAppDetails(context)
    }

    fun openAppDetails(context: Context) {
        tryStart(
            context,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                packageUri(context),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Makers whose phones have an autostart screen, and that screen's known components. */
    private val AUTOSTART_SCREENS: Map<Set<String>, List<ComponentName>> =
        mapOf(
            setOf("xiaomi", "redmi", "poco") to
                listOf(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity",
                    ),
                ),
            setOf("oppo", "realme", "oneplus") to
                listOf(
                    ComponentName(
                        "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                    ),
                    ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                    ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
                ),
            setOf("vivo", "iqoo") to
                listOf(
                    ComponentName(
                        "com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
                    ),
                    ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
                ),
            setOf("huawei", "honor") to
                listOf(
                    ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
                    ),
                    ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.optimize.process.ProtectActivity",
                    ),
                ),
            setOf("asus") to
                listOf(
                    ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity"),
                ),
        )

    /** Lower-case maker names that have an autostart screen. */
    val AUTOSTART_MAKERS: Set<String> = AUTOSTART_SCREENS.keys.flatten().toSet()

    private fun packageUri(context: Context) = Uri.parse("package:${context.packageName}")

    private fun launch(
        context: Context,
        intent: Intent,
    ) {
        if (!tryStart(context, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) openAppDetails(context)
    }

    private fun tryStart(
        context: Context,
        intent: Intent,
    ): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
}
