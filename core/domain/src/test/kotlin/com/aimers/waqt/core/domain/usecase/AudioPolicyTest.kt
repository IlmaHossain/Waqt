// Table test of the adhan audio policy (FR-ADH-11, FR-ADH-17): reproduces AT-09 (Do Not
// Disturb) and AT-13 (ringer on vibrate/silent with the setting on and off) exactly, and
// checks that blocked notifications silence the adhan (FR-ADH-16).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.PlaybackMode
import com.aimers.waqt.core.domain.model.RingerMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class AudioPolicyTest {
    @ParameterizedTest(name = "{0}: sound={1} ringer={2} dnd={3} onSilent={4} duringDnd={5} → {6}")
    @CsvSource(
        // case,                         sound,        ringer,  dnd,   onSilent, duringDnd, expected
        "normal phone plays,             MAKKAH,       NORMAL,  false, true,     false,     AUDIO",
        "AT-13 vibrate + setting on,     MAKKAH,       VIBRATE, false, true,     false,     AUDIO",
        "AT-13 vibrate + setting off,    MAKKAH,       VIBRATE, false, false,    false,     VIBRATE",
        "silent ringer + setting on,     MAKKAH,       SILENT,  false, true,     false,     AUDIO",
        "silent ringer + setting off,    MAKKAH,       SILENT,  false, false,    false,     SILENT",
        "AT-09 DND and play-during off,  MAKKAH,       NORMAL,  true,  true,     false,     SILENT",
        "AT-09 DND beats silent setting, MAKKAH,       VIBRATE, true,  true,     false,     SILENT",
        "DND with play-during-DND on,    MAKKAH,       NORMAL,  true,  true,     true,      AUDIO",
        "DND on + vibrate + setting off, MAKKAH,       VIBRATE, true,  false,    true,      VIBRATE",
        "vibrate-only sound,             VIBRATE_ONLY, NORMAL,  false, true,     false,     VIBRATE",
        "vibrate-only on silent ringer,  VIBRATE_ONLY, SILENT,  false, false,    false,     SILENT",
        "silent sound never sounds,      SILENT,       NORMAL,  false, true,     true,      SILENT",
        "chime follows the same rules,   SOFT_CHIME,   VIBRATE, false, false,    false,     VIBRATE",
    )
    fun decides(
        case: String,
        sound: AdhanSound,
        ringer: RingerMode,
        dnd: Boolean,
        onSilent: Boolean,
        duringDnd: Boolean,
        expected: PlaybackMode,
    ) {
        assertEquals(expected, AudioPolicy.decide(sound, ringer, dnd, onSilent, duringDnd), case)
    }

    @Test
    fun `FR-ADH-16 blocked notifications mean no sound at all, whatever else is set`() {
        RingerMode.entries.forEach { ringer ->
            assertEquals(
                PlaybackMode.SILENT,
                AudioPolicy.decide(
                    AdhanSound.MAKKAH,
                    ringer,
                    dndActive = false,
                    playOnSilent = true,
                    playDuringDnd = true,
                    notificationsAllowed = false,
                ),
            )
        }
    }
}
