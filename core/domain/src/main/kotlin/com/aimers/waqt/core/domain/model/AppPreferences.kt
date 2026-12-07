// App-level user choices that are not part of prayer-time calculation: theme, dynamic colour,
// Hijri offset, onboarding, and adhan audio policy (FR-SET-02/03, FR-CAL, FR-ADH-11/17).

package com.aimers.waqt.core.domain.model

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
 * @property hijriOffsetDays −2…+2 days to match local moon sighting.
 *   TODO(SRS-question): PLAN.md open question — should Bangladesh default to −1? Default is 0 until decided.
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val hijriOffsetDays: Int = 0,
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

    companion object {
        val HIJRI_OFFSET_RANGE = -2..2
    }
}
