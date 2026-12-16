// Converts between the stored UserSettings record and domain types. Unknown or damaged
// values fall back to defaults instead of crashing, so an old or newer file still loads.

package com.aimers.waqt.core.data.repository

import com.aimers.waqt.core.datastore.StoredLocation
import com.aimers.waqt.core.datastore.UserSettings
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ThemeMode
import java.time.DateTimeException
import java.time.ZoneId

private inline fun <reified E : Enum<E>> enumOrNull(name: String): E? = enumValues<E>().firstOrNull { it.name == name }

internal fun UserSettings.toCalculationSettings(): CalculationSettings {
    val defaults = CalculationSettings()
    return CalculationSettings(
        method = enumOrNull<CalculationMethod>(calculationMethod) ?: defaults.method,
        madhab = enumOrNull<Madhab>(madhab) ?: defaults.madhab,
        highLatitudeRule = enumOrNull<HighLatitudeRule>(highLatitudeRule),
        adjustmentsMinutes =
            adjustmentsMinutes
                .mapNotNull { (key, minutes) -> enumOrNull<Prayer>(key)?.let { it to minutes } }
                .filter { (_, minutes) -> minutes in CalculationSettings.ADJUSTMENT_RANGE }
                .toMap(),
        customFajrAngle =
            customFajrAngle.takeIf {
                it in CalculationSettings.ANGLE_RANGE
            } ?: defaults.customFajrAngle,
        customIshaAngle =
            customIshaAngle.takeIf {
                it in CalculationSettings.ANGLE_RANGE
            } ?: defaults.customIshaAngle,
    )
}

internal fun UserSettings.withCalculationSettings(settings: CalculationSettings): UserSettings =
    copy(
        calculationMethod = settings.method.name,
        madhab = settings.madhab.name,
        highLatitudeRule = settings.highLatitudeRule?.name.orEmpty(),
        adjustmentsMinutes = settings.adjustmentsMinutes.filterValues { it != 0 }.mapKeys { it.key.name },
        customFajrAngle = settings.customFajrAngle,
        customIshaAngle = settings.customIshaAngle,
    )

internal fun UserSettings.toAppPreferences(): AppPreferences =
    AppPreferences(
        themeMode = enumOrNull<ThemeMode>(themeMode) ?: ThemeMode.SYSTEM,
        useDynamicColor = useDynamicColor,
        hijriOffsetDays = hijriOffsetDays.coerceIn(AppPreferences.HIJRI_OFFSET_RANGE),
        // Before v1.2 there was no flag: a stored non-zero offset was the user's choice; a 0 now
        // means "use the location's default" (−1 in Bangladesh), as decided on 16 Dec 2026.
        hijriOffsetUserSet = hijriOffsetSet || hijriOffsetDays != 0,
        onboardingDone = onboardingDone,
        playOnSilent = playOnSilent,
        playDuringDnd = playDuringDnd,
        autostartConfirmed = autostartConfirmed,
    )

internal fun UserSettings.withAppPreferences(preferences: AppPreferences): UserSettings =
    copy(
        themeMode = preferences.themeMode.name,
        useDynamicColor = preferences.useDynamicColor,
        hijriOffsetDays = preferences.hijriOffsetDays,
        hijriOffsetSet = preferences.hijriOffsetUserSet,
        onboardingDone = preferences.onboardingDone,
        playOnSilent = preferences.playOnSilent,
        playDuringDnd = preferences.playDuringDnd,
        autostartConfirmed = preferences.autostartConfirmed,
    )

internal fun UserSettings.toLocationMode(): LocationMode = enumOrNull<LocationMode>(locationMode) ?: LocationMode.GPS

internal fun StoredLocation.toGeoLocation(): GeoLocation? =
    try {
        GeoLocation(
            latitude = latitude,
            longitude = longitude,
            zoneId = ZoneId.of(timezone),
            name = nameEn.takeIf { it.isNotBlank() }?.let { LocalizedName(it, nameBn.takeIf(String::isNotBlank)) },
            countryCode = countryCode.takeIf { it.isNotBlank() },
        )
    } catch (e: DateTimeException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

internal fun GeoLocation.toStored(): StoredLocation =
    StoredLocation(
        latitude = latitude,
        longitude = longitude,
        timezone = zoneId.id,
        nameEn = name?.en.orEmpty(),
        nameBn = name?.bn.orEmpty(),
        countryCode = countryCode.orEmpty(),
    )
