package com.example.game.manager

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.model.GameSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * AudioManager: Zero-bloat procedural PCM cartoon sound synthesizer + relaxing lo-fi marimba BGM.
 * Supports independent music & SFX volumes, clean lifecycle pause/resume, and tactile haptics.
 */
class AudioManager(private val context: Context) {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var settings = GameSettings()

    @Volatile
    private var isAppForeground = true

    private var bgmJob: Job? = null
    private var lastBounceTimeMs = 0L

    private val pentatonicScale = floatArrayOf(
        523.25f, // C5
        587.33f, // D5
        659.25f, // E5
        783.99f, // G5
        880.00f, // A5
        1046.50f, // C6
        1174.66f, // D6
        1318.51f // E6
    )

    fun applySettings(newSettings: GameSettings) {
        val wasMusicPlaying = settings.musicEnabled && settings.musicVolume > 0.01f
        settings = newSettings
        val shouldPlayMusic = newSettings.musicEnabled && newSettings.musicVolume > 0.01f && isAppForeground
        if (shouldPlayMusic && !wasMusicPlaying) {
            startBgm()
        } else if (!shouldPlayMusic) {
            stopBgm()
        }
    }

    fun onResume() {
        isAppForeground = true
        if (settings.musicEnabled && settings.musicVolume > 0.01f) {
            startBgm()
        }
    }

    fun onPause() {
        isAppForeground = false
        stopBgm()
    }

    fun release() {
        stopBgm()
    }

    fun playButtonClick() {
        if (!canPlaySfx()) return
        playToneAsync(
            durationMs = 55,
            startFreq = 680f,
            endFreq = 920f,
            volumeScale = 0.45f,
            harmonic = 0.25f
        )
    }

    fun playDrop() {
        if (!canPlaySfx()) return
        playToneAsync(
            durationMs = 110,
            startFreq = 520f,
            endFreq = 260f,
            volumeScale = 0.5f,
            harmonic = 0.15f
        )
    }

    fun playBounce(intensity: Float, stage: Int) {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastBounceTimeMs < 75L) return
        lastBounceTimeMs = now

