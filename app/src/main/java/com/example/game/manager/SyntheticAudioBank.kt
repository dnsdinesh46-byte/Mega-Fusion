package com.example.game.manager

import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Identifiers for all pre-synthesized SoundPool effects.
 */
enum class SoundEffect(val fileName: String) {
    UI_CLICK("sfx_ui_click.wav"),
    DROP("sfx_drop.wav"),
    BOUNCE("sfx_bounce.wav"),
    MERGE_SMALL("sfx_merge_small.wav"),
    MERGE_BIG("sfx_merge_big.wav"),
    SUPERNOVA("sfx_supernova.wav"),
    NEW_EVOLUTION("sfx_new_evolution.wav"),
    POWERUP_GENERIC("sfx_powerup_generic.wav"),
    POWERUP_HAMMER_ARM("sfx_powerup_hammer_arm.wav"),
    POWERUP_SWAP("sfx_powerup_swap.wav"),
    POWERUP_SHUFFLE("sfx_powerup_shuffle.wav"),
    POWERUP_SLOW_MO("sfx_powerup_slowmo.wav"),
    POWERUP_MEGA_MERGE("sfx_powerup_megamerge.wav"),
    HAMMER_SMASH("sfx_hammer_smash.wav"),
    VICTORY("sfx_victory.wav"),
    GAME_OVER("sfx_gameover.wav")
}

data class SynthAudioFiles(
    val sfxFiles: Map<SoundEffect, File>,
    val bgmFile: File
)

/**
 * Pure-Kotlin procedural PCM WAV synthesizer.
 * Generates crisp, zero-bloat cartoon SFX and a seamless looping lo-fi marimba BGM track
 * into an app cache folder ready for SoundPool and MediaPlayer.
 */
object SyntheticAudioBank {

    const val SAMPLE_RATE = 22050
    private const val CACHE_DIR_NAME = "synth_audio_v2"
    const val BGM_FILE_NAME = "bgm_mega_fusion_loop.wav"

    fun ensureAudioFiles(cacheRoot: File): SynthAudioFiles {
        val dir = File(cacheRoot, CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }

        val sfxMap = LinkedHashMap<SoundEffect, File>(SoundEffect.entries.size)
        for (effect in SoundEffect.entries) {
            val file = File(dir, effect.fileName)
            if (!file.exists() || file.length() <= 44L) {
                val samples = synthesizeSfx(effect)
                writeWavAtomic(file, encodeWav(samples, SAMPLE_RATE))
            }
            sfxMap[effect] = file
        }

        val bgmFile = File(dir, BGM_FILE_NAME)
        if (!bgmFile.exists() || bgmFile.length() <= 44L) {
            val bgmSamples = synthesizeLoopingBgm()
            writeWavAtomic(bgmFile, encodeWav(bgmSamples, SAMPLE_RATE))
        }

        return SynthAudioFiles(sfxFiles = sfxMap, bgmFile = bgmFile)
    }

    fun synthesizeSfx(effect: SoundEffect): ShortArray = when (effect) {
        SoundEffect.UI_CLICK -> synthesizePluck(
            startFreq = 690f,
            endFreq = 960f,
            durationMs = 60,
            harmonic = 0.25f,
            decayRate = 7.0f
        )

        SoundEffect.DROP -> synthesizeDropBloop()

        SoundEffect.BOUNCE -> synthesizePluck(
            startFreq = 290f,
            endFreq = 135f,
            durationMs = 85,
            harmonic = 0.14f,
            decayRate = 6.2f
        )

        SoundEffect.MERGE_SMALL -> synthesizeMergeChime()

        SoundEffect.MERGE_BIG -> synthesizeChord(
            freqs = floatArrayOf(261.63f, 392.00f, 523.25f, 659.25f, 783.99f),
            durationMs = 340,
            decayRate = 4.2f,
            shimmer = true
        )

        SoundEffect.SUPERNOVA -> synthesizeSequence(
            steps = listOf(
                ChordStep(floatArrayOf(261.63f, 329.63f, 392.00f, 523.25f), startMs = 0, durationMs = 280),
                ChordStep(floatArrayOf(392.00f, 493.88f, 587.33f, 783.99f, 1046.50f), startMs = 150, durationMs = 520)
            ),
            totalMs = 690
        )

        SoundEffect.NEW_EVOLUTION -> synthesizeArpeggio(
            freqs = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f),
            stepMs = 75,
            noteMs = 210,
            harmonic = 0.34f
        )

        SoundEffect.POWERUP_GENERIC -> synthesizeArpeggio(
            freqs = floatArrayOf(523.25f, 783.99f, 1046.50f),
            stepMs = 65,
            noteMs = 175,
            harmonic = 0.30f
        )

