// Suggests a calculation method and madhab from the location's country, used to
// pre-select onboarding step 3 (FR-ONB-03). The user can always change both.

package com.aimers.waqt.core.domain.model

object RecommendedCalculation {
    private val hanafiCountries = setOf("BD", "PK", "IN", "AF", "TR", "UZ", "TJ", "KZ", "KG", "TM", "AZ")

    private val methodByCountry: Map<String, CalculationMethod> =
        buildMap {
            listOf("BD", "PK", "IN", "AF").forEach { put(it, CalculationMethod.KARACHI) }
            put("SA", CalculationMethod.UMM_AL_QURA)
            put("EG", CalculationMethod.EGYPTIAN)
            put("AE", CalculationMethod.DUBAI)
            put("QA", CalculationMethod.QATAR)
            put("KW", CalculationMethod.KUWAIT)
            listOf("SG", "MY", "ID", "BN").forEach { put(it, CalculationMethod.SINGAPORE) }
            put("TR", CalculationMethod.TURKEY)
            listOf("US", "CA").forEach { put(it, CalculationMethod.NORTH_AMERICA) }
            put("GB", CalculationMethod.MOONSIGHTING_COMMITTEE)
        }

    /** Method + madhab for [countryCode] (ISO alpha-2); Muslim World League + Shafi'i when unknown. */
    fun forCountry(countryCode: String?): CalculationSettings {
        val code = countryCode?.uppercase()
        return CalculationSettings(
            method = methodByCountry[code] ?: CalculationMethod.MUSLIM_WORLD_LEAGUE,
            madhab = if (code in hanafiCountries) Madhab.HANAFI else Madhab.SHAFI,
        )
    }
}
