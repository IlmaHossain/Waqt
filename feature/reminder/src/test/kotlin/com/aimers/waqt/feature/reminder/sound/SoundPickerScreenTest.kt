// Compose UI tests for the sound picker (Robolectric, JVM): the recorded adhan with its play and
// stop preview (FR-ADH-06, FR-ADH-08), the short and quiet options, the selected sound, picking,
// the Fajr-version note (FR-ADH-07) and the licence credits.

package com.aimers.waqt.feature.reminder.sound

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.Prayer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class SoundPickerScreenTest {
    @get:Rule val compose = createComposeRule()

    private val picked = mutableListOf<AdhanSound>()
    private val previews = mutableListOf<AdhanSound>()
    private var backs = 0

    private fun show(
        current: AdhanSound = AdhanSound.MAKKAH,
        previewing: AdhanSound? = null,
        prayer: Prayer = Prayer.ASR,
        canVibrate: Boolean = true,
    ) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                SoundPickerScreen(
                    prayer = prayer,
                    current = current,
                    previewing = previewing,
                    onPick = { picked += it },
                    onTogglePreview = { previews += it },
                    onBack = { backs++ },
                    canVibrate = canVibrate,
                )
            }
        }
    }

    /** The selectable radio row (its children are merged) whose text includes this sound's title. */
    private fun option(title: String) = compose.onNode(isSelectable() and hasText(title, substring = true))

    @Test
    fun titleNamesThePrayer_andBackGoesBack() {
        show(prayer = Prayer.MAGHRIB)
        compose.onNodeWithText("Adhan sound · Maghrib").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun FR_ADH_06_offersTheRecordedAdhanAndTheShortAndQuietOptions() {
        show()
        compose.onNode(hasText("Full adhan", ignoreCase = true)).assertExists()
        compose.onNodeWithText("Adhan").performScrollTo().assertExists()
        compose.onNode(hasText("Short & quiet", ignoreCase = true)).performScrollTo().assertExists()
        listOf("Takbir only", "Soft chime", "Vibrate only", "Silent notification").forEach {
            compose.onNodeWithText(it).performScrollTo().assertExists()
        }
    }

    @Test
    fun FR_ADH_06_theCurrentSoundIsSelected() {
        show(current = AdhanSound.SOFT_CHIME)
        option("Soft chime").performScrollTo().assertIsSelected()
        option("Takbir only").performScrollTo().assertIsNotSelected()
    }

    @Test
    fun FR_ADH_06_tappingASoundPicksIt() {
        show()
        compose.onNodeWithText("Vibrate only").performScrollTo().performClick()
        compose.onNodeWithText("Silent notification").performScrollTo().performClick()
        assertEquals(listOf(AdhanSound.VIBRATE_ONLY, AdhanSound.SILENT), picked)
    }

    @Test
    fun FR_ADH_08_previewButtonPlaysTheAdhan() {
        show()
        compose.onNodeWithContentDescription("Play preview of Adhan").performClick()
        assertEquals(listOf(AdhanSound.MAKKAH), previews)
    }

    @Test
    fun FR_ADH_08_whilePlaying_theButtonOffersStop() {
        show(previewing = AdhanSound.MAKKAH)
        compose.onNodeWithContentDescription("Play preview of Adhan").assertDoesNotExist()
        compose.onNodeWithContentDescription("Stop preview of Adhan").performClick()
        assertEquals(listOf(AdhanSound.MAKKAH), previews)
    }

    @Test
    fun FR_ADH_08_takbirChimeAndVibrateCanBePreviewedButSilentCannot() {
        show()
        compose.onNodeWithContentDescription("Play preview of Takbir only").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Play preview of Soft chime").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Play preview of Vibrate only").performScrollTo().performClick()
        assertEquals(listOf(AdhanSound.SHORT_TAKBIR, AdhanSound.SOFT_CHIME, AdhanSound.VIBRATE_ONLY), previews)
        compose.onAllNodesWithContentDescription("Play preview of", substring = true).assertCountEquals(4)
    }

    @Test
    fun FR_ADH_08_noVibratePreviewOnAPhoneWithoutAVibrator() {
        show(canVibrate = false)
        compose.onNodeWithContentDescription("Play preview of Vibrate only").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("Play preview of", substring = true).assertCountEquals(3)
    }

    @Test
    fun FR_ADH_07_explainsThatFajrUsesItsOwnVersion() {
        show()
        compose.onNode(hasText("Fajr always uses the Fajr version", substring = true)).performScrollTo().assertExists()
    }

    @Test
    fun showsTheLicenceCredits() {
        show()
        compose.onNode(hasText("CC BY 3.0", substring = true)).performScrollTo().assertExists()
    }
}
