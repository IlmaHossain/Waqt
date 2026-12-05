// Tests the method/madhab suggestion by country used on onboarding step 3 (FR-ONB-03).

package com.aimers.waqt.core.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RecommendedCalculationTest {

    @Test
    fun `FR-ONB-03 Bangladesh gets Karachi and Hanafi`() {
        val result = RecommendedCalculation.forCountry("BD")
        assertEquals(CalculationMethod.KARACHI, result.method)
        assertEquals(Madhab.HANAFI, result.madhab)
    }

    @Test
    fun `country code is case-insensitive`() {
        assertEquals(RecommendedCalculation.forCountry("BD"), RecommendedCalculation.forCountry("bd"))
    }

    @Test
    fun `Saudi Arabia gets Umm al-Qura and Shafi'i`() {
        val result = RecommendedCalculation.forCountry("SA")
        assertEquals(CalculationMethod.UMM_AL_QURA, result.method)
        assertEquals(Madhab.SHAFI, result.madhab)
    }

    @Test
    fun `unknown or missing country falls back to Muslim World League and Shafi'i`() {
        listOf(null, "ZZ").forEach { code ->
            val result = RecommendedCalculation.forCountry(code)
            assertEquals(CalculationMethod.MUSLIM_WORLD_LEAGUE, result.method)
            assertEquals(Madhab.SHAFI, result.madhab)
        }
    }
}