        SoundEffect.POWERUP_HAMMER_ARM -> synthesizePluck(
            startFreq = 587.33f,
            endFreq = 880.00f,
            durationMs = 115,
            harmonic = 0.35f,
            decayRate = 5.5f
        )

        SoundEffect.POWERUP_SWAP -> synthesizeSequence(
            steps = listOf(
                ChordStep(floatArrayOf(466.16f, 698.46f), startMs = 0, durationMs = 95),
                ChordStep(floatArrayOf(698.46f, 1046.50f), startMs = 70, durationMs = 140)
            ),
            totalMs = 220
        )

        SoundEffect.POWERUP_SHUFFLE -> synthesizeArpeggio(
            freqs = floatArrayOf(392.00f, 523.25f, 659.25f, 783.99f, 1046.50f),
            stepMs = 52,
            noteMs = 145,
            harmonic = 0.28f
        )

        SoundEffect.POWERUP_SLOW_MO -> synthesizeSlowMoWarp()

        SoundEffect.POWERUP_MEGA_MERGE -> synthesizeMegaCharge()

        SoundEffect.HAMMER_SMASH -> synthesizeHammerImpact()

        SoundEffect.VICTORY -> synthesizeArpeggio(
            freqs = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.51f),
            stepMs = 110,
            noteMs = 260,
            harmonic = 0.32f
        )

        SoundEffect.GAME_OVER -> synthesizeArpeggio(
            freqs = floatArrayOf(440.00f, 392.00f, 349.23f, 293.66f),
            stepMs = 130,
            noteMs = 240,
            harmonic = 0.22f
        )
    }

    /**
     * Synthesizes a seamless 12.8-second looping lo-fi marimba & warm pad soundtrack
     * (4 bars of 8 eighth-notes each: Cmaj9 -> Am9 -> Fmaj9 -> G6).
     * Tail energy wraps smoothly around the buffer boundary for click-free MediaPlayer looping.
     */
    fun synthesizeLoopingBgm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 12.8).toInt() // 282,240 samples exact
        val mix = DoubleArray(totalSamples)

        val bars = listOf(
            // Cmaj9
            BgmBar(
                bassFreq = 130.81f,
                padFreqs = floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f),
                arpFreqs = floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f, 1174.66f, 987.77f, 783.99f, 659.25f)
            ),
            // Am9
            BgmBar(
                bassFreq = 110.00f,
                padFreqs = floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f),
                arpFreqs = floatArrayOf(440.00f, 523.25f, 659.25f, 783.99f, 987.77f, 783.99f, 659.25f, 523.25f)
            ),
            // Fmaj9
            BgmBar(
                bassFreq = 87.31f,
                padFreqs = floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f),
                arpFreqs = floatArrayOf(349.23f, 440.00f, 523.25f, 659.25f, 783.99f, 659.25f, 523.25f, 440.00f)
            ),
            // G6
            BgmBar(
                bassFreq = 98.00f,
                padFreqs = floatArrayOf(196.00f, 246.94f, 293.66f, 392.00f),
                arpFreqs = floatArrayOf(392.00f, 493.88f, 587.33f, 659.25f, 783.99f, 659.25f, 587.33f, 493.88f)
            )
        )

        val barSamples = totalSamples / bars.size
        val stepSamples = barSamples / 8

        bars.forEachIndexed { barIdx, bar ->
            val barStart = barIdx * barSamples

            // Warm soft sub-bass pulse on beat 1 & beat 3 of each bar
            addWrappedNote(
                target = mix,
                startSample = barStart,
                durationSamples = (SAMPLE_RATE * 1.45).toInt(),
                freq = bar.bassFreq,
                amp = 0.24,
                harmonic3 = 0.06,
                decayRate = 2.6
            )
            addWrappedNote(
                target = mix,
                startSample = barStart + barSamples / 2,
                durationSamples = (SAMPLE_RATE * 1.35).toInt(),
                freq = bar.bassFreq,
                amp = 0.20,
                harmonic3 = 0.06,
                decayRate = 2.8
            )

            // Soft lush pad chord swell per bar
            val padSamples = (barSamples * 1.08).toInt()
            val padPhases = DoubleArray(bar.padFreqs.size)
            for (i in 0 until padSamples) {
                val u = i.toDouble() / padSamples.toDouble()
                val env = sin(PI * u) * 0.075
                var chordSum = 0.0
                for (k in bar.padFreqs.indices) {
                    padPhases[k] += 2.0 * PI * bar.padFreqs[k] / SAMPLE_RATE
                    chordSum += sin(padPhases[k])
                }
                val idx = (barStart + i) % totalSamples
                mix[idx] += (chordSum / bar.padFreqs.size) * env
            }

            // Gentle marimba arpeggio eighth-notes
            bar.arpFreqs.forEachIndexed { stepIdx, freq ->
                val noteStart = barStart + stepIdx * stepSamples
                val accent = if (stepIdx % 2 == 0) 0.20 else 0.14
                addWrappedNote(
                    target = mix,
                    startSample = noteStart,
                    durationSamples = (SAMPLE_RATE * 0.44).toInt(),
                    freq = freq,
                    amp = accent,
                    harmonic3 = 0.14,
                    decayRate = 5.4
                )
            }
        }

        // Normalize gently so MediaPlayer volume scaling has clean headroom
        return normalizeToShortArray(mix, peakTarget = 0.82)
    }

    /**
     * Encodes mono 16-bit PCM samples with a standard 44-byte RIFF/WAVE header.
     */
    fun encodeWav(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeString(s: String) {
            out.write(s.toByteArray(Charsets.US_ASCII))
        }

        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
            out.write((v ushr 16) and 0xFF)
            out.write((v ushr 24) and 0xFF)
        }

        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }

        writeString("RIFF")
        writeIntLE(36 + dataSize)
        writeString("WAVE")
        writeString("fmt ")
        writeIntLE(16) // PCM subchunk size
        writeShortLE(1) // PCM format
        writeShortLE(1) // Mono
        writeIntLE(sampleRate)
        writeIntLE(sampleRate * 2) // Byte rate
        writeShortLE(2) // Block align
        writeShortLE(16) // Bits per sample
        writeString("data")
        writeIntLE(dataSize)

        for (sample in samples) {
            val v = sample.toInt()
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }
        return out.toByteArray()
    }

    // ---- Internal DSP Builders ----

    private fun synthesizeDropBloop(): ShortArray {
        val count = (SAMPLE_RATE * 135) / 1000
        val buf = DoubleArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 580.0 - 330.0 * t + 75.0 * sin(PI * t)
            val attack = min(1.0, i / 95.0)
            val decay = exp(-t * 5.0)
            val tailFade = fadeTail(i, count)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = sin(phase) + 0.18 * sin(phase * 2.0)
            buf[i] = wave * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.90)
    }

    private fun synthesizeMergeChime(): ShortArray {
        val count = (SAMPLE_RATE * 210) / 1000
        val buf = DoubleArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            // Pitch-shifted via SoundPool playback rate per stage/combo; C5 base gives clean range
            val freq = 523.25 * (0.90 + 0.18 * min(1.0, t * 2.2))
            val attack = min(1.0, i / 110.0)
            val decay = exp(-t * 4.8)
            val tailFade = fadeTail(i, count)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = sin(phase) + 0.34 * sin(phase * 2.0) + 0.14 * sin(phase * 3.0)
            buf[i] = wave * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.92)
    }

    private fun synthesizeSlowMoWarp(): ShortArray {
        val count = (SAMPLE_RATE * 380) / 1000
        val buf = DoubleArray(count)
        var phaseA = 0.0
        var phaseB = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 960.0 * exp(-t * 1.25)
            val attack = min(1.0, i / 180.0)
            val decay = exp(-t * 3.2)
            val tailFade = fadeTail(i, count)
            phaseA += 2.0 * PI * freq / SAMPLE_RATE
            phaseB += 2.0 * PI * (freq * 0.504) / SAMPLE_RATE
            val wave = 0.65 * sin(phaseA) + 0.35 * sin(phaseB)
            buf[i] = wave * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.90)
    }

    private fun synthesizeMegaCharge(): ShortArray {
        val count = (SAMPLE_RATE * 320) / 1000
        val buf = DoubleArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 310.0 + 1040.0 * (t * t)
            val attack = min(1.0, i / 130.0)
            val decay = exp(-t * 2.8)
            val tailFade = fadeTail(i, count)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = sin(phase) + 0.35 * sin(phase * 2.0) + 0.18 * sin(phase * 3.0)
            buf[i] = wave * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.92)
    }

    private fun synthesizeHammerImpact(): ShortArray {
        val count = (SAMPLE_RATE * 200) / 1000
        val buf = DoubleArray(count)
        var phase = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 270.0 * exp(-t * 4.5) + 52.0
            val attack = min(1.0, i / 55.0)
            val decay = exp(-t * 5.2)
            val tailFade = fadeTail(i, count)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val thump = sin(phase) + 0.42 * sin(phase * 2.0)
            val crack = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 22.0) * 0.45
            buf[i] = (thump + crack) * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.95)
    }

    private fun synthesizePluck(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        harmonic: Float,
        decayRate: Float
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val buf = DoubleArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            val attack = min(1.0, i / 110.0)
            val decay = exp(-t * decayRate)
            val tailFade = fadeTail(i, count)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = sin(phase) + harmonic * sin(phase * 2.0)
            buf[i] = wave * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.90)
    }

    private fun synthesizeChord(
        freqs: FloatArray,
        durationMs: Int,
        decayRate: Float,
        shimmer: Boolean = false
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val buf = DoubleArray(count)
        val phases = DoubleArray(freqs.size)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val attack = min(1.0, i / 140.0)
            val decay = exp(-t * decayRate)
            val tailFade = fadeTail(i, count)
            var sum = 0.0
            for (k in freqs.indices) {
                phases[k] += 2.0 * PI * freqs[k] / SAMPLE_RATE
                val s = sin(phases[k])
                sum += if (shimmer) s + 0.18 * sin(phases[k] * 2.0) else s
            }
            buf[i] = (sum / freqs.size) * attack * decay * tailFade
        }
        return normalizeToShortArray(buf, 0.92)
    }

    private fun synthesizeArpeggio(
        freqs: FloatArray,
        stepMs: Int,
        noteMs: Int,
        harmonic: Float
    ): ShortArray {
        val totalMs = ((freqs.size - 1) * stepMs) + noteMs + 20
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val mix = DoubleArray(totalSamples)
        freqs.forEachIndexed { idx, freq ->
            val startSample = (SAMPLE_RATE * idx * stepMs) / 1000
            val noteCount = (SAMPLE_RATE * noteMs) / 1000
            var phase = 0.0
            for (i in 0 until noteCount) {
                val dest = startSample + i
                if (dest >= totalSamples) break
                val t = i.toDouble() / noteCount
                val attack = min(1.0, i / 110.0)
                val decay = exp(-t * 4.8)
                val tailFade = fadeTail(i, noteCount)
                phase += 2.0 * PI * (freq * (1.0 + 0.015 * t)) / SAMPLE_RATE
                val wave = sin(phase) + harmonic * sin(phase * 2.0)
                mix[dest] += wave * attack * decay * tailFade
            }
        }
        return normalizeToShortArray(mix, 0.92)
    }

    private fun synthesizeSequence(steps: List<ChordStep>, totalMs: Int): ShortArray {
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val mix = DoubleArray(totalSamples)
        for (step in steps) {
            val startSample = (SAMPLE_RATE * step.startMs) / 1000
            val durSamples = (SAMPLE_RATE * step.durationMs) / 1000
            val phases = DoubleArray(step.freqs.size)
            for (i in 0 until durSamples) {
                val dest = startSample + i
                if (dest >= totalSamples) break
                val t = i.toDouble() / durSamples
                val attack = min(1.0, i / 130.0)
                val decay = exp(-t * 4.2)
                val tailFade = fadeTail(i, durSamples)
                var sum = 0.0
                for (k in step.freqs.indices) {
                    phases[k] += 2.0 * PI * step.freqs[k] / SAMPLE_RATE
                    sum += sin(phases[k]) + 0.2 * sin(phases[k] * 2.0)
                }
                mix[dest] += (sum / step.freqs.size) * attack * decay * tailFade
            }
        }
        return normalizeToShortArray(mix, 0.92)
    }

    private fun addWrappedNote(
        target: DoubleArray,
        startSample: Int,
        durationSamples: Int,
        freq: Float,
        amp: Double,
        harmonic3: Double,
        decayRate: Double
    ) {
        var phase = 0.0
        for (i in 0 until durationSamples) {
            val t = i.toDouble() / durationSamples
            val attack = min(1.0, i / 260.0)
            val decay = exp(-t * decayRate)
            val tailFade = fadeTail(i, durationSamples)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = sin(phase) + harmonic3 * sin(phase * 3.0)
            val idx = (startSample + i) % target.size
            target[idx] += wave * attack * decay * tailFade * amp
        }
    }

    private fun fadeTail(index: Int, totalCount: Int): Double {
        val fadeLen = min(220, totalCount / 6)
        val remaining = totalCount - 1 - index
        return if (fadeLen > 0 && remaining < fadeLen) {
            remaining.toDouble() / fadeLen.toDouble()
        } else {
            1.0
        }
    }

    private fun normalizeToShortArray(samples: DoubleArray, peakTarget: Double): ShortArray {
        var maxAbs = 0.0001
        for (v in samples) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = (32767.0 * peakTarget) / maxAbs
        return ShortArray(samples.size) { i ->
            (samples[i] * scale).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun writeWavAtomic(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
        }
    }

    private data class ChordStep(val freqs: FloatArray, val startMs: Int, val durationMs: Int)
    private data class BgmBar(val bassFreq: Float, val padFreqs: FloatArray, val arpFreqs: FloatArray)
}
