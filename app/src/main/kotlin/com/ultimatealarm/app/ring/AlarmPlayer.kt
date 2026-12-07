package com.ultimatealarm.app.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.domain.audio.AlarmOutputChain
import com.ultimatealarm.domain.model.VibrationPattern

/**
 * Plays the alarm on the alarm stream (USAGE_ALARM, so it plays through DND and silent mode, R-141).
 * Fallback chain (R-143): chosen sound → system default alarm → bundled raw sound → ToneGenerator.
 * Vibration runs independently so even a total audio failure is not silent.
 */
class AlarmPlayer(
    private val context: Context,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var tone: ToneGenerator? = null
    private var volume = 1f
    private var stopped = false
    private var chain: AlarmOutputChain? = null

    /** Which source is currently playing, for logs and tests. */
    var activeSource: String = "none"
        private set

    private sealed interface Source {
        data class UriSource(
            val uri: Uri,
            val name: String,
        ) : Source

        data object Raw : Source

        data object Tone : Source
    }

    private val attributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    fun start(
        soundUri: String?,
        vibration: VibrationPattern,
        gentle: Boolean = false,
    ) {
        stopped = false
        val list = mutableListOf<Source>()
        soundUri?.let { runCatching { Uri.parse(it) }.getOrNull() }?.let { list += Source.UriSource(it, "custom") }
        if (!gentle) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { list += Source.UriSource(it, "system") }
        list += Source.Raw
        list += Source.Tone
        chain =
            AlarmOutputChain(
                list.size,
                object : AlarmOutputChain.Output {
                    override fun vibrate() = vibrate(vibration, gentle)

                    override fun play(stage: Int) = playStage(list[stage])

                    override fun retryLater(action: () -> Unit) {
                        handler.postDelayed({ if (!stopped) action() }, RETRY_MS)
                    }

                    override fun failed(
                        stage: Int,
                        error: Exception,
                    ) = LocalLog.w("PLAYER_SOURCE_FAIL", "source=${list.getOrNull(stage) ?: "vibration"}", error)
                },
            ).also { it.start() }
    }

    /** Starts [source]; throws if it cannot start, so the chain moves on. */
    private fun playStage(source: Source) {
        if (stopped) return
        releasePlayer()
        when (source) {
            is Source.UriSource -> startPlayer(source.name) { it.setDataSource(context, source.uri) }
            Source.Raw ->
                startPlayer("bundled") { mp ->
                    context.resources.openRawResourceFd(R.raw.fallback_alarm).use { fd ->
                        mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    }
                }
            Source.Tone -> if (tone == null) startTone()
        }
    }

    private fun startPlayer(
        name: String,
        configure: (MediaPlayer) -> Unit,
    ) {
        val mp = MediaPlayer()
        player = mp
        mp.setAudioAttributes(attributes)
        configure(mp)
        mp.isLooping = true
        mp.setOnErrorListener { _, what, extra ->
            LocalLog.w("PLAYER_ERROR", "source=$name what=$what extra=$extra")
            handler.post { if (player === mp) nextStage() }
            true
        }
        mp.prepare()
        mp.setVolume(volume, volume)
        mp.start()
        activeSource = name
        LocalLog.i("PLAYER_START", "source=$name")
        // Watchdog: if playback is not actually running shortly after, fall back.
        handler.postDelayed({ if (!stopped && player === mp && !safeIsPlaying(mp)) nextStage() }, WATCHDOG_MS)
    }

    private fun safeIsPlaying(mp: MediaPlayer): Boolean = runCatching { mp.isPlaying }.getOrDefault(false)

    private fun startTone() {
        tone = ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME)
        activeSource = "tone"
        LocalLog.w("PLAYER_TONE_FALLBACK")
        loopTone()
    }

    private fun loopTone() {
        if (stopped) return
        tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, TONE_MS)
        handler.postDelayed({ loopTone() }, TONE_MS + 300L)
    }

    private fun nextStage() {
        if (!stopped) chain?.onStageFailed()
    }

    /** Sets the volume as a fraction (0..1) of the alarm stream volume. */
    fun setVolume(fraction: Float) {
        volume = fraction.coerceIn(0.05f, 1f)
        runCatching { player?.setVolume(volume, volume) }
    }

    private fun vibrate(
        pattern: VibrationPattern,
        gentle: Boolean,
    ) {
        if (pattern == VibrationPattern.NONE) return
        try {
            val vibrator =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java).defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Vibrator::class.java)
                }
            val timings = if (gentle) VibrationPattern.GENTLE.timings else pattern.timings
            val effect = VibrationEffect.createWaveform(timings, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, attributes)
            }
        } catch (e: Exception) {
            LocalLog.w("VIBRATE_FAIL", t = e)
        }
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    /**
     * Stops sound and, unless [cancelVibration] is false, the app's vibration. Pass false when another ring may
     * own the vibrator now: a cancel can end that ring's vibration too.
     */
    fun stop(cancelVibration: Boolean = true) {
        stopped = true
        chain?.stop()
        handler.removeCallbacksAndMessages(null)
        releasePlayer()
        runCatching { tone?.stopTone() }
        runCatching { tone?.release() }
        tone = null
        if (cancelVibration) cancelVibration()
        activeSource = "none"
    }

    private fun cancelVibration() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java).cancel()
            }
        }
    }

    private companion object {
        const val WATCHDOG_MS = 2500L
        const val TONE_MS = 1000
        const val RETRY_MS = 5_000L
    }
}