        val basePitch = (290f - stage * 16f).coerceAtLeast(110f)
        playToneAsync(
            durationMs = 70,
            startFreq = basePitch * 1.15f,
            endFreq = basePitch * 0.72f,
            volumeScale = (intensity * 0.42f).coerceIn(0.08f, 0.42f),
            harmonic = 0.1f
        )
    }

    fun playMerge(stage: Int, comboCount: Int, isSupernova: Boolean) {
        if (settings.hapticsEnabled) {
            vibrate(if (isSupernova || stage >= 7) 45L else if (stage >= 4) 24L else 12L)
        }
        if (!canPlaySfx()) return

        when {
            isSupernova -> playMegaFusionFanfare()
            stage >= 7 -> playBigMergeChord(stage, comboCount)
            else -> playSmallMergeChime(stage, comboCount)
        }
    }

    fun playNewEvolution() {
        if (!canPlaySfx()) return
        scope.launch {
            val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f)
            for (note in notes) {
                playPcm(synthesizePluck(note, note * 1.02f, 130, 0.55f, 0.35f))
                delay(70)
            }
        }
    }

    fun playPowerUp() {
        if (settings.hapticsEnabled) vibrate(20L)
        if (!canPlaySfx()) return
        scope.launch {
            playPcm(synthesizePluck(440f, 880f, 160, 0.55f, 0.3f))
            delay(65)
            playPcm(synthesizePluck(660f, 1320f, 180, 0.5f, 0.3f))
        }
    }

    fun playHammerSmash() {
        if (settings.hapticsEnabled) vibrate(38L)
        if (!canPlaySfx()) return
        playToneAsync(
            durationMs = 150,
            startFreq = 260f,
            endFreq = 65f,
            volumeScale = 0.75f,
            harmonic = 0.45f
        )
    }

    fun playGameOver(isVictory: Boolean) {
        if (settings.hapticsEnabled) vibrate(55L)
        if (!canPlaySfx()) return
        scope.launch {
            val notes = if (isVictory) {
                floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.51f)
            } else {
                floatArrayOf(440f, 392f, 349.23f, 293.66f)
            }
            for (note in notes) {
                playPcm(synthesizePluck(note, note * 0.96f, 190, 0.5f, 0.25f))
                delay(125)
            }
        }
    }

    private fun playSmallMergeChime(stage: Int, comboCount: Int) {
        val idx = (stage + (comboCount - 1).coerceAtLeast(0)).coerceIn(0, pentatonicScale.lastIndex)
        val freq = pentatonicScale[idx]
        playToneAsync(
            durationMs = 175,
            startFreq = freq * 0.92f,
            endFreq = freq * 1.06f,
            volumeScale = 0.62f,
            harmonic = 0.32f
        )
    }

    private fun playBigMergeChord(stage: Int, comboCount: Int) {
        val root = pentatonicScale[(stage % pentatonicScale.size)]
        scope.launch {
            playPcm(synthesizeChord(floatArrayOf(root * 0.5f, root, root * 1.25f, root * 1.5f), 280, 0.65f))
            if (comboCount >= 2) {
                delay(80)
                val high = pentatonicScale[(comboCount + 2).coerceIn(0, pentatonicScale.lastIndex)]
                playPcm(synthesizePluck(high, high * 1.04f, 180, 0.52f, 0.25f))
            }
        }
    }

    private fun playMegaFusionFanfare() {
        scope.launch {
            playPcm(synthesizeChord(floatArrayOf(261.63f, 329.63f, 392.00f, 523.25f), 320, 0.72f))
            delay(150)
            playPcm(synthesizeChord(floatArrayOf(392.00f, 493.88f, 587.33f, 783.99f, 1046.50f), 420, 0.78f))
        }
    }

    private fun startBgm() {
        if (bgmJob?.isActive == true) return
        bgmJob = scope.launch {
            // Cozy relaxing lo-fi marimba arpeggio progression (C major7 -> Am7 -> Fmaj7 -> G6)
            val progression = arrayOf(
                floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f),
                floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f),
                floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f),
                floatArrayOf(196.00f, 246.94f, 293.66f, 392.00f)
            )
            var chordIndex = 0
            var stepIndex = 0
            while (isActive && isAppForeground && settings.musicEnabled && settings.musicVolume > 0.01f) {
                val chord = progression[chordIndex % progression.size]
                val freq = chord[stepIndex % chord.size]
                val vol = settings.musicVolume * 0.16f
                val pcm = synthesizeSoftMarimba(freq, 360, vol)
                playPcm(pcm)
                stepIndex++
                if (stepIndex % 4 == 0) chordIndex++
                delay(420)
            }
        }
    }

    private fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
    }

    private fun canPlaySfx(): Boolean =
        isAppForeground && settings.sfxEnabled && settings.sfxVolume > 0.01f

    private fun playToneAsync(
        durationMs: Int,
        startFreq: Float,
        endFreq: Float,
        volumeScale: Float,
        harmonic: Float
    ) {
        scope.launch {
            val vol = (settings.sfxVolume * volumeScale).coerceIn(0f, 0.9f)
            val pcm = synthesizePluck(startFreq, endFreq, durationMs, vol, harmonic)
            playPcm(pcm)
        }
    }

    private fun synthesizePluck(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        harmonic: Float
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val freq = startFreq + (endFreq - startFreq) * t
            val attack = (i / 140f).coerceAtMost(1f)
            val decay = exp(-t * 5.2)
            val env = attack * decay * volume
            phase += 2.0 * PI * freq / sampleRate
            val wave = sin(phase) + harmonic * sin(phase * 2.0)
            samples[i] = (wave * env * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun synthesizeSoftMarimba(freq: Float, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val attack = (i / 280f).coerceAtMost(1f)
            val decay = exp(-t * 4.5)
            val env = attack * decay * volume
            phase += 2.0 * PI * freq / sampleRate
            val wave = sin(phase) + 0.15 * sin(phase * 3.0)
            samples[i] = (wave * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun synthesizeChord(freqs: FloatArray, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        val phases = DoubleArray(freqs.size)
        val norm = 1.0 / freqs.size
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val attack = (i / 180f).coerceAtMost(1f)
            val decay = exp(-t * 4.0)
            val env = attack * decay * volume * settings.sfxVolume
            var sum = 0.0
            for (k in freqs.indices) {
                phases[k] += 2.0 * PI * freqs[k] / sampleRate
                sum += sin(phases[k]) * norm
            }
            samples[i] = (sum * env * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val playDurationMs = ((samples.size * 1000L) / sampleRate) + 45L
            scope.launch {
                delay(playDurationMs)
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
            // Safe no-op in headless/JVM test environments
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
