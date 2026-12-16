// App-level user choices that are not part of prayer-time calculation: theme, dynamic colour,
// Hijri offset, onboarding, and adhan audio policy (FR-SET-02/03, FR-CAL, FR-ADH-11/17).

package com.aimers.waqt.core.domain.model

import java.time.ZoneId

/** UI language (FR-LANG-01). Stored by the platform's per-app locale, not by the app. */
enum class AppLanguage {
    ENGLISH,
    BANGLA,
}

/** Light, dark or follow the system (FR-SET-02). */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * @property hijriOffsetDays the user's own −2…+2 day offset to match local moon sighting; only
 *   used when [hijriOffsetUserSet]. Otherwise the location's default applies (FR-CAL-03), see
 *   [effectiveHijriOffset].
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val hijriOffsetUserSet: Boolean = false,
    val onboardingDone: Boolean = false,
    /** "Play adhan when phone is on silent", ON by default (FR-ADH-17). */
    val playOnSilent: Boolean = true,
    /** "Play adhan during Do Not Disturb", OFF by default (FR-ADH-11). */
    val playDuringDnd: Boolean = false,
    /** The user opened the phone's autostart setting; it can't be detected (FR-REL-01). */
    val autostartConfirmed: Boolean = false,
) {
    init {
        require(hijriOffsetDays in HIJRI_OFFSET_RANGE) { "Hijri offset must be in $HIJRI_OFFSET_RANGE" }
    }

    /** The offset to apply at a location in [zone]: the user's own, else that place's default. */
    fun effectiveHijriOffset(zone: ZoneId): Int = if (hijriOffsetUserSet) hijriOffsetDays else defaultHijriOffset(zone)

    companion object {
        val HIJRI_OFFSET_RANGE = -2..2

        private val BANGLADESH: ZoneId = ZoneId.of("Asia/Dhaka")

        /**
         * Bangladesh starts each month one day after Umm al-Qura (java.time's Hijrah calendar):
         * 10 of 10 checked months in 2024–26 and all 13 month starts in IFB's official 2027 list
         * (docs/references/ifb-2027-hijri-month-starts-and-events.pdf). Elsewhere: 0 (FR-CAL-03).
         */
        fun defaultHijriOffset(zone: ZoneId): Int = if (zone.normalized() == BANGLADESH) -1 else 0
    }
}
