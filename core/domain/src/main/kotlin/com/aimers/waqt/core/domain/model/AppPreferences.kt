// App-level user choices that are not part of prayer-time calculation: theme, dynamic
// colour, Hijri offset and whether onboarding is finished (FR-SET-02, FR-SET-03, FR-CAL).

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
) {
    init {
        require(hijriOffsetDays in HIJRI_OFFSET_RANGE) { "Hijri offset must be in $HIJRI_OFFSET_RANGE" }
    }

    companion object {
        val HIJRI_OFFSET_RANGE = -2..2
    }
}
