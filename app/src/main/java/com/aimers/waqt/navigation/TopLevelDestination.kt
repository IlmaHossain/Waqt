// The four bottom-bar tabs (Times, Qibla, Calendar, Settings): route, icon and label.

package com.aimers.waqt.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.aimers.waqt.R
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.feature.calendar.CalendarDestination
import com.aimers.waqt.feature.home.navigation.HomeDestination
import com.aimers.waqt.feature.qibla.navigation.QiblaDestination
import com.aimers.waqt.feature.settings.navigation.SettingsDestination
import kotlin.reflect.KClass

enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val icon: ImageVector,
    @StringRes val label: Int,
) {
    TIMES(HomeDestination, HomeDestination::class, WaqtIcons.Clock, R.string.nav_times),
    QIBLA(QiblaDestination, QiblaDestination::class, WaqtIcons.Compass, R.string.nav_qibla),
    CALENDAR(CalendarDestination, CalendarDestination::class, WaqtIcons.Calendar, R.string.nav_calendar),
    SETTINGS(SettingsDestination, SettingsDestination::class, WaqtIcons.Settings, R.string.nav_settings),
}
