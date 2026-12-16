// Foreground service (type mediaPlayback) that delivers one adhan: posts the full-screen
// notification at once, applies the silent/DND policy (FR-ADH-11/17), plays the sound on the
// alarm stream with Media3 (works with media volume at 0), handles Stop / Snooze / volume-key
// stop, and records the outcome (FR-REL-05). If Android 17 audio hardening refuses audio focus it
// vibrates too, so the adhan is never silent (FR-ADH-12).

package com.aimers.waqt.core.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.aimers.waqt.core.alarm.AlarmIntents.alarmOrNull
import com.aimers.waqt.core.alarm.AlarmIntents.putAlarm
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.PlaybackMode
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.usecase.AudioPolicy
import com.aimers.waqt.core.domain.usecase.DecidePlaybackUseCase
import com.aimers.waqt.core.domain.usecase.RecordAdhanOutcomeUseCase
import com.aimers.waqt.core.domain.usecase.SnoozeAdhanUseCase
import com.aimers.waqt.core.ui.DayPartSource
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject
import android.media.AudioAttributes as PlatformAudioAttributes

@AndroidEntryPoint
class AdhanPlaybackService : LifecycleService() {
    @Inject lateinit var decidePlayback: DecidePlaybackUseCase

    @Inject lateinit var recordOutcome: RecordAdhanOutcomeUseCase

    @Inject lateinit var snoozeAdhan: SnoozeAdhanUseCase

    @Inject lateinit var playbackState: AdhanPlaybackState

    @Inject lateinit var deviceStatus: AndroidDeviceStatusProvider

    @Inject lateinit var scheduler: AndroidAlarmScheduler

    @Inject lateinit var clock: Clock

    @Inject lateinit var notificationDayParts: NotificationDayParts

    /** Prayer-based day words for notification text, once loaded (FR-LANG-03). */
    private var dayParts: DayPartSource? = null

