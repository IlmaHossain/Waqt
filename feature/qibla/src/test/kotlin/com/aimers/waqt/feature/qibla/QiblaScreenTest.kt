// Compose UI tests for the stateless Qibla screen, "Kaaba guide" layout (Robolectric, JVM): the
// status pill and plain-language hint for waiting, turning, aligned and calibration (FR-QIB-03,
// FR-QIB-05), the phone without a compass (FR-QIB-06), no location and standing at the Kaaba, the
// distance and direction cards (FR-QIB-01, FR-QIB-04), and the calibration card (FR-QIB-05).

package com.aimers.waqt.feature.qibla

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.CompassAccuracy
import com.aimers.waqt.core.domain.model.CompassHeading
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.QiblaDirection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class QiblaScreenTest {
    @get:Rule val compose = createComposeRule()

    private val dhaka =
        GeoLocation(
            latitude = 23.8103,
            longitude = 90.4125,
            zoneId = ZoneId.of("Asia/Dhaka"),
            name = LocalizedName("Dhaka", "ঢাকা"),
            countryCode = "BD",
        )
    private val direction = QiblaDirection(bearingDegrees = 278.0, distanceKm = 5172.0)

    private fun show(state: QiblaUiState) {
        compose.setContent { WaqtTheme(darkTheme = false) { QiblaScreen(state) } }
    }

    private fun ready(
        heading: CompassHeading? = null,
        aligned: Boolean = false,
        roughly: Boolean = false,
    ) = QiblaUiState(dhaka, direction, compassAvailable = true, heading = heading, aligned = aligned, roughly = roughly)

    private fun expectText(
        text: String,
        substring: Boolean = false,
    ) {
        compose.onNode(hasText(text, substring = substring)).performScrollTo().assertExists()
    }

    @Test
    fun showsTheTitleAndWhereItIsMeasuredFrom() {
        show(ready())
        expectText("Qibla")
        expectText("From Dhaka, Bangladesh")
    }

    @Test
    fun withoutALocation_asksForOne() {
        show(QiblaUiState())
        expectText("Choose a location in Settings to find the Qibla.")
    }

    @Test
    fun atTheKaaba_saysSo() {
        show(QiblaUiState(dhaka, QiblaDirection(null, 0.0)))
        expectText("You are at the Kaaba.")
    }

    @Test
    fun FR_QIB_06_withoutACompass_showsTheBearingAndDistanceButNoDial() {
        show(QiblaUiState(dhaka, direction, compassAvailable = false))
        expectText("The Qibla is 278° from true north", substring = true)
        expectText("Distance to Makkah")
        expectText("Qibla direction")
        compose.onNodeWithContentDescription("Kaaba guide.", substring = true).assertDoesNotExist()
    }

    @Test
    fun beforeTheFirstReading_asksToHoldThePhoneFlat() {
        show(ready())
        expectText("Hold the phone flat")
    }

    @Test
    fun FR_QIB_01_showsTheBearingAndTheDialDescription() {
        show(ready(CompassHeading(250f, CompassAccuracy.HIGH)))
        expectText("278°")
        compose.onNodeWithContentDescription("Kaaba guide. The Qibla is at 278 degrees from north.").assertExists()
    }

    @Test
    fun FR_QIB_03_pointingLeftOfTheQibla_saysTurnRight() {
        show(ready(CompassHeading(250f, CompassAccuracy.HIGH)))
        expectText("Turn right")
        expectText("Hold the phone flat and turn slowly to the right", substring = true)
        expectText("28° to go")
    }

    @Test
    fun FR_QIB_03_pointingRightOfTheQibla_saysTurnLeft() {
        show(ready(CompassHeading(300f, CompassAccuracy.HIGH)))
        expectText("Turn left")
        expectText("Hold the phone flat and turn slowly to the left", substring = true)
        expectText("22° to go")
    }

    @Test
    fun FR_QIB_03_whenAligned_saysFacingTheQibla() {
        show(ready(CompassHeading(278f, CompassAccuracy.HIGH), aligned = true))
        expectText("Facing the Qibla")
        expectText("The Kaaba is straight ahead of you.")
        compose.onNode(hasText("Turn ", substring = true)).assertDoesNotExist()
        compose.onNode(hasText("to go", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_QIB_05_aLowAccuracyReading_asksToCalibrate() {
        show(ready(CompassHeading(250f, CompassAccuracy.LOW)))
        expectText("Calibrate: move the phone in a figure 8")
        compose.onNode(hasText("Turn ", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_QIB_05_calibrationWinsEvenIfAlignedWasSet() {
        show(ready(CompassHeading(278f, CompassAccuracy.UNRELIABLE), aligned = true))
        expectText("Calibrate: move the phone in a figure 8")
        compose.onNodeWithText("Facing the Qibla").assertDoesNotExist()
    }

    @Test
    fun FR_QIB_05_lowAccuracyShowsTheCalibrationCardWithTips() {
        show(ready(CompassHeading(250f, CompassAccuracy.LOW)))
        expectText("Calibrate the compass")
        expectText("Keep it away from metal, magnets and magnetic cases.", substring = true)
        expectText("Not now")
    }

    @Test
    fun FR_QIB_05_goodAccuracyHasNoCalibrationCard() {
        show(ready(CompassHeading(250f, CompassAccuracy.HIGH)))
        compose.onNodeWithText("Calibrate the compass").assertDoesNotExist()
        compose.onNodeWithText("Not now").assertDoesNotExist()
    }

    @Test
    fun FR_QIB_05_notNowHidesTheCardButKeepsTheStatusLine() {
        show(ready(CompassHeading(250f, CompassAccuracy.UNRELIABLE)))
        compose.onNodeWithText("Not now").performScrollTo().performClick()
        compose.onNodeWithText("Calibrate the compass").assertDoesNotExist()
        expectText("Calibrate: move the phone in a figure 8")
    }

    @Test
    fun FR_QIB_05_theCardReturnsIfAccuracyDropsAgainAfterRecovering() {
        var accuracy by mutableStateOf(CompassAccuracy.LOW)
        compose.setContent { WaqtTheme(darkTheme = false) { QiblaScreen(ready(CompassHeading(250f, accuracy))) } }
        compose.onNodeWithText("Not now").performScrollTo().performClick()
        compose.onNodeWithText("Calibrate the compass").assertDoesNotExist()
        accuracy = CompassAccuracy.HIGH
        compose.waitForIdle()
        accuracy = CompassAccuracy.LOW
        compose.waitForIdle()
        expectText("Calibrate the compass")
    }

    @Test
    fun FR_QIB_04_directionCardShowsDegreesAndWords() {
        show(ready(CompassHeading(250f, CompassAccuracy.HIGH)))
        expectText("Qibla direction")
        expectText("278°")
        expectText("West, slightly north")
    }

    @Test
    fun beforeTheFirstReading_givesNoTurnHint() {
        show(ready())
        compose.onNode(hasText("to go", substring = true)).assertDoesNotExist()
        compose.onNode(hasText("Hold the phone flat and turn", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_QIB_01_distanceCardShowsKilometres() {
        show(ready(CompassHeading(250f, CompassAccuracy.HIGH)))
        expectText("Distance to Makkah")
        expectText("km", substring = true)
        expectText("5,172", substring = true)
        expectText("In a straight line")
    }

    @Test
    fun FR_QIB_03_mediumAccuracy_saysRoughlyFacing() {
        show(ready(CompassHeading(272f, CompassAccuracy.MEDIUM), roughly = true))
        compose.onNodeWithText("Roughly facing the Qibla (±10°)").assertExists()
        compose.onNodeWithText("Facing the Qibla").assertDoesNotExist()
        expectText("Almost there.", substring = true)
    }
}
