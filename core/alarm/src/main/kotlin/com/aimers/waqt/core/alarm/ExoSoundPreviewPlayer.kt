// Plays a short preview in the sound picker (FR-ADH-08) on the media stream, so it follows the
// media volume like any preview. Only one plays at a time, in full, until it ends or is stopped.

package com.aimers.waqt.core.alarm

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.repository.SoundPreviewPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExoSoundPreviewPlayer
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : SoundPreviewPlayer {
        private val main = Handler(Looper.getMainLooper())
        private val state = MutableStateFlow<AdhanSound?>(null)
        private var player: ExoPlayer? = null

        override val playing: StateFlow<AdhanSound?> = state.asStateFlow()

        override fun play(
            sound: AdhanSound,
            fajrVersion: Boolean,
        ) = main
            .post {
                stopNow()
                val resource = SoundRegistry.resourceFor(sound, fajrVersion) ?: return@post
                player =
                    ExoPlayer.Builder(context).build().apply {
                        setAudioAttributes(
                            AudioAttributes
                                .Builder()
                                .setUsage(C.USAGE_MEDIA)
                                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                                .build(),
                            true,
                        )
                        setMediaItem(MediaItem.fromUri("android.resource://${context.packageName}/$resource"))
                        addListener(
                            object : Player.Listener {
                                override fun onPlaybackStateChanged(playbackState: Int) {
                                    if (playbackState == Player.STATE_ENDED) stop()
                                }
                            },
                        )
                        prepare()
                        play()
                    }
                state.value = sound
            }.let { }

        override fun stop() = main.post { stopNow() }.let { }

        private fun stopNow() {
            player?.release()
            player = null
            state.value = null
        }
    }