    private var player: ExoPlayer? = null
    private var current: ScheduledAlarm? = null
    private var progressJob: Job? = null
    private var timeoutJob: Job? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_PLAY -> intent.alarmOrNull()?.let(::deliver) ?: stopSelf()
            ACTION_STOP -> finish(AdhanOutcome.STOPPED)
            ACTION_SNOOZE -> snooze()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun deliver(alarm: ScheduledAlarm) {
        // A new alarm replaces one still playing; the old one counts as played.
        current?.let { previous ->
            release()
            record(previous, AdhanOutcome.PLAYED_FULLY)
        }
        current = alarm
        // Must reach startForeground within seconds of the start request.
        ServiceCompat.startForeground(
            this,
            AdhanNotifications.ADHAN_NOTIFICATION_ID,
            AdhanNotifications.adhan(this, alarm, playing = true),
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q
            ) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            },
        )
        // In parallel with playback, never before it: swap the clock-hour day word in the title
        // for the prayer-based one, silently (ticket 17).
        lifecycleScope.launch {
            val parts = notificationDayParts.load() ?: return@launch
            dayParts = parts
            if (current == alarm) AdhanNotifications.updatePlaying(this@AdhanPlaybackService, alarm, parts)
        }
        lifecycleScope.launch {
            when (decide(alarm)) {
                PlaybackMode.AUDIO -> play(alarm)
                PlaybackMode.VIBRATE -> {
                    vibrate()
                    notifyOnly(alarm)
                }
                PlaybackMode.SILENT -> notifyOnly(alarm)
            }
        }
    }

    /** Before the first unlock settings are unreadable: apply the defaults (play on silent, not in DND). */
    private suspend fun decide(alarm: ScheduledAlarm): PlaybackMode =
        if (DirectBootStore.isUserUnlocked(this)) {
            decidePlayback(alarm)
        } else {
            val status = deviceStatus.current()
            AudioPolicy.decide(
                alarm.sound,
                status.ringerMode,
                status.dndActive,
                playOnSilent = alarm.playOnSilent ?: true,
                playDuringDnd = false,
                notificationsAllowed = status.notificationsAllowed,
            )
        }

    private fun play(alarm: ScheduledAlarm) {
        val resource = SoundRegistry.resourceFor(alarm.sound, alarm.fajrVersion) ?: return notifyOnly(alarm)
        if (!requestAudioFocus()) {
            // Android 17 background audio hardening answers AUDIOFOCUS_REQUEST_FAILED (and then silences
            // playback) when the app lacks the exact-alarm exemption or a visible/while-in-use context.
            // Still try to play, but never leave the user with silence: vibrate as well (FR-ADH-12).
            Log.w(TAG, "Audio focus refused; adhan may be silenced by the system, vibrating as a fallback")
            vibrate()
        }
        val exo =
            ExoPlayer.Builder(this).build().apply {
                // Media3 only manages focus for media/game usage; for the alarm stream focus is
                // requested by hand (requestAudioFocus), so other audio ducks while the adhan plays.
                setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(
                            C.USAGE_ALARM,
                        ).setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                        .build(),
                    // handleAudioFocus =
                    false,
                )
                setWakeMode(C.WAKE_MODE_LOCAL)
                setMediaItem(MediaItem.fromUri("android.resource://$packageName/$resource"))
                addListener(
                    object : Player.Listener {
                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_ENDED) finish(AdhanOutcome.PLAYED_FULLY)
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            // Never fail silently: vibrate and leave the notification (FR-ADH-12).
                            Log.e(TAG, "Adhan playback failed", error)
                            release()
                            vibrate()
                            notifyOnly(alarm)
                        }
                    },
                )
                prepare()
                play()
            }
        player = exo
        playbackState.set(AdhanPlayback(alarm))
        progressJob =
            lifecycleScope.launch {
                while (isActive) {
                    playbackState.set(AdhanPlayback(alarm, exo.currentPosition, exo.duration.coerceAtLeast(0)))
                    delay(PROGRESS_INTERVAL_MS)
                }
            }
        timeoutJob =
            lifecycleScope.launch {
                delay(MAX_PLAY_MS)
                finish(AdhanOutcome.PLAYED_FULLY)
            }
    }

    /** No audio: keep the notification (no longer ongoing) and end the service. */
    private fun notifyOnly(alarm: ScheduledAlarm) {
        record(alarm, AdhanOutcome.NOTIFIED_ONLY)
        current = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        AdhanNotifications.postAdhan(this, alarm, dayParts)
        stopSelf()
    }

    private fun snooze() {
        val alarm = current ?: return stopSelf()
        lifecycleScope.launch {
            if (DirectBootStore.isUserUnlocked(this@AdhanPlaybackService)) {
                withContext(NonCancellable) { snoozeAdhan(alarm) }
            } else {
                // Before the first unlock the database is encrypted: book the snooze directly.
                val at = clock.instant().plus(SnoozeAdhanUseCase.SNOOZE)
                scheduler.scheduleOneOff(
                    alarm.copy(
                        id = ScheduledAlarm.idFor(AlarmKind.SNOOZE, alarm.prayer, at),
                        kind = AlarmKind.SNOOZE,
                        triggerAt = at,
                    ),
                )
            }
            finish(AdhanOutcome.SNOOZED)
        }
    }

    private fun finish(outcome: AdhanOutcome) {
        val alarm = current
        current = null
        release()
        if (alarm != null) record(alarm, outcome)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun release() {
        progressJob?.cancel()
        timeoutJob?.cancel()
        player?.release()
        player = null
        abandonAudioFocus()
        playbackState.set(null)
    }

    private var focusRequest: AudioFocusRequest? = null

    /** @return `true` when focus was granted; `false` if the system refused it. */
    private fun requestAudioFocus(): Boolean {
        val request =
            AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    PlatformAudioAttributes
                        .Builder()
                        .setUsage(PlatformAudioAttributes.USAGE_ALARM)
                        .setContentType(PlatformAudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                ).build()
        val result = getSystemService(AudioManager::class.java).requestAudioFocus(request)
        focusRequest = request
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun record(
        alarm: ScheduledAlarm,
        outcome: AdhanOutcome,
    ) {
        if (!DirectBootStore.isUserUnlocked(this)) {
            // The log is encrypted until the first unlock: keep the outcome where it can be read
            // now, and it moves into the log at unlock (so Diagnostics doesn't call it missed).
            DirectBootStore(this).savePendingOutcome(alarm, outcome, clock.instant())
            return
        }
        lifecycleScope.launch { withContext(NonCancellable) { recordOutcome(alarm, outcome) } }
    }

    private fun vibrate() {
        val vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            }
        val effect = VibrationEffect.createWaveform(AlarmVibration.PATTERN, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            vibrator.vibrate(effect)
        }
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.aimers.waqt.action.ADHAN_PLAY"
        const val ACTION_STOP = "com.aimers.waqt.action.ADHAN_STOP"
        const val ACTION_SNOOZE = "com.aimers.waqt.action.ADHAN_SNOOZE"

        private const val TAG = "AdhanPlaybackService"
        private const val PROGRESS_INTERVAL_MS = 500L

        /** Safety stop if the player never reports the end. */
        private const val MAX_PLAY_MS = 6 * 60_000L

        fun playIntent(
            context: Context,
            alarm: ScheduledAlarm,
        ): Intent = Intent(context, AdhanPlaybackService::class.java).setAction(ACTION_PLAY).putAlarm(alarm)

        fun actionIntent(
            context: Context,
            action: String,
        ): PendingIntent =
            PendingIntent.getService(
                context,
                action.hashCode(),
                Intent(context, AdhanPlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        /** Stop from the adhan screen (button or volume key, FR-ADH-10). */
        fun stop(context: Context) {
            context.startService(Intent(context, AdhanPlaybackService::class.java).setAction(ACTION_STOP))
        }

        fun snooze(context: Context) {
            context.startService(Intent(context, AdhanPlaybackService::class.java).setAction(ACTION_SNOOZE))
        }
    }
}
