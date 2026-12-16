// SoundPickerViewModel with a fake preview player: previews play the Fajr version only for Fajr
// (FR-ADH-07, FR-ADH-08), tapping the playing sound stops it, and leaving the picker stops
// the preview.

package com.aimers.waqt.feature.reminder.sound

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.repository.SoundPreviewPlayer
import com.aimers.waqt.core.domain.usecase.PreviewSoundUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SoundPickerViewModelTest {
    private class FakePlayer : SoundPreviewPlayer {
        override val playing: StateFlow<AdhanSound?> get() = state
        override val canVibrate: Boolean = true
        private val state = MutableStateFlow<AdhanSound?>(null)
        val plays = mutableListOf<Pair<AdhanSound, Boolean>>()
        var stops = 0

        override fun play(
            sound: AdhanSound,
            fajrVersion: Boolean,
        ) {
            plays += sound to fajrVersion
            state.value = sound
        }

        override fun stop() {
            stops++
            state.value = null
        }
    }

    private val player = FakePlayer()

    private fun viewModel() = SoundPickerViewModel(PreviewSoundUseCase(player))

    @Test
    fun `nothing plays until a preview is tapped`() {
        assertNull(viewModel().previewing.value)
    }

    @Test
    fun `FR-ADH-08 tapping a sound previews it`() {
        val viewModel = viewModel()
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.DHUHR)
        assertEquals(listOf(AdhanSound.MAKKAH to false), player.plays)
        assertEquals(AdhanSound.MAKKAH, viewModel.previewing.value)
    }

    @Test
    fun `FR-ADH-07 Fajr previews the Fajr version, other prayers do not`() {
        val viewModel = viewModel()
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.FAJR)
        viewModel.stopPreview()
        Prayer.entries.filter { it != Prayer.FAJR }.forEach {
            viewModel.togglePreview(AdhanSound.MAKKAH, it)
            viewModel.stopPreview()
        }
        assertEquals(true, player.plays.first().second)
        assertEquals(List(Prayer.entries.size - 1) { false }, player.plays.drop(1).map { it.second })
    }

    @Test
    fun `tapping the sound that is playing stops it`() {
        val viewModel = viewModel()
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.ASR)
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.ASR)
        assertEquals(1, player.plays.size)
        assertEquals(1, player.stops)
        assertNull(viewModel.previewing.value)
    }

    @Test
    fun `tapping a different sound switches the preview`() {
        val viewModel = viewModel()
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.ASR)
        viewModel.togglePreview(AdhanSound.SOFT_CHIME, Prayer.ASR)
        assertEquals(listOf(AdhanSound.MAKKAH, AdhanSound.SOFT_CHIME), player.plays.map { it.first })
        assertEquals(0, player.stops)
        assertEquals(AdhanSound.SOFT_CHIME, viewModel.previewing.value)
    }

    @Test
    fun `leaving the picker stops the preview`() {
        val viewModel = viewModel()
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.ASR)
        viewModel.stopPreview()
        assertNull(viewModel.previewing.value)
        assertEquals(1, player.stops)
    }

    @Test
    fun `clearing the ViewModel stops the preview`() {
        val store = ViewModelStore()
        val viewModel =
            ViewModelProvider(
                store,
                object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel() as T
                },
            )[SoundPickerViewModel::class.java]
        viewModel.togglePreview(AdhanSound.MAKKAH, Prayer.ASR)
        store.clear()
        assertNull(viewModel.previewing.value)
        assertEquals(1, player.stops)
    }

    @Test
    fun `FR-ADH-08 D10 vibrate only previews by vibrating, and a second tap stops it`() {
        val viewModel = viewModel()
        assertEquals(true, viewModel.canVibrate)
        viewModel.togglePreview(AdhanSound.VIBRATE_ONLY, Prayer.ASR)
        assertEquals(AdhanSound.VIBRATE_ONLY, viewModel.previewing.value)
        viewModel.togglePreview(AdhanSound.VIBRATE_ONLY, Prayer.ASR)
        assertNull(viewModel.previewing.value)
    }
}
